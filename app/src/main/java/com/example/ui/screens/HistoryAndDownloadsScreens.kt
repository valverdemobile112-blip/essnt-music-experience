package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import android.content.Intent
import com.example.data.Catalog
import com.example.data.EssntUiState
import com.example.data.YouTubeApi
import com.example.data.YouTubeTrack
import com.example.ui.components.EmptyState
import com.example.ui.components.GlassIconButton
import com.example.ui.components.SectionTitle
import com.example.ui.components.SwipeTrackRow
import com.example.ui.components.TrackRow
import com.example.ui.components.YouTubeTrackRow
import com.example.ui.theme.LocalEssntVisuals
import androidx.compose.ui.platform.LocalContext

@Composable
fun HistoryScreen(
    state: EssntUiState,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onClearHistory: () -> Unit,
    onExplore: () -> Unit,
    onPlayTracks: (List<String>, Int, String) -> Unit,
    onPlayYouTubeQueue: (List<YouTubeTrack>, Int, String) -> Unit,
    onFetchLyricsForYouTube: (String, String) -> Unit,
    onOpenYouTubeTrackMenu: (YouTubeTrack) -> Unit,
    onOpenYouTubePlaylistPicker: (YouTubeTrack) -> Unit = {},
    onPlayYouTubeNext: (YouTubeTrack) -> Unit = {},
    onPlayNextLocal: (String) -> Unit = {},
    onOpenTrackPicker: (String) -> Unit = {},
    onOpenTrackMenu: (String) -> Unit
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    val context = LocalContext.current
    val ids = state.history.map { it.id }
    val isEmpty = state.ytHistory.isEmpty() && state.history.isEmpty()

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
                Spacer(modifier = Modifier.width(12.dp))
                Text("Historial", style = MaterialTheme.typography.headlineMedium, color = visuals.foreground, modifier = Modifier.weight(1f))
                if (!isEmpty) {
                    Text(
                        "Borrar",
                        style = MaterialTheme.typography.labelLarge,
                        color = visuals.mutedForeground,
                        modifier = Modifier.clickable(onClick = onClearHistory).padding(12.dp)
                    )
                }
            }
        }
        if (isEmpty) {
            item {
                EmptyState(
                    icon = Icons.Rounded.History,
                    title = "Historial vacío",
                    body = "Las canciones que escuches quedarán aquí, de la más reciente a la más antigua.",
                    actionLabel = "Explorar música",
                    onAction = onExplore
                )
            }
        } else {
            if (state.ytHistory.isNotEmpty()) {
                item { SectionTitle(title = "YouTube reciente") }
                itemsIndexed(state.ytHistory, key = { _, y -> "hyt-${y.videoId}" }) { i, yt ->
                    SwipeTrackRow(
                        state = state,
                        onSwipePlayNext = { onPlayYouTubeNext(yt) },
                        onSwipeAddToPlaylist = { onOpenYouTubePlaylistPicker(yt) }
                    ) {
                        YouTubeTrackRow(
                            track = yt,
                            isCurrent = state.isPureYouTubeSession && state.activeYouTubeTrack?.videoId == yt.videoId,
                            onClick = { onPlayYouTubeQueue(state.ytHistory, i, "Historial") },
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
            if (state.history.isNotEmpty()) {
                item { SectionTitle(title = "Archivos locales") }
                itemsIndexed(state.history, key = { i, h -> "${h.id}-$i" }) { i, entry ->
                    val track = Catalog.getTrack(entry.id, state.localTracks)
                    if (track != null) {
                        SwipeTrackRow(
                            state = state,
                            onSwipePlayNext = { onPlayNextLocal(track.id) },
                            onSwipeAddToPlaylist = { onOpenTrackPicker(track.id) }
                        ) {
                            TrackRow(
                                track = track,
                                isCurrent = !state.isPureYouTubeSession && state.currentTrackId == track.id,
                                trailingText = Catalog.timeAgo(entry.at),
                                onClick = { onPlayTracks(ids, i, "Historial") },
                                onMore = { onOpenTrackMenu(track.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DownloadsScreen(
    bottomPadding: Dp,
    onBack: () -> Unit,
    onOpenDownloadSettings: () -> Unit
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(visuals.background)
            .statusBarsPadding()
            .padding(bottom = bottomPadding)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            GlassIconButton(icon = Icons.AutoMirrored.Rounded.ArrowBack, label = "Atrás", onClick = onBack)
            Spacer(modifier = Modifier.width(12.dp))
            Text("Descargas", style = MaterialTheme.typography.headlineMedium, color = visuals.foreground)
        }
        Spacer(modifier = Modifier.weight(1f))
        EmptyState(
            icon = Icons.Rounded.Download,
            title = "Sin descargas todavía",
            body = "Escuchar sin conexión se activará al conectar un catálogo con licencia. Tus preferencias de descarga ya se guardan.",
            actionLabel = "Ajustes de descargas",
            onAction = onOpenDownloadSettings
        )
        Spacer(modifier = Modifier.weight(1f))
    }
}

@Composable
fun LocalMusicScreen(
    state: EssntUiState,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onImportAudio: (List<Uri>) -> Unit,
    onRemoveLocalTrack: (String) -> Unit,
    onPlayTracks: (List<String>, Int, String) -> Unit,
    onOpenTrackMenu: (String) -> Unit
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onImportAudio(uris)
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
                Spacer(modifier = Modifier.width(12.dp))
                Text("Música local", style = MaterialTheme.typography.headlineMedium, color = visuals.foreground, modifier = Modifier.weight(1f))
            }
            Button(
                onClick = { picker.launch(arrayOf("audio/*")) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp).height(52.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Importar archivos de audio", style = MaterialTheme.typography.labelLarge)
            }
        }
        if (state.localTracks.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.FolderOpen,
                    title = "Sin archivos importados",
                    body = "Importa canciones MP3, M4A, WAV o FLAC desde tu teléfono. Se reproducen con el motor nativo de Android."
                )
            }
        } else {
            itemsIndexed(state.localTracks, key = { _, t -> t.id }) { i, track ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TrackRow(
                        track = track,
                        isCurrent = state.currentTrackId == track.id,
                        showDuration = true,
                        onClick = { onPlayTracks(state.localTracks.map { it.id }, i, "Música local") },
                        onMore = { onOpenTrackMenu(track.id) },
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onRemoveLocalTrack(track.id) }, modifier = Modifier.padding(end = 8.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Quitar archivo", tint = visuals.mutedForeground)
                    }
                }
            }
        }
    }
}
