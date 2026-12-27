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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.Catalog
import com.example.data.EssntUiState
import com.example.ui.components.ArtistTile
import com.example.ui.components.CoverImage
import com.example.ui.components.GlassIconButton
import com.example.ui.components.NavRow
import com.example.ui.components.PlaylistTile
import com.example.ui.components.SectionTitle
import com.example.ui.components.ShelfRow
import com.example.ui.components.TrackRow
import com.example.ui.theme.LocalEssntVisuals

@Composable
fun ProfileScreen(
    state: EssntUiState,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenAccountSwitcher: () -> Unit,
    onOpenReplay: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onCreatePlaylist: () -> Unit,
    onPlayTracks: (List<String>, Int, String) -> Unit,
    onOpenTrackMenu: (String) -> Unit,
    onSignOut: () -> Unit,
    onClearSample: () -> Unit
) {
    val visuals = LocalEssntVisuals.current
    val account = state.currentAccount
    val name = account?.name ?: "Nico Herrera"
    val subtitle = account?.let { "${it.handle} · ${it.email}" } ?: "@nico.h · sin sesión iniciada"
    val activity = state.history.take(5)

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
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                GlassIconButton(icon = Icons.AutoMirrored.Rounded.ArrowBack, label = "Atrás", onClick = onBack)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassIconButton(icon = Icons.Rounded.SwitchAccount, label = "Cambiar cuenta", onClick = onOpenAccountSwitcher)
                    GlassIconButton(icon = Icons.Rounded.Settings, label = "Configuración", onClick = onOpenSettings)
                }
            }
        }

        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
            ) {
                CoverImage(resId = Catalog.avatarRes, size = 112.dp, radius = 56.dp, contentDescription = "Foto de perfil")
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = name,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = visuals.foreground,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = visuals.mutedForeground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(22.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    ProfileStat(state.playlists.size.toString(), "listas", Modifier.weight(1f))
                    ProfileStat(state.followed.size.toString(), "siguiendo", Modifier.weight(1f))
                    ProfileStat(Catalog.formatMiles(state.seconds / 60L), "minutos", Modifier.weight(1f))
                }
                if (account == null) {
                    Spacer(modifier = Modifier.height(22.dp))
                    Button(
                        onClick = onOpenLogin,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = visuals.foreground,
                            contentColor = visuals.background
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text("Iniciar sesión o crear cuenta", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                    }
                }
            }
        }

        item {
            SectionTitle(title = "Playlists públicas", action = "Nueva lista", onAction = onCreatePlaylist)
            if (state.playlists.isNotEmpty()) {
                ShelfRow(items = state.playlists) { pl ->
                    PlaylistTile(playlist = pl, localTracks = state.localTracks, onClick = { onOpenPlaylist(pl.id) })
                }
            } else {
                Text(
                    text = "Crea tu primera lista y aparecerá en tu perfil.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = visuals.mutedForeground,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }

        item {
            SectionTitle(title = "Artistas favoritos")
            val artists = state.followed.mapNotNull { Catalog.getArtist(it) }
            if (artists.isNotEmpty()) {
                ShelfRow(items = artists) { artist ->
                    ArtistTile(artist = artist, onClick = { onOpenArtist(artist.id) })
                }
            } else {
                Text(
                    text = "Todavía no sigues a ningún artista.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = visuals.mutedForeground,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }

        item {
            SectionTitle(
                title = "Actividad musical",
                action = if (activity.isNotEmpty()) "Ver todo" else null,
                onAction = onOpenHistory
            )
        }
        items(activity.size) { i ->
            val h = activity[i]
            val track = Catalog.getTrack(h.id, state.localTracks)
            if (track != null) {
                TrackRow(
                    track = track,
                    trailingText = Catalog.timeAgo(h.at),
                    onClick = { onPlayTracks(activity.map { it.id }, i, "Actividad") },
                    onMore = { onOpenTrackMenu(track.id) }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(22.dp))
            NavRow(icon = Icons.Rounded.BarChart, label = "Estadísticas y Replay", onClick = onOpenReplay)
            NavRow(icon = Icons.Rounded.SwitchAccount, label = "Selector de cuentas", onClick = onOpenAccountSwitcher)
            NavRow(icon = Icons.Rounded.Settings, label = "Configuración y Actualizador", onClick = onOpenSettings, last = account == null)
            if (account != null) {
                NavRow(icon = Icons.AutoMirrored.Rounded.Logout, label = "Cerrar sesión", last = true, onClick = onSignOut)
            }
        }

        if (state.sample) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Text(
                        text = "Estás viendo datos de ejemplo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = visuals.mutedForeground,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onClearSample)
                            .padding(horizontal = 12.dp)
                    ) {
                        Text("Borrar", style = MaterialTheme.typography.labelLarge, color = visuals.foreground)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileStat(value: String, label: String, modifier: Modifier = Modifier) {
    val visuals = LocalEssntVisuals.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = visuals.foreground
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = visuals.mutedForeground
        )
    }
}
