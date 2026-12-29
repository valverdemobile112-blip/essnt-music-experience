package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.data.MusicMetadataApi
import com.example.data.ReplayRank
import com.example.data.ReplayStats
import com.example.data.VibeMintCalendar
import com.example.data.YouTubeTrack
import com.example.ui.components.EssntLogo
import com.example.ui.components.RemoteCoverImage
import com.example.ui.theme.OnArt
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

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
    // 1: Identidad Sonora
    ReplayThemeColors(Color(0xFF7C1C38), Color(0xFFB43D18), Color(0xFF0F080E), Color(0xFFFF6D3B), Color(0xFFE91E63)),
    // 2: Artista #1 Spotlight
    ReplayThemeColors(Color(0xFF0B3F66), Color(0xFF0E6872), Color(0xFF061019), Color(0xFF00E5FF), Color(0xFF2979FF)),
    // 3: Top 5 Artistas
    ReplayThemeColors(Color(0xFF33146E), Color(0xFF6B1E9C), Color(0xFF090616), Color(0xFFD500F9), Color(0xFF651FFF)),
    // 4: Himno #1
    ReplayThemeColors(Color(0xFF82192E), Color(0xFFB24916), Color(0xFF10070B), Color(0xFFFFB300), Color(0xFFFF2E63)),
    // 5: Top 5 Canciones
    ReplayThemeColors(Color(0xFF0B4F4A), Color(0xFF15387D), Color(0xFF070C18), Color(0xFF1DE9B6), Color(0xFF448AFF)),
    // 6: Top 5 Géneros
    ReplayThemeColors(Color(0xFF831157), Color(0xFF421D82), Color(0xFF0D0716), Color(0xFFFF4081), Color(0xFFFF9100)),
    // 7: Top 5 Álbumes
    ReplayThemeColors(Color(0xFF102A68), Color(0xFF135C52), Color(0xFF070D16), Color(0xFF40C4FF), Color(0xFF69F0AE)),
    // 8: Tarjeta Resumen
    ReplayThemeColors(Color(0xFF2E1259), Color(0xFF7D164E), Color(0xFF080710), Color(0xFFFF4D8D), Color(0xFF00E5FF))
)

private val SceneDurationsMs = listOf(5800, 6800, 8000, 6200, 6800, 6000, 6800, 6400, 6200, 9500)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReplayScreen(
    state: EssntUiState,
    onClose: () -> Unit,
    onPlayYouTube: (List<YouTubeTrack>, Int) -> Unit,
    onOpenArtistProfile: (String) -> Unit = {}
) {
    BackHandler { onClose() }
    val context = LocalContext.current
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            nowMs = System.currentTimeMillis()
        }
    }
    val countdown = remember(nowMs) { VibeMintCalendar.currentState(nowMs) }
    val year = countdown.year
    val summary = remember(state.replayPlays, year) { ReplayStats.summarize(state.replayPlays, year) }
    var scene by remember { mutableIntStateOf(0) }
    var isHolding by remember { mutableStateOf(false) }

    val titles = listOf(
        "Tu año en música",
        "Lo que te define",
        "Trivia: ¿Tu artista #1?",
        "Tu artista #1",
        "Top 5 artistas",
        "Tu himno #1",
        "Top 5 canciones",
        "Top 5 géneros",
        "Top 5 álbumes",
        "Tu resumen VibeMint"
    )
    val sceneCount = titles.size

    // Fetch real singer profile photos for Top 5 Artists
    val artistAvatars = remember { mutableStateMapOf<String, String>() }
    LaunchedEffect(summary.artists) {
        val names = summary.artists.map { it.name }.distinct()
        if (names.isEmpty()) return@LaunchedEffect
        coroutineScope {
            names.map { name ->
                async {
                    val avatar = runCatching {
                        MusicMetadataApi.resolveArtistPortraitLight(name)
                            ?: MusicMetadataApi.resolveArtistAvatar(name)
                    }.getOrNull()
                    if (!avatar.isNullOrBlank()) {
                        artistAvatars[name.lowercase()] = avatar
                    }
                }
            }.awaitAll()
        }
    }

    // Dynamically enrich real studio albums & covers if summary.albums is incomplete
    val resolvedAlbumsMap = remember { mutableStateMapOf<String, Pair<String, String?>>() }
    LaunchedEffect(state.replayPlays, summary.albums) {
        val candidates = state.replayPlays
            .filter { ReplayStats.entryYear(it) == year || state.replayPlays.size < 8 }
            .sortedByDescending { it.count }
            .take(15)
        if (candidates.isEmpty()) return@LaunchedEffect
        coroutineScope {
            candidates.map { play ->
                async {
                    if (resolvedAlbumsMap.containsKey(play.track.videoId)) return@async
                    val info = runCatching {
                        MusicMetadataApi.resolveAlbumInfo(play.track.title, play.track.channelTitle)
                    }.getOrNull()
                    if (info != null) {
                        resolvedAlbumsMap[play.track.videoId] = info
                    }
                }
            }.awaitAll()
        }
    }
    val effectiveAlbums = remember(summary.albums, resolvedAlbumsMap.toMap(), state.replayPlays) {
        if (summary.albums.size >= 5) {
            summary.albums.map { rank ->
                val info = resolvedAlbumsMap[rank.track.videoId]
                if (info?.second != null) {
                    rank.copy(track = rank.track.copy(thumbnailUrl = info.second))
                } else rank
            }
        } else {
            val grouped = mutableMapOf<String, MutableList<Pair<com.example.data.ReplayPlay, String?>>>()
            state.replayPlays
                .filter { ReplayStats.entryYear(it) == year || state.replayPlays.size < 8 }
                .forEach { play ->
                    val resolved = resolvedAlbumsMap[play.track.videoId]
                    val albumTitle = play.albumName?.takeIf { it.isNotBlank() } ?: resolved?.first ?: return@forEach
                    grouped.getOrPut(albumTitle.lowercase()) { mutableListOf() }.add(play to resolved?.second)
                }
            val built = grouped.values.map { list ->
                val lead = list.maxByOrNull { it.first.count }!!
                val resolved = resolvedAlbumsMap[lead.first.track.videoId]
                val name = lead.first.albumName?.takeIf { it.isNotBlank() } ?: resolved?.first ?: lead.first.track.title
                val totalPlays = list.sumOf { it.first.count }
                val cover = lead.second ?: lead.first.track.thumbnailUrl
                ReplayRank(
                    name = name,
                    subtitle = ReplayStats.primaryArtistName(lead.first.track.title, lead.first.track.channelTitle),
                    count = totalPlays,
                    track = lead.first.track.copy(thumbnailUrl = cover)
                )
            }.sortedWith(compareByDescending<ReplayRank> { it.count }.thenBy { it.name }).take(5)
            if (built.isNotEmpty()) built else summary.albums
        }
    }

    // Story auto-advance timer (pauses while finger is held down, stops on final summary card)
    val storyProgress = remember(scene) { Animatable(0f) }
    LaunchedEffect(scene, isHolding) {
        if (scene >= titles.lastIndex) {
            storyProgress.snapTo(1f)
            return@LaunchedEffect
        }
        val totalMs = SceneDurationsMs.getOrElse(scene) { 6400 }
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
    val bgTop by animateColorAsState(palette.top, tween(700), label = "replayTop")
    val bgMid by animateColorAsState(palette.mid, tween(700), label = "replayMid")
    val bgBottom by animateColorAsState(palette.bottom, tween(700), label = "replayBot")
    val glowA by animateColorAsState(palette.glowA, tween(700), label = "replayGlowA")
    val glowB by animateColorAsState(palette.glowB, tween(700), label = "replayGlowB")

    val bgMotion = rememberInfiniteTransition(label = "replayOrbs")
    val orbit by bgMotion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), AnimRepeatMode.Reverse),
        label = "orbit"
    )

    fun playTrack(rank: ReplayRank) {
        onPlayYouTube(listOf(rank.track), 0)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, bgMid, bgBottom)))
            .pointerInput(sceneCount) {
                detectTapGestures(
                    onPress = {
                        isHolding = true
                        tryAwaitRelease()
                        isHolding = false
                    },
                    onTap = { offset ->
                        if (offset.x < size.width * 0.30f) {
                            if (scene > 0) scene--
                        } else {
                            if (scene < sceneCount - 1) scene++
                        }
                    }
                )
            }
            .testTag("replay_stories_screen")
    ) {
        // Animated vibrant atmospheric gradient orbs
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowA.copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(size.width * (0.22f + orbit * 0.52f), size.height * (0.18f + orbit * 0.14f)),
                    radius = size.width * 0.72f
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowB.copy(alpha = 0.36f), Color.Transparent),
                    center = Offset(size.width * (0.80f - orbit * 0.46f), size.height * (0.76f - orbit * 0.14f)),
                    radius = size.width * 0.78f
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Animated Story Progress Bars (top)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                titles.forEachIndexed { index, _ ->
                    val fillFraction = when {
                        index < scene -> 1f
                        index == scene -> storyProgress.value
                        else -> 0f
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.24f))
                            .clickable { scene = index }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fillFraction.coerceIn(0f, 1f))
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                    }
                }
            }

            // Story Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EssntLogo(size = 26.dp, color = OnArt.fg)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp)
                ) {
                    Text(
                        text = "VIBEMINT $year",
                        color = OnArt.fg,
                        style = MaterialTheme.typography.labelLarge.copy(
                            letterSpacing = 1.8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = if (isHolding) "Pausado" else titles[scene],
                        color = Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = {
                    val shareText = buildString {
                        append("Mi VIBEATS VibeMint $year · ${summary.personality.archetype}\n")
                        append("${summary.total} reproducciones · ${summary.estimatedMinutes} min de música\n\n")
                        summary.artists.firstOrNull()?.let { append("Artista #1: ${it.name}\n") }
                        summary.songs.firstOrNull()?.let { append("Canción #1: ${it.name} (${it.subtitle})\n") }
                        summary.genres.firstOrNull()?.let { append("Género #1: ${it.name}\n") }
                    }
                    runCatching {
                        context.startActivity(
                            Intent.createChooser(
                                Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                },
                                "Compartir VibeMint"
                            )
                        )
                    }
                }) {
                    Icon(Icons.Rounded.Share, "Compartir VibeMint", tint = OnArt.fg)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, "Cerrar VibeMint", tint = OnArt.fg)
                }
            }

            // Auto-Playing Story Content
            AnimatedContent(
                targetState = scene,
                transitionSpec = {
                    (fadeIn(tween(340)) + slideInHorizontally(tween(340)) { it / 12 }) togetherWith
                        (fadeOut(tween(240)) + slideOutHorizontally(tween(240)) { -it / 12 })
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
                        .padding(vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (current) {
                        0 -> {
                            Spacer(Modifier.height(10.dp))
                            EssntLogo(size = 86.dp, pearlescent = true)
                            // Live VibeMint availability window countdown (Dec 1 -> Jan 1)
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
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.0.sp
                                        )
                                    )
                                    Text(
                                        text = countdown.subtitle,
                                        color = Color.White.copy(alpha = 0.88f),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Brush.horizontalGradient(listOf(glowA.copy(alpha = 0.35f), glowB.copy(alpha = 0.35f))))
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = countdown.primaryLabel,
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (countdown.daysRemaining >= 1L) "restantes" else "restantes",
                                        color = Color.White.copy(alpha = 0.78f),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                            Text(
                                text = "VibeMint\n$year.",
                                color = OnArt.fg,
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 48.sp
                                )
                            )
                            Text(
                                text = summary.personality.headline,
                                color = Color.White.copy(alpha = 0.88f),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ReplayStatCard(
                                    value = "${summary.total}",
                                    label = "Reproducciones",
                                    accent = glowA,
                                    modifier = Modifier.weight(1f)
                                )
                                ReplayStatCard(
                                    value = "${summary.unique}",
                                    label = "Temas únicos",
                                    accent = glowB,
                                    modifier = Modifier.weight(1f)
                                )
                                ReplayStatCard(
                                    value = "${summary.estimatedMinutes}",
                                    label = "Minutos est.",
                                    accent = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (summary.total == 0) {
                                Text(
                                    text = "Aún no hay escuchas registradas en VIBEATS este año. Reproduce música y vuelve para desbloquear tu historia.",
                                    color = Color.White.copy(alpha = 0.84f),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            } else {
                                Text(
                                    text = "Se actualiza cada día del 1 de diciembre al 1 de enero. Mantén pulsado para pausar o toca cualquier artista o canción.",
                                    color = Color.White.copy(alpha = 0.72f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        1 -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Text("TU IDENTIDAD MUSICAL", color = Color.White, style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold))
                            }
                            Text(
                                text = summary.personality.archetype,
                                color = OnArt.fg,
                                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Text(
                                text = summary.personality.description,
                                color = Color.White.copy(alpha = 0.88f),
                                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp)
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                summary.personality.traits.forEach { trait ->
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(glowA.copy(alpha = 0.42f), glowB.copy(alpha = 0.38f))
                                                )
                                            )
                                            .border(1.dp, Color.White.copy(alpha = 0.32f), CircleShape)
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Text(trait, color = Color.White, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                            summary.genres.firstOrNull()?.let { topGenre ->
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(24.dp))
                                        .padding(18.dp)
                                ) {
                                    Text("TU SELLO SONORO", color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp))
                                    Text(
                                        text = "${topGenre.name} marcó tu ritmo favorito este año.",
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }

                        2 -> {
                            val correctArtist = summary.artists.firstOrNull()?.name ?: "Bad Bunny"
                            val decoys = listOf("Bad Bunny", "Quevedo", "Feid", "Karol G", "Rosalía", "Taylor Swift", "Drake", "Anuel AA")
                                .filter { it.lowercase() != correctArtist.lowercase() }
                                .shuffled()
                                .take(4)
                            val options = remember(correctArtist) { (decoys + correctArtist).shuffled() }
                            var selectedChoice by remember(correctArtist) { mutableStateOf<String?>(null) }

                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.16f))
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Rounded.Star, null, tint = Color(0xFFFFD54F), modifier = Modifier.size(16.dp))
                                    Text("TRIVIA VIBEMINT", color = Color.White, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                }
                                Text(
                                    text = "¿Quién fue el cantante que más escuchaste este año?",
                                    color = OnArt.fg,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "Toca tu respuesta. Verde = Correcto, Rojo = Incorrecto.",
                                    color = Color.White.copy(alpha = 0.78f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Spacer(Modifier.height(4.dp))
                                options.forEach { option ->
                                    val isSelected = selectedChoice == option
                                    val isCorrect = option.equals(correctArtist, ignoreCase = true)
                                    val bgCol = when {
                                        isSelected && isCorrect -> Color(0xFF2E7D32).copy(alpha = 0.88f)
                                        isSelected && !isCorrect -> Color(0xFFC62828).copy(alpha = 0.88f)
                                        selectedChoice != null && isCorrect -> Color(0xFF2E7D32).copy(alpha = 0.55f)
                                        else -> Color.White.copy(alpha = 0.14f)
                                    }
                                    val borderCol = when {
                                        isSelected && isCorrect -> Color(0xFF81C784)
                                        isSelected && !isCorrect -> Color(0xFFEF9A9A)
                                        else -> Color.White.copy(alpha = 0.24f)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(bgCol)
                                            .border(1.2.dp, borderCol, RoundedCornerShape(18.dp))
                                            .clickable(enabled = selectedChoice == null) {
                                                selectedChoice = option
                                            }
                                            .padding(16.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = option,
                                                color = Color.White,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                            if (selectedChoice != null) {
                                                if (isCorrect) {
                                                    Text("¡Correcto! 🎉", color = Color(0xFF81C784), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                                } else if (isSelected) {
                                                    Text("Incorrecto ❌", color = Color(0xFFEF9A9A), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        3 -> {
                            val topArtist = summary.artists.firstOrNull()
                            Text("TU ARTISTA #1", color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp))
                            if (topArtist == null) {
                                EmptyReplayNotice()
                            } else {
                                val avatarUrl = artistAvatars[topArtist.name.lowercase()] ?: topArtist.track.thumbnailUrl
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp)
                                ) {
                                    ArtistProfileCircle(
                                        avatarUrl = avatarUrl,
                                        fallbackVideoId = topArtist.track.videoId,
                                        name = topArtist.name,
                                        size = 152.dp,
                                        ringBrush = Brush.sweepGradient(listOf(glowA, Color.White, glowB, glowA)),
                                        modifier = Modifier.clickable { onOpenArtistProfile(topArtist.name) }
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.18f))
                                            .padding(horizontal = 12.dp, vertical = 5.dp)
                                    ) {
                                        Icon(Icons.Rounded.Star, null, tint = Color(0xFFFFD54F), modifier = Modifier.size(16.dp))
                                        Text("NÚMERO UNO", color = Color.White, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                    }
                                    Text(
                                        text = topArtist.name,
                                        color = Color.White,
                                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                        textAlign = TextAlign.Center
                                    )
                                    val sharePct = ((topArtist.count.toFloat() / summary.total.coerceAtLeast(1)) * 100f).toInt().coerceIn(1, 100)
                                    Text(
                                        text = "${topArtist.count} reproducciones · $sharePct% de tus escuchas",
                                        color = Color.White.copy(alpha = 0.86f),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(Color.White.copy(alpha = 0.15f))
                                            .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(22.dp))
                                            .clickable { onOpenArtistProfile(topArtist.name) }
                                            .padding(14.dp)
                                    ) {
                                        Icon(Icons.Rounded.Person, null, tint = Color.White)
                                        Text("Ver perfil y discografía de ${topArtist.name}", color = Color.White, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        4 -> {
                            Text("TOP 5 ARTISTAS", color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp))
                            Text("1 artista por puesto con su perfil real.", color = Color.White.copy(alpha = 0.80f), style = MaterialTheme.typography.bodySmall)
                            if (summary.artists.isEmpty()) {
                                EmptyReplayNotice()
                            } else {
                                summary.artists.forEachIndexed { idx, rank ->
                                    val avatarUrl = artistAvatars[rank.name.lowercase()] ?: rank.track.thumbnailUrl
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(
                                                        Color.White.copy(alpha = if (idx == 0) 0.24f else 0.14f),
                                                        Color.White.copy(alpha = 0.08f)
                                                    )
                                                )
                                            )
                                            .border(1.dp, Color.White.copy(alpha = if (idx == 0) 0.36f else 0.18f), RoundedCornerShape(22.dp))
                                            .clickable { onOpenArtistProfile(rank.name) }
                                            .padding(12.dp)
                                    ) {
                                        RankNumberBadge(rank = idx + 1, accent = glowA)
                                        Spacer(Modifier.width(10.dp))
                                        ArtistProfileCircle(
                                            avatarUrl = avatarUrl,
                                            fallbackVideoId = rank.track.videoId,
                                            name = rank.name,
                                            size = 56.dp,
                                            ringBrush = Brush.linearGradient(listOf(glowA, glowB))
                                        )
                                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                            Text(
                                                text = rank.name,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                text = "${rank.count} reproducciones · Perfil",
                                                color = Color.White.copy(alpha = 0.78f),
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        IconButton(onClick = { playTrack(rank) }) {
                                            Icon(Icons.Rounded.PlayArrow, "Escuchar a ${rank.name}", tint = Color.White)
                                        }
                                    }
                                }
                            }
                        }

                        5 -> {
                            val topSong = summary.songs.firstOrNull()
                            Text("TU HIMNO #1", color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp))
                            if (topSong == null) {
                                EmptyReplayNotice()
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp)
                                ) {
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
                                    Text(
                                        text = topSong.name,
                                        color = Color.White,
                                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = topSong.subtitle.ifBlank { ReplayStats.primaryArtistName(topSong.track.title, topSong.track.channelTitle) },
                                        color = Color.White.copy(alpha = 0.84f),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Brush.horizontalGradient(listOf(glowA, glowB)))
                                            .clickable { playTrack(topSong) }
                                            .padding(horizontal = 20.dp, vertical = 10.dp)
                                    ) {
                                        Text("${topSong.count} reproducciones · Reproducir", color = Color.White, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                        }

                        6 -> {
                            Text("TOP 5 CANCIONES", color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp))
                            Text("Cada posición muestra 1 canción individual.", color = Color.White.copy(alpha = 0.80f), style = MaterialTheme.typography.bodySmall)
                            if (summary.songs.isEmpty()) {
                                EmptyReplayNotice()
                            } else {
                                summary.songs.forEachIndexed { idx, rank ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(Color.White.copy(alpha = if (idx == 0) 0.22f else 0.13f))
                                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(22.dp))
                                            .clickable { playTrack(rank) }
                                            .padding(12.dp)
                                    ) {
                                        RankNumberBadge(rank = idx + 1, accent = glowA)
                                        Spacer(Modifier.width(10.dp))
                                        RemoteCoverImage(
                                            url = rank.track.thumbnailUrl,
                                            highResVideoId = rank.track.videoId,
                                            size = 54.dp,
                                            radius = 12.dp,
                                            contentDescription = rank.name
                                        )
                                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                            Text(
                                                text = rank.name,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                text = "${rank.subtitle.ifBlank { rank.track.channelTitle }} · ${rank.count} plays",
                                                color = Color.White.copy(alpha = 0.78f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        Icon(Icons.Rounded.PlayArrow, "Reproducir ${rank.name}", tint = Color.White)
                                    }
                                }
                            }
                        }

                        7 -> {
                            Text("TOP 5 GÉNEROS", color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp))
                            Text("1 género por puesto según tu historia.", color = Color.White.copy(alpha = 0.80f), style = MaterialTheme.typography.bodySmall)
                            if (summary.genres.isEmpty()) {
                                EmptyReplayNotice()
                            } else {
                                val maxGenreCount = summary.genres.maxOf { it.count }.coerceAtLeast(1)
                                summary.genres.forEachIndexed { idx, rank ->
                                    val ratio = (rank.count.toFloat() / maxGenreCount.toFloat()).coerceIn(0.15f, 1f)
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(Color.White.copy(alpha = if (idx == 0) 0.22f else 0.13f))
                                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(22.dp))
                                            .clickable { playTrack(rank) }
                                            .padding(14.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                            RankNumberBadge(rank = idx + 1, accent = glowA)
                                            Spacer(Modifier.width(12.dp))
                                            Text(
                                                text = rank.name,
                                                color = Color.White,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${rank.count} plays",
                                                color = Color.White.copy(alpha = 0.85f),
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.16f))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(ratio)
                                                    .height(8.dp)
                                                    .clip(CircleShape)
                                                    .background(Brush.horizontalGradient(listOf(glowA, glowB)))
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        8 -> {
                            Text("TOP 5 ÁLBUMES", color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp))
                            Text("Álbumes y discos reales más escuchados.", color = Color.White.copy(alpha = 0.80f), style = MaterialTheme.typography.bodySmall)
                            if (effectiveAlbums.isEmpty()) {
                                EmptyReplayNotice("Los álbumes reales se identifican automáticamente desde iTunes al reproducir cada canción.")
                            } else {
                                effectiveAlbums.forEachIndexed { idx, rank ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(Color.White.copy(alpha = 0.14f))
                                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(22.dp))
                                            .clickable { playTrack(rank) }
                                            .padding(12.dp)
                                    ) {
                                        RankNumberBadge(rank = idx + 1, accent = glowA)
                                        Spacer(Modifier.width(10.dp))
                                        RemoteCoverImage(
                                            url = rank.track.thumbnailUrl,
                                            highResVideoId = rank.track.videoId,
                                            size = 54.dp,
                                            radius = 12.dp,
                                            contentDescription = rank.name
                                        )
                                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                            Text(
                                                text = rank.name,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                text = "${rank.subtitle} · ${rank.count} plays",
                                                color = Color.White.copy(alpha = 0.78f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        Icon(Icons.Rounded.PlayArrow, "Escuchar ${rank.name}", tint = Color.White)
                                    }
                                }
                            }
                        }

                        else -> {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.20f),
                                                glowA.copy(alpha = 0.24f),
                                                glowB.copy(alpha = 0.20f)
                                            )
                                        )
                                    )
                                    .border(1.2.dp, Color.White.copy(alpha = 0.34f), RoundedCornerShape(28.dp))
                                    .padding(20.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        Text("VIBEMINT $year", color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.6.sp))
                                        Text(summary.personality.archetype, color = Color.White, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold))
                                    }
                                    Icon(Icons.Rounded.Equalizer, null, tint = Color.White, modifier = Modifier.size(30.dp))
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    ReplayStatCard("${summary.total}", "Plays", glowA, Modifier.weight(1f))
                                    ReplayStatCard("${summary.unique}", "Temas", glowB, Modifier.weight(1f))
                                    ReplayStatCard("${summary.estimatedMinutes}", "Minutos", Color.White, Modifier.weight(1f))
                                }

                                val topArtist = summary.artists.firstOrNull()
                                if (topArtist != null) {
                                    val avatar = artistAvatars[topArtist.name.lowercase()] ?: topArtist.track.thumbnailUrl
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(Color.Black.copy(alpha = 0.24f))
                                            .clickable { onOpenArtistProfile(topArtist.name) }
                                            .padding(12.dp)
                                    ) {
                                        ArtistProfileCircle(
                                            avatarUrl = avatar,
                                            fallbackVideoId = topArtist.track.videoId,
                                            name = topArtist.name,
                                            size = 48.dp,
                                            ringBrush = Brush.linearGradient(listOf(glowA, glowB))
                                        )
                                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                            Text("Artista #1", color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelSmall)
                                            Text(topArtist.name, color = Color.White, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }

                                listOf(
                                    "Canción #1" to summary.songs.firstOrNull()?.let { "${it.name} · ${it.subtitle}" },
                                    "Género #1" to summary.genres.firstOrNull()?.name,
                                    "Álbum #1" to effectiveAlbums.firstOrNull()?.name
                                ).forEach { (label, value) ->
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Color.Black.copy(alpha = 0.20f))
                                            .padding(horizontal = 14.dp, vertical = 11.dp)
                                    ) {
                                        Text(label, color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelMedium)
                                        Text(
                                            text = value ?: "Sin datos",
                                            color = Color.White,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(start = 12.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.18f))
                                        .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                                        .clickable { scene = 0 }
                                        .padding(horizontal = 20.dp)
                                ) {
                                    Icon(Icons.Rounded.Replay, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Text("Reproducir de nuevo", color = Color.White, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = "Reproducción automática · Toca izq/der para saltar o mantén pulsado para pausar",
                color = Color.White.copy(alpha = 0.66f),
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            )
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
        Text(
            text = value,
            color = Color.White,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
            maxLines = 1
        )
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.76f),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
        Text(
            text = "$rank",
            color = Color.White,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
        )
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
            .padding(vertical = 32.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.12f))
            .padding(24.dp)
    ) {
        Text(
            text = message,
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
    }
}
