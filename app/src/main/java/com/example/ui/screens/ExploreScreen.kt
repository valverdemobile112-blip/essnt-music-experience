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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.Catalog
import com.example.data.EssntUiState
import com.example.ui.components.AlbumTile
import com.example.ui.components.ArtistTile
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.MosaicCover
import com.example.ui.components.SectionTitle
import com.example.ui.components.ShelfRow
import com.example.ui.components.TrackRow
import com.example.ui.theme.LocalEssntVisuals
import com.example.ui.theme.OnArt
import com.example.ui.theme.mixColor
import com.example.ui.theme.parseHexColor

@Composable
fun ExploreScreen(
    state: EssntUiState,
    bottomPadding: Dp,
    onOpenGenre: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onPlayTracks: (List<String>, Int, String) -> Unit,
    onOpenTrackMenu: (String) -> Unit
) {
    val visuals = LocalEssntVisuals.current
    val filters = listOf("Todo", "Tendencias", "Nuevos", "Emergentes")
    var selectedFilter by remember { mutableStateOf("Todo") }

    val trending = Catalog.trendingIds.mapNotNull { Catalog.getTrack(it) }
    val newReleases = Catalog.albums.filter { it.year == 2026 }
    val classicAlbums = Catalog.albums.filter { it.year != 2026 }
    val emergingArtists = Catalog.artists.filter { it.emerging }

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
                // Quick jump to Search 2.0 floating Liquid Glass bar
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

        // Filter Chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filters) { f ->
                    val active = f == selectedFilter
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(if (active) visuals.foreground else visuals.surface)
                            .clickable { selectedFilter = f }
                            .padding(horizontal = 18.dp)
                    ) {
                        Text(
                            text = f,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) visuals.background else visuals.foreground
                        )
                    }
                }
            }
        }

        // Genres Grid (2 columns)
        if (selectedFilter == "Todo") {
            item {
                SectionTitle(title = "Géneros y categorías")
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 20.dp)
                ) {
                    Catalog.genres.chunked(2).forEach { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            pair.forEach { g ->
                                val tint = parseHexColor(g.tintHex)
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
        }

        // Tendencias / Éxitos
        if (selectedFilter == "Todo" || selectedFilter == "Tendencias") {
            item {
                SectionTitle(title = "Tendencias y éxitos")
            }
            items(trending.size) { i ->
                val track = trending[i]
                TrackRow(
                    track = track,
                    rank = i + 1,
                    isCurrent = state.currentTrackId == track.id,
                    onClick = { onPlayTracks(trending.map { it.id }, i, "Tendencias") },
                    onMore = { onOpenTrackMenu(track.id) }
                )
            }
        }

        // Nuevos lanzamientos
        if (selectedFilter == "Todo" || selectedFilter == "Nuevos") {
            item {
                SectionTitle(title = "Nuevos lanzamientos")
                ShelfRow(items = newReleases) { album ->
                    AlbumTile(album = album, onClick = { onOpenAlbum(album.id) })
                }
            }
        }

        // Artistas emergentes
        if (selectedFilter == "Todo" || selectedFilter == "Emergentes") {
            item {
                SectionTitle(title = "Artistas emergentes")
                ShelfRow(items = emergingArtists) { artist ->
                    ArtistTile(artist = artist, onClick = { onOpenArtist(artist.id) })
                }
            }
        }

        if (selectedFilter == "Todo") {
            item {
                SectionTitle(title = "Todos los artistas")
                ShelfRow(items = Catalog.artists) { artist ->
                    ArtistTile(artist = artist, onClick = { onOpenArtist(artist.id) })
                }
            }
            item {
                SectionTitle(title = "Álbumes destacados")
                ShelfRow(items = classicAlbums) { album ->
                    AlbumTile(album = album, onClick = { onOpenAlbum(album.id) })
                }
            }
            item {
                SectionTitle(title = "Colecciones editoriales")
            }
            items(Catalog.editorial, key = { it.id }) { pl ->
                val plTracks = pl.trackIds.mapNotNull { Catalog.getTrack(it, state.localTracks) }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenPlaylist(pl.id) }
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    MosaicCover(tracks = plTracks, size = 64.dp, radius = 14.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = pl.title, style = MaterialTheme.typography.titleMedium, color = visuals.foreground)
                        Text(text = pl.description, style = MaterialTheme.typography.bodyMedium, color = visuals.mutedForeground)
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = visuals.mutedForeground)
                }
            }
        }
    }
}
