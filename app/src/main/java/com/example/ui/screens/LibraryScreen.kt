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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Catalog
import com.example.data.EssntUiState
import com.example.ui.components.AlbumTile
import com.example.ui.components.ArtistTile
import com.example.ui.components.CoverImage
import com.example.ui.components.EssntLogo
import com.example.ui.components.GlassIconButton
import com.example.ui.components.NavRow
import com.example.ui.components.PlaylistTile
import com.example.ui.components.SectionTitle
import com.example.ui.components.ShelfRow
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
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenLocalMusic: () -> Unit,
    onCreatePlaylist: () -> Unit
) {
    val visuals = LocalEssntVisuals.current
    val graphite = Brush.linearGradient(listOf(Color(0xFF34343A), Color(0xFF17171A), Color(0xFF060607)))
    val displayName = (state.currentAccount?.name ?: "nico.h").uppercase()
    val topArtist = Catalog.getArtist(state.followed.firstOrNull())

    val statCards = listOf(
        Triple("TU EXPERIENCIA MUSICAL", Catalog.formatMiles(state.seconds / 60L), "MINUTOS ESCUCHADOS · ${state.history.size} recientes"),
        Triple("TU ARTISTA DEL MOMENTO", topArtist?.name ?: "—", if (topArtist != null) "${topArtist.listeners} oyentes · ${state.followed.size} seguidos" else "Sigue a un artista")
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
                    CoverImage(resId = Catalog.avatarRes, size = 44.dp, radius = 22.dp, contentDescription = "Perfil")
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
                            Text(
                                text = eyebrow,
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                                color = OnArt.dim
                            )
                            EssntLogo(size = 18.dp, color = OnArt.fg)
                        }
                        Text(
                            text = value,
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp),
                            color = OnArt.fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Column {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp),
                                color = OnArt.fg
                            )
                            Text(
                                text = foot,
                                style = MaterialTheme.typography.bodySmall,
                                color = OnArt.dim
                            )
                        }
                    }
                }
            }
        }

        // Quick Links
        item {
            Spacer(modifier = Modifier.height(10.dp))
            NavRow(
                icon = Icons.Rounded.Star,
                label = "Canciones favoritas",
                value = state.liked.size.toString(),
                onClick = { onOpenPlaylist("liked") }
            )
            NavRow(
                icon = Icons.Rounded.Download,
                label = "Descargas",
                onClick = onOpenDownloads
            )
            NavRow(
                icon = Icons.Rounded.Folder,
                label = "Música local",
                value = if (state.localTracks.isNotEmpty()) state.localTracks.size.toString() else null,
                last = true,
                onClick = onOpenLocalMusic
            )
        }

        // Playlists
        item {
            SectionTitle(title = "Listas de reproducción", action = "Nueva lista", onAction = onCreatePlaylist)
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
                            modifier = Modifier
                                .size(154.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(graphite)
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = OnArt.fg, modifier = Modifier.size(54.dp))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Canciones favoritas", style = MaterialTheme.typography.titleSmall, color = visuals.foreground, maxLines = 1)
                        Text("${state.liked.size} pistas", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                    }
                }
                items(state.playlists, key = { it.id }) { pl ->
                    PlaylistTile(playlist = pl, localTracks = state.localTracks, onClick = { onOpenPlaylist(pl.id) })
                }
            }
        }

        // Saved albums
        item {
            SectionTitle(title = "Álbumes guardados")
            val albums = state.savedAlbums.mapNotNull { Catalog.getAlbum(it) }
            if (albums.isNotEmpty()) {
                ShelfRow(items = albums) { album ->
                    AlbumTile(album = album, onClick = { onOpenAlbum(album.id) })
                }
            } else {
                Text(
                    text = "Guarda un álbum con el botón + de su página y quedará aquí.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = visuals.mutedForeground,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }

        // Followed artists
        item {
            SectionTitle(title = "Artistas seguidos")
            val artists = state.followed.mapNotNull { Catalog.getArtist(it) }
            if (artists.isNotEmpty()) {
                ShelfRow(items = artists) { artist ->
                    ArtistTile(artist = artist, onClick = { onOpenArtist(artist.id) })
                }
            } else {
                Text(
                    text = "Sigue a un artista desde su perfil para tener sus lanzamientos a mano.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = visuals.mutedForeground,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }
    }
}
