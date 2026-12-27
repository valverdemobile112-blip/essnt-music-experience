package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.ThumbDownOffAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Catalog
import com.example.data.EssntUiState
import com.example.ui.theme.LocalEssntVisuals

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSheetsHost(
    state: EssntUiState,
    onCloseMenu: () -> Unit,
    onClosePicker: () -> Unit,
    onCloseAccountSwitcher: () -> Unit,
    onToggleLike: (String) -> Unit,
    onDislike: (String) -> Unit,
    onOpenPicker: (String) -> Unit,
    onStartRadio: (String) -> Unit,
    onPlayNext: (String) -> Unit,
    onAddToQueue: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onSetSleep: (Int?) -> Unit,
    onAddToPlaylist: (String, String) -> Boolean,
    onCreatePlaylistWithTrack: (String) -> Unit,
    onSwitchAccount: (String) -> Unit,
    onAddAccount: () -> Unit,
    onOpenSettings: () -> Unit,
    onToast: (String) -> Unit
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

        ModalBottomSheet(
            onDismissRequest = onCloseMenu,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = visuals.surface
        ) {
            Column(modifier = Modifier.padding(bottom = 26.dp)) {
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
                        icon = Icons.Rounded.ThumbDownOffAlt,
                        label = "Menos así",
                        modifier = Modifier.weight(1f)
                    ) {
                        onDislike(menuTrack.id)
                        onToast("Verás menos canciones como esta")
                        onCloseMenu()
                    }
                    QuickActionTile(
                        icon = Icons.Rounded.Share,
                        label = "Compartir",
                        modifier = Modifier.weight(1f)
                    ) {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "${menuTrack.title} — ${Catalog.artistNames(menuTrack)} en ESSNT MUSIC")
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
                SheetMenuItem(Icons.AutoMirrored.Rounded.PlaylistPlay, "Reproducir después") {
                    onPlayNext(menuTrack.id)
                    onToast("Sonará a continuación")
                    onCloseMenu()
                }
                SheetMenuItem(Icons.Rounded.Add, "Agregar a la cola") {
                    onAddToQueue(menuTrack.id)
                    onToast("Agregada a la cola")
                    onCloseMenu()
                }
                SheetMenuItem(Icons.Rounded.Download, "Descargar", "Disponible al conectar catálogo licenciado") {
                    onToast("Las descargas de streaming aún no están disponibles")
                    onCloseMenu()
                }
                HorizontalDivider(color = visuals.border, modifier = Modifier.padding(horizontal = 20.dp))
                if (album != null) {
                    SheetMenuItem(Icons.Rounded.Album, "Abrir álbum", album.title) {
                        onCloseMenu()
                        onOpenAlbum(album.id)
                    }
                }
                menuTrack.artistIds.firstOrNull()?.let { artistId ->
                    SheetMenuItem(Icons.Rounded.Person, "Abrir artista", Catalog.artistNames(menuTrack)) {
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

    // Playlist picker sheet
    val pickerTrack = Catalog.getTrack(state.pickerTrackId, state.localTracks)
    if (pickerTrack != null) {
        ModalBottomSheet(
            onDismissRequest = onClosePicker,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = visuals.surface
        ) {
            Column(modifier = Modifier.padding(bottom = 28.dp)) {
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pl.title, style = MaterialTheme.typography.titleMedium, color = visuals.foreground)
                            Text("${pl.trackIds.size} pistas", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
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
        ModalBottomSheet(
            onDismissRequest = onCloseAccountSwitcher,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = visuals.surface
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp)
            ) {
                Text("Cuentas de ESSNT", style = MaterialTheme.typography.titleLarge, color = visuals.foreground)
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
                            CoverImage(resId = Catalog.avatarRes, size = 44.dp, radius = 22.dp)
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
                    Text("Agregar o iniciar sesión")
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
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
            }
        }
    }
}
