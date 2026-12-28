package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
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
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.example.data.Catalog
import com.example.data.EssntUiState
import com.example.data.RepeatMode
import com.example.data.Track
import com.example.data.YouTubeApi
import com.example.data.YouTubeTrack
import com.example.ui.components.CoverImage
import com.example.ui.components.ExplicitBadge
import com.example.ui.components.FluidBar
import com.example.ui.components.GlassBubbleDialog
import com.example.ui.components.RemoteCoverImage
import com.example.ui.components.StarBounceButton
import com.example.ui.components.rememberRemoteBitmap
import com.example.ui.theme.LocalEssntVisuals
import com.example.ui.theme.OnArt
import com.example.ui.theme.mixColor
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.launch

private enum class PlayerMode { COVER, LYRICS, QUEUE }
private enum class MediaView { PORTADA, VIDEO }

@Composable
fun PlayerScreen(
    state: EssntUiState,
    onClose: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Int) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleAutoplay: () -> Unit,
    onToggleLike: (String) -> Unit,
    onToggleYtLike: (YouTubeTrack) -> Unit,
    onAddYouTubeToPlaylist: (YouTubeTrack) -> Unit,
    onJumpTo: (Int) -> Unit,
    onPlayYouTubeQueue: (List<YouTubeTrack>, Int, String) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetSleep: (Int?) -> Unit,
    onOpenMenu: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenQualitySettings: () -> Unit,
    onLoadLyrics: (Track) -> Unit,
    onLoadYouTubeLyrics: (String, String) -> Unit,
    onFindYouTubeVideo: (Track) -> Unit,
    onSyncYouTubePlaying: (Boolean) -> Unit = {},
    onYouTubeProgress: (Int, Int) -> Unit = { _, _ -> },
    onOpenSearch: () -> Unit
) {
    val visuals = LocalEssntVisuals.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val rawTrack = state.currentTrack
    val activeYt = state.activeYouTubeTrack
    val isPureYt = state.isPureYouTubeSession
    val track: Track? = if (isPureYt) null else rawTrack
    var mode by remember { mutableStateOf(PlayerMode.COVER) }
    var mediaView by remember { mutableStateOf(if (activeYt != null) MediaView.VIDEO else MediaView.PORTADA) }
    var ytPlaybackError by remember(activeYt?.videoId) { mutableStateOf<String?>(null) }
    var ytReloadSignal by remember(activeYt?.videoId) { mutableIntStateOf(0) }
    var showOutputSheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var editingQueue by remember { mutableStateOf(false) }

    val dismissOffset = remember { Animatable(0f) }
    val collapseProgress = (dismissOffset.value / 900f).coerceIn(0f, 1f)

    fun animateClose() {
        scope.launch {
            dismissOffset.animateTo(
                targetValue = 1800f,
                animationSpec = tween(durationMillis = 260)
            )
            onClose()
        }
    }

    BackHandler { animateClose() }

    LaunchedEffect(activeYt?.videoId) {
        if (activeYt != null && isPureYt) {
            mode = PlayerMode.COVER
        }
    }

    LaunchedEffect(mediaView, track?.id) {
        if (mediaView == MediaView.VIDEO && track != null && activeYt == null && YouTubeApi.isConfigured) {
            onFindYouTubeVideo(track)
        }
    }

    if (track == null && activeYt == null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(visuals.background)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Nada en reproducción", style = MaterialTheme.typography.titleLarge, color = visuals.foreground)
                Text(
                    "Cerrar",
                    style = MaterialTheme.typography.labelLarge,
                    color = visuals.accent,
                    modifier = Modifier.clickable(onClick = onClose).padding(16.dp)
                )
            }
        }
        return
    }

    LaunchedEffect(track?.id, mode) {
        if (mode == PlayerMode.LYRICS && track != null) onLoadLyrics(track)
    }

    val tinted = state.getSettingBool("apariencia", "fondo")
    val breathes = state.getSettingBool("apariencia", "portadaAnimada")
    val targetTint = when {
        !tinted -> Color(0xFF28282D)
        activeYt != null && mediaView == MediaView.VIDEO -> Color(0xFF7B1C1C)
        activeYt != null -> Color(0xFF3A1A22)
        track != null -> parseHexColor(Catalog.tintOf(track))
        else -> Color(0xFF28282D)
    }
    val baseTint by animateColorAsState(
        targetValue = targetTint,
        animationSpec = tween(durationMillis = 650),
        label = "playerTint"
    )
    val artScale by animateFloatAsState(
        targetValue = if (state.playing || !breathes) 1.03f else 1.0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessVeryLow),
        label = "fullArtScale"
    )

    val bgBrush = Brush.verticalGradient(
        colors = if (visuals.highContrastPlayer) {
            listOf(mixColor(baseTint, Color.Black, 0.50f), Color(0xFF050506), Color(0xFF000000))
        } else {
            listOf(
                mixColor(baseTint, Color.White, 0.08f),
                baseTint,
                mixColor(baseTint, Color(0xFF050506), 0.72f),
                Color(0xFF050506)
            )
        }
    )

    val dynamicCorner = (collapseProgress * 32f).dp
    val showVideoCard = mode == PlayerMode.COVER && mediaView == MediaView.VIDEO
    val showFullBleedArt = mode == PlayerMode.COVER && mediaView == MediaView.PORTADA
    val ytCoverBitmap = rememberRemoteBitmap(
        url = activeYt?.thumbnailUrl,
        highResVideoId = activeYt?.videoId
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val dy = dismissOffset.value.coerceAtLeast(0f)
                translationY = dy
                val p = (dy / 900f).coerceIn(0f, 1f)
                scaleX = 1f - 0.06f * p
                scaleY = 1f - 0.06f * p
                shadowElevation = if (p > 0.01f) 32f else 0f
            }
            .clip(RoundedCornerShape(topStart = dynamicCorner, topEnd = dynamicCorner))
            .background(bgBrush)
    ) {
        // Full-Screen Edge-to-Edge Cover Artwork in PORTADA mode (for BOTH catalog & YouTube songs!)
        if (showFullBleedArt) {
            var totalDrag by remember { mutableFloatStateOf(0f) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.68f)
                    .align(Alignment.TopCenter)
                    .pointerInput(track?.id ?: activeYt?.videoId) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (totalDrag < -110f) onNext()
                                else if (totalDrag > 110f) onPrevious()
                                totalDrag = 0f
                            },
                            onHorizontalDrag = { _, dragAmount -> totalDrag += dragAmount }
                        )
                    }
            ) {
                if (activeYt != null && (isPureYt || track == null)) {
                    if (ytCoverBitmap != null) {
                        Image(
                            bitmap = ytCoverBitmap.asImageBitmap(),
                            contentDescription = activeYt.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .scale(artScale)
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF3E1820), baseTint)
                                    )
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = OnArt.fg.copy(alpha = 0.28f),
                                modifier = Modifier.size(96.dp)
                            )
                        }
                    }
                } else if (track != null) {
                    AnimatedContent(
                        targetState = track,
                        transitionSpec = {
                            (fadeIn(tween(420)) + scaleIn(tween(420), initialScale = 1.05f)) togetherWith
                                (fadeOut(tween(320)) + scaleOut(tween(320), targetScale = 0.96f))
                        },
                        label = "fullScreenCover"
                    ) { activeTrack ->
                        Image(
                            painter = painterResource(id = Catalog.coverResOf(activeTrack)),
                            contentDescription = activeTrack.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .scale(artScale)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.42f), Color.Transparent)
                            )
                        )
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.58f)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.35f to baseTint.copy(alpha = 0.48f),
                                0.72f to mixColor(baseTint, Color(0xFF060607), 0.62f).copy(alpha = 0.90f),
                                1f to mixColor(baseTint, Color(0xFF050506), 0.76f)
                            )
                        )
                )
            }
        }

        // Foreground Controls Overlay
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp)
        ) {
            // Interactive swipe-down grabber handle + source header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                scope.launch {
                                    if (dismissOffset.value > 220f) {
                                        dismissOffset.animateTo(1800f, tween(240))
                                        onClose()
                                    } else {
                                        dismissOffset.animateTo(
                                            0f,
                                            spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        )
                                    }
                                }
                            },
                            onDragCancel = {
                                scope.launch {
                                    dismissOffset.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                }
                            },
                            onVerticalDrag = { _, dragAmount ->
                                scope.launch {
                                    val next = (dismissOffset.value + dragAmount).coerceAtLeast(0f)
                                    dismissOffset.snapTo(next)
                                }
                            }
                        )
                    }
                    .clickable { animateClose() }
                    .padding(top = 6.dp, bottom = 6.dp)
                    .testTag("player_close_handle")
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(OnArt.fg.copy(alpha = 0.62f))
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Reproduciendo desde ${state.source}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = OnArt.fg.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Middle content (Cover / Video / Lyrics / Queue)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Single persistent YouTube WebView across Portada, Video, Lyrics & Queue so playback NEVER restarts
                if (activeYt != null) {
                    YouTubeIFrameCard(
                        video = activeYt,
                        playing = state.playing,
                        volume = state.volume,
                        playbackSpeed = state.playbackSpeed,
                        seekSerial = state.ytSeekSerial,
                        seekTargetSec = state.ytSeekTargetSec,
                        externalReloadSignal = ytReloadSignal,
                        interactive = showVideoCard,
                        onPlayingSynced = onSyncYouTubePlaying,
                        onProgress = onYouTubeProgress,
                        onPlaybackError = { errMsg ->
                            ytPlaybackError = errMsg
                            if (errMsg != null) onSyncYouTubePlaying(false)
                        },
                        onEnded = onNext,
                        onOpenExternal = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(activeYt.url)))
                            }
                        },
                        cornerRadius = 22.dp,
                        modifier = if (showVideoCard) {
                            Modifier
                                .zIndex(1f)
                                .align(Alignment.Center)
                                .padding(bottom = 110.dp)
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        } else {
                            // Keep >=200dp & non-zero alpha behind opaque artwork so Chromium never suspends audio
                            Modifier
                                .zIndex(-1f)
                                .align(Alignment.TopStart)
                                .size(220.dp, 124.dp)
                                .graphicsLayer { alpha = 0.01f }
                        }
                    )
                }

                AnimatedContent(
                    targetState = mode,
                    transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(200)) },
                    label = "playerMode"
                ) { activeMode ->
                    when (activeMode) {
                        PlayerMode.COVER -> {
                            Column(
                                verticalArrangement = Arrangement.SpaceBetween,
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                BoxWithConstraints(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp)
                                ) {
                                    if (activeYt == null && showVideoCard) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(16f / 9f)
                                                    .clip(RoundedCornerShape(22.dp))
                                                    .background(Color.Black.copy(alpha = 0.36f))
                                                    .border(0.8.dp, OnArt.fg.copy(alpha = 0.18f), RoundedCornerShape(22.dp))
                                                    .padding(20.dp)
                                            ) {
                                                when {
                                                    state.activeYtLoading -> {
                                                        CircularProgressIndicator(
                                                            color = OnArt.fg,
                                                            strokeWidth = 2.dp,
                                                            modifier = Modifier.size(28.dp)
                                                        )
                                                        Text(
                                                            text = "Buscando video oficial de “${track?.title.orEmpty()}”…",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = OnArt.dim,
                                                            textAlign = TextAlign.Center
                                                        )
                                                    }
                                                    state.activeYtError != null -> {
                                                        Icon(
                                                            imageVector = Icons.Rounded.VideoLibrary,
                                                            contentDescription = null,
                                                            tint = OnArt.fg.copy(alpha = 0.85f),
                                                            modifier = Modifier.size(30.dp)
                                                        )
                                                        Text(
                                                            text = state.activeYtError,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = OnArt.dim,
                                                            textAlign = TextAlign.Center
                                                        )
                                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                            if (track != null) {
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    modifier = Modifier
                                                                        .height(48.dp)
                                                                        .clip(CircleShape)
                                                                        .background(OnArt.fill)
                                                                        .clickable { onFindYouTubeVideo(track) }
                                                                        .padding(horizontal = 16.dp)
                                                                ) {
                                                                    Text("Reintentar", style = MaterialTheme.typography.labelLarge, color = OnArt.fg)
                                                                }
                                                            }
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                modifier = Modifier
                                                                    .height(48.dp)
                                                                    .clip(CircleShape)
                                                                    .background(OnArt.fill)
                                                                    .clickable(onClick = onOpenSearch)
                                                                    .padding(horizontal = 16.dp)
                                                            ) {
                                                                Icon(Icons.Rounded.Search, contentDescription = null, tint = OnArt.fg, modifier = Modifier.size(18.dp))
                                                                Text("Buscar", style = MaterialTheme.typography.labelLarge, color = OnArt.fg)
                                                            }
                                                        }
                                                    }
                                                    else -> {
                                                        Icon(
                                                            imageVector = Icons.Rounded.VideoLibrary,
                                                            contentDescription = null,
                                                            tint = OnArt.fg.copy(alpha = 0.85f),
                                                            modifier = Modifier.size(34.dp)
                                                        )
                                                        Text(
                                                            text = "Pulsa para cargar el video oficial de esta canción.",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = OnArt.dim,
                                                            textAlign = TextAlign.Center
                                                        )
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                            modifier = Modifier
                                                                .height(48.dp)
                                                                .clip(CircleShape)
                                                                .background(OnArt.fill)
                                                                .clickable {
                                                                    if (track != null) onFindYouTubeVideo(track)
                                                                    else onOpenSearch()
                                                                }
                                                                .padding(horizontal = 18.dp)
                                                                .testTag("player_find_youtube_video")
                                                        ) {
                                                            Icon(Icons.Rounded.Search, contentDescription = null, tint = OnArt.fg, modifier = Modifier.size(18.dp))
                                                            Text(
                                                                if (track != null) "Cargar video" else "Buscar video",
                                                                style = MaterialTheme.typography.labelLarge,
                                                                color = OnArt.fg
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (!showVideoCard && activeYt != null && ytPlaybackError != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 10.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Color.Black.copy(alpha = 0.56f))
                                            .border(0.8.dp, OnArt.fg.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = ytPlaybackError.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = OnArt.fg,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                ytPlaybackError = null
                                                ytReloadSignal++
                                                onSyncYouTubePlaying(true)
                                            },
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(OnArt.fill)
                                        ) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = "Reintentar", tint = OnArt.fg, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(activeYt.url)))
                                                }
                                            },
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(OnArt.fill)
                                        ) {
                                            Icon(Icons.Rounded.OpenInNew, contentDescription = "Abrir en YouTube", tint = OnArt.fg, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }

                                // Double Liquid Glass capsule: Portada | Video
                                MediaViewDoubleCapsule(
                                    selected = mediaView,
                                    onSelect = { mediaView = it },
                                    modifier = Modifier.padding(bottom = 12.dp)
                                )

                                // Unified track title row — ALWAYS displays active track in BOTH Portada & Video!
                                if (activeYt != null && (isPureYt || mediaView == MediaView.VIDEO || track == null)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 6.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (!isPureYt && track != null) track.title else activeYt.title,
                                                style = MaterialTheme.typography.headlineMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 23.sp
                                                ),
                                                color = OnArt.fg,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (!isPureYt && track != null) {
                                                    "${Catalog.artistNames(track)} · YouTube Oficial"
                                                } else {
                                                    activeYt.channelTitle
                                                },
                                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                                                color = OnArt.dim,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (!isPureYt && track != null) {
                                            StarBounceButton(
                                                liked = track.id in state.liked,
                                                onClick = { onToggleLike(track.id) },
                                                onArt = true
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        } else if (isPureYt) {
                                            val isYtLiked = state.ytLiked.any { it.videoId == activeYt.videoId }
                                            StarBounceButton(
                                                liked = isYtLiked,
                                                onClick = { onToggleYtLike(activeYt) },
                                                onArt = true
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            if (state.isYouTubeConnected) {
                                                IconButton(
                                                    onClick = { onAddYouTubeToPlaylist(activeYt) },
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(OnArt.fill)
                                                        .testTag("player_yt_add_playlist_button")
                                                ) {
                                                    Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = "Añadir a playlist de YouTube", tint = OnArt.fg)
                                                }
                                                Spacer(modifier = Modifier.width(6.dp))
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                val (artist, title) = if (!isPureYt && track != null) {
                                                    Catalog.artistNames(track) to track.title
                                                } else {
                                                    YouTubeApi.extractArtistAndTitle(activeYt.title, activeYt.channelTitle)
                                                }
                                                onLoadYouTubeLyrics(title, artist)
                                            },
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(OnArt.fill)
                                                .testTag("player_yt_lyrics_button")
                                        ) {
                                            Icon(Icons.Rounded.Lyrics, contentDescription = "Ver letra en LRCLIB", tint = OnArt.fg)
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        IconButton(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(activeYt.url)))
                                                }
                                            },
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(OnArt.fill)
                                        ) {
                                            Icon(Icons.Rounded.OpenInNew, contentDescription = "Abrir en YouTube", tint = OnArt.fg)
                                        }
                                    }
                                } else if (track != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                                            ) {
                                                if (track.explicit) ExplicitBadge(onArt = true)
                                                Text(
                                                    text = track.title,
                                                    style = MaterialTheme.typography.headlineMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 25.sp
                                                    ),
                                                    color = OnArt.fg,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.clickable { onOpenAlbum(track.albumId) }
                                                )
                                            }
                                            Text(
                                                text = Catalog.artistNames(track),
                                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                                                color = OnArt.dim,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.clickable {
                                                    track.artistIds.firstOrNull()?.let(onOpenArtist)
                                                }
                                            )
                                        }
                                        StarBounceButton(
                                            liked = track.id in state.liked,
                                            onClick = { onToggleLike(track.id) },
                                            onArt = true
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        IconButton(
                                            onClick = { onOpenMenu(track.id) },
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(OnArt.fill)
                                        ) {
                                            Icon(Icons.Rounded.MoreHoriz, contentDescription = "Más opciones", tint = OnArt.fg)
                                        }
                                    }
                                }
                            }
                        }

                        PlayerMode.LYRICS -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (track != null) {
                                    CompactTrackHeader(track, state, onBackToCover = { mode = PlayerMode.COVER }, onToggleLike, onOpenMenu)
                                    LyricsView(
                                        track = track,
                                        state = state,
                                        onSeek = onSeek,
                                        onRetry = { onLoadLyrics(track) }
                                    )
                                } else {
                                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Usa el botón de letra LRCLIB junto al título para ver letras en vivo.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = OnArt.dim,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        PlayerMode.QUEUE -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (track != null) {
                                    CompactTrackHeader(track, state, onBackToCover = { mode = PlayerMode.COVER }, onToggleLike, onOpenMenu)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                ) {
                                    Text("Cola · ${state.source}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = OnArt.fg)
                                    if (!isPureYt) {
                                        Text(
                                            text = if (editingQueue) "Listo" else "Editar",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = OnArt.dim,
                                            modifier = Modifier
                                                .clickable { editingQueue = !editingQueue }
                                                .padding(8.dp)
                                        )
                                    }
                                }
                                if (isPureYt) {
                                    if (state.ytQueue.isEmpty()) {
                                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                            Text("No hay más canciones en la cola de YouTube.", style = MaterialTheme.typography.bodyMedium, color = OnArt.dim, textAlign = TextAlign.Center)
                                        }
                                    } else {
                                        LazyColumn(modifier = Modifier.weight(1f)) {
                                            itemsIndexed(state.ytQueue.distinctBy { it.videoId }, key = { _, y -> y.videoId }) { idx, qYt ->
                                                val isCur = qYt.videoId == activeYt?.videoId
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(if (isCur) OnArt.fill else Color.Transparent)
                                                        .clickable {
                                                            onPlayYouTubeQueue(state.ytQueue, idx, state.source)
                                                            mode = PlayerMode.COVER
                                                        }
                                                        .padding(horizontal = 8.dp, vertical = 8.dp)
                                                ) {
                                                    RemoteCoverImage(url = qYt.thumbnailUrl, highResVideoId = qYt.videoId, size = 46.dp, radius = 8.dp, contentDescription = qYt.title)
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(qYt.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = if (isCur) FontWeight.Bold else FontWeight.Medium), color = OnArt.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text(qYt.channelTitle, style = MaterialTheme.typography.bodySmall, color = OnArt.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    val upcoming = state.queue.drop(state.index + 1)
                                    if (upcoming.isEmpty()) {
                                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                            Text(
                                                text = if (state.autoplay) "Al terminar seguirá con música parecida." else "No hay más canciones en la cola.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = OnArt.dim,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    } else {
                                        LazyColumn(modifier = Modifier.weight(1f)) {
                                            itemsIndexed(upcoming, key = { i, id -> "$id-$i" }) { relIdx, trackId ->
                                                val absIdx = state.index + 1 + relIdx
                                                val qTrack = Catalog.getTrack(trackId, state.localTracks)
                                                if (qTrack != null) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable(enabled = !editingQueue) { onJumpTo(absIdx) }
                                                            .padding(vertical = 8.dp)
                                                    ) {
                                                        CoverImage(resId = Catalog.coverResOf(qTrack), size = 44.dp, radius = 8.dp)
                                                        Spacer(modifier = Modifier.width(12.dp))
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(qTrack.title, style = MaterialTheme.typography.titleSmall, color = OnArt.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                            Text(Catalog.artistNames(qTrack), style = MaterialTheme.typography.bodySmall, color = OnArt.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        }
                                                        if (editingQueue) {
                                                            IconButton(
                                                                enabled = relIdx > 0,
                                                                onClick = { onMoveQueueItem(absIdx, absIdx - 1) }
                                                            ) {
                                                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Subir", tint = if (relIdx > 0) OnArt.fg else OnArt.faint, modifier = Modifier.size(18.dp))
                                                            }
                                                            IconButton(
                                                                enabled = relIdx < upcoming.lastIndex,
                                                                onClick = { onMoveQueueItem(absIdx, absIdx + 1) }
                                                            ) {
                                                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Bajar", tint = if (relIdx < upcoming.lastIndex) OnArt.fg else OnArt.faint, modifier = Modifier.size(18.dp))
                                                            }
                                                            IconButton(onClick = { onRemoveFromQueue(absIdx) }) {
                                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Quitar", tint = OnArt.fg, modifier = Modifier.size(18.dp))
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Unified Scrubber + ALWAYS-PRESENT Play/Pause/Prev/Next controls (for BOTH Cover & Video modes!)
            val isYtPlayback = activeYt != null
            val activePos = if (isYtPlayback) state.ytPosition else state.position
            val activeDur = if (isYtPlayback) state.ytDuration else (track?.duration ?: 0)
            val durationF = activeDur.coerceAtLeast(1).toFloat()

            FluidBar(
                value = if (activeDur > 0) (activePos.toFloat() / durationF).coerceIn(0f, 1f) else 0f,
                onValueChange = { frac ->
                    if (activeDur > 0) onSeek((frac * durationF).toInt())
                },
                activeColor = OnArt.fg,
                trackColor = OnArt.fill,
                restingHeight = 6.dp,
                activeHeight = 12.dp,
                touchHeight = 36.dp,
                modifier = Modifier.testTag("player_scrubber")
            )
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(Catalog.formatTime(activePos), style = MaterialTheme.typography.labelSmall, color = OnArt.dim)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(OnArt.fill)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = when {
                            isYtPlayback && isPureYt && state.ytQueue.size > 1 -> "YouTube Oficial · ${state.ytQueueIndex + 1}/${state.ytQueue.size}"
                            isYtPlayback -> "YouTube Oficial"
                            track?.localUri != null -> "Audio local · Lossless"
                            else -> "ESSNT"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = OnArt.dim
                    )
                }
                Text(
                    text = if (activeDur > 0) "-${Catalog.formatTime((activeDur - activePos).coerceAtLeast(0))}" else "--:--",
                    style = MaterialTheme.typography.labelSmall,
                    color = OnArt.dim
                )
            }

            // Main Transport Controls — ALWAYS rendered whether Cover or Video!
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                IconButton(onClick = onPrevious, modifier = Modifier.size(64.dp).testTag("player_prev_button")) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Anterior", tint = OnArt.fg, modifier = Modifier.size(46.dp))
                }
                IconButton(onClick = onTogglePlay, modifier = Modifier.size(80.dp).testTag("player_play_pause_button")) {
                    Icon(
                        imageVector = if (state.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (state.playing) "Pausar" else "Reproducir",
                        tint = OnArt.fg,
                        modifier = Modifier.size(62.dp)
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.size(64.dp).testTag("player_next_button")) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Siguiente", tint = OnArt.fg, modifier = Modifier.size(46.dp))
                }
            }

            // Volume Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.AutoMirrored.Rounded.VolumeDown, contentDescription = null, tint = OnArt.dim, modifier = Modifier.size(18.dp))
                FluidBar(
                    value = state.volume,
                    onValueChange = onVolumeChange,
                    activeColor = OnArt.fg.copy(alpha = 0.85f),
                    trackColor = OnArt.fill,
                    restingHeight = 6.dp,
                    activeHeight = 11.dp,
                    touchHeight = 36.dp,
                    modifier = Modifier.weight(1f).padding(horizontal = 10.dp).testTag("player_volume_bar")
                )
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = OnArt.dim, modifier = Modifier.size(18.dp))
            }

            // Bottom Actions Row: Lyrics, Output/Speed/Timer pill, Queue
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 2.dp)
            ) {
                IconButton(
                    onClick = { mode = if (mode == PlayerMode.LYRICS) PlayerMode.COVER else PlayerMode.LYRICS },
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (mode == PlayerMode.LYRICS) OnArt.faint else Color.Transparent)
                        .testTag("player_lyrics_toggle")
                ) {
                    Icon(Icons.Rounded.FormatQuote, contentDescription = "Letras", tint = OnArt.fg, modifier = Modifier.size(24.dp))
                }

                if (mode == PlayerMode.QUEUE) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(OnArt.fill)
                    ) {
                        IconButton(onClick = onToggleShuffle, modifier = Modifier.background(if (state.shuffle) OnArt.faint else Color.Transparent)) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = "Aleatorio", tint = OnArt.fg, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = onCycleRepeat, modifier = Modifier.background(if (state.repeat != RepeatMode.OFF) OnArt.faint else Color.Transparent)) {
                            Icon(
                                imageVector = if (state.repeat == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                contentDescription = "Repetir",
                                tint = OnArt.fg,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = onToggleAutoplay, modifier = Modifier.background(if (state.autoplay) OnArt.faint else Color.Transparent)) {
                            Icon(Icons.Rounded.AllInclusive, contentDescription = "Continua", tint = OnArt.fg, modifier = Modifier.size(20.dp))
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        IconButton(onClick = { showSpeedSheet = true }) {
                            Icon(Icons.Rounded.Speed, contentDescription = "Velocidad y temporizador", tint = OnArt.dim, modifier = Modifier.size(22.dp))
                        }
                        IconButton(onClick = { showOutputSheet = true }) {
                            Icon(Icons.Rounded.Cast, contentDescription = "Salida de audio", tint = OnArt.dim, modifier = Modifier.size(22.dp))
                        }
                    }
                }

                IconButton(
                    onClick = { mode = if (mode == PlayerMode.QUEUE) PlayerMode.COVER else PlayerMode.QUEUE },
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (mode == PlayerMode.QUEUE) OnArt.faint else Color.Transparent)
                        .testTag("player_queue_toggle")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "Cola", tint = OnArt.fg, modifier = Modifier.size(24.dp))
                }
            }
        }
    }

    // Audio Output Push Bubble
    if (showOutputSheet) {
        GlassBubbleDialog(onDismissRequest = { showOutputSheet = false }) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(20.dp)
            ) {
                Text("Salida de audio", style = MaterialTheme.typography.titleLarge, color = visuals.foreground)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(visuals.surfaceElevated)
                        .padding(16.dp)
                ) {
                    Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = visuals.foreground)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Este teléfono", style = MaterialTheme.typography.titleMedium, color = visuals.foreground)
                        Text("Reproduciendo aquí", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                    }
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = visuals.accent)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(visuals.surfaceElevated)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = visuals.mutedForeground)
                    FluidBar(
                        value = state.volume,
                        onValueChange = onVolumeChange,
                        activeColor = visuals.foreground,
                        trackColor = visuals.border,
                        modifier = Modifier.weight(1f).padding(start = 12.dp)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(visuals.surfaceElevated.copy(alpha = 0.5f))
                        .padding(16.dp)
                ) {
                    Icon(Icons.Rounded.Cast, contentDescription = null, tint = visuals.mutedForeground)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Google Cast y AirPlay", style = MaterialTheme.typography.titleMedium, color = visuals.mutedForeground)
                        Text("Disponible con integración externa", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(visuals.surfaceElevated)
                        .clickable {
                            showOutputSheet = false
                            onOpenQualitySettings()
                        }
                        .padding(16.dp)
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = visuals.foreground)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Calidad de audio", style = MaterialTheme.typography.titleMedium, color = visuals.foreground)
                        Text("Wi-Fi: ${state.getSettingString("calidad", "wifi")}", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                    }
                }
            }
        }
    }

    // Speed & Sleep Timer Push Bubble
    if (showSpeedSheet) {
        GlassBubbleDialog(onDismissRequest = { showSpeedSheet = false }) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(20.dp)
            ) {
                Text("Velocidad de reproducción", style = MaterialTheme.typography.titleLarge, color = visuals.foreground)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                        val active = state.playbackSpeed == speed
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(if (active) visuals.accent else visuals.surfaceElevated)
                                .clickable { onSetSpeed(speed) }
                        ) {
                            Text(
                                text = "${speed}×",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) visuals.accentForeground else visuals.foreground
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = visuals.foreground)
                    Text("Temporizador de apagado", style = MaterialTheme.typography.titleLarge, color = visuals.foreground)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf<Pair<String, Int?>>("Off" to null, "15 m" to 15, "30 m" to 30, "60 m" to 60).forEach { (label, mins) ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(visuals.surfaceElevated)
                                .clickable {
                                    onSetSleep(mins)
                                    showSpeedSheet = false
                                }
                        ) {
                            Text(label, style = MaterialTheme.typography.labelLarge, color = visuals.foreground)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactTrackHeader(
    track: Track,
    state: EssntUiState,
    onBackToCover: () -> Unit,
    onToggleLike: (String) -> Unit,
    onOpenMenu: (String) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        CoverImage(
            resId = Catalog.coverResOf(track),
            size = 50.dp,
            radius = 10.dp,
            modifier = Modifier.clickable(onClick = onBackToCover)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(track.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = OnArt.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(Catalog.artistNames(track), style = MaterialTheme.typography.bodySmall, color = OnArt.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        StarBounceButton(liked = track.id in state.liked, onClick = { onToggleLike(track.id) }, onArt = true)
        IconButton(onClick = { onOpenMenu(track.id) }) {
            Icon(Icons.Rounded.MoreHoriz, contentDescription = "Más opciones", tint = OnArt.fg)
        }
    }
}

@Composable
private fun LyricsView(
    track: Track,
    state: EssntUiState,
    onSeek: (Int) -> Unit,
    onRetry: () -> Unit
) {
    val lyrics = state.lyricsMap[track.id] ?: Catalog.sampleLyricsFor(track.id)
    val fontSize = when (state.getSettingString("accesibilidad", "tamanoLetra")) {
        "s" -> 22.sp
        "l" -> 32.sp
        else -> 27.sp
    }
    val listState = rememberLazyListState()

    if (state.lyricsLoading && lyrics == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CircularProgressIndicator(color = OnArt.fg)
                Text("Buscando letras en LRCLIB…", style = MaterialTheme.typography.bodyMedium, color = OnArt.dim)
            }
        }
        return
    }

    val synced = lyrics?.synced
    if (synced != null && synced.isNotEmpty()) {
        val activeIdx = synced.indexOfLast { it.at <= state.position.toFloat() }
        LaunchedEffect(activeIdx) {
            if (activeIdx >= 0) {
                listState.animateScrollToItem((activeIdx - 1).coerceAtLeast(0))
            }
        }
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize().padding(top = 12.dp)
        ) {
            itemsIndexed(synced) { i, line ->
                val isActive = i == activeIdx
                val alpha by animateFloatAsState(
                    targetValue = if (isActive) 1f else 0.42f,
                    animationSpec = tween(260),
                    label = "lyricAlpha"
                )
                Text(
                    text = line.text,
                    fontSize = fontSize,
                    lineHeight = fontSize * 1.24f,
                    fontWeight = FontWeight.Bold,
                    color = OnArt.fg.copy(alpha = alpha),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSeek(line.at.toInt()) }
                        .padding(vertical = 4.dp)
                )
            }
            item {
                Text(
                    text = "Fuente: ${lyrics.source}",
                    style = MaterialTheme.typography.bodySmall,
                    color = OnArt.dim,
                    modifier = Modifier.padding(top = 12.dp, bottom = 36.dp)
                )
            }
        }
    } else if (lyrics?.plain != null) {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(top = 12.dp)) {
            item {
                Text(
                    text = lyrics.plain,
                    fontSize = 20.sp,
                    lineHeight = 30.sp,
                    color = OnArt.fg,
                    modifier = Modifier.padding(bottom = 24.dp)
                )
                Text("Fuente: ${lyrics.source}", style = MaterialTheme.typography.bodySmall, color = OnArt.dim)
            }
        }
    } else {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(24.dp)) {
                Icon(Icons.Rounded.FormatQuote, contentDescription = null, tint = OnArt.dim, modifier = Modifier.size(36.dp))
                Text("Letra no disponible", style = MaterialTheme.typography.titleLarge, color = OnArt.fg)
                Text(
                    text = state.lyricsError ?: "No encontramos letra sincronizada para esta canción en LRCLIB.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnArt.dim,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Reintentar",
                    style = MaterialTheme.typography.labelLarge,
                    color = OnArt.fg,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(OnArt.fill)
                        .clickable(onClick = onRetry)
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun MediaViewDoubleCapsule(
    selected: MediaView,
    onSelect: (MediaView) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.28f))
            .border(0.8.dp, OnArt.fg.copy(alpha = 0.24f), CircleShape)
            .padding(4.dp)
            .testTag("player_media_capsule")
    ) {
        val options = listOf(
            Triple(MediaView.PORTADA, "Portada", Icons.Rounded.Image),
            Triple(MediaView.VIDEO, "Video", Icons.Rounded.PlayCircle)
        )
        options.forEach { (view, label, icon) ->
            val active = view == selected
            val pillBg by animateColorAsState(
                targetValue = if (active) OnArt.fg.copy(alpha = 0.24f) else Color.Transparent,
                animationSpec = tween(220),
                label = "capsuleBg"
            )
            val contentTint by animateColorAsState(
                targetValue = if (active) OnArt.fg else OnArt.fg.copy(alpha = 0.68f),
                animationSpec = tween(200),
                label = "capsuleTint"
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(pillBg)
                    .clickable { onSelect(view) }
                    .padding(horizontal = 18.dp)
                    .testTag("player_capsule_${view.name.lowercase()}")
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = contentTint, modifier = Modifier.size(16.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = contentTint
                )
            }
        }
    }
}

private const val YT_EMBED_ORIGIN = "https://com.aistudio.essntmusic.xqkwmr"
private const val YT_EMBED_BASE_URL = "https://com.aistudio.essntmusic.xqkwmr/"

private fun describeYouTubeError(code: Int): String = when (code) {
    2 -> "El identificador de este video no es válido (código 2)."
    5 -> "El reproductor web no pudo decodificar este video (código 5)."
    100 -> "Este video no está disponible o es privado (código 100)."
    101, 150 -> "El propietario restringió la reproducción integrada (código $code)."
    152, 153 -> "YouTube bloqueó la configuración integrada (código $code)."
    else -> "No se pudo reproducir este video integrado (código $code)."
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YouTubeIFrameCard(
    video: YouTubeTrack,
    playing: Boolean,
    volume: Float,
    playbackSpeed: Float,
    seekSerial: Long,
    seekTargetSec: Int,
    externalReloadSignal: Int,
    interactive: Boolean,
    onPlayingSynced: (Boolean) -> Unit,
    onProgress: (Int, Int) -> Unit,
    onPlaybackError: (String?) -> Unit,
    onEnded: () -> Unit,
    onOpenExternal: () -> Unit,
    cornerRadius: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var playerErrorCode by remember(video.videoId) { mutableIntStateOf(0) }
    var embedAttempt by remember(video.videoId) { mutableIntStateOf(0) }
    var reloadNonce by remember(video.videoId) { mutableIntStateOf(0) }
    var lastHandledSeek by remember(video.videoId) { mutableStateOf(0L) }
    var lastReloadSignal by remember(video.videoId) { mutableIntStateOf(externalReloadSignal) }

    val latestOnPlayingSynced by rememberUpdatedState(onPlayingSynced)
    val latestOnProgress by rememberUpdatedState(onProgress)
    val latestOnPlaybackError by rememberUpdatedState(onPlaybackError)
    val latestOnEnded by rememberUpdatedState(onEnded)
    val latestOnOpenExternal by rememberUpdatedState(onOpenExternal)
    val latestPlaying by rememberUpdatedState(playing)
    val latestVolume by rememberUpdatedState(volume)
    val latestSpeed by rememberUpdatedState(playbackSpeed)

    val useNoCookie = embedAttempt >= 1
    val html = remember(video.videoId, reloadNonce, useNoCookie) {
        buildYouTubePlayerHtml(video.videoId, useNoCookie = useNoCookie)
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
        wv.evaluateJavascript("window.essntSetPlaying(${if (playing) "true" else "false"});", null)
    }

    LaunchedEffect(volume, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        val pct = (volume * 100f).toInt().coerceIn(0, 100)
        wv.evaluateJavascript("window.essntSetVolume($pct);", null)
    }

    LaunchedEffect(playbackSpeed, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        wv.evaluateJavascript("window.essntSetSpeed($playbackSpeed);", null)
    }

    LaunchedEffect(seekSerial, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (seekSerial != lastHandledSeek && seekSerial > 0L) {
            lastHandledSeek = seekSerial
            wv.evaluateJavascript("window.essntSeekTo($seekTargetSec);", null)
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color.Black)
            .border(0.8.dp, OnArt.fg.copy(alpha = 0.24f), RoundedCornerShape(cornerRadius))
            .testTag("player_youtube_iframe")
    ) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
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
                    // Keep the device's real Chromium version while stripping the WebView marker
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
                                    latestOnPlaybackError(null)
                                    val pct = (latestVolume * 100f).toInt().coerceIn(0, 100)
                                    evaluateJavascript(
                                        "window.essntInitState(${if (latestPlaying) "true" else "false"}, $pct, $latestSpeed);",
                                        null
                                    )
                                }
                            }

                            @JavascriptInterface
                            fun onStateChange(ytState: Int) {
                                mainHandler.post {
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
                                    latestOnProgress(curSec, durSec)
                                }
                            }

                            @JavascriptInterface
                            fun onPlayerError(code: Int) {
                                mainHandler.post {
                                    val canFallbackNoCookie = embedAttempt == 0 &&
                                        (code == 153 || code == 152 || code == 150 || code == 101 || code == 5)
                                    if (canFallbackNoCookie) {
                                        embedAttempt = 1
                                        reloadNonce++
                                        playerErrorCode = 0
                                        latestOnPlaybackError(null)
                                    } else {
                                        playerErrorCode = code
                                        latestOnPlaybackError(describeYouTubeError(code))
                                    }
                                }
                            }
                        },
                        "EssntYtBridge"
                    )
                    tag = "${video.videoId}::$embedAttempt::$reloadNonce"
                    webViewRef = this
                    loadDataWithBaseURL(YT_EMBED_BASE_URL, html, "text/html", "UTF-8", null)
                }
            },
            update = { webView ->
                webViewRef = webView
                val expectedTag = "${video.videoId}::$embedAttempt::$reloadNonce"
                if (webView.tag != expectedTag) {
                    webView.tag = expectedTag
                    webView.loadDataWithBaseURL(YT_EMBED_BASE_URL, html, "text/html", "UTF-8", null)
                }
            },
            onRelease = { webView ->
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
                    .background(Color.Black.copy(alpha = 0.84f))
                    .padding(16.dp)
            ) {
                Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = OnArt.fg, modifier = Modifier.size(30.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = describeYouTubeError(playerErrorCode),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnArt.dim,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                            .padding(horizontal = 14.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = OnArt.fg, modifier = Modifier.size(16.dp))
                        Text("Reintentar", style = MaterialTheme.typography.labelMedium, color = OnArt.fg)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(OnArt.fill)
                            .clickable(onClick = onOpenExternal)
                            .padding(horizontal = 14.dp)
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = OnArt.fg, modifier = Modifier.size(16.dp))
                        Text("Abrir en YouTube", style = MaterialTheme.typography.labelMedium, color = OnArt.fg)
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
              var desiredVolume = 80;
              var desiredSpeed = 1.0;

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

              function applyDesiredState() {
                try {
                  if (ytPlayer && typeof ytPlayer.unMute === 'function') ytPlayer.unMute();
                  else sendCmd('unMute', []);
                  if (ytPlayer && typeof ytPlayer.setVolume === 'function') ytPlayer.setVolume(desiredVolume);
                  else sendCmd('setVolume', [desiredVolume]);
                  if (ytPlayer && typeof ytPlayer.setPlaybackRate === 'function') ytPlayer.setPlaybackRate(desiredSpeed);
                  else sendCmd('setPlaybackRate', [desiredSpeed]);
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
                      if (window.EssntYtBridge) window.EssntYtBridge.onReady();
                      applyDesiredState();
                    },
                    onStateChange: function(e) {
                      if (window.EssntYtBridge) window.EssntYtBridge.onStateChange(e.data);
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
                  } else if (!ytReady && msg.event === 'onStateChange' && typeof msg.info === 'number') {
                    window.EssntYtBridge.onStateChange(msg.info);
                  } else if (!ytReady && msg.event === 'infoDelivery' && msg.info) {
                    if (typeof msg.info.playerState === 'number') {
                      window.EssntYtBridge.onStateChange(msg.info.playerState);
                    }
                    if (typeof msg.info.currentTime === 'number' && typeof msg.info.duration === 'number' && msg.info.duration > 0) {
                      window.EssntYtBridge.onTimeUpdate(Math.floor(msg.info.currentTime), Math.floor(msg.info.duration));
                    }
                  }
                } catch (_) {}
              });

              window.essntInitState = function(shouldPlay, volPct, speed) {
                desiredPlaying = shouldPlay;
                desiredVolume = volPct;
                desiredSpeed = speed;
                applyDesiredState();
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

              window.essntSetVolume = function(volPct) {
                desiredVolume = volPct;
                try {
                  if (ytPlayer && ytReady && typeof ytPlayer.setVolume === 'function') ytPlayer.setVolume(volPct);
                  else sendCmd('setVolume', [volPct]);
                } catch (_) {
                  sendCmd('setVolume', [volPct]);
                }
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
                try {
                  if (ytPlayer && ytReady && typeof ytPlayer.seekTo === 'function') ytPlayer.seekTo(sec, true);
                  else sendCmd('seekTo', [sec, true]);
                } catch (_) {
                  sendCmd('seekTo', [sec, true]);
                }
              };

              setInterval(function() {
                if (!ytPlayer || !ytReady || !window.EssntYtBridge) return;
                try {
                  if (typeof ytPlayer.getCurrentTime === 'function' && typeof ytPlayer.getDuration === 'function') {
                    var c = Math.floor(ytPlayer.getCurrentTime() || 0);
                    var d = Math.floor(ytPlayer.getDuration() || 0);
                    if (d > 0) window.EssntYtBridge.onTimeUpdate(c, d);
                  }
                } catch (_) {}
              }, 750);
            </script>
          </body>
        </html>
    """.trimIndent()
}
