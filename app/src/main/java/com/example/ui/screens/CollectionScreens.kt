package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import android.content.Intent
import android.net.Uri
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.example.data.Catalog
import com.example.data.EssntUiState
import com.example.data.SmartQueueEngine
import com.example.data.Track
import com.example.data.YouTubeApi
import com.example.data.YouTubePlaylist
import com.example.data.YouTubeTrack
import com.example.ui.components.AlbumTile
import com.example.ui.components.ArtistTile
import com.example.ui.components.CoverImage
import com.example.ui.components.EmptyState
import com.example.ui.components.GlassIconButton
import com.example.ui.components.MosaicCover
import com.example.ui.components.PlaylistLiveHeroVideo
import com.example.ui.components.RemoteCoverImage
import com.example.ui.components.SectionTitle
import com.example.ui.components.ShelfRow
import com.example.ui.components.SwipeTrackRow
import com.example.ui.components.TrackRow
import com.example.ui.components.YouTubeTrackRow
import com.example.ui.theme.LocalEssntVisuals
import com.example.ui.theme.OnArt
import com.example.ui.theme.mixColor
import com.example.ui.theme.parseHexColor

@Composable
fun AlbumScreen(
    albumId: String,
    state: EssntUiState,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onOpenArtist: (String) -> Unit,
    onToggleSave: (String) -> Unit,
    onPlayTracks: (List<String>, Int, String) -> Unit,
    onShufflePlay: (List<String>, String) -> Unit,
    onOpenTrackMenu: (String) -> Unit,
    onPlayNextLocal: (String) -> Unit = {},
    onOpenTrackPicker: (String) -> Unit = {},
    onOpenPlayer: () -> Unit = {}
) {
    BackHandler { onBack() }
    val album = Catalog.getAlbum(albumId)
    if (album == null) {
        EmptyState(Icons.Rounded.MusicNote, "Álbum no encontrado", "No está en el catálogo actual.", "Volver", onBack)
        return
    }
    val artist = Catalog.getArtist(album.artistId)
    val saved = album.id in state.savedAlbums
    val songs = Catalog.albumTracks(album.id)

    var albumTrackVideoId by remember(state.currentTrackId) { mutableStateOf<String?>(null) }
    LaunchedEffect(state.currentTrackId, state.playing) {
        val cur = state.currentTrack
        if (cur != null && cur.albumId == album.id && state.activeYouTubeTrack == null && state.playing) {
            val query = "${cur.title} ${Catalog.artistNames(cur)}".trim()
            YouTubeApi.searchOfficialAudio(query, maxResults = 1).onSuccess { list ->
                albumTrackVideoId = list.firstOrNull()?.videoId
            }
        }
    }
    val activeVideoId = if (state.playing) (state.activeYouTubeTrack?.videoId ?: albumTrackVideoId) else null

    CollectionTemplate(
        state = state,
        title = album.title,
        byline = artist?.name ?: "",
        onBylineClick = { onOpenArtist(album.artistId) },
        meta = "${album.kind} · ${album.year} · ${songs.size} pistas · ${Catalog.totalLabel(songs.map { it.id })}",
        tintHex = album.tintHex,
        heroContent = {
            PlaylistLiveHeroVideo(
                videoId = activeVideoId,
                isPlaying = state.playing,
                activeTrackTitle = state.activeYouTubeTrack?.title ?: state.currentTrack?.title,
                onTap = onOpenPlayer,
                modifier = Modifier.fillMaxSize()
            ) {
                Image(
                    painter = painterResource(id = album.coverRes),
                    contentDescription = album.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        },
        tracks = songs,
        currentTrackId = state.currentTrackId,
        bottomPadding = bottomPadding,
        onBack = onBack,
        sideIcon = if (saved) Icons.Rounded.Check else Icons.Rounded.Add,
        sideLabel = if (saved) "Quitar de biblioteca" else "Guardar álbum",
        onSideClick = { onToggleSave(album.id) },
        onPlay = { onPlayTracks(songs.map { it.id }, 0, album.title) },
        onShuffle = { onShufflePlay(songs.map { it.id }, album.title) },
        onTrackClick = { i -> onPlayTracks(songs.map { it.id }, i, album.title) },
        onOpenTrackMenu = onOpenTrackMenu,
        onSwipePlayNextLocal = onPlayNextLocal,
        onSwipeAddLocal = onOpenTrackPicker
    )
}

enum class PlaylistSortOrder(val label: String) {
    ORIGINAL("Original"),
    TITLE("Título"),
    ARTIST("Artista"),
    DURATION("Duración")
}

@Composable
fun PlaylistScreen(
    playlistId: String,
    state: EssntUiState,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onEditPlaylist: (String) -> Unit,
    onSaveEditorialCopy: (String, String, List<String>) -> Unit,
    onExplore: () -> Unit,
    onPlayTracks: (List<String>, Int, String) -> Unit,
    onShufflePlay: (List<String>, String) -> Unit,
    onOpenTrackMenu: (String) -> Unit,
    onPlayYouTubeQueue: (List<YouTubeTrack>, Int, String) -> Unit = { _, _, _ -> },
    onFetchLyricsForYouTube: (String, String) -> Unit = { _, _ -> },
    onOpenYouTubeTrackMenu: (YouTubeTrack, String?) -> Unit = { _, _ -> },
    onPlayNextLocal: (String) -> Unit = {},
    onPlayYouTubeNext: (YouTubeTrack) -> Unit = {},
    onOpenTrackPicker: (String) -> Unit = {},
    onRemoveLocalFromPlaylist: (String, String) -> Unit = { _, _ -> },
    onRemoveYouTubeFromPlaylist: (String, String) -> Unit = { _, _ -> },
    onRemoveBatchFromPlaylist: (String, Set<String>, Set<String>) -> Unit = { _, _, _ -> },
    onAddYouTubeToPlaylist: (String, YouTubeTrack) -> Unit = { _, _ -> },
    onAddLocalToPlaylist: (String, String) -> Unit = { _, _ -> },
    onOpenPlaylistMenu: (String) -> Unit = {},
    onOpenPlayer: () -> Unit = {}
) {
    BackHandler { onBack() }
    val pl = if (playlistId == "liked") {
        com.example.data.Playlist(
            id = "liked",
            title = "Canciones favoritas",
            description = "Todo lo que marcaste con estrella.",
            owner = "Tú",
            trackIds = state.liked,
            ytTracks = state.ytLiked
        )
    } else {
        state.playlists.firstOrNull { it.id == playlistId } ?: Catalog.editorial.firstOrNull { it.id == playlistId }
    }
    if (pl == null) {
        EmptyState(Icons.Rounded.MusicNote, "Esta lista ya no existe", "Puede que la hayas eliminado.", "Volver", onBack)
        return
    }
    val songs = pl.trackIds.mapNotNull { Catalog.getTrack(it, state.localTracks) }
    val ytSongs = pl.ytTracks
    val totalCount = songs.size + ytSongs.size
    val isMine = state.playlists.any { it.id == pl.id }
    val isDownloaded = state.downloadedPlaylists.any { it.id == pl.id }
    val tintHex = songs.firstOrNull()?.let { Catalog.tintOf(it) } ?: "#3C3C42"

    var localMatchedYtVideoId by remember(state.currentTrackId) { mutableStateOf<String?>(null) }
    LaunchedEffect(state.currentTrackId, state.playing) {
        val cur = state.currentTrack
        if (cur != null && state.activeYouTubeTrack == null && state.playing) {
            val query = "${cur.title} ${Catalog.artistNames(cur)}".trim()
            YouTubeApi.searchOfficialAudio(query, maxResults = 1).onSuccess { list ->
                localMatchedYtVideoId = list.firstOrNull()?.videoId
            }
        }
    }
    val activeVideoId = if (state.playing) {
        state.activeYouTubeTrack?.videoId ?: localMatchedYtVideoId
    } else null
    val activeTitle = state.activeYouTubeTrack?.title ?: state.currentTrack?.title

    var playlistSearchQuery by remember { mutableStateOf("") }
    var sortOrder by remember { mutableStateOf(PlaylistSortOrder.ORIGINAL) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedLocalIds by remember { mutableStateOf(setOf<String>()) }
    var selectedYtIds by remember { mutableStateOf(setOf<String>()) }

    val filteredTracks = remember(songs, playlistSearchQuery, sortOrder) {
        val base = if (playlistSearchQuery.isBlank()) songs
        else songs.filter {
            it.title.contains(playlistSearchQuery, ignoreCase = true) ||
                Catalog.artistNames(it).contains(playlistSearchQuery, ignoreCase = true)
        }
        when (sortOrder) {
            PlaylistSortOrder.ORIGINAL -> base
            PlaylistSortOrder.TITLE -> base.sortedBy { it.title.lowercase() }
            PlaylistSortOrder.ARTIST -> base.sortedBy { Catalog.artistNames(it).lowercase() }
            PlaylistSortOrder.DURATION -> base.sortedByDescending { it.duration }
        }
    }
    val filteredYtTracks = remember(ytSongs, playlistSearchQuery, sortOrder) {
        val base = if (playlistSearchQuery.isBlank()) ytSongs
        else ytSongs.filter {
            it.title.contains(playlistSearchQuery, ignoreCase = true) ||
                it.channelTitle.contains(playlistSearchQuery, ignoreCase = true)
        }
        when (sortOrder) {
            PlaylistSortOrder.ORIGINAL -> base
            PlaylistSortOrder.TITLE -> base.sortedBy { it.title.lowercase() }
            PlaylistSortOrder.ARTIST -> base.sortedBy {
                YouTubeApi.extractArtistAndTitle(it.title, it.channelTitle).first.lowercase()
            }
            PlaylistSortOrder.DURATION -> base.sortedByDescending { yt ->
                state.replayPlays.firstOrNull { it.track.videoId == yt.videoId }?.durationSec ?: 0
            }
        }
    }

    // 7 smart suggestions tailored strictly to the tracks/artists/genres inside this playlist
    val suggestionQueries = remember(pl.id, pl.title, songs.map { it.id }, ytSongs.map { it.videoId }) {
        SmartQueueEngine.buildPlaylistSuggestionQueries(
            playlistTitle = pl.title,
            localTracks = songs,
            ytTracks = ytSongs
        )
    }
    var rawSuggestedCandidates by remember(pl.id, suggestionQueries) { mutableStateOf<List<YouTubeTrack>>(emptyList()) }
    var suggestionsLoading by remember(pl.id, suggestionQueries) { mutableStateOf(false) }
    val existingLocalIds = remember(songs) { songs.map { it.id }.toSet() }
    val fallbackCatalogSuggestions = remember(existingLocalIds, state.localTracks) {
        (state.localTracks + Catalog.tracks)
            .filter { it.id !in existingLocalIds }
            .distinctBy { it.id }
            .take(7)
    }

    LaunchedEffect(pl.id, suggestionQueries) {
        suggestionsLoading = true
        val collected = mutableListOf<YouTubeTrack>()
        for (q in suggestionQueries) {
            YouTubeApi.searchOfficialAudio(q, maxResults = 12).onSuccess { list ->
                collected.addAll(list)
            }
        }
        suggestionsLoading = false
        rawSuggestedCandidates = collected.distinctBy { it.videoId }
    }
    val visibleSuggestedYt = remember(
        rawSuggestedCandidates,
        songs,
        ytSongs,
        state.homeCharts,
        state.ytHistory,
        state.ytLiked
    ) {
        SmartQueueEngine.selectPlaylistSuggestions(
            targetCount = 7,
            candidates = rawSuggestedCandidates,
            existingLocalTracks = songs,
            existingYtTracks = ytSongs,
            fallbackPool = state.homeCharts + state.ytHistory + state.ytLiked + YouTubeApi.DEFAULT_LICENSED_TRACKS
        )
    }

    CollectionTemplate(
        state = state,
        title = pl.title,
        byline = pl.owner,
        onBylineClick = null,
        meta = buildString {
            append("Playlist · $totalCount ")
            append(if (totalCount == 1) "pista" else "pistas")
            if (songs.isNotEmpty()) append(" · ${Catalog.totalLabel(songs.map { it.id }, state.localTracks)}")
            if (isDownloaded) append(" · Descargada")
        },
        tintHex = tintHex,
        heroContent = {
            PlaylistLiveHeroVideo(
                videoId = activeVideoId,
                isPlaying = state.playing,
                activeTrackTitle = activeTitle,
                onTap = onOpenPlayer,
                modifier = Modifier.fillMaxSize()
            ) {
                if (songs.isEmpty() && ytSongs.isNotEmpty()) {
                    RemoteCoverImage(
                        url = ytSongs.first().thumbnailUrl,
                        highResVideoId = ytSongs.first().videoId,
                        radius = 0.dp,
                        contentDescription = pl.title,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    MosaicCover(tracks = songs, modifier = Modifier.fillMaxSize(), radius = 0.dp)
                }
            }
        },
        tracks = filteredTracks,
        ytTracks = filteredYtTracks,
        searchQuery = playlistSearchQuery,
        onSearchQueryChange = { playlistSearchQuery = it },
        canRemoveItems = isMine,
        currentTrackId = state.currentTrackId,
        bottomPadding = bottomPadding,
        onBack = onBack,
        topActionIcon = Icons.Rounded.MoreVert,
        topActionLabel = "Opciones de la playlist",
        onTopActionClick = { onOpenPlaylistMenu(pl.id) },
        sideIcon = if (isMine || pl.editorial) Icons.Rounded.Add else null,
        sideLabel = if (isMine) "Añadir canciones" else "Guardar copia",
        onSideClick = if (isMine) onExplore else if (pl.editorial) ({ onSaveEditorialCopy(pl.title, pl.description, pl.trackIds) }) else null,
        onPlay = {
            if (songs.isNotEmpty()) onPlayTracks(songs.map { it.id }, 0, pl.title)
            else if (ytSongs.isNotEmpty()) onPlayYouTubeQueue(ytSongs, 0, pl.title)
        },
        onShuffle = {
            if (songs.isNotEmpty()) onShufflePlay(songs.map { it.id }, pl.title)
            else if (ytSongs.isNotEmpty()) onPlayYouTubeQueue(ytSongs.shuffled(), 0, pl.title)
        },
        onTrackClick = { i -> onPlayTracks(filteredTracks.map { it.id }, i, pl.title) },
        onOpenTrackMenu = onOpenTrackMenu,
        onPlayYouTubeTrack = { i -> onPlayYouTubeQueue(filteredYtTracks, i, pl.title) },
        onLyricsYouTubeTrack = { yt ->
            val (artist, title) = YouTubeApi.extractArtistAndTitle(yt.title, yt.channelTitle)
            onFetchLyricsForYouTube(title, artist)
        },
        onMoreYouTubeTrack = { yt -> onOpenYouTubeTrackMenu(yt, if (isMine) pl.id else null) },
        onSwipePlayNextLocal = onPlayNextLocal,
        onSwipeRemoveLocal = { tid -> onRemoveLocalFromPlaylist(pl.id, tid) },
        onSwipeAddLocal = onOpenTrackPicker,
        onSwipePlayNextYt = onPlayYouTubeNext,
        onSwipeRemoveYt = { vid -> onRemoveYouTubeFromPlaylist(pl.id, vid) },
        sortOrder = sortOrder,
        onSortOrderChange = { sortOrder = it },
        selectionMode = selectionMode,
        onToggleSelectionMode = {
            selectionMode = !selectionMode
            if (!selectionMode) {
                selectedLocalIds = emptySet()
                selectedYtIds = emptySet()
            }
        },
        selectedLocalIds = selectedLocalIds,
        selectedYtIds = selectedYtIds,
        onToggleSelectLocal = { id ->
            selectedLocalIds = if (id in selectedLocalIds) selectedLocalIds - id else selectedLocalIds + id
        },
        onToggleSelectYt = { vid ->
            selectedYtIds = if (vid in selectedYtIds) selectedYtIds - vid else selectedYtIds + vid
        },
        onSelectAllVisible = {
            val allLocal = filteredTracks.map { it.id }.toSet()
            val allYt = filteredYtTracks.map { it.videoId }.toSet()
            if (selectedLocalIds.size == allLocal.size && selectedYtIds.size == allYt.size) {
                selectedLocalIds = emptySet()
                selectedYtIds = emptySet()
            } else {
                selectedLocalIds = allLocal
                selectedYtIds = allYt
            }
        },
        onDeleteSelected = {
            onRemoveBatchFromPlaylist(pl.id, selectedLocalIds, selectedYtIds)
            selectedLocalIds = emptySet()
            selectedYtIds = emptySet()
            selectionMode = false
        },
        showSuggestions = true,
        suggestionsLoading = suggestionsLoading,
        suggestedYtTracks = visibleSuggestedYt,
        suggestedCatalogTracks = if (visibleSuggestedYt.isEmpty()) fallbackCatalogSuggestions else emptyList(),
        onAddSuggestedYt = { yt -> onAddYouTubeToPlaylist(pl.id, yt) },
        onAddSuggestedLocal = { tid -> onAddLocalToPlaylist(pl.id, tid) },
        onPlaySuggestedYt = { i -> onPlayYouTubeQueue(visibleSuggestedYt, i, "Sugerencias · ${pl.title}") },
        onPlaySuggestedLocal = { i -> onPlayTracks(fallbackCatalogSuggestions.map { it.id }, i, "Sugerencias · ${pl.title}") },
        emptyAction = onExplore
    )
}

@Composable
private fun CollectionTemplate(
    state: EssntUiState,
    title: String,
    byline: String,
    onBylineClick: (() -> Unit)?,
    meta: String,
    tintHex: String,
    heroContent: @Composable () -> Unit,
    tracks: List<Track>,
    ytTracks: List<YouTubeTrack> = emptyList(),
    canRemoveItems: Boolean = false,
    currentTrackId: String?,
    bottomPadding: Dp,
    onBack: () -> Unit,
    topActionIcon: ImageVector? = null,
    topActionLabel: String = "",
    onTopActionClick: (() -> Unit)? = null,
    sideIcon: ImageVector? = null,
    sideLabel: String = "",
    onSideClick: (() -> Unit)? = null,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onTrackClick: (Int) -> Unit,
    onOpenTrackMenu: (String) -> Unit,
    onPlayYouTubeTrack: (Int) -> Unit = {},
    onLyricsYouTubeTrack: (YouTubeTrack) -> Unit = {},
    onMoreYouTubeTrack: (YouTubeTrack) -> Unit = {},
    onSwipePlayNextLocal: (String) -> Unit = {},
    onSwipeRemoveLocal: (String) -> Unit = {},
    onSwipeAddLocal: (String) -> Unit = {},
    onSwipePlayNextYt: (YouTubeTrack) -> Unit = {},
    onSwipeRemoveYt: (String) -> Unit = {},
    searchQuery: String = "",
    onSearchQueryChange: ((String) -> Unit)? = null,
    sortOrder: PlaylistSortOrder = PlaylistSortOrder.ORIGINAL,
    onSortOrderChange: ((PlaylistSortOrder) -> Unit)? = null,
    selectionMode: Boolean = false,
    onToggleSelectionMode: (() -> Unit)? = null,
    selectedLocalIds: Set<String> = emptySet(),
    selectedYtIds: Set<String> = emptySet(),
    onToggleSelectLocal: (String) -> Unit = {},
    onToggleSelectYt: (String) -> Unit = {},
    onSelectAllVisible: () -> Unit = {},
    onDeleteSelected: () -> Unit = {},
    showSuggestions: Boolean = false,
    suggestionsLoading: Boolean = false,
    suggestedYtTracks: List<YouTubeTrack> = emptyList(),
    suggestedCatalogTracks: List<Track> = emptyList(),
    onAddSuggestedYt: (YouTubeTrack) -> Unit = {},
    onAddSuggestedLocal: (String) -> Unit = {},
    onPlaySuggestedYt: (Int) -> Unit = {},
    onPlaySuggestedLocal: (Int) -> Unit = {},
    emptyAction: (() -> Unit)? = null
) {
    val visuals = LocalEssntVisuals.current
    val context = LocalContext.current
    val tint = remember(tintHex) { parseHexColor(tintHex) }
    val ground = remember(tint, visuals.isDark) {
        if (visuals.isDark) mixColor(tint, Color(0xFF050506), 0.78f) else mixColor(tint, Color.White, 0.86f)
    }
    val hasAnyItems = tracks.isNotEmpty() || ytTracks.isNotEmpty()

    Box(modifier = Modifier.fillMaxSize().background(ground)) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = bottomPadding),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Box(modifier = Modifier.fillMaxWidth().aspectRatio(1.06f)) {
                    heroContent()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .align(Alignment.BottomCenter)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, ground)))
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = visuals.foreground,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = byline,
                        style = MaterialTheme.typography.titleLarge,
                        color = visuals.mutedForeground,
                        modifier = if (onBylineClick != null) Modifier.clickable(onClick = onBylineClick).padding(vertical = 4.dp) else Modifier
                    )
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = visuals.mutedForeground,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Spacer(modifier = Modifier.weight(0.2f))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(visuals.surface.copy(alpha = 0.72f))
                                .border(1.dp, visuals.glassBorder, CircleShape)
                                .clickable(enabled = hasAnyItems, onClick = onShuffle)
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = "Aleatorio", tint = visuals.foreground)
                        }
                        Button(
                            onClick = onPlay,
                            enabled = hasAnyItems,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = visuals.foreground,
                                contentColor = visuals.background
                            ),
                            modifier = Modifier.weight(1f).height(54.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reproducir", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                        }
                        if (sideIcon != null && onSideClick != null) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(visuals.surface.copy(alpha = 0.72f))
                                    .border(1.dp, visuals.glassBorder, CircleShape)
                                    .clickable(onClick = onSideClick)
                            ) {
                                Icon(sideIcon, contentDescription = sideLabel, tint = visuals.foreground)
                            }
                        } else {
                            Spacer(modifier = Modifier.size(54.dp))
                        }
                        Spacer(modifier = Modifier.weight(0.2f))
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    if (onSearchQueryChange != null) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = { Text("BUSCAR EN PLAYLIST", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = visuals.mutedForeground) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = "Buscar en playlist", tint = visuals.mutedForeground, modifier = Modifier.size(20.dp))
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchQueryChange("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Limpiar búsqueda", tint = visuals.foreground, modifier = Modifier.size(18.dp))
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = visuals.accent,
                                unfocusedBorderColor = visuals.glassBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                                .testTag("playlist_search_input")
                        )
                    }
                    if (onSortOrderChange != null && (hasAnyItems || searchQuery.isNotBlank())) {
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (canRemoveItems && onToggleSelectionMode != null && hasAnyItems) {
                                item {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (selectionMode) visuals.foreground else visuals.surface.copy(alpha = 0.72f),
                                        border = androidx.compose.foundation.BorderStroke(
                                            1.dp,
                                            if (selectionMode) visuals.foreground else visuals.glassBorder
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .clip(CircleShape)
                                            .clickable(onClick = onToggleSelectionMode)
                                            .testTag("playlist_multiselect_toggle")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(horizontal = 14.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (selectionMode) Icons.Rounded.Close else Icons.Rounded.SelectAll,
                                                contentDescription = if (selectionMode) "Salir de selección" else "Seleccionar varias",
                                                tint = if (selectionMode) visuals.background else visuals.foreground,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = if (selectionMode) "Cancelar" else "Seleccionar",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (selectionMode) visuals.background else visuals.foreground
                                            )
                                        }
                                    }
                                }
                            }
                            items(PlaylistSortOrder.entries) { opt ->
                                val active = sortOrder == opt
                                Surface(
                                    shape = CircleShape,
                                    color = if (active) visuals.accent else visuals.surface.copy(alpha = 0.65f),
                                    border = androidx.compose.foundation.BorderStroke(
                                        0.8.dp,
                                        if (active) visuals.accent else visuals.glassBorder
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(CircleShape)
                                        .clickable { onSortOrderChange(opt) }
                                        .testTag("playlist_sort_${opt.name.lowercase()}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    ) {
                                        if (opt == PlaylistSortOrder.ORIGINAL && !active) {
                                            Icon(
                                                imageVector = Icons.Rounded.Sort,
                                                contentDescription = null,
                                                tint = visuals.mutedForeground,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        Text(
                                            text = opt.label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (active) Color.White else visuals.foreground
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (selectionMode) {
                        val selectedCount = selectedLocalIds.size + selectedYtIds.size
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = visuals.surfaceElevated,
                            border = androidx.compose.foundation.BorderStroke(1.dp, visuals.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "$selectedCount seleccionadas",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = visuals.foreground,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onSelectAllVisible) {
                                    Text("Todas", color = visuals.accent)
                                }
                                Button(
                                    onClick = onDeleteSelected,
                                    enabled = selectedCount > 0,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFD63B3B),
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier.height(48.dp).testTag("playlist_delete_selected_button")
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Eliminar", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                    }
                }
            }

            if (!hasAnyItems) {
                item {
                    if (searchQuery.isNotBlank()) {
                        EmptyState(
                            icon = Icons.Rounded.Search,
                            title = "Sin coincidencias en esta playlist",
                            body = "No se encontraron canciones que coincidan con \"$searchQuery\".",
                            actionLabel = "Restaurar lista completa",
                            onAction = { onSearchQueryChange?.invoke("") }
                        )
                    } else {
                        EmptyState(
                            icon = Icons.Rounded.MusicNote,
                            title = "Lista vacía",
                            body = "Añade canciones desde el menú de tres puntitos de cualquier canción.",
                            actionLabel = if (emptyAction != null) "Explorar música" else null,
                            onAction = emptyAction
                        )
                    }
                }
            } else {
                itemsIndexed(tracks, key = { i, t -> "${t.id}-$i" }) { i, track ->
                    val isSelected = track.id in selectedLocalIds
                    if (selectionMode) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleSelectLocal(track.id) }
                                .padding(start = 12.dp, end = 6.dp)
                        ) {
                            IconButton(onClick = { onToggleSelectLocal(track.id) }) {
                                Icon(
                                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = if (isSelected) "Deseleccionar" else "Seleccionar",
                                    tint = if (isSelected) visuals.accent else visuals.mutedForeground
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                TrackRow(
                                    track = track,
                                    isCurrent = !state.isPureYouTubeSession && currentTrackId == track.id,
                                    showDuration = true,
                                    onClick = { onToggleSelectLocal(track.id) },
                                    onMore = { onToggleSelectLocal(track.id) }
                                )
                            }
                        }
                    } else {
                        SwipeTrackRow(
                            state = state,
                            onSwipePlayNext = { onSwipePlayNextLocal(track.id) },
                            onSwipeRemove = if (canRemoveItems) ({ onSwipeRemoveLocal(track.id) }) else null,
                            onSwipeAddToPlaylist = if (!canRemoveItems) ({ onSwipeAddLocal(track.id) }) else null
                        ) {
                            TrackRow(
                                track = track,
                                isCurrent = !state.isPureYouTubeSession && currentTrackId == track.id,
                                showDuration = true,
                                onClick = { onTrackClick(i) },
                                onMore = { onOpenTrackMenu(track.id) }
                            )
                        }
                    }
                    if (i < tracks.lastIndex || ytTracks.isNotEmpty()) {
                        HorizontalDivider(color = visuals.border.copy(alpha = 0.5f), modifier = Modifier.padding(start = 84.dp, end = 20.dp))
                    }
                }
                itemsIndexed(ytTracks, key = { i, yt -> "pl-yt-${yt.videoId}-$i" }) { i, yt ->
                    val isSelected = yt.videoId in selectedYtIds
                    if (selectionMode) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleSelectYt(yt.videoId) }
                                .padding(start = 12.dp, end = 6.dp)
                        ) {
                            IconButton(onClick = { onToggleSelectYt(yt.videoId) }) {
                                Icon(
                                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = if (isSelected) "Deseleccionar" else "Seleccionar",
                                    tint = if (isSelected) visuals.accent else visuals.mutedForeground
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                YouTubeTrackRow(
                                    track = yt,
                                    isCurrent = state.isPureYouTubeSession && state.activeYouTubeTrack?.videoId == yt.videoId,
                                    onClick = { onToggleSelectYt(yt.videoId) },
                                    onLyrics = { onLyricsYouTubeTrack(yt) },
                                    onMore = { onToggleSelectYt(yt.videoId) },
                                    onOpenExternal = {
                                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(yt.url))) }
                                    }
                                )
                            }
                        }
                    } else {
                        SwipeTrackRow(
                            state = state,
                            onSwipePlayNext = { onSwipePlayNextYt(yt) },
                            onSwipeRemove = if (canRemoveItems) ({ onSwipeRemoveYt(yt.videoId) }) else null,
                            onSwipeAddToPlaylist = if (!canRemoveItems) ({ onMoreYouTubeTrack(yt) }) else null
                        ) {
                            YouTubeTrackRow(
                                track = yt,
                                isCurrent = state.isPureYouTubeSession && state.activeYouTubeTrack?.videoId == yt.videoId,
                                onClick = { onPlayYouTubeTrack(i) },
                                onLyrics = { onLyricsYouTubeTrack(yt) },
                                onMore = { onMoreYouTubeTrack(yt) },
                                onOpenExternal = {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(yt.url))) }
                                }
                            )
                        }
                    }
                    if (i < ytTracks.lastIndex) {
                        HorizontalDivider(color = visuals.border.copy(alpha = 0.5f), modifier = Modifier.padding(start = 84.dp, end = 20.dp))
                    }
                }
            }

            // 7 Smart Suggested Tracks below the last song of the playlist
            if (showSuggestions) {
                playlistSuggestionsItems(
                    suggestionsLoading = suggestionsLoading,
                    suggestedYtTracks = suggestedYtTracks,
                    suggestedCatalogTracks = suggestedCatalogTracks,
                    onPlaySuggestedYt = onPlaySuggestedYt,
                    onAddSuggestedYt = onAddSuggestedYt,
                    onPlaySuggestedLocal = onPlaySuggestedLocal,
                    onAddSuggestedLocal = onAddSuggestedLocal
                )
            }
        }

        // Top Floating Glass Controls
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            GlassIconButton(icon = Icons.AutoMirrored.Rounded.ArrowBack, label = "Atrás", onClick = onBack)
            if (topActionIcon != null && onTopActionClick != null) {
                GlassIconButton(icon = topActionIcon, label = topActionLabel, onClick = onTopActionClick)
            }
        }
    }
}

@Composable
fun ArtistScreen(
    artistId: String,
    state: EssntUiState,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onToggleFollow: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onPlayTracks: (List<String>, Int, String) -> Unit,
    onOpenTrackMenu: (String) -> Unit
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    val artist = Catalog.getArtist(artistId)
    if (artist == null) {
        EmptyState(Icons.Rounded.MusicNote, "Artista no encontrado", "Vuelve atrás.", "Volver", onBack)
        return
    }
    val following = artist.id in state.followed
    val songs = Catalog.artistTracks(artist.id)
    val albums = Catalog.artistAlbums(artist.id)
    val coverRes = Catalog.getAlbum(artist.albumId)?.coverRes ?: com.example.R.drawable.cover_grafito

    Box(modifier = Modifier.fillMaxSize().background(visuals.background)) {
        LazyColumn(contentPadding = PaddingValues(bottom = bottomPadding)) {
            item {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.fillMaxWidth().height(270.dp)) {
                        Image(
                            painter = painterResource(id = coverRes),
                            contentDescription = "Banner de ${artist.name}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .align(Alignment.BottomCenter)
                                .background(Brush.verticalGradient(listOf(Color.Transparent, visuals.background)))
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 188.dp, start = 20.dp, end = 20.dp)
                    ) {
                        Image(
                            painter = painterResource(id = coverRes),
                            contentDescription = artist.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(88.dp)
                                .clip(CircleShape)
                                .border(3.dp, visuals.background, CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f).padding(bottom = 4.dp)) {
                            Text(artist.name, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = visuals.foreground)
                            Text("${Catalog.getGenre(artist.genre)?.name ?: ""} · ${artist.listeners} oyentes mensuales", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(if (following) visuals.surfaceElevated else Color.Transparent)
                            .border(1.dp, if (following) Color.Transparent else visuals.foreground, CircleShape)
                            .clickable { onToggleFollow(artist.id) }
                            .padding(horizontal = 26.dp)
                    ) {
                        Text(if (following) "Siguiendo" else "Seguir", style = MaterialTheme.typography.labelLarge, color = visuals.foreground)
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(visuals.foreground)
                            .clickable { onPlayTracks(songs.map { it.id }, 0, artist.name) }
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Reproducir ${artist.name}", tint = visuals.background, modifier = Modifier.size(28.dp))
                    }
                }
            }

            item { SectionTitle(title = "Populares") }
            itemsIndexed(songs.take(5)) { i, track ->
                TrackRow(
                    track = track,
                    rank = i + 1,
                    isCurrent = state.currentTrackId == track.id,
                    showDuration = true,
                    onClick = { onPlayTracks(songs.map { it.id }, i, artist.name) },
                    onMore = { onOpenTrackMenu(track.id) }
                )
            }

            item {
                SectionTitle(title = "Discografía")
                ShelfRow(items = albums) { album ->
                    AlbumTile(album = album, onClick = { onOpenAlbum(album.id) })
                }
                SectionTitle(title = "Acerca de")
                Text(
                    text = artist.bio,
                    style = MaterialTheme.typography.bodyLarge,
                    color = visuals.mutedForeground,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }
        Box(modifier = Modifier.statusBarsPadding().padding(16.dp)) {
            GlassIconButton(icon = Icons.AutoMirrored.Rounded.ArrowBack, label = "Atrás", onClick = onBack)
        }
    }
}

@Composable
fun GenreScreen(
    genreId: String,
    state: EssntUiState,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onLoadGenre: (String, String) -> Unit,
    onPlayYouTubeQueue: (List<YouTubeTrack>, Int, String) -> Unit,
    onFetchLyricsForYouTube: (String, String) -> Unit,
    onOpenYouTubeTrackMenu: (YouTubeTrack) -> Unit,
    onPlayYouTubeNext: (YouTubeTrack) -> Unit = {},
    onOpenYouTubePlaylistPicker: (YouTubeTrack) -> Unit = {}
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    val context = LocalContext.current
    val genre = Catalog.getGenre(genreId)
    val name = genre?.name ?: "Género"
    val tint = parseHexColor(genre?.tintHex ?: "#3A3A40")
    val ytSongs = state.genreTracksMap[genreId].orEmpty()

    LaunchedEffect(genreId) {
        onLoadGenre(genreId, name)
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = bottomPadding),
        modifier = Modifier.fillMaxSize().background(visuals.background)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                GlassIconButton(icon = Icons.AutoMirrored.Rounded.ArrowBack, label = "Atrás", onClick = onBack)
            }
            Box(
                contentAlignment = Alignment.BottomStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .height(132.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(listOf(mixColor(tint, Color.White, 0.16f), tint, mixColor(tint, Color.Black, 0.3f))))
                    .padding(22.dp)
            ) {
                Text(name, style = MaterialTheme.typography.displayLarge, color = OnArt.fg)
            }
            SectionTitle(title = "Canciones en YouTube")
        }
        when {
            state.genreTracksLoading && ytSongs.isEmpty() -> {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)
                    ) {
                        CircularProgressIndicator(color = visuals.foreground, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        Text("Cargando éxitos de $name…", style = MaterialTheme.typography.bodyMedium, color = visuals.mutedForeground)
                    }
                }
            }
            ytSongs.isEmpty() -> {
                item {
                    EmptyState(
                        icon = Icons.Rounded.MusicNote,
                        title = "Sin canciones",
                        body = state.genreTracksError ?: "Configura YOUTUBE_API_KEY en Secrets para cargar música real de $name."
                    )
                }
            }
            else -> {
                itemsIndexed(ytSongs, key = { _, y -> "genre-$genreId-${y.videoId}" }) { i, yt ->
                    SwipeTrackRow(
                        state = state,
                        onSwipePlayNext = { onPlayYouTubeNext(yt) },
                        onSwipeAddToPlaylist = { onOpenYouTubePlaylistPicker(yt) }
                    ) {
                        YouTubeTrackRow(
                            track = yt,
                            rank = i + 1,
                            isCurrent = state.isPureYouTubeSession && state.activeYouTubeTrack?.videoId == yt.videoId,
                            onClick = { onPlayYouTubeQueue(ytSongs, i, "Género · $name") },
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

@Composable
fun YouTubePlaylistScreen(
    state: EssntUiState,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayYouTubeQueue: (List<YouTubeTrack>, Int, String) -> Unit,
    onFetchLyricsForYouTube: (String, String) -> Unit,
    onOpenYouTubeTrackMenu: (YouTubeTrack) -> Unit,
    onOpenYouTubeTrackMenuWithPlaylist: ((YouTubeTrack, String?) -> Unit)? = null,
    onRemoveTrack: (String) -> Unit = {},
    onPlayYouTubeNext: (YouTubeTrack) -> Unit = {},
    onOpenYouTubePlaylistPicker: (YouTubeTrack) -> Unit = {},
    onAddSuggestionToPlaylist: (YouTubePlaylist, YouTubeTrack) -> Unit = { _, yt -> onOpenYouTubePlaylistPicker(yt) },
    onOpenYouTubePlaylistMenu: (YouTubePlaylist, List<YouTubeTrack>) -> Unit = { _, _ -> },
    onOpenPlayer: () -> Unit = {}
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    val context = LocalContext.current
    val pl = state.selectedYtPlaylist
    if (pl == null) {
        EmptyState(Icons.Rounded.MusicNote, "Playlist no disponible", "Vuelve atrás e intenta de nuevo.", "Volver", onBack)
        return
    }
    val songs = state.selectedYtPlaylistItems
    var searchQuery by remember(pl.id) { mutableStateOf("") }
    val filteredSongs = remember(songs, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) {
            songs
        } else {
            songs.filter { yt ->
                yt.title.contains(q, ignoreCase = true) ||
                    yt.channelTitle.contains(q, ignoreCase = true)
            }
        }
    }
    val isDownloaded = state.downloadedPlaylists.any { it.id == "yt_${pl.id}" }

    val suggestionQueries = remember(pl.id, pl.title, songs.map { it.videoId }) {
        SmartQueueEngine.buildPlaylistSuggestionQueries(
            playlistTitle = pl.title,
            localTracks = emptyList(),
            ytTracks = songs
        )
    }
    var rawYtCandidates by remember(pl.id, suggestionQueries) { mutableStateOf<List<YouTubeTrack>>(emptyList()) }
    var ytSuggestionsLoading by remember(pl.id, suggestionQueries) { mutableStateOf(false) }
    LaunchedEffect(pl.id, suggestionQueries) {
        ytSuggestionsLoading = true
        val collected = mutableListOf<YouTubeTrack>()
        for (q in suggestionQueries) {
            YouTubeApi.searchOfficialAudio(q, maxResults = 12).onSuccess { list ->
                collected.addAll(list)
            }
        }
        ytSuggestionsLoading = false
        rawYtCandidates = collected.distinctBy { it.videoId }
    }
    val visibleYtSuggestions = remember(rawYtCandidates, songs, state.homeCharts, state.ytHistory, state.ytLiked) {
        SmartQueueEngine.selectPlaylistSuggestions(
            targetCount = 7,
            candidates = rawYtCandidates,
            existingLocalTracks = emptyList(),
            existingYtTracks = songs,
            fallbackPool = state.homeCharts + state.ytHistory + state.ytLiked + YouTubeApi.DEFAULT_LICENSED_TRACKS
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(visuals.background)) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = bottomPadding),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                val activeVideoId = if (state.playing) state.activeYouTubeTrack?.videoId else null
                Box(modifier = Modifier.fillMaxWidth().aspectRatio(1.1f)) {
                    PlaylistLiveHeroVideo(
                        videoId = activeVideoId,
                        isPlaying = state.playing,
                        activeTrackTitle = state.activeYouTubeTrack?.title,
                        onTap = onOpenPlayer,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        RemoteCoverImage(
                            url = pl.thumbnailUrl,
                            radius = 0.dp,
                            contentDescription = pl.title,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .align(Alignment.BottomCenter)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, visuals.background)))
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
                ) {
                    Text(pl.title, style = MaterialTheme.typography.headlineLarge, color = visuals.foreground, textAlign = TextAlign.Center)
                    Text(
                        text = if (pl.description.isNotBlank()) pl.description else "Playlist de tu cuenta de YouTube",
                        style = MaterialTheme.typography.bodyMedium,
                        color = visuals.mutedForeground,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = buildString {
                            if (searchQuery.isNotBlank() && songs.isNotEmpty()) {
                                append("${filteredSongs.size} de ${songs.size} resultados · YouTube")
                            } else {
                                append("${songs.size.takeIf { it > 0 } ?: pl.itemCount} videos · YouTube")
                            }
                            if (isDownloaded) append(" · Descargada")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = visuals.mutedForeground
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(visuals.surfaceElevated)
                                .clickable(enabled = songs.isNotEmpty()) { onPlayYouTubeQueue(songs.shuffled(), 0, pl.title) }
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = "Aleatorio", tint = visuals.foreground)
                        }
                        Button(
                            onClick = { onPlayYouTubeQueue(songs, 0, pl.title) },
                            enabled = songs.isNotEmpty(),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
                            modifier = Modifier.weight(1f).height(54.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reproducir", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                        }
                    }
                    if (songs.isNotEmpty() || searchQuery.isNotBlank()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    "Buscar en playlist",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = visuals.mutedForeground
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = "Buscar en playlist",
                                    tint = visuals.mutedForeground,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Limpiar búsqueda",
                                            tint = visuals.foreground,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = visuals.accent,
                                unfocusedBorderColor = visuals.glassBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                .testTag("yt_playlist_search_input")
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            when {
                state.selectedYtPlaylistLoading -> {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)
                        ) {
                            CircularProgressIndicator(color = visuals.foreground, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            Text("Cargando videos de tu playlist…", style = MaterialTheme.typography.bodyMedium, color = visuals.mutedForeground)
                        }
                    }
                }
                songs.isEmpty() -> {
                    item {
                        EmptyState(Icons.Rounded.MusicNote, "Playlist vacía", "No se encontraron videos reproducibles en esta playlist.")
                    }
                }
                filteredSongs.isEmpty() -> {
                    item {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 28.dp, vertical = 32.dp)
                                .testTag("yt_playlist_search_empty")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = visuals.mutedForeground,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "Sin coincidencias",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = visuals.foreground
                            )
                            Text(
                                text = "No encontramos \"$searchQuery\" en esta playlist.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = visuals.mutedForeground,
                                textAlign = TextAlign.Center
                            )
                            TextButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("yt_playlist_clear_search_button")
                            ) {
                                Text("Limpiar búsqueda", color = visuals.accent)
                            }
                        }
                    }
                }
                else -> {
                    itemsIndexed(filteredSongs, key = { _, y -> "ytpl-item-${y.videoId}" }) { i, yt ->
                        SwipeTrackRow(
                            state = state,
                            onSwipePlayNext = { onPlayYouTubeNext(yt) },
                            onSwipeRemove = { onRemoveTrack(yt.videoId) },
                            onSwipeAddToPlaylist = { onOpenYouTubePlaylistPicker(yt) }
                        ) {
                            YouTubeTrackRow(
                                track = yt,
                                isCurrent = state.isPureYouTubeSession && state.activeYouTubeTrack?.videoId == yt.videoId,
                                onClick = {
                                    val realIdx = songs.indexOfFirst { it.videoId == yt.videoId }.coerceAtLeast(0)
                                    onPlayYouTubeQueue(songs, realIdx, pl.title)
                                },
                                onLyrics = {
                                    val (artist, title) = YouTubeApi.extractArtistAndTitle(yt.title, yt.channelTitle)
                                    onFetchLyricsForYouTube(title, artist)
                                },
                                onMore = {
                                    if (onOpenYouTubeTrackMenuWithPlaylist != null) {
                                        onOpenYouTubeTrackMenuWithPlaylist(yt, "yt:${pl.id}")
                                    } else {
                                        onOpenYouTubeTrackMenu(yt)
                                    }
                                },
                                onOpenExternal = {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(yt.url))) }
                                }
                            )
                        }
                        if (i < filteredSongs.lastIndex) {
                            HorizontalDivider(color = visuals.border.copy(alpha = 0.5f), modifier = Modifier.padding(start = 84.dp, end = 20.dp))
                        }
                    }
                }
            }
            if (!state.selectedYtPlaylistLoading) {
                playlistSuggestionsItems(
                    suggestionsLoading = ytSuggestionsLoading,
                    suggestedYtTracks = visibleYtSuggestions,
                    suggestedCatalogTracks = emptyList(),
                    onPlaySuggestedYt = { idx -> onPlayYouTubeQueue(visibleYtSuggestions, idx, "Sugerencias · ${pl.title}") },
                    onAddSuggestedYt = { yt -> onAddSuggestionToPlaylist(pl, yt) },
                    onPlaySuggestedLocal = {},
                    onAddSuggestedLocal = {}
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            GlassIconButton(icon = Icons.AutoMirrored.Rounded.ArrowBack, label = "Atrás", onClick = onBack)
            GlassIconButton(
                icon = Icons.Rounded.MoreVert,
                label = "Opciones de la playlist",
                onClick = { onOpenYouTubePlaylistMenu(pl, songs) }
            )
        }
    }
}

@Composable
fun PlaylistEditScreen(
    playlistId: String?,
    addTrackId: String?,
    state: EssntUiState,
    onClose: () -> Unit,
    onSave: (String?, String, String, String?) -> Unit,
    onRemoveTrack: (String, String) -> Unit,
    onRemoveYtTrack: (String, String) -> Unit = { _, _ -> },
    onDelete: (String) -> Unit
) {
    BackHandler { onClose() }
    val visuals = LocalEssntVisuals.current
    val existing = state.playlists.firstOrNull { it.id == playlistId }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var error by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(visuals.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Cancelar",
                    style = MaterialTheme.typography.titleMedium,
                    color = visuals.mutedForeground,
                    modifier = Modifier.clickable(onClick = onClose).padding(vertical = 12.dp, horizontal = 4.dp)
                )
                Text(
                    "Guardar",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = visuals.foreground,
                    modifier = Modifier.clickable {
                        if (title.trim().isEmpty()) {
                            error = "Ponle un nombre a tu lista."
                        } else {
                            onSave(existing?.id, title.trim(), description.trim(), addTrackId)
                            onClose()
                        }
                    }.padding(vertical = 12.dp, horizontal = 4.dp)
                )
            }
            Text(
                text = if (existing != null) "Editar lista" else "Nueva lista",
                style = MaterialTheme.typography.headlineLarge,
                color = visuals.foreground,
                modifier = Modifier.padding(vertical = 14.dp)
            )
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    error = ""
                },
                label = { Text("Nombre de la lista") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Descripción (opcional)") },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            if (error.isNotEmpty()) {
                Text(error, color = visuals.destructive, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
            }
        }

        if (existing != null) {
            item {
                SectionTitle(title = "Canciones", modifier = Modifier.padding(horizontal = 0.dp))
            }
            items(existing.trackIds, key = { "pe-local-$it" }) { tid ->
                val track = Catalog.getTrack(tid, state.localTracks)
                if (track != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                    ) {
                        CoverImage(resId = Catalog.coverResOf(track), size = 44.dp, radius = 8.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, style = MaterialTheme.typography.titleSmall, color = visuals.foreground)
                            Text(Catalog.artistNames(track), style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                        }
                        IconButton(onClick = { onRemoveTrack(existing.id, tid) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Quitar ${track.title}", tint = visuals.mutedForeground)
                        }
                    }
                }
            }
            items(existing.ytTracks, key = { "pe-yt-${it.videoId}" }) { yt ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                ) {
                    RemoteCoverImage(url = yt.thumbnailUrl, highResVideoId = yt.videoId, size = 44.dp, radius = 8.dp, contentDescription = yt.title)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(yt.title, style = MaterialTheme.typography.titleSmall, color = visuals.foreground, maxLines = 1)
                        Text(yt.channelTitle, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground, maxLines = 1)
                    }
                    IconButton(onClick = { onRemoveYtTrack(existing.id, yt.videoId) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Quitar ${yt.title}", tint = visuals.mutedForeground)
                    }
                }
            }
            item {
                Spacer(modifier = Modifier.height(28.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(CircleShape)
                        .background(visuals.surfaceElevated)
                        .clickable {
                            onDelete(existing.id)
                            onClose()
                        }
                ) {
                    Text("Eliminar lista", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = visuals.destructive)
                }
            }
        }
    }
}

private fun LazyListScope.playlistSuggestionsItems(
    suggestionsLoading: Boolean,
    suggestedYtTracks: List<YouTubeTrack>,
    suggestedCatalogTracks: List<Track>,
    onPlaySuggestedYt: (Int) -> Unit,
    onAddSuggestedYt: (YouTubeTrack) -> Unit,
    onPlaySuggestedLocal: (Int) -> Unit,
    onAddSuggestedLocal: (String) -> Unit
) {
    if (!suggestionsLoading && suggestedYtTracks.isEmpty() && suggestedCatalogTracks.isEmpty()) return
    item(key = "playlist_suggestions_header") {
        val visuals = LocalEssntVisuals.current
        Spacer(modifier = Modifier.height(26.dp))
        HorizontalDivider(
            color = visuals.border.copy(alpha = 0.45f),
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Text(
                text = "SUGERENCIAS PARA TU PLAYLIST",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.4.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = visuals.mutedForeground
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "7 canciones recomendadas basadas en las que ya están aquí",
                style = MaterialTheme.typography.bodySmall,
                color = visuals.mutedForeground
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
    if (suggestionsLoading && suggestedYtTracks.isEmpty()) {
        item(key = "playlist_suggestions_loading") {
            val visuals = LocalEssntVisuals.current
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                CircularProgressIndicator(
                    color = visuals.accent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Buscando 7 sugerencias acordes a tu playlist…",
                    style = MaterialTheme.typography.bodySmall,
                    color = visuals.mutedForeground
                )
            }
        }
    } else if (suggestedYtTracks.isNotEmpty()) {
        itemsIndexed(suggestedYtTracks.take(7), key = { _, yt -> "sugg-yt-${yt.videoId}" }) { i, yt ->
            val visuals = LocalEssntVisuals.current
            val (artist, songTitle) = YouTubeApi.extractArtistAndTitle(yt.title, yt.channelTitle)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPlaySuggestedYt(i) }
                    .padding(start = 20.dp, end = 10.dp, top = 8.dp, bottom = 8.dp)
            ) {
                RemoteCoverImage(
                    url = yt.thumbnailUrl,
                    highResVideoId = yt.videoId,
                    size = 48.dp,
                    radius = 10.dp,
                    contentDescription = songTitle
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = songTitle,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = visuals.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = visuals.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { onAddSuggestedYt(yt) },
                    modifier = Modifier.testTag("playlist_add_suggestion_yt_${yt.videoId}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Añadir $songTitle a la playlist",
                        tint = visuals.foreground
                    )
                }
            }
        }
    } else {
        itemsIndexed(suggestedCatalogTracks.take(7), key = { _, t -> "sugg-cat-${t.id}" }) { i, tr ->
            val visuals = LocalEssntVisuals.current
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPlaySuggestedLocal(i) }
                    .padding(start = 20.dp, end = 10.dp, top = 8.dp, bottom = 8.dp)
            ) {
                CoverImage(
                    resId = Catalog.coverResOf(tr),
                    size = 48.dp,
                    radius = 10.dp,
                    contentDescription = tr.title
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr.title,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = visuals.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = Catalog.artistNames(tr),
                        style = MaterialTheme.typography.bodySmall,
                        color = visuals.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { onAddSuggestedLocal(tr.id) },
                    modifier = Modifier.testTag("playlist_add_suggestion_local_${tr.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Añadir ${tr.title} a la playlist",
                        tint = visuals.foreground
                    )
                }
            }
        }
    }
}

