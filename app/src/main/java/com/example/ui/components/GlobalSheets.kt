package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.example.data.YouTubeAccountApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.ThumbDownOffAlt
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Catalog
import com.example.data.EssntUiState
import com.example.data.PlaylistMenuTarget
import com.example.data.Track
import com.example.data.UpdaterApi
import com.example.data.YouTubeApi
import com.example.data.YouTubePlaylist
import com.example.data.YouTubeTrack
import com.example.data.formatStorageBytes
import com.example.ui.theme.LocalEssntVisuals

@Composable
fun GlobalSheetsHost(
    state: EssntUiState,
    onCloseMenu: () -> Unit,
    onCloseYouTubeTrackMenu: () -> Unit = {},
    onClosePicker: () -> Unit,
    onCloseAccountSwitcher: () -> Unit,
    onCloseProfileSheet: () -> Unit,
    onCloseIntegrationsSheet: () -> Unit,
    onOpenAccountSwitcher: () -> Unit,
    onOpenIntegrationsSheet: () -> Unit,
    onOpenVibeAi: () -> Unit = {},
    onOpenLocalMusic: () -> Unit,
    onOpenDashboard: () -> Unit = {},
    onToggleLike: (String) -> Unit,
    onToggleYtLike: (YouTubeTrack) -> Unit = {},
    onDislike: (String) -> Unit,
    onOpenPicker: (String) -> Unit,
    onStartRadio: (String) -> Unit,
    onPlayNext: (String) -> Unit,
    onAddToQueue: (String) -> Unit,
    onPlayYouTubeNext: (YouTubeTrack) -> Unit = {},
    onAddYouTubeToQueue: (YouTubeTrack) -> Unit = {},
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenYouTubeAlbum: (YouTubeTrack) -> Unit = {},
    onOpenArtistProfile: (String) -> Unit = {},
    onFetchLyricsForLocal: (Track) -> Unit = {},
    onFetchLyricsForYouTube: (String, String) -> Unit = { _, _ -> },
    onSetSleep: (Int?) -> Unit,
    onAddToPlaylist: (String, String) -> Boolean,
    onCreatePlaylistWithTrack: (String) -> Unit,
    onOpenYouTubePlaylistPicker: (YouTubeTrack) -> Unit = {},
    onAddYouTubeToLocalPlaylist: (String, YouTubeTrack) -> Boolean = { _, _ -> false },
    onRemoveYouTubeFromLocalPlaylist: (String, String) -> Unit = { _, _ -> },
    onRemoveFromYouTubePlaylist: (String, String) -> Unit = { _, _ -> },
    onCreatePlaylistWithYouTubeTrack: (String, YouTubeTrack) -> Unit = { _, _ -> },
    onSwitchAccount: (String) -> Unit,
    onAddAccount: () -> Unit,
    onOpenAvatarEditor: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenAccountSettings: () -> Unit,
    onCloseLiveLyricsBubble: () -> Unit,
    onInstallUpdate: () -> Unit,
    onCancelUpdateDownload: () -> Unit,
    onDismissUpdateLater: (String) -> Unit,
    onCloseYouTubeAuthBubble: () -> Unit,
    onOpenYouTubeAuthBubble: () -> Unit,
    onGetYouTubeOAuthUrl: () -> String,
    onConnectYouTubeWithInput: (String) -> Unit,
    onConnectYouTubeWithAccessToken: (String) -> Unit = onConnectYouTubeWithInput,
    onSyncYouTubeHandle: (String) -> Unit = {},
    onSyncYouTube: () -> Unit = {},
    onDisconnectYouTube: () -> Unit,
    onCloseYouTubePlaylistPicker: () -> Unit,
    onAddVideoToYouTubePlaylist: (YouTubePlaylist, YouTubeTrack) -> Unit,
    onClosePlaylistMenu: () -> Unit = {},
    onDownloadLocalPlaylist: (String) -> Unit = {},
    onDownloadYouTubePlaylist: (YouTubePlaylist, List<YouTubeTrack>) -> Unit = { _, _ -> },
    onRemoveDownloadedPlaylist: (String) -> Unit = {},
    onPlayLocalPlaylist: (String, Boolean) -> Unit = { _, _ -> },
    onPlayYouTubePlaylistQueue: (List<YouTubeTrack>, Int, String) -> Unit = { _, _, _ -> },
    onPlayPlaylistNext: (PlaylistMenuTarget) -> Unit = {},
    onAddPlaylistToQueue: (PlaylistMenuTarget) -> Unit = {},
    onEditPlaylist: (String) -> Unit = {},
    onOpenExploreToAdd: () -> Unit = {},
    onSavePlaylistCopy: (PlaylistMenuTarget) -> Unit = {},
    onDeletePlaylist: (String) -> Unit = {},
    onToast: (String) -> Unit,
    bubbleTintOverride: Color? = null
) {
    val visuals = LocalEssntVisuals.current
    val context = LocalContext.current

    // Track contextual menu sheet
    val menuTrack = Catalog.getTrack(state.menuTrackId, state.localTracks)
    if (menuTrack != null) {
        val liked = menuTrack.id in state.liked
        val album = Catalog.albumOf(menuTrack)
        var showInfo by remember { mutableStateOf(false) }
        var sleepStep by remember { mutableIntStateOf(0) }
        val sleepSteps = listOf(null, 15, 30, 60)

        GlassBubbleDialog(
            onDismissRequest = onCloseMenu,
            tintOverride = bubbleTintOverride
        ) {
            val visuals = LocalEssntVisuals.current
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
                    .padding(top = 14.dp, bottom = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    CoverImage(resId = Catalog.coverResOf(menuTrack), size = 48.dp, radius = 10.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(menuTrack.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = visuals.foreground)
                        Text(Catalog.artistNames(menuTrack), style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    QuickActionTile(
                        icon = if (liked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        label = if (liked) "Favorita" else "Me gusta",
                        modifier = Modifier.weight(1f)
                    ) {
                        onToggleLike(menuTrack.id)
                        onToast(if (liked) "Quitada de favoritas" else "Guardada en favoritas")
                        onCloseMenu()
                    }
                    QuickActionTile(
                        icon = Icons.Rounded.Lyrics,
                        label = "Letra en vivo",
                        modifier = Modifier.weight(1f)
                    ) {
                        onCloseMenu()
                        onFetchLyricsForLocal(menuTrack)
                    }
                    QuickActionTile(
                        icon = Icons.Rounded.Share,
                        label = "Compartir",
                        modifier = Modifier.weight(1f)
                    ) {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "${menuTrack.title} — ${Catalog.artistNames(menuTrack)} en VIBEATS")
                        }
                        runCatching { context.startActivity(Intent.createChooser(send, "Compartir canción")) }
                        onCloseMenu()
                    }
                }
                HorizontalDivider(color = visuals.border, modifier = Modifier.padding(horizontal = 20.dp))
                SheetMenuItem(Icons.AutoMirrored.Rounded.PlaylistAdd, "Añadir a una lista") {
                    onCloseMenu()
                    onOpenPicker(menuTrack.id)
                }
                SheetMenuItem(Icons.Rounded.Radio, "Iniciar radio") {
                    onStartRadio(menuTrack.id)
                    onToast("Radio iniciada")
                    onCloseMenu()
                }
                SheetMenuItem(Icons.AutoMirrored.Rounded.PlaylistPlay, "Reproducir a continuación") {
                    onPlayNext(menuTrack.id)
                    onToast("Sonará a continuación")
                    onCloseMenu()
                }
                SheetMenuItem(Icons.Rounded.Add, "Agregar a la cola") {
                    onAddToQueue(menuTrack.id)
                    onToast("Agregada a la cola")
                    onCloseMenu()
                }
                SheetMenuItem(Icons.Rounded.ThumbDownOffAlt, "Menos canciones así") {
                    onDislike(menuTrack.id)
                    onToast("Verás menos canciones como esta")
                    onCloseMenu()
                }
                HorizontalDivider(color = visuals.border, modifier = Modifier.padding(horizontal = 20.dp))
                if (album != null) {
                    SheetMenuItem(Icons.Rounded.Album, "Entrar al álbum", album.title) {
                        onCloseMenu()
                        onOpenAlbum(album.id)
                    }
                }
                menuTrack.artistIds.firstOrNull()?.let { artistId ->
                    SheetMenuItem(Icons.Rounded.Person, "Entrar al artista", Catalog.artistNames(menuTrack)) {
                        onCloseMenu()
                        onOpenArtist(artistId)
                    }
                }
                SheetMenuItem(
                    icon = Icons.Rounded.Info,
                    label = "Información y créditos",
                    detail = if (showInfo) "${album?.kind ?: "Pista"} · ${album?.year ?: 2026} · ${Catalog.formatTime(menuTrack.duration)}" else null
                ) {
                    showInfo = !showInfo
                }
                SheetMenuItem(
                    icon = Icons.Rounded.Bedtime,
                    label = "Temporizador",
                    detail = state.sleepAt?.let {
                        "Se pausa en ${((it - System.currentTimeMillis()) / 60_000L).coerceAtLeast(1)} min"
                    } ?: "Apagado"
                ) {
                    sleepStep = (sleepStep + 1) % sleepSteps.size
                    onSetSleep(sleepSteps[sleepStep])
                }
            }
        }
    }

    // YouTube Track rich 3-dot Push Menu
    val menuYt = state.menuYouTubeTrack
    if (menuYt != null) {
        val isYtLiked = state.ytLiked.any { it.videoId == menuYt.videoId } ||
            state.ytAccountLiked.any { it.videoId == menuYt.videoId }
        val (parsedArtistRaw, parsedTitle) = YouTubeApi.extractArtistAndTitle(menuYt.title, menuYt.channelTitle)
        val cleanArtist = parsedArtistRaw
            .replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""VEVO$""", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { menuYt.channelTitle }
        val cleanTitle = parsedTitle.ifBlank { menuYt.title }
        var sleepStepYt by remember(menuYt.videoId) { mutableIntStateOf(0) }
        val sleepSteps = listOf(null, 15, 30, 60)

        GlassBubbleDialog(
            onDismissRequest = onCloseYouTubeTrackMenu,
            tintOverride = bubbleTintOverride
        ) {
            val visuals = LocalEssntVisuals.current
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
                    .padding(top = 14.dp, bottom = 14.dp)
                    .testTag("youtube_track_push_menu")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    RemoteCoverImage(
                        url = menuYt.thumbnailUrl,
                        highResVideoId = menuYt.videoId,
                        size = 50.dp,
                        radius = 10.dp,
                        contentDescription = menuYt.title
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            menuYt.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = visuals.foreground,
                            maxLines = 2
                        )
                        Text(menuYt.channelTitle, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    QuickActionTile(
                        icon = if (isYtLiked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        label = if (isYtLiked) "Favorita" else "Favoritos",
                        modifier = Modifier.weight(1f)
                    ) {
                        onToggleYtLike(menuYt)
                        onToast(if (isYtLiked) "Quitada de favoritas" else "Añadida a favoritas")
                        onCloseYouTubeTrackMenu()
                    }
                    QuickActionTile(
                        icon = Icons.Rounded.Lyrics,
                        label = "Letra",
                        modifier = Modifier.weight(1f)
                    ) {
                        onCloseYouTubeTrackMenu()
                        onFetchLyricsForYouTube(cleanTitle, cleanArtist)
                    }
                    QuickActionTile(
                        icon = Icons.Rounded.Share,
                        label = "Compartir",
                        modifier = Modifier.weight(1f)
                    ) {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "${menuYt.title} — ${menuYt.url} en VIBEATS")
                        }
                        runCatching { context.startActivity(Intent.createChooser(send, "Compartir canción")) }
                        onCloseYouTubeTrackMenu()
                    }
                }
                HorizontalDivider(color = visuals.border, modifier = Modifier.padding(horizontal = 20.dp))
                SheetMenuItem(
                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    label = "Añadir a una lista / playlist",
                    detail = "Listas de VIBEATS y playlists de YouTube"
                ) {
                    onCloseYouTubeTrackMenu()
                    onOpenYouTubePlaylistPicker(menuYt)
                }
                SheetMenuItem(
                    icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                    label = "Reproducir a continuación"
                ) {
                    onPlayYouTubeNext(menuYt)
                    onCloseYouTubeTrackMenu()
                }
                SheetMenuItem(
                    icon = Icons.Rounded.Add,
                    label = "Agregar a la cola"
                ) {
                    onAddYouTubeToQueue(menuYt)
                    onCloseYouTubeTrackMenu()
                }
                state.menuYouTubeContextPlaylistId?.let { ctxPlId ->
                    SheetMenuItem(
                        icon = Icons.Rounded.DeleteOutline,
                        label = "Eliminar de esta playlist"
                    ) {
                        if (ctxPlId.startsWith("yt:")) {
                            onRemoveFromYouTubePlaylist(ctxPlId.removePrefix("yt:"), menuYt.videoId)
                        } else {
                            onRemoveYouTubeFromLocalPlaylist(ctxPlId, menuYt.videoId)
                        }
                        onCloseYouTubeTrackMenu()
                    }
                }
                HorizontalDivider(color = visuals.border, modifier = Modifier.padding(horizontal = 20.dp))
                SheetMenuItem(
                    icon = Icons.Rounded.Album,
                    label = "Entrar al álbum",
                    detail = "Buscar álbum de $cleanTitle"
                ) {
                    onCloseYouTubeTrackMenu()
                    onOpenYouTubeAlbum(menuYt)
                }
                SheetMenuItem(
                    icon = Icons.Rounded.Person,
                    label = "Entrar al artista",
                    detail = cleanArtist
                ) {
                    onCloseYouTubeTrackMenu()
                    onOpenArtistProfile(cleanArtist)
                }
                SheetMenuItem(
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    label = "Abrir en YouTube",
                    detail = menuYt.channelTitle
                ) {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(menuYt.url))) }
                    onCloseYouTubeTrackMenu()
                }
                SheetMenuItem(
                    icon = Icons.Rounded.Bedtime,
                    label = "Temporizador",
                    detail = state.sleepAt?.let {
                        "Se pausa en ${((it - System.currentTimeMillis()) / 60_000L).coerceAtLeast(1)} min"
                    } ?: "Apagado"
                ) {
                    sleepStepYt = (sleepStepYt + 1) % sleepSteps.size
                    onSetSleep(sleepSteps[sleepStepYt])
                }
            }
        }
    }

    // Playlist rich 3-dot Options Menu (Local, Editorial & YouTube playlists)
    val menuPlaylistTarget = state.menuPlaylistTarget
    if (menuPlaylistTarget != null) {
        val localPl = (menuPlaylistTarget as? PlaylistMenuTarget.Local)?.let { target ->
            state.playlists.firstOrNull { it.id == target.playlistId }
                ?: Catalog.editorial.firstOrNull { it.id == target.playlistId }
        }
        val ytTarget = menuPlaylistTarget as? PlaylistMenuTarget.YouTube
        if (localPl != null || ytTarget != null) {
            val plIdForDownload = localPl?.id ?: "yt_${ytTarget!!.playlist.id}"
            val plTitle = localPl?.title ?: ytTarget!!.playlist.title
            val plOwner = localPl?.owner ?: "YouTube"
            val plTracksLocal = localPl?.trackIds?.mapNotNull { Catalog.getTrack(it, state.localTracks) }.orEmpty()
            val plYtTracks = localPl?.ytTracks ?: ytTarget?.tracks.orEmpty()
            val totalCount = plTracksLocal.size + plYtTracks.size
            val isMine = localPl != null && !localPl.editorial
            val isDownloading = plIdForDownload in state.downloadingPlaylistIds ||
                (ytTarget != null && ytTarget.playlist.id in state.downloadingPlaylistIds)
            val downloadedEntry = state.downloadedPlaylists.firstOrNull {
                it.id == plIdForDownload || (ytTarget != null && it.id == "yt_${ytTarget.playlist.id}")
            }
            var confirmDeletePl by remember(plIdForDownload) { mutableStateOf(false) }

            GlassBubbleDialog(
                onDismissRequest = onClosePlaylistMenu,
                tintOverride = bubbleTintOverride
            ) {
                val sheetVisuals = LocalEssntVisuals.current
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                        .padding(top = 14.dp, bottom = 14.dp)
                        .testTag("playlist_options_sheet")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        val ytHeroThumb = plYtTracks.firstOrNull()?.thumbnailUrl ?: ytTarget?.playlist?.thumbnailUrl
                        val ytHeroVid = plYtTracks.firstOrNull()?.videoId
                        when {
                            plTracksLocal.isNotEmpty() -> MosaicCover(tracks = plTracksLocal, size = 54.dp, radius = 12.dp)
                            !ytHeroThumb.isNullOrBlank() || ytHeroVid != null -> RemoteCoverImage(
                                url = ytHeroThumb,
                                highResVideoId = ytHeroVid,
                                size = 54.dp,
                                radius = 12.dp,
                                contentDescription = plTitle
                            )
                            else -> MosaicCover(tracks = emptyList(), size = 54.dp, radius = 12.dp)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = plTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = sheetVisuals.foreground,
                                maxLines = 2
                            )
                            val countLabel = if (totalCount > 0) "$totalCount canciones" else "Playlist"
                            val dlSuffix = downloadedEntry?.let { " · Descargada (${formatStorageBytes(it.sizeBytes)})" }.orEmpty()
                            Text(
                                text = "$plOwner · $countLabel$dlSuffix",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (downloadedEntry != null) sheetVisuals.accent else sheetVisuals.mutedForeground
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        QuickActionTile(
                            icon = Icons.Rounded.PlayArrow,
                            label = "Reproducir",
                            modifier = Modifier.weight(1f)
                        ) {
                            onClosePlaylistMenu()
                            if (localPl != null) {
                                onPlayLocalPlaylist(localPl.id, false)
                            } else if (ytTarget != null) {
                                if (ytTarget.tracks.isNotEmpty()) {
                                    onPlayYouTubePlaylistQueue(ytTarget.tracks, 0, ytTarget.playlist.title)
                                } else {
                                    onToast("Abre la playlist primero para cargar sus pistas")
                                }
                            }
                        }
                        QuickActionTile(
                            icon = Icons.Rounded.Shuffle,
                            label = "Aleatorio",
                            modifier = Modifier.weight(1f)
                        ) {
                            onClosePlaylistMenu()
                            if (localPl != null) {
                                onPlayLocalPlaylist(localPl.id, true)
                            } else if (ytTarget != null) {
                                if (ytTarget.tracks.isNotEmpty()) {
                                    onPlayYouTubePlaylistQueue(ytTarget.tracks.shuffled(), 0, ytTarget.playlist.title)
                                } else {
                                    onToast("Abre la playlist primero para mezclar sus pistas")
                                }
                            }
                        }
                        QuickActionTile(
                            icon = Icons.Rounded.Share,
                            label = "Compartir",
                            modifier = Modifier.weight(1f)
                        ) {
                            val shareText = if (ytTarget != null) {
                                "Escucha la playlist \"$plTitle\" en VIBEATS (https://www.youtube.com/playlist?list=${ytTarget.playlist.id})"
                            } else {
                                "Escucha la playlist \"$plTitle\" en VIBEATS ($totalCount pistas)"
                            }
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            runCatching { context.startActivity(Intent.createChooser(send, "Compartir playlist")) }
                            onClosePlaylistMenu()
                        }
                    }

                    HorizontalDivider(color = sheetVisuals.border, modifier = Modifier.padding(horizontal = 20.dp))

                    if (isDownloading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = sheetVisuals.accent
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Descargando playlist…", style = MaterialTheme.typography.bodyLarge, color = sheetVisuals.foreground)
                                Text("Guardando portadas, letras y archivos en Descargas", style = MaterialTheme.typography.bodySmall, color = sheetVisuals.mutedForeground)
                            }
                        }
                    } else if (downloadedEntry != null) {
                        SheetMenuItem(
                            icon = Icons.Rounded.DownloadDone,
                            label = "Eliminar de Descargas",
                            detail = "Ocupa ${formatStorageBytes(downloadedEntry.sizeBytes)} en el almacenamiento de la app"
                        ) {
                            onRemoveDownloadedPlaylist(plIdForDownload)
                            onClosePlaylistMenu()
                        }
                    } else {
                        SheetMenuItem(
                            icon = Icons.Rounded.Download,
                            label = "Descargar playlist",
                            detail = "Guarda en Descargas y suma al almacenamiento de VIBEATS"
                        ) {
                            if (localPl != null) {
                                onDownloadLocalPlaylist(localPl.id)
                            } else if (ytTarget != null) {
                                onDownloadYouTubePlaylist(ytTarget.playlist, ytTarget.tracks)
                            }
                            onClosePlaylistMenu()
                        }
                    }

                    SheetMenuItem(
                        icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                        label = "Reproducir a continuación"
                    ) {
                        onPlayPlaylistNext(menuPlaylistTarget)
                        onClosePlaylistMenu()
                    }
                    SheetMenuItem(
                        icon = Icons.Rounded.Add,
                        label = "Añadir a la cola"
                    ) {
                        onAddPlaylistToQueue(menuPlaylistTarget)
                        onClosePlaylistMenu()
                    }

                    HorizontalDivider(color = sheetVisuals.border, modifier = Modifier.padding(horizontal = 20.dp))

                    if (isMine && localPl != null) {
                        SheetMenuItem(
                            icon = Icons.Rounded.Edit,
                            label = "Editar nombre y detalles"
                        ) {
                            onClosePlaylistMenu()
                            onEditPlaylist(localPl.id)
                        }
                        SheetMenuItem(
                            icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            label = "Añadir canciones"
                        ) {
                            onClosePlaylistMenu()
                            onOpenExploreToAdd()
                        }
                        SheetMenuItem(
                            icon = Icons.Rounded.DeleteOutline,
                            label = if (confirmDeletePl) "Toca otra vez para eliminar" else "Eliminar playlist",
                            detail = if (confirmDeletePl) "Esta acción eliminará la lista de tu biblioteca" else null
                        ) {
                            if (!confirmDeletePl) {
                                confirmDeletePl = true
                            } else {
                                onDeletePlaylist(localPl.id)
                                onClosePlaylistMenu()
                            }
                        }
                    } else {
                        SheetMenuItem(
                            icon = Icons.Rounded.CheckCircle,
                            label = "Guardar copia en Tu biblioteca",
                            detail = "Crea tu propia versión editable"
                        ) {
                            onSavePlaylistCopy(menuPlaylistTarget)
                            onClosePlaylistMenu()
                        }
                    }
                }
            }
        }
    }

    // Playlist picker sheet
    val pickerTrack = Catalog.getTrack(state.pickerTrackId, state.localTracks)
    if (pickerTrack != null) {
        GlassBubbleDialog(
            onDismissRequest = onClosePicker,
            tintOverride = bubbleTintOverride
        ) {
            val visuals = LocalEssntVisuals.current
            Column(modifier = Modifier.padding(top = 16.dp, bottom = 16.dp)) {
                Text(
                    "Añadir a una lista",
                    style = MaterialTheme.typography.titleLarge,
                    color = visuals.foreground,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onClosePicker()
                            onCreatePlaylistWithTrack(pickerTrack.id)
                        }
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(visuals.surfaceElevated)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = visuals.foreground)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Nueva lista", style = MaterialTheme.typography.titleMedium, color = visuals.foreground)
                }
                state.playlists.forEach { pl ->
                    val alreadyHas = pickerTrack.id in pl.trackIds
                    val plTracks = pl.trackIds.mapNotNull { Catalog.getTrack(it, state.localTracks) }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val added = onAddToPlaylist(pl.id, pickerTrack.id)
                                onToast(if (added) "Añadida a ${pl.title}" else "Ya estaba en ${pl.title}")
                                onClosePicker()
                            }
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        MosaicCover(tracks = plTracks, size = 48.dp, radius = 10.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        val totalCount = pl.trackIds.size + pl.ytTracks.size
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pl.title, style = MaterialTheme.typography.titleMedium, color = visuals.foreground)
                            Text("$totalCount pistas", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                        }
                        if (alreadyHas) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = visuals.accent)
                        }
                    }
                }
            }
        }
    }

    // Account Switcher Liquid Glass Sheet
    if (state.showAccountSwitcher) {
        GlassBubbleDialog(onDismissRequest = onCloseAccountSwitcher) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(20.dp)
            ) {
                Text("Cuentas de VIBEATS", style = MaterialTheme.typography.titleLarge, color = visuals.foreground)
                if (state.accounts.isEmpty()) {
                    Text(
                        "No hay sesiones iniciadas en este dispositivo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = visuals.mutedForeground
                    )
                } else {
                    state.accounts.forEach { acc ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (acc.id == state.currentAccountId) visuals.surfaceElevated else visuals.background)
                                .clickable { onSwitchAccount(acc.id) }
                                .padding(14.dp)
                        ) {
                            UserAvatarView(
                                avatar = acc.avatar,
                                firstName = acc.firstName,
                                lastName = acc.lastName,
                                fallbackName = acc.name,
                                isSignedIn = true,
                                size = 44.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(acc.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = visuals.foreground)
                                Text(acc.email, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                            }
                            if (acc.id == state.currentAccountId) {
                                Icon(Icons.Rounded.Check, contentDescription = "Cuenta activa", tint = visuals.accent)
                            }
                        }
                    }
                }
                Button(
                    onClick = {
                        onCloseAccountSwitcher()
                        onAddAccount()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Continuar con Google")
                }
                Text(
                    text = "Configuración de cuenta",
                    style = MaterialTheme.typography.labelLarge,
                    color = visuals.mutedForeground,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable {
                            onCloseAccountSwitcher()
                            onOpenSettings()
                        }
                        .padding(12.dp)
                )
            }
        }
    }

    // Profile Push Sheet: Profile header on top, Configuraciones below, Integraciones below that
    if (state.showProfileSheet) {
        val account = state.currentAccount
        val displayName = account?.name ?: state.displayUserName
        val displaySubtitle = account?.let { "${it.handle} · ${it.email}" } ?: "Sin sesión iniciada · Toca para entrar"

        GlassBubbleDialog(onDismissRequest = onCloseProfileSheet) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .testTag("profile_push_sheet")
            ) {
                // Top: Profile card
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(visuals.surfaceElevated)
                        .border(0.7.dp, visuals.border, RoundedCornerShape(22.dp))
                        .clickable {
                            onCloseProfileSheet()
                            if (account == null) onAddAccount() else onOpenAccountSwitcher()
                        }
                        .padding(16.dp)
                        .testTag("profile_sheet_header")
                ) {
                    UserAvatarView(
                        avatar = state.userAvatar,
                        firstName = state.userFirstName,
                        lastName = state.userLastName,
                        fallbackName = displayName.takeIf { it != "Tu perfil" }.orEmpty(),
                        isSignedIn = state.isSignedInWithGoogle || account != null,
                        size = 54.dp,
                        contentDescription = "Foto de perfil"
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = visuals.foreground
                        )
                        Text(
                            text = displaySubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = visuals.mutedForeground
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = visuals.mutedForeground
                    )
                }

                // Menu items: Personalizar avatar -> Configuraciones -> Integraciones
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(visuals.surfaceElevated)
                        .border(0.7.dp, visuals.border, RoundedCornerShape(22.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onCloseProfileSheet()
                                onOpenAvatarEditor()
                            }
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                            .testTag("profile_sheet_avatar")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(visuals.background)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = visuals.foreground, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Editar avatar",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = visuals.foreground
                            )
                            Text(
                                text = "Colores vibrantes, estilo o foto",
                                style = MaterialTheme.typography.bodySmall,
                                color = visuals.mutedForeground
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = visuals.mutedForeground)
                    }

                    HorizontalDivider(
                        color = visuals.border,
                        thickness = 0.6.dp,
                        modifier = Modifier.padding(start = 70.dp, end = 16.dp)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onCloseProfileSheet()
                                onOpenSettings()
                            }
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                            .testTag("profile_sheet_settings")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(visuals.background)
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, tint = visuals.foreground, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Configuraciones",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = visuals.foreground
                            )
                            Text(
                                text = "Apariencia, audio, descargas y más",
                                style = MaterialTheme.typography.bodySmall,
                                color = visuals.mutedForeground
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = visuals.mutedForeground)
                    }

                    HorizontalDivider(
                        color = visuals.border,
                        thickness = 0.6.dp,
                        modifier = Modifier.padding(start = 70.dp, end = 16.dp)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onCloseProfileSheet()
                                onOpenIntegrationsSheet()
                            }
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                            .testTag("profile_sheet_integrations")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(visuals.background)
                        ) {
                            Icon(Icons.Rounded.Hub, contentDescription = null, tint = visuals.foreground, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Integraciones",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = visuals.foreground
                            )
                            Text(
                                text = "LRCLIB, música local y servicios externos",
                                style = MaterialTheme.typography.bodySmall,
                                color = visuals.mutedForeground
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = visuals.mutedForeground)
                    }

                    HorizontalDivider(
                        color = visuals.border,
                        thickness = 0.6.dp,
                        modifier = Modifier.padding(start = 70.dp, end = 16.dp)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onCloseProfileSheet()
                                onOpenVibeAi()
                            }
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                            .testTag("profile_sheet_vibe_assistant")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(visuals.background)
                        ) {
                            EssntLogo(size = 18.dp)
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "VIBE ASISTEMT",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = visuals.foreground
                            )
                            Text(
                                text = "Chat inteligente con IA y control de VIBEATS",
                                style = MaterialTheme.typography.bodySmall,
                                color = visuals.mutedForeground
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = visuals.mutedForeground)
                    }
                }
            }
        }
    }

    // Integrations Sheet
    if (state.showIntegrationsSheet) {
        GlassBubbleDialog(onDismissRequest = onCloseIntegrationsSheet) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .testTag("integrations_sheet")
            ) {
                Text(
                    text = "Integraciones",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = visuals.foreground
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(visuals.surfaceElevated)
                        .border(0.7.dp, visuals.border, RoundedCornerShape(22.dp))
                ) {
                    IntegrationRow(
                        icon = Icons.Rounded.Lyrics,
                        title = "LRCLIB · Letras sincronizadas",
                        detail = "API HTTPS pública conectada en vivo",
                        status = "Conectado",
                        active = true
                    )
                    HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                    IntegrationRow(
                        icon = Icons.Rounded.FolderOpen,
                        title = "Música local (Android)",
                        detail = "Importa y reproduce tus archivos de audio",
                        status = "Activa",
                        active = true,
                        onClick = {
                            onCloseIntegrationsSheet()
                            onOpenLocalMusic()
                        }
                    )
                    HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                    val ytReady = YouTubeApi.isConfigured
                    IntegrationRow(
                        icon = Icons.Rounded.VideoLibrary,
                        title = "YouTube Data API v3 (Integrada)",
                        detail = if (ytReady) "Preconfigurada en la app · No modificable" else "Configuración fija integrada",
                        status = "Fija",
                        active = ytReady
                    )
                    HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                    val connectedDashboardCount = state.dashboardApis.count { it.connected }
                    IntegrationRow(
                        icon = Icons.Rounded.Hub,
                        title = "My Dashboard · Tus APIs",
                        detail = if (state.dashboardApis.isEmpty()) {
                            "Conecta Spotify, Apple Music, YouTube u otra API"
                        } else {
                            "$connectedDashboardCount conectada(s) de ${state.dashboardApis.size}"
                        },
                        status = if (connectedDashboardCount > 0) "$connectedDashboardCount activas" else "Abrir",
                        active = connectedDashboardCount > 0,
                        onClick = {
                            onCloseIntegrationsSheet()
                            onOpenDashboard()
                        }
                    )
                    HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                    IntegrationRow(
                        icon = Icons.Rounded.Person,
                        title = "Cuenta de YouTube (OAuth)",
                        detail = if (state.isYouTubeConnected) {
                            "${state.ytProfile?.title ?: "Conectada"} · ${state.ytUserPlaylists.size} playlists"
                        } else {
                            "Conecta tu cuenta para cargar y guardar playlists"
                        },
                        status = if (state.isYouTubeConnected) "Activa" else "Conectar",
                        active = state.isYouTubeConnected,
                        onClick = {
                            onCloseIntegrationsSheet()
                            onOpenYouTubeAuthBubble()
                        }
                    )
                    HorizontalDivider(color = visuals.border, thickness = 0.6.dp, modifier = Modifier.padding(horizontal = 16.dp))
                    IntegrationRow(
                        icon = Icons.Rounded.Tv,
                        title = "Google Cast / AirPlay / Auto",
                        detail = "Disponible al integrar SDK externo",
                        status = "Pendiente",
                        active = false
                    )
                }
                Button(
                    onClick = {
                        onCloseIntegrationsSheet()
                        onOpenAccountSettings()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Ver ajustes de cuenta e integraciones", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    // Live LRCLIB Lyrics Push Bubble (for Search & YouTube results)
    if (state.showLiveLyricsBubble) {
        GlassBubbleDialog(
            onDismissRequest = onCloseLiveLyricsBubble,
            tintOverride = bubbleTintOverride
        ) {
            val visuals = LocalEssntVisuals.current
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .testTag("live_lyrics_bubble")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Lyrics, contentDescription = null, tint = visuals.accent, modifier = Modifier.size(22.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.liveLyricsTitle.ifBlank { "Letra" },
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = visuals.foreground
                        )
                        Text(
                            text = state.liveLyricsArtist.ifBlank { "LRCLIB" },
                            style = MaterialTheme.typography.bodySmall,
                            color = visuals.mutedForeground
                        )
                    }
                }
                HorizontalDivider(color = visuals.border, thickness = 0.6.dp)
                when {
                    state.liveLyricsLoading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(vertical = 18.dp)
                        ) {
                            CircularProgressIndicator(color = visuals.foreground, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            Text("Consultando LRCLIB…", style = MaterialTheme.typography.bodyMedium, color = visuals.mutedForeground)
                        }
                    }
                    state.liveLyricsError != null -> {
                        Text(
                            text = state.liveLyricsError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = visuals.destructive,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                    !state.liveLyricsResult?.synced.isNullOrEmpty() -> {
                        val lines = state.liveLyricsResult?.synced.orEmpty()
                        val listState = rememberLazyListState()
                        val matchesPlaying = state.activeYouTubeTrack?.let { yt ->
                            yt.title.contains(state.liveLyricsTitle, ignoreCase = true) ||
                                state.liveLyricsTitle.contains(YouTubeApi.extractArtistAndTitle(yt.title, yt.channelTitle).second, ignoreCase = true)
                        } ?: false
                        val activePosSec = if (matchesPlaying) state.ytPositionSec else -1f
                        val activeIdx = if (activePosSec >= 0f) lines.indexOfLast { it.at <= activePosSec + 0.18f } else -1
                        var lastBubbleScrollMs by remember { mutableStateOf(0L) }
                        LaunchedEffect(listState.isScrollInProgress) {
                            if (listState.isScrollInProgress) {
                                lastBubbleScrollMs = android.os.SystemClock.elapsedRealtime()
                            }
                        }
                        LaunchedEffect(activeIdx, lastBubbleScrollMs) {
                            if (activeIdx >= 0) {
                                val elapsed = android.os.SystemClock.elapsedRealtime() - lastBubbleScrollMs
                                if (lastBubbleScrollMs > 0L && elapsed < 4500L) {
                                    kotlinx.coroutines.delay((4500L - elapsed).coerceAtLeast(150L))
                                }
                                while (listState.isScrollInProgress) {
                                    kotlinx.coroutines.delay(180L)
                                }
                                if (lastBubbleScrollMs == 0L || android.os.SystemClock.elapsedRealtime() - lastBubbleScrollMs >= 4500L) {
                                    runCatching { listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0)) }
                                }
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (matchesPlaying) "Letra en vivo · LRCLIB" else "Letras sincronizadas · LRCLIB",
                                style = MaterialTheme.typography.labelSmall,
                                color = visuals.accent
                            )
                            LazyColumn(
                                state = listState,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 320.dp)
                            ) {
                                itemsIndexed(lines) { idx, line ->
                                    val isCurrent = idx == activeIdx
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = Catalog.formatTime(line.at.toInt()),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isCurrent) visuals.accent else visuals.mutedForeground
                                        )
                                        Text(
                                            text = line.text,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                                            ),
                                            color = if (isCurrent || activeIdx < 0) visuals.foreground else visuals.mutedForeground
                                        )
                                    }
                                }
                            }
                        }
                    }
                    !state.liveLyricsResult?.plain.isNullOrBlank() -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Letra disponible (sin sincronización) · LRCLIB",
                                style = MaterialTheme.typography.labelSmall,
                                color = visuals.mutedForeground
                            )
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 320.dp)
                            ) {
                                item {
                                    Text(
                                        text = state.liveLyricsResult?.plain.orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = visuals.foreground
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        Text(
                            text = "No se encontraron letras para esta canción en LRCLIB.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = visuals.mutedForeground,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                }
                Button(
                    onClick = onCloseLiveLyricsBubble,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Cerrar")
                }
            }
        }
    }

    // Official Update Available Push Bubble (Illustration + Info + Instalar ahora / Más tarde + real download bar + Cancelar)
    val updateManifest = state.availableUpdate
    if (state.showUpdateDialog && updateManifest != null) {
        GlassBubbleDialog(
            onDismissRequest = {
                if (state.updateDownloading) onCancelUpdateDownload()
                else onDismissUpdateLater(updateManifest.version)
            }
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .testTag("update_available_bubble")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(visuals.surfaceElevated)
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = visuals.foreground, modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ACTUALIZACIÓN DISPONIBLE",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            ),
                            color = visuals.foreground
                        )
                        Text(
                            text = "v${updateManifest.version} · ${updateManifest.sizeLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = visuals.mutedForeground
                        )
                    }
                }

                // What's New Liquid Glass illustration
                Image(
                    painter = painterResource(id = R.drawable.img_update_banner),
                    contentDescription = "Novedades de VIBEATS",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(0.7.dp, visuals.border, RoundedCornerShape(20.dp))
                )

                // Release Info / Changelog
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(visuals.surfaceElevated)
                        .padding(14.dp)
                ) {
                    Text(
                        text = updateManifest.summary,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = visuals.foreground
                    )
                    Text(
                        text = "Canal: ${updateManifest.releaseChannel}" +
                            (if (updateManifest.versionCode > 0) " · build ${updateManifest.versionCode}" else ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = visuals.mutedForeground
                    )
                    updateManifest.sha256?.let { sha ->
                        Text(
                            text = "SHA-256: ${sha.take(16)}…${sha.takeLast(8)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = visuals.foreground.copy(alpha = 0.78f)
                        )
                    }
                    updateManifest.changelog.forEach { note ->
                        Text(
                            text = "• $note",
                            style = MaterialTheme.typography.bodySmall,
                            color = visuals.mutedForeground
                        )
                    }
                }

                // Real download progress bar OR Error banner
                if (state.updateDownloading) {
                    val prog = state.updateProgress
                    val pct = (prog.fraction * 100f).toInt().coerceIn(0, 100)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (prog.totalBytes > 0L) "Descargando… $pct%" else "Descargando paquete…",
                                style = MaterialTheme.typography.labelLarge,
                                color = visuals.foreground
                            )
                            Text(
                                text = buildString {
                                    append(UpdaterApi.formatBytes(prog.downloadedBytes))
                                    if (prog.totalBytes > 0L) {
                                        append(" / ")
                                        append(UpdaterApi.formatBytes(prog.totalBytes))
                                    }
                                    if (prog.speedBytesPerSec > 0L) {
                                        append(" · ")
                                        append(UpdaterApi.formatBytes(prog.speedBytesPerSec))
                                        append("/s")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = visuals.mutedForeground
                            )
                        }
                        // Thumb-less capsule progress bar matching Apple Music style
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(visuals.border)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(prog.fraction.coerceIn(0.03f, 1f))
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(visuals.foreground)
                            )
                        }
                        Button(
                            onClick = onCancelUpdateDownload,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = visuals.surfaceElevated,
                                contentColor = visuals.foreground
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("update_cancel_button")
                        ) {
                            Text("Cancelar", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                        }
                    }
                } else {
                    state.updateDownloadError?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = visuals.destructive,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { onDismissUpdateLater(updateManifest.version) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = visuals.surfaceElevated,
                                contentColor = visuals.foreground
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("update_later_button")
                        ) {
                            Text("Más tarde", style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = onInstallUpdate,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = visuals.foreground,
                                contentColor = visuals.background
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("update_install_button")
                        ) {
                            Text("Instalar ahora", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }

    // Native Google OAuth 2.0 YouTube Account Connect Push Bubble (Android AuthorizationClient)
    if (state.showYouTubeAuthBubble) {
        var tokenOrCode by remember { mutableStateOf("") }
        var publicHandleInput by remember { mutableStateOf("") }
        var nativeAuthError by remember { mutableStateOf<String?>(null) }
        var nativeAuthBusy by remember { mutableStateOf(false) }

        val ytAuthLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartIntentSenderForResult()
        ) { result ->
            nativeAuthBusy = false
            if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                runCatching {
                    Identity.getAuthorizationClient(context)
                        .getAuthorizationResultFromIntent(result.data)
                }.onSuccess { authResult ->
                    val token = authResult.accessToken
                    val hasYtScope = authResult.grantedScopes.isEmpty() ||
                        authResult.grantedScopes.any { it.contains("youtube", ignoreCase = true) }
                    when {
                        token.isNullOrBlank() ->
                            nativeAuthError = "Google no devolvió un token de acceso para YouTube."
                        !hasYtScope ->
                            nativeAuthError = "Debes marcar el permiso de YouTube al aceptar el inicio de sesión con Google."
                        else -> {
                            nativeAuthError = null
                            onConnectYouTubeWithAccessToken(token)
                        }
                    }
                }.onFailure { err ->
                    nativeAuthError = err.message ?: "No se pudo completar la autorización con Google."
                }
            } else {
                nativeAuthError = "Autorización cancelada."
            }
        }

        val launchNativeGoogleAuth: () -> Unit = {
            nativeAuthError = null
            nativeAuthBusy = true
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(YouTubeAccountApi.SCOPE_YOUTUBE_SSL)))
                .build()
            Identity.getAuthorizationClient(context)
                .authorize(request)
                .addOnSuccessListener { authResult ->
                    if (authResult.hasResolution()) {
                        val pending = authResult.pendingIntent
                        if (pending != null) {
                            runCatching {
                                ytAuthLauncher.launch(
                                    IntentSenderRequest.Builder(pending.intentSender).build()
                                )
                            }.onFailure { err ->
                                nativeAuthBusy = false
                                nativeAuthError = err.message ?: "No se pudo abrir la ventana de Google."
                            }
                        } else {
                            nativeAuthBusy = false
                            nativeAuthError = "Google Play Services no devolvió el selector de cuentas."
                        }
                    } else {
                        nativeAuthBusy = false
                        val token = authResult.accessToken
                        val hasYtScope = authResult.grantedScopes.isEmpty() ||
                            authResult.grantedScopes.any { it.contains("youtube", ignoreCase = true) }
                        if (!token.isNullOrBlank() && hasYtScope) {
                            onConnectYouTubeWithAccessToken(token)
                        } else if (!hasYtScope) {
                            nativeAuthError = "Debes conceder el permiso de YouTube para sincronizar tus listas."
                        } else {
                            nativeAuthError = "No se obtuvo acceso a YouTube."
                        }
                    }
                }
                .addOnFailureListener { err ->
                    nativeAuthBusy = false
                    nativeAuthError = err.message ?: "Error al iniciar la autorización nativa con Google."
                }
        }

        GlassBubbleDialog(onDismissRequest = onCloseYouTubeAuthBubble) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .testTag("youtube_oauth_bubble")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(visuals.surfaceElevated)
                    ) {
                        Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = visuals.foreground, modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.isYouTubeConnected) "Cuenta de YouTube conectada" else "Conectar cuenta de YouTube",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = visuals.foreground
                        )
                        Text(
                            text = "Google OAuth · o listas públicas por @usuario",
                            style = MaterialTheme.typography.bodySmall,
                            color = visuals.mutedForeground
                        )
                    }
                }

                if (state.isYouTubeConnected) {
                    Text(
                        text = "Sesión activa como ${state.ytProfile?.title ?: "tu cuenta de Google"}. ${state.ytUserPlaylists.size} playlists · ${state.ytAccountLiked.size} favoritas sincronizadas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = visuals.mutedForeground
                    )
                    if (state.ytAccountLoading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 2.dp)
                        ) {
                            CircularProgressIndicator(color = visuals.foreground, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Text("Sincronizando con YouTube…", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                        }
                    }
                    state.ytAccountError?.let { err ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(err, style = MaterialTheme.typography.bodySmall, color = visuals.destructive)
                            Text(
                                text = "Copiar detalle del error",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = visuals.accent,
                                modifier = Modifier
                                    .clickable {
                                        val cm = context.getSystemService(android.content.ClipboardManager::class.java)
                                        cm?.setPrimaryClip(android.content.ClipData.newPlainText("ESSNT YouTube Error", err))
                                        onToast("Detalle copiado")
                                    }
                                    .padding(vertical = 4.dp)
                            )
                        }
                    }
                    nativeAuthError?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall, color = visuals.destructive)
                    }
                    if (!state.ytAccountError.isNullOrBlank()) {
                        OutlinedTextField(
                            value = publicHandleInput,
                            onValueChange = { publicHandleInput = it },
                            placeholder = { Text("@usuario de YouTube (playlists públicas)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { onSyncYouTubeHandle(publicHandleInput) },
                            enabled = !state.ytAccountLoading && publicHandleInput.isNotBlank(),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = visuals.surfaceElevated, contentColor = visuals.foreground),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Text("Importar playlists públicas de @usuario")
                        }
                    }
                    Button(
                        onClick = onSyncYouTube,
                        enabled = !state.ytAccountLoading && !nativeAuthBusy,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("youtube_oauth_sync_now")
                    ) {
                        Text(if (state.ytAccountLoading) "Sincronizando…" else "Sincronizar ahora")
                    }
                    Button(
                        onClick = launchNativeGoogleAuth,
                        enabled = !nativeAuthBusy && !state.ytAccountLoading,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.ytNeedsReconnect || state.ytAccountError != null) visuals.accent else visuals.surfaceElevated,
                            contentColor = if (state.ytNeedsReconnect || state.ytAccountError != null) visuals.background else visuals.foreground
                        ),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("youtube_oauth_reconnect")
                    ) {
                        Text(if (nativeAuthBusy) "Abriendo Google…" else "Reconectar con Google")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                onDisconnectYouTube()
                                onCloseYouTubeAuthBubble()
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = visuals.surfaceElevated, contentColor = visuals.foreground),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Desconectar") }
                        Button(
                            onClick = onCloseYouTubeAuthBubble,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = visuals.surfaceElevated, contentColor = visuals.foreground),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Listo") }
                    }
                } else {
                    Text(
                        text = "Inicia sesión con Google para ver tus playlists de YouTube, tus videos con Me gusta y guardar canciones directamente en tus listas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = visuals.mutedForeground
                    )

                    Button(
                        enabled = !nativeAuthBusy && !state.ytAccountLoading,
                        onClick = launchNativeGoogleAuth,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("youtube_oauth_open_browser")
                    ) {
                        Text(
                            if (nativeAuthBusy) "Abriendo Google…" else "Conectar con cuenta de Google",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    nativeAuthError?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall, color = visuals.destructive)
                    }

                    HorizontalDivider(color = visuals.border, thickness = 0.6.dp)
                    Text(
                        text = "O importa tus playlists públicas con tu @usuario:",
                        style = MaterialTheme.typography.labelSmall,
                        color = visuals.mutedForeground
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = publicHandleInput,
                            onValueChange = { publicHandleInput = it },
                            placeholder = { Text("@miusuario") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onSyncYouTubeHandle(publicHandleInput) },
                            enabled = !state.ytAccountLoading && publicHandleInput.isNotBlank(),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = visuals.surfaceElevated, contentColor = visuals.foreground),
                            modifier = Modifier.height(48.dp)
                        ) { Text("Importar") }
                    }

                    HorizontalDivider(color = visuals.border, thickness = 0.6.dp)
                    Text(
                        text = "¿Prefieres pegar un token o código de autorización?",
                        style = MaterialTheme.typography.labelSmall,
                        color = visuals.mutedForeground
                    )
                    OutlinedTextField(
                        value = tokenOrCode,
                        onValueChange = { tokenOrCode = it },
                        placeholder = { Text("ya29… o código 4/0A…") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("youtube_oauth_input")
                    )

                    state.ytAccountError?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall, color = visuals.destructive)
                    }

                    if (state.ytAccountLoading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            CircularProgressIndicator(color = visuals.foreground, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Text("Verificando con Google…", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onCloseYouTubeAuthBubble,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = visuals.surfaceElevated, contentColor = visuals.foreground),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Cerrar") }
                        Button(
                            onClick = { onConnectYouTubeWithInput(tokenOrCode) },
                            enabled = !state.ytAccountLoading && tokenOrCode.isNotBlank(),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("youtube_oauth_submit")
                        ) { Text("Conectar") }
                    }
                }
            }
        }
    }

    // Add YouTube Song to Local ESSNT Playlists & Connected YouTube Playlists Push Bubble
    val ytPickerTrack = state.pickerYouTubeTrack
    if (ytPickerTrack != null) {
        var creatingNew by remember(ytPickerTrack.videoId) { mutableStateOf(false) }
        var newListTitle by remember(ytPickerTrack.videoId) { mutableStateOf("") }
        var addingPlaylistId by remember(ytPickerTrack.videoId) { mutableStateOf<String?>(null) }

        GlassBubbleDialog(
            onDismissRequest = onCloseYouTubePlaylistPicker,
            tintOverride = bubbleTintOverride
        ) {
            val visuals = LocalEssntVisuals.current
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
                    .padding(vertical = 16.dp)
                    .testTag("youtube_playlist_picker_sheet")
            ) {
                Text(
                    text = "Añadir a una lista",
                    style = MaterialTheme.typography.titleLarge,
                    color = visuals.foreground,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                )
                Text(
                    text = ytPickerTrack.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = visuals.mutedForeground,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))

                // Create new local playlist inline
                if (creatingNew) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                    ) {
                        OutlinedTextField(
                            value = newListTitle,
                            onValueChange = { newListTitle = it },
                            label = { Text("Nombre de la nueva lista") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { creatingNew = false },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = visuals.surfaceElevated, contentColor = visuals.foreground),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Cancelar") }
                            Button(
                                onClick = {
                                    if (newListTitle.isNotBlank()) {
                                        onCreatePlaylistWithYouTubeTrack(newListTitle.trim(), ytPickerTrack)
                                        onCloseYouTubePlaylistPicker()
                                    }
                                },
                                enabled = newListTitle.isNotBlank(),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Crear y añadir") }
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { creatingNew = true }
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(visuals.surfaceElevated)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = visuals.foreground)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Nueva lista en VIBEATS", style = MaterialTheme.typography.titleMedium, color = visuals.foreground)
                    }
                }

                // Local ESSNT Playlists
                if (state.playlists.isNotEmpty()) {
                    Text(
                        text = "TUS LISTAS EN VIBEATS",
                        style = MaterialTheme.typography.labelSmall,
                        color = visuals.mutedForeground,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                    )
                    state.playlists.forEach { pl ->
                        val alreadyHas = pl.ytTracks.any { it.videoId == ytPickerTrack.videoId }
                        val plTracks = pl.trackIds.mapNotNull { Catalog.getTrack(it, state.localTracks) }
                        val totalCount = plTracks.size + pl.ytTracks.size
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val added = onAddYouTubeToLocalPlaylist(pl.id, ytPickerTrack)
                                    onToast(if (added) "Añadida a “${pl.title}”" else "Ya estaba en “${pl.title}”")
                                    onCloseYouTubePlaylistPicker()
                                }
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            if (plTracks.isEmpty() && pl.ytTracks.isNotEmpty()) {
                                RemoteCoverImage(
                                    url = pl.ytTracks.first().thumbnailUrl,
                                    highResVideoId = pl.ytTracks.first().videoId,
                                    size = 46.dp,
                                    radius = 10.dp,
                                    contentDescription = pl.title
                                )
                            } else {
                                MosaicCover(tracks = plTracks, size = 46.dp, radius = 10.dp)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.title, style = MaterialTheme.typography.titleMedium, color = visuals.foreground)
                                Text("$totalCount pistas", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                            }
                            Icon(
                                imageVector = if (alreadyHas) Icons.Rounded.Check else Icons.Rounded.Add,
                                contentDescription = if (alreadyHas) "Ya añadida" else "Añadir",
                                tint = if (alreadyHas) visuals.accent else visuals.foreground
                            )
                        }
                    }
                }

                // YouTube OAuth Playlists
                HorizontalDivider(color = visuals.border, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                Text(
                    text = "PLAYLISTS DE YOUTUBE",
                    style = MaterialTheme.typography.labelSmall,
                    color = visuals.mutedForeground,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                )
                if (state.ytUserPlaylists.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !state.isYouTubeConnected) {
                                onCloseYouTubePlaylistPicker()
                                onOpenYouTubeAuthBubble()
                            }
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = if (state.isYouTubeConnected) {
                                "No encontramos playlists en tu cuenta de YouTube."
                            } else {
                                "Conecta tu cuenta de YouTube aquí para guardar también en YouTube."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = visuals.accent
                        )
                    }
                } else {
                    state.ytUserPlaylists.forEach { pl ->
                        val isAddingThis = addingPlaylistId == pl.id
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = addingPlaylistId == null) {
                                    addingPlaylistId = pl.id
                                    onAddVideoToYouTubePlaylist(pl, ytPickerTrack)
                                }
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            RemoteCoverImage(url = pl.thumbnailUrl, size = 46.dp, radius = 10.dp, contentDescription = pl.title)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.title, style = MaterialTheme.typography.titleMedium, color = visuals.foreground)
                                Text("${pl.itemCount} videos", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                            }
                            if (isAddingThis) {
                                CircularProgressIndicator(
                                    color = visuals.foreground,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(Icons.Rounded.Add, contentDescription = "Añadir", tint = visuals.foreground)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IntegrationRow(
    icon: ImageVector,
    title: String,
    detail: String,
    status: String,
    active: Boolean,
    onClick: (() -> Unit)? = null
) {
    val visuals = LocalEssntVisuals.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (active) visuals.foreground else visuals.mutedForeground, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = visuals.foreground)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (active) visuals.foreground else visuals.background)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = status,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (active) visuals.background else visuals.mutedForeground
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val visuals = LocalEssntVisuals.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(68.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(visuals.surfaceElevated)
            .clickable(onClick = onClick)
    ) {
        Icon(icon, contentDescription = label, tint = visuals.foreground, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = visuals.foreground)
    }
}

@Composable
private fun SheetMenuItem(
    icon: ImageVector,
    label: String,
    detail: String? = null,
    onClick: () -> Unit
) {
    val visuals = LocalEssntVisuals.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = visuals.foreground, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = visuals.foreground)
            AnimatedVisibility(
                visible = detail != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Text(detail.orEmpty(), style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
            }
        }
    }
}
