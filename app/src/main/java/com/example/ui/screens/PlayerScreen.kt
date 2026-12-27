package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Catalog
import com.example.data.EssntUiState
import com.example.data.RepeatMode
import com.example.data.Track
import com.example.ui.components.CoverImage
import com.example.ui.components.ExplicitBadge
import com.example.ui.components.StarBounceButton
import com.example.ui.theme.LocalEssntVisuals
import com.example.ui.theme.OnArt
import com.example.ui.theme.mixColor
import com.example.ui.theme.parseHexColor

private enum class PlayerMode { COVER, LYRICS, QUEUE }

@OptIn(ExperimentalMaterial3Api::class)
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
    onJumpTo: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetSleep: (Int?) -> Unit,
    onOpenMenu: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenQualitySettings: () -> Unit,
    onLoadLyrics: (Track) -> Unit
) {
    BackHandler { onClose() }

    val visuals = LocalEssntVisuals.current
    val track = state.currentTrack
    var mode by remember { mutableStateOf(PlayerMode.COVER) }
    var showOutputSheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var editingQueue by remember { mutableStateOf(false) }

    if (track == null) {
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

    LaunchedEffect(track.id, mode) {
        if (mode == PlayerMode.LYRICS) onLoadLyrics(track)
    }

    val tinted = state.getSettingBool("apariencia", "fondo")
    val breathes = state.getSettingBool("apariencia", "portadaAnimada")
    val baseTint = if (tinted) parseHexColor(Catalog.tintOf(track)) else Color(0xFF28282D)
    val coverScale by animateFloatAsState(
        targetValue = if (state.playing || !breathes) 1f else 0.88f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "coverScale"
    )

    val bgBrush = Brush.verticalGradient(
        colors = if (visuals.highContrastPlayer) {
            listOf(mixColor(baseTint, Color.Black, 0.45f), Color(0xFF060607), Color(0xFF000000))
        } else {
            listOf(
                mixColor(baseTint, Color.White, 0.10f),
                baseTint,
                mixColor(baseTint, Color(0xFF060607), 0.72f),
                Color(0xFF050506)
            )
        }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp)
        ) {
            // Drag handle to dismiss
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .clickable(onClick = onClose)
                    .testTag("player_close_handle")
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(OnArt.faint)
                )
            }

            // Middle content (Cover / Lyrics / Queue)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AnimatedContent(
                    targetState = mode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "playerMode"
                ) { activeMode ->
                    when (activeMode) {
                        PlayerMode.COVER -> {
                            var totalDrag by remember { mutableFloatStateOf(0f) }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Text(
                                    text = "Reproduciendo desde ${state.source}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnArt.dim,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .pointerInput(track.id) {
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
                                    CoverImage(
                                        resId = Catalog.coverResOf(track),
                                        size = 330.dp,
                                        radius = 22.dp,
                                        contentDescription = track.title,
                                        modifier = Modifier
                                            .fillMaxWidth(0.92f)
                                            .aspectRatio(1f)
                                            .scale(coverScale)
                                            .shadow(28.dp, RoundedCornerShape(22.dp))
                                            .clickable { onOpenAlbum(track.albumId) }
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (track.explicit) ExplicitBadge(onArt = true)
                                            Text(
                                                text = track.title,
                                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                                color = OnArt.fg,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.clickable { onOpenAlbum(track.albumId) }
                                            )
                                        }
                                        Text(
                                            text = Catalog.artistNames(track),
                                            style = MaterialTheme.typography.titleMedium,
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

                        PlayerMode.LYRICS -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                CompactTrackHeader(track, state, onBackToCover = { mode = PlayerMode.COVER }, onToggleLike, onOpenMenu)
                                LyricsView(
                                    track = track,
                                    state = state,
                                    onSeek = onSeek,
                                    onRetry = { onLoadLyrics(track) }
                                )
                            }
                        }

                        PlayerMode.QUEUE -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                CompactTrackHeader(track, state, onBackToCover = { mode = PlayerMode.COVER }, onToggleLike, onOpenMenu)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                ) {
                                    Text("Cola · ${state.source}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = OnArt.fg)
                                    Text(
                                        text = if (editingQueue) "Listo" else "Editar",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = OnArt.dim,
                                        modifier = Modifier
                                            .clickable { editingQueue = !editingQueue }
                                            .padding(8.dp)
                                    )
                                }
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

            Spacer(modifier = Modifier.height(6.dp))

            // Scrubber progress slider
            val durationF = track.duration.coerceAtLeast(1).toFloat()
            Slider(
                value = state.position.toFloat().coerceIn(0f, durationF),
                onValueChange = { onSeek(it.toInt()) },
                valueRange = 0f..durationF,
                colors = SliderDefaults.colors(
                    thumbColor = OnArt.fg,
                    activeTrackColor = OnArt.fg,
                    inactiveTrackColor = OnArt.fill
                ),
                modifier = Modifier.fillMaxWidth().testTag("player_scrubber")
            )
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(Catalog.formatTime(state.position), style = MaterialTheme.typography.bodySmall, color = OnArt.dim)
                Text("-${Catalog.formatTime(track.duration - state.position)}", style = MaterialTheme.typography.bodySmall, color = OnArt.dim)
            }

            // Main Transport Controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                IconButton(onClick = onPrevious, modifier = Modifier.size(64.dp).testTag("player_prev_button")) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Anterior", tint = OnArt.fg, modifier = Modifier.size(44.dp))
                }
                IconButton(onClick = onTogglePlay, modifier = Modifier.size(78.dp).testTag("player_play_pause_button")) {
                    Icon(
                        imageVector = if (state.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (state.playing) "Pausar" else "Reproducir",
                        tint = OnArt.fg,
                        modifier = Modifier.size(60.dp)
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.size(64.dp).testTag("player_next_button")) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Siguiente", tint = OnArt.fg, modifier = Modifier.size(44.dp))
                }
            }

            // Volume Control
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.AutoMirrored.Rounded.VolumeDown, contentDescription = null, tint = OnArt.dim, modifier = Modifier.size(18.dp))
                Slider(
                    value = state.volume,
                    onValueChange = onVolumeChange,
                    colors = SliderDefaults.colors(
                        thumbColor = OnArt.fg,
                        activeTrackColor = OnArt.dim,
                        inactiveTrackColor = OnArt.fill
                    ),
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                )
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = OnArt.dim, modifier = Modifier.size(18.dp))
            }

            // Bottom Actions Row: Lyrics, Output/Speed/Timer pill, Queue
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

            Text(
                text = if (track.localUri != null) "Audio local · ${state.playbackSpeed}×" else "Este teléfono · muestra sin audio licenciado",
                style = MaterialTheme.typography.bodySmall,
                color = OnArt.dim,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            )
        }
    }

    // Audio Output Bottom Sheet
    if (showOutputSheet) {
        ModalBottomSheet(
            onDismissRequest = { showOutputSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = visuals.surface
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp)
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

    // Speed & Sleep Timer Sheet
    if (showSpeedSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSpeedSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = visuals.surface
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp)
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
                Text(
                    text = line.text,
                    fontSize = fontSize,
                    lineHeight = fontSize * 1.24f,
                    fontWeight = FontWeight.Bold,
                    color = if (isActive) OnArt.fg else OnArt.faint,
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
