package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.abs
import com.example.audio.AudioDeviceKind
import com.example.audio.AudioOutputManager
import com.example.audio.ConnectedAudioDevice
import com.example.audio.ExtremeAudioEngine
import com.example.data.Catalog
import com.example.data.EssntUiState
import com.example.data.LyricsSyncTiming
import com.example.data.LyricsTranslator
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
import com.example.audio.RealSpectrumState
import com.example.data.SmartQueueEngine
import com.example.data.VibeAudioIntelligence
import com.example.data.VibeHelloEngine
import com.example.ui.components.DeepGlassPanel
import com.example.ui.components.DeepGlassPopoverMenu
import com.example.ui.components.RealSpectrumVisualizer
import com.example.ui.components.SwipeTrackRow
import com.example.ui.components.VibeHelloTransitionBanner
import androidx.compose.material.icons.outlined.Info
import com.example.ui.components.rememberRemoteBitmap
import com.example.ui.theme.LocalEssntVisuals
import com.example.ui.theme.OnArt
import com.example.ui.theme.extractAmbientCoverColors
import com.example.ui.theme.mixColor
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class PlayerMode { COVER, LYRICS, QUEUE }
private enum class MediaView { PORTADA, VIDEO }

/**
 * Prevents touch events on empty/non-interactive areas of the expanded player
 * from passing through to underlying playlist rows or screens.
 */
private fun Modifier.blockBackgroundTouches(): Modifier =
    this.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                event.changes.forEach { change ->
                    if (!change.isConsumed) change.consume()
                }
            }
        }
    }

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
    onOpenYouTubeTrackMenu: (YouTubeTrack) -> Unit = {},
    onOpenArtist: (String) -> Unit,
    onOpenArtistProfile: (String) -> Unit = {},
    onOpenAlbum: (String) -> Unit,
    onOpenQualitySettings: () -> Unit,
    onSetBoostLevel: (String) -> Unit = {},
    onSetQualityTier: (String) -> Unit = {},
    onToggleUltraDsp: (Boolean) -> Unit = {},
    onToggleExtremeMode: (Boolean) -> Unit = {},
    onSetExtremeIntensity: (Int) -> Unit = {},
    onToggleSmartTranslation: (Boolean) -> Unit = {},
    onPlayYouTubeNext: (YouTubeTrack) -> Unit = {},
    onRemoveFromYtQueue: (Int) -> Unit = {},
    onLoadLyrics: (Track) -> Unit,
    onLoadYouTubeTrackLyrics: (YouTubeTrack, Boolean) -> Unit = { _, _ -> },
    onLoadYouTubeLyrics: (String, String) -> Unit,
    onFindYouTubeVideo: (Track) -> Unit,
    ytPlaybackError: String? = null,
    searchingAltYt: Boolean = false,
    onRetryYouTube: () -> Unit = {},
    onFindAlternateYouTube: () -> Unit = {},
    onVideoSlotBoundsChanged: (Rect?) -> Unit = {},
    onOpenSearch: () -> Unit,
    miniPlayerBounds: Rect? = null,
    hasBottomBar: Boolean = true,
    navCollapsed: Boolean = false,
    onCollapseProgress: (Float) -> Unit = {},
    visualizerState: RealSpectrumState = RealSpectrumState()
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
    var showOutputSheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showAudioIntel by remember { mutableStateOf(false) }
    var editingQueue by remember { mutableStateOf(false) }
    var immersiveLyrics by remember { mutableStateOf(false) }
    var lyricsInteractionTick by remember { mutableIntStateOf(0) }
    var activeOutputLabel by remember {
        mutableStateOf(
            runCatching {
                val outputs = AudioOutputManager.getActiveAudioOutputs(context)
                outputs.firstOrNull { it.isActiveOutput && it.kind != AudioDeviceKind.PHONE_SPEAKER }?.name
                    ?: outputs.firstOrNull { it.isActiveOutput }?.name
                    ?: outputs.firstOrNull()?.name
            }.getOrNull().orEmpty()
        )
    }
    DisposableEffect(context) {
        val am = context.getSystemService(AudioManager::class.java)
        val refreshOutput = {
            activeOutputLabel = runCatching {
                val outputs = AudioOutputManager.getActiveAudioOutputs(context)
                outputs.firstOrNull { it.isActiveOutput && it.kind != AudioDeviceKind.PHONE_SPEAKER }?.name
                    ?: outputs.firstOrNull { it.isActiveOutput }?.name
                    ?: outputs.firstOrNull()?.name
            }.getOrNull().orEmpty()
        }
        val callback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && am != null) {
            object : AudioDeviceCallback() {
                override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) = refreshOutput()
                override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) = refreshOutput()
            }.also { am.registerAudioDeviceCallback(it, Handler(Looper.getMainLooper())) }
        } else null
        refreshOutput()
        onDispose {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && am != null && callback != null) {
                runCatching { am.unregisterAudioDeviceCallback(callback) }
            }
        }
    }

    LaunchedEffect(mode, state.playing, immersiveLyrics, lyricsInteractionTick, track?.id, activeYt?.videoId) {
        if (mode != PlayerMode.LYRICS || !state.playing) {
            immersiveLyrics = false
        } else if (!immersiveLyrics) {
            delay(6000L)
            if (mode == PlayerMode.LYRICS && state.playing) {
                immersiveLyrics = true
            }
        }
    }

    val dismissOffset = remember { Animatable(0f) }
    val density = LocalDensity.current
    var maxCollapseTravelPx by remember { mutableFloatStateOf(1600f) }
    var isClosingPlayer by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isClosingPlayer = false
        dismissOffset.snapTo(0f)
    }
    DisposableEffect(Unit) {
        onDispose { onCollapseProgress(0f) }
    }

    fun animateClose() {
        if (isClosingPlayer) return
        isClosingPlayer = true
        scope.launch {
            dismissOffset.animateTo(
                targetValue = maxCollapseTravelPx,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            )
            onClose()
        }
    }

    fun settleDismissDrag(lastDeltaY: Float) {
        scope.launch {
            val shouldDismiss = dismissOffset.value > maxCollapseTravelPx * 0.16f ||
                (lastDeltaY > 12f && dismissOffset.value > 24f)
            if (shouldDismiss) {
                animateClose()
            } else {
                isClosingPlayer = false
                dismissOffset.animateTo(
                    0f,
                    spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
    }

    BackHandler { animateClose() }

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
                .blockBackgroundTouches()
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

    LaunchedEffect(track?.id, activeYt?.videoId, mode) {
        if (mode == PlayerMode.LYRICS) {
            when {
                !isPureYt && track != null -> onLoadLyrics(track)
                activeYt != null -> onLoadYouTubeTrackLyrics(activeYt, false)
            }
        }
    }

    val tinted = state.getSettingBool("apariencia", "fondo")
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

    val showVideoCard = mode == PlayerMode.COVER && mediaView == MediaView.VIDEO
    val showFullBleedArt = mode == PlayerMode.COVER && mediaView == MediaView.PORTADA
    val ytCoverBitmap = rememberRemoteBitmap(
        url = activeYt?.thumbnailUrl,
        highResVideoId = activeYt?.videoId
    )
    val localCoverBitmap by produceState<Bitmap?>(initialValue = null, track?.id) {
        value = track?.let {
            withContext(Dispatchers.IO) {
                runCatching {
                    val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                    BitmapFactory.decodeResource(context.resources, Catalog.coverResOf(it), opts)
                }.getOrNull()
            }
        }
    }
    val activeCoverBitmap = if (activeYt != null && (isPureYt || track == null)) ytCoverBitmap else localCoverBitmap
    val ambientPalette by produceState(
        initialValue = Triple(baseTint, baseTint, baseTint),
        activeCoverBitmap,
        baseTint
    ) {
        value = withContext(Dispatchers.Default) {
            extractAmbientCoverColors(activeCoverBitmap, baseTint)
        }
    }
    val ambientTop by animateColorAsState(ambientPalette.first, tween(650), label = "ambientTop")
    val ambientMid by animateColorAsState(ambientPalette.second, tween(650), label = "ambientMid")
    val ambientBottom by animateColorAsState(ambientPalette.third, tween(650), label = "ambientBottom")

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .blockBackgroundTouches()
    ) {
        val isLandscape = maxWidth > maxHeight && maxWidth >= 560.dp
        val useSideRail = isLandscape && hasBottomBar
        val navBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val fallbackLeftDp = when {
            useSideRail -> 94.dp
            !isLandscape && hasBottomBar && navCollapsed -> 76.dp
            else -> 14.dp
        }
        val fallbackRightDp = when {
            useSideRail -> 16.dp
            !isLandscape && hasBottomBar && navCollapsed -> 76.dp
            else -> 14.dp
        }
        val fallbackHeightDp = if (useSideRail || (!isLandscape && hasBottomBar && navCollapsed)) 54.dp else 62.dp
        val fallbackBottomDp = when {
            !isLandscape && hasBottomBar && !navCollapsed -> navBottomDp + 88.dp
            else -> navBottomDp + 10.dp
        }
        val targetLeftDp = miniPlayerBounds?.let { with(density) { it.left.toDp().coerceAtLeast(0.dp) } } ?: fallbackLeftDp
        val targetRightDp = miniPlayerBounds?.let {
            with(density) { (maxWidth.toPx() - it.right).coerceAtLeast(0f).toDp() }
        } ?: fallbackRightDp
        val targetBottomDp = miniPlayerBounds?.let {
            with(density) { (maxHeight.toPx() - it.bottom).coerceAtLeast(0f).toDp() }
        } ?: fallbackBottomDp
        val targetHeightDp = miniPlayerBounds?.let {
            with(density) { it.height.toDp().coerceAtLeast(44.dp) }
        } ?: fallbackHeightDp
        val targetTopDp = miniPlayerBounds?.let {
            with(density) { it.top.toDp().coerceAtLeast(0.dp) }
        } ?: (maxHeight - targetHeightDp - targetBottomDp).coerceAtLeast(0.dp)

        val maxHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
        val targetTopPx = with(density) { targetTopDp.toPx() }
        val computedTravelPx = targetTopPx.coerceIn(220f, maxHeightPx)
        LaunchedEffect(computedTravelPx) {
            maxCollapseTravelPx = computedTravelPx
        }
        val collapseProgress = (dismissOffset.value / computedTravelPx).coerceIn(0f, 1f)
        val easedCollapse = FastOutSlowInEasing.transform(collapseProgress)

        LaunchedEffect(collapseProgress) {
            onCollapseProgress(collapseProgress)
            if (collapseProgress >= 0.03f) {
                onVideoSlotBoundsChanged(null)
            }
        }

        val leftMargin = lerp(0.dp, targetLeftDp, easedCollapse)
        val rightMargin = lerp(0.dp, targetRightDp, easedCollapse)
        val topMargin = lerp(0.dp, targetTopDp, easedCollapse)
        val bottomMargin = lerp(0.dp, targetBottomDp, easedCollapse)
        val dynamicCorner = lerp(0.dp, 32.dp, easedCollapse)
        val fullContentAlpha = (1f - collapseProgress * 1.65f).coerceIn(0f, 1f)
        val miniPreviewAlpha = ((collapseProgress - 0.14f) / 0.50f).coerceIn(0f, 1f)

        // Subtle backdrop scrim while player shrinks down into the mini-player dock
        if (collapseProgress > 0.002f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (0.42f * (1f - easedCollapse)).coerceIn(0f, 0.42f)))
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = leftMargin, end = rightMargin, top = topMargin, bottom = bottomMargin)
                .graphicsLayer {
                    shadowElevation = if (collapseProgress > 0.01f) 24f * (1f - collapseProgress * 0.25f) else 0f
                }
                .clip(RoundedCornerShape(dynamicCorner))
                .background(
                    Brush.verticalGradient(
                        colors = if (visuals.highContrastPlayer) {
                            listOf(mixColor(ambientTop, Color.Black, 0.42f), mixColor(ambientMid, Color.Black, 0.56f), mixColor(ambientBottom, Color.Black, 0.64f))
                        } else {
                            listOf(ambientTop, ambientMid, ambientBottom)
                        }
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = fullContentAlpha }
            ) {
                // Full-bleed blurred cover layer diffusing artwork seamlessly from top to bottom
                if (activeCoverBitmap != null && tinted) {
            Image(
                bitmap = activeCoverBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.26f
                        scaleY = 1.26f
                        alpha = if (visuals.highContrastPlayer) 0.58f else 0.92f
                    }
                    .blur(66.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to ambientTop.copy(alpha = 0.22f),
                            0.55f to ambientMid.copy(alpha = 0.36f),
                            1f to mixColor(ambientBottom, Color.Black, 0.24f).copy(alpha = 0.56f)
                        )
                    )
            )
        }

        // Full-Screen Edge-to-Edge Cover Artwork in PORTADA mode with seamless DstIn alpha fade (zero hard separation)
        if (showFullBleedArt && !isLandscape) {
            val swipePlayerEnabled = state.getSettingBool("gestos", "deslizarReproductor")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.60f)
                    .align(Alignment.TopCenter)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.Black,
                                0.50f to Color.Black,
                                0.72f to Color.Black.copy(alpha = 0.55f),
                                0.90f to Color.Black.copy(alpha = 0.12f),
                                1f to Color.Transparent
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
                    .pointerInput(track?.id ?: activeYt?.videoId, swipePlayerEnabled, computedTravelPx) {
                        val slop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            var dx = 0f
                            var dy = 0f
                            var axis = 0 // 0=undecided, 1=horizontal skip, 2=vertical dismiss-down
                            var lastDyStep = 0f
                            var trackedDragPx = dismissOffset.value
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull() ?: break
                                if (!change.pressed) {
                                    if (axis == 1 && swipePlayerEnabled) {
                                        if (dx < -110f) onNext()
                                        else if (dx > 110f) onPrevious()
                                    } else if (axis == 2) {
                                        settleDismissDrag(lastDyStep)
                                    }
                                    break
                                }
                                val delta = change.positionChange()
                                dx += delta.x
                                dy += delta.y
                                if (axis == 0) {
                                    if (dy > slop && dy > abs(dx) * 1.15f) {
                                        axis = 2
                                        trackedDragPx = dismissOffset.value
                                    } else if (swipePlayerEnabled && abs(dx) > slop && abs(dx) > abs(dy) * 1.15f) {
                                        axis = 1
                                    }
                                }
                                if (axis == 2) {
                                    change.consume()
                                    lastDyStep = delta.y
                                    trackedDragPx = (trackedDragPx + delta.y).coerceIn(0f, computedTravelPx)
                                    val snapTarget = trackedDragPx
                                    scope.launch { dismissOffset.snapTo(snapTarget) }
                                } else if (axis == 1) {
                                    change.consume()
                                }
                            }
                        }
                    }
            ) {
                if (activeYt != null && (isPureYt || track == null)) {
                    if (ytCoverBitmap != null) {
                        Image(
                            bitmap = ytCoverBitmap.asImageBitmap(),
                            contentDescription = activeYt.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(ambientTop, ambientMid)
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
                            modifier = Modifier.fillMaxSize()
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
                                colors = listOf(Color.Black.copy(alpha = 0.34f), Color.Transparent)
                            )
                        )
                )
            }
        }

        if (isLandscape) {
            DisposableEffect(showVideoCard, activeYt?.videoId) {
                if (!showVideoCard || activeYt == null) {
                    onVideoSlotBoundsChanged(null)
                }
                onDispose {
                    onVideoSlotBoundsChanged(null)
                }
            }
            val isYtPlayback = activeYt != null
            val activePos = if (isYtPlayback) state.ytPosition else state.position
            val activeDur = if (isYtPlayback) state.ytDuration else (track?.duration ?: 0)
            val effectiveDur = if (activeDur > 0) activeDur else if (isYtPlayback) 240 else 180
            val effectiveDurF = effectiveDur.toFloat()
            val durationF = activeDur.coerceAtLeast(1).toFloat()
            var isScrubbingLand by remember(track?.id, activeYt?.videoId) { mutableStateOf(false) }
            var scrubFracLand by remember(track?.id, activeYt?.videoId) { mutableFloatStateOf(0f) }
            val displayFracLand = if (isScrubbingLand) {
                scrubFracLand
            } else if (activeDur > 0) {
                (activePos.toFloat() / durationF).coerceIn(0f, 1f)
            } else 0f
            val shownPosLand = if (isScrubbingLand) (scrubFracLand * effectiveDurF).toInt() else activePos

            Row(
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                // LEFT PANE: Artwork / Live Video + Media Toggle
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(0.46f)
                        .fillMaxHeight()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .aspectRatio(if (showVideoCard && activeYt != null) 16f / 9f else 1f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.Black.copy(alpha = 0.25f))
                            .then(
                                if (showVideoCard && activeYt != null) {
                                    Modifier.onGloballyPositioned { coords ->
                                        if (collapseProgress < 0.03f) {
                                            onVideoSlotBoundsChanged(coords.boundsInRoot())
                                        }
                                    }
                                } else {
                                    var landArtLastDy by remember { mutableFloatStateOf(0f) }
                                    var landArtTrackedPx by remember { mutableFloatStateOf(0f) }
                                    Modifier.pointerInput(computedTravelPx) {
                                        detectVerticalDragGestures(
                                            onDragStart = {
                                                landArtLastDy = 0f
                                                landArtTrackedPx = dismissOffset.value
                                            },
                                            onDragEnd = { settleDismissDrag(landArtLastDy) },
                                            onDragCancel = { settleDismissDrag(0f) },
                                            onVerticalDrag = { _, dragAmount ->
                                                landArtLastDy = dragAmount
                                                landArtTrackedPx = (landArtTrackedPx + dragAmount).coerceIn(0f, computedTravelPx)
                                                val snapTarget = landArtTrackedPx
                                                scope.launch { dismissOffset.snapTo(snapTarget) }
                                            }
                                        )
                                    }
                                }
                            )
                    ) {
                        if (!(showVideoCard && activeYt != null)) {
                            if (activeYt != null && (isPureYt || track == null)) {
                                if (ytCoverBitmap != null) {
                                    Image(
                                        bitmap = ytCoverBitmap.asImageBitmap(),
                                        contentDescription = activeYt.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = OnArt.fg.copy(alpha = 0.3f), modifier = Modifier.size(64.dp))
                                }
                            } else if (track != null) {
                                Image(
                                    painter = painterResource(id = Catalog.coverResOf(track)),
                                    contentDescription = track.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                    if (activeYt != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        MediaViewDoubleCapsule(
                            selected = mediaView,
                            onSelect = { mediaView = it }
                        )
                    }
                }

                // RIGHT PANE: Close handle + Title/Controls OR Lyrics OR Queue
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .weight(0.54f)
                        .fillMaxHeight()
                ) {
                    // Compact top bar with source + swipe-down/tap close button
                    var landLastDy by remember { mutableFloatStateOf(0f) }
                    var landTrackedPx by remember { mutableFloatStateOf(0f) }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(computedTravelPx) {
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        landLastDy = 0f
                                        landTrackedPx = dismissOffset.value
                                    },
                                    onDragEnd = { settleDismissDrag(landLastDy) },
                                    onDragCancel = { settleDismissDrag(0f) },
                                    onVerticalDrag = { _, dragAmount ->
                                        landLastDy = dragAmount
                                        landTrackedPx = (landTrackedPx + dragAmount).coerceIn(0f, computedTravelPx)
                                        val snapTarget = landTrackedPx
                                        scope.launch { dismissOffset.snapTo(snapTarget) }
                                    }
                                )
                            }
                    ) {
                        Text(
                            text = "Reproduciendo desde ${state.source}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = OnArt.fg.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { animateClose() },
                            modifier = Modifier.testTag("player_close_handle")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Minimizar reproductor",
                                tint = OnArt.fg
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = mode,
                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                        label = "landscapePlayerMode",
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) { activeMode ->
                        when (activeMode) {
                            PlayerMode.COVER -> {
                                Column(
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    // Track metadata row
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            val titleText = when {
                                                activeYt != null && (isPureYt || mediaView == MediaView.VIDEO || track == null) ->
                                                    if (!isPureYt && track != null) track.title else activeYt.title
                                                track != null -> track.title
                                                else -> ""
                                            }
                                            val artistText = when {
                                                activeYt != null && (isPureYt || mediaView == MediaView.VIDEO || track == null) ->
                                                    if (!isPureYt && track != null) Catalog.artistNames(track) else activeYt.channelTitle
                                                track != null -> Catalog.artistNames(track)
                                                else -> ""
                                            }
                                            Text(
                                                text = titleText,
                                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                                color = OnArt.fg,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = artistText,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = OnArt.dim,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .clickable {
                                                        if (activeYt != null && (isPureYt || track == null)) {
                                                            val (parsedArtist, _) = YouTubeApi.extractArtistAndTitle(activeYt.title, activeYt.channelTitle)
                                                            onOpenArtistProfile(parsedArtist.ifBlank { activeYt.channelTitle })
                                                        } else {
                                                            track?.artistIds?.firstOrNull()?.let(onOpenArtist)
                                                        }
                                                    }
                                                    .padding(vertical = 2.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        if (activeYt != null && isPureYt) {
                                            val isYtLiked = state.ytLiked.any { it.videoId == activeYt.videoId }
                                            IconButton(onClick = { onToggleYtLike(activeYt) }) {
                                                Icon(
                                                    imageVector = if (isYtLiked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                    contentDescription = if (isYtLiked) "Quitar de favoritas" else "Guardar en favoritas",
                                                    tint = OnArt.fg
                                                )
                                            }
                                            IconButton(onClick = { onOpenYouTubeTrackMenu(activeYt) }) {
                                                Icon(Icons.Rounded.MoreHoriz, contentDescription = "Más opciones", tint = OnArt.fg)
                                            }
                                        } else if (track != null) {
                                            val isLiked = track.id in state.liked
                                            IconButton(onClick = { onToggleLike(track.id) }) {
                                                Icon(
                                                    imageVector = if (isLiked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                    contentDescription = if (isLiked) "Quitar de favoritas" else "Guardar en favoritas",
                                                    tint = OnArt.fg
                                                )
                                            }
                                            IconButton(onClick = { onOpenMenu(track.id) }) {
                                                Icon(Icons.Rounded.MoreHoriz, contentDescription = "Más opciones", tint = OnArt.fg)
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Scrubber
                                    FluidBar(
                                        value = displayFracLand,
                                        onValueChange = { frac ->
                                            isScrubbingLand = true
                                            scrubFracLand = frac.coerceIn(0f, 1f)
                                            if (!isYtPlayback) onSeek((scrubFracLand * effectiveDurF).toInt())
                                        },
                                        onValueChangeFinished = {
                                            onSeek((scrubFracLand * effectiveDurF).toInt())
                                            isScrubbingLand = false
                                        },
                                        activeColor = OnArt.fg,
                                        trackColor = OnArt.fill,
                                        restingHeight = 7.dp,
                                        activeHeight = 13.dp,
                                        touchHeight = 48.dp
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(Catalog.formatTime(shownPosLand), style = MaterialTheme.typography.labelSmall, color = OnArt.dim)
                                        Text(
                                            text = if (activeDur > 0) "-${Catalog.formatTime((activeDur - shownPosLand).coerceAtLeast(0))}" else "--:--",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OnArt.dim
                                        )
                                    }

                                    // Transport controls
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                    ) {
                                        IconButton(onClick = onPrevious, modifier = Modifier.size(56.dp)) {
                                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Anterior", tint = OnArt.fg, modifier = Modifier.size(38.dp))
                                        }
                                        IconButton(onClick = onTogglePlay, modifier = Modifier.size(68.dp)) {
                                            Icon(
                                                imageVector = if (state.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                contentDescription = if (state.playing) "Pausar" else "Reproducir",
                                                tint = OnArt.fg,
                                                modifier = Modifier.size(50.dp)
                                            )
                                        }
                                        IconButton(onClick = onNext, modifier = Modifier.size(56.dp)) {
                                            Icon(Icons.Rounded.SkipNext, contentDescription = "Siguiente", tint = OnArt.fg, modifier = Modifier.size(38.dp))
                                        }
                                    }

                                    // Volume bar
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
                                            restingHeight = 5.dp,
                                            activeHeight = 9.dp,
                                            touchHeight = 32.dp,
                                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                                        )
                                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = OnArt.dim, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            PlayerMode.LYRICS -> {
                                if (track != null && !isPureYt) {
                                    LyricsView(
                                        lyricsKey = track.id,
                                        positionSecFloat = state.positionMs / 1000f,
                                        isPlaying = state.playing,
                                        sampleTrackId = track.id,
                                        state = state,
                                        isImmersive = false,
                                        onSeek = onSeek,
                                        onRetry = { onLoadLyrics(track) },
                                        onToggleSmartTranslation = onToggleSmartTranslation,
                                        onRevealControls = { mode = PlayerMode.COVER },
                                        onExitLyrics = { mode = PlayerMode.COVER }
                                    )
                                } else if (activeYt != null) {
                                    LyricsView(
                                        lyricsKey = "yt:${activeYt.videoId}",
                                        positionSecFloat = state.ytPositionSec,
                                        isPlaying = state.playing,
                                        sampleTrackId = null,
                                        state = state,
                                        isImmersive = false,
                                        onSeek = onSeek,
                                        onRetry = { onLoadYouTubeTrackLyrics(activeYt, true) },
                                        onToggleSmartTranslation = onToggleSmartTranslation,
                                        onRevealControls = { mode = PlayerMode.COVER },
                                        onExitLyrics = { mode = PlayerMode.COVER }
                                    )
                                }
                            }
                            PlayerMode.QUEUE -> {
                                if (isPureYt) {
                                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                                        itemsIndexed(state.ytQueue, key = { idx, y -> "lytq-$idx-${y.videoId}" }) { idx, qYt ->
                                            val isCur = idx == state.ytQueueIndex && qYt.videoId == activeYt?.videoId
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(if (isCur) OnArt.fill else Color.Transparent)
                                                    .clickable { onPlayYouTubeQueue(state.ytQueue, idx, state.source) }
                                                    .padding(horizontal = 8.dp, vertical = 7.dp)
                                            ) {
                                                RemoteCoverImage(url = qYt.thumbnailUrl, highResVideoId = qYt.videoId, size = 40.dp, radius = 8.dp, contentDescription = qYt.title)
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(qYt.title, style = MaterialTheme.typography.titleSmall, color = OnArt.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(qYt.channelTitle, style = MaterialTheme.typography.bodySmall, color = OnArt.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    val upcoming = state.queue.drop(state.index + 1)
                                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                                        itemsIndexed(upcoming, key = { i, id -> "lq-$id-$i" }) { relIdx, trackId ->
                                            val absIdx = state.index + 1 + relIdx
                                            val qTrack = Catalog.getTrack(trackId, state.localTracks)
                                            if (qTrack != null) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { onJumpTo(absIdx) }
                                                        .padding(vertical = 7.dp, horizontal = 6.dp)
                                                ) {
                                                    CoverImage(resId = Catalog.coverResOf(qTrack), size = 40.dp, radius = 8.dp)
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(qTrack.title, style = MaterialTheme.typography.titleSmall, color = OnArt.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text(Catalog.artistNames(qTrack), style = MaterialTheme.typography.bodySmall, color = OnArt.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Action Pills Row in Landscape
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IconButton(
                            onClick = { mode = if (mode == PlayerMode.LYRICS) PlayerMode.COVER else PlayerMode.LYRICS },
                            modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(if (mode == PlayerMode.LYRICS) OnArt.faint else Color.Transparent)
                        ) {
                            Icon(Icons.Rounded.FormatQuote, contentDescription = "Letras", tint = OnArt.fg, modifier = Modifier.size(22.dp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(onClick = { showSpeedSheet = true }) {
                                Icon(Icons.Rounded.Speed, contentDescription = "Velocidad y temporizador", tint = OnArt.dim, modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { showOutputSheet = true }) {
                                Icon(Icons.Rounded.Headphones, contentDescription = "Dispositivos conectados", tint = OnArt.dim, modifier = Modifier.size(20.dp))
                            }
                        }
                        IconButton(
                            onClick = { mode = if (mode == PlayerMode.QUEUE) PlayerMode.COVER else PlayerMode.QUEUE },
                            modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(if (mode == PlayerMode.QUEUE) OnArt.faint else Color.Transparent)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "Cola", tint = OnArt.fg, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        } else {
        // Foreground Controls Overlay (Portrait)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 10.dp)
        ) {
            // Interactive swipe-down grabber handle + source header (starts from very top status edge, hides after 6s in immersive lyrics)
            AnimatedVisibility(
                visible = !(mode == PlayerMode.LYRICS && immersiveLyrics),
                enter = fadeIn(tween(260)) + expandVertically(tween(280)),
                exit = fadeOut(tween(320)) + shrinkVertically(tween(320))
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(computedTravelPx) {
                            val slop = viewConfiguration.touchSlop
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                var totalDx = 0f
                                var totalDy = 0f
                                var draggingDown = false
                                var lastDyStep = 0f
                                var trackedPx = dismissOffset.value
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull() ?: break
                                    if (!change.pressed) {
                                        if (draggingDown) {
                                            settleDismissDrag(lastDyStep)
                                        } else if (abs(totalDx) < slop && abs(totalDy) < slop) {
                                            animateClose()
                                        }
                                        break
                                    }
                                    val delta = change.positionChange()
                                    totalDx += delta.x
                                    totalDy += delta.y
                                    if (!draggingDown && totalDy > slop * 0.6f && totalDy > abs(totalDx)) {
                                        draggingDown = true
                                        trackedPx = dismissOffset.value
                                    }
                                    if (draggingDown) {
                                        change.consume()
                                        lastDyStep = delta.y
                                        trackedPx = (trackedPx + delta.y).coerceIn(0f, computedTravelPx)
                                        val snapTarget = trackedPx
                                        scope.launch { dismissOffset.snapTo(snapTarget) }
                                    }
                                }
                            }
                        }
                        .statusBarsPadding()
                        .padding(top = 8.dp, bottom = 10.dp)
                        .testTag("player_close_handle")
                ) {
                    Box(
                        modifier = Modifier
                            .width(lerp(36.dp, 48.dp, collapseProgress.coerceIn(0f, 1f)))
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(OnArt.fg.copy(alpha = 0.65f))
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Reproduciendo desde ${state.source}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = OnArt.fg.copy(alpha = 0.80f),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        IconButton(
                            onClick = { showAudioIntel = !showAudioIntel },
                            modifier = Modifier.testTag("player_audio_intel_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "Perfil de inteligencia de audio",
                                tint = OnArt.fg.copy(alpha = if (showAudioIntel) 1f else 0.75f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Middle content (Cover / Video / Lyrics / Queue)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .zIndex(20f)
                ) {
                    VibeHelloTransitionBanner(transition = state.vibeHelloState)
                    DeepGlassPopoverMenu(
                        visible = showAudioIntel && (activeYt != null || track != null),
                        darkOverlay = true,
                        modifier = Modifier.testTag("player_audio_intel_popover")
                    ) {
                        val profile = remember(activeYt?.videoId, track?.id, state.ytDuration) {
                            when {
                                activeYt != null -> {
                                    val (art, ttl) = YouTubeApi.extractArtistAndTitle(activeYt.title, activeYt.channelTitle)
                                    VibeAudioIntelligence.analyzeTrack(ttl, art, state.ytDuration)
                                }
                                track != null -> VibeAudioIntelligence.analyzeTrack(
                                    track.title,
                                    Catalog.artistNames(track),
                                    track.duration
                                )
                                else -> null
                            }
                        }
                        val crossfadeSec = state.getSettingString("reproduccion", "crossfade").toIntOrNull() ?: 0
                        val nextPlan = remember(activeYt?.videoId, state.ytQueue, state.ytQueueIndex, crossfadeSec, track?.id, state.queue, state.index) {
                            if (activeYt != null) {
                                val nextYt = state.ytQueue.getOrNull(state.ytQueueIndex + 1)
                                VibeHelloEngine.planForYouTubeTransition(activeYt, nextYt, state.ytDuration, crossfadeSec)
                            } else if (track != null) {
                                val nextTrack = state.queue.getOrNull(state.index + 1)?.let { Catalog.getTrack(it, state.localTracks) }
                                VibeHelloEngine.planForLocalTransition(track, nextTrack, crossfadeSec)
                            } else null
                        }
                        if (profile != null) {
                            Text(
                                text = "VIBEATS Audio Intelligence",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "Género: ${profile.genre} · Energía: ${profile.energyBand.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                            val tags = buildList {
                                add("Vocales: ${profile.vocalDensity.name.lowercase().replaceFirstChar { it.uppercase() }}")
                                if (profile.isAcousticOrBallad) add("Acústica/Balada")
                                if (profile.isElectronicOrRemix) add("Electrónica/Remix")
                                if (profile.isLive) add("En vivo")
                                if (profile.durationSec > 0) add("${profile.durationSec}s")
                            }.joinToString(" · ")
                            Text(text = tags, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.72f))
                            nextPlan?.let { p ->
                                Text(
                                    text = "VIBE HELLO: ${p.strategy.shortBadge} (${p.durationMs / 1000f}s) — ${p.reason}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFF3B5C8)
                                )
                            }
                            Text(
                                text = "Fuente: metadatos (sin análisis PCM/BPM/key en streaming WebView)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.56f)
                            )
                        }
                    }
                    if (visualizerState.isRealDataActive && state.playing && !isPureYt) {
                        RealSpectrumVisualizer(
                            bands = visualizerState.bands,
                            isRealDataActive = true,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }
                // Measured slot for the persistent YouTube WebView hosted at app root (survives closing player!)
                DisposableEffect(showVideoCard, activeYt?.videoId) {
                    if (!showVideoCard || activeYt == null) {
                        onVideoSlotBoundsChanged(null)
                    }
                    onDispose {
                        onVideoSlotBoundsChanged(null)
                    }
                }
                if (activeYt != null && showVideoCard) {
                    val slotBreathTransition = rememberInfiniteTransition(label = "videoHaloBreath")
                    val slotBreath by slotBreathTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
                            repeatMode = AnimRepeatMode.Reverse
                        ),
                        label = "videoHaloValue"
                    )
                    val glowStrength = if (state.playing) slotBreath else 0.12f

                    // Soft expanding ambient breathing halo behind the video frame
                    Box(
                        modifier = Modifier
                            .zIndex(0f)
                            .align(Alignment.Center)
                            .padding(bottom = 136.dp)
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .graphicsLayer {
                                val s = 1.015f + glowStrength * 0.045f
                                scaleX = s
                                scaleY = s
                            }
                            .clip(RoundedCornerShape(28.dp))
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        OnArt.fg.copy(alpha = 0.08f + glowStrength * 0.24f),
                                        visuals.accent.copy(alpha = 0.06f + glowStrength * 0.18f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .border(
                                width = (1.5f + glowStrength * 2.5f).dp,
                                color = OnArt.fg.copy(alpha = 0.10f + glowStrength * 0.36f),
                                shape = RoundedCornerShape(26.dp)
                            )
                    )

                    Box(
                        modifier = Modifier
                            .zIndex(1f)
                            .align(Alignment.Center)
                            .padding(bottom = 136.dp)
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .onGloballyPositioned { coords ->
                                if (collapseProgress < 0.03f) {
                                    onVideoSlotBoundsChanged(coords.boundsInRoot())
                                }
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
                                        .then(
                                            if (showVideoCard) {
                                                Modifier.pointerInput(computedTravelPx) {
                                                    val slop = viewConfiguration.touchSlop
                                                    awaitEachGesture {
                                                        awaitFirstDown(requireUnconsumed = false)
                                                        var dx = 0f
                                                        var dy = 0f
                                                        var draggingDown = false
                                                        var lastDyStep = 0f
                                                        var trackedPx = dismissOffset.value
                                                        while (true) {
                                                            val event = awaitPointerEvent()
                                                            val change = event.changes.firstOrNull() ?: break
                                                            if (!change.pressed) {
                                                                if (draggingDown) settleDismissDrag(lastDyStep)
                                                                break
                                                            }
                                                            val delta = change.positionChange()
                                                            dx += delta.x
                                                            dy += delta.y
                                                            if (!draggingDown && dy > slop && dy > abs(dx) * 1.15f) {
                                                                draggingDown = true
                                                                trackedPx = dismissOffset.value
                                                            }
                                                            if (draggingDown) {
                                                                change.consume()
                                                                lastDyStep = delta.y
                                                                trackedPx = (trackedPx + delta.y).coerceIn(0f, computedTravelPx)
                                                                val snapTarget = trackedPx
                                                                scope.launch { dismissOffset.snapTo(snapTarget) }
                                                            }
                                                        }
                                                    }
                                                }
                                            } else Modifier
                                        )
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
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 10.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Color(0xFF101014))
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
                                            onClick = onFindAlternateYouTube,
                                            enabled = !searchingAltYt,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(OnArt.fill)
                                        ) {
                                            Icon(Icons.Rounded.Search, contentDescription = "Buscar otra versión", tint = OnArt.fg, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = onRetryYouTube,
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
                                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Abrir en YouTube", tint = OnArt.fg, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }

                                // Compact Liquid Glass capsule: Portada | Video (replaces "Best Part" pill at same sleek size)
                                MediaViewDoubleCapsule(
                                    selected = mediaView,
                                    onSelect = { mediaView = it },
                                    modifier = Modifier.padding(bottom = 12.dp)
                                )

                                // Clean Title + Artist row with Star & More (matches reference proportions)
                                if (activeYt != null && (isPureYt || mediaView == MediaView.VIDEO || track == null)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 4.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (!isPureYt && track != null) track.title else activeYt.title,
                                                style = MaterialTheme.typography.headlineMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 22.sp,
                                                    lineHeight = 26.sp
                                                ),
                                                color = OnArt.fg,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = if (!isPureYt && track != null) {
                                                    Catalog.artistNames(track)
                                                } else {
                                                    activeYt.channelTitle
                                                },
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Normal
                                                ),
                                                color = OnArt.dim,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .clickable {
                                                        val (parsedArtist, _) = YouTubeApi.extractArtistAndTitle(activeYt.title, activeYt.channelTitle)
                                                        onOpenArtistProfile(parsedArtist.ifBlank { activeYt.channelTitle })
                                                    }
                                                    .padding(vertical = 2.dp)
                                                    .testTag("player_artist_link")
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        if (!isPureYt && track != null) {
                                            StarBounceButton(
                                                liked = track.id in state.liked,
                                                onClick = { onToggleLike(track.id) },
                                                onArt = true
                                            )
                                        } else {
                                            val isYtLiked = state.ytLiked.any { it.videoId == activeYt.videoId }
                                            IconButton(
                                                onClick = { onToggleYtLike(activeYt) },
                                                modifier = Modifier.testTag("favorite_toggle_button")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(38.dp)
                                                        .clip(CircleShape)
                                                        .background(OnArt.fg.copy(alpha = 0.18f))
                                                ) {
                                                    Icon(
                                                        imageVector = if (isYtLiked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                        contentDescription = if (isYtLiked) "Quitar de favoritas" else "Guardar en favoritas",
                                                        tint = OnArt.fg,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                if (track != null && !isPureYt) onOpenMenu(track.id)
                                                else onOpenYouTubeTrackMenu(activeYt)
                                            },
                                            modifier = Modifier.testTag("player_yt_more_menu_button")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(OnArt.fg.copy(alpha = 0.18f))
                                            ) {
                                                Icon(
                                                    Icons.Rounded.MoreHoriz,
                                                    contentDescription = "Más opciones",
                                                    tint = OnArt.fg,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                    }
                                } else if (track != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 4.dp)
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
                                                        fontSize = 22.sp,
                                                        lineHeight = 26.sp
                                                    ),
                                                    color = OnArt.fg,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.clickable { onOpenAlbum(track.albumId) }
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = Catalog.artistNames(track),
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Normal
                                                ),
                                                color = OnArt.dim,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.clickable {
                                                    track.artistIds.firstOrNull()?.let(onOpenArtist)
                                                }
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        val isLiked = track.id in state.liked
                                        IconButton(
                                            onClick = { onToggleLike(track.id) },
                                            modifier = Modifier.testTag("favorite_toggle_button")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(OnArt.fg.copy(alpha = 0.18f))
                                            ) {
                                                Icon(
                                                    imageVector = if (isLiked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                    contentDescription = if (isLiked) "Quitar de favoritas" else "Guardar en favoritas",
                                                    tint = OnArt.fg,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onOpenMenu(track.id) },
                                            modifier = Modifier.testTag("player_local_more_button")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(OnArt.fg.copy(alpha = 0.18f))
                                            ) {
                                                Icon(
                                                    Icons.Rounded.MoreHoriz,
                                                    contentDescription = "Más opciones",
                                                    tint = OnArt.fg,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Compact interactive Lyrics row above scrubber (matches "♫ Lyrics >" in reference)
                                val lyricsKeyPreview = if (!isPureYt && track != null) track.id else activeYt?.let { "yt:${it.videoId}" }
                                val previewLine = lyricsKeyPreview?.let { key ->
                                    val entry = state.lyricsMap[key]
                                    val isYtSource = !(!isPureYt && track != null)
                                    val rawSec = if (!isYtSource && track != null) state.positionMs / 1000f else state.ytPositionSec
                                    val curSec = rawSec + LyricsSyncTiming.leadSeconds(isYtSource)
                                    entry?.synced?.lastOrNull { it.at <= curSec }?.text?.takeIf { it.isNotBlank() }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            mode = PlayerMode.LYRICS
                                            if (!isPureYt && track != null) onLoadLyrics(track)
                                            else if (activeYt != null) onLoadYouTubeTrackLyrics(activeYt, false)
                                        }
                                        .padding(top = 12.dp, bottom = 10.dp)
                                        .testTag("player_yt_lyrics_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = OnArt.fg.copy(alpha = 0.85f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = previewLine ?: "Letra",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 15.sp
                                        ),
                                        color = OnArt.fg.copy(alpha = 0.88f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = "Abrir letra",
                                        tint = OnArt.fg.copy(alpha = 0.65f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        PlayerMode.LYRICS -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                AnimatedVisibility(
                                    visible = !immersiveLyrics,
                                    enter = fadeIn(tween(260)) + expandVertically(tween(280)),
                                    exit = fadeOut(tween(320)) + shrinkVertically(tween(320))
                                ) {
                                    when {
                                        track != null && !isPureYt -> {
                                            CompactTrackHeader(track, state, onBackToCover = { mode = PlayerMode.COVER }, onToggleLike, onOpenMenu)
                                        }
                                        activeYt != null -> {
                                            CompactYouTubeHeader(
                                                yt = activeYt,
                                                liked = state.ytLiked.any { it.videoId == activeYt.videoId },
                                                onBackToCover = { mode = PlayerMode.COVER },
                                                onToggleLike = { onToggleYtLike(activeYt) },
                                                onOpenMore = { onOpenYouTubeTrackMenu(activeYt) }
                                            )
                                        }
                                    }
                                }
                                if (track != null && !isPureYt) {
                                    LyricsView(
                                        lyricsKey = track.id,
                                        positionSecFloat = state.positionMs / 1000f,
                                        isPlaying = state.playing,
                                        sampleTrackId = track.id,
                                        state = state,
                                        isImmersive = immersiveLyrics,
                                        onSeek = onSeek,
                                        onRetry = { onLoadLyrics(track) },
                                        onToggleSmartTranslation = onToggleSmartTranslation,
                                        onRevealControls = {
                                            lyricsInteractionTick++
                                            immersiveLyrics = false
                                        },
                                        onExitLyrics = {
                                            immersiveLyrics = false
                                            mode = PlayerMode.COVER
                                        },
                                        modifier = Modifier.weight(1f).fillMaxWidth()
                                    )
                                } else if (activeYt != null) {
                                    LyricsView(
                                        lyricsKey = "yt:${activeYt.videoId}",
                                        positionSecFloat = state.ytPositionSec,
                                        isPlaying = state.playing,
                                        sampleTrackId = null,
                                        state = state,
                                        isImmersive = immersiveLyrics,
                                        onSeek = onSeek,
                                        onRetry = { onLoadYouTubeTrackLyrics(activeYt, true) },
                                        onToggleSmartTranslation = onToggleSmartTranslation,
                                        onRevealControls = {
                                            lyricsInteractionTick++
                                            immersiveLyrics = false
                                        },
                                        onExitLyrics = {
                                            immersiveLyrics = false
                                            mode = PlayerMode.COVER
                                        },
                                        modifier = Modifier.weight(1f).fillMaxWidth()
                                    )
                                }
                            }
                        }

                        PlayerMode.QUEUE -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (track != null) {
                                    CompactTrackHeader(track, state, onBackToCover = { mode = PlayerMode.COVER }, onToggleLike, onOpenMenu)
                                } else if (activeYt != null) {
                                    CompactYouTubeHeader(
                                        yt = activeYt,
                                        liked = state.ytLiked.any { it.videoId == activeYt.videoId },
                                        onBackToCover = { mode = PlayerMode.COVER },
                                        onToggleLike = { onToggleYtLike(activeYt) },
                                        onOpenMore = { onOpenYouTubeTrackMenu(activeYt) }
                                    )
                                }
                                // Shuffle / Repeat / Autoplay pill bar matching reference Queue screen
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp, bottom = 10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(CircleShape)
                                            .background(if (state.shuffle) OnArt.fg.copy(alpha = 0.28f) else OnArt.fg.copy(alpha = 0.14f))
                                            .clickable(onClick = onToggleShuffle)
                                    ) {
                                        Icon(Icons.Rounded.Shuffle, contentDescription = "Aleatorio", tint = OnArt.fg, modifier = Modifier.size(20.dp))
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(CircleShape)
                                            .background(if (state.repeat != RepeatMode.OFF) OnArt.fg.copy(alpha = 0.28f) else OnArt.fg.copy(alpha = 0.14f))
                                            .clickable(onClick = onCycleRepeat)
                                    ) {
                                        Icon(
                                            imageVector = if (state.repeat == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                            contentDescription = "Repetir",
                                            tint = OnArt.fg,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(CircleShape)
                                            .background(if (state.autoplay) OnArt.fg.copy(alpha = 0.28f) else OnArt.fg.copy(alpha = 0.14f))
                                            .clickable(onClick = onToggleAutoplay)
                                    ) {
                                        Icon(Icons.Rounded.AllInclusive, contentDescription = "Continua", tint = OnArt.fg, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                ) {
                                    Text("Seguir reproduciendo", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = OnArt.fg)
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
                                        val smartSuggestions = remember(activeYt?.videoId, state.ytQueue, state.ytHistory, state.homeCharts, state.ytLiked) {
                                            SmartQueueEngine.buildSmartQueueSuggestions(
                                                activeTrack = activeYt,
                                                activeQueue = state.ytQueue,
                                                history = state.ytHistory,
                                                homeCharts = state.homeCharts,
                                                liked = state.ytLiked,
                                                limit = 5
                                            )
                                        }
                                        LazyColumn(modifier = Modifier.weight(1f)) {
                                            itemsIndexed(state.ytQueue, key = { idx, y -> "ytq-$idx-${y.videoId}" }) { idx, qYt ->
                                                val isCur = idx == state.ytQueueIndex && qYt.videoId == activeYt?.videoId
                                                SwipeTrackRow(
                                                    state = state,
                                                    onSwipePlayNext = { onPlayYouTubeNext(qYt) },
                                                    onSwipeRemove = if (!isCur) ({ onRemoveFromYtQueue(idx) }) else null,
                                                    onSwipeAddToPlaylist = if (isCur) ({ onAddYouTubeToPlaylist(qYt) }) else null
                                                ) {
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
                                                            .padding(start = 8.dp, end = 2.dp, top = 8.dp, bottom = 8.dp)
                                                    ) {
                                                        RemoteCoverImage(
                                                            url = qYt.thumbnailUrl,
                                                            highResVideoId = qYt.videoId,
                                                            size = 46.dp,
                                                            radius = 8.dp,
                                                            contentDescription = qYt.title
                                                        )
                                                        Spacer(modifier = Modifier.width(12.dp))
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(qYt.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = if (isCur) FontWeight.Bold else FontWeight.Medium), color = OnArt.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                            Text(qYt.channelTitle, style = MaterialTheme.typography.bodySmall, color = OnArt.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        }
                                                        IconButton(onClick = { onOpenYouTubeTrackMenu(qYt) }) {
                                                            Icon(Icons.Rounded.MoreHoriz, contentDescription = "Más opciones", tint = OnArt.dim, modifier = Modifier.size(20.dp))
                                                        }
                                                    }
                                                }
                                            }
                                            if (smartSuggestions.isNotEmpty()) {
                                                item(key = "smart_queue_suggestions_panel") {
                                                    Spacer(modifier = Modifier.height(10.dp))
                                                    DeepGlassPanel(
                                                        darkOverlay = true,
                                                        modifier = Modifier.testTag("smart_queue_suggestions_panel")
                                                    ) {
                                                        Text(
                                                            text = "Sugerencias inteligentes",
                                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = OnArt.fg
                                                        )
                                                        smartSuggestions.forEach { sug ->
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .height(48.dp)
                                                                    .clip(RoundedCornerShape(10.dp))
                                                                    .clickable { onPlayYouTubeNext(sug) }
                                                                    .padding(horizontal = 4.dp)
                                                            ) {
                                                                RemoteCoverImage(
                                                                    url = sug.thumbnailUrl,
                                                                    highResVideoId = sug.videoId,
                                                                    size = 36.dp,
                                                                    radius = 6.dp,
                                                                    contentDescription = sug.title
                                                                )
                                                                Spacer(modifier = Modifier.width(10.dp))
                                                                Column(modifier = Modifier.weight(1f)) {
                                                                    Text(sug.title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = OnArt.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                                    Text(sug.channelTitle, style = MaterialTheme.typography.labelSmall, color = OnArt.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                                }
                                                                Text("Siguiente", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = Color(0xFFF3B5C8))
                                                            }
                                                        }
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
                                                    SwipeTrackRow(
                                                        state = state,
                                                        onSwipeRemove = { onRemoveFromQueue(absIdx) }
                                                    ) {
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
            }

            // Bottom Controls (auto-hide after 6s in immersive full-screen lyrics; scroll on lyrics to restore)
            AnimatedVisibility(
                visible = !(mode == PlayerMode.LYRICS && immersiveLyrics),
                enter = fadeIn(tween(260)) + expandVertically(tween(280)),
                exit = fadeOut(tween(340)) + shrinkVertically(tween(340))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Unified Scrubber + ALWAYS-PRESENT Play/Pause/Prev/Next controls (for BOTH Cover & Video modes!)
                    val isYtPlayback = activeYt != null
                    val activePos = if (isYtPlayback) state.ytPosition else state.position
                    val activeDur = if (isYtPlayback) state.ytDuration else (track?.duration ?: 0)
                    val effectiveDur = if (activeDur > 0) activeDur else if (isYtPlayback) 240 else 180
                    val effectiveDurF = effectiveDur.toFloat()
                    val durationF = activeDur.coerceAtLeast(1).toFloat()

                    var isScrubbing by remember(track?.id, activeYt?.videoId) { mutableStateOf(false) }
                    var scrubFrac by remember(track?.id, activeYt?.videoId) { mutableFloatStateOf(0f) }
                    val displayFrac = if (isScrubbing) {
                        scrubFrac
                    } else if (activeDur > 0) {
                        (activePos.toFloat() / durationF).coerceIn(0f, 1f)
                    } else 0f
                    val shownPos = if (isScrubbing) (scrubFrac * effectiveDurF).toInt() else activePos
                    val isUltraActive = state.isUltraAudioActive

                    FluidBar(
                        value = displayFrac,
                        onValueChange = { frac ->
                            isScrubbing = true
                            scrubFrac = frac.coerceIn(0f, 1f)
                            if (!isYtPlayback) onSeek((scrubFrac * effectiveDurF).toInt())
                        },
                        onValueChangeFinished = {
                            val targetSec = (scrubFrac * effectiveDurF).toInt()
                            onSeek(targetSec)
                            isScrubbing = false
                        },
                        activeColor = OnArt.fg.copy(alpha = 0.94f),
                        trackColor = OnArt.fg.copy(alpha = 0.22f),
                        restingHeight = 7.dp,
                        activeHeight = 13.dp,
                        touchHeight = 48.dp,
                        modifier = Modifier.testTag("player_scrubber")
                    )
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(Catalog.formatTime(shownPos), style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp), color = OnArt.dim)
                        Text(
                            text = if (activeDur > 0) "-${Catalog.formatTime((activeDur - shownPos).coerceAtLeast(0))}" else if (isScrubbing) Catalog.formatTime(shownPos) else "--:--",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                            color = OnArt.dim
                        )
                    }

                    // Main Transport Controls — larger, bolder, and lifted higher to match reference
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp, bottom = 22.dp)
                    ) {
                        IconButton(onClick = onPrevious, modifier = Modifier.size(72.dp).testTag("player_prev_button")) {
                            Icon(Icons.Rounded.FastRewind, contentDescription = "Anterior", tint = OnArt.fg, modifier = Modifier.size(54.dp))
                        }
                        IconButton(onClick = onTogglePlay, modifier = Modifier.size(86.dp).testTag("player_play_pause_button")) {
                            Icon(
                                imageVector = if (state.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (state.playing) "Pausar" else "Reproducir",
                                tint = OnArt.fg,
                                modifier = Modifier.size(70.dp)
                            )
                        }
                        IconButton(onClick = onNext, modifier = Modifier.size(72.dp).testTag("player_next_button")) {
                            Icon(Icons.Rounded.FastForward, contentDescription = "Siguiente", tint = OnArt.fg, modifier = Modifier.size(54.dp))
                        }
                    }

                    // Volume Bar
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeDown, contentDescription = null, tint = OnArt.dim, modifier = Modifier.size(20.dp))
                        FluidBar(
                            value = state.volume,
                            onValueChange = onVolumeChange,
                            activeColor = OnArt.fg.copy(alpha = 0.90f),
                            trackColor = OnArt.fg.copy(alpha = 0.22f),
                            restingHeight = 5.dp,
                            activeHeight = 10.dp,
                            touchHeight = 40.dp,
                            modifier = Modifier.weight(1f).padding(horizontal = 12.dp).testTag("player_volume_bar")
                        )
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = OnArt.dim, modifier = Modifier.size(20.dp))
                    }

                    // Bottom 3-Icon Actions Row (Lyrics | Audio Output | Queue) matching reference
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 8.dp)
                    ) {
                        IconButton(
                            onClick = { mode = if (mode == PlayerMode.LYRICS) PlayerMode.COVER else PlayerMode.LYRICS },
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (mode == PlayerMode.LYRICS) OnArt.fg.copy(alpha = 0.22f) else Color.Transparent)
                                .testTag("player_lyrics_toggle")
                        ) {
                            Icon(Icons.Rounded.FormatQuote, contentDescription = "Letras", tint = if (mode == PlayerMode.LYRICS) OnArt.fg else OnArt.fg.copy(alpha = 0.85f), modifier = Modifier.size(28.dp))
                        }

                        IconButton(
                            onClick = { showOutputSheet = true },
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("player_audio_output_button")
                        ) {
                            Icon(Icons.Rounded.Headphones, contentDescription = "Dispositivos de audio y velocidad", tint = OnArt.fg.copy(alpha = 0.85f), modifier = Modifier.size(28.dp))
                        }

                        IconButton(
                            onClick = { mode = if (mode == PlayerMode.QUEUE) PlayerMode.COVER else PlayerMode.QUEUE },
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (mode == PlayerMode.QUEUE) OnArt.fg.copy(alpha = 0.22f) else Color.Transparent)
                                .testTag("player_queue_toggle")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "Cola", tint = if (mode == PlayerMode.QUEUE) OnArt.fg else OnArt.fg.copy(alpha = 0.85f), modifier = Modifier.size(28.dp))
                        }
                    }

                    // Active output device label underneath bottom icons (e.g., Bluetooth headset name)
                    if (activeOutputLabel.isNotBlank()) {
                        Text(
                            text = activeOutputLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = OnArt.fg.copy(alpha = 0.60f),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showOutputSheet = true }
                                .padding(top = 4.dp, bottom = 14.dp)
                        )
                    } else {
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }
            }
        }
        }

                // Fallback Top Edge Swipe-Down Zone when immersive lyrics hides the header
                if (!isLandscape && mode == PlayerMode.LYRICS && immersiveLyrics) {
                    var topEdgeLastDy by remember { mutableFloatStateOf(0f) }
                    var topEdgeTrackedPx by remember { mutableFloatStateOf(0f) }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .height(72.dp)
                            .pointerInput(computedTravelPx) {
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        topEdgeLastDy = 0f
                                        topEdgeTrackedPx = dismissOffset.value
                                    },
                                    onDragEnd = { settleDismissDrag(topEdgeLastDy) },
                                    onDragCancel = { settleDismissDrag(0f) },
                                    onVerticalDrag = { _, dragAmount ->
                                        topEdgeLastDy = dragAmount
                                        topEdgeTrackedPx = (topEdgeTrackedPx + dragAmount).coerceIn(0f, computedTravelPx)
                                        val snapTarget = topEdgeTrackedPx
                                        scope.launch { dismissOffset.snapTo(snapTarget) }
                                    }
                                )
                            }
                    )
                }
            } // end full-content alpha Box

            // Mini-Player Dock Morph Preview (fades in smoothly as the full player tucks into the mini-player pill)
            if (miniPreviewAlpha > 0.01f) {
                val miniTitle = if (track != null) track.title else activeYt?.title.orEmpty()
                val miniSubtitle = if (track != null) Catalog.artistNames(track) else activeYt?.channelTitle.orEmpty()
                val miniArtSize = if (isLandscape) 36.dp else 42.dp
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = miniPreviewAlpha }
                        .padding(start = 10.dp, end = 6.dp)
                ) {
                    if (activeYt != null && (isPureYt || track == null)) {
                        RemoteCoverImage(
                            url = activeYt.thumbnailUrl,
                            highResVideoId = activeYt.videoId,
                            size = miniArtSize,
                            radius = if (isLandscape) 18.dp else 12.dp,
                            contentDescription = miniTitle
                        )
                    } else if (track != null) {
                        CoverImage(
                            resId = Catalog.coverResOf(track),
                            size = miniArtSize,
                            radius = if (isLandscape) 18.dp else 12.dp,
                            contentDescription = miniTitle
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = miniTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = OnArt.fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isLandscape) {
                            Text(
                                text = miniSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = OnArt.dim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onTogglePlay) {
                        Icon(
                            imageVector = if (state.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (state.playing) "Pausar" else "Reproducir",
                            tint = OnArt.fg,
                            modifier = Modifier.size(if (isLandscape) 25.dp else 28.dp)
                        )
                    }
                    IconButton(onClick = onNext) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Siguiente",
                            tint = OnArt.fg,
                            modifier = Modifier.size(if (isLandscape) 24.dp else 26.dp)
                        )
                    }
                }
            }
        } // end morphing Player Card Box
    }

    // Connected Audio & Bluetooth Devices Push Bubble (cover-tinted)
    if (showOutputSheet) {
        var hasBtPerm by remember { mutableStateOf(AudioOutputManager.hasBluetoothPermission(context)) }
        var activeOutputs by remember { mutableStateOf(AudioOutputManager.getActiveAudioOutputs(context)) }
        var pairedBt by remember { mutableStateOf<List<ConnectedAudioDevice>>(emptyList()) }
        var refreshTick by remember { mutableIntStateOf(0) }

        val btPermissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->
            hasBtPerm = granted || AudioOutputManager.hasBluetoothPermission(context)
            refreshTick++
        }

        DisposableEffect(context) {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val callback = object : AudioDeviceCallback() {
                override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                    refreshTick++
                }
                override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                    refreshTick++
                }
            }
            runCatching { am?.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper())) }
            val batteryFilter = android.content.IntentFilter("android.bluetooth.device.action.BATTERY_LEVEL_CHANGED")
            val batteryReceiver = object : android.content.BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    refreshTick++
                }
            }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.registerReceiver(batteryReceiver, batteryFilter, Context.RECEIVER_NOT_EXPORTED)
                } else {
                    context.registerReceiver(batteryReceiver, batteryFilter)
                }
            }
            onDispose {
                runCatching { am?.unregisterAudioDeviceCallback(callback) }
                runCatching { context.unregisterReceiver(batteryReceiver) }
            }
        }

        LaunchedEffect(hasBtPerm, refreshTick) {
            val active = AudioOutputManager.getActiveAudioOutputs(context)
            activeOutputs = active
            if (hasBtPerm) {
                val activeNames = active.filter { it.kind == AudioDeviceKind.BLUETOOTH }.map { it.name }.toSet()
                AudioOutputManager.loadPairedBluetoothAudioDevices(context, activeNames) { btList ->
                    pairedBt = btList
                }
            } else {
                pairedBt = emptyList()
            }
        }

        val activeBtNames = activeOutputs.filter { it.kind == AudioDeviceKind.BLUETOOTH }.map { it.name.lowercase() }.toSet()
        val extraPairedBt = pairedBt.filter { it.name.lowercase() !in activeBtNames }

        GlassBubbleDialog(
            onDismissRequest = { showOutputSheet = false },
            tintOverride = if (tinted) ambientMid else null
        ) {
            val visuals = LocalEssntVisuals.current
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .padding(20.dp)
                    .testTag("audio_output_sheet")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Dispositivos conectados", style = MaterialTheme.typography.titleLarge, color = visuals.foreground)
                    IconButton(onClick = { AudioOutputManager.openBluetoothSettings(context) }) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Ajustes Bluetooth", tint = visuals.mutedForeground)
                    }
                }

                // Active real audio outputs (Bluetooth A2DP/BLE, speaker, wired, USB, phone)
                activeOutputs.forEach { device ->
                    val icon = when (device.kind) {
                        AudioDeviceKind.BLUETOOTH_SPEAKER -> Icons.Rounded.Speaker
                        AudioDeviceKind.BLUETOOTH -> Icons.Rounded.BluetoothConnected
                        AudioDeviceKind.WIRED -> Icons.Rounded.Headphones
                        AudioDeviceKind.USB -> Icons.Rounded.Usb
                        else -> Icons.Rounded.PhoneAndroid
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (device.isActiveOutput) visuals.surfaceElevated else visuals.surfaceElevated.copy(alpha = 0.6f)
                            )
                            .clickable {
                                if (device.kind == AudioDeviceKind.BLUETOOTH || device.kind == AudioDeviceKind.BLUETOOTH_SPEAKER) {
                                    AudioOutputManager.openBluetoothSettings(context)
                                } else {
                                    AudioOutputManager.openMediaOutputSwitcher(context)
                                }
                            }
                            .padding(14.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (device.isActiveOutput) visuals.accent else visuals.foreground
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = device.name,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = if (device.isActiveOutput) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = visuals.foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(device.subtitle, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                            device.battery?.let { bat ->
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (bat.isDualEarbuds && (bat.leftPercent != null || bat.rightPercent != null)) {
                                        bat.leftPercent?.let { lp ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(visuals.accent.copy(alpha = 0.16f))
                                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                            ) {
                                                Icon(Icons.Rounded.BatteryFull, contentDescription = null, tint = if (lp <= 20) Color(0xFFFF5252) else visuals.accent, modifier = Modifier.size(12.dp))
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text("I: $lp%", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold), color = visuals.foreground)
                                            }
                                        }
                                        bat.rightPercent?.let { rp ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(visuals.accent.copy(alpha = 0.16f))
                                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                            ) {
                                                Icon(Icons.Rounded.BatteryFull, contentDescription = null, tint = if (rp <= 20) Color(0xFFFF5252) else visuals.accent, modifier = Modifier.size(12.dp))
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text("D: $rp%", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold), color = visuals.foreground)
                                            }
                                        }
                                        bat.casePercent?.let { cp ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(visuals.surface)
                                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                            ) {
                                                Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = visuals.mutedForeground, modifier = Modifier.size(12.dp))
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Text("$cp%", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = visuals.mutedForeground)
                                            }
                                        }
                                    } else bat.overallPercent?.let { pct ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(visuals.accent.copy(alpha = 0.16f))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Icon(Icons.Rounded.BatteryFull, contentDescription = null, tint = if (pct <= 20) Color(0xFFFF5252) else visuals.accent, modifier = Modifier.size(13.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("Batería $pct%", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold), color = visuals.foreground)
                                        }
                                    }
                                }
                            }
                        }
                        if (device.isActiveOutput) {
                            Icon(Icons.Rounded.Check, contentDescription = "Activo", tint = visuals.accent)
                        }
                    }
                }

                // Bluetooth permission prompt on Android 12+
                if (!hasBtPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(visuals.accent.copy(alpha = 0.14f))
                            .border(0.8.dp, visuals.accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                            .clickable { btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT) }
                            .padding(14.dp)
                            .testTag("grant_bluetooth_permission_button")
                    ) {
                        Icon(Icons.Rounded.Bluetooth, contentDescription = null, tint = visuals.accent)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Permitir dispositivos cercanos",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = visuals.foreground
                            )
                            Text(
                                "Toca para ver la batería real y administrar tus auriculares o parlantes Bluetooth.",
                                style = MaterialTheme.typography.bodySmall,
                                color = visuals.mutedForeground
                            )
                        }
                    }
                } else if (extraPairedBt.isNotEmpty()) {
                    Text(
                        text = "BLUETOOTH VINCULADOS",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                        color = visuals.mutedForeground,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                    extraPairedBt.take(5).forEach { device ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(visuals.surfaceElevated.copy(alpha = 0.55f))
                                .clickable {
                                    AudioOutputManager.connectPairedDevice(context, device.address)
                                    refreshTick++
                                }
                                .padding(14.dp)
                        ) {
                            Icon(
                                imageVector = when {
                                    device.kind == AudioDeviceKind.BLUETOOTH_SPEAKER -> Icons.Rounded.Speaker
                                    device.isConnected -> Icons.Rounded.BluetoothConnected
                                    else -> Icons.Rounded.Bluetooth
                                },
                                contentDescription = null,
                                tint = if (device.isConnected) visuals.accent else visuals.mutedForeground
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    device.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = visuals.foreground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(device.subtitle, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                                device.battery?.overallPercent?.let { pct ->
                                    Text("Batería $pct%", style = MaterialTheme.typography.labelSmall, color = visuals.accent)
                                }
                            }
                        }
                    }
                }

                // Quick volume slider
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

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(visuals.surfaceElevated)
                            .clickable { AudioOutputManager.openBluetoothSettings(context) }
                            .padding(horizontal = 12.dp)
                    ) {
                        Icon(Icons.Rounded.Bluetooth, contentDescription = null, tint = visuals.foreground, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bluetooth", style = MaterialTheme.typography.labelLarge, color = visuals.foreground)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(visuals.surfaceElevated)
                            .clickable {
                                showOutputSheet = false
                                onOpenQualitySettings()
                            }
                            .padding(horizontal = 12.dp)
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = visuals.foreground, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Audio", style = MaterialTheme.typography.labelLarge, color = visuals.foreground)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(visuals.surfaceElevated)
                        .clickable {
                            showOutputSheet = false
                            showSpeedSheet = true
                        }
                        .padding(horizontal = 12.dp)
                ) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = visuals.foreground, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Velocidad (${state.playbackSpeed}×) y temporizador", style = MaterialTheme.typography.labelLarge, color = visuals.foreground)
                }
            }
        }
    }

    // Speed, ULTRA Audio Quality & Sleep Timer Push Bubble (cover-tinted)
    if (showSpeedSheet) {
        GlassBubbleDialog(
            onDismissRequest = { showSpeedSheet = false },
            tintOverride = if (tinted) ambientMid else null
        ) {
            val visuals = LocalEssntVisuals.current
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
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
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = visuals.foreground)
                    Text("Calidad de audio", style = MaterialTheme.typography.titleLarge, color = visuals.foreground)
                }
                val currentQuality = state.getSettingString("calidad", "wifi")
                val ultraDspOn = state.getSettingBool("calidad", "ultraDsp")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        "normal" to "Normal",
                        "high" to "Alta",
                        "lossless" to "Hi-Fi",
                        "ultra" to "ULTRA"
                    ).forEach { (key, label) ->
                        val active = currentQuality == key
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(if (active) visuals.accent else visuals.surfaceElevated)
                                .clickable { onSetQualityTier(key) }
                                .testTag("player_quality_$key")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Medium),
                                color = if (active) visuals.accentForeground else visuals.foreground
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (ultraDspOn) visuals.accent.copy(alpha = 0.14f) else visuals.surfaceElevated)
                        .clickable { onToggleUltraDsp(!ultraDspOn) }
                        .padding(horizontal = 14.dp)
                        .testTag("player_ultra_dsp_toggle")
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Motor ULTRA Hi-Res",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = visuals.foreground
                        )
                        Text(
                            text = if (ultraDspOn) "Claridad 24-bit y rango dinámico al máximo" else "Toca para activar mejoras de estudio",
                            style = MaterialTheme.typography.bodySmall,
                            color = visuals.mutedForeground
                        )
                    }
                    if (ultraDspOn) {
                        Icon(Icons.Rounded.Check, contentDescription = "Activo", tint = visuals.accent)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                // EXTREME MODE real DSP section (DynamicsProcessing / MBC / Limiter)
                val extremeOn = state.isExtremeModeActive
                val extremePct = state.extremeIntensity
                val profileCalc = remember { ExtremeAudioEngine() }
                val profile = remember(extremeOn, extremePct, ultraDspOn) {
                    profileCalc.computeProfile(
                        extremeEnabled = extremeOn,
                        intensityRaw = extremePct,
                        normalize = state.getSettingBool("audio", "normalizar"),
                        ultraDsp = ultraDspOn,
                        boostLevelKey = state.getSettingString("calidad", "refuerzoVolumen")
                    )
                }
                val animatedPowerFrac by animateFloatAsState(
                    targetValue = if (extremeOn) (extremePct / 100f).coerceIn(0.08f, 1f) else 0f,
                    animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                    label = "extremePowerMeter"
                )
                val extremeBg by animateColorAsState(
                    targetValue = if (extremeOn) visuals.accent.copy(alpha = 0.16f) else visuals.surfaceElevated,
                    animationSpec = tween(260),
                    label = "extremeCardBg"
                )
                val extremePulse by rememberInfiniteTransition(label = "extremePulse").animateFloat(
                    initialValue = 0.72f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(900, easing = FastOutSlowInEasing),
                        repeatMode = AnimRepeatMode.Reverse
                    ),
                    label = "extremePulseAlpha"
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(extremeBg)
                        .border(
                            width = if (extremeOn) 1.2.dp else 0.8.dp,
                            color = if (extremeOn) visuals.accent.copy(alpha = 0.65f) else visuals.foreground.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .padding(14.dp)
                        .testTag("player_extreme_mode_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (extremeOn) visuals.accent.copy(alpha = if (state.playing) extremePulse else 0.9f)
                                    else visuals.foreground.copy(alpha = 0.08f)
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = "EXTREME MODE",
                                tint = if (extremeOn) visuals.accentForeground else visuals.mutedForeground,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "EXTREME MODE",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp
                                ),
                                color = visuals.foreground
                            )
                            Text(
                                text = if (extremeOn) {
                                    "Potencia real · +${"%.1f".format(profile.estimatedGainDb)} dB · Graves +${"%.1f".format(profile.bassBoostDb)} dB"
                                } else {
                                    "Compresión multibanda, graves profundos y claridad vocal"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = visuals.mutedForeground
                            )
                        }
                        Switch(
                            checked = extremeOn,
                            onCheckedChange = onToggleExtremeMode,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = visuals.accentForeground,
                                checkedTrackColor = visuals.accent
                            ),
                            modifier = Modifier.testTag("player_extreme_mode_switch")
                        )
                    }
                    // Visual Power Meter
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (extremeOn) "Indicador de potencia · $extremePct%" else "Indicador de potencia · Inactivo",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (extremeOn) visuals.foreground else visuals.mutedForeground
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = "Protección contra distorsión",
                                    tint = if (extremeOn) visuals.accent else visuals.mutedForeground,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (profile.limiterActive) "Limitador activo" else "Techo seguro",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (extremeOn) visuals.accent else visuals.mutedForeground
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(visuals.foreground.copy(alpha = 0.12f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedPowerFrac.coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                Color(0xFF22C55E),
                                                Color(0xFFFACC15),
                                                visuals.accent
                                            )
                                        )
                                    )
                            )
                        }
                    }
                    AnimatedVisibility(visible = extremeOn) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Slider(
                                value = extremePct.toFloat(),
                                onValueChange = { onSetExtremeIntensity(it.toInt().coerceIn(0, 100)) },
                                valueRange = 0f..100f,
                                steps = 19,
                                colors = SliderDefaults.colors(
                                    thumbColor = visuals.accent,
                                    activeTrackColor = visuals.accent,
                                    inactiveTrackColor = visuals.foreground.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("player_extreme_intensity_slider")
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                listOf(25, 50, 70, 85, 100).forEach { pct ->
                                    val selected = extremePct == pct
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) visuals.accent else visuals.foreground.copy(alpha = 0.08f))
                                            .clickable { onSetExtremeIntensity(pct) }
                                            .testTag("player_extreme_preset_$pct")
                                    ) {
                                        Text(
                                            text = "$pct%",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                                            color = if (selected) visuals.accentForeground else visuals.foreground
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Control de distorsión y techo seguro (-0.8 dB) activos para evitar clipping y proteger tus oídos.",
                                style = MaterialTheme.typography.bodySmall,
                                color = visuals.mutedForeground
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = visuals.foreground)
                    Text("Potencia de volumen", style = MaterialTheme.typography.titleLarge, color = visuals.foreground)
                }
                val currentBoost = state.getSettingString("calidad", "refuerzoVolumen")
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        listOf("indigencia" to "Indigencia", "aburrido" to "Aburrido", "bajo" to "Bajo", "medio" to "Medio"),
                        listOf("alto" to "Alto", "agresivo" to "Agresivo", "rompe_oido" to "Rompe oido", "destroza_timpanos" to "Destroza tímpanos")
                    ).forEach { rowItems ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            rowItems.forEach { (key, label) ->
                                val active = currentBoost == key
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(CircleShape)
                                        .background(if (active) visuals.accent else visuals.surfaceElevated)
                                        .clickable { onSetBoostLevel(key) }
                                        .testTag("player_boost_$key")
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Medium),
                                        color = if (active) visuals.accentForeground else visuals.foreground,
                                        maxLines = 1
                                    )
                                }
                            }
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
private fun CompactYouTubeHeader(
    yt: YouTubeTrack,
    liked: Boolean,
    onBackToCover: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenMore: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        RemoteCoverImage(
            url = yt.thumbnailUrl,
            highResVideoId = yt.videoId,
            size = 50.dp,
            radius = 10.dp,
            contentDescription = yt.title,
            modifier = Modifier.clickable(onClick = onBackToCover)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                yt.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = OnArt.fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                yt.channelTitle,
                style = MaterialTheme.typography.bodySmall,
                color = OnArt.dim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        StarBounceButton(liked = liked, onClick = onToggleLike, onArt = true)
        IconButton(onClick = onOpenMore) {
            Icon(Icons.Rounded.MoreHoriz, contentDescription = "Más opciones", tint = OnArt.fg)
        }
    }
}

@Composable
private fun LyricsView(
    lyricsKey: String,
    positionSecFloat: Float,
    isPlaying: Boolean,
    sampleTrackId: String?,
    state: EssntUiState,
    isImmersive: Boolean = false,
    onSeek: (Int) -> Unit,
    onRetry: () -> Unit,
    onToggleSmartTranslation: (Boolean) -> Unit = {},
    onRevealControls: () -> Unit = {},
    onExitLyrics: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val lyrics = state.lyricsMap[lyricsKey] ?: sampleTrackId?.let { Catalog.sampleLyricsFor(it) }
    val targetLang = state.appLanguageCode
    val translationEnabled = state.smartTranslationEnabled
    val translatedLines = state.translatedLyricsMap["$lyricsKey::$targetLang"]
    val isTranslating = state.translatingLyricsKey == lyricsKey
    val fontSize = when (state.getSettingString("accesibilidad", "tamanoLetra")) {
        "s" -> 22.sp
        "l" -> 32.sp
        else -> 27.sp
    }
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val exitThresholdPx = remember(density) { with(density) { 104.dp.toPx() } }
    val scrollClock = remember(lyricsKey) {
        object {
            var lastManualAtMs: Long = 0L
            var lastRevealAtMs: Long = 0L
        }
    }
    val latestRevealControls by rememberUpdatedState(onRevealControls)
    val latestExitLyrics by rememberUpdatedState(onExitLyrics)
    fun maybeRevealControls(nowMs: Long) {
        if (nowMs - scrollClock.lastRevealAtMs >= 280L) {
            scrollClock.lastRevealAtMs = nowMs
            latestRevealControls()
        }
    }
    val revealScrollConnection = remember(lyricsKey, exitThresholdPx) {
        object : NestedScrollConnection {
            private var overscrollUpPx = 0f
            private var overscrollDownPx = 0f

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && abs(available.y) > 4f) {
                    val now = SystemClock.elapsedRealtime()
                    scrollClock.lastManualAtMs = now
                    if (abs(available.y) > 10f) {
                        maybeRevealControls(now)
                    }
                    if ((available.y > 0f && overscrollUpPx < 0f) || (available.y < 0f && overscrollDownPx > 0f)) {
                        overscrollUpPx = 0f
                        overscrollDownPx = 0f
                    }
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) {
                    if (abs(consumed.y) > 0.5f) {
                        // Normal scrolling inside the lyrics list: never exit while reading/scrolling
                        val now = SystemClock.elapsedRealtime()
                        scrollClock.lastManualAtMs = now
                        overscrollUpPx = 0f
                        overscrollDownPx = 0f
                        maybeRevealControls(now)
                    } else if (available.y < -2f && !listState.canScrollForward) {
                        // Pulling UP cleanly past the bottom edge exits lyrics view
                        overscrollUpPx += available.y
                        if (overscrollUpPx <= -exitThresholdPx) {
                            overscrollUpPx = 0f
                            latestExitLyrics()
                        }
                    } else if (available.y > 2f && !listState.canScrollBackward) {
                        // Pulling DOWN cleanly past the top edge exits lyrics view
                        overscrollDownPx += available.y
                        if (overscrollDownPx >= exitThresholdPx) {
                            overscrollDownPx = 0f
                            latestExitLyrics()
                        }
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                overscrollUpPx = 0f
                overscrollDownPx = 0f
                return Velocity.Zero
            }
        }
    }

    // Also detect non-consuming vertical gestures anywhere in LyricsView (works for short lyrics, loading, and empty states)
    val lyricsSwipeExitModifier = Modifier.pointerInput(lyricsKey, exitThresholdPx) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var totalDy = 0f
            var totalDx = 0f
            var revealedThisGesture = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull() ?: break
                if (!change.pressed) {
                    if (!revealedThisGesture && abs(totalDy) > 12f && abs(totalDy) > abs(totalDx)) {
                        maybeRevealControls(SystemClock.elapsedRealtime())
                    }
                    break
                }
                val delta = change.positionChange()
                totalDx += delta.x
                totalDy += delta.y
                if (abs(totalDy) > 12f && abs(totalDy) > abs(totalDx)) {
                    val now = SystemClock.elapsedRealtime()
                    scrollClock.lastManualAtMs = now
                    if (!revealedThisGesture) {
                        revealedThisGesture = true
                        maybeRevealControls(now)
                    }
                }
                val isShortOrStatic = !listState.canScrollForward && !listState.canScrollBackward
                if (isShortOrStatic && totalDy < -exitThresholdPx && abs(totalDy) > abs(totalDx) * 1.25f) {
                    latestExitLyrics()
                    break
                }
            }
        }
    }

    if (state.lyricsLoading && lyrics == null) {
        Box(modifier = modifier.fillMaxSize().then(lyricsSwipeExitModifier), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CircularProgressIndicator(color = OnArt.fg)
                Text("Buscando letras en vivo en LRCLIB…", style = MaterialTheme.typography.bodyMedium, color = OnArt.dim)
            }
        }
        return
    }

    val synced = lyrics?.synced
    if (synced != null && synced.isNotEmpty()) {
        // 60fps smooth clock interpolation anchored to live playback position with calibrated pipeline lead.
        val isYouTubeSource = lyricsKey.startsWith("yt:")
        val syncLeadSec = LyricsSyncTiming.leadSeconds(isYouTubeSource)
        val clockAnchor = remember(lyricsKey) {
            object {
                var basePosSec: Float = positionSecFloat
                var baseNanos: Long = SystemClock.elapsedRealtimeNanos()
            }
        }
        var smoothPosSec by remember(lyricsKey) { mutableFloatStateOf(positionSecFloat) }

        LaunchedEffect(positionSecFloat, lyricsKey, isPlaying) {
            val now = SystemClock.elapsedRealtimeNanos()
            val predictedNow = if (isPlaying) {
                clockAnchor.basePosSec + ((now - clockAnchor.baseNanos).coerceAtLeast(0L) / 1_000_000_000f).coerceAtMost(0.65f)
            } else positionSecFloat
            val drift = abs(positionSecFloat - predictedNow)
            // Snap immediately on pause, seek (> 0.30s jump), or backward seek
            if (!isPlaying || drift > 0.30f || positionSecFloat < predictedNow - 0.10f) {
                clockAnchor.basePosSec = positionSecFloat
                clockAnchor.baseNanos = now
                smoothPosSec = positionSecFloat
            } else {
                // Keep clock responsive without letting stale IPC lag drag it backwards
                clockAnchor.basePosSec = maxOf(positionSecFloat, (positionSecFloat * 0.65f + predictedNow * 0.35f))
                clockAnchor.baseNanos = now
            }
        }

        LaunchedEffect(lyricsKey, isPlaying) {
            if (!isPlaying) {
                smoothPosSec = positionSecFloat
                return@LaunchedEffect
            }
            while (true) {
                withFrameNanos {
                    val elapsedSec = ((SystemClock.elapsedRealtimeNanos() - clockAnchor.baseNanos)
                        .coerceAtLeast(0L) / 1_000_000_000f)
                        .coerceAtMost(0.55f)
                    smoothPosSec = (clockAnchor.basePosSec + elapsedSec).coerceAtLeast(0f)
                }
            }
        }

        val calibratedPos = smoothPosSec + syncLeadSec
        val activeIdx = synced.indexOfLast { it.at <= calibratedPos }
        val displayFontSize = if (isImmersive) fontSize else (fontSize.value * 0.86f).sp

        Column(modifier = modifier.fillMaxSize().then(lyricsSwipeExitModifier)) {
            // Smart Translation quick header chip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(if (translationEnabled) OnArt.fg.copy(alpha = 0.22f) else OnArt.fill)
                        .border(0.8.dp, OnArt.fg.copy(alpha = if (translationEnabled) 0.45f else 0.18f), CircleShape)
                        .clickable { onToggleSmartTranslation(!translationEnabled) }
                        .padding(horizontal = 14.dp)
                        .testTag("lyrics_smart_translate_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = "Traducción inteligente",
                        tint = OnArt.fg,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = when {
                            isTranslating -> "Traduciendo…"
                            translationEnabled -> "Traducción · ${LyricsTranslator.languageDisplayName(targetLang)}"
                            else -> "Traducción inteligente"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = OnArt.fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val viewportHeightPx = with(density) { maxHeight.toPx().toInt() }
                var lastAutoScrollTarget by remember(lyricsKey) { mutableStateOf(-1) }
                var lastScrolledImmersive by remember(lyricsKey) { mutableStateOf(isImmersive) }

                LaunchedEffect(lyricsKey, activeIdx, isImmersive, viewportHeightPx > 0) {
                    if (activeIdx >= 0 && viewportHeightPx > 0) {
                        val modeChanged = lastScrolledImmersive != isImmersive
                        if (activeIdx == lastAutoScrollTarget && !modeChanged) return@LaunchedEffect
                        if (!modeChanged) {
                            while (true) {
                                val lastManual = scrollClock.lastManualAtMs
                                val elapsedSinceManual = SystemClock.elapsedRealtime() - lastManual
                                if (lastManual > 0L && elapsedSinceManual < 4200L) {
                                    delay((4200L - elapsedSinceManual).coerceAtLeast(150L))
                                    continue
                                }
                                if (listState.isScrollInProgress) {
                                    delay(140L)
                                    continue
                                }
                                break
                            }
                        }
                        lastAutoScrollTarget = activeIdx
                        lastScrolledImmersive = isImmersive
                        val anchorOffset = LyricsSyncTiming.scrollAnchorOffsetPx(
                            activeIndex = activeIdx,
                            viewportHeightPx = viewportHeightPx,
                            isImmersive = isImmersive
                        )
                        runCatching {
                            listState.animateScrollToItem(
                                index = activeIdx,
                                scrollOffset = anchorOffset
                            )
                        }
                    }
                }

                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(
                        top = if (isImmersive) 12.dp else 6.dp,
                        bottom = if (isImmersive) 120.dp else 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (isImmersive) 16.dp else 11.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(revealScrollConnection)
                ) {
                    itemsIndexed(synced, key = { i, line -> "$lyricsKey-$i-${line.at}" }) { i, line ->
                        val isActive = i == activeIdx
                        val isPast = activeIdx >= 0 && i < activeIdx
                        val translatedText = if (translationEnabled) translatedLines?.getOrNull(i) else null
                        val showTranslation = !translatedText.isNullOrBlank() &&
                            !translatedText.equals(line.text.trim(), ignoreCase = true)
                        // Full-line elevation arrival animation: lifts smoothly upward into stage focus when active
                        val liftAnim = remember(lyricsKey, i) { Animatable(0f) }

                        LaunchedEffect(isActive, isPlaying) {
                            if (isActive) {
                                if (isPlaying) {
                                    liftAnim.snapTo(0.25f)
                                    liftAnim.animateTo(
                                        targetValue = 1.0f,
                                        animationSpec = spring(dampingRatio = 0.76f, stiffness = 360f)
                                    )
                                } else {
                                    liftAnim.animateTo(0.95f, tween(160))
                                }
                            } else {
                                liftAnim.animateTo(0f, tween(200, easing = FastOutSlowInEasing))
                            }
                        }

                        val targetScale = if (isActive) 1.0f + (liftAnim.value * 0.045f) else 0.96f
                        val elevationOffsetPx = with(density) {
                            val dpLift = when {
                                isActive -> lerp(6.dp, (-4).dp, liftAnim.value.coerceIn(0f, 1.15f))
                                isPast -> (-1).dp
                                else -> 4.dp
                            }
                            dpLift.toPx()
                        }
                        val alpha by animateFloatAsState(
                            targetValue = when {
                                isActive -> 1f
                                isPast -> if (isImmersive) 0.36f else 0.40f
                                else -> if (isImmersive) 0.46f else 0.54f
                            },
                            animationSpec = tween(160),
                            label = "lyricAlpha"
                        )
                        val startPad by animateDpAsState(
                            targetValue = if (isActive) 6.dp else 0.dp,
                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                            label = "lyricIndent"
                        )

                        // Whole-line uniform illumination (NO word-by-word, NO letter-by-letter, NO underlines).
                        val lineColor by animateColorAsState(
                            targetValue = when {
                                isActive -> Color.White
                                isPast -> OnArt.fg.copy(alpha = if (isImmersive) 0.36f else 0.42f)
                                else -> OnArt.fg.copy(alpha = if (isImmersive) 0.46f else 0.56f)
                            },
                            animationSpec = tween(150, easing = FastOutSlowInEasing),
                            label = "lyricLineColor"
                        )
                        val compactFocusBg by animateColorAsState(
                            targetValue = if (isActive && !isImmersive) {
                                Color.White.copy(alpha = 0.10f)
                            } else {
                                Color.Transparent
                            },
                            animationSpec = tween(160),
                            label = "compactLyricBg"
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(if (isActive) 2f else 0f)
                                .graphicsLayer {
                                    translationY = elevationOffsetPx
                                    scaleX = targetScale
                                    scaleY = targetScale
                                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                                }
                                .clip(RoundedCornerShape(12.dp))
                                .background(compactFocusBg)
                                .clickable { onSeek(line.at.toInt()) }
                                .padding(
                                    start = if (!isImmersive && isActive) startPad + 8.dp else startPad,
                                    top = if (isImmersive) 6.dp else 5.dp,
                                    bottom = if (isImmersive) 6.dp else 5.dp,
                                    end = 8.dp
                                )
                        ) {
                            Text(
                                text = line.text,
                                color = lineColor,
                                style = TextStyle(
                                    fontSize = if (isActive) displayFontSize * 1.04f else displayFontSize,
                                    lineHeight = (if (isActive) displayFontSize * 1.04f else displayFontSize) * 1.22f,
                                    fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Bold,
                                    textDecoration = TextDecoration.None,
                                    shadow = if (isActive && liftAnim.value > 0.15f) {
                                        Shadow(
                                            color = Color.White.copy(alpha = 0.28f * liftAnim.value.coerceIn(0f, 1f)),
                                            offset = Offset(0f, 0f),
                                            blurRadius = 16f * liftAnim.value.coerceIn(0f, 1f)
                                        )
                                    } else null
                                )
                            )
                            if (showTranslation) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = translatedText.orEmpty(),
                                    fontSize = (displayFontSize.value * 0.64f).sp,
                                    lineHeight = (displayFontSize.value * 0.82f).sp,
                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                    color = OnArt.fg.copy(alpha = (alpha * 0.85f).coerceIn(0.32f, 0.92f)),
                                    textDecoration = TextDecoration.None
                                )
                            }
                        }
                    }
                    item {
                        Text(
                            text = buildString {
                                append("Fuente: ${lyrics.source} · Sincronizada en vivo")
                                if (translationEnabled && translatedLines != null) {
                                    append(" · Traducción inteligente (${LyricsTranslator.languageDisplayName(targetLang)})")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = OnArt.dim,
                            modifier = Modifier.padding(top = 14.dp, bottom = 44.dp)
                        )
                    }
                }
            }
        }
    } else if (lyrics?.plain != null) {
        val plainLines = remember(lyricsKey, lyrics.plain) { lyrics.plain.lines() }
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = modifier
                .fillMaxSize()
                .then(lyricsSwipeExitModifier)
                .nestedScroll(revealScrollConnection)
        ) {
            item(key = "$lyricsKey-plain-badge") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .clip(CircleShape)
                        .background(OnArt.fill)
                        .border(0.8.dp, OnArt.fg.copy(alpha = 0.20f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("lyrics_unsynced_badge")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FormatQuote,
                        contentDescription = null,
                        tint = OnArt.dim,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Letra sin sincronización temporal",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = OnArt.dim,
                        maxLines = 1
                    )
                }
            }
            itemsIndexed(plainLines, key = { i, _ -> "$lyricsKey-plain-$i" }) { _, lineText ->
                Text(
                    text = lineText.ifEmpty { " " },
                    fontSize = 20.sp,
                    lineHeight = 30.sp,
                    color = OnArt.fg
                )
            }
            item(key = "$lyricsKey-plain-source") {
                Text(
                    text = "Fuente: ${lyrics.source}",
                    style = MaterialTheme.typography.bodySmall,
                    color = OnArt.dim,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        }
    } else {
        Box(modifier = modifier.fillMaxSize().then(lyricsSwipeExitModifier), contentAlignment = Alignment.Center) {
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
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.24f))
            .border(0.7.dp, OnArt.fg.copy(alpha = 0.22f), CircleShape)
            .padding(horizontal = 3.dp, vertical = 2.dp)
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
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(30.dp)
                    .clip(CircleShape)
                    .background(pillBg)
                    .clickable { onSelect(view) }
                    .padding(horizontal = 12.dp)
                    .testTag("player_capsule_${view.name.lowercase()}")
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = contentTint, modifier = Modifier.size(13.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = contentTint
                )
            }
        }
    }
}

@Composable
private fun CapsuleHairlineDivider() {
    Box(
        modifier = Modifier
            .width(0.8.dp)
            .height(20.dp)
            .background(OnArt.fg.copy(alpha = 0.16f))
    )
}
