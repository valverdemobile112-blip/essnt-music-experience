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
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import android.content.Intent
import com.example.data.Catalog
import com.example.data.DownloadedPlaylist
import com.example.data.EssntUiState
import com.example.data.YouTubeApi
import com.example.data.YouTubeTrack
import com.example.data.formatStorageBytes
import com.example.ui.components.EmptyState
import com.example.ui.components.GlassIconButton
import com.example.ui.components.MosaicCover
import com.example.ui.components.RemoteCoverImage
import com.example.ui.components.SectionTitle
import com.example.ui.components.SwipeTrackRow
import com.example.ui.components.TrackRow
import com.example.ui.components.YouTubeTrackRow
import com.example.ui.theme.LocalEssntVisuals
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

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
    state: EssntUiState,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayDownloaded: (DownloadedPlaylist, Boolean) -> Unit,
    onOpenDownloadedPlaylist: (DownloadedPlaylist) -> Unit,
    onDeleteDownload: (String) -> Unit,
    onOpenDownloadSettings: () -> Unit,
    onOpenStorageSettings: () -> Unit
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    val downloads = state.downloadedPlaylists

    LazyColumn(
        contentPadding = PaddingValues(bottom = bottomPadding),
        modifier = Modifier
            .fillMaxSize()
            .background(visuals.background)
            .testTag("downloads_screen")
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                GlassIconButton(icon = Icons.AutoMirrored.Rounded.ArrowBack, label = "Atrás", onClick = onBack)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Descargas", style = MaterialTheme.typography.headlineMedium, color = visuals.foreground)
                    Text(
                        text = if (downloads.isEmpty()) "0 playlists offline" else "${downloads.size} listas · ${formatStorageBytes(state.storageStats.downloadsBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = visuals.mutedForeground
                    )
                }
            }
        }

        // Storage usage & Settings card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(visuals.surface)
                    .border(0.7.dp, visuals.border, RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(visuals.accent.copy(alpha = 0.14f))
                    ) {
                        Icon(Icons.Rounded.Storage, contentDescription = null, tint = visuals.accent)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Espacio ocupado en Descargas",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = visuals.foreground
                        )
                        Text(
                            text = "${formatStorageBytes(state.storageStats.downloadsBytes)} en almacenamiento interno · ${formatStorageBytes(state.storageStats.totalBytes)} totales en la app",
                            style = MaterialTheme.typography.bodySmall,
                            color = visuals.mutedForeground
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(visuals.surfaceElevated)
                            .clickable(onClick = onOpenDownloadSettings)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = visuals.foreground, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ajustes", style = MaterialTheme.typography.labelLarge, color = visuals.foreground)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(visuals.surfaceElevated)
                            .clickable(onClick = onOpenStorageSettings)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Rounded.Storage, contentDescription = null, tint = visuals.foreground, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Almacenamiento", style = MaterialTheme.typography.labelLarge, color = visuals.foreground)
                    }
                }
            }
        }

        if (downloads.isEmpty()) {
            item {
                Spacer(modifier = Modifier.height(24.dp))
                EmptyState(
                    icon = Icons.Rounded.Download,
                    title = "Sin playlists descargadas",
                    body = "Abre el menú de tres puntos (⋮) de cualquier playlist para descargarla aquí. Su peso real se sumará automáticamente al almacenamiento de VIBEATS.",
                    actionLabel = "Ajustes de descargas",
                    onAction = onOpenDownloadSettings
                )
            }
        } else {
            item {
                SectionTitle(title = "Playlists guardadas (${downloads.size})")
            }
            itemsIndexed(downloads, key = { _, dl -> "dl-${dl.id}" }) { _, entry ->
                DownloadedPlaylistRow(
                    entry = entry,
                    state = state,
                    onPlay = { onPlayDownloaded(entry, false) },
                    onShuffle = { onPlayDownloaded(entry, true) },
                    onOpen = { onOpenDownloadedPlaylist(entry) },
                    onDelete = { onDeleteDownload(entry.id) }
                )
            }
        }
    }
}

@Composable
private fun DownloadedPlaylistRow(
    entry: DownloadedPlaylist,
    state: EssntUiState,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val visuals = LocalEssntVisuals.current
    val coverPath = entry.coverArtPaths.values.firstOrNull()
    val localFileBitmap by produceState<android.graphics.Bitmap?>(initialValue = null, coverPath) {
        value = if (!coverPath.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val f = File(coverPath)
                    if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
                }.getOrNull()
            }
        } else null
    }
    val localTracks = entry.localTrackIds.mapNotNull { Catalog.getTrack(it, state.localTracks) }
    val totalTracks = entry.localTrackIds.size + entry.ytTracks.size
    val detailParts = buildList {
        add("$totalTracks pistas")
        if (entry.localAudioPaths.isNotEmpty()) add("${entry.localAudioPaths.size} audios offline")
        if (entry.cachedLyricsCount > 0) add("${entry.cachedLyricsCount} letras")
    }.joinToString(" · ")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(visuals.surface)
            .border(0.7.dp, visuals.border, RoundedCornerShape(20.dp))
            .clickable(onClick = onOpen)
            .padding(14.dp)
            .testTag("downloaded_playlist_card_${entry.id}")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            when {
                localFileBitmap != null -> Image(
                    bitmap = localFileBitmap!!.asImageBitmap(),
                    contentDescription = entry.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(60.dp).clip(RoundedCornerShape(14.dp))
                )
                localTracks.isNotEmpty() -> MosaicCover(tracks = localTracks, size = 60.dp, radius = 14.dp)
                entry.ytTracks.isNotEmpty() -> RemoteCoverImage(
                    url = entry.ytTracks.first().thumbnailUrl,
                    highResVideoId = entry.ytTracks.first().videoId,
                    size = 60.dp,
                    radius = 14.dp,
                    contentDescription = entry.title
                )
                else -> MosaicCover(tracks = emptyList(), size = 60.dp, radius = 14.dp)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = visuals.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = detailParts,
                    style = MaterialTheme.typography.bodySmall,
                    color = visuals.mutedForeground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(visuals.accent.copy(alpha = 0.14f))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = formatStorageBytes(entry.sizeBytes),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                        color = visuals.accent
                    )
                }
            }
            IconButton(
                onClick = onPlay,
                modifier = Modifier.testTag("download_play_${entry.id}")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Reproducir descarga", tint = visuals.foreground)
            }
            IconButton(
                onClick = onShuffle,
                modifier = Modifier.testTag("download_shuffle_${entry.id}")
            ) {
                Icon(Icons.Rounded.Shuffle, contentDescription = "Reproducir en aleatorio", tint = visuals.mutedForeground)
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("download_delete_${entry.id}")
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar descarga", tint = visuals.mutedForeground)
            }
        }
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
