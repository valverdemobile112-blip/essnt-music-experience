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
        if (alpha < 0.05f) return false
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

    val useNoCookie = embedAttempt >= 1
    val html = remember(video.videoId, reloadNonce, useNoCookie, isIdleCueDeck) {
        buildYouTubePlayerHtml(video.videoId, useNoCookie = useNoCookie, startMutedPaused = isIdleCueDeck)
    }

    LaunchedEffect(keepAliveInBackground, webViewRef) {
        webViewRef?.keepAliveInBackground = keepAliveInBackground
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

    LaunchedEffect(playing, isIdleCueDeck, webViewRef) {
        if (isIdleCueDeck) return@LaunchedEffect
        val wv = webViewRef ?: return@LaunchedEffect
        runCatching { wv.evaluateJavascript("window.essntSetPlaying(${if (playing) "true" else "false"});", null) }
    }

    LaunchedEffect(volume, volumeBoostFactor, ultraAudioMode, extremeMode, extremeIntensity, isIdleCueDeck, webViewRef) {
        if (isIdleCueDeck) return@LaunchedEffect
        val wv = webViewRef ?: return@LaunchedEffect
        val pct = (volume * 100f).toInt().coerceIn(0, 100)
        runCatching {
            wv.evaluateJavascript(
                "window.essntSetVolume($pct, $volumeBoostFactor, ${if (ultraAudioMode) "true" else "false"}, ${if (extremeMode) "true" else "false"}, $extremeIntensity);",
                null
            )
        }
    }

    LaunchedEffect(playbackSpeed, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        runCatching { wv.evaluateJavascript("window.essntSetSpeed($playbackSpeed);", null) }
    }

    LaunchedEffect(seekSerial, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (seekSerial != lastHandledSeek && seekSerial > 0L) {
            lastHandledSeek = seekSerial
            runCatching { wv.evaluateJavascript("window.essntSeekTo($seekTargetSec);", null) }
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
                                    val desired = YouTubeDeckController.desiredState(deckIndex)
                                    val targetId = desired?.videoId?.takeIf { it.isNotBlank() }
                                    val shouldPlayNow = if (desired != null) {
                                        desired.shouldPlay && !desired.isCueOnly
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
                                    if (targetId != null && !desired!!.isCueOnly) {
                                        evaluateJavascript(
                                            "window.essntLoadVideo('$targetId', ${if (shouldPlayNow) "true" else "false"}, $pct, $spd, $bst, ${if (ult) "true" else "false"}, ${if (ext) "true" else "false"}, $extInt);",
                                            null
                                        )
                                    } else if (targetId != null && desired!!.isCueOnly) {
                                        evaluateJavascript("window.essntCueVideo('$targetId');", null)
                                    } else {
                                        evaluateJavascript(
                                            "window.essntInitState(${if (shouldPlayNow) "true" else "false"}, $pct, $spd, $bst, ${if (ult) "true" else "false"}, ${if (ext) "true" else "false"}, $extInt);",
                                            null
                                        )
                                    }
                                }
                            }

                            @JavascriptInterface
                            fun onStateChange(ytState: Int) {
                                mainHandler.post {
                                    if (latestIsOutgoing || latestIsIdleCue) return@post
                                    when (ytState) {
                                        1 -> {
                                            playerErrorCode = 0
                                            latestOnPlaybackError(null)
                                            latestOnPlayingSynced(true)
                                        }
                                        2 -> {
                                            if (!latestPlaying) {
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
                    tag = "${video.videoId}::$embedAttempt::$reloadNonce"
                    webViewRef = this
                    YouTubeDeckController.attach(deckIndex, this, video.videoId)
                    loadDataWithBaseURL(YT_EMBED_BASE_URL, html, "text/html", "UTF-8", null)
                }
            },
            update = { webView ->
                webViewRef = webView
                webView.keepAliveInBackground = keepAliveInBackground
                val prevTag = webView.tag as? String
                val prevParts = prevTag?.split("::")
                val prevEmbedKey = if (prevParts != null && prevParts.size >= 3) "${prevParts[1]}::${prevParts[2]}" else null
                val newEmbedKey = "$embedAttempt::$reloadNonce"
                val expectedTag = "${video.videoId}::$newEmbedKey"
                val prevVideoId = YouTubeDeckController.currentVideoId(deckIndex)

                if (prevTag != expectedTag) {
                    webView.tag = expectedTag
                    YouTubeDeckController.attach(deckIndex, webView, video.videoId)
                    val needsFullReload = prevEmbedKey != null && prevEmbedKey != newEmbedKey
                    if (needsFullReload) {
                        webView.loadDataWithBaseURL(YT_EMBED_BASE_URL, html, "text/html", "UTF-8", null)
                    } else {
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

private fun buildYouTubePlayerHtml(videoId: String, useNoCookie: Boolean, startMutedPaused: Boolean = false): String {
    val safeId = videoId.replace(Regex("[^A-Za-z0-9_-]"), "")
    val host = if (useNoCookie) "https://www.youtube-nocookie.com" else "https://www.youtube.com"
    val encodedOrigin = Uri.encode(YT_EMBED_ORIGIN)
    val autoFlag = if (startMutedPaused) "0" else "1"
    val iframeSrc = "$host/embed/$safeId?enablejsapi=1&autoplay=$autoFlag&mute=1&playsinline=1&controls=0&rel=0&modestbranding=1&origin=$encodedOrigin&widget_referrer=$encodedOrigin"
    return """
        <!DOCTYPE html>
        <html>
          <head>
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0">
            <meta name="referrer" content="strict-origin-when-cross-origin">
            <style>
              html, body { margin: 0; padding: 0; background: transparent; width: 100%; height: 100%; overflow: hidden; }
              #yt-frame { position: fixed; inset: 0; width: 100%; height: 100%; border: 0; background: transparent; }
            </style>
          </head>
          <body>
            <iframe
              id="yt-frame"
              src="$iframeSrc"
              allow="autoplay; encrypted-media; fullscreen; picture-in-picture"
              referrerpolicy="strict-origin-when-cross-origin"
              frameborder="0"
              allowfullscreen>
            </iframe>
            <script>
              var ytPlayer = null;
              var ytReady = false;
              var expectedVideoId = '$safeId';
              var currentVideoStarted = false;
              var desiredPlaying = ${if (startMutedPaused) "false" else "true"};
              var desiredVolume = ${if (startMutedPaused) "0" else "100"};
              var desiredBoost = 2.0;
              var desiredUltra = true;
              var desiredExtreme = false;
              var desiredExtremeIntensity = 70;
              var desiredSpeed = 1.0;
              var endedFired = false;
              var embedOriginParam = '&origin=$encodedOrigin&widget_referrer=$encodedOrigin';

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
                    window.EssntYtBridge.onStateChange(0);
                  }
                }
              }

              function emitProgress(cur, dur) {
                if (!window.EssntYtBridge) return;
                if (!isMatchingVideo()) return;
                var activeId = currentLoadedVideoId() || expectedVideoId;
                if (cur >= 0.4 && isMatchingVideo()) {
                  currentVideoStarted = true;
                }
                if (window.EssntYtBridge.onTimeUpdateFloatFor) {
                  window.EssntYtBridge.onTimeUpdateFloatFor(activeId, cur, dur);
                } else if (window.EssntYtBridge.onTimeUpdateFloat) {
                  window.EssntYtBridge.onTimeUpdateFloat(cur, dur);
                } else {
                  window.EssntYtBridge.onTimeUpdate(Math.floor(cur), Math.floor(dur));
                }
              }

              function sendCmd(func, args) {
                var frame = document.getElementById('yt-frame');
                if (!frame || !frame.contentWindow) return;
                try {
                  frame.contentWindow.postMessage(JSON.stringify({
                    event: 'command',
                    func: func,
                    args: args || ''
                  }), '*');
                } catch (_) {}
              }

              function makeSoftClipCurve(amount) {
                var n = 256;
                var curve = new Float32Array(n);
                var k = Math.max(0.5, amount || 2.0);
                for (var i = 0; i < n; i++) {
                  var x = (i * 2) / n - 1;
                  curve[i] = ((1 + k) * x) / (1 + k * Math.abs(x));
                }
                return curve;
              }

              function applyBoostBestEffort(boost, ultraMode, extremeMode, extremeIntensity) {
                try {
                  var frame = document.getElementById('yt-frame');
                  if (!frame || !frame.contentDocument) return;
                  var media = frame.contentDocument.querySelector('video, audio');
                  if (!media) return;
                  if (!media.__essntGain) {
                    var Ctx = window.AudioContext || window.webkitAudioContext;
                    if (!Ctx) return;
                    var ctx = new Ctx();
                    var src = ctx.createMediaElementSource(media);
                    var highPass = typeof ctx.createBiquadFilter === 'function' ? ctx.createBiquadFilter() : null;
                    var lowShelf = typeof ctx.createBiquadFilter === 'function' ? ctx.createBiquadFilter() : null;
                    var midPeak = typeof ctx.createBiquadFilter === 'function' ? ctx.createBiquadFilter() : null;
                    var highShelf = typeof ctx.createBiquadFilter === 'function' ? ctx.createBiquadFilter() : null;
                    var gain = ctx.createGain();
                    var comp = typeof ctx.createDynamicsCompressor === 'function' ? ctx.createDynamicsCompressor() : null;
                    var shaper = typeof ctx.createWaveShaper === 'function' ? ctx.createWaveShaper() : null;

                    if (highPass) { highPass.type = 'highpass'; highPass.frequency.value = 32; }
                    if (lowShelf) { lowShelf.type = 'lowshelf'; lowShelf.frequency.value = 90; lowShelf.gain.value = 0; }
                    if (midPeak) { midPeak.type = 'peaking'; midPeak.frequency.value = 2800; midPeak.Q.value = 1.1; midPeak.gain.value = 0; }
                    if (highShelf) { highShelf.type = 'highshelf'; highShelf.frequency.value = 10000; highShelf.gain.value = 0; }
                    if (comp) {
                      comp.threshold.value = -14;
                      comp.knee.value = 12;
                      comp.ratio.value = 4;
                      comp.attack.value = 0.003;
                      comp.release.value = 0.14;
                    }
                    if (shaper) {
                      shaper.curve = makeSoftClipCurve(2.2);
                      shaper.oversample = '2x';
                    }

                    var node = src;
                    if (highPass) { node.connect(highPass); node = highPass; }
                    if (lowShelf) { node.connect(lowShelf); node = lowShelf; }
                    if (midPeak) { node.connect(midPeak); node = midPeak; }
                    if (highShelf) { node.connect(highShelf); node = highShelf; }
                    node.connect(gain);
                    node = gain;
                    if (comp) { node.connect(comp); node = comp; }
                    if (shaper) { node.connect(shaper); node = shaper; }
                    node.connect(ctx.destination);

                    media.__essntGain = gain;
                    media.__essntCtx = ctx;
                    media.__essntLow = lowShelf;
                    media.__essntMid = midPeak;
                    media.__essntHigh = highShelf;
                    media.__essntComp = comp;
                    media.__essntShaper = shaper;
                  }
                  if (media.__essntCtx && media.__essntCtx.state === 'suspended') {
                    media.__essntCtx.resume();
                  }
                  var normInt = Math.max(0, Math.min(1, (extremeIntensity || 70) / 100));
                  if (extremeMode) {
                    if (media.__essntLow) media.__essntLow.gain.value = 4.5 + normInt * 6.0;
                    if (media.__essntMid) media.__essntMid.gain.value = 2.0 + normInt * 3.0;
                    if (media.__essntHigh) media.__essntHigh.gain.value = 2.5 + normInt * 4.0;
                    if (media.__essntComp) {
                      media.__essntComp.threshold.value = -16 - normInt * 10;
                      media.__essntComp.ratio.value = 4 + normInt * 4;
                    }
                    if (media.__essntShaper) media.__essntShaper.curve = makeSoftClipCurve(1.8 + normInt * 2.2);
                    media.__essntGain.gain.value = 1.6 + normInt * 2.8;
                  } else {
                    if (media.__essntLow) media.__essntLow.gain.value = ultraMode ? 3.5 : 1.0;
                    if (media.__essntMid) media.__essntMid.gain.value = ultraMode ? 1.5 : 0.0;
                    if (media.__essntHigh) media.__essntHigh.gain.value = ultraMode ? 3.0 : 0.5;
                    if (media.__essntComp) {
                      media.__essntComp.threshold.value = -10;
                      media.__essntComp.ratio.value = 2.8;
                    }
                    media.__essntGain.gain.value = Math.max(0.0, Math.min(ultraMode ? 4.0 : 2.8, boost || 1.0));
                  }
                } catch (_) {}
              }

              function applyDesiredState() {
                try {
                  // Set target volume FIRST while muted so incoming crossfade decks never pop at 100%
                  if (ytPlayer && typeof ytPlayer.setVolume === 'function') ytPlayer.setVolume(desiredVolume);
                  else sendCmd('setVolume', [desiredVolume]);
                  if (desiredVolume > 0) {
                    if (ytPlayer && typeof ytPlayer.unMute === 'function') ytPlayer.unMute();
                    else sendCmd('unMute', []);
                  } else {
                    if (ytPlayer && typeof ytPlayer.mute === 'function') ytPlayer.mute();
                    else sendCmd('mute', []);
                  }
                  if (ytPlayer && typeof ytPlayer.setPlaybackRate === 'function') ytPlayer.setPlaybackRate(desiredSpeed);
                  else sendCmd('setPlaybackRate', [desiredSpeed]);
                  applyBoostBestEffort(desiredBoost, desiredUltra, desiredExtreme, desiredExtremeIntensity);
                  if (desiredPlaying) {
                    if (ytPlayer && typeof ytPlayer.playVideo === 'function') {
                      try { ytPlayer.playVideo(); } catch (_) {}
                    }
                    sendCmd('playVideo', []);
                  } else {
                    if (ytPlayer && typeof ytPlayer.pauseVideo === 'function') {
                      try { ytPlayer.pauseVideo(); } catch (_) {}
                    }
                    sendCmd('pauseVideo', []);
                  }
                } catch (_) {}
              }

              var playWatchdogAt = 0;

              var tag = document.createElement('script');
              tag.src = "https://www.youtube.com/iframe_api";
              document.head.appendChild(tag);

              function onYouTubeIframeAPIReady() {
                ytPlayer = new YT.Player('yt-frame', {
                  events: {
                    onReady: function() {
                      ytReady = true;
                      endedFired = false;
                      if (window.EssntYtBridge) window.EssntYtBridge.onReady();
                      var loadedId = currentLoadedVideoId();
                      if (expectedVideoId && (!loadedId || loadedId !== expectedVideoId)) {
                        if (desiredPlaying && typeof ytPlayer.loadVideoById === 'function') {
                          ytPlayer.loadVideoById({ videoId: expectedVideoId, startSeconds: 0 });
                        } else if (!desiredPlaying && typeof ytPlayer.cueVideoById === 'function') {
                          ytPlayer.cueVideoById({ videoId: expectedVideoId, startSeconds: 0 });
                        }
                      }
                      applyDesiredState();
                      setTimeout(applyDesiredState, 150);
                      setTimeout(applyDesiredState, 500);
                    },
                    onStateChange: function(e) {
                      if (e.data === 1 && isMatchingVideo()) {
                        currentVideoStarted = true;
                        endedFired = false;
                        if (window.EssntYtBridge) window.EssntYtBridge.onStateChange(1);
                      }
                      if (e.data === 0) {
                        emitEndedOnce();
                      } else if (e.data === 2) {
                        if (desiredPlaying) {
                          try { ytPlayer.playVideo(); } catch (_) { sendCmd('playVideo', []); }
                        } else if (currentVideoStarted && window.EssntYtBridge) {
                          window.EssntYtBridge.onStateChange(2);
                        }
                      } else if (e.data === 5 || e.data === -1) {
                        if (desiredPlaying) {
                          try { ytPlayer.playVideo(); } catch (_) { sendCmd('playVideo', []); }
                        }
                      }
                    },
                    onError: function(e) {
                      if (window.EssntYtBridge) window.EssntYtBridge.onPlayerError(e.data || 150);
                    }
                  }
                });
              }

              window.addEventListener('message', function(event) {
                if (!window.EssntYtBridge || !event || typeof event.data !== 'string') return;
                if (event.origin && event.origin.indexOf('youtube') === -1) return;
                try {
                  var msg = JSON.parse(event.data);
                  if (msg.event === 'onError' && typeof msg.info === 'number') {
                    window.EssntYtBridge.onPlayerError(msg.info);
                  } else if (msg.event === 'onStateChange' && typeof msg.info === 'number') {
                    var st = msg.info;
                    if (st === 1 && isMatchingVideo()) {
                      currentVideoStarted = true;
                      endedFired = false;
                      window.EssntYtBridge.onStateChange(1);
                    } else if (st === 0) {
                      emitEndedOnce();
                    } else if (st === 2) {
                      if (desiredPlaying) {
                        try { ytPlayer.playVideo(); } catch (_) { sendCmd('playVideo', []); }
                      } else if (currentVideoStarted) {
                        window.EssntYtBridge.onStateChange(2);
                      }
                    } else if (st === 5 || st === -1) {
                      if (desiredPlaying) {
                        try { ytPlayer.playVideo(); } catch (_) { sendCmd('playVideo', []); }
                      }
                    }
                  } else if (msg.event === 'infoDelivery' && msg.info) {
                    if (typeof msg.info.playerState === 'number') {
                      var ps = msg.info.playerState;
                      if (ps === 1 && isMatchingVideo()) {
                        currentVideoStarted = true;
                        endedFired = false;
                        window.EssntYtBridge.onStateChange(1);
                      } else if (ps === 0) {
                        emitEndedOnce();
                      } else if (ps === 2) {
                        if (desiredPlaying) {
                          try { ytPlayer.playVideo(); } catch (_) { sendCmd('playVideo', []); }
                        } else if (currentVideoStarted) {
                          window.EssntYtBridge.onStateChange(2);
                        }
                      } else if (ps === 5 || ps === -1) {
                        if (desiredPlaying) {
                          try { ytPlayer.playVideo(); } catch (_) { sendCmd('playVideo', []); }
                        }
                      }
                    }
                    if (typeof msg.info.currentTime === 'number' && typeof msg.info.duration === 'number' && msg.info.duration > 0) {
                      emitProgress(msg.info.currentTime, msg.info.duration);
                      if (currentVideoStarted && msg.info.duration > 3 && msg.info.currentTime >= msg.info.duration - 0.30) {
                        emitEndedOnce();
                      }
                    }
                  }
                } catch (_) {}
              });

              window.essntInitState = function(shouldPlay, volPct, speed, boost, ultraMode, extremeMode, extremeIntensity) {
                desiredPlaying = shouldPlay;
                desiredVolume = volPct;
                desiredSpeed = speed;
                desiredBoost = boost || 1.0;
                if (typeof ultraMode === 'boolean') desiredUltra = ultraMode;
                if (typeof extremeMode === 'boolean') desiredExtreme = extremeMode;
                if (typeof extremeIntensity === 'number') desiredExtremeIntensity = extremeIntensity;
                endedFired = false;
                applyDesiredState();
              };

              window.essntCueVideo = function(videoId) {
                expectedVideoId = videoId;
                currentVideoStarted = false;
                desiredPlaying = false;
                desiredVolume = 0;
                endedFired = false;
                try {
                  if (ytPlayer && ytReady && typeof ytPlayer.cueVideoById === 'function') {
                    ytPlayer.mute();
                    ytPlayer.setVolume(0);
                    ytPlayer.cueVideoById({ videoId: videoId, startSeconds: 0 });
                    return;
                  }
                } catch (_) {}
              };

              window.essntLoadVideo = function(videoId, shouldPlay, volPct, speed, boost, ultraMode, extremeMode, extremeIntensity) {
                expectedVideoId = videoId;
                currentVideoStarted = false;
                desiredPlaying = shouldPlay;
                desiredVolume = volPct;
                desiredSpeed = speed;
                desiredBoost = boost || 1.0;
                if (typeof ultraMode === 'boolean') desiredUltra = ultraMode;
                if (typeof extremeMode === 'boolean') desiredExtreme = extremeMode;
                if (typeof extremeIntensity === 'number') desiredExtremeIntensity = extremeIntensity;
                endedFired = false;
                playWatchdogAt = Date.now();
                try {
                  if (ytPlayer && ytReady && typeof ytPlayer.loadVideoById === 'function') {
                    var curData = typeof ytPlayer.getVideoData === 'function' ? ytPlayer.getVideoData() : null;
                    var st = typeof ytPlayer.getPlayerState === 'function' ? ytPlayer.getPlayerState() : -1;
                    // Reuse only when the exact requested video is playing/paused/buffering or cued cleanly
                    if (curData && curData.video_id === videoId && (st === 1 || st === 2 || st === 3 || st === 5)) {
                      applyDesiredState();
                      setTimeout(applyDesiredState, 180);
                      return;
                    }
                    ytPlayer.setVolume(desiredVolume);
                    if (desiredVolume > 0) ytPlayer.unMute(); else ytPlayer.mute();
                    ytPlayer.loadVideoById({ videoId: videoId, startSeconds: 0 });
                    setTimeout(applyDesiredState, 120);
                    setTimeout(applyDesiredState, 400);
                    setTimeout(applyDesiredState, 1100);
                    return;
                  }
                } catch (_) {}
                // If YT.Player isn't ready yet, onReady will immediately apply desiredPlaying & expectedVideoId.
              };

              window.essntSetPlaying = function(shouldPlay) {
                desiredPlaying = shouldPlay;
                try {
                  if (ytPlayer && ytReady) {
                    if (shouldPlay) {
                      if (desiredVolume > 0 && typeof ytPlayer.unMute === 'function') ytPlayer.unMute();
                      if (typeof ytPlayer.playVideo === 'function') ytPlayer.playVideo();
                      sendCmd('playVideo', []);
                    } else {
                      if (typeof ytPlayer.pauseVideo === 'function') ytPlayer.pauseVideo();
                      sendCmd('pauseVideo', []);
                    }
                  } else {
                    sendCmd(shouldPlay ? 'playVideo' : 'pauseVideo', []);
                  }
                } catch (_) {
                  sendCmd(shouldPlay ? 'playVideo' : 'pauseVideo', []);
                }
              };

              window.essntSetVolume = function(volPct, boost, ultraMode, extremeMode, extremeIntensity) {
                desiredVolume = volPct;
                if (typeof boost === 'number') desiredBoost = boost;
                if (typeof ultraMode === 'boolean') desiredUltra = ultraMode;
                if (typeof extremeMode === 'boolean') desiredExtreme = extremeMode;
                if (typeof extremeIntensity === 'number') desiredExtremeIntensity = extremeIntensity;
                try {
                  if (ytPlayer && ytReady && typeof ytPlayer.setVolume === 'function') {
                    ytPlayer.setVolume(volPct);
                    if (volPct > 0 && typeof ytPlayer.unMute === 'function') ytPlayer.unMute();
                    else if (volPct <= 0 && typeof ytPlayer.mute === 'function') ytPlayer.mute();
                  } else {
                    sendCmd('setVolume', [volPct]);
                    sendCmd(volPct > 0 ? 'unMute' : 'mute', []);
                  }
                } catch (_) {
                  sendCmd('setVolume', [volPct]);
                  sendCmd(volPct > 0 ? 'unMute' : 'mute', []);
                }
                applyBoostBestEffort(desiredBoost, desiredUltra, desiredExtreme, desiredExtremeIntensity);
              };

              window.essntSetSpeed = function(speed) {
                desiredSpeed = speed;
                try {
                  if (ytPlayer && ytReady && typeof ytPlayer.setPlaybackRate === 'function') ytPlayer.setPlaybackRate(speed);
                  else sendCmd('setPlaybackRate', [speed]);
                } catch (_) {
                  sendCmd('setPlaybackRate', [speed]);
                }
              };

              window.essntSeekTo = function(sec) {
                endedFired = false;
                try {
                  if (ytPlayer && typeof ytPlayer.seekTo === 'function') ytPlayer.seekTo(sec, true);
                  else sendCmd('seekTo', [sec, true]);
                  if (window.EssntYtBridge && ytPlayer && typeof ytPlayer.getDuration === 'function') {
                    var d = ytPlayer.getDuration() || 0;
                    if (d > 0) emitProgress(sec, d);
                  }
                } catch (_) {
                  sendCmd('seekTo', [sec, true]);
                }
              };

              var lastInfoDeliveryAt = 0;
              var listenTick = 0;
              function pingListening() {
                var frame = document.getElementById('yt-frame');
                if (!frame || !frame.contentWindow) return;
                try {
                  frame.contentWindow.postMessage(JSON.stringify({ event: 'listening', id: 1, channel: 'widget' }), '*');
                } catch (_) {}
              }

              setInterval(function() {
                if (!window.EssntYtBridge) return;
                listenTick++;
                var now = Date.now();
                if (!ytReady || now - lastInfoDeliveryAt > 2000) {
                  if (listenTick % 5 === 0) pingListening();
                }
                if (!ytPlayer) return;
                try {
                  var st = typeof ytPlayer.getPlayerState === 'function' ? ytPlayer.getPlayerState() : -1;
                  if (st === 0) {
                    emitEndedOnce();
                    return;
                  }
                  if (!isMatchingVideo()) return;
                  if (desiredPlaying && (st === 2 || st === 5 || st === -1) && (now - playWatchdogAt > 400)) {
                    playWatchdogAt = now;
                    try { ytPlayer.playVideo(); } catch (_) { sendCmd('playVideo', []); }
                    if (desiredVolume > 0) {
                      try { ytPlayer.unMute(); } catch (_) { sendCmd('unMute', []); }
                    }
                  }
                  if (desiredPlaying && st !== 1 && st !== 3 && (now - playWatchdogAt > 750) && (listenTick % 2 === 0)) {
                    applyDesiredState();
                  }
                  if (desiredPlaying && !ytReady && (now - playWatchdogAt > 500) && (listenTick % 3 === 0)) {
                    sendCmd('playVideo', []);
                    if (desiredVolume > 0) sendCmd('unMute', []);
                  }
                  if (typeof ytPlayer.getCurrentTime === 'function' && typeof ytPlayer.getDuration === 'function') {
                    var c = ytPlayer.getCurrentTime() || 0;
                    var d = ytPlayer.getDuration() || 0;
                    if (d > 0) {
                      lastInfoDeliveryAt = now;
                      emitProgress(c, d);
                      if (currentVideoStarted && d > 3 && c >= d - 0.30 && (st === 1 || st === 2)) {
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
