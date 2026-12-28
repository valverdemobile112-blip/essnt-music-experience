package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/**
 * Callbacks registered by EssntStore so notification / lock-screen actions control the real player.
 */
object PlaybackServiceBridge {
    var onTogglePlay: (() -> Unit)? = null
    var onNext: (() -> Unit)? = null
    var onPrevious: (() -> Unit)? = null
    var onStop: (() -> Unit)? = null
}

/**
 * Foreground mediaPlayback service that keeps CPU + Wi-Fi awake and shows a lock-screen
 * MediaStyle notification while ESSNT MUSIC plays (local MediaPlayer or YouTube WebView).
 */
class EssntPlaybackService : Service() {
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var mediaSession: MediaSession? = null

    private var currentTitle: String = "ESSNT MUSIC"
    private var currentArtist: String = ""
    private var isPlaying: Boolean = false

    override fun onCreate() {
        super.onCreate()
        createChannel()
        initMediaSession()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE_PLAY -> PlaybackServiceBridge.onTogglePlay?.invoke()
            ACTION_NEXT -> PlaybackServiceBridge.onNext?.invoke()
            ACTION_PREV -> PlaybackServiceBridge.onPrevious?.invoke()
            ACTION_STOP -> {
                PlaybackServiceBridge.onStop?.invoke()
                releaseLocks()
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_UPDATE -> {
                currentTitle = intent.getStringExtra(EXTRA_TITLE)?.takeIf { it.isNotBlank() } ?: "ESSNT MUSIC"
                currentArtist = intent.getStringExtra(EXTRA_ARTIST).orEmpty()
                isPlaying = intent.getBooleanExtra(EXTRA_PLAYING, false)
                updateMediaSessionState()
                if (isPlaying) acquireLocks() else releaseLocks()
                val notification = buildNotification()
                runCatching {
                    val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    } else {
                        0
                    }
                    ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
                }.onFailure {
                    // Fallback if notification permission isn't granted or system blocks FGS start
                    runCatching {
                        val nm = getSystemService(NotificationManager::class.java)
                        nm?.notify(NOTIFICATION_ID, notification)
                    }
                }
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        releaseLocks()
        runCatching {
            mediaSession?.isActive = false
            mediaSession?.release()
        }
        mediaSession = null
        super.onDestroy()
    }

    private fun initMediaSession() {
        runCatching {
            mediaSession = MediaSession(this, "EssntMusicSession").apply {
                setCallback(object : MediaSession.Callback() {
                    override fun onPlay() {
                        if (!isPlaying) PlaybackServiceBridge.onTogglePlay?.invoke()
                    }

                    override fun onPause() {
                        if (isPlaying) PlaybackServiceBridge.onTogglePlay?.invoke()
                    }

                    override fun onSkipToNext() {
                        PlaybackServiceBridge.onNext?.invoke()
                    }

                    override fun onSkipToPrevious() {
                        PlaybackServiceBridge.onPrevious?.invoke()
                    }

                    override fun onStop() {
                        PlaybackServiceBridge.onStop?.invoke()
                    }
                })
                isActive = true
            }
        }
    }

    private fun updateMediaSessionState() {
        val session = mediaSession ?: return
        runCatching {
            session.setMetadata(
                MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE, currentTitle)
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, currentArtist.ifBlank { "ESSNT MUSIC" })
                    .build()
            )
            val actions = PlaybackState.ACTION_PLAY or
                PlaybackState.ACTION_PAUSE or
                PlaybackState.ACTION_PLAY_PAUSE or
                PlaybackState.ACTION_SKIP_TO_NEXT or
                PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                PlaybackState.ACTION_STOP
            session.setPlaybackState(
                PlaybackState.Builder()
                    .setActions(actions)
                    .setState(
                        if (isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                        PlaybackState.PLAYBACK_POSITION_UNKNOWN,
                        if (isPlaying) 1f else 0f
                    )
                    .build()
            )
        }
    }

    private fun acquireLocks() {
        runCatching {
            if (wakeLock == null) {
                val pm = getSystemService(PowerManager::class.java)
                wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "EssntMusic:PlaybackWakeLock")
                    ?.apply { setReferenceCounted(false) }
            }
            if (wakeLock?.isHeld == false) {
                wakeLock?.acquire(60 * 60 * 1000L * 4) // 4h safety cap
            }
        }
        runCatching {
            if (wifiLock == null) {
                val wm = applicationContext.getSystemService(WifiManager::class.java)
                @Suppress("DEPRECATION")
                val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                } else {
                    WifiManager.WIFI_MODE_FULL_HIGH_PERF
                }
                wifiLock = wm?.createWifiLock(mode, "EssntMusic:PlaybackWifiLock")
                    ?.apply { setReferenceCounted(false) }
            }
            if (wifiLock?.isHeld == false) {
                wifiLock?.acquire()
            }
        }
    }

    private fun releaseLocks() {
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        runCatching { if (wifiLock?.isHeld == true) wifiLock?.release() }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Reproducción en segundo plano",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Mantiene la música reproduciéndose y muestra los controles multimedia."
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun serviceActionIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, EssntPlaybackService::class.java).apply { this.action = action }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        val prevAction = Notification.Action.Builder(
            android.R.drawable.ic_media_previous,
            "Anterior",
            serviceActionIntent(ACTION_PREV, 10)
        ).build()

        val playPauseAction = Notification.Action.Builder(
            if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
            if (isPlaying) "Pausar" else "Reproducir",
            serviceActionIntent(ACTION_TOGGLE_PLAY, 11)
        ).build()

        val nextAction = Notification.Action.Builder(
            android.R.drawable.ic_media_next,
            "Siguiente",
            serviceActionIntent(ACTION_NEXT, 12)
        ).build()

        val stopAction = Notification.Action.Builder(
            android.R.drawable.ic_menu_close_clear_cancel,
            "Detener",
            serviceActionIntent(ACTION_STOP, 13)
        ).build()

        val style = Notification.MediaStyle()
            .setShowActionsInCompactView(0, 1, 2)
        mediaSession?.sessionToken?.let { style.setMediaSession(it) }

        return builder
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(currentTitle)
            .setContentText(currentArtist.ifBlank { if (isPlaying) "Reproduciendo…" else "En pausa" })
            .setContentIntent(contentIntent)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(isPlaying)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .addAction(prevAction)
            .addAction(playPauseAction)
            .addAction(nextAction)
            .addAction(stopAction)
            .setStyle(style)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "essnt_playback_channel"
        const val NOTIFICATION_ID = 4101
        const val ACTION_UPDATE = "com.aistudio.essntmusic.xqkwmr.ACTION_UPDATE"
        const val ACTION_TOGGLE_PLAY = "com.aistudio.essntmusic.xqkwmr.ACTION_TOGGLE_PLAY"
        const val ACTION_NEXT = "com.aistudio.essntmusic.xqkwmr.ACTION_NEXT"
        const val ACTION_PREV = "com.aistudio.essntmusic.xqkwmr.ACTION_PREV"
        const val ACTION_STOP = "com.aistudio.essntmusic.xqkwmr.ACTION_STOP"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_ARTIST = "extra_artist"
        const val EXTRA_PLAYING = "extra_playing"

        fun update(context: Context, title: String, artist: String, playing: Boolean) {
            runCatching {
                val intent = Intent(context, EssntPlaybackService::class.java).apply {
                    action = ACTION_UPDATE
                    putExtra(EXTRA_TITLE, title)
                    putExtra(EXTRA_ARTIST, artist)
                    putExtra(EXTRA_PLAYING, playing)
                }
                if (playing) {
                    ContextCompat.startForegroundService(context, intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            runCatching {
                val intent = Intent(context, EssntPlaybackService::class.java).apply {
                    action = ACTION_STOP
                }
                context.stopService(intent)
            }
        }
    }
}
