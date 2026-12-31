package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TrendingUp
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.EssntUiState
import com.example.data.MonthlyReplayStat
import com.example.data.MusicMetadataApi
import com.example.data.ReplayPlay
import com.example.data.ReplayRank
import com.example.data.ReplayStats
import com.example.data.ReplaySummary
import com.example.data.VibeMintCalendar
import com.example.data.YouTubeTrack
import com.example.ui.components.EssntLogo
import com.example.ui.components.RemoteCoverImage
import com.example.ui.components.VibeMintCardType
import com.example.ui.components.VibeMintShareCard
import com.example.ui.theme.OnArt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private data class ReplayThemeColors(
    val top: Color,
    val mid: Color,
    val bottom: Color,
    val glowA: Color,
    val glowB: Color
)

private val ReplayPalettes = listOf(
    // 0: Intro Aurora
    ReplayThemeColors(Color(0xFF421066), Color(0xFF8A1858), Color(0xFF0A0814), Color(0xFFFF3E9D), Color(0xFF7B2FFF)),
    // 1: Año en números
    ReplayThemeColors(Color(0xFF0E2954), Color(0xFF1F6E8C), Color(0xFF060E18), Color(0xFF40C4FF), Color(0xFF1DE9B6)),
    // 2: Mes y Horario Musical
    ReplayThemeColors(Color(0xFF1A1147), Color(0xFF4E2A84), Color(0xFF080712), Color(0xFFB388FF), Color(0xFFFF80AB)),
    // 3: Personalidad musical
    ReplayThemeColors(Color(0xFF7C1C38), Color(0xFFB43D18), Color(0xFF0F080E), Color(0xFFFF6D3B), Color(0xFFE91E63)),
    // 4: Trivia
    ReplayThemeColors(Color(0xFF4A148C), Color(0xFF880E4F), Color(0xFF0B0614), Color(0xFFFFD54F), Color(0xFFFF4081)),
    // 5: Artista #1 Spotlight
    ReplayThemeColors(Color(0xFF0B3F66), Color(0xFF0E6872), Color(0xFF061019), Color(0xFF00E5FF), Color(0xFF2979FF)),
    // 6: Top 10 Artistas
    ReplayThemeColors(Color(0xFF33146E), Color(0xFF6B1E9C), Color(0xFF090616), Color(0xFFD500F9), Color(0xFF651FFF)),
    // 7: Tu himno #1
    ReplayThemeColors(Color(0xFF82192E), Color(0xFFB24916), Color(0xFF10070B), Color(0xFFFFB300), Color(0xFFFF2E63)),
    // 8: Top 10 Canciones
    ReplayThemeColors(Color(0xFF0B4F4A), Color(0xFF15387D), Color(0xFF070C18), Color(0xFF1DE9B6), Color(0xFF448AFF)),
    // 9: Top 5 Géneros
    ReplayThemeColors(Color(0xFF831157), Color(0xFF421D82), Color(0xFF0D0716), Color(0xFFFF4081), Color(0xFFFF9100)),
    // 10: Top 10 Álbumes Reales
    ReplayThemeColors(Color(0xFF102A68), Color(0xFF135C52), Color(0xFF070D16), Color(0xFF40C4FF), Color(0xFF69F0AE)),
    // 11: Obsesiones y Evolución
    ReplayThemeColors(Color(0xFF5D1229), Color(0xFF28195A), Color(0xFF0B0712), Color(0xFFFF5252), Color(0xFF7C4DFF)),
    // 12: Descubrimientos y Récords
    ReplayThemeColors(Color(0xFF154734), Color(0xFF0F3443), Color(0xFF061012), Color(0xFF69F0AE), Color(0xFF00B0FF)),
    // 13: Compartir Tarjetas
    ReplayThemeColors(Color(0xFF2E1259), Color(0xFF7D164E), Color(0xFF080710), Color(0xFFFF4D8D), Color(0xFF00E5FF))
)

private val SceneDurationsMs = listOf(
    5800, 6800, 7600, 6800, 8200, 6400, 7600, 6800, 7600, 6800, 7600, 7200, 7400, 12000
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReplayScreen(
    state: EssntUiState,
    onClose: () -> Unit,
    onPlayYouTube: (List<YouTubeTrack>, Int) -> Unit,
    onOpenArtistProfile: (String) -> Unit = {},
    onOpenVibeMint3: () -> Unit = {}
) {
    BackHandler { onClose() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            nowMs = System.currentTimeMillis()
        }
    }
    val countdown = remember(nowMs) { VibeMintCalendar.currentState(nowMs) }
    val year = countdown.year
    val replayPlays = state.replayPlays
    // Compute heavy analytics off the Main Thread so opening VibeMint is instantaneous
    val summary by produceState(
        initialValue = remember(year) { ReplayStats.summarize(emptyList(), year) },
        replayPlays,
        year
    ) {
        value = withContext(Dispatchers.Default) {
            ReplayStats.summarize(replayPlays, year)
        }
    }
    var scene by remember { mutableIntStateOf(0) }
    var isHolding by remember { mutableStateOf(false) }
    var sharingType by remember { mutableStateOf<VibeMintCardType?>(null) }

    val titles = remember(year) {
        listOf(
            "VibeMint $year",
            "Tu año en números",
            "Tu mes y horario",
            "Tu personalidad",
            "Trivia: ¿Tu artista #1?",
            "Tu artista #1",
            "Top 10 artistas",
            "Tu himno #1",
            "Top 10 canciones",
            "Top 5 géneros",
            "Top 10 álbumes reales",
            "Obsesiones y evolución",
            "Descubrimientos y récords",
            "Compartir VibeMint 2.0"
        )
    }
    val sceneCount = titles.size

    // Fetch real singer profile photos for Top 10 Artists cleanly after entry transition
    var artistAvatars by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val artistNamesKey = remember(summary.top10Artists) { summary.top10Artists.map { it.name } }
    LaunchedEffect(artistNamesKey) {
        val pending = artistNamesKey.distinct().filter { !artistAvatars.containsKey(it.lowercase(Locale.ROOT)) }
        if (pending.isEmpty()) return@LaunchedEffect
        delay(220L)
        withContext(Dispatchers.IO) {
            for (batch in pending.chunked(3)) {
                val resolvedBatch = coroutineScope {
                    batch.map { name ->
                        async {
                            val avatar = runCatching {
                                MusicMetadataApi.resolveArtistPortraitLight(name)
                                    ?: MusicMetadataApi.resolveArtistAvatar(name)
                            }.getOrNull()
                            if (!avatar.isNullOrBlank()) name.lowercase(Locale.ROOT) to avatar else null
                        }
                    }.awaitAll().filterNotNull()
                }
                if (resolvedBatch.isNotEmpty()) {
                    withContext(Dispatchers.Main) {
                        artistAvatars = artistAvatars + resolvedBatch
                    }
                }
            }
        }
    }

    // Dynamically enrich verified real studio albums & covers without restarting on progress ticks
    var resolvedAlbums by remember { mutableStateOf<Map<String, Pair<String, String?>>>(emptyMap()) }
    val albumCandidateKey = summary.total to year
    LaunchedEffect(albumCandidateKey) {
        val candidates = withContext(Dispatchers.Default) {
            replayPlays
                .filter { ReplayStats.entryYear(it) == year }
                .sortedByDescending { it.count }
                .take(18)
                .filter { !resolvedAlbums.containsKey(it.track.videoId) }
        }
        if (candidates.isEmpty()) return@LaunchedEffect
        delay(320L)
        withContext(Dispatchers.IO) {
            for (batch in candidates.chunked(3)) {
                val resolvedBatch = coroutineScope {
                    batch.map { play ->
                        async {
                            val info = runCatching {
                                MusicMetadataApi.resolveAlbumInfo(play.track.title, play.track.channelTitle)
                            }.getOrNull()
                            if (info != null) play.track.videoId to info else null
                        }
                    }.awaitAll().filterNotNull()
                }
                if (resolvedBatch.isNotEmpty()) {
                    withContext(Dispatchers.Main) {
                        resolvedAlbums = resolvedAlbums + resolvedBatch
                    }
                }
            }
        }
    }
    val effectiveAlbums by produceState(
        initialValue = summary.top10Albums,
        summary.top10Albums,
        resolvedAlbums,
        replayPlays,
        year
    ) {
        if (resolvedAlbums.isEmpty() && summary.top10Albums.isNotEmpty()) {
            value = summary.top10Albums
            return@produceState
        }
        value = withContext(Dispatchers.Default) {
            val grouped = mutableMapOf<String, MutableList<Pair<ReplayPlay, String?>>>()
            replayPlays
                .filter { ReplayStats.entryYear(it) == year && it.count > 0 }
                .forEach { play ->
                    val resolved = resolvedAlbums[play.track.videoId]
                    val verifiedAlbum = play.albumName?.trim()?.takeIf { it.isNotEmpty() }
                        ?: resolved?.first?.trim()?.takeIf { it.isNotEmpty() }
                        ?: return@forEach
                    grouped.getOrPut(verifiedAlbum.lowercase(Locale.ROOT)) { mutableListOf() }.add(play to resolved?.second)
                }
            val built = grouped.values.mapNotNull { list ->
                val lead = list.maxByOrNull { it.first.count } ?: return@mapNotNull null
                val resolved = resolvedAlbums[lead.first.track.videoId]
                val name = lead.first.albumName?.takeIf { it.isNotBlank() } ?: resolved?.first ?: return@mapNotNull null
                val totalPlays = list.sumOf { it.first.count }
                val totalSec = list.sumOf { it.first.totalListeningSec }
                val cover = lead.second ?: lead.first.track.thumbnailUrl
                ReplayRank(
                    name = name,
                    subtitle = ReplayStats.primaryArtistName(lead.first.track.title, lead.first.track.channelTitle),
                    count = totalPlays,
                    track = lead.first.track.copy(thumbnailUrl = cover),
                    listeningSeconds = totalSec
                )
            }.sortedWith(compareByDescending<ReplayRank> { it.count }.thenBy { it.name }).take(10)
            if (built.isNotEmpty()) built else summary.top10Albums
        }
    }

    // Story auto-advance timer (pauses on hold or on final share hub)
    val storyProgress = remember(scene) { Animatable(0f) }
    LaunchedEffect(scene, isHolding) {
        if (scene >= titles.lastIndex) {
            storyProgress.snapTo(1f)
            return@LaunchedEffect
        }
        val totalMs = SceneDurationsMs.getOrElse(scene) { 6800 }
        val remainingFrac = (1f - storyProgress.value).coerceIn(0f, 1f)
        if (!isHolding && remainingFrac > 0.001f) {
            storyProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = (totalMs * remainingFrac).toInt().coerceAtLeast(180),
                    easing = LinearEasing
                )
            )
            if (storyProgress.value >= 0.999f && scene < titles.lastIndex) {
                scene++
            }
        }
    }

    val palette = ReplayPalettes.getOrElse(scene) { ReplayPalettes.first() }
    val bgTop by animateColorAsState(palette.top, tween(680), label = "replayTop")
    val bgMid by animateColorAsState(palette.mid, tween(680), label = "replayMid")
    val bgBottom by animateColorAsState(palette.bottom, tween(680), label = "replayBot")
    val glowA by animateColorAsState(palette.glowA, tween(680), label = "replayGlowA")
    val glowB by animateColorAsState(palette.glowB, tween(680), label = "replayGlowB")

    fun playTrack(rank: ReplayRank) {
        onPlayYouTube(listOf(rank.track), 0)
    }

    fun shareCard(type: VibeMintCardType) {
        if (sharingType != null) return
        sharingType = type
        scope.launch {
            VibeMintShareCard.exportAndShare(context, type, year, summary, effectiveAlbums, artistAvatars)
            sharingType = null
        }
    }

    var dragAccum by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, bgMid, bgBottom)))
            .pointerInput(sceneCount) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onDragEnd = {
                        if (dragAccum < -95f && scene < sceneCount - 1) scene++
                        else if (dragAccum > 95f && scene > 0) scene--
                        dragAccum = 0f
                    },
                    onHorizontalDrag = { _, dragAmount -> dragAccum += dragAmount }
                )
            }
            .pointerInput(sceneCount) {
                detectTapGestures(
                    onPress = {
                        isHolding = true
                        tryAwaitRelease()
                        isHolding = false
                    },
                    onTap = { offset ->
                        if (offset.x < size.width * 0.28f) {
                            if (scene > 0) scene--
                        } else if (offset.x > size.width * 0.72f) {
                            if (scene < sceneCount - 1) scene++
                        }
                    }
                )
            }
            .testTag("replay_stories_screen")
    ) {
        // Isolated atmospheric gradient orbs (reads orbit only in DrawScope -> zero recompositions/frame)
        ReplayAnimatedOrbs(glowA = glowA, glowB = glowB)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Isolated Animated Story Progress Bars (14 chapters -> zero screen-level recompositions/frame)
            ReplayStoryProgressBars(
                sceneCount = sceneCount,
                currentScene = scene,
                progressProvider = { storyProgress.value },
                onSelectScene = { scene = it }
            )

            // Story Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EssntLogo(size = 26.dp, color = OnArt.fg)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp)
                ) {
                    Text(
                        text = "VIBEMINT 2.0 · $year",
                        color = OnArt.fg,
                        style = MaterialTheme.typography.labelLarge.copy(
                            letterSpacing = 1.6.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = if (isHolding) "Pausado" else "${scene + 1}/$sceneCount · ${titles[scene]}",
                        color = Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { shareCard(VibeMintCardType.SUMMARY) }) {
                    Icon(Icons.Rounded.Share, "Compartir VibeMint", tint = OnArt.fg)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, "Cerrar VibeMint", tint = OnArt.fg)
                }
            }

            // Story Content
            AnimatedContent(
                targetState = scene,
                transitionSpec = {
                    val forward = targetState >= initialState
                    (fadeIn(tween(320)) + slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) { if (forward) it / 8 else -it / 8 }) togetherWith
                        (fadeOut(tween(220)) + slideOutHorizontally(tween(220)) { if (forward) -it / 8 else it / 8 })
                },
                label = "replayStoryScene",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { current ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (current) {
                        // 0: Intro + Dec 1 -> Jan 1 countdown
                        0 -> {
                            Spacer(Modifier.height(6.dp))
                            EssntLogo(size = 82.dp, pearlescent = true)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(Color.Black.copy(alpha = 0.28f))
                                    .border(1.dp, glowA.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                                    .testTag("vibemint_countdown_banner")
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (countdown.isOpen) "VIBEMINT $year ACTIVO · 1 DIC – 1 ENE" else "PRÓXIMO VIBEMINT $year",
                                        color = glowA,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                    )
                                    Text(countdown.subtitle, color = Color.White.copy(alpha = 0.88f), style = MaterialTheme.typography.bodySmall)
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Brush.horizontalGradient(listOf(glowA.copy(alpha = 0.35f), glowB.copy(alpha = 0.35f))))
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(countdown.primaryLabel, color = Color.White, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), maxLines = 1)
                                    Text("restantes", color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Text(
                                text = "VibeMint\n$year.",
                                color = OnArt.fg,
                                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold, lineHeight = 50.sp)
                            )
                            Text(summary.personality.headline, color = Color.White.copy(alpha = 0.90f), style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                ReplayStatCard("${summary.total}", "Reproducciones", glowA, Modifier.weight(1f))
                                ReplayStatCard("${summary.unique}", "Temas únicos", glowB, Modifier.weight(1f))
                                ReplayStatCard("${summary.estimatedMinutes}", if (summary.usesTrackedDuration) "Min. reales" else "Min. est.", Color.White, Modifier.weight(1f))
                            }
                            Text(
                                text = if (summary.total == 0) {
                                    "Aún no hay escuchas registradas en VIBEATS este año. Reproduce música y vuelve para desbloquear tus estadísticas reales."
                                } else {
                                    "Datos 100% reales de tu historial en VIBEATS. Desliza o toca los laterales para recorrer tu historia."
                                },
                                color = Color.White.copy(alpha = 0.78f),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                Color(0xFF2979FF),
                                                Color(0xFF6D28D9),
                                                Color(0xFFD946EF),
                                                Color(0xFFFF1EB8)
                                            )
                                        )
                                    )
                                    .clickable {
                                        isHolding = true
                                        onOpenVibeMint3()
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                    .testTag("vibemint3_launch_card")
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "NUEVO · vibeMINT 3",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                                    )
                                    Text(
                                        text = "Music Intelligence Experience",
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "12 capítulos audiovisuales · pruebas auditivas e informe",
                                        color = Color.White.copy(alpha = 0.88f),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                Icon(Icons.Rounded.PlayArrow, "Iniciar vibeMINT 3", tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                        }

                        // 1: Tu año en números
                        1 -> {
                            ChapterBadge(Icons.Rounded.Equalizer, "TU AÑO EN NÚMEROS", glowA)
                            val hoursFormatted = String.format(Locale.US, "%.1f", summary.totalHours)
                            Text(
                                text = "$hoursFormatted h",
                                color = Color.White,
                                style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Text(
                                text = if (summary.usesTrackedDuration) {
                                    "de tiempo real medido en VIBEATS (${summary.estimatedMinutes} minutos)."
                                } else {
                                    "estimadas a partir de tus ${summary.total} reproducciones (${summary.estimatedMinutes} min)."
                                },
                                color = Color.White.copy(alpha = 0.86f),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                ReplayStatCard("${summary.total}", "Reproducciones", glowA, Modifier.weight(1f))
                                ReplayStatCard("${summary.completedPlays}", "Completas", glowB, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                ReplayStatCard("${summary.activeDays}", "Días activos", Color.White, Modifier.weight(1f))
                                ReplayStatCard("${summary.top10Artists.size}", "Artistas top", glowA, Modifier.weight(1f))
                            }
                            summary.records?.let { rec ->
                                InfoGlassCard(
                                    title = "Momento más intenso",
                                    body = buildString {
                                        rec.peakMonthLabel?.let { append("Mes más activo: $it (${rec.peakMonthPlays} plays)") }
                                            ?: append("Sigue escuchando música para registrar tu evolución mensual.")
                                        rec.peakDayLabel?.let { append("\nDía récord: $it (${rec.peakDayPlays} plays)") }
                                    }
                                )
                            }
                        }

                        // 2: Tu mes y horario musical
                        2 -> {
                            ChapterBadge(Icons.Rounded.CalendarMonth, "TU MES Y HORARIO", glowA)
                            if (summary.monthlyStats.all { it.plays == 0 }) {
                                EmptyReplayNotice("Aún no hay suficientes marcas de tiempo para construir tu calendario musical.")
                            } else {
                                Text("Actividad durante $year", color = Color.White, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                                MonthlyActivityChart(stats = summary.monthlyStats, glowA = glowA, glowB = glowB)
                                val monthRec = summary.records
                                monthRec?.peakMonthLabel?.let { pm ->
                                    val stat = summary.monthlyStats.firstOrNull { it.plays == monthRec.peakMonthPlays }
                                    InfoGlassCard(
                                        title = "Mes estrella · $pm",
                                        body = buildString {
                                            append("${monthRec.peakMonthPlays} reproducciones registradas.")
                                            stat?.topArtist?.let { append("\nArtista del mes: $it") }
                                            stat?.topGenre?.let { append(" · Género: $it") }
                                        }
                                    )
                                }
                            }
                            if (summary.dayPartCounts.values.any { it > 0 }) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Schedule, null, tint = glowB, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Tu horario musical${summary.peakDayPart?.let { " · Favorito: $it" }.orEmpty()}",
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                                val maxPart = summary.dayPartCounts.values.maxOrNull()?.coerceAtLeast(1) ?: 1
                                summary.dayPartCounts.forEach { (part, count) ->
                                    val ratio = (count.toFloat() / maxPart.toFloat()).coerceIn(0.06f, 1f)
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(part, color = Color.White, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                            Text("$count plays", color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.bodySmall)
                                        }
                                        Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f))) {
                                            Box(Modifier.fillMaxWidth(ratio).height(8.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(glowA, glowB))))
                                        }
                                    }
                                }
                            }
                        }

                        // 3: Personalidad musical
                        3 -> {
                            ChapterBadge(Icons.Rounded.AutoAwesome, "TU PERSONALIDAD MUSICAL", glowA)
                            Text(summary.personality.archetype, color = OnArt.fg, style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold))
                            Text(summary.personality.description, color = Color.White.copy(alpha = 0.88f), style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                summary.personality.traits.forEach { trait ->
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Brush.horizontalGradient(listOf(glowA.copy(alpha = 0.42f), glowB.copy(alpha = 0.38f))))
                                            .border(1.dp, Color.White.copy(alpha = 0.32f), CircleShape)
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Text(trait, color = Color.White, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                            summary.genres.firstOrNull()?.let { topGenre ->
                                InfoGlassCard("TU SELLO SONORO", "${topGenre.name} lideró tu identidad con el ${topGenre.sharePercent}% de tus géneros registrados.")
                            }
                        }

                        // 4: Trivia interactiva
                        4 -> {
                            val correctArtist = summary.artists.firstOrNull()?.name
                            if (correctArtist == null) {
                                ChapterBadge(Icons.Rounded.Star, "TRIVIA VIBEMINT", glowA)
                                EmptyReplayNotice("Escucha algunos artistas para desbloquear la trivia de tu año.")
                            } else {
                                val options = remember(correctArtist) {
                                    val decoys = listOf("Bad Bunny", "Quevedo", "Feid", "Karol G", "Rosalía", "Taylor Swift", "Drake", "Anuel AA")
                                        .filter { !it.equals(correctArtist, ignoreCase = true) }
                                        .shuffled()
                                        .take(4)
                                    (decoys + correctArtist).shuffled()
                                }
                                var selectedChoice by remember(correctArtist) { mutableStateOf<String?>(null) }

                                ChapterBadge(Icons.Rounded.Star, "TRIVIA VIBEMINT", glowA)
                                Text("¿Quién fue tu artista #1 este año?", color = OnArt.fg, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                                options.forEach { option ->
                                    val isSelected = selectedChoice == option
                                    val isCorrect = option.equals(correctArtist, ignoreCase = true)
                                    val bgCol = when {
                                        isSelected && isCorrect -> Color(0xFF2E7D32).copy(alpha = 0.88f)
                                        isSelected && !isCorrect -> Color(0xFFC62828).copy(alpha = 0.88f)
                                        selectedChoice != null && isCorrect -> Color(0xFF2E7D32).copy(alpha = 0.55f)
                                        else -> Color.White.copy(alpha = 0.14f)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(bgCol)
                                            .border(1.2.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
                                            .clickable(enabled = selectedChoice == null) { selectedChoice = option }
                                            .padding(16.dp)
                                    ) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(option, color = Color.White, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                                            if (selectedChoice != null && isCorrect) {
                                                Text("¡Correcto!", color = Color(0xFF81C784), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                            } else if (isSelected && !isCorrect) {
                                                Text("Nope", color = Color(0xFFEF9A9A), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 5: Tu artista #1
                        5 -> {
                            val topArtist = summary.artists.firstOrNull()
                            ChapterBadge(Icons.Rounded.Person, "TU ARTISTA #1", glowA)
                            if (topArtist == null) {
                                EmptyReplayNotice()
                            } else {
                                val avatarUrl = artistAvatars[topArtist.name.lowercase(Locale.ROOT)] ?: topArtist.track.thumbnailUrl
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                                    ArtistProfileCircle(
                                        avatarUrl = avatarUrl,
                                        fallbackVideoId = topArtist.track.videoId,
                                        name = topArtist.name,
                                        size = 156.dp,
                                        ringBrush = Brush.sweepGradient(listOf(glowA, Color.White, glowB, glowA)),
                                        modifier = Modifier.clickable { onOpenArtistProfile(topArtist.name) }
                                    )
                                    Text(topArtist.name, color = Color.White, style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold), textAlign = TextAlign.Center)
                                    Text(
                                        text = "${topArtist.count} reproducciones · ${topArtist.sharePercent}% de tu año",
                                        color = Color.White.copy(alpha = 0.86f),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(Color.White.copy(alpha = 0.16f))
                                            .clickable { onOpenArtistProfile(topArtist.name) }
                                            .padding(14.dp)
                                    ) {
                                        Icon(Icons.Rounded.Person, null, tint = Color.White)
                                        Text("Ver perfil de ${topArtist.name}", color = Color.White, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }

                        // 6: Top 10 Artistas
                        6 -> {
                            ChapterBadge(Icons.Rounded.Star, "TOP 10 ARTISTAS", glowA)
                            if (summary.top10Artists.isEmpty()) {
                                EmptyReplayNotice()
                            } else {
                                summary.top10Artists.forEachIndexed { idx, rank ->
                                    val avatarUrl = artistAvatars[rank.name.lowercase(Locale.ROOT)] ?: rank.track.thumbnailUrl
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(Color.White.copy(alpha = if (idx == 0) 0.22f else 0.12f))
                                            .clickable { onOpenArtistProfile(rank.name) }
                                            .padding(10.dp)
                                    ) {
                                        RankNumberBadge(rank = idx + 1, accent = glowA)
                                        Spacer(Modifier.width(10.dp))
                                        ArtistProfileCircle(avatarUrl, rank.track.videoId, rank.name, 48.dp, Brush.linearGradient(listOf(glowA, glowB)))
                                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                            Text(rank.name, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                            val timeLabel = if (rank.listeningSeconds >= 60) " · ${rank.listeningSeconds / 60}m" else ""
                                            Text("${rank.count} plays (${rank.sharePercent}%)$timeLabel", color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.bodySmall)
                                        }
                                        IconButton(onClick = { playTrack(rank) }) {
                                            Icon(Icons.Rounded.PlayArrow, "Escuchar a ${rank.name}", tint = Color.White)
                                        }
                                    }
                                }
                            }
                        }

                        // 7: Tu himno #1 + primera canción
                        7 -> {
                            val topSong = summary.songs.firstOrNull()
                            ChapterBadge(Icons.Rounded.LocalFireDepartment, "TU HIMNO #1", glowA)
                            if (topSong == null) {
                                EmptyReplayNotice()
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                                    RemoteCoverImage(
                                        url = topSong.track.thumbnailUrl,
                                        highResVideoId = topSong.track.videoId,
                                        size = 172.dp,
                                        radius = 28.dp,
                                        contentDescription = topSong.name,
                                        modifier = Modifier
                                            .border(2.dp, Brush.linearGradient(listOf(glowA, glowB)), RoundedCornerShape(28.dp))
                                            .clickable { playTrack(topSong) }
                                    )
                                    Text(topSong.name, color = Color.White, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold), textAlign = TextAlign.Center, maxLines = 2)
                                    Text(topSong.subtitle, color = Color.White.copy(alpha = 0.84f), style = MaterialTheme.typography.titleMedium)
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Brush.horizontalGradient(listOf(glowA, glowB)))
                                            .clickable { playTrack(topSong) }
                                            .padding(horizontal = 20.dp, vertical = 10.dp)
                                    ) {
                                        Text("${topSong.count} plays · Reproducir", color = Color.White, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                    }
                                    summary.firstSong?.let { first ->
                                        InfoGlassCard("PRIMERA CANCIÓN DEL AÑO", "${first.name} — ${first.subtitle}")
                                    }
                                }
                            }
                        }

                        // 8: Top 10 Canciones
                        8 -> {
                            ChapterBadge(Icons.Rounded.Equalizer, "TOP 10 CANCIONES", glowA)
                            if (summary.top10Songs.isEmpty()) {
                                EmptyReplayNotice()
                            } else {
                                summary.top10Songs.forEachIndexed { idx, rank ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(Color.White.copy(alpha = if (idx == 0) 0.22f else 0.12f))
                                            .clickable { playTrack(rank) }
                                            .padding(10.dp)
                                    ) {
                                        RankNumberBadge(rank = idx + 1, accent = glowA)
                                        Spacer(Modifier.width(10.dp))
                                        RemoteCoverImage(
                                            url = rank.track.thumbnailUrl,
                                            size = 48.dp,
                                            radius = 12.dp,
                                            highResVideoId = rank.track.videoId,
                                            trackTitle = rank.name,
                                            artistName = rank.subtitle,
                                            contentDescription = rank.name
                                        )
                                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                            Text(rank.name, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            Text("${rank.subtitle} · ${rank.count} plays", color = Color.White.copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Icon(Icons.Rounded.PlayArrow, "Reproducir ${rank.name}", tint = Color.White)
                                    }
                                }
                            }
                        }

                        // 9: Top 5 Géneros
                        9 -> {
                            ChapterBadge(Icons.Rounded.AutoAwesome, "TOP 5 GÉNEROS", glowA)
                            if (summary.genres.isEmpty()) {
                                EmptyReplayNotice()
                            } else {
                                GenreDistributionRing(genres = summary.genres, colors = listOf(glowA, glowB, Color(0xFFFFD54F), Color(0xFF69F0AE), Color(0xFFB388FF)))
                                summary.genres.forEachIndexed { idx, rank ->
                                    val ratio = (rank.sharePercent / 100f).coerceIn(0.08f, 1f)
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(Color.White.copy(alpha = 0.13f))
                                            .clickable { playTrack(rank) }
                                            .padding(12.dp)
                                    ) {
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            RankNumberBadge(rank = idx + 1, accent = glowA)
                                            Spacer(Modifier.width(10.dp))
                                            Text(rank.name, color = Color.White, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                                            Text("${rank.sharePercent}% · ${rank.count}", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelLarge)
                                        }
                                        Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f))) {
                                            Box(Modifier.fillMaxWidth(ratio).height(8.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(glowA, glowB))))
                                        }
                                    }
                                }
                            }
                        }

                        // 10: Top 10 Álbumes reales
                        10 -> {
                            ChapterBadge(Icons.Rounded.Album, "TOP 10 ÁLBUMES REALES", glowA)
                            if (effectiveAlbums.isEmpty()) {
                                EmptyReplayNotice("Aún no se pudieron verificar álbumes oficiales para tus canciones. Reproduce más temas y VIBEATS los identificará desde metadatos reales.")
                            } else {
                                Text("Solo álbumes verificados de canciones que realmente escuchaste.", color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.bodySmall)
                                effectiveAlbums.forEachIndexed { idx, rank ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(Color.White.copy(alpha = if (idx == 0) 0.22f else 0.12f))
                                            .clickable { playTrack(rank) }
                                            .padding(10.dp)
                                    ) {
                                        RankNumberBadge(rank = idx + 1, accent = glowA)
                                        Spacer(Modifier.width(10.dp))
                                        RemoteCoverImage(
                                            url = rank.track.thumbnailUrl,
                                            size = 52.dp,
                                            radius = 12.dp,
                                            highResVideoId = rank.track.videoId,
                                            trackTitle = rank.name,
                                            artistName = rank.subtitle,
                                            contentDescription = rank.name
                                        )
                                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                            Text(rank.name, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            val mins = if (rank.listeningSeconds >= 60) " · ${rank.listeningSeconds / 60} min" else ""
                                            Text("${rank.subtitle} · ${rank.count} plays$mins", color = Color.White.copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Icon(Icons.Rounded.PlayArrow, "Escuchar ${rank.name}", tint = Color.White)
                                    }
                                }
                            }
                        }

                        // 11: Obsesiones y evolución
                        11 -> {
                            ChapterBadge(Icons.Rounded.TrendingUp, "OBSESIONES Y EVOLUCIÓN", glowA)
                            val obsession = summary.records?.mostRepeatedSong
                            if (obsession != null) {
                                InfoGlassCard(
                                    title = "Tu mayor obsesión",
                                    body = "${obsession.name} de ${obsession.subtitle}: la repetiste ${obsession.count} veces este año."
                                )
                            } else {
                                EmptyReplayNotice("Aún no registras repeticiones suficientes.")
                            }
                            summary.evolution?.let { evo ->
                                InfoGlassCard(
                                    title = "${evo.earlyLabel} → ${evo.lateLabel}",
                                    body = evo.summary
                                )
                            } ?: InfoGlassCard(
                                title = "Evolución musical",
                                body = "Necesitamos escuchas en al menos 2 meses distintos para comparar cómo cambió tu gusto."
                            )
                        }

                        // 12: Descubrimientos y récords
                        12 -> {
                            ChapterBadge(Icons.Rounded.Explore, "DESCUBRIMIENTOS Y RÉCORDS", glowA)
                            val rec = summary.records
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                ReplayStatCard("${rec?.longestStreakDays ?: 0}", "Racha (días)", glowA, Modifier.weight(1f))
                                ReplayStatCard("${rec?.maxUniqueArtistsInMonth ?: 0}", "Artistas/mes", glowB, Modifier.weight(1f))
                            }
                            if (summary.newlyDiscoveredArtists.isNotEmpty()) {
                                InfoGlassCard(
                                    title = "Nuevos descubrimientos",
                                    body = summary.newlyDiscoveredArtists.joinToString(" · ") { it.name }
                                )
                            }
                            if (summary.returningArtists.isNotEmpty()) {
                                InfoGlassCard(
                                    title = "Artistas que regresaron",
                                    body = summary.returningArtists.joinToString(" · ") { it.name }
                                )
                            }
                            if (rec?.peakDayLabel != null) {
                                InfoGlassCard(
                                    title = "Récord personal",
                                    body = "El ${rec.peakDayLabel} alcanzaste ${rec.peakDayPlays} reproducciones en un solo día."
                                )
                            }
                        }

                        // 13: Compartir Tarjetas PNG VibeMint 2.0
                        else -> {
                            ChapterBadge(Icons.Rounded.Share, "TARJETAS COMPARTIBLES", glowA)
                            Text("Exporta tu VibeMint en alta resolución (1080×1920).", color = Color.White.copy(alpha = 0.86f), style = MaterialTheme.typography.bodyMedium)
                            VibeMintCardType.entries.forEach { cardType ->
                                val isLoading = sharingType == cardType
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(20.dp))
                                        .clickable(enabled = sharingType == null) { shareCard(cardType) }
                                        .padding(horizontal = 18.dp, vertical = 14.dp)
                                ) {
                                    Text(cardType.label, color = Color.White, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                                    if (isLoading) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Rounded.Share, "Compartir ${cardType.label}", tint = glowA, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.18f))
                                        .clickable { scene = 0 }
                                        .padding(horizontal = 20.dp)
                                ) {
                                    Icon(Icons.Rounded.Replay, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Text("Ver de nuevo", color = Color.White, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF2979FF), Color(0xFF9333EA), Color(0xFFFF1EB8))
                                        )
                                    )
                                    .clickable { onOpenVibeMint3() }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                    .testTag("vibemint3_launch_card_end")
                            ) {
                                Text(
                                    text = "Abrir vibeMINT 3 · Test Musical Interactivo",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(Icons.Rounded.PlayArrow, "Abrir vibeMINT 3", tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }

            // Discrete Bottom Navigation Row (48dp touch targets)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = { if (scene > 0) scene-- }, enabled = scene > 0) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Anterior", tint = if (scene > 0) Color.White else Color.White.copy(alpha = 0.25f))
                }
                Text(
                    text = "Desliza o mantén pulsado para pausar",
                    color = Color.White.copy(alpha = 0.65f),
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { if (scene < sceneCount - 1) scene++ }, enabled = scene < sceneCount - 1) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Siguiente", tint = if (scene < sceneCount - 1) Color.White else Color.White.copy(alpha = 0.25f))
                }
            }
        }
    }
}

@Composable
private fun ReplayAnimatedOrbs(glowA: Color, glowB: Color) {
    val bgMotion = rememberInfiniteTransition(label = "replayOrbs")
    val orbit by bgMotion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), AnimRepeatMode.Reverse),
        label = "orbit"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val rA = (size.width * 0.72f).coerceAtLeast(1f)
        val rB = (size.width * 0.78f).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowA.copy(alpha = 0.42f), Color.Transparent),
                center = Offset(size.width * (0.22f + orbit * 0.52f), size.height * (0.18f + orbit * 0.14f)),
                radius = rA
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowB.copy(alpha = 0.36f), Color.Transparent),
                center = Offset(size.width * (0.80f - orbit * 0.46f), size.height * (0.76f - orbit * 0.14f)),
                radius = rB
            )
        )
    }
}

@Composable
private fun ReplayStoryProgressBars(
    sceneCount: Int,
    currentScene: Int,
    progressProvider: () -> Float,
    onSelectScene: (Int) -> Unit
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        for (index in 0 until sceneCount) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(3.5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.24f))
                    .clickable { onSelectScene(index) }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val fillFraction = when {
                        index < currentScene -> 1f
                        index == currentScene -> progressProvider().coerceIn(0f, 1f)
                        else -> 0f
                    }
                    if (fillFraction > 0f && size.width > 0f) {
                        drawRoundRect(
                            color = Color.White,
                            size = Size(size.width * fillFraction, size.height),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChapterBadge(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, accent: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.45f), CircleShape)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Icon(icon, null, tint = accent, modifier = Modifier.size(16.dp))
        Text(label, color = Color.White, style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold))
    }
}

@Composable
private fun InfoGlassCard(title: String, body: String) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.Black.copy(alpha = 0.26f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(22.dp))
            .padding(16.dp)
    ) {
        Text(title.uppercase(Locale.ROOT), color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp, fontWeight = FontWeight.Bold))
        Text(body, color = Color.White, style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp))
    }
}

@Composable
private fun MonthlyActivityChart(stats: List<MonthlyReplayStat>, glowA: Color, glowB: Color) {
    val maxVal = stats.maxOfOrNull { it.plays }?.coerceAtLeast(1) ?: 1
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.Black.copy(alpha = 0.26f))
            .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(22.dp))
            .padding(14.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
            val gap = 6.dp.toPx()
            val barW = ((size.width - gap * 11) / 12f).coerceAtLeast(4f)
            stats.forEachIndexed { idx, st ->
                val frac = (st.plays.toFloat() / maxVal.toFloat()).coerceIn(0.06f, 1f)
                val barH = if (st.plays == 0) 6.dp.toPx() else size.height * frac
                val x = idx * (barW + gap)
                drawRoundRect(
                    brush = if (st.plays > 0) Brush.verticalGradient(listOf(glowA, glowB)) else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.10f))),
                    topLeft = Offset(x, size.height - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            stats.forEach { st ->
                Text(st.label.take(1), color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun GenreDistributionRing(genres: List<ReplayRank>, colors: List<Color>) {
    val total = genres.sumOf { it.count }.coerceAtLeast(1).toFloat()
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Canvas(modifier = Modifier.size(164.dp)) {
            var start = -90f
            val stroke = Stroke(width = 22.dp.toPx(), cap = StrokeCap.Round)
            genres.forEachIndexed { idx, g ->
                val sweep = (g.count.toFloat() / total) * 360f
                drawArc(
                    color = colors.getOrElse(idx) { Color.White },
                    startAngle = start,
                    sweepAngle = (sweep - 6f).coerceAtLeast(4f),
                    useCenter = false,
                    style = stroke
                )
                start += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(genres.firstOrNull()?.name ?: "", color = Color.White, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), maxLines = 1)
            Text("${genres.firstOrNull()?.sharePercent ?: 0}%", color = Color.White.copy(alpha = 0.80f), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun ReplayStatCard(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.Black.copy(alpha = 0.24f))
            .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
        Text(value, color = Color.White, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold), maxLines = 1)
        Text(label, color = Color.White.copy(alpha = 0.76f), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun RankNumberBadge(rank: Int, accent: Color) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.34f))
            .border(1.dp, Color.White.copy(alpha = 0.32f), CircleShape)
    ) {
        Text("$rank", color = Color.White, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold))
    }
}

@Composable
private fun ArtistProfileCircle(
    avatarUrl: String?,
    fallbackVideoId: String?,
    name: String,
    size: Dp,
    ringBrush: Brush,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(2.5.dp, ringBrush, CircleShape)
            .padding(3.dp)
    ) {
        RemoteCoverImage(
            url = avatarUrl,
            highResVideoId = fallbackVideoId,
            size = size - 6.dp,
            radius = size / 2,
            contentDescription = "Perfil de $name"
        )
    }
}

@Composable
private fun EmptyReplayNotice(
    message: String = "Todavía no hay datos suficientes para este apartado."
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.12f))
            .padding(24.dp)
    ) {
        Text(message, color = Color.White, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    }
}
