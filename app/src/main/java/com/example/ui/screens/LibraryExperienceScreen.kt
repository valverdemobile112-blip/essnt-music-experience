package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import com.example.data.Catalog
import com.example.data.EssntUiState
import com.example.data.MusicMetadataApi
import com.example.data.ReplayRank
import com.example.data.ReplayStats
import com.example.data.YouTubeTrack
import com.example.ui.components.GlassIconButton
import com.example.ui.components.RemoteCoverImage
import com.example.ui.theme.OnArt
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/**
 * Rich gradient Tops & Listening Experience screen opened from Library carousel cards.
 * Intentionally separate from ReplayScreen — Replay only opens from its dedicated Replay button.
 */
@Composable
fun LibraryExperienceScreen(
    state: EssntUiState,
    initialSection: String = "todo",
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayYouTubeQueue: (List<YouTubeTrack>, Int, String) -> Unit = { _, _, _ -> },
    onOpenArtistProfile: (String) -> Unit = {},
    onOpenPlaylist: (String) -> Unit = {}
) {
    BackHandler { onBack() }

    val year = remember { ReplayStats.yearAt(System.currentTimeMillis()) }
    val summary = remember(state.replayPlays, year) { ReplayStats.summarize(state.replayPlays, year) }
    val resolvedAlbumsMap = remember { mutableStateMapOf<String, Pair<String, String?>>() }
    LaunchedEffect(state.replayPlays, summary.albums) {
        val candidates = state.replayPlays
            .filter { ReplayStats.entryYear(it) == year || state.replayPlays.size < 8 }
            .sortedByDescending { it.count }
            .take(18)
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
                if (info?.second != null) rank.copy(track = rank.track.copy(thumbnailUrl = info.second)) else rank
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
                ReplayRank(
                    name = name,
                    subtitle = ReplayStats.primaryArtistName(lead.first.track.title, lead.first.track.channelTitle),
                    count = list.sumOf { it.first.count },
                    track = lead.first.track.copy(thumbnailUrl = lead.second ?: lead.first.track.thumbnailUrl)
                )
            }.sortedWith(compareByDescending<ReplayRank> { it.count }.thenBy { it.name }).take(5)
            if (built.isNotEmpty()) built else summary.albums
        }
    }
    var activeFilter by remember(initialSection) { mutableStateOf(initialSection) }
    val filters = listOf(
        "todo" to "Todo",
        "artistas" to "Artistas",
        "canciones" to "Canciones",
        "albumes" to "Álbumes",
        "playlists" to "Playlists",
        "generos" to "Porcentajes"
    )

    val bgGradient = when (activeFilter) {
        "artistas" -> Brush.verticalGradient(listOf(Color(0xFF4A1942), Color(0xFF1A0B2E), Color(0xFF07070A)))
        "canciones" -> Brush.verticalGradient(listOf(Color(0xFF0F3460), Color(0xFF16213E), Color(0xFF07070A)))
        "albumes" -> Brush.verticalGradient(listOf(Color(0xFF3E2723), Color(0xFF1B1012), Color(0xFF07070A)))
        "playlists" -> Brush.verticalGradient(listOf(Color(0xFF0D3B2E), Color(0xFF0A1F1C), Color(0xFF07070A)))
        "generos" -> Brush.verticalGradient(listOf(Color(0xFF3B1F5C), Color(0xFF14112B), Color(0xFF07070A)))
        else -> Brush.verticalGradient(listOf(Color(0xFF1E1348), Color(0xFF0D1D3B), Color(0xFF07070A)))
    }

    val totalPlays = summary.total.coerceAtLeast(1)
    val likedTotal = state.liked.size + state.ytLiked.size + state.ytAccountLiked.size
    val allLocalCount = state.localTracks.size
    val allYtCount = (state.ytHistory.size + state.ytLiked.size + state.ytAccountLiked.size).coerceAtLeast(0)
    val totalLibraryCount = (allLocalCount + allYtCount).coerceAtLeast(1)

    val discoveryPct = ((summary.unique.toFloat() / totalPlays.toFloat()) * 100f).toInt().coerceIn(0, 100)
    val loyaltyPct = (100 - discoveryPct).coerceIn(0, 100)
    val ytSharePct = ((allYtCount.toFloat() / totalLibraryCount.toFloat()) * 100f).toInt().coerceIn(0, 100)
    val favRatioPct = ((likedTotal.toFloat() / (totalPlays + likedTotal).coerceAtLeast(1).toFloat()) * 100f).toInt().coerceIn(0, 100)
    val genreDiversityPct = ((summary.genres.size.toFloat() / 5f) * 100f).toInt().coerceIn(0, 100)

    val keyPercentages = listOf(
        Triple("Descubrimiento", discoveryPct, Color(0xFF00E5FF)),
        Triple("Fidelidad a himnos", loyaltyPct, Color(0xFFFF4D8D)),
        Triple("Balance YouTube", ytSharePct, Color(0xFFFF9100)),
        Triple("Índice de favoritos", favRatioPct, Color(0xFFFFD600)),
        Triple("Diversidad musical", genreDiversityPct, Color(0xFF69F0AE))
    )

    val topPlaylists = remember(state.playlists, state.ytUserPlaylists) {
        val locals = state.playlists.map { pl ->
            Triple(pl.id, pl.title, "${pl.trackIds.size + pl.ytTracks.size} pistas · Local")
        }
        val yts = state.ytUserPlaylists.map { pl ->
            Triple("yt:${pl.id}", pl.title, "${pl.itemCount} videos · YouTube")
        }
        (locals + yts).take(5)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgGradient)
            .testTag("library_experience_screen")
    ) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = bottomPadding),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GlassIconButton(icon = Icons.AutoMirrored.Rounded.ArrowBack, label = "Atrás", onClick = onBack)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "TU EXPERIENCIA · $year",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                                color = OnArt.dim
                            )
                            Text(
                                text = "Tops y porcentajes",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = OnArt.fg
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filters, key = { it.first }) { (id, label) ->
                            val selected = activeFilter == id
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(42.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) Color.White else Color.White.copy(alpha = 0.14f))
                                    .clickable { activeFilter = id }
                                    .padding(horizontal = 16.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) Color(0xFF0A0A10) else OnArt.fg
                                )
                            }
                        }
                    }
                }
            }

            // Hero Summary Card
            if (activeFilter == "todo") {
                item {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF7B2FF7), Color(0xFFF107A3))
                                )
                            )
                            .padding(22.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Text(
                                text = summary.personality.archetype.uppercase(),
                                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.4.sp, fontWeight = FontWeight.Bold),
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                        Text(
                            text = "${Catalog.formatMiles(state.seconds / 60L + summary.estimatedMinutes.toLong())} minutos",
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                        Text(
                            text = "${summary.total} reproducciones registradas · ${summary.unique} temas distintos",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            // 5 Key Percentages Card
            if (activeFilter == "todo" || activeFilter == "generos") {
                item {
                    GradientSectionCard(
                        icon = Icons.Rounded.Percent,
                        title = "Tus 5 porcentajes",
                        gradient = Brush.linearGradient(listOf(Color(0x2EFFFFFF), Color(0x10FFFFFF)))
                    ) {
                        keyPercentages.forEach { (label, pct, barColor) ->
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(label, style = MaterialTheme.typography.bodyMedium, color = OnArt.fg)
                                    Text("$pct%", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = barColor)
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.14f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth((pct / 100f).coerceIn(0.03f, 1f))
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(barColor)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Top 5 Artists
            if (activeFilter == "todo" || activeFilter == "artistas") {
                item {
                    GradientSectionCard(
                        icon = Icons.Rounded.Person,
                        title = "Top 5 Artistas",
                        gradient = Brush.linearGradient(listOf(Color(0x55C81D77), Color(0x224A1942)))
                    ) {
                        if (summary.artists.isEmpty()) {
                            EmptyRankHint("Escucha canciones para desbloquear tu ranking de artistas.")
                        } else {
                            val sumCounts = summary.artists.sumOf { it.count }.coerceAtLeast(1)
                            summary.artists.forEachIndexed { idx, rank ->
                                RankRowItem(
                                    index = idx + 1,
                                    rank = rank,
                                    percent = ((rank.count * 100f) / sumCounts).toInt(),
                                    accent = Color(0xFFFF7EB6),
                                    onClick = { onOpenArtistProfile(rank.name) }
                                )
                            }
                        }
                    }
                }
            }

            // Top 5 Songs
            if (activeFilter == "todo" || activeFilter == "canciones") {
                item {
                    GradientSectionCard(
                        icon = Icons.Rounded.MusicNote,
                        title = "Top 5 Canciones",
                        gradient = Brush.linearGradient(listOf(Color(0x551565C0), Color(0x220F3460)))
                    ) {
                        if (summary.songs.isEmpty()) {
                            EmptyRankHint("Todavía no hay suficientes reproducciones este año.")
                        } else {
                            val sumCounts = summary.songs.sumOf { it.count }.coerceAtLeast(1)
                            val songTracks = summary.songs.map { it.track }
                            summary.songs.forEachIndexed { idx, rank ->
                                RankRowItem(
                                    index = idx + 1,
                                    rank = rank,
                                    percent = ((rank.count * 100f) / sumCounts).toInt(),
                                    accent = Color(0xFF4FC3F7),
                                    showPlayIcon = true,
                                    onClick = { onPlayYouTubeQueue(songTracks, idx, "Top 5 Canciones") }
                                )
                            }
                        }
                    }
                }
            }

            // Top 5 Albums
            if (activeFilter == "todo" || activeFilter == "albumes") {
                item {
                    GradientSectionCard(
                        icon = Icons.Rounded.Album,
                        title = "Top 5 Álbumes",
                        gradient = Brush.linearGradient(listOf(Color(0x55D84315), Color(0x223E2723)))
                    ) {
                        if (effectiveAlbums.isEmpty()) {
                            EmptyRankHint("Los álbumes reales se identifican automáticamente desde iTunes al reproducir música.")
                        } else {
                            val sumCounts = effectiveAlbums.sumOf { it.count }.coerceAtLeast(1)
                            effectiveAlbums.forEachIndexed { idx, rank ->
                                RankRowItem(
                                    index = idx + 1,
                                    rank = rank,
                                    percent = ((rank.count * 100f) / sumCounts).toInt(),
                                    accent = Color(0xFFFFAB91),
                                    onClick = { onPlayYouTubeQueue(listOf(rank.track), 0, rank.name) }
                                )
                            }
                        }
                    }
                }
            }

            // Top 5 Genres
            if (activeFilter == "todo" || activeFilter == "generos") {
                item {
                    GradientSectionCard(
                        icon = Icons.Rounded.GraphicEq,
                        title = "Top 5 Géneros",
                        gradient = Brush.linearGradient(listOf(Color(0x556A1B9A), Color(0x22260E40)))
                    ) {
                        if (summary.genres.isEmpty()) {
                            EmptyRankHint("Explora distintos géneros para ver tus porcentajes reales.")
                        } else {
                            val sumCounts = summary.genres.sumOf { it.count }.coerceAtLeast(1)
                            summary.genres.forEachIndexed { idx, rank ->
                                val pct = ((rank.count * 100f) / sumCounts).toInt()
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("${idx + 1}. ${rank.name}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = OnArt.fg)
                                        Text("$pct% · ${rank.count} plays", style = MaterialTheme.typography.labelSmall, color = Color(0xFFCE93D8))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.12f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth((pct / 100f).coerceIn(0.05f, 1f))
                                                .fillMaxHeight()
                                                .clip(CircleShape)
                                                .background(Color(0xFFEA80FC))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Top 5 Playlists
            if (activeFilter == "todo" || activeFilter == "playlists") {
                item {
                    GradientSectionCard(
                        icon = Icons.Rounded.QueueMusic,
                        title = "Tus Playlists destacadas",
                        gradient = Brush.linearGradient(listOf(Color(0x5500897B), Color(0x220D3B2E)))
                    ) {
                        if (topPlaylists.isEmpty()) {
                            EmptyRankHint("Crea o importa una playlist con el botón + en Biblioteca.")
                        } else {
                            topPlaylists.forEachIndexed { idx, (id, title, subtitle) ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .clickable {
                                            if (!id.startsWith("yt:")) onOpenPlaylist(id)
                                        }
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF64FFDA),
                                        modifier = Modifier.width(28.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = OnArt.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = OnArt.dim)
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

@Composable
private fun GradientSectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    gradient: Brush,
    content: @Composable () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(gradient)
            .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = OnArt.fg)
        }
        content()
    }
}

@Composable
private fun RankRowItem(
    index: Int,
    rank: ReplayRank,
    percent: Int,
    accent: Color,
    showPlayIcon: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Text(
            text = "$index",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = accent,
            modifier = Modifier.width(24.dp)
        )
        RemoteCoverImage(url = rank.track.thumbnailUrl, size = 44.dp, radius = 10.dp, contentDescription = rank.name)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(rank.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = OnArt.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = buildString {
                    if (rank.subtitle.isNotBlank()) append("${rank.subtitle} · ")
                    append("${rank.count} plays · $percent%")
                },
                style = MaterialTheme.typography.bodySmall,
                color = OnArt.dim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showPlayIcon) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = "Reproducir", tint = OnArt.fg, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun EmptyRankHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = OnArt.dim,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}
