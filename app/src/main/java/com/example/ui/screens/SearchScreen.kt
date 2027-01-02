package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.Catalog
import com.example.data.EssntUiState
import com.example.data.SmartQueueEngine
import com.example.data.YouTubeApi
import com.example.data.YouTubeTrack
import com.example.ui.components.EmptyState
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.PlaylistTile
import com.example.ui.components.RemoteCoverImage
import com.example.ui.components.SearchSmartSuggestionsRow
import com.example.ui.components.SectionTitle
import com.example.ui.components.ShelfRow
import com.example.ui.components.SwipeTrackRow
import com.example.ui.components.TrackRow
import com.example.ui.components.YouTubeTrackRow
import com.example.ui.theme.LocalEssntVisuals
import com.example.ui.theme.OnArt
import com.example.ui.theme.parseHexColor

private val SEARCH_TOPIC_SUFFIX_REGEX = Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE)
private val SEARCH_VEVO_SUFFIX_REGEX = Regex("""VEVO$""", RegexOption.IGNORE_CASE)

@Composable
fun SearchScreen(
    state: EssntUiState,
    bottomPadding: Dp,
    onQueryChange: (String) -> Unit,
    onClearResults: () -> Unit,
    onAddHistory: (String) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenLocalPlaylistMenu: (String) -> Unit = {},
    onOpenGenre: (String) -> Unit,
    onPlayTracks: (List<String>, Int, String) -> Unit,
    onOpenTrackMenu: (String) -> Unit,
    onSearchYouTube: (String) -> Unit,
    onPlayYouTubeQueue: (List<YouTubeTrack>, Int, String) -> Unit,
    onOpenYouTubeTrackMenu: (YouTubeTrack) -> Unit,
    onOpenYouTubePlaylistPicker: (YouTubeTrack) -> Unit = {},
    onPlayYouTubeNext: (YouTubeTrack) -> Unit = {},
    onPlayNextLocal: (String) -> Unit = {},
    onOpenTrackPicker: (String) -> Unit = {},
    onFetchLyricsByQuery: (String) -> Unit,
    onFetchLyricsForYouTube: (String, String) -> Unit,
    onToggleYtLike: (YouTubeTrack) -> Unit = {},
    onToggleLocalLike: (String) -> Unit = {},
    onOpenArtistProfile: (String) -> Unit = {},
    onOpenArtist: (String) -> Unit = {}
) {
    val visuals = LocalEssntVisuals.current
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val query = state.searchQuery
    var tab by remember { mutableStateOf("Todo") }
    val tabs = listOf("Todo", "Artistas", "YouTube", "Local", "Playlists", "Géneros")

    val localResults = remember(query, state.localTracks, state.playlists) {
        Catalog.search(query, state.localTracks, state.playlists)
    }
    val ytUnique = remember(state.youtubeResults) {
        state.youtubeResults.distinctBy { it.videoId }
    }
    val discoveredArtists = remember(ytUnique) {
        ytUnique.mapNotNull { yt ->
            val (artist, _) = YouTubeApi.extractArtistAndTitle(yt.title, yt.channelTitle)
            val clean = artist
                .replace(SEARCH_TOPIC_SUFFIX_REGEX, "")
                .replace(SEARCH_VEVO_SUFFIX_REGEX, "")
                .trim()
            if (clean.length >= 2) clean to yt.thumbnailUrl else null
        }.distinctBy { it.first.lowercase() }.take(8)
    }
    val hasQuery = query.trim().isNotEmpty()
    val noAnyResults = hasQuery &&
        !state.youtubeLoading &&
        ytUnique.isEmpty() &&
        localResults.tracks.isEmpty() &&
        localResults.artists.isEmpty() &&
        localResults.playlists.isEmpty() &&
        localResults.genres.isEmpty()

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
                                    text = "Canciones, artistas, géneros o letras",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = visuals.mutedForeground
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = onQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = visuals.foreground),
                                cursorBrush = SolidColor(visuals.accent),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        val clean = query.trim()
                                        if (clean.isNotEmpty()) {
                                            onAddHistory(clean)
                                            if (YouTubeApi.isConfigured) onSearchYouTube(clean)
                                        }
                                        keyboard?.hide()
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("search_input")
                            )
                        }
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onClearResults() }) {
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

        item(key = "search_smart_suggestions") {
            val smartSuggestions = remember(query, state.searchHistory, state.ytHistory) {
                SmartQueueEngine.buildSearchSuggestions(
                    query = query,
                    historyQueries = state.searchHistory,
                    recentTracks = state.ytHistory,
                    genreNames = Catalog.genres.map { it.name },
                    limit = 8
                )
            }
            if (smartSuggestions.isNotEmpty()) {
                SearchSmartSuggestionsRow(
                    suggestions = smartSuggestions,
                    onSelect = { suggestion ->
                        onQueryChange(suggestion)
                        onAddHistory(suggestion)
                        if (YouTubeApi.isConfigured) onSearchYouTube(suggestion)
                        keyboard?.hide()
                    }
                )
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

            // Quick Actions: Search YouTube immediately / Look up LRCLIB Lyrics
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(visuals.surface)
                            .border(0.7.dp, visuals.border, CircleShape)
                            .clickable {
                                keyboard?.hide()
                                tab = "YouTube"
                                onSearchYouTube(query)
                            }
                            .padding(horizontal = 12.dp)
                            .testTag("search_youtube_button")
                    ) {
                        Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = visuals.foreground, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("YouTube Oficial", style = MaterialTheme.typography.labelLarge, color = visuals.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(visuals.surface)
                            .border(0.7.dp, visuals.border, CircleShape)
                            .clickable {
                                keyboard?.hide()
                                onAddHistory(query)
                                onFetchLyricsByQuery(query)
                            }
                            .padding(horizontal = 12.dp)
                            .testTag("search_lrclib_button")
                    ) {
                        Icon(Icons.Rounded.Lyrics, contentDescription = null, tint = visuals.foreground, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Letra LRCLIB", style = MaterialTheme.typography.labelLarge, color = visuals.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Hero Best Result Card (appears prominently at top for any concrete song/artist query!)
            if (tab == "Todo" && (ytUnique.isNotEmpty() || localResults.tracks.isNotEmpty())) {
                val topYt = ytUnique.firstOrNull()
                if (topYt != null) {
                    val isFav = state.ytLiked.any { it.videoId == topYt.videoId } ||
                        state.ytAccountLiked.any { it.videoId == topYt.videoId }
                    item(key = "hero-yt-${topYt.videoId}") {
                        val (topArtist, topTitle) = remember(topYt.videoId) {
                            YouTubeApi.extractArtistAndTitle(topYt.title, topYt.channelTitle)
                        }
                        SectionTitle(title = "Mejor resultado")
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .clip(RoundedCornerShape(26.dp))
                                .background(
                                    androidx.compose.ui.graphics.Brush.linearGradient(
                                        listOf(visuals.surfaceElevated, visuals.surface)
                                    )
                                )
                                .border(0.9.dp, visuals.border, RoundedCornerShape(26.dp))
                                .clickable {
                                    keyboard?.hide()
                                    onAddHistory(query)
                                    onPlayYouTubeQueue(ytUnique, 0, "Búsqueda · ${query.trim()}")
                                }
                                .padding(18.dp)
                                .testTag("search_hero_result_card")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                RemoteCoverImage(
                                    url = topYt.thumbnailUrl,
                                    highResVideoId = topYt.videoId,
                                    size = 86.dp,
                                    radius = 18.dp,
                                    contentDescription = topTitle
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "CANCIÓN",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = androidx.compose.ui.unit.TextUnit(1.1f, androidx.compose.ui.unit.TextUnitType.Sp)
                                        ),
                                        color = visuals.accent
                                    )
                                    Text(
                                        text = topTitle.ifBlank { topYt.title },
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = visuals.foreground,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = topArtist.ifBlank { topYt.channelTitle },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = visuals.mutedForeground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.clickable {
                                            if (topArtist.isNotBlank()) onOpenArtistProfile(topArtist)
                                        }
                                    )
                                }
                                IconButton(
                                    onClick = { onOpenYouTubeTrackMenu(topYt) },
                                    modifier = Modifier.testTag("search_hero_more_button")
                                ) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = "Más opciones", tint = visuals.foreground)
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = {
                                        keyboard?.hide()
                                        onAddHistory(query)
                                        onPlayYouTubeQueue(ytUnique, 0, "Búsqueda · ${query.trim()}")
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = visuals.foreground,
                                        contentColor = visuals.background
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("search_hero_play_button")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Reproducir", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(if (isFav) visuals.accent.copy(alpha = 0.2f) else visuals.surfaceElevated)
                                        .border(0.8.dp, if (isFav) visuals.accent else visuals.border, CircleShape)
                                        .clickable { onToggleYtLike(topYt) }
                                        .testTag("search_hero_star_button")
                                ) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        contentDescription = if (isFav) "Quitar de favoritos" else "Añadir a favoritos",
                                        tint = if (isFav) visuals.accent else visuals.foreground
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val topLocal = localResults.tracks.first()
                    val isFav = topLocal.id in state.liked
                    item(key = "hero-local-${topLocal.id}") {
                        SectionTitle(title = "Mejor resultado")
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .clip(RoundedCornerShape(26.dp))
                                .background(visuals.surfaceElevated)
                                .border(0.9.dp, visuals.border, RoundedCornerShape(26.dp))
                                .clickable {
                                    keyboard?.hide()
                                    onAddHistory(query)
                                    onPlayTracks(localResults.tracks.map { it.id }, 0, "Búsqueda local")
                                }
                                .padding(18.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("CANCIÓN LOCAL", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = visuals.accent)
                                    Text(topLocal.title, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = visuals.foreground, maxLines = 2)
                                    Text(Catalog.artistNames(topLocal), style = MaterialTheme.typography.bodyMedium, color = visuals.mutedForeground)
                                }
                                IconButton(onClick = { onOpenTrackMenu(topLocal.id) }) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = "Más opciones", tint = visuals.foreground)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        keyboard?.hide()
                                        onAddHistory(query)
                                        onPlayTracks(localResults.tracks.map { it.id }, 0, "Búsqueda local")
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Reproducir")
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(if (isFav) visuals.accent.copy(alpha = 0.2f) else visuals.surface)
                                        .clickable { onToggleLocalLike(topLocal.id) }
                                ) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        contentDescription = "Favorito",
                                        tint = if (isFav) visuals.accent else visuals.foreground
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Artists Search Section (catalog artists + live YouTube artist profiles!)
            if ((tab == "Todo" || tab == "Artistas") && (discoveredArtists.isNotEmpty() || localResults.artists.isNotEmpty() || tab == "Artistas")) {
                item {
                    SectionTitle(title = "Artistas")
                    if (discoveredArtists.isEmpty() && localResults.artists.isEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(visuals.surface)
                                .clickable {
                                    keyboard?.hide()
                                    onAddHistory(query)
                                    onOpenArtistProfile(query.trim())
                                }
                                .padding(14.dp)
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = visuals.accent)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Abrir perfil de “${query.trim()}”", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = visuals.foreground)
                                Text("Buscar discografía, canciones y álbumes reales", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                            }
                        }
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(localResults.artists, key = { "cat-art-${it.id}" }) { artist ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(96.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            keyboard?.hide()
                                            onAddHistory(artist.name)
                                            onOpenArtist(artist.id)
                                        }
                                        .padding(vertical = 4.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(80.dp)
                                            .clip(CircleShape)
                                            .background(visuals.surfaceElevated)
                                    ) {
                                        Icon(Icons.Rounded.Person, contentDescription = artist.name, tint = visuals.foreground, modifier = Modifier.size(34.dp))
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(artist.name, style = MaterialTheme.typography.labelLarge, color = visuals.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            items(discoveredArtists, key = { "yt-art-${it.first.lowercase()}" }) { (artistName, thumb) ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(96.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            keyboard?.hide()
                                            onAddHistory(artistName)
                                            onOpenArtistProfile(artistName)
                                        }
                                        .padding(vertical = 4.dp)
                                ) {
                                    RemoteCoverImage(url = thumb, size = 80.dp, radius = 40.dp, contentDescription = artistName)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(artistName, style = MaterialTheme.typography.labelLarge, color = visuals.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Artista", style = MaterialTheme.typography.labelSmall, color = visuals.mutedForeground)
                                }
                            }
                        }
                    }
                }
            }

            // YouTube Live Results Section (deduplicated, real thumbnails, debounced!)
            if (tab == "Todo" || tab == "YouTube") {
                val showYtSection = state.youtubeLoading || ytUnique.isNotEmpty() || state.youtubeError != null || tab == "YouTube"
                if (showYtSection) {
                    item { SectionTitle(title = "YouTube · Música oficial") }
                    when {
                        !YouTubeApi.isConfigured -> {
                            item {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 6.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(visuals.surface)
                                        .border(0.7.dp, visuals.border, RoundedCornerShape(20.dp))
                                        .padding(16.dp)
                                ) {
                                    Text("Configura YOUTUBE_API_KEY en Secrets", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = visuals.foreground)
                                    Text("Agrega tu clave de YouTube Data API v3 en el panel Secrets de AI Studio para buscar y reproducir música oficial.", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                                }
                            }
                        }
                        state.youtubeLoading -> {
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                                ) {
                                    CircularProgressIndicator(color = visuals.foreground, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                                    Text("Buscando “${query.trim()}” en YouTube…", style = MaterialTheme.typography.bodyMedium, color = visuals.mutedForeground)
                                }
                            }
                        }
                        state.youtubeError != null -> {
                            item {
                                Text(
                                    text = state.youtubeError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = visuals.destructive,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                                )
                            }
                        }
                        ytUnique.isNotEmpty() -> {
                            val listItems = if (tab == "Todo" && ytUnique.size > 1) ytUnique.drop(1) else ytUnique
                            val indexOffset = if (tab == "Todo" && ytUnique.size > 1) 1 else 0
                            itemsIndexed(listItems, key = { _, y -> "search-yt-${y.videoId}" }) { idx, yt ->
                                val realIdx = idx + indexOffset
                                SwipeTrackRow(
                                    state = state,
                                    onSwipePlayNext = { onPlayYouTubeNext(yt) },
                                    onSwipeAddToPlaylist = { onOpenYouTubePlaylistPicker(yt) }
                                ) {
                                    YouTubeTrackRow(
                                        track = yt,
                                        isCurrent = state.isPureYouTubeSession && state.activeYouTubeTrack?.videoId == yt.videoId,
                                        onClick = {
                                            keyboard?.hide()
                                            onAddHistory(query)
                                            onPlayYouTubeQueue(ytUnique, realIdx, "Búsqueda · ${query.trim()}")
                                        },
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

            if (noAnyResults && state.youtubeError == null) {
                item {
                    EmptyState(
                        icon = Icons.Rounded.Search,
                        title = "Sin resultados",
                        body = "No encontramos canciones para “${query.trim()}”. Prueba con otro título o artista."
                    )
                }
            } else {
                if ((tab == "Todo" || tab == "Local") && localResults.tracks.isNotEmpty()) {
                    item { SectionTitle(title = "Música local") }
                    itemsIndexed(localResults.tracks.take(10), key = { _, t -> "local-s-${t.id}" }) { i, track ->
                        SwipeTrackRow(
                            state = state,
                            onSwipePlayNext = { onPlayNextLocal(track.id) },
                            onSwipeAddToPlaylist = { onOpenTrackPicker(track.id) }
                        ) {
                            TrackRow(
                                track = track,
                                isCurrent = !state.isPureYouTubeSession && state.currentTrackId == track.id,
                                onClick = {
                                    keyboard?.hide()
                                    onAddHistory(query)
                                    onPlayTracks(localResults.tracks.map { it.id }, i, "Búsqueda local")
                                },
                                onMore = { onOpenTrackMenu(track.id) }
                            )
                        }
                    }
                }
                if ((tab == "Todo" || tab == "Playlists") && localResults.playlists.isNotEmpty()) {
                    item {
                        SectionTitle(title = "Tus playlists")
                        ShelfRow(items = localResults.playlists) { pl ->
                            PlaylistTile(
                                playlist = pl,
                                localTracks = state.localTracks,
                                isDownloaded = state.downloadedPlaylists.any { it.id == pl.id },
                                onMore = { onOpenLocalPlaylistMenu(pl.id) },
                                onClick = {
                                    onAddHistory(query)
                                    onOpenPlaylist(pl.id)
                                }
                            )
                        }
                    }
                }
                if ((tab == "Todo" || tab == "Géneros") && localResults.genres.isNotEmpty()) {
                    item {
                        SectionTitle(title = "Géneros")
                        ShelfRow(items = localResults.genres) { g ->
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
                                Text(g.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = OnArt.fg)
                            }
                        }
                    }
                }
            }
        } else {
            // Search History
            if (state.searchHistory.isNotEmpty()) {
                item {
                    SectionTitle(
                        title = "Búsquedas recientes",
                        action = "Borrar todo",
                        onAction = onClearHistory
                    )
                }
                items(state.searchHistory, key = { "sh-$it" }) { itemText ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSearchYouTube(itemText) }
                            .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp)
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = visuals.mutedForeground, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(itemText, style = MaterialTheme.typography.bodyLarge, color = visuals.foreground, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onRemoveHistory(itemText) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Eliminar $itemText", tint = visuals.mutedForeground, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Real Genre Quick Chips
            item {
                SectionTitle(title = "Explorar géneros")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(Catalog.genres.take(8), key = { "sg-${it.id}" }) { g ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(visuals.surface)
                                .clickable { onOpenGenre(g.id) }
                                .padding(horizontal = 18.dp)
                        ) {
                            Text(text = g.name, style = MaterialTheme.typography.labelLarge, color = visuals.foreground)
                        }
                    }
                }
            }

            // Live YouTube Trending Charts
            if (state.homeCharts.isNotEmpty()) {
                item { SectionTitle(title = "Tendencias en YouTube") }
                itemsIndexed(state.homeCharts.take(6), key = { _, t -> "strend-${t.videoId}" }) { i, yt ->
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
