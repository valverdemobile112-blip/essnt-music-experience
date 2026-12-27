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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Catalog
import com.example.data.EssntUiState
import com.example.data.Track
import com.example.ui.components.AlbumTile
import com.example.ui.components.CoverImage
import com.example.ui.components.EmptyState
import com.example.ui.components.EssntLogo
import com.example.ui.components.MosaicCover
import com.example.ui.components.PlaylistTile
import com.example.ui.components.SectionTitle
import com.example.ui.components.ShelfRow
import com.example.ui.components.TrackRow
import com.example.ui.theme.LocalEssntVisuals
import com.example.ui.theme.OnArt

private data class HeroPick(
    val key: String,
    val eyebrow: String,
    val title: String,
    val meta: String,
    val coverRes: Int?,
    val mosaicTracks: List<Track>?,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(
    state: EssntUiState,
    bottomPadding: Dp,
    onOpenAlbum: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenReplay: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenExplore: () -> Unit,
    onOpenPlayer: () -> Unit,
    onPlayTracks: (List<String>, Int, String) -> Unit,
    onStartRadio: (String) -> Unit,
    onOpenTrackMenu: (String) -> Unit
) {
    val visuals = LocalEssntVisuals.current
    val recent = state.history.take(4).mapNotNull { Catalog.getTrack(it.id, state.localTracks) }
    val heard = state.history.map { it.id }.toSet()
    val discover = Catalog.tracks.filter { it.id !in heard }.take(8).ifEmpty { Catalog.tracks.take(8) }
    val releases = Catalog.albums.filter { it.year == 2026 }
    val becauseArtist = Catalog.getArtist(state.followed.firstOrNull())
    val firstPlaylist = state.playlists.firstOrNull()
    val showReplayChip = state.getSettingBool("apariencia", "mostrarReplay")

    val picks = buildList {
        Catalog.getAlbum("neon")?.let { a ->
            add(HeroPick("neon", "Nuevo de KAIRO", a.title, "Sencillo · 2026", a.coverRes, null) { onOpenAlbum(a.id) })
        }
        firstPlaylist?.let { pl ->
            val plTracks = pl.trackIds.mapNotNull { Catalog.getTrack(it, state.localTracks) }
            add(HeroPick(pl.id, "Hecho para ti", pl.title, "${pl.trackIds.size} pistas", null, plTracks) { onOpenPlaylist(pl.id) })
        }
        Catalog.getAlbum("vidrio")?.let { a ->
            add(HeroPick("vidrio", "Sigues a NOVA K", a.title, "Álbum · 2026", a.coverRes, null) { onOpenAlbum(a.id) })
        }
        Catalog.getAlbum("rojo")?.let { a ->
            add(HeroPick("rojo", "Para esta noche", a.title, "EP · 2026", a.coverRes, null) { onOpenAlbum(a.id) })
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(visuals.background),
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
        // Editorial Top Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                EssntLogo(size = 30.dp)
                Spacer(modifier = Modifier.width(12.dp))
                if (showReplayChip) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .clip(CircleShape)
                            .background(visuals.foreground)
                            .clickable(onClick = onOpenReplay)
                            .padding(horizontal = 14.dp)
                            .testTag("home_replay_pill")
                    ) {
                        Text(
                            text = if (Catalog.isReplaySeasonActive()) "REPLAY’26" else "REPLAY",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            ),
                            color = visuals.background
                        )
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Abrir Replay",
                            tint = visuals.background,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenProfile)
                        .testTag("home_profile_button"),
                    contentAlignment = Alignment.Center
                ) {
                    CoverImage(resId = Catalog.avatarRes, size = 40.dp, radius = 20.dp, contentDescription = "Tu perfil")
                }
            }
        }

        // Top Picks for You Carousel
        item {
            SectionTitle(title = "Top Picks para ti")
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(picks, key = { it.key }) { pick ->
                    Box(
                        modifier = Modifier
                            .width(248.dp)
                            .height(324.dp)
                            .clip(RoundedCornerShape(visuals.cardRadius.dp))
                            .background(OnArt.deep)
                            .clickable(onClick = pick.onClick)
                            .testTag("home_pick_${pick.key}")
                    ) {
                        if (pick.coverRes != null) {
                            Image(
                                painter = painterResource(id = pick.coverRes),
                                contentDescription = pick.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (pick.mosaicTracks != null) {
                            MosaicCover(
                                tracks = pick.mosaicTracks,
                                modifier = Modifier.fillMaxSize(),
                                radius = 0.dp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, Color(0xEC060607))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = pick.eyebrow.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                                color = OnArt.dim
                            )
                            Text(
                                text = pick.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = OnArt.fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = pick.meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = OnArt.dim
                            )
                        }
                    }
                }
            }
        }

        // Continuar escuchando card (if active session exists)
        state.currentTrack?.let { current ->
            item {
                SectionTitle(title = "Continuar escuchando")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(visuals.cardRadius.dp))
                        .background(visuals.surface)
                        .clickable(onClick = onOpenPlayer)
                        .padding(14.dp)
                ) {
                    CoverImage(resId = Catalog.coverResOf(current), size = 58.dp, radius = 12.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = current.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = visuals.foreground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${Catalog.artistNames(current)} · ${Catalog.formatTime(state.position)} / ${Catalog.formatTime(current.duration)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = visuals.mutedForeground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(visuals.border)
                        ) {
                            val ratio = if (current.duration > 0) (state.position.toFloat() / current.duration).coerceIn(0f, 1f) else 0f
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(ratio)
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(visuals.accent)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(visuals.foreground)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Continuar",
                            tint = visuals.background,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // Recientes
        item {
            SectionTitle(
                title = "Recientes",
                action = if (recent.isNotEmpty()) "Historial" else null,
                onAction = onOpenHistory
            )
        }
        if (recent.isNotEmpty()) {
            items(recent.size) { i ->
                val track = recent[i]
                TrackRow(
                    track = track,
                    isCurrent = state.currentTrackId == track.id,
                    onClick = { onPlayTracks(recent.map { it.id }, i, "Recientes") },
                    onMore = { onOpenTrackMenu(track.id) }
                )
            }
        } else {
            item {
                EmptyState(
                    icon = Icons.Rounded.AccessTime,
                    title = "Aún no escuchaste nada",
                    body = "Lo que reproduzcas aparecerá aquí para volver rápido.",
                    actionLabel = "Explorar música",
                    onAction = onOpenExplore
                )
            }
        }

        // Descubrimiento diario
        item {
            SectionTitle(title = "Descubrimiento diario")
            ShelfRow(items = discover) { track ->
                Column(
                    modifier = Modifier
                        .width(154.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onStartRadio(track.id) }
                ) {
                    CoverImage(resId = Catalog.coverResOf(track), size = 154.dp, radius = 16.dp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = visuals.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = Catalog.artistNames(track),
                        style = MaterialTheme.typography.bodySmall,
                        color = visuals.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Lanzamientos recientes
        item {
            SectionTitle(title = "Lanzamientos recientes")
            ShelfRow(items = releases) { album ->
                AlbumTile(album = album, onClick = { onOpenAlbum(album.id) })
            }
        }

        // Playlists destacadas
        item {
            SectionTitle(title = "Playlists destacadas")
            ShelfRow(items = Catalog.editorial) { pl ->
                PlaylistTile(playlist = pl, localTracks = state.localTracks, onClick = { onOpenPlaylist(pl.id) })
            }
        }

        // Porque sigues a...
        if (becauseArtist != null) {
            val artistSongs = Catalog.artistTracks(becauseArtist.id).take(3)
            item {
                SectionTitle(
                    title = "Porque sigues a ${becauseArtist.name}",
                    action = "Ver artista",
                    onAction = { onOpenArtist(becauseArtist.id) }
                )
            }
            items(artistSongs.size) { i ->
                val track = artistSongs[i]
                TrackRow(
                    track = track,
                    isCurrent = state.currentTrackId == track.id,
                    onClick = { onPlayTracks(artistSongs.map { it.id }, i, becauseArtist.name) },
                    onMore = { onOpenTrackMenu(track.id) }
                )
            }
        }

        item {
            Text(
                text = "Catálogo de muestra sin audio licenciado. Puedes importar tu propia música en Biblioteca → Música local y consultar letras reales vía LRCLIB.",
                style = MaterialTheme.typography.bodySmall,
                color = visuals.mutedForeground,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp)
            )
        }
    }
}
