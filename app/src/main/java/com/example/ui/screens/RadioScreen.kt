package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Catalog
import com.example.data.EssntUiState
import com.example.data.RadioStation
import com.example.ui.components.CoverImage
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
    onPlayStation: (RadioStation) -> Unit,
    onOpenArtist: (String) -> Unit
) {
    val visuals = LocalEssntVisuals.current
    val featured = Catalog.radioStations.filter { it.category == "Emisora" }
    val byGenre = Catalog.radioStations.filter { it.category == "Género" }
    val byArtist = Catalog.radioStations.filter { it.category == "Artista" }
    val history = state.stationHistory.mapNotNull { id -> Catalog.radioStations.firstOrNull { it.id == id } }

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
                    text = "Emisoras editoriales y estaciones del catálogo local",
                    style = MaterialTheme.typography.bodyMedium,
                    color = visuals.mutedForeground
                )
            }
        }

        // Featured Hero Stations
        item {
            SectionTitle(title = "Emisoras destacadas")
            ShelfRow(items = featured) { station ->
                val tint = parseHexColor(station.tintHex)
                Box(
                    modifier = Modifier
                        .width(280.dp)
                        .height(190.dp)
                        .clip(RoundedCornerShape(visuals.cardRadius.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(mixColor(tint, Color.White, 0.16f), tint, Color(0xFF060607))
                            )
                        )
                        .clickable { onPlayStation(station) }
                ) {
                    station.coverRes?.let { res ->
                        Image(
                            painter = painterResource(id = res),
                            contentDescription = station.title,
                            contentScale = ContentScale.Crop,
                            alpha = 0.42f,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xD8050506))))
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(16.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(Icons.Rounded.Radio, contentDescription = null, tint = OnArt.fg, modifier = Modifier.size(14.dp))
                        Text(
                            text = "ESTACIÓN",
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
                            Text(
                                text = station.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = OnArt.fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = station.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = OnArt.dim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(OnArt.fg)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Reproducir ${station.title}", tint = Color.Black, modifier = Modifier.size(26.dp))
                        }
                    }
                }
            }
        }

        // Radios por género
        item {
            SectionTitle(title = "Radios por género")
            ShelfRow(items = byGenre) { station ->
                Column(
                    modifier = Modifier
                        .width(164.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onPlayStation(station) }
                ) {
                    val tint = parseHexColor(station.tintHex)
                    Box(
                        modifier = Modifier
                            .size(164.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(tint)
                    ) {
                        station.coverRes?.let { res ->
                            Image(
                                painter = painterResource(id = res),
                                contentDescription = station.title,
                                contentScale = ContentScale.Crop,
                                alpha = 0.65f,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xC0000000))))
                        )
                        Text(
                            text = station.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = OnArt.fg,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = station.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = visuals.mutedForeground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Radios basadas en artistas
        item {
            SectionTitle(title = "Basadas en artistas")
        }
        items(byArtist, key = { it.id }) { station ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPlayStation(station) }
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                CoverImage(
                    resId = station.coverRes ?: com.example.R.drawable.cover_grafito,
                    size = 56.dp,
                    radius = 28.dp
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = station.title, style = MaterialTheme.typography.titleMedium, color = visuals.foreground)
                    Text(text = station.subtitle, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(visuals.surfaceElevated)
                        .clickable { onPlayStation(station) }
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Reproducir ${station.title}", tint = visuals.foreground, modifier = Modifier.size(22.dp))
                }
            }
        }

        // Historial de emisoras
        if (history.isNotEmpty()) {
            item {
                SectionTitle(title = "Escuchadas recientemente")
            }
            items(history, key = { "hist-${it.id}" }) { station ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlayStation(station) }
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(parseHexColor(station.tintHex))
                    ) {
                        Icon(Icons.Rounded.Radio, contentDescription = null, tint = OnArt.fg, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = station.title, style = MaterialTheme.typography.titleSmall, color = visuals.foreground)
                        Text(text = "${station.category} · ${station.trackIds.size} pistas", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                    }
                }
            }
        }

        item {
            Text(
                text = "Nota: estas estaciones reproducen rotación continua del catálogo local y de muestra. Las emisoras en vivo externas requieren una fuente de streaming licenciada.",
                style = MaterialTheme.typography.bodySmall,
                color = visuals.mutedForeground,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)
            )
        }
    }
}
