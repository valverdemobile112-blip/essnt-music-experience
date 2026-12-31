package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.Catalog
import com.example.data.EssntUiState
import com.example.data.YouTubeApi
import com.example.data.YouTubeTrack
import com.example.ui.components.EmptyState
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.SectionTitle
import com.example.ui.components.SwipeTrackRow
import com.example.ui.components.YouTubeTrackRow
import com.example.ui.theme.LocalEssntVisuals
import com.example.ui.theme.OnArt
import com.example.ui.theme.mixColor
import com.example.ui.theme.parseHexColor

@Composable
fun ExploreScreen(
    state: EssntUiState,
    bottomPadding: Dp,
    onOpenGenre: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onPlayYouTubeQueue: (List<YouTubeTrack>, Int, String) -> Unit,
    onFetchLyricsForYouTube: (String, String) -> Unit,
    onOpenYouTubeTrackMenu: (YouTubeTrack) -> Unit,
    onOpenYouTubePlaylistPicker: (YouTubeTrack) -> Unit = {},
    onPlayYouTubeNext: (YouTubeTrack) -> Unit = {},
    onRetryHomeCharts: () -> Unit
) {
    val visuals = LocalEssntVisuals.current
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(visuals.background),
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp, bottom = 8.dp)
            ) {
                Text(
                    text = "Explorar",
                    style = MaterialTheme.typography.displayLarge,
                    color = visuals.foreground
                )
                Spacer(modifier = Modifier.height(12.dp))
                LiquidGlassSurface(
                    shape = CircleShape,
                    elevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clickable(onClick = onOpenSearch)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 18.dp)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = visuals.mutedForeground, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Canciones, artistas, géneros o letras",
                            style = MaterialTheme.typography.bodyLarge,
                            color = visuals.mutedForeground
                        )
                    }
                }
            }
        }

        // Genres Grid (2 columns) — tapping loads real YouTube Music tracks for that genre
        item {
            SectionTitle(title = "Géneros y categorías")
            val genreChunks = remember { Catalog.genres.chunked(2) }
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                genreChunks.forEach { pair ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pair.forEach { g ->
                            val tint = remember(g.tintHex) { parseHexColor(g.tintHex) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(86.dp)
                                    .clip(RoundedCornerShape(visuals.cardRadius.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(mixColor(tint, Color.White, 0.14f), tint, mixColor(tint, Color.Black, 0.35f))
                                        )
                                    )
                                    .clickable { onOpenGenre(g.id) }
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = g.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = OnArt.fg,
                                    modifier = Modifier.align(Alignment.BottomStart)
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Tendencias / Éxitos reales de YouTube Music
        item {
            SectionTitle(
                title = "Tendencias y éxitos",
                action = "Actualizar",
                onAction = onRetryHomeCharts
            )
        }
        when {
            state.homeChartsLoading && state.homeCharts.isEmpty() -> {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                    ) {
                        CircularProgressIndicator(color = visuals.foreground, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        Text("Cargando éxitos en vivo…", style = MaterialTheme.typography.bodyMedium, color = visuals.mutedForeground)
                    }
                }
            }
            state.homeCharts.isEmpty() -> {
                item {
                    EmptyState(
                        icon = Icons.Rounded.VideoLibrary,
                        title = "Sin tendencias disponibles",
                        body = state.homeChartsError ?: "Verifica YOUTUBE_API_KEY en Secrets y vuelve a intentar.",
                        actionLabel = "Reintentar",
                        onAction = onRetryHomeCharts
                    )
                }
            }
            else -> {
                itemsIndexed(state.homeCharts, key = { _, t -> "explore-${t.videoId}" }) { i, yt ->
                    SwipeTrackRow(
                        state = state,
                        onSwipePlayNext = { onPlayYouTubeNext(yt) },
                        onSwipeAddToPlaylist = { onOpenYouTubePlaylistPicker(yt) }
                    ) {
                        YouTubeTrackRow(
                            track = yt,
                            rank = i + 1,
                            isCurrent = state.isPureYouTubeSession && state.activeYouTubeTrack?.videoId == yt.videoId,
                            onClick = { onPlayYouTubeQueue(state.homeCharts, i, "Tendencias · YouTube") },
                            onLyrics = {
                                val (artist, title) = YouTubeApi.extractArtistAndTitle(yt.title, yt.channelTitle)
                                onFetchLyricsForYouTube(title, artist)
                            },
                            onMore = { onOpenYouTubeTrackMenu(yt) },
                            onOpenExternal = {
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(yt.url))) }
                            }
                        )
                    }
                }
            }
        }
    }
}
