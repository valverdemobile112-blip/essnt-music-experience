package com.example.vibemint

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView

private const val VM_YT_ORIGIN = "https://com.aistudio.essntmusic.xqkwmr"
private const val VM_YT_BASE_URL = "https://com.aistudio.essntmusic.xqkwmr/"

/**
 * Dedicated, isolated real-song soundtrack player for vibeMIT 4.
 * Plays the user's real songs synchronized with every chapter & scene automatically,
 * without touching PlayerScreen, MiniPlayerBar, EssntPlaybackService, or inflating ReplayPlay counters.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun VibeMintSoundtrackPlayer(
    videoId: String?,
    playing: Boolean,
    volume: Float,
    muted: Boolean,
    onRealPlaybackChanged: (isRealAudioPlaying: Boolean, hasError: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeVideoId = remember(videoId) { videoId?.replace(Regex("[^A-Za-z0-9_-]"), "").orEmpty() }
    if (safeVideoId.isBlank()) {
        LaunchedEffect(Unit) { onRealPlaybackChanged(false, false) }
        return
    }

    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var embedAttempt by remember(safeVideoId) { mutableIntStateOf(0) }
    var reloadNonce by remember(safeVideoId) { mutableIntStateOf(0) }

    val latestPlaying by rememberUpdatedState(playing)
    val latestVolPct by rememberUpdatedState(if (muted) 0 else (volume * 100f).toInt().coerceIn(0, 100))
    val latestOnRealChanged by rememberUpdatedState(onRealPlaybackChanged)

    val useNoCookie = embedAttempt >= 1
    val html = remember(safeVideoId, useNoCookie, reloadNonce) {
        buildVibeMintSoundtrackHtml(
            videoId = safeVideoId,
            useNoCookie = useNoCookie,
            initialPlay = latestPlaying,
            initialVolPct = latestVolPct
        )
    }

    LaunchedEffect(playing, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        runCatching {
            wv.evaluateJavascript("window.vmSetPlaying && window.vmSetPlaying(${if (playing) "true" else "false"});", null)
        }
        if (!playing) latestOnRealChanged(false, false)
    }

    LaunchedEffect(latestVolPct, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        runCatching {
            wv.evaluateJavascript("window.vmSetVolume && window.vmSetVolume($latestVolPct);", null)
        }
    }

    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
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
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        val reqUri = request?.url ?: return false
                        val host = reqUri.host.orEmpty().lowercase()
                        val path = reqUri.path.orEmpty().lowercase()
                        val isEmbedHost = host.endsWith("youtube.com") || host.endsWith("youtube-nocookie.com")
                        val isInternal = host == "com.aistudio.essntmusic.xqkwmr" || (isEmbedHost && path.startsWith("/embed/"))
                        return !isInternal && request.isForMainFrame
                    }
                }
                addJavascriptInterface(
                    object {
                        @JavascriptInterface
                        fun onStateChange(ytState: Int) {
                            mainHandler.post {
                                when (ytState) {
                                    1 -> latestOnRealChanged(true, false)
                                    2, 0 -> latestOnRealChanged(false, false)
                                }
                            }
                        }

                        @JavascriptInterface
                        fun onPlayerError(code: Int) {
                            mainHandler.post {
                                val canRetryNoCookie = embedAttempt == 0 && (code in listOf(153, 152, 150, 101, 5))
                                if (canRetryNoCookie) {
                                    embedAttempt = 1
                                    reloadNonce++
                                } else {
                                    latestOnRealChanged(false, true)
                                }
                            }
                        }
                    },
                    "VibeMintSoundBridge"
                )
                tag = "$safeVideoId::$embedAttempt::$reloadNonce"
                webViewRef = this
                loadDataWithBaseURL(VM_YT_BASE_URL, html, "text/html", "UTF-8", null)
            }
        },
        update = { wv ->
            webViewRef = wv
            val expectedTag = "$safeVideoId::$embedAttempt::$reloadNonce"
            if (wv.tag != expectedTag) {
                val prevId = (wv.tag as? String)?.substringBefore("::")
                wv.tag = expectedTag
                if (prevId != safeVideoId && embedAttempt == 0) {
                    wv.evaluateJavascript(
                        "window.vmLoadVideo && window.vmLoadVideo('$safeVideoId', ${if (latestPlaying) "true" else "false"}, $latestVolPct);",
                        null
                    )
                } else {
                    wv.loadDataWithBaseURL(VM_YT_BASE_URL, html, "text/html", "UTF-8", null)
                }
            }
        },
        onRelease = { wv ->
            webViewRef = null
            runCatching {
                wv.removeJavascriptInterface("VibeMintSoundBridge")
                wv.stopLoading()
                wv.loadUrl("about:blank")
                wv.destroy()
            }
        },
        modifier = modifier.testTag("vibemit4_soundtrack_webview")
    )
}

private fun buildVibeMintSoundtrackHtml(
    videoId: String,
    useNoCookie: Boolean,
    initialPlay: Boolean,
    initialVolPct: Int
): String {
    val host = if (useNoCookie) "https://www.youtube-nocookie.com" else "https://www.youtube.com"
    val safeId = videoId.replace(Regex("[^A-Za-z0-9_-]"), "")
    return """
        <!DOCTYPE html>
        <html>
          <head>
            <meta charset="utf-8">
            <meta name="referrer" content="strict-origin-when-cross-origin">
          </head>
          <body style="margin:0;background:transparent;">
            <div id="vm-player"></div>
            <script>
              var vmPlayer = null;
              var vmReady = false;
              var targetId = '$safeId';
              var shouldPlay = ${if (initialPlay) "true" else "false"};
              var volPct = ${initialVolPct.coerceIn(0, 100)};

              function vmApplyVol() {
                if (!vmPlayer || !vmReady) return;
                try {
                  if (typeof vmPlayer.setVolume === 'function') vmPlayer.setVolume(volPct);
                  if (volPct > 0) vmPlayer.unMute && vmPlayer.unMute();
                  else vmPlayer.mute && vmPlayer.mute();
                } catch (_) {}
              }

              window.vmSetPlaying = function(play) {
                shouldPlay = !!play;
                if (!vmPlayer || !vmReady) return;
                try {
                  if (shouldPlay) {
                    vmApplyVol();
                    vmPlayer.playVideo && vmPlayer.playVideo();
                  } else {
                    vmPlayer.pauseVideo && vmPlayer.pauseVideo();
                  }
                } catch (_) {}
              };

              window.vmSetVolume = function(pct) {
                volPct = Math.max(0, Math.min(100, pct || 0));
                vmApplyVol();
              };

              window.vmLoadVideo = function(vid, play, pct) {
                targetId = vid;
                shouldPlay = !!play;
                volPct = Math.max(0, Math.min(100, pct || 0));
                if (!vmPlayer || !vmReady) return;
                try {
                  if (shouldPlay) {
                    vmPlayer.loadVideoById({ videoId: vid, startSeconds: 18 });
                    vmApplyVol();
                  } else {
                    vmPlayer.cueVideoById({ videoId: vid, startSeconds: 18 });
                  }
                } catch (_) {}
              };

              function onYouTubeIframeAPIReady() {
                vmPlayer = new YT.Player('vm-player', {
                  height: '160',
                  width: '240',
                  host: '$host',
                  videoId: targetId,
                  playerVars: {
                    autoplay: shouldPlay ? 1 : 0,
                    controls: 0,
                    disablekb: 1,
                    fs: 0,
                    playsinline: 1,
                    rel: 0,
                    start: 18,
                    origin: '$VM_YT_ORIGIN'
                  },
                  events: {
                    onReady: function() {
                      vmReady = true;
                      vmApplyVol();
                      if (shouldPlay) {
                        try { vmPlayer.playVideo(); } catch (_) {}
                      }
                    },
                    onStateChange: function(e) {
                      if (window.VibeMintSoundBridge) {
                        window.VibeMintSoundBridge.onStateChange(e.data);
                      }
                      if (e.data === 0 && shouldPlay && vmPlayer) {
                        // Replay loop inside chapter beat so music never cuts to silence
                        try { vmPlayer.seekTo(18, true); vmPlayer.playVideo(); } catch (_) {}
                      }
                    },
                    onError: function(e) {
                      if (window.VibeMintSoundBridge) {
                        window.VibeMintSoundBridge.onPlayerError(e.data || -1);
                      }
                    }
                  }
                });
              }

              (function() {
                var tag = document.createElement('script');
                tag.src = 'https://www.youtube.com/iframe_api';
                document.head.appendChild(tag);
              })();
            </script>
          </body>
        </html>
    """.trimIndent()
}
