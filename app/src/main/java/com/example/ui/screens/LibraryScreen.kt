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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Catalog
import com.example.data.EssntUiState
import com.example.data.ReplayStats
import com.example.data.YouTubeApi
import com.example.data.YouTubePlaylist
import com.example.data.YouTubeTrack
import com.example.ui.components.CoverImage
import com.example.ui.components.DeepGlassActionChip
import com.example.ui.components.EssntLogo
import com.example.ui.components.GlassBubbleDialog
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
    onOpenLocalPlaylistMenu: (String) -> Unit = {},
    onOpenYouTubePlaylistMenu: (YouTubePlaylist, List<YouTubeTrack>) -> Unit = { _, _ -> },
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
    onOpenDashboard: () -> Unit = {},
    onOpenExperience: (String) -> Unit = {},
    onImportPlaylistUrl: (String) -> Unit = {},
    onCreateColabPlaylist: (String) -> Unit = {},
    vibeFlameState: com.example.vibeflame.VibeFlameState = com.example.vibeflame.VibeFlameState(),
    onOpenVibeFlame: () -> Unit = {}
) {
    val visuals = LocalEssntVisuals.current
    val context = LocalContext.current
    val graphite = Brush.linearGradient(listOf(Color(0xFF34343A), Color(0xFF17171A), Color(0xFF060607)))
    val displayName = (state.ytProfile?.title ?: state.currentAccount?.name ?: "Tu biblioteca").uppercase()
    val totalLikedYt = (state.ytAccountLiked + state.ytLiked).distinctBy { it.videoId }
    val year = remember { ReplayStats.yearAt(System.currentTimeMillis()) }
    val summary = remember(state.replayPlays, year) { ReplayStats.summarize(state.replayPlays, year) }

    var showPlusMenu by remember { mutableStateOf(false) }
    var importMode by remember { mutableStateOf<String?>(null) } // "youtube", "spotify", "colab"
    var inputText by remember { mutableStateOf("") }
    var libraryFilter by remember { mutableStateOf("Todo") }
    var libraryQuery by remember { mutableStateOf("") }
    val normalizedLibQuery = libraryQuery.trim().lowercase()

    data class ExpCardData(
        val sectionId: String,
        val eyebrow: String,
        val value: String,
        val foot: String,
        val brush: Brush,
        val artUrl: String? = null,
        val artVideoId: String? = null,
        val artTitle: String? = null,
        val artArtist: String? = null
    )

    val topSong = summary.songs.firstOrNull()
    val topArtist = summary.artists.firstOrNull()
    val topAlbum = summary.albums.firstOrNull()
    val topGenre = summary.genres.firstOrNull()
    val exactMinutes = summary.trackedMinutes.toLong()
    val topPlaylistThumb = state.ytUserPlaylists.firstOrNull()?.thumbnailUrl

    val statCards = listOf(
        ExpCardData(
            sectionId = "todo",
            eyebrow = "TU EXPERIENCIA MUSICAL",
            value = "${Catalog.formatMiles(exactMinutes)} min",
            foot = "${summary.total} plays reales · ${summary.unique} temas únicos",
            brush = Brush.linearGradient(listOf(Color(0xB85B21B6), Color(0xCCBE185D), Color(0xE80A0A0F))),
            artUrl = topSong?.track?.thumbnailUrl,
            artVideoId = topSong?.track?.videoId,
            artTitle = topSong?.name,
            artArtist = topSong?.subtitle
        ),
        ExpCardData(
            sectionId = "artistas",
            eyebrow = "TOP ARTISTAS",
            value = topArtist?.name ?: "Descubre",
            foot = if (topArtist != null) "${ReplayStats.formatListeningDuration(topArtist.listeningSeconds)} · Ver lista" else "Top 5 artistas oficiales",
            brush = Brush.linearGradient(listOf(Color(0xB89D174D), Color(0xCC4A1942), Color(0xE809090C))),
            artUrl = topArtist?.track?.thumbnailUrl,
            artVideoId = topArtist?.track?.videoId,
            artTitle = topArtist?.track?.title,
            artArtist = topArtist?.name
        ),
        ExpCardData(
            sectionId = "canciones",
            eyebrow = "TOP CANCIONES",
            value = topSong?.name ?: "Sin ranking",
            foot = if (topSong != null) "${ReplayStats.formatListeningDuration(topSong.listeningSeconds)} · ${topSong.count} plays" else "Tus himnos oficiales",
            brush = Brush.linearGradient(listOf(Color(0xB80369A1), Color(0xCC0F3460), Color(0xE807090F))),
            artUrl = topSong?.track?.thumbnailUrl,
            artVideoId = topSong?.track?.videoId,
            artTitle = topSong?.name,
            artArtist = topSong?.subtitle
        ),
        ExpCardData(
            sectionId = "albumes",
            eyebrow = "TOP ÁLBUMES",
            value = topAlbum?.name ?: "Álbumes",
            foot = if (topAlbum != null) "${ReplayStats.formatListeningDuration(topAlbum.listeningSeconds)} · Oficial" else "Solo álbumes oficiales",
            brush = Brush.linearGradient(listOf(Color(0xB8C2410C), Color(0xCC431407), Color(0xE8090807))),
            artUrl = topAlbum?.track?.thumbnailUrl,
            artVideoId = topAlbum?.track?.videoId,
            artTitle = topAlbum?.name,
            artArtist = topAlbum?.subtitle
        ),
        ExpCardData(
            sectionId = "playlists",
            eyebrow = "TOP PLAYLISTS",
            value = "${state.playlists.size + state.ytUserPlaylists.size} listas",
            foot = "${state.ytUserPlaylists.size} de YouTube · ${state.playlists.size} locales",
            brush = Brush.linearGradient(listOf(Color(0xB80F766E), Color(0xCC0D3B2E), Color(0xE8060B0A))),
            artUrl = topPlaylistThumb
        ),
        ExpCardData(
            sectionId = "generos",
            eyebrow = "5 PORCENTAJES",
            value = topGenre?.name ?: "Tus datos",
            foot = "Fidelidad, descubrimiento y géneros reales",
            brush = Brush.linearGradient(listOf(Color(0xB86D28D9), Color(0xCC312E81), Color(0xE808080D))),
            artUrl = topGenre?.track?.thumbnailUrl,
            artVideoId = topGenre?.track?.videoId,
            artTitle = topGenre?.track?.title,
            artArtist = topGenre?.track?.channelTitle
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
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp)
            ) {
                // Compact VIBE FLAME top-corner indicator badge (opens full VIBE FLAME screen)
                val flameLevel = vibeFlameState.currentLevel
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF0E1610).copy(alpha = 0.90f),
                                    flameLevel.secondaryColor.copy(alpha = 0.34f)
                                )
                            )
                        )
                        .border(1.dp, flameLevel.primaryColor.copy(alpha = 0.72f), CircleShape)
                        .clickable(onClick = onOpenVibeFlame)
                        .padding(start = 8.dp, end = 12.dp)
                        .testTag("library_vibe_flame_badge")
                ) {
                    com.example.vibeflame.VibeFlame3DIcon(
                        level = flameLevel,
                        size = 26.dp,
                        unlocked = vibeFlameState.currentStreak > 0,
                        contentDescription = "Racha VIBE FLAME"
                    )
                    Text(
                        text = "${vibeFlameState.currentStreak}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassIconButton(
                        icon = Icons.Rounded.Add,
                        label = "Crear o importar playlist",
                        onClick = { showPlusMenu = true },
                        modifier = Modifier.testTag("library_plus_button")
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    GlassIconButton(icon = Icons.Rounded.History, label = "Historial", onClick = onOpenHistory)
                    Spacer(modifier = Modifier.width(10.dp))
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
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Biblioteca",
                    style = MaterialTheme.typography.displayLarge,
                    color = visuals.foreground
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFF7B2FF7), Color(0xFFF107A3))))
                        .clickable(onClick = onOpenReplay)
                        .padding(horizontal = 16.dp)
                        .testTag("library_replay_button")
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Text("VibeMint", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Color.White)
                }
            }
        }

        // Interactive Liquid Glass Artwork Carousel (independent & ALWAYS visible even after VibeMIT ends)
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(statCards, key = { it.sectionId }) { card ->
                    Box(
                        modifier = Modifier
                            .width(296.dp)
                            .height(190.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(Color(0xFF0B0B10))
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    listOf(Color.White.copy(alpha = 0.32f), Color.White.copy(alpha = 0.08f))
                                ),
                                shape = RoundedCornerShape(28.dp)
                            )
                            .clickable { onOpenExperience(card.sectionId) }
                            .testTag("library_card_${card.sectionId}")
                    ) {
                        if (!card.artUrl.isNullOrBlank() || !card.artTitle.isNullOrBlank()) {
                            RemoteCoverImage(
                                url = card.artUrl,
                                size = null,
                                radius = 28.dp,
                                highResVideoId = card.artVideoId,
                                trackTitle = card.artTitle,
                                artistName = card.artArtist,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(card.brush)
                        )
                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(22.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    card.eyebrow,
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp, fontWeight = FontWeight.Bold),
                                    color = OnArt.dim
                                )
                                EssntLogo(size = 18.dp, color = OnArt.fg)
                            }
                            Text(
                                card.value,
                                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 30.sp, fontWeight = FontWeight.ExtraBold),
                                color = OnArt.fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Column {
                                Text(
                                    displayName,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp),
                                    color = OnArt.fg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    card.foot,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnArt.dim,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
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

        // Deep Evolution isolated Library filter strip + internal search (strictly below protected cards & VIBE FLAME)
        item(key = "library_filter_strip") {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(visuals.surfaceElevated)
                        .border(0.8.dp, visuals.border.copy(alpha = 0.7f), CircleShape)
                        .padding(start = 16.dp, end = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = visuals.mutedForeground,
                        modifier = Modifier.size(18.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (libraryQuery.isEmpty()) {
                            Text(
                                text = "Filtrar playlists y favoritas…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = visuals.mutedForeground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = libraryQuery,
                            onValueChange = { libraryQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = visuals.foreground),
                            cursorBrush = SolidColor(visuals.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("library_internal_search")
                        )
                    }
                    if (libraryQuery.isNotEmpty()) {
                        IconButton(onClick = { libraryQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Limpiar filtro",
                                tint = visuals.mutedForeground,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("library_filter_strip")
                ) {
                    items(listOf("Todo", "Playlists", "Favoritas"), key = { "lib-flt-$it" }) { f ->
                        DeepGlassActionChip(
                            label = f,
                            selected = libraryFilter == f,
                            onClick = { libraryFilter = f }
                        )
                    }
                }
            }
        }

        // User's Real YouTube Playlists Shelf
        val filteredYtPlaylists = if (normalizedLibQuery.isEmpty()) state.ytUserPlaylists
        else state.ytUserPlaylists.filter { it.title.lowercase().contains(normalizedLibQuery) }
        if (filteredYtPlaylists.isNotEmpty() && (libraryFilter == "Todo" || libraryFilter == "Playlists")) {
            item {
                SectionTitle(title = "Tus playlists de YouTube")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(filteredYtPlaylists, key = { "lib-ytpl-${it.id}" }) { pl ->
                        val plDownloaded = state.downloadedPlaylists.any { it.id == "yt_${pl.id}" }
                        Column(
                            modifier = Modifier
                                .width(154.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenYouTubePlaylist(pl) }
                        ) {
                            Box(modifier = Modifier.size(154.dp)) {
                                RemoteCoverImage(url = pl.thumbnailUrl, size = 154.dp, radius = 16.dp, contentDescription = pl.title)
                                if (plDownloaded) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(8.dp)
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.72f))
                                    ) {
                                        Icon(
                                            Icons.Rounded.DownloadDone,
                                            contentDescription = "Descargada",
                                            tint = OnArt.fg,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pl.title, style = MaterialTheme.typography.titleSmall, color = visuals.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${pl.itemCount} videos", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                                }
                                IconButton(
                                    onClick = {
                                        val loadedItems = if (state.selectedYtPlaylist?.id == pl.id) state.selectedYtPlaylistItems else emptyList()
                                        onOpenYouTubePlaylistMenu(pl, loadedItems)
                                    }
                                ) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = "Opciones de ${pl.title}", tint = visuals.mutedForeground, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Real YouTube Liked / Starred Songs
        val filteredLikedYt = if (normalizedLibQuery.isEmpty()) totalLikedYt
        else totalLikedYt.filter {
            it.title.lowercase().contains(normalizedLibQuery) || it.channelTitle.lowercase().contains(normalizedLibQuery)
        }
        if (filteredLikedYt.isNotEmpty() && (libraryFilter == "Todo" || libraryFilter == "Favoritas")) {
            item { SectionTitle(title = "Favoritas de YouTube") }
            itemsIndexed(filteredLikedYt.take(6), key = { _, y -> "lib-ytlike-${y.videoId}" }) { i, yt ->
                SwipeTrackRow(
                    state = state,
                    onSwipePlayNext = { onPlayYouTubeNext(yt) },
                    onSwipeAddToPlaylist = { onOpenYouTubePlaylistPicker(yt) }
                ) {
                    YouTubeTrackRow(
                        track = yt,
                        isCurrent = state.isPureYouTubeSession && state.activeYouTubeTrack?.videoId == yt.videoId,
                        onClick = { onPlayYouTubeQueue(filteredLikedYt, i, "Favoritas de YouTube") },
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
                value = if (state.downloadedPlaylists.isNotEmpty()) "${state.downloadedPlaylists.size} · ${com.example.data.formatStorageBytes(state.storageStats.downloadsBytes)}" else null,
                onClick = onOpenDownloads
            )
            NavRow(
                icon = Icons.Rounded.AutoAwesome,
                label = "VIBEATS Flow",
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

        // Local User-Created Playlists (respects filter & internal search)
        val filteredLocalPlaylists = if (normalizedLibQuery.isEmpty()) state.playlists
        else state.playlists.filter { it.title.lowercase().contains(normalizedLibQuery) }
        if (libraryFilter == "Todo" || libraryFilter == "Playlists") {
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
                    items(filteredLocalPlaylists, key = { it.id }) { pl ->
                        PlaylistTile(
                            playlist = pl,
                            localTracks = state.localTracks,
                            isDownloaded = state.downloadedPlaylists.any { it.id == pl.id },
                            onMore = { onOpenLocalPlaylistMenu(pl.id) },
                            onClick = { onOpenPlaylist(pl.id) }
                        )
                    }
                }
            }
        }
    }

    // + Action Menu Dialog (Create / Import YouTube Music / Import Spotify / Colab)
    if (showPlusMenu) {
        GlassBubbleDialog(onDismissRequest = { showPlusMenu = false }) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .padding(20.dp)
                    .testTag("library_plus_dialog")
            ) {
                Text("Crear o importar", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = visuals.foreground)
                LibraryDialogActionRow(
                    icon = Icons.Rounded.QueueMusic,
                    title = "Crear nueva playlist",
                    subtitle = "Organiza canciones locales y de YouTube"
                ) {
                    showPlusMenu = false
                    onCreatePlaylist()
                }
                LibraryDialogActionRow(
                    icon = Icons.Rounded.VideoLibrary,
                    title = "Importar de YouTube / YT Music",
                    subtitle = "Pega un enlace con list=..."
                ) {
                    showPlusMenu = false
                    inputText = ""
                    importMode = "youtube"
                }
                LibraryDialogActionRow(
                    icon = Icons.Rounded.Link,
                    title = "Importar de Spotify",
                    subtitle = "Pega el enlace de tu playlist de Spotify"
                ) {
                    showPlusMenu = false
                    inputText = ""
                    importMode = "spotify"
                }
                LibraryDialogActionRow(
                    icon = Icons.Rounded.Group,
                    title = "Crear playlist COLAB",
                    subtitle = "Genera una lista colaborativa con código"
                ) {
                    showPlusMenu = false
                    inputText = ""
                    importMode = "colab"
                }
            }
        }
    }

    // Link / Colab Input Dialog
    val activeMode = importMode
    if (activeMode != null) {
        val (title, hint, cta) = when (activeMode) {
            "youtube" -> Triple("Importar de YouTube", "https://music.youtube.com/playlist?list=...", "Importar")
            "spotify" -> Triple("Importar de Spotify", "https://open.spotify.com/playlist/...", "Importar")
            else -> Triple("Nueva playlist COLAB", "Nombre de la lista colaborativa", "Crear Colab")
        }
        GlassBubbleDialog(onDismissRequest = { importMode = null }) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(20.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = visuals.foreground)
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text(hint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { importMode = null },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = visuals.surfaceElevated, contentColor = visuals.foreground),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Cancelar") }
                    Button(
                        onClick = {
                            val value = inputText.trim()
                            importMode = null
                            if (activeMode == "colab") onCreateColabPlaylist(value)
                            else onImportPlaylistUrl(value)
                        },
                        enabled = inputText.isNotBlank(),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text(cta) }
                }
            }
        }
    }
}

@Composable
private fun LibraryDialogActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val visuals = LocalEssntVisuals.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(visuals.surfaceElevated)
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = visuals.accent, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = visuals.foreground)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
        }
    }
}
