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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.Catalog
import com.example.data.EssntUiState
import com.example.ui.components.AlbumTile
import com.example.ui.components.ArtistTile
import com.example.ui.components.EmptyState
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.PlaylistTile
import com.example.ui.components.SectionTitle
import com.example.ui.components.ShelfRow
import com.example.ui.components.TrackRow
import com.example.ui.theme.LocalEssntVisuals
import com.example.ui.theme.OnArt
import com.example.ui.theme.parseHexColor

@Composable
fun SearchScreen(
    state: EssntUiState,
    bottomPadding: Dp,
    onAddHistory: (String) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenGenre: (String) -> Unit,
    onPlayTracks: (List<String>, Int, String) -> Unit,
    onOpenTrackMenu: (String) -> Unit
) {
    val visuals = LocalEssntVisuals.current
    val keyboard = LocalSoftwareKeyboardController.current
    var query by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf("Todo") }
    val tabs = listOf("Todo", "Canciones", "Artistas", "Álbumes", "Playlists", "Géneros")

    val results = remember(query, state.localTracks, state.playlists) {
        Catalog.search(query, state.localTracks, state.playlists)
    }
    val hasQuery = query.trim().isNotEmpty()
    val noResults = hasQuery &&
        results.tracks.isEmpty() &&
        results.albums.isEmpty() &&
        results.artists.isEmpty() &&
        results.playlists.isEmpty() &&
        results.genres.isEmpty()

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
                    text = "Buscar",
                    style = MaterialTheme.typography.displayLarge,
                    color = visuals.foreground
                )
                Spacer(modifier = Modifier.height(14.dp))
                LiquidGlassSurface(
                    shape = CircleShape,
                    elevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 18.dp, end = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = visuals.mutedForeground,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Canciones, artistas, álbumes, géneros",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = visuals.mutedForeground
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = visuals.foreground),
                                cursorBrush = SolidColor(visuals.accent),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        onAddHistory(query)
                                        keyboard?.hide()
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("search_input")
                            )
                        }
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Limpiar búsqueda",
                                    tint = visuals.mutedForeground,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (hasQuery) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(tabs) { t ->
                        val active = t == tab
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(if (active) visuals.foreground else visuals.surface)
                                .clickable { tab = t }
                                .padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = t,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) visuals.background else visuals.foreground
                            )
                        }
                    }
                }
            }

            if (noResults) {
                item {
                    EmptyState(
                        icon = Icons.Rounded.Search,
                        title = "Sin resultados",
                        body = "No encontramos coincidencias para “${query.trim()}”. Prueba otro término."
                    )
                }
            } else {
                if ((tab == "Todo" || tab == "Canciones") && results.tracks.isNotEmpty()) {
                    item { SectionTitle(title = "Canciones") }
                    items(results.tracks.take(10).size) { i ->
                        val track = results.tracks[i]
                        TrackRow(
                            track = track,
                            isCurrent = state.currentTrackId == track.id,
                            onClick = {
                                onAddHistory(query)
                                onPlayTracks(results.tracks.map { it.id }, i, "Búsqueda")
                            },
                            onMore = { onOpenTrackMenu(track.id) }
                        )
                    }
                }
                if ((tab == "Todo" || tab == "Artistas") && results.artists.isNotEmpty()) {
                    item {
                        SectionTitle(title = "Artistas")
                        ShelfRow(items = results.artists) { artist ->
                            ArtistTile(artist = artist, onClick = {
                                onAddHistory(query)
                                onOpenArtist(artist.id)
                            })
                        }
                    }
                }
                if ((tab == "Todo" || tab == "Álbumes") && results.albums.isNotEmpty()) {
                    item {
                        SectionTitle(title = "Álbumes")
                        ShelfRow(items = results.albums) { album ->
                            AlbumTile(album = album, onClick = {
                                onAddHistory(query)
                                onOpenAlbum(album.id)
                            })
                        }
                    }
                }
                if ((tab == "Todo" || tab == "Playlists") && results.playlists.isNotEmpty()) {
                    item {
                        SectionTitle(title = "Playlists")
                        ShelfRow(items = results.playlists) { pl ->
                            PlaylistTile(playlist = pl, localTracks = state.localTracks, onClick = {
                                onAddHistory(query)
                                onOpenPlaylist(pl.id)
                            })
                        }
                    }
                }
                if ((tab == "Todo" || tab == "Géneros") && results.genres.isNotEmpty()) {
                    item {
                        SectionTitle(title = "Géneros")
                        ShelfRow(items = results.genres) { g ->
                            Box(
                                contentAlignment = Alignment.BottomStart,
                                modifier = Modifier
                                    .width(150.dp)
                                    .height(78.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(parseHexColor(g.tintHex))
                                    .clickable { onOpenGenre(g.id) }
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = g.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = OnArt.fg
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Search History & Suggestions
            if (state.searchHistory.isNotEmpty()) {
                item {
                    SectionTitle(
                        title = "Búsquedas recientes",
                        action = "Borrar todo",
                        onAction = onClearHistory
                    )
                }
                items(state.searchHistory, key = { it }) { itemText ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { query = itemText }
                            .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = visuals.mutedForeground,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = itemText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = visuals.foreground,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onRemoveHistory(itemText) }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Eliminar $itemText",
                                tint = visuals.mutedForeground,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            item {
                SectionTitle(title = "Sugerencias")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val suggestions = listOf("Neón Sur", "Lía Morán", "Vidrio", "Pop", "Mila Duarte", "Electrónica")
                    items(suggestions) { s ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(visuals.surface)
                                .clickable {
                                    query = s
                                    onAddHistory(s)
                                }
                                .padding(horizontal = 18.dp)
                        ) {
                            Text(text = s, style = MaterialTheme.typography.labelLarge, color = visuals.foreground)
                        }
                    }
                }
            }

            item {
                SectionTitle(title = "Tendencias")
            }
            val trending = Catalog.trendingIds.mapNotNull { Catalog.getTrack(it) }.take(4)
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
    }
}
