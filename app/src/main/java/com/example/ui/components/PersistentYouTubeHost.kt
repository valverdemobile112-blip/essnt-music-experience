package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.YouTubeTrack
import com.example.ui.theme.OnArt

private const val YT_EMBED_ORIGIN = "https://com.aistudio.essntmusic.xqkwmr"
private const val YT_EMBED_BASE_URL = "https://com.aistudio.essntmusic.xqkwmr/"

/**
 * Direct main-thread WebView command bridge for Deck 0 and Deck 1.
 * Bypasses Jetpack Compose recomposition/Choreographer pauses when the app is in the background
 * or the screen is off, guaranteeing instant track skips, play/pause, seek, and crossfade volume ramps.
 */
object YouTubeDeckController {
    data class DesiredDeckState(
        val videoId: String = "",
        val shouldPlay: Boolean = false,
        val isCueOnly: Boolean = false,
        val volPct: Int = 100,
        val speed: Float = 1f,
        val boost: Float = 2f,
        val ultraMode: Boolean = true,
        val extremeMode: Boolean = false,
        val extremeIntensity: Int = 70
    )

    private val mainHandler = Handler(Looper.getMainLooper())
    private val decks = arrayOfNulls<java.lang.ref.WeakReference<WebView>>(2)
    private val deckVideoIds = arrayOfNulls<String>(2)
    private val desiredStates = arrayOf<DesiredDeckState?>(null, null)

    fun attach(deck: Int, webView: WebView, videoId: String?) {
        if (deck !in 0..1) return
        decks[deck] = java.lang.ref.WeakReference(webView)
        if (!videoId.isNullOrBlank()) {
            deckVideoIds[deck] = videoId
        }
    }

    fun detach(deck: Int, webView: WebView) {
        if (deck !in 0..1) return
        if (decks[deck]?.get() === webView) {
            decks[deck] = null
            deckVideoIds[deck] = null
            desiredStates[deck] = null
        }
    }

    fun hasDeck(deck: Int): Boolean = deck in 0..1 && decks[deck]?.get() != null

    fun currentVideoId(deck: Int): String? = if (deck in 0..1) deckVideoIds[deck] else null

    fun desiredState(deck: Int): DesiredDeckState? = if (deck in 0..1) desiredStates[deck] else null

    fun loadVideo(
        deck: Int,
        videoId: String,
        shouldPlay: Boolean,
        volPct: Int,
        speed: Float,
        boost: Float,
        ultraMode: Boolean,
        extremeMode: Boolean = false,
        extremeIntensity: Int = 70
    ) {
        if (deck !in 0..1) return
        val safeId = videoId.replace(Regex("[^A-Za-z0-9_-]"), "")
        if (safeId.isBlank()) return
        deckVideoIds[deck] = safeId
        desiredStates[deck] = DesiredDeckState(
            videoId = safeId,
            shouldPlay = shouldPlay,
            isCueOnly = false,
            volPct = volPct.coerceIn(0, 100),
            speed = speed,
            boost = boost,
            ultraMode = ultraMode,
            extremeMode = extremeMode,
            extremeIntensity = extremeIntensity.coerceIn(0, 100)
        )
        runJs(
            deck,
            "window.essntLoadVideo && window.essntLoadVideo('$safeId', ${if (shouldPlay) "true" else "false"}, ${volPct.coerceIn(0, 100)}, $speed, $boost, ${if (ultraMode) "true" else "false"}, ${if (extremeMode) "true" else "false"}, ${extremeIntensity.coerceIn(0, 100)});"
        )
    }

    /** Silently pre-buffers the next track on the idle deck for instant gapless skips & true crossfades. */
    fun cueVideo(deck: Int, videoId: String) {
        if (deck !in 0..1) return
        val safeId = videoId.replace(Regex("[^A-Za-z0-9_-]"), "")
        if (safeId.isBlank()) return
        if (deckVideoIds[deck] == safeId && desiredStates[deck]?.isCueOnly == true) return
        deckVideoIds[deck] = safeId
        desiredStates[deck] = DesiredDeckState(
            videoId = safeId,
            shouldPlay = false,
            isCueOnly = true,
            volPct = 0
        )
        runJs(
            deck,
            "window.essntCueVideo && window.essntCueVideo('$safeId');"
        )
    }

    fun setPlaying(deck: Int, shouldPlay: Boolean) {
        if (deck in 0..1) {
            desiredStates[deck] = desiredStates[deck]?.copy(shouldPlay = shouldPlay, isCueOnly = false)
        }
        runJs(deck, "window.essntSetPlaying && window.essntSetPlaying(${if (shouldPlay) "true" else "false"});")
    }

    fun setVolume(
        deck: Int,
        volPct: Int,
        boost: Float,
        ultraMode: Boolean,
        extremeMode: Boolean = false,
        extremeIntensity: Int = 70
    ) {
        if (deck in 0..1) {
            desiredStates[deck] = desiredStates[deck]?.copy(
                volPct = volPct.coerceIn(0, 100),
                boost = boost,
                ultraMode = ultraMode,
                extremeMode = extremeMode,
                extremeIntensity = extremeIntensity.coerceIn(0, 100)
            )
        }
        runJs(
            deck,
            "window.essntSetVolume && window.essntSetVolume(${volPct.coerceIn(0, 100)}, $boost, ${if (ultraMode) "true" else "false"}, ${if (extremeMode) "true" else "false"}, ${extremeIntensity.coerceIn(0, 100)});"
        )
    }

    fun setSpeed(deck: Int, speed: Float) {
        if (deck in 0..1) {
            desiredStates[deck] = desiredStates[deck]?.copy(speed = speed)
        }
        runJs(deck, "window.essntSetSpeed && window.essntSetSpeed($speed);")
    }

    fun seekTo(deck: Int, sec: Int) {
        runJs(deck, "window.essntSeekTo && window.essntSeekTo(${sec.coerceAtLeast(0)});")
    }

    fun resumeTimers(deck: Int) {
        if (deck !in 0..1) return
        mainHandler.post {
            runCatching { decks[deck]?.get()?.resumeTimers() }
        }
    }

    private fun runJs(deck: Int, js: String) {
        if (deck !in 0..1) return
        mainHandler.post {
            val wv = decks[deck]?.get() ?: return@post
            runCatching {
                wv.resumeTimers()
                wv.evaluateJavascript(js, null)
            }
        }
    }
}

/**
 * WebView subclass that keeps playback timers active when the app moves to the background
 * or the screen locks, so audio continues alongside EssntPlaybackService.
 */
private class BackgroundFriendlyWebView(context: Context) : WebView(context) {
    @Volatile
    var keepAliveInBackground: Boolean = true
    @Volatile
    var acceptTouches: Boolean = true

    override fun onWindowVisibilityChanged(visibility: Int) {
        if (keepAliveInBackground && visibility != View.VISIBLE) {
            super.onWindowVisibilityChanged(View.VISIBLE)
        } else {
            super.onWindowVisibilityChanged(visibility)
        }
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        if (keepAliveInBackground && visibility != View.VISIBLE) {
            super.onVisibilityChanged(changedView, View.VISIBLE)
        } else {
            super.onVisibilityChanged(changedView, visibility)
        }
    }

    override fun dispatchWindowVisibilityChanged(visibility: Int) {
        if (keepAliveInBackground && visibility != View.VISIBLE) {
            super.dispatchWindowVisibilityChanged(View.VISIBLE)
        } else {
            super.dispatchWindowVisibilityChanged(visibility)
        }
    }

    override fun getVisibility(): Int = if (keepAliveInBackground) View.VISIBLE else super.getVisibility()
    override fun getWindowVisibility(): Int = if (keepAliveInBackground) View.VISIBLE else super.getWindowVisibility()

    override fun isShown(): Boolean = if (keepAliveInBackground) true else super.isShown()
    override fun hasWindowFocus(): Boolean = if (keepAliveInBackground) true else super.hasWindowFocus()

    override fun onTouchEvent(event: android.view.MotionEvent?): Boolean {
        if (!acceptTouches) return false
        return super.onTouchEvent(event)
    }
}

fun describeYouTubePlaybackError(code: Int): String = when (code) {
    2 -> "El identificador de este video no es válido (código 2)."
    5 -> "El reproductor web no pudo decodificar este video (código 5)."
    100 -> "Este video no está disponible o es privado (código 100)."
    101, 150 -> "YouTube bloqueó la reproducción integrada (código $code). Puede deberse a restricciones del video o verificación antibot de la red."
    152, 153 -> "YouTube bloqueó la configuración integrada (código $code)."
    else -> "No se pudo reproducir este video integrado (código $code)."
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PersistentYouTubePlayerCard(
    video: YouTubeTrack,
    playing: Boolean,
    volume: Float,
    volumeBoostFactor: Float,
    playbackSpeed: Float,
    keepAliveInBackground: Boolean,
    ultraAudioMode: Boolean = true,
    extremeMode: Boolean = false,
    extremeIntensity: Int = 70,
    isOutgoingDeck: Boolean = false,
    isIdleCueDeck: Boolean = false,
    deckIndex: Int = 0,
    seekSerial: Long,
    seekTargetSec: Int,
    externalReloadSignal: Int,
    interactive: Boolean,
    onPlayingSynced: (Boolean) -> Unit,
    onPlayingSyncedFromPlayer: (Boolean) -> Unit = onPlayingSynced,
    onProgress: (Int, Int) -> Unit,
    onProgressFloat: (Float, Float) -> Unit = { c, d -> onProgress(c.toInt(), d.toInt()) },
    onProgressFloatForVideo: (String, Float, Float) -> Unit = { _, c, d -> onProgressFloat(c, d) },
    onPlaybackError: (String?) -> Unit,
    searchingAlt: Boolean,
    onFindAlternate: () -> Unit,
    onEnded: () -> Unit,
    onEndedForVideo: (String) -> Unit = { onEnded() },
    onOpenExternal: () -> Unit,
    cornerRadius: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var webViewRef by remember { mutableStateOf<BackgroundFriendlyWebView?>(null) }
    var playerErrorCode by remember(video.videoId) { mutableIntStateOf(0) }
    var embedAttempt by remember(video.videoId) { mutableIntStateOf(0) }
    var reloadNonce by remember(video.videoId) { mutableIntStateOf(0) }
    var lastHandledSeek by remember(video.videoId) { mutableStateOf(0L) }
    var lastReloadSignal by remember(video.videoId) { mutableIntStateOf(externalReloadSignal) }

    val latestOnPlayingSynced by rememberUpdatedState(onPlayingSynced)
    val latestOnPlayingSyncedFromPlayer by rememberUpdatedState(onPlayingSyncedFromPlayer)
    val latestOnProgress by rememberUpdatedState(onProgress)
    val latestOnProgressFloat by rememberUpdatedState(onProgressFloat)
    val latestOnProgressFloatForVideo by rememberUpdatedState(onProgressFloatForVideo)
    val latestOnPlaybackError by rememberUpdatedState(onPlaybackError)
    val latestOnEnded by rememberUpdatedState(onEnded)
    val latestOnEndedForVideo by rememberUpdatedState(onEndedForVideo)
    val latestOnOpenExternal by rememberUpdatedState(onOpenExternal)
    val latestPlaying by rememberUpdatedState(playing)
    val latestVolume by rememberUpdatedState(volume)
    val latestBoost by rememberUpdatedState(volumeBoostFactor)
    val latestSpeed by rememberUpdatedState(playbackSpeed)
    val latestUltra by rememberUpdatedState(ultraAudioMode)
    val latestExtreme by rememberUpdatedState(extremeMode)
    val latestExtremeIntensity by rememberUpdatedState(extremeIntensity)
    val latestIsOutgoing by rememberUpdatedState(isOutgoingDeck)
    val latestIsIdleCue by rememberUpdatedState(isIdleCueDeck)
    val latestInteractive by rememberUpdatedState(interactive)

    val useNoCookie = embedAttempt >= 1
    val html = remember(video.videoId, reloadNonce, useNoCookie, isIdleCueDeck) {
        val desired = YouTubeDeckController.desiredState(deckIndex)
        val initPlay = if (isIdleCueDeck) false else (desired?.takeIf { it.videoId == video.videoId }?.shouldPlay ?: playing)
        val initVol = if (isIdleCueDeck) 0 else (desired?.takeIf { it.videoId == video.videoId }?.volPct ?: (volume * 100f).toInt().coerceIn(0, 100))
        val initSpeed = desired?.takeIf { it.videoId == video.videoId }?.speed ?: playbackSpeed
        buildYouTubePlayerHtml(
            videoId = video.videoId,
            useNoCookie = useNoCookie,
            startMutedPaused = isIdleCueDeck,
            initialShouldPlay = initPlay,
            initialVolPct = initVol,
            initialSpeed = initSpeed,
            initialInteractive = interactive
        )
    }

    LaunchedEffect(keepAliveInBackground, interactive, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        wv.keepAliveInBackground = keepAliveInBackground
        wv.acceptTouches = interactive
        wv.isClickable = interactive
        wv.isFocusable = interactive
        wv.isFocusableInTouchMode = interactive
        runCatching {
            wv.evaluateJavascript("window.essntSetInteractive && window.essntSetInteractive(${if (interactive) "true" else "false"});", null)
        }
    }

    LaunchedEffect(externalReloadSignal) {
        if (externalReloadSignal != lastReloadSignal) {
            lastReloadSignal = externalReloadSignal
            playerErrorCode = 0
            embedAttempt = 0
            reloadNonce++
            latestOnPlaybackError(null)
        }
    }

    // Track last dispatched values per WebView instance so mounting does NOT fire a duplicate
    // command storm right after YouTubeDeckController.loadVideo() / buildYouTubePlayerHtml().
    val syncedPlayingRef = remember(webViewRef) { object { var value: Boolean? = null } }
    LaunchedEffect(playing, isIdleCueDeck, webViewRef) {
        if (isIdleCueDeck) return@LaunchedEffect
        val wv = webViewRef ?: return@LaunchedEffect
        if (syncedPlayingRef.value == null) {
            syncedPlayingRef.value = playing
            return@LaunchedEffect
        }
        if (syncedPlayingRef.value == playing) return@LaunchedEffect
        syncedPlayingRef.value = playing
        runCatching { wv.evaluateJavascript("window.essntSetPlaying && window.essntSetPlaying(${if (playing) "true" else "false"});", null) }
    }

    val syncedVolRef = remember(webViewRef) { object { var key: String? = null } }
    LaunchedEffect(volume, volumeBoostFactor, ultraAudioMode, extremeMode, extremeIntensity, isIdleCueDeck, webViewRef) {
        if (isIdleCueDeck) return@LaunchedEffect
        val wv = webViewRef ?: return@LaunchedEffect
        val pct = (volume * 100f).toInt().coerceIn(0, 100)
        val nextKey = "$pct|$volumeBoostFactor|$ultraAudioMode|$extremeMode|$extremeIntensity"
        if (syncedVolRef.key == null) {
            syncedVolRef.key = nextKey
            return@LaunchedEffect
        }
        if (syncedVolRef.key == nextKey) return@LaunchedEffect
        syncedVolRef.key = nextKey
        runCatching {
            wv.evaluateJavascript(
                "window.essntSetVolume && window.essntSetVolume($pct, $volumeBoostFactor, ${if (ultraAudioMode) "true" else "false"}, ${if (extremeMode) "true" else "false"}, $extremeIntensity);",
                null
            )
        }
    }

    val syncedSpeedRef = remember(webViewRef) { object { var value: Float? = null } }
    LaunchedEffect(playbackSpeed, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (syncedSpeedRef.value == null) {
            syncedSpeedRef.value = playbackSpeed
            return@LaunchedEffect
        }
        if (syncedSpeedRef.value == playbackSpeed) return@LaunchedEffect
        syncedSpeedRef.value = playbackSpeed
        runCatching { wv.evaluateJavascript("window.essntSetSpeed && window.essntSetSpeed($playbackSpeed);", null) }
    }

    LaunchedEffect(seekSerial, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (seekSerial != lastHandledSeek && seekSerial > 0L) {
            lastHandledSeek = seekSerial
            runCatching { wv.evaluateJavascript("window.essntSeekTo && window.essntSeekTo($seekTargetSec);", null) }
        }
    }

    val breathTransition = rememberInfiniteTransition(label = "videoFrameBreath")
    val breathProgress by breathTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "videoBreathValue"
    )
    val activeBreath = if (interactive && playing) breathProgress else 0.16f
    val frameBorderWidth = if (interactive) (1.1f + activeBreath * 1.6f).dp else 0.8.dp
    val frameBorderColor = if (interactive) {
        OnArt.fg.copy(alpha = 0.22f + activeBreath * 0.54f)
    } else {
        OnArt.fg.copy(alpha = 0.24f)
    }

    val containerModifier = if (interactive) {
        modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(0xFF0E0E13))
            .border(frameBorderWidth, frameBorderColor, RoundedCornerShape(cornerRadius))
            .testTag("player_youtube_iframe")
    } else {
        modifier.testTag("player_youtube_iframe_hidden_$deckIndex")
    }

    Box(modifier = containerModifier) {
        if (interactive) {
            // Smooth cover backdrop behind transparent WebView until YouTube paints its first video frame
            RemoteCoverImage(
                url = video.thumbnailUrl,
                highResVideoId = video.videoId,
                size = null,
                radius = cornerRadius,
                contentDescription = video.title,
                modifier = Modifier.fillMaxSize()
            )
        }
        AndroidView(
            factory = { ctx ->
                BackgroundFriendlyWebView(ctx).apply {
                    this.keepAliveInBackground = keepAliveInBackground
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    settings.javaScriptCanOpenWindowsAutomatically = false
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    val defaultUa = settings.userAgentString.orEmpty()
                    if (defaultUa.isNotBlank()) {
                        settings.userAgentString = defaultUa
                            .replace("; wv", "")
                            .replace(Regex("Version/\\d+\\.\\d+\\s+"), "")
                    }
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val reqUri = request?.url ?: return false
                            val host = reqUri.host.orEmpty().lowercase()
                            val path = reqUri.path.orEmpty().lowercase()
                            val isEmbedHost = host.endsWith("youtube.com") || host.endsWith("youtube-nocookie.com")
                            val isInternalEmbed = host == "com.aistudio.essntmusic.xqkwmr" ||
                                (isEmbedHost && path.startsWith("/embed/"))
                            if (isInternalEmbed) return false
                            if (request.isForMainFrame) {
                                latestOnOpenExternal()
                                return true
                            }
                            return false
                        }
                    }
                    addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun onReady() {
                                mainHandler.post {
                                    playerErrorCode = 0
                                    if (!latestIsOutgoing && !latestIsIdleCue) {
                                        latestOnPlaybackError(null)
                                    }
                                    // Push the latest Kotlin desired state only if it differs from
                                    // what was already queued inside JS — avoids double loadVideoById!
                                    val desired = YouTubeDeckController.desiredState(deckIndex)
                                    val shouldPlayNow = if (desired != null && !desired.isCueOnly) {
                                        desired.shouldPlay
                                    } else {
                                        latestPlaying && !latestIsIdleCue
                                    }
                                    val pct = if (desired != null) {
                                        if (desired.isCueOnly) 0 else desired.volPct
                                    } else if (latestIsIdleCue) 0 else (latestVolume * 100f).toInt().coerceIn(0, 100)
                                    val spd = desired?.speed ?: latestSpeed
                                    val bst = desired?.boost ?: latestBoost
                                    val ult = desired?.ultraMode ?: latestUltra
                                    val ext = desired?.extremeMode ?: latestExtreme
                                    val extInt = desired?.extremeIntensity ?: latestExtremeIntensity
                                    val targetId = desired?.videoId?.takeIf { it.isNotBlank() } ?: ""
                                    evaluateJavascript(
                                        "window.essntSyncOnReady && window.essntSyncOnReady('$targetId', ${if (desired?.isCueOnly == true) "true" else "false"}, ${if (shouldPlayNow) "true" else "false"}, $pct, $spd, $bst, ${if (ult) "true" else "false"}, ${if (ext) "true" else "false"}, $extInt, ${if (latestInteractive) "true" else "false"});",
                                        null
                                    )
                                }
                            }

                            @JavascriptInterface
                            fun onStateChange(ytState: Int) {
                                onStateChangeEx(ytState, false)
                            }

                            @JavascriptInterface
                            fun onStateChangeEx(ytState: Int, fromPlayerControl: Boolean) {
                                mainHandler.post {
                                    if (latestIsOutgoing || latestIsIdleCue) return@post
                                    when (ytState) {
                                        1 -> {
                                            playerErrorCode = 0
                                            latestOnPlaybackError(null)
                                            latestOnPlayingSynced(true)
                                        }
                                        2 -> {
                                            if (fromPlayerControl) {
                                                latestOnPlayingSyncedFromPlayer(false)
                                            } else if (!latestPlaying) {
                                                latestOnPlayingSynced(false)
                                            }
                                        }
                                        0 -> latestOnEnded()
                                    }
                                }
                            }

                            @JavascriptInterface
                            fun onTimeUpdate(curSec: Int, durSec: Int) {
                                mainHandler.post {
                                    if (!latestIsOutgoing && !latestIsIdleCue) {
                                        latestOnProgress(curSec, durSec)
                                    }
                                }
                            }

                            @JavascriptInterface
                            fun onTimeUpdateFloat(curSec: Double, durSec: Double) {
                                mainHandler.post {
                                    if (!latestIsOutgoing && !latestIsIdleCue) {
                                        latestOnProgressFloat(curSec.toFloat(), durSec.toFloat())
                                    }
                                }
                            }

                            @JavascriptInterface
                            fun onTimeUpdateFloatFor(videoId: String, curSec: Double, durSec: Double) {
                                mainHandler.post {
                                    if (!latestIsOutgoing && !latestIsIdleCue) {
                                        latestOnProgressFloatForVideo(videoId, curSec.toFloat(), durSec.toFloat())
                                    }
                                }
                            }

                            @JavascriptInterface
                            fun onEndedFor(videoId: String) {
                                mainHandler.post {
                                    if (!latestIsOutgoing && !latestIsIdleCue) {
                                        latestOnEndedForVideo(videoId)
                                    }
                                }
                            }

                            @JavascriptInterface
                            fun onPlayerError(code: Int) {
                                mainHandler.post {
                                    if (latestIsOutgoing || latestIsIdleCue) return@post
                                    val canFallbackNoCookie = embedAttempt == 0 &&
                                        (code == 153 || code == 152 || code == 150 || code == 101 || code == 5)
                                    if (canFallbackNoCookie) {
                                        embedAttempt = 1
                                        reloadNonce++
                                        playerErrorCode = 0
                                        latestOnPlaybackError(null)
                                    } else {
                                        playerErrorCode = code
                                        latestOnPlaybackError(describeYouTubePlaybackError(code))
                                    }
                                }
                            }
                        },
                        "EssntYtBridge"
                    )
                    acceptTouches = interactive
                    isClickable = interactive
                    isFocusable = interactive
                    isFocusableInTouchMode = interactive
                    tag = "${video.videoId}::$embedAttempt::$reloadNonce"
                    webViewRef = this
                    YouTubeDeckController.attach(deckIndex, this, video.videoId)
                    loadDataWithBaseURL(YT_EMBED_BASE_URL, html, "text/html", "UTF-8", null)
                }
            },
            update = { webView ->
                webViewRef = webView
                webView.keepAliveInBackground = keepAliveInBackground
                webView.acceptTouches = interactive
                webView.isClickable = interactive
                webView.isFocusable = interactive
                webView.isFocusableInTouchMode = interactive
                val prevTag = webView.tag as? String
                val prevParts = prevTag?.split("::")
                val prevEmbedKey = if (prevParts != null && prevParts.size >= 3) "${prevParts[1]}::${prevParts[2]}" else null
                val newEmbedKey = "$embedAttempt::$reloadNonce"
                val expectedTag = "${video.videoId}::$newEmbedKey"
                val desiredForDeck = YouTubeDeckController.desiredState(deckIndex)

                if (prevTag != expectedTag) {
                    webView.tag = expectedTag
                    YouTubeDeckController.attach(deckIndex, webView, video.videoId)
                    val needsFullReload = prevEmbedKey != null && prevEmbedKey != newEmbedKey
                    if (needsFullReload) {
                        webView.loadDataWithBaseURL(YT_EMBED_BASE_URL, html, "text/html", "UTF-8", null)
                    } else {
                        // Avoid sending a duplicate essntLoadVideo/essntCueVideo if Store's
                        // YouTubeDeckController already dispatched the exact command for this video!
                        val alreadyDispatched = desiredForDeck != null &&
                            desiredForDeck.videoId == video.videoId &&
                            desiredForDeck.isCueOnly == isIdleCueDeck
                        if (!alreadyDispatched) {
                            val pct = if (isIdleCueDeck) 0 else (volume * 100f).toInt().coerceIn(0, 100)
                            val safeId = video.videoId.replace(Regex("[^A-Za-z0-9_-]"), "")
                            if (isIdleCueDeck) {
                                webView.evaluateJavascript("window.essntCueVideo && window.essntCueVideo('$safeId');", null)
                            } else {
                                webView.evaluateJavascript(
                                    "window.essntLoadVideo && window.essntLoadVideo('$safeId', ${if (playing) "true" else "false"}, $pct, $playbackSpeed, $volumeBoostFactor, ${if (ultraAudioMode) "true" else "false"}, ${if (extremeMode) "true" else "false"}, $extremeIntensity);",
                                    null
                                )
                            }
                        }
                    }
                } else {
                    YouTubeDeckController.attach(deckIndex, webView, video.videoId)
                }
            },
            onRelease = { webView ->
                YouTubeDeckController.detach(deckIndex, webView)
                webViewRef = null
                runCatching {
                    webView.removeJavascriptInterface("EssntYtBridge")
                    webView.stopLoading()
                    webView.loadUrl("about:blank")
                    webView.destroy()
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (interactive && playerErrorCode != 0) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0A0A0D))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = OnArt.fg, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = describeYouTubePlaybackError(playerErrorCode),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnArt.dim,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(OnArt.fill)
                            .clickable(enabled = !searchingAlt, onClick = onFindAlternate)
                            .padding(horizontal = 12.dp)
                    ) {
                        if (searchingAlt) {
                            CircularProgressIndicator(
                                color = OnArt.fg,
                                strokeWidth = 1.8.dp,
                                modifier = Modifier.size(15.dp)
                            )
                        } else {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = OnArt.fg, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            if (searchingAlt) "Buscando…" else "Otra versión",
                            style = MaterialTheme.typography.labelMedium,
                            color = OnArt.fg,
                            maxLines = 1
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(OnArt.fill)
                            .clickable {
                                playerErrorCode = 0
                                embedAttempt = 0
                                YouTubeDeckController.setPlaying(deckIndex, true)
                                reloadNonce++
                                latestOnPlaybackError(null)
                                latestOnPlayingSynced(true)
                            }
                            .padding(horizontal = 12.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = OnArt.fg, modifier = Modifier.size(16.dp))
                        Text("Reintentar", style = MaterialTheme.typography.labelMedium, color = OnArt.fg, maxLines = 1)
                    }
                    IconButton(
                        onClick = onOpenExternal,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(OnArt.fill)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Abrir en YouTube",
                            tint = OnArt.fg,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun buildYouTubePlayerHtml(
    videoId: String,
    useNoCookie: Boolean,
    startMutedPaused: Boolean = false,
    initialShouldPlay: Boolean = !startMutedPaused,
    initialVolPct: Int = if (startMutedPaused) 0 else 100,
    initialSpeed: Float = 1f,
    initialInteractive: Boolean = false
): String {
    val safeId = videoId.replace(Regex("[^A-Za-z0-9_-]"), "")
    val host = if (useNoCookie) "https://www.youtube-nocookie.com" else "https://www.youtube.com"
    val safePlay = if (startMutedPaused) false else initialShouldPlay
    val safeVol = if (startMutedPaused) 0 else initialVolPct.coerceIn(0, 100)
    return """
        <!DOCTYPE html>
        <html>
          <head>
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0">
            <meta name="referrer" content="strict-origin-when-cross-origin">
            <style>
              html, body { margin: 0; padding: 0; background: transparent; width: 100%; height: 100%; overflow: hidden; }
              #yt-player, #yt-player iframe, iframe { position: fixed; inset: 0; width: 100%; height: 100%; border: 0; background: transparent; }
            </style>
          </head>
          <body>
            <div id="yt-player"></div>
            <script>
              var ytPlayer = null;
              var ytReady = false;
              var apiScriptRetried = false;
              var apiBootedAt = Date.now();
              var expectedVideoId = '$safeId';
              var currentVideoStarted = false;
              var isCueOnly = ${if (startMutedPaused) "true" else "false"};
              var desiredPlaying = ${if (safePlay) "true" else "false"};
              var desiredVolume = $safeVol;
              var desiredBoost = 2.0;
              var desiredUltra = true;
              var desiredExtreme = false;
              var desiredExtremeIntensity = 70;
              var desiredSpeed = $initialSpeed;
              var isInteractive = ${if (initialInteractive) "true" else "false"};
              var pendingSeekSec = null;
              var endedFired = false;
              var loadStartedAt = Date.now();
              var lastCommandPlayAt = 0;
              var lastRecoveryAttemptAt = 0;
              var startupRetryCount = 0;
              var lastObservedPlayerState = -1;
              var lastPlayingAt = 0;
              var crossOriginBlocked = false;
              var embedHost = '$host';
              var embedOrigin = '$YT_EMBED_ORIGIN';

              function currentLoadedVideoId() {
                try {
                  if (ytPlayer && typeof ytPlayer.getVideoData === 'function') {
                    var data = ytPlayer.getVideoData();
                    if (data && data.video_id) return data.video_id;
                  }
                } catch (_) {}
                return '';
              }

              function isMatchingVideo() {
                var activeId = currentLoadedVideoId();
                if (!activeId || !expectedVideoId) return true;
                return activeId === expectedVideoId;
              }

              function notifyState(state, fromPlayerControl) {
                if (!window.EssntYtBridge) return;
                if (window.EssntYtBridge.onStateChangeEx) {
                  window.EssntYtBridge.onStateChangeEx(state, !!fromPlayerControl);
                } else {
                  window.EssntYtBridge.onStateChange(state);
                }
              }

              function emitEndedOnce(explicitVideoId) {
                if (endedFired) return;
                if (!currentVideoStarted) return;
                var vid = explicitVideoId || expectedVideoId;
                if (!isMatchingVideo()) return;
                endedFired = true;
                if (window.EssntYtBridge) {
                  if (window.EssntYtBridge.onEndedFor) {
                    window.EssntYtBridge.onEndedFor(vid);
                  } else {
                    notifyState(0, false);
                  }
                }
              }

              function emitProgress(cur, dur, playerState) {
                if (!window.EssntYtBridge) return;
                if (!isMatchingVideo()) return;
                var activeId = currentLoadedVideoId() || expectedVideoId;
                if (playerState === 1 && cur >= 0.4 && isMatchingVideo()) {
                  currentVideoStarted = true;
                  lastPlayingAt = Date.now();
                }
                if (window.EssntYtBridge.onTimeUpdateFloatFor) {
                  window.EssntYtBridge.onTimeUpdateFloatFor(activeId, cur, dur);
                } else if (window.EssntYtBridge.onTimeUpdateFloat) {
                  window.EssntYtBridge.onTimeUpdateFloat(cur, dur);
                } else {
                  window.EssntYtBridge.onTimeUpdate(Math.floor(cur), Math.floor(dur));
                }
              }

              function applyAudioSettings() {
                if (!ytPlayer || !ytReady) return;
                try {
                  if (typeof ytPlayer.setVolume === 'function') ytPlayer.setVolume(desiredVolume);
                  if (desiredVolume > 0) {
                    if (typeof ytPlayer.unMute === 'function') ytPlayer.unMute();
                  } else {
                    if (typeof ytPlayer.mute === 'function') ytPlayer.mute();
                  }
                  if (typeof ytPlayer.setPlaybackRate === 'function' && desiredSpeed > 0) {
                    ytPlayer.setPlaybackRate(desiredSpeed);
                  }
                } catch (_) {}
                applyBoostBestEffort(desiredBoost, desiredUltra, desiredExtreme, desiredExtremeIntensity);
              }

              function applyBoostBestEffort(boost, ultraMode, extremeMode, extremeIntensity) {
                // Skip immediately after the first cross-origin rejection so 45ms crossfade
                // ticks never throw SecurityErrors or churn GC.
                if (crossOriginBlocked) return;
                try {
                  var frame = document.querySelector('#yt-player iframe') || document.getElementById('yt-player');
                  if (!frame || !frame.contentDocument) {
                    crossOriginBlocked = true;
                    return;
                  }
                  var media = frame.contentDocument.querySelector('video, audio');
                  if (!media) return;
                  if (!media.__essntGain) {
                    var Ctx = window.AudioContext || window.webkitAudioContext;
                    if (!Ctx) return;
                    var ctx = new Ctx();
                    var src = ctx.createMediaElementSource(media);
                    var gain = ctx.createGain();
                    src.connect(gain);
                    gain.connect(ctx.destination);
                    media.__essntGain = gain;
                    media.__essntCtx = ctx;
                  }
                  if (media.__essntCtx && media.__essntCtx.state === 'suspended') {
                    media.__essntCtx.resume();
                  }
                  var normInt = Math.max(0, Math.min(1, (extremeIntensity || 70) / 100));
                  media.__essntGain.gain.value = extremeMode
                    ? (1.6 + normInt * 2.8)
                    : Math.max(0.0, Math.min(ultraMode ? 4.0 : 2.8, boost || 1.0));
                } catch (_) {
                  crossOriginBlocked = true;
                }
              }

              function handlePlayerState(st) {
                var now = Date.now();
                var prevSt = lastObservedPlayerState;
                if (st === 1) {
                  if (!isMatchingVideo()) return;
                  lastObservedPlayerState = 1;
                  lastPlayingAt = now;
                  currentVideoStarted = true;
                  endedFired = false;
                  desiredPlaying = true;
                  startupRetryCount = 0;
                  // Confirm audio is unmuted once playback genuinely starts
                  try {
                    if (desiredVolume > 0 && ytPlayer && typeof ytPlayer.isMuted === 'function' && ytPlayer.isMuted()) {
                      ytPlayer.setVolume(desiredVolume);
                      ytPlayer.unMute();
                    }
                  } catch (_) {}
                  notifyState(1, false);
                } else if (st === 0) {
                  lastObservedPlayerState = 0;
                  emitEndedOnce();
                } else if (st === 2) {
                  var wasActuallyPlaying = (prevSt === 1) || (lastPlayingAt > 0 && now - lastPlayingAt < 2500);
                  lastObservedPlayerState = 2;
                  // Ignore transient PAUSED events fired while YouTube initializes a new video
                  if (!currentVideoStarted && (now - loadStartedAt < 2000)) {
                    return;
                  }
                  if (!desiredPlaying) {
                    if (currentVideoStarted) notifyState(2, false);
                    return;
                  }
                  // If the video was genuinely playing and paused in the foreground (user tap on
                  // YouTube's control or external AudioFocus loss), sync VIBEATS immediately.
                  if (isInteractive && !document.hidden && currentVideoStarted && wasActuallyPlaying &&
                      (now - loadStartedAt > 1500) && (now - lastCommandPlayAt > 1200)) {
                    desiredPlaying = false;
                    notifyState(2, true);
                    return;
                  }
                  // Otherwise allow calm recovery retries for transient relayout/startup stalls.
                  if (now - lastRecoveryAttemptAt > 1200 && startupRetryCount < 3) {
                    lastRecoveryAttemptAt = now;
                    startupRetryCount++;
                    try {
                      if (ytPlayer && ytReady && typeof ytPlayer.playVideo === 'function') ytPlayer.playVideo();
                    } catch (_) {}
                  } else if (isInteractive && !document.hidden && startupRetryCount >= 3) {
                    desiredPlaying = false;
                    notifyState(2, true);
                  }
                } else if (st === 5 || st === -1) {
                  lastObservedPlayerState = st;
                  if (!isCueOnly && desiredPlaying && (now - lastRecoveryAttemptAt > 1200) && startupRetryCount < 3) {
                    lastRecoveryAttemptAt = now;
                    startupRetryCount++;
                    try {
                      if (ytPlayer && ytReady && typeof ytPlayer.playVideo === 'function') ytPlayer.playVideo();
                    } catch (_) {}
                  }
                }
              }

              function createYtPlayer() {
                if (!window.YT || !window.YT.Player || ytPlayer) return;
                ytPlayer = new YT.Player('yt-player', {
                  width: '100%',
                  height: '100%',
                  host: embedHost,
                  videoId: expectedVideoId,
                  playerVars: {
                    autoplay: (!isCueOnly && desiredPlaying) ? 1 : 0,
                    mute: (isCueOnly || desiredVolume <= 0) ? 1 : 0,
                    playsinline: 1,
                    controls: 0,
                    rel: 0,
                    modestbranding: 1,
                    enablejsapi: 1,
                    origin: embedOrigin,
                    widget_referrer: embedOrigin
                  },
                  events: {
                    onReady: function() {
                      ytReady = true;
                      endedFired = false;
                      loadStartedAt = Date.now();
                      applyAudioSettings();
                      if (window.EssntYtBridge) window.EssntYtBridge.onReady();
                      var loadedId = currentLoadedVideoId();
                      if (expectedVideoId && loadedId && loadedId !== expectedVideoId) {
                        if (isCueOnly) {
                          try { ytPlayer.cueVideoById({ videoId: expectedVideoId, startSeconds: 0 }); } catch (_) {}
                        } else if (desiredPlaying) {
                          lastCommandPlayAt = Date.now();
                          try { ytPlayer.loadVideoById({ videoId: expectedVideoId, startSeconds: pendingSeekSec || 0 }); } catch (_) {}
                          pendingSeekSec = null;
                        } else {
                          try { ytPlayer.cueVideoById({ videoId: expectedVideoId, startSeconds: pendingSeekSec || 0 }); } catch (_) {}
                          pendingSeekSec = null;
                        }
                      } else {
                        if (pendingSeekSec !== null && typeof ytPlayer.seekTo === 'function') {
                          try { ytPlayer.seekTo(pendingSeekSec, true); } catch (_) {}
                          pendingSeekSec = null;
                        }
                        if (!isCueOnly && desiredPlaying) {
                          lastCommandPlayAt = Date.now();
                          try { ytPlayer.playVideo(); } catch (_) {}
                        }
                      }
                    },
                    onStateChange: function(e) {
                      if (e && typeof e.data === 'number') handlePlayerState(e.data);
                    },
                    onError: function(e) {
                      if (isCueOnly || !isMatchingVideo()) return;
                      if (window.EssntYtBridge) window.EssntYtBridge.onPlayerError((e && e.data) ? e.data : 150);
                    }
                  }
                });
              }

              function injectYtApi() {
                var s = document.createElement('script');
                s.src = 'https://www.youtube.com/iframe_api';
                s.async = true;
                document.head.appendChild(s);
              }
              window.onYouTubeIframeAPIReady = function() {
                createYtPlayer();
              };
              injectYtApi();

              window.essntSetInteractive = function(flag) {
                isInteractive = !!flag;
              };

              window.essntSyncOnReady = function(targetId, cueOnly, shouldPlay, volPct, speed, boost, ultraMode, extremeMode, extremeIntensity, interactiveFlag) {
                isInteractive = !!interactiveFlag;
                var idChanged = targetId && targetId !== expectedVideoId;
                var playChanged = (!cueOnly && shouldPlay !== desiredPlaying);
                var volChanged = (typeof volPct === 'number' && volPct !== desiredVolume);
                if (targetId) expectedVideoId = targetId;
                isCueOnly = !!cueOnly;
                desiredPlaying = isCueOnly ? false : !!shouldPlay;
                if (typeof volPct === 'number') desiredVolume = volPct;
                if (typeof speed === 'number') desiredSpeed = speed;
                if (typeof boost === 'number') desiredBoost = boost;
                if (typeof ultraMode === 'boolean') desiredUltra = ultraMode;
                if (typeof extremeMode === 'boolean') desiredExtreme = extremeMode;
                if (typeof extremeIntensity === 'number') desiredExtremeIntensity = extremeIntensity;

                if (idChanged) {
                  currentVideoStarted = false;
                  lastObservedPlayerState = -1;
                  lastPlayingAt = 0;
                  endedFired = false;
                  startupRetryCount = 0;
                  loadStartedAt = Date.now();
                  if (ytPlayer && ytReady) {
                    applyAudioSettings();
                    if (isCueOnly) {
                      try { ytPlayer.cueVideoById({ videoId: expectedVideoId, startSeconds: 0 }); } catch (_) {}
                    } else {
                      lastCommandPlayAt = Date.now();
                      try { ytPlayer.loadVideoById({ videoId: expectedVideoId, startSeconds: 0 }); } catch (_) {}
                    }
                  }
                } else {
                  if (volChanged) applyAudioSettings();
                  if (playChanged && ytPlayer && ytReady) {
                    try {
                      if (desiredPlaying) {
                        lastCommandPlayAt = Date.now();
                        ytPlayer.playVideo();
                      } else {
                        ytPlayer.pauseVideo();
                      }
                    } catch (_) {}
                  }
                }
              };

              window.essntCueVideo = function(videoId) {
                expectedVideoId = videoId;
                isCueOnly = true;
                currentVideoStarted = false;
                lastObservedPlayerState = -1;
                lastPlayingAt = 0;
                desiredPlaying = false;
                desiredVolume = 0;
                endedFired = false;
                pendingSeekSec = null;
                startupRetryCount = 0;
                loadStartedAt = Date.now();
                try {
                  if (ytPlayer && ytReady && typeof ytPlayer.cueVideoById === 'function') {
                    ytPlayer.mute();
                    ytPlayer.setVolume(0);
                    ytPlayer.cueVideoById({ videoId: videoId, startSeconds: 0 });
                  }
                } catch (_) {}
              };

              window.essntLoadVideo = function(videoId, shouldPlay, volPct, speed, boost, ultraMode, extremeMode, extremeIntensity) {
                var sameVideo = (videoId === expectedVideoId && !isCueOnly);
                expectedVideoId = videoId;
                isCueOnly = false;
                desiredPlaying = !!shouldPlay;
                desiredVolume = (typeof volPct === 'number') ? volPct : desiredVolume;
                desiredSpeed = (typeof speed === 'number') ? speed : desiredSpeed;
                desiredBoost = (typeof boost === 'number') ? boost : desiredBoost;
                if (typeof ultraMode === 'boolean') desiredUltra = ultraMode;
                if (typeof extremeMode === 'boolean') desiredExtreme = extremeMode;
                if (typeof extremeIntensity === 'number') desiredExtremeIntensity = extremeIntensity;
                endedFired = false;
                startupRetryCount = 0;
                lastCommandPlayAt = Date.now();
                loadStartedAt = Date.now();
                if (!sameVideo) {
                  currentVideoStarted = false;
                  lastObservedPlayerState = -1;
                  lastPlayingAt = 0;
                  pendingSeekSec = null;
                }
                if (!ytPlayer || !ytReady) return;
                try {
                  applyAudioSettings();
                  var loadedId = currentLoadedVideoId();
                  var st = typeof ytPlayer.getPlayerState === 'function' ? ytPlayer.getPlayerState() : -1;
                  var curTime = typeof ytPlayer.getCurrentTime === 'function' ? (ytPlayer.getCurrentTime() || 0) : 0;
                  if (loadedId === videoId && ((sameVideo && (st === 1 || st === 2 || st === 3)) || (st === 5 && curTime < 1.0))) {
                    if (desiredPlaying && st !== 1) ytPlayer.playVideo();
                    else if (!desiredPlaying && st === 1) ytPlayer.pauseVideo();
                    return;
                  }
                  if (desiredPlaying && typeof ytPlayer.loadVideoById === 'function') {
                    ytPlayer.loadVideoById({ videoId: videoId, startSeconds: 0 });
                  } else if (!desiredPlaying && typeof ytPlayer.cueVideoById === 'function') {
                    ytPlayer.cueVideoById({ videoId: videoId, startSeconds: 0 });
                  }
                } catch (_) {}
              };

              window.essntSetPlaying = function(shouldPlay) {
                desiredPlaying = !!shouldPlay;
                if (shouldPlay) isCueOnly = false;
                startupRetryCount = 0;
                if (shouldPlay) lastCommandPlayAt = Date.now();
                if (!ytPlayer || !ytReady) return;
                try {
                  if (shouldPlay) {
                    if (desiredVolume > 0) {
                      if (typeof ytPlayer.setVolume === 'function') ytPlayer.setVolume(desiredVolume);
                      if (typeof ytPlayer.unMute === 'function') ytPlayer.unMute();
                    }
                    if (typeof ytPlayer.playVideo === 'function') ytPlayer.playVideo();
                  } else {
                    if (typeof ytPlayer.pauseVideo === 'function') ytPlayer.pauseVideo();
                  }
                } catch (_) {}
              };

              window.essntSetVolume = function(volPct, boost, ultraMode, extremeMode, extremeIntensity) {
                desiredVolume = volPct;
                if (typeof boost === 'number') desiredBoost = boost;
                if (typeof ultraMode === 'boolean') desiredUltra = ultraMode;
                if (typeof extremeMode === 'boolean') desiredExtreme = extremeMode;
                if (typeof extremeIntensity === 'number') desiredExtremeIntensity = extremeIntensity;
                applyAudioSettings();
              };

              window.essntSetSpeed = function(speed) {
                desiredSpeed = speed;
                try {
                  if (ytPlayer && ytReady && typeof ytPlayer.setPlaybackRate === 'function') {
                    ytPlayer.setPlaybackRate(speed);
                  }
                } catch (_) {}
              };

              window.essntSeekTo = function(sec) {
                endedFired = false;
                if (!ytPlayer || !ytReady) {
                  pendingSeekSec = sec;
                  return;
                }
                try {
                  if (typeof ytPlayer.seekTo === 'function') ytPlayer.seekTo(sec, true);
                  var d = (typeof ytPlayer.getDuration === 'function') ? (ytPlayer.getDuration() || 0) : 0;
                  var curSt = (typeof ytPlayer.getPlayerState === 'function') ? ytPlayer.getPlayerState() : -1;
                  if (d > 0) emitProgress(sec, d, curSt);
                } catch (_) {}
              };

              // High-precision 100ms polling loop (10 Hz) for real-time progress and fluid lyrics sync.
              setInterval(function() {
                if (!window.EssntYtBridge) return;
                var now = Date.now();
                if (!ytPlayer && (!window.YT || !window.YT.Player)) {
                  if (!apiScriptRetried && (now - apiBootedAt > 4000)) {
                    apiScriptRetried = true;
                    injectYtApi();
                  }
                  return;
                }
                if (!ytPlayer && window.YT && window.YT.Player) {
                  createYtPlayer();
                  return;
                }
                if (!ytPlayer || !ytReady) return;
                try {
                  var st = typeof ytPlayer.getPlayerState === 'function' ? ytPlayer.getPlayerState() : -1;
                  if (st === 0) {
                    emitEndedOnce();
                    return;
                  }
                  if (!isMatchingVideo()) return;
                  if (!isCueOnly && desiredPlaying && (st === 5 || st === -1) &&
                      (now - lastRecoveryAttemptAt > 1500)) {
                    if (startupRetryCount < 3) {
                      lastRecoveryAttemptAt = now;
                      startupRetryCount++;
                      try { ytPlayer.playVideo(); } catch (_) {}
                    } else if (isInteractive && !document.hidden) {
                      desiredPlaying = false;
                      notifyState(2, true);
                    }
                  }
                  if (typeof ytPlayer.getCurrentTime === 'function' && typeof ytPlayer.getDuration === 'function') {
                    var c = ytPlayer.getCurrentTime() || 0;
                    var d = ytPlayer.getDuration() || 0;
                    if (d > 0) {
                      emitProgress(c, d, st);
                      if (currentVideoStarted && desiredPlaying && st === 1 && d > 3 && c >= d - 0.25) {
                        emitEndedOnce();
                      }
                    }
                  }
                } catch (_) {}
              }, 100);
            </script>
          </body>
        </html>
    """.trimIndent()
}
