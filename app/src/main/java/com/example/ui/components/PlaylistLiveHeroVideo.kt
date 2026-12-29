package com.example.ui.components

import android.annotation.SuppressLint
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

private const val HERO_EMBED_BASE_URL = "https://com.aistudio.essntmusic.xqkwmr/"

/**
 * Animated 3-bar equalizer indicator that pulses while music is actively playing
 */
@Composable
private fun LiveEqualizerBars(
    color: Color,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "heroEqualizer")
    val bar1 by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eqBar1"
    )
    val bar2 by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eqBar2"
    )
    val bar3 by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 540, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eqBar3"
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = modifier.height(13.dp)
    ) {
        Box(
            modifier = Modifier
                .width(2.5.dp)
                .fillMaxHeight(bar1.coerceIn(0.15f, 1f))
                .clip(CircleShape)
                .background(color)
        )
        Box(
            modifier = Modifier
                .width(2.5.dp)
                .fillMaxHeight(bar2.coerceIn(0.15f, 1f))
                .clip(CircleShape)
                .background(color)
        )
        Box(
            modifier = Modifier
                .width(2.5.dp)
                .fillMaxHeight(bar3.coerceIn(0.15f, 1f))
                .clip(CircleShape)
                .background(color)
        )
    }
}

/**
 * Epic live video header for playlists and albums.
 * When a song is playing, seamlessly renders the official video clip in the header/cover space
 * muted and looped with cinematic bleed into the playlist background, while preserving
 * the original cover as background/fallback.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PlaylistLiveHeroVideo(
    videoId: String?,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    activeTrackTitle: String? = null,
    onTap: (() -> Unit)? = null,
    fallbackContent: @Composable () -> Unit
) {
    val shouldShowVideo = !videoId.isNullOrBlank() && isPlaying

    Box(
        modifier = modifier
            .testTag("playlist_live_hero_video_container")
            .then(
                if (onTap != null) {
                    Modifier.clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = onTap
                    )
                } else Modifier
            )
    ) {
        // Base fallback cover (never removed, guarantees seamless crossfade and zero black screen)
        fallbackContent()

        // Live muted video overlay
        AnimatedVisibility(
            visible = shouldShowVideo,
            enter = fadeIn(tween(450, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(250)),
            modifier = Modifier.fillMaxSize()
        ) {
            val safeId = remember(videoId) { videoId?.replace(Regex("[^A-Za-z0-9_-]"), "") ?: "" }
            val html = remember(safeId) {
                """
                <!DOCTYPE html>
                <html>
                <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
                <style>
                  * { margin: 0; padding: 0; box-sizing: border-box; }
                  html, body {
                    width: 100%;
                    height: 100%;
                    overflow: hidden;
                    background: transparent;
                  }
                  .hero-wrap {
                    position: relative;
                    width: 100%;
                    height: 100%;
                    overflow: hidden;
                  }
                  iframe {
                    position: absolute;
                    top: 50%;
                    left: 50%;
                    width: 165%;
                    height: 165%;
                    transform: translate(-50%, -50%);
                    border: 0;
                    pointer-events: none;
                  }
                </style>
                </head>
                <body>
                  <div class="hero-wrap">
                    <iframe
                      src="https://www.youtube-nocookie.com/embed/$safeId?autoplay=1&mute=1&controls=0&loop=1&playlist=$safeId&playsinline=1&rel=0&modestbranding=1&iv_load_policy=3&disablekb=1&enablejsapi=1"
                      allow="autoplay; encrypted-media">
                    </iframe>
                  </div>
                </body>
                </html>
                """.trimIndent()
            }

            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            isClickable = false
                            isFocusable = false
                            setBackgroundColor(0x00000000)
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                mediaPlaybackRequiresUserGesture = false
                                cacheMode = WebSettings.LOAD_DEFAULT
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean = true
                            }
                            setOnTouchListener { _, _ -> false }
                            tag = safeId
                            loadDataWithBaseURL(HERO_EMBED_BASE_URL, html, "text/html", "UTF-8", null)
                        }
                    },
                    update = { webView ->
                        val currentTag = webView.tag as? String
                        if (currentTag != safeId) {
                            webView.tag = safeId
                            webView.loadDataWithBaseURL(HERO_EMBED_BASE_URL, html, "text/html", "UTF-8", null)
                        }
                    },
                    onRelease = { webView ->
                        runCatching {
                            webView.stopLoading()
                            webView.loadUrl("about:blank")
                            webView.destroy()
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Sleek "EN REPRODUCCIÓN" Badge at the top-right of cover
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 64.dp, end = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xCC0D0D12))
                        .border(0.8.dp, Color(0x33FFFFFF), RoundedCornerShape(16.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        LiveEqualizerBars(color = Color(0xFFFF3366))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "EN VIVO",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
