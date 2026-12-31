package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Catalog
import com.example.data.EssntUiState
import com.example.data.YouTubePlaylist
import com.example.data.YouTubeTrack
import com.example.ui.components.EmptyState
import com.example.ui.components.RemoteCoverImage
import com.example.ui.components.SectionTitle
import com.example.ui.components.ShelfRow
import com.example.ui.theme.LocalEssntVisuals
import com.example.ui.theme.OnArt
import com.example.ui.theme.mixColor
import com.example.ui.theme.parseHexColor

@Composable
fun RadioScreen(
    state: EssntUiState,
    bottomPadding: Dp,
    onPlayYouTubeQueue: (List<YouTubeTrack>, Int, String) -> Unit,
    onOpenGenre: (String) -> Unit,
    onOpenYouTubePlaylist: (YouTubePlaylist) -> Unit,
    onRetryHomeCharts: () -> Unit
) {
    val visuals = LocalEssntVisuals.current
    val charts = state.homeCharts
    val mixes = remember(charts) {
        if (charts.isEmpty()) emptyList()
        else listOf(
            Triple("Éxitos de hoy", "Lo más escuchado en YouTube", charts),
            Triple("Modo aleatorio", "Rotación continua de tendencias", charts.shuffled()),
            Triple("Descubrimiento", "Canciones destacadas de la semana", charts.reversed())
        )
    }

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
                    .padding(top = 12.dp, bottom = 6.dp)
            ) {
                Text(
                    text = "Radio",
                    style = MaterialTheme.typography.displayLarge,
                    color = visuals.foreground
                )
                Text(
                    text = "Mixes continuos generados con música licenciada de YouTube",
                    style = MaterialTheme.typography.bodyMedium,
                    color = visuals.mutedForeground
                )
            }
        }

        // Featured Continuous Mixes built from real YouTube Charts
        item {
            SectionTitle(title = "Mixes destacados")
        }
        if (mixes.isNotEmpty()) {
            item {
                ShelfRow(items = mixes) { (title, subtitle, list) ->
                    val coverTrack = list.first()
                    Box(
                        modifier = Modifier
                            .width(280.dp)
                            .height(190.dp)
                            .clip(RoundedCornerShape(visuals.cardRadius.dp))
                            .background(Color(0xFF141418))
                            .clickable { onPlayYouTubeQueue(list, 0, "Radio · $title") }
                    ) {
                        RemoteCoverImage(
                            url = coverTrack.thumbnailUrl,
                            highResVideoId = coverTrack.videoId,
                            radius = 0.dp,
                            contentDescription = title,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.verticalGradient(listOf(Color(0x40000000), Color(0xE0050506))))
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(16.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.18f))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(Icons.Rounded.Radio, contentDescription = null, tint = OnArt.fg, modifier = Modifier.size(14.dp))
                            Text(
                                text = "MIX EN VIVO",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                                color = OnArt.fg
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.headlineMedium, color = OnArt.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("$subtitle · ${list.size} pistas", style = MaterialTheme.typography.bodySmall, color = OnArt.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(48.dp).clip(CircleShape).background(OnArt.fg)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Reproducir $title", tint = Color.Black, modifier = Modifier.size(26.dp))
                            }
                        }
                    }
                }
            }
        } else {
            item {
                EmptyState(
                    icon = Icons.Rounded.Radio,
                    title = "Mixes sin cargar",
                    body = state.homeChartsError ?: "Conecta YOUTUBE_API_KEY en Secrets para activar los mixes reales de YouTube.",
                    actionLabel = "Reintentar",
                    onAction = onRetryHomeCharts
                )
            }
        }

        // User's Connected YouTube Playlists as Stations
        if (state.isYouTubeConnected && state.ytUserPlaylists.isNotEmpty()) {
            item {
                SectionTitle(title = "Tus estaciones de YouTube")
            }
            items(state.ytUserPlaylists.take(6), key = { "yt-radio-${it.id}" }) { pl ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenYouTubePlaylist(pl) }
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    RemoteCoverImage(url = pl.thumbnailUrl, size = 56.dp, radius = 14.dp, contentDescription = pl.title)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(pl.title, style = MaterialTheme.typography.titleMedium, color = visuals.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${pl.itemCount} videos · Tu cuenta de YouTube", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(visuals.surfaceElevated)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Abrir ${pl.title}", tint = visuals.foreground, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }

        // Radios por género (each opens the real live YouTube genre feed)
        item {
            SectionTitle(title = "Radios por género")
            ShelfRow(items = Catalog.genres) { genre ->
                val tint = remember(genre.tintHex) { parseHexColor(genre.tintHex) }
                Column(
                    modifier = Modifier
                        .width(164.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenGenre(genre.id) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(164.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(mixColor(tint, Color.White, 0.16f), tint, mixColor(tint, Color.Black, 0.4f))
                                )
                            )
                            .padding(14.dp)
                    ) {
                        Icon(Icons.Rounded.Radio, contentDescription = null, tint = OnArt.fg.copy(alpha = 0.72f), modifier = Modifier.size(24.dp).align(Alignment.TopEnd))
                        Text(
                            text = genre.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = OnArt.fg,
                            modifier = Modifier.align(Alignment.BottomStart)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Mix de ${genre.name} en YouTube",
                        style = MaterialTheme.typography.bodySmall,
                        color = visuals.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        item {
            Text(
                text = "Todos los mixes reproducen canciones reales a través del reproductor oficial de YouTube.",
                style = MaterialTheme.typography.bodySmall,
                color = visuals.mutedForeground,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)
            )
        }
    }
}
