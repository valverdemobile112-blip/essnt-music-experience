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
    private val mainHandler = Handler(Looper.getMainLooper())
    private val decks = arrayOfNulls<java.lang.ref.WeakReference<WebView>>(2)
    private val deckVideoIds = arrayOfNulls<String>(2)

    fun attach(deck: Int, webView: WebView, videoId: String?) {
        if (deck !in 0..1) return
        decks[deck] = java.lang.ref.WeakReference(webView)
        deckVideoIds[deck] = videoId
    }

    fun detach(deck: Int, webView: WebView) {
        if (deck !in 0..1) return
        if (decks[deck]?.get() === webView) {
            decks[deck] = null
            deckVideoIds[deck] = null
        }
    }

    fun currentVideoId(deck: Int): String? = if (deck in 0..1) deckVideoIds[deck] else null

    fun loadVideo(
        deck: Int,
        videoId: String,
        shouldPlay: Boolean,
        volPct: Int,
        speed: Float,
        boost: Float,
        ultraMode: Boolean
    ) {
        if (deck !in 0..1) return
        val safeId = videoId.replace(Regex("[^A-Za-z0-9_-]"), "")
        if (safeId.isBlank()) return
        deckVideoIds[deck] = safeId
        runJs(
            deck,
            "window.essntLoadVideo && window.essntLoadVideo('$safeId', ${if (shouldPlay) "true" else "false"}, ${volPct.coerceIn(0, 100)}, $speed, $boost, ${if (ultraMode) "true" else "false"});"
        )
    }

    fun setPlaying(deck: Int, shouldPlay: Boolean) {
        runJs(deck, "window.essntSetPlaying && window.essntSetPlaying(${if (shouldPlay) "true" else "false"});")
    }

    fun setVolume(deck: Int, volPct: Int, boost: Float, ultraMode: Boolean) {
        runJs(
            deck,
            "window.essntSetVolume && window.essntSetVolume(${volPct.coerceIn(0, 100)}, $boost, ${if (ultraMode) "true" else "false"});"
        )
    }

    fun setSpeed(deck: Int, speed: Float) {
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
    isOutgoingDeck: Boolean = false,
    deckIndex: Int = 0,
    seekSerial: Long,
    seekTargetSec: Int,
    externalReloadSignal: Int,
    interactive: Boolean,
    onPlayingSynced: (Boolean) -> Unit,
    onProgress: (Int, Int) -> Unit,
    onProgressFloat: (Float, Float) -> Unit = { c, d -> onProgress(c.toInt(), d.toInt()) },
    onPlaybackError: (String?) -> Unit,
    searchingAlt: Boolean,
    onFindAlternate: () -> Unit,
    onEnded: () -> Unit,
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
    val latestOnPlaybackError by rememberUpdatedState(onPlaybackError)
    val latestOnEnded by rememberUpdatedState(onEnded)
    val latestOnOpenExternal by rememberUpdatedState(onOpenExternal)
    val latestPlaying by rememberUpdatedState(playing)
    val latestVolume by rememberUpdatedState(volume)
    val latestBoost by rememberUpdatedState(volumeBoostFactor)
    val latestSpeed by rememberUpdatedState(playbackSpeed)
    val latestUltra by rememberUpdatedState(ultraAudioMode)
    val latestIsOutgoing by rememberUpdatedState(isOutgoingDeck)

    val useNoCookie = embedAttempt >= 1
    val html = remember(video.videoId, reloadNonce, useNoCookie) {
        buildYouTubePlayerHtml(video.videoId, useNoCookie = useNoCookie)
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

    LaunchedEffect(playing, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        runCatching { wv.evaluateJavascript("window.essntSetPlaying(${if (playing) "true" else "false"});", null) }
    }

    LaunchedEffect(volume, volumeBoostFactor, ultraAudioMode, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        val pct = (volume * 100f).toInt().coerceIn(0, 100)
        runCatching { wv.evaluateJavascript("window.essntSetVolume($pct, $volumeBoostFactor, ${if (ultraAudioMode) "true" else "false"});", null) }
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

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color.Black)
            .border(frameBorderWidth, frameBorderColor, RoundedCornerShape(cornerRadius))
            .testTag("player_youtube_iframe")
    ) {
        AndroidView(
            factory = { ctx ->
                BackgroundFriendlyWebView(ctx).apply {
                    this.keepAliveInBackground = keepAliveInBackground
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(android.graphics.Color.BLACK)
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
                                    if (!latestIsOutgoing) {
                                        latestOnPlaybackError(null)
                                    }
                                    val pct = (latestVolume * 100f).toInt().coerceIn(0, 100)
                                    evaluateJavascript(
                                        "window.essntInitState(${if (latestPlaying) "true" else "false"}, $pct, $latestSpeed, $latestBoost, ${if (latestUltra) "true" else "false"});",
                                        null
                                    )
                                }
                            }

                            @JavascriptInterface
                            fun onStateChange(ytState: Int) {
                                mainHandler.post {
                                    if (latestIsOutgoing) return@post
                                    when (ytState) {
                                        1 -> {
                                            playerErrorCode = 0
                                            latestOnPlaybackError(null)
                                            latestOnPlayingSynced(true)
                                        }
                                        2 -> latestOnPlayingSynced(false)
                                        0 -> latestOnEnded()
                                    }
                                }
                            }

                            @JavascriptInterface
                            fun onTimeUpdate(curSec: Int, durSec: Int) {
                                mainHandler.post {
                                    if (!latestIsOutgoing) {
                                        latestOnProgress(curSec, durSec)
                                    }
                                }
                            }

                            @JavascriptInterface
                            fun onTimeUpdateFloat(curSec: Double, durSec: Double) {
                                mainHandler.post {
                                    if (!latestIsOutgoing) {
                                        latestOnProgressFloat(curSec.toFloat(), durSec.toFloat())
                                    }
                                }
                            }

                            @JavascriptInterface
                            fun onPlayerError(code: Int) {
                                mainHandler.post {
                                    if (latestIsOutgoing) return@post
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
                YouTubeDeckController.attach(deckIndex, webView, video.videoId)
                val expectedTag = "${video.videoId}::$embedAttempt::$reloadNonce"
                if (webView.tag != expectedTag) {
                    webView.tag = expectedTag
                    val alreadyLoadedViaJs = YouTubeDeckController.currentVideoId(deckIndex) == video.videoId
                    if (!alreadyLoadedViaJs) {
                        webView.loadDataWithBaseURL(YT_EMBED_BASE_URL, html, "text/html", "UTF-8", null)
                    }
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

private fun buildYouTubePlayerHtml(videoId: String, useNoCookie: Boolean): String {
    val safeId = videoId.replace(Regex("[^A-Za-z0-9_-]"), "")
    val host = if (useNoCookie) "https://www.youtube-nocookie.com" else "https://www.youtube.com"
    val encodedOrigin = Uri.encode(YT_EMBED_ORIGIN)
    val iframeSrc = "$host/embed/$safeId?enablejsapi=1&autoplay=1&playsinline=1&controls=0&rel=0&modestbranding=1&origin=$encodedOrigin&widget_referrer=$encodedOrigin"
    return """
        <!DOCTYPE html>
        <html>
          <head>
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0">
            <meta name="referrer" content="strict-origin-when-cross-origin">
            <style>
              html, body { margin: 0; padding: 0; background: #000; width: 100%; height: 100%; overflow: hidden; }
              #yt-frame { position: fixed; inset: 0; width: 100%; height: 100%; border: 0; }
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
              var desiredPlaying = true;
              var desiredVolume = 100;
              var desiredBoost = 2.0;
              var desiredUltra = true;
              var desiredSpeed = 1.0;
              var endedFired = false;

              function emitEndedOnce() {
                if (endedFired) return;
                endedFired = true;
                if (window.EssntYtBridge) window.EssntYtBridge.onStateChange(0);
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

              function applyBoostBestEffort(boost, ultraMode) {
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
                    var gain = ctx.createGain();
                    var lowShelf = typeof ctx.createBiquadFilter === 'function' ? ctx.createBiquadFilter() : null;
                    var highShelf = typeof ctx.createBiquadFilter === 'function' ? ctx.createBiquadFilter() : null;
                    if (lowShelf) {
                      lowShelf.type = 'lowshelf';
                      lowShelf.frequency.value = 95;
                      lowShelf.gain.value = 0;
                    }
                    if (highShelf) {
                      highShelf.type = 'highshelf';
                      highShelf.frequency.value = 9500;
                      highShelf.gain.value = 0;
                    }
                    var comp = typeof ctx.createDynamicsCompressor === 'function' ? ctx.createDynamicsCompressor() : null;
                    if (comp) {
                      comp.threshold.value = -7;
                      comp.knee.value = 14;
                      comp.ratio.value = 5;
                      comp.attack.value = 0.002;
                      comp.release.value = 0.18;
                    }
                    var node = src;
                    if (lowShelf) { node.connect(lowShelf); node = lowShelf; }
                    if (highShelf) { node.connect(highShelf); node = highShelf; }
                    node.connect(gain);
                    node = gain;
                    if (comp) { node.connect(comp); node = comp; }
                    node.connect(ctx.destination);
                    media.__essntGain = gain;
                    media.__essntCtx = ctx;
                    media.__essntLow = lowShelf;
                    media.__essntHigh = highShelf;
                  }
                  if (media.__essntCtx && media.__essntCtx.state === 'suspended') {
                    media.__essntCtx.resume();
                  }
                  if (media.__essntLow) media.__essntLow.gain.value = ultraMode ? 6.0 : 2.0;
                  if (media.__essntHigh) media.__essntHigh.gain.value = ultraMode ? 5.5 : 1.5;
                  var maxGain = ultraMode ? 12.0 : 8.0;
                  media.__essntGain.gain.value = Math.max(0.0, Math.min(maxGain, boost || 1.0));
                } catch (_) {}
              }

              function applyDesiredState() {
                try {
                  if (ytPlayer && typeof ytPlayer.unMute === 'function') ytPlayer.unMute();
                  else sendCmd('unMute', []);
                  if (ytPlayer && typeof ytPlayer.setVolume === 'function') ytPlayer.setVolume(desiredVolume);
                  else sendCmd('setVolume', [desiredVolume]);
                  if (ytPlayer && typeof ytPlayer.setPlaybackRate === 'function') ytPlayer.setPlaybackRate(desiredSpeed);
                  else sendCmd('setPlaybackRate', [desiredSpeed]);
                  if (desiredUltra) {
                    if (ytPlayer && typeof ytPlayer.setPlaybackQuality === 'function') {
                      ytPlayer.setPlaybackQuality('hd1080');
                    } else {
                      sendCmd('setPlaybackQuality', ['hd1080']);
                    }
                  }
                  applyBoostBestEffort(desiredBoost, desiredUltra);
                  if (desiredPlaying) {
                    if (ytPlayer && typeof ytPlayer.playVideo === 'function') ytPlayer.playVideo();
                    else sendCmd('playVideo', []);
                  } else {
                    if (ytPlayer && typeof ytPlayer.pauseVideo === 'function') ytPlayer.pauseVideo();
                    else sendCmd('pauseVideo', []);
                  }
                } catch (_) {}
              }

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
                      applyDesiredState();
                    },
                    onStateChange: function(e) {
                      if (e.data === 1) endedFired = false;
                      if (e.data === 0) emitEndedOnce();
                      else if (window.EssntYtBridge) window.EssntYtBridge.onStateChange(e.data);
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
                    if (msg.info === 1) endedFired = false;
                    if (msg.info === 0) emitEndedOnce();
                    else if (!ytReady) window.EssntYtBridge.onStateChange(msg.info);
                  } else if (msg.event === 'infoDelivery' && msg.info) {
                    if (typeof msg.info.playerState === 'number') {
                      if (msg.info.playerState === 1) endedFired = false;
                      if (msg.info.playerState === 0) emitEndedOnce();
                      else if (!ytReady) window.EssntYtBridge.onStateChange(msg.info.playerState);
                    }
                    if (typeof msg.info.currentTime === 'number' && typeof msg.info.duration === 'number' && msg.info.duration > 0) {
                      if (window.EssntYtBridge.onTimeUpdateFloat) {
                        window.EssntYtBridge.onTimeUpdateFloat(msg.info.currentTime, msg.info.duration);
                      } else {
                        window.EssntYtBridge.onTimeUpdate(Math.floor(msg.info.currentTime), Math.floor(msg.info.duration));
                      }
                      if (msg.info.duration > 3 && msg.info.currentTime >= msg.info.duration - 0.35) {
                        emitEndedOnce();
                      }
                    }
                  }
                } catch (_) {}
              });

              window.essntInitState = function(shouldPlay, volPct, speed, boost, ultraMode) {
                desiredPlaying = shouldPlay;
                desiredVolume = volPct;
                desiredSpeed = speed;
                desiredBoost = boost || 1.0;
                if (typeof ultraMode === 'boolean') desiredUltra = ultraMode;
                endedFired = false;
                applyDesiredState();
              };

              window.essntLoadVideo = function(videoId, shouldPlay, volPct, speed, boost, ultraMode) {
                desiredPlaying = shouldPlay;
                desiredVolume = volPct;
                desiredSpeed = speed;
                desiredBoost = boost || 1.0;
                if (typeof ultraMode === 'boolean') desiredUltra = ultraMode;
                endedFired = false;
                try {
                  if (ytPlayer && ytReady && typeof ytPlayer.loadVideoById === 'function') {
                    ytPlayer.loadVideoById({ videoId: videoId, startSeconds: 0 });
                    setTimeout(applyDesiredState, 80);
                    return;
                  }
                } catch (_) {}
                try {
                  var frame = document.getElementById('yt-frame');
                  if (frame) {
                    var base = frame.src.split('/embed/')[0];
                    frame.src = base + '/embed/' + videoId + '?enablejsapi=1&autoplay=1&playsinline=1&controls=0&rel=0&modestbranding=1';
                  }
                } catch (_) {}
              };

              window.essntSetPlaying = function(shouldPlay) {
                desiredPlaying = shouldPlay;
                try {
                  if (ytPlayer && ytReady) {
                    var st = typeof ytPlayer.getPlayerState === 'function' ? ytPlayer.getPlayerState() : -1;
                    if (shouldPlay && st !== 1 && typeof ytPlayer.playVideo === 'function') ytPlayer.playVideo();
                    else if (!shouldPlay && st === 1 && typeof ytPlayer.pauseVideo === 'function') ytPlayer.pauseVideo();
                  } else {
                    sendCmd(shouldPlay ? 'playVideo' : 'pauseVideo', []);
                  }
                } catch (_) {
                  sendCmd(shouldPlay ? 'playVideo' : 'pauseVideo', []);
                }
              };

              window.essntSetVolume = function(volPct, boost, ultraMode) {
                desiredVolume = volPct;
                if (typeof boost === 'number') desiredBoost = boost;
                if (typeof ultraMode === 'boolean') desiredUltra = ultraMode;
                try {
                  if (ytPlayer && ytReady && typeof ytPlayer.setVolume === 'function') ytPlayer.setVolume(volPct);
                  else sendCmd('setVolume', [volPct]);
                } catch (_) {
                  sendCmd('setVolume', [volPct]);
                }
                applyBoostBestEffort(desiredBoost, desiredUltra);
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
                    if (d > 0) window.EssntYtBridge.onTimeUpdateFloat(sec, d);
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
                  if (typeof ytPlayer.getCurrentTime === 'function' && typeof ytPlayer.getDuration === 'function') {
                    var c = ytPlayer.getCurrentTime() || 0;
                    var d = ytPlayer.getDuration() || 0;
                    if (d > 0) {
                      lastInfoDeliveryAt = now;
                      if (window.EssntYtBridge.onTimeUpdateFloat) {
                        window.EssntYtBridge.onTimeUpdateFloat(c, d);
                      } else {
                        window.EssntYtBridge.onTimeUpdate(Math.floor(c), Math.floor(d));
                      }
                      if (d > 3 && c >= d - 0.55 && (st === 1 || st === 2 || st === 0)) {
                        emitEndedOnce();
                      }
                    }
                  }
                } catch (_) {}
              }, 150);
            </script>
          </body>
        </html>
    """.trimIndent()
}
