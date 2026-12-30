package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.MediaMetadataRetriever
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * Callbacks registered by EssntStore so notification / lock-screen actions control the real player.
 */
object PlaybackServiceBridge {
    var onPlay: (() -> Unit)? = null
    var onPause: (() -> Unit)? = null
    var onTogglePlay: (() -> Unit)? = null
    var onNext: (() -> Unit)? = null
    var onPrevious: (() -> Unit)? = null
    var onStop: (() -> Unit)? = null
    var onBackgroundTick: (() -> Unit)? = null
}

/**
 * Foreground mediaPlayback service that keeps CPU + Wi-Fi awake and shows a lock-screen
 * MediaStyle notification with the real song cover artwork for Android, Honor Magic Capsule,
 * lock-screen players, and connected headsets.
 */
class EssntPlaybackService : Service() {
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var mediaSession: MediaSession? = null

    private val mainHandler = Handler(Looper.getMainLooper())
    private val artExecutor = Executors.newSingleThreadExecutor()
    private var heartbeatActive = false
    private val heartbeatRunnable = object : Runnable {
        override fun run() {
            if (!heartbeatActive || !isPlaying) {
                heartbeatActive = false
                return
            }
            PlaybackServiceBridge.onBackgroundTick?.invoke()
            mainHandler.postDelayed(this, 250L)
        }
    }

    private fun startHeartbeat() {
        if (heartbeatActive) return
        heartbeatActive = true
        mainHandler.removeCallbacks(heartbeatRunnable)
        mainHandler.postDelayed(heartbeatRunnable, 250L)
    }

    private fun stopHeartbeat() {
        heartbeatActive = false
        mainHandler.removeCallbacks(heartbeatRunnable)
    }

    private var currentTitle: String = "VIBEATS"
    private var currentArtist: String = ""
    private var currentAlbum: String = ""
    private var isPlaying: Boolean = false
    private var currentDurationMs: Long = 0L
    private var currentPositionMs: Long = 0L
    private var currentArtKey: String = ""
    private var currentArtBitmap: Bitmap? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        initMediaSession()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE_PLAY -> mainHandler.post { PlaybackServiceBridge.onTogglePlay?.invoke() }
            ACTION_NEXT -> mainHandler.post { PlaybackServiceBridge.onNext?.invoke() }
            ACTION_PREV -> mainHandler.post { PlaybackServiceBridge.onPrevious?.invoke() }
            ACTION_STOP -> {
                stopHeartbeat()
                PlaybackServiceBridge.onStop?.invoke()
                releaseLocks()
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_UPDATE -> {
                currentTitle = intent.getStringExtra(EXTRA_TITLE)?.takeIf { it.isNotBlank() } ?: "VIBEATS"
                currentArtist = intent.getStringExtra(EXTRA_ARTIST).orEmpty()
                currentAlbum = intent.getStringExtra(EXTRA_ALBUM).orEmpty()
                isPlaying = intent.getBooleanExtra(EXTRA_PLAYING, false)
                currentDurationMs = intent.getLongExtra(EXTRA_DURATION_MS, 0L).coerceAtLeast(0L)
                currentPositionMs = intent.getLongExtra(EXTRA_POSITION_MS, 0L).coerceAtLeast(0L)

                val videoId = intent.getStringExtra(EXTRA_VIDEO_ID)?.takeIf { it.isNotBlank() }
                val artUrl = intent.getStringExtra(EXTRA_ART_URL)?.takeIf { it.isNotBlank() }
                val localUri = intent.getStringExtra(EXTRA_LOCAL_URI)?.takeIf { it.isNotBlank() }
                val coverResId = intent.getIntExtra(EXTRA_COVER_RES_ID, 0)

                val newArtKey = when {
                    videoId != null -> "yt:$videoId"
                    artUrl != null -> "url:$artUrl"
                    localUri != null -> "local:$localUri"
                    coverResId != 0 -> "res:$coverResId"
                    else -> ""
                }

                if (newArtKey != currentArtKey) {
                    currentArtKey = newArtKey
                    currentArtBitmap = null
                    if (newArtKey.isNotEmpty()) {
                        loadArtworkAsync(newArtKey, currentTitle, currentArtist, videoId, artUrl, localUri, coverResId)
                    }
                }

                updateMediaSessionState()
                if (isPlaying) {
                    acquireLocks()
                    startHeartbeat()
                } else {
                    stopHeartbeat()
                    releaseLocks()
                }
                postNotification(asForeground = true)
            }
        }
        return START_STICKY
    }

    private fun postNotification(asForeground: Boolean) {
        val notification = buildNotification()
        if (asForeground) {
            runCatching {
                val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                } else {
                    0
                }
                ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
            }.onFailure {
                runCatching {
                    getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID, notification)
                }
            }
        } else {
            runCatching {
                getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID, notification)
            }
        }
    }

    private fun loadArtworkAsync(
        requestKey: String,
        title: String,
        artist: String,
        videoId: String?,
        artUrl: String?,
        localUri: String?,
        coverResId: Int
    ) {
        artExecutor.execute {
            val loaded = runCatching {
                when {
                    localUri != null -> loadLocalEmbeddedArt(localUri)
                        ?: if (coverResId != 0) BitmapFactory.decodeResource(resources, coverResId) else null
                    videoId != null || artUrl != null -> downloadBestArtwork(title, artist, videoId, artUrl)
                    coverResId != 0 -> BitmapFactory.decodeResource(resources, coverResId)
                    else -> null
                }
            }.getOrNull()?.let { cropSquareScaled(it, 512) }

            if (loaded != null) {
                mainHandler.post {
                    if (currentArtKey == requestKey) {
                        currentArtBitmap = loaded
                        updateMediaSessionState()
                        postNotification(asForeground = false)
                    }
                }
            }
        }
    }

    private fun loadLocalEmbeddedArt(uriString: String): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(this, Uri.parse(uriString))
            val bytes = retriever.embeddedPicture ?: return null
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun downloadBestArtwork(
        @Suppress("UNUSED_PARAMETER") title: String,
        @Suppress("UNUSED_PARAMETER") artist: String,
        videoId: String?,
        artUrl: String?
    ): Bitmap? {
        val candidates = buildList {
            if (!videoId.isNullOrBlank()) {
                add("https://i.ytimg.com/vi/$videoId/maxresdefault.jpg")
                add("https://i.ytimg.com/vi/$videoId/sddefault.jpg")
                add("https://i.ytimg.com/vi/$videoId/hqdefault.jpg")
                add("https://i.ytimg.com/vi/$videoId/mqdefault.jpg")
            }
            if (!artUrl.isNullOrBlank()) add(artUrl)
        }.distinct()

        for ((index, candidate) in candidates.withIndex()) {
            val bmp = runCatching {
                val conn = (URL(candidate).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 6000
                    readTimeout = 6000
                    instanceFollowRedirects = true
                    setRequestProperty(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Mobile Safari/537.36"
                    )
                }
                try {
                    if (conn.responseCode in 200..299) {
                        conn.inputStream.use { decodeSampledStream(it, maxDimPx = 512) }
                    } else null
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
            val isPlaceholder = videoId != null && index < candidates.lastIndex && bmp != null && bmp.width < 200
            if (bmp != null && !isPlaceholder) return bmp
        }
        return null
    }

    private fun decodeSampledStream(input: InputStream, maxDimPx: Int): Bitmap? {
        val buffer = ByteArrayOutputStream(16 * 1024)
        val chunk = ByteArray(8192)
        var total = 0
        val maxBytes = 4 * 1024 * 1024
        while (true) {
            val read = input.read(chunk)
            if (read <= 0) break
            total += read
            if (total > maxBytes) return null
            buffer.write(chunk, 0, read)
        }
        val bytes = buffer.toByteArray()
        if (bytes.isEmpty()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var inSample = 1
        val largest = maxOf(bounds.outWidth, bounds.outHeight)
        if (largest > maxDimPx && maxDimPx > 0) {
            var half = largest / 2
            while (half / inSample >= maxDimPx) {
                inSample *= 2
            }
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = inSample.coerceAtLeast(1)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun cropSquareScaled(source: Bitmap, maxSize: Int): Bitmap {
        val width = source.width
        val height = source.height
        if (width <= 0 || height <= 0) return source
        val side = minOf(width, height)
        val x = (width - side) / 2
        val y = (height - side) / 2
        val square = if (width != height) Bitmap.createBitmap(source, x, y, side, side) else source
        return if (side > maxSize) Bitmap.createScaledBitmap(square, maxSize, maxSize, true) else square
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        stopHeartbeat()
        releaseLocks()
        artExecutor.shutdownNow()
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        runCatching {
            mediaSession?.isActive = false
            mediaSession?.release()
        }
        mediaSession = null
        super.onDestroy()
    }

    private fun initMediaSession() {
        runCatching {
            val intent = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
                component = android.content.ComponentName(this@EssntPlaybackService, androidx.media.session.MediaButtonReceiver::class.java)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            mediaSession = MediaSession(this, "EssntMusicSession").apply {
                setMediaButtonReceiver(pendingIntent)
                setCallback(object : MediaSession.Callback() {
                    override fun onPlay() {
                        mainHandler.post { (PlaybackServiceBridge.onPlay ?: PlaybackServiceBridge.onTogglePlay)?.invoke() }
                    }

                    override fun onPause() {
                        mainHandler.post { (PlaybackServiceBridge.onPause ?: PlaybackServiceBridge.onTogglePlay)?.invoke() }
                    }

                    override fun onSkipToNext() {
                        mainHandler.post { PlaybackServiceBridge.onNext?.invoke() }
                    }

                    override fun onSkipToPrevious() {
                        mainHandler.post { PlaybackServiceBridge.onPrevious?.invoke() }
                    }

                    override fun onStop() {
                        mainHandler.post { PlaybackServiceBridge.onStop?.invoke() }
                    }

                    override fun onMediaButtonEvent(mediaButtonIntent: Intent): Boolean {
                        val keyEvent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, android.view.KeyEvent::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
                        }
                        if (keyEvent?.action == android.view.KeyEvent.ACTION_DOWN) {
                            when (keyEvent.keyCode) {
                                android.view.KeyEvent.KEYCODE_MEDIA_NEXT -> {
                                    mainHandler.post { PlaybackServiceBridge.onNext?.invoke() }
                                    return true
                                }
                                android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                                    mainHandler.post { PlaybackServiceBridge.onPrevious?.invoke() }
                                    return true
                                }
                                android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                                android.view.KeyEvent.KEYCODE_HEADSETHOOK -> {
                                    mainHandler.post { PlaybackServiceBridge.onTogglePlay?.invoke() }
                                    return true
                                }
                                android.view.KeyEvent.KEYCODE_MEDIA_PLAY -> {
                                    mainHandler.post { (PlaybackServiceBridge.onPlay ?: PlaybackServiceBridge.onTogglePlay)?.invoke() }
                                    return true
                                }
                                android.view.KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                                    mainHandler.post { (PlaybackServiceBridge.onPause ?: PlaybackServiceBridge.onTogglePlay)?.invoke() }
                                    return true
                                }
                            }
                        }
                        return super.onMediaButtonEvent(mediaButtonIntent)
                    }
                })
                isActive = true
            }
        }
    }

    private fun updateMediaSessionState() {
        val session = mediaSession ?: return
        runCatching {
            val meta = MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, currentTitle)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, currentArtist.ifBlank { "VIBEATS" })
                .putString(MediaMetadata.METADATA_KEY_ALBUM, currentAlbum.ifBlank { "VIBEATS" })
            if (currentDurationMs > 0L) {
                meta.putLong(MediaMetadata.METADATA_KEY_DURATION, currentDurationMs)
            }
            currentArtBitmap?.let { art ->
                meta.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, art)
                meta.putBitmap(MediaMetadata.METADATA_KEY_ART, art)
                meta.putBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON, art)
            }
            session.setMetadata(meta.build())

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
                        if (currentDurationMs > 0L) currentPositionMs else PlaybackState.PLAYBACK_POSITION_UNKNOWN,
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
                wakeLock?.acquire(60 * 60 * 1000L * 4)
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
                description = "Mantiene la música reproduciéndose y muestra la portada y controles multimedia."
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

    private fun buildAction(iconRes: Int, label: String, intent: PendingIntent): Notification.Action {
        return Notification.Action.Builder(
            Icon.createWithResource(this, iconRes),
            label,
            intent
        ).build()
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

        val prevAction = buildAction(android.R.drawable.ic_media_previous, "Anterior", serviceActionIntent(ACTION_PREV, 10))
        val playPauseAction = buildAction(
            if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
            if (isPlaying) "Pausar" else "Reproducir",
            serviceActionIntent(ACTION_TOGGLE_PLAY, 11)
        )
        val nextAction = buildAction(android.R.drawable.ic_media_next, "Siguiente", serviceActionIntent(ACTION_NEXT, 12))
        val stopAction = buildAction(android.R.drawable.ic_menu_close_clear_cancel, "Detener", serviceActionIntent(ACTION_STOP, 13))

        val style = Notification.MediaStyle()
            .setShowActionsInCompactView(0, 1, 2)
        mediaSession?.sessionToken?.let { style.setMediaSession(it) }

        builder
            .setSmallIcon(R.drawable.ic_stat_music)
            .setContentTitle(currentTitle)
            .setContentText(currentArtist.ifBlank { if (isPlaying) "Reproduciendo…" else "En pausa" })
            .setContentIntent(contentIntent)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(isPlaying)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setColorized(currentArtBitmap != null)
            .addAction(prevAction)
            .addAction(playPauseAction)
            .addAction(nextAction)
            .addAction(stopAction)
            .setStyle(style)

        currentArtBitmap?.let { art ->
            builder.setLargeIcon(art)
        }

        return builder.build()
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
        const val EXTRA_ALBUM = "extra_album"
        const val EXTRA_PLAYING = "extra_playing"
        const val EXTRA_VIDEO_ID = "extra_video_id"
        const val EXTRA_ART_URL = "extra_art_url"
        const val EXTRA_LOCAL_URI = "extra_local_uri"
        const val EXTRA_COVER_RES_ID = "extra_cover_res_id"
        const val EXTRA_DURATION_MS = "extra_duration_ms"
        const val EXTRA_POSITION_MS = "extra_position_ms"

        fun update(
            context: Context,
            title: String,
            artist: String,
            playing: Boolean,
            album: String = "",
            videoId: String? = null,
            artUrl: String? = null,
            localUri: String? = null,
            coverResId: Int = 0,
            durationMs: Long = 0L,
            positionMs: Long = 0L
        ) {
            runCatching {
                val intent = Intent(context, EssntPlaybackService::class.java).apply {
                    action = ACTION_UPDATE
                    putExtra(EXTRA_TITLE, title)
                    putExtra(EXTRA_ARTIST, artist)
                    putExtra(EXTRA_ALBUM, album)
                    putExtra(EXTRA_PLAYING, playing)
                    if (!videoId.isNullOrBlank()) putExtra(EXTRA_VIDEO_ID, videoId)
                    if (!artUrl.isNullOrBlank()) putExtra(EXTRA_ART_URL, artUrl)
                    if (!localUri.isNullOrBlank()) putExtra(EXTRA_LOCAL_URI, localUri)
                    if (coverResId != 0) putExtra(EXTRA_COVER_RES_ID, coverResId)
                    putExtra(EXTRA_DURATION_MS, durationMs)
                    putExtra(EXTRA_POSITION_MS, positionMs)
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
