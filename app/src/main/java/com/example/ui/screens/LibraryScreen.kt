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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Catalog
import com.example.data.EssntUiState
import com.example.data.YouTubeApi
import com.example.data.YouTubePlaylist
import com.example.data.YouTubeTrack
import com.example.ui.components.CoverImage
import com.example.ui.components.EssntLogo
import com.example.ui.components.GlassIconButton
import com.example.ui.components.NavRow
import com.example.ui.components.PlaylistTile
import com.example.ui.components.RemoteCoverImage
import com.example.ui.components.SectionTitle
import com.example.ui.components.SwipeTrackRow
import com.example.ui.components.UserAvatarView
import com.example.ui.components.YouTubeTrackRow
import com.example.ui.theme.LocalEssntVisuals
import com.example.ui.theme.OnArt

@Composable
fun LibraryScreen(
    state: EssntUiState,
    bottomPadding: Dp,
    onOpenHistory: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenReplay: () -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenYouTubePlaylist: (YouTubePlaylist) -> Unit,
    onConnectYouTube: () -> Unit,
    onReconnectYouTube: () -> Unit = onConnectYouTube,
    onSyncYouTube: () -> Unit,
    onDisconnectYouTube: () -> Unit,
    onPlayYouTubeQueue: (List<YouTubeTrack>, Int, String) -> Unit,
    onFetchLyricsForYouTube: (String, String) -> Unit,
    onOpenYouTubeTrackMenu: (YouTubeTrack) -> Unit,
    onOpenYouTubePlaylistPicker: (YouTubeTrack) -> Unit = {},
    onPlayYouTubeNext: (YouTubeTrack) -> Unit = {},
    onOpenDownloads: () -> Unit,
    onOpenLocalMusic: () -> Unit,
    onCreatePlaylist: () -> Unit,
    onOpenFlow: () -> Unit = {},
    onOpenSmartLibrary: () -> Unit = {},
    onOpenStats: () -> Unit = {},
    onOpenDashboard: () -> Unit = {}
) {
    val visuals = LocalEssntVisuals.current
    val context = LocalContext.current
    val graphite = Brush.linearGradient(listOf(Color(0xFF34343A), Color(0xFF17171A), Color(0xFF060607)))
    val displayName = (state.ytProfile?.title ?: state.currentAccount?.name ?: "Tu biblioteca").uppercase()
    val totalLikedYt = (state.ytAccountLiked + state.ytLiked).distinctBy { it.videoId }

    val statCards = listOf(
        Triple(
            "TU EXPERIENCIA MUSICAL",
            Catalog.formatMiles(state.seconds / 60L),
            "MINUTOS LOCALES · ${state.ytHistory.size + state.history.size} escuchadas"
        ),
        Triple(
            "YOUTUBE CONECTADO",
            if (state.isYouTubeConnected) "${state.ytUserPlaylists.size} playlists" else "Sin conectar",
            if (state.isYouTubeConnected) {
                "${state.ytAccountLiked.size} favoritas · ${state.ytProfile?.title ?: "Cuenta activa"}"
            } else {
                "Toca la tarjeta de abajo"
            }
        )
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(visuals.background),
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp)
            ) {
                GlassIconButton(icon = Icons.Rounded.History, label = "Historial", onClick = onOpenHistory)
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenProfile),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.ytProfile?.avatarUrl != null) {
                        RemoteCoverImage(url = state.ytProfile.avatarUrl, size = 44.dp, radius = 22.dp, contentDescription = "Perfil")
                    } else {
                        UserAvatarView(
                            avatar = state.userAvatar,
                            firstName = state.userFirstName,
                            lastName = state.userLastName,
                            fallbackName = state.currentAccount?.name.orEmpty(),
                            isSignedIn = state.isSignedInWithGoogle || state.currentAccount != null,
                            size = 44.dp,
                            contentDescription = "Perfil"
                        )
                    }
                }
            }
            Text(
                text = "Biblioteca",
                style = MaterialTheme.typography.displayLarge,
                color = visuals.foreground,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
        }

        // Graphite Stats Cards
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(statCards) { (eyebrow, value, foot) ->
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .width(308.dp)
                            .height(190.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(graphite)
                            .clickable(onClick = onOpenReplay)
                            .padding(22.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(eyebrow, style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp), color = OnArt.dim)
                            EssntLogo(size = 18.dp, color = OnArt.fg)
                        }
                        Text(value, style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp), color = OnArt.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Column {
                            Text(displayName, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp), color = OnArt.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(foot, style = MaterialTheme.typography.bodySmall, color = OnArt.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Real Google OAuth YouTube Account Connection Card
        item {
            SectionTitle(title = "Cuenta de YouTube")
            if (state.isYouTubeConnected) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(visuals.surface)
                        .border(0.7.dp, visuals.border, RoundedCornerShape(22.dp))
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.ytProfile?.avatarUrl != null) {
                            RemoteCoverImage(url = state.ytProfile.avatarUrl, size = 48.dp, radius = 24.dp, contentDescription = state.ytProfile.title)
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(48.dp).clip(CircleShape).background(visuals.surfaceElevated)
                            ) {
                                Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = visuals.foreground)
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.ytProfile?.title ?: "Cuenta conectada",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = visuals.foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = state.ytProfile?.handle?.let {
                                    "$it · ${state.ytUserPlaylists.size} playlists · ${state.ytAccountLiked.size} favoritas"
                                } ?: "${state.ytUserPlaylists.size} playlists · ${state.ytAccountLiked.size} favoritas",
                                style = MaterialTheme.typography.bodySmall,
                                color = visuals.mutedForeground
                            )
                        }
                        if (state.ytAccountLoading) {
                            CircularProgressIndicator(color = visuals.foreground, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        } else {
                            IconButton(onClick = onSyncYouTube) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Sincronizar YouTube", tint = visuals.foreground)
                            }
                        }
                    }
                    state.ytAccountError?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall, color = visuals.destructive)
                    }
                    if (state.ytUserPlaylists.isEmpty() && state.ytAccountError == null && !state.ytAccountLoading) {
                        Text(
                            text = "No encontramos playlists en esta cuenta todavía. Toca Sincronizar para volver a consultar YouTube.",
                            style = MaterialTheme.typography.bodySmall,
                            color = visuals.mutedForeground
                        )
                    }
                    if (state.ytNeedsReconnect || state.ytAccountError != null) {
                        Button(
                            onClick = onReconnectYouTube,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = visuals.accent, contentColor = visuals.background),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("library_reconnect_youtube_button")
                        ) { Text("Reconectar con Google") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onSyncYouTube,
                            enabled = !state.ytAccountLoading,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("library_sync_youtube_button")
                        ) { Text("Sincronizar") }
                        Button(
                            onClick = onDisconnectYouTube,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = visuals.surfaceElevated, contentColor = visuals.foreground),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("library_disconnect_youtube_button")
                        ) { Text("Desconectar") }
                    }
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(visuals.surface)
                        .border(0.7.dp, visuals.border, RoundedCornerShape(22.dp))
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = visuals.foreground, modifier = Modifier.size(28.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Conecta tu YouTube con Google OAuth", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = visuals.foreground)
                            Text("Carga tus playlists reales, tus Me gusta y añade canciones directamente.", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                        }
                    }
                    Button(
                        onClick = onConnectYouTube,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("library_connect_youtube_button")
                    ) {
                        Text("Conectar cuenta de YouTube")
                    }
                }
            }
        }

        // User's Real YouTube Playlists Shelf
        if (state.ytUserPlaylists.isNotEmpty()) {
            item {
                SectionTitle(title = "Tus playlists de YouTube")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(state.ytUserPlaylists, key = { "lib-ytpl-${it.id}" }) { pl ->
                        Column(
                            modifier = Modifier
                                .width(154.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenYouTubePlaylist(pl) }
                        ) {
                            RemoteCoverImage(url = pl.thumbnailUrl, size = 154.dp, radius = 16.dp, contentDescription = pl.title)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(pl.title, style = MaterialTheme.typography.titleSmall, color = visuals.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${pl.itemCount} videos", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                        }
                    }
                }
            }
        }

        // Real YouTube Liked / Starred Songs
        if (totalLikedYt.isNotEmpty()) {
            item { SectionTitle(title = "Favoritas de YouTube") }
            itemsIndexed(totalLikedYt.take(6), key = { _, y -> "lib-ytlike-${y.videoId}" }) { i, yt ->
                SwipeTrackRow(
                    state = state,
                    onSwipePlayNext = { onPlayYouTubeNext(yt) },
                    onSwipeAddToPlaylist = { onOpenYouTubePlaylistPicker(yt) }
                ) {
                    YouTubeTrackRow(
                        track = yt,
                        isCurrent = state.isPureYouTubeSession && state.activeYouTubeTrack?.videoId == yt.videoId,
                        onClick = { onPlayYouTubeQueue(totalLikedYt, i, "Favoritas de YouTube") },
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

        // Quick Links
        item {
            Spacer(modifier = Modifier.height(10.dp))
            NavRow(
                icon = Icons.Rounded.Star,
                label = "Favoritas locales",
                value = state.liked.size.toString(),
                onClick = { onOpenPlaylist("liked") }
            )
            NavRow(
                icon = Icons.Rounded.Download,
                label = "Descargas",
                onClick = onOpenDownloads
            )
            NavRow(
                icon = Icons.Rounded.AutoAwesome,
                label = "ESSNT Flow",
                value = if (state.flowSessions.isNotEmpty()) "${state.flowSessions.size}" else null,
                onClick = onOpenFlow
            )
            NavRow(
                icon = Icons.Rounded.AutoFixHigh,
                label = "Biblioteca inteligente",
                onClick = onOpenSmartLibrary
            )
            NavRow(
                icon = Icons.Rounded.BarChart,
                label = "Estadísticas",
                onClick = onOpenStats
            )
            NavRow(
                icon = Icons.Rounded.Hub,
                label = "My Dashboard",
                value = "${state.dashboardApis.count { it.connected }} APIs",
                onClick = onOpenDashboard
            )
            NavRow(
                icon = Icons.Rounded.Folder,
                label = "Música local",
                value = if (state.localTracks.isNotEmpty()) state.localTracks.size.toString() else null,
                last = true,
                onClick = onOpenLocalMusic
            )
        }

        // Local User-Created Playlists
        item {
            SectionTitle(title = "Listas locales", action = "Nueva lista", onAction = onCreatePlaylist)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .width(154.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenPlaylist("liked") }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(154.dp).clip(RoundedCornerShape(16.dp)).background(graphite)
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = OnArt.fg, modifier = Modifier.size(54.dp))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Favoritas locales", style = MaterialTheme.typography.titleSmall, color = visuals.foreground, maxLines = 1)
                        Text("${state.liked.size} pistas", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                    }
                }
                items(state.playlists, key = { it.id }) { pl ->
                    PlaylistTile(playlist = pl, localTracks = state.localTracks, onClick = { onOpenPlaylist(pl.id) })
                }
            }
        }
    }
}
