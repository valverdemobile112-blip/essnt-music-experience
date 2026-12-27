package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Catalog
import com.example.data.EssntUiState
import com.example.ui.components.CoverImage
import com.example.ui.components.EssntLogo
import com.example.ui.theme.OnArt
import kotlinx.coroutines.delay

/**
 * ESSNT REPLAY — Cinematic 10-scene audiovisual story driven by real user playback stats.
 */
@Composable
fun ReplayScreen(
    state: EssntUiState,
    onClose: () -> Unit
) {
    BackHandler { onClose() }
    val context = LocalContext.current
    val totalScenes = 10
    var scene by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(true) }

    LaunchedEffect(scene, playing) {
        if (playing && scene < totalScenes - 1) {
            delay(4500)
            scene += 1
        }
    }

    val topArtist = remember(state.history, state.followed) {
        Catalog.artists.maxByOrNull { a ->
            state.history.count { h -> Catalog.getTrack(h.id, state.localTracks)?.artistIds?.contains(a.id) == true } +
                if (a.id in state.followed) 2 else 0
        } ?: Catalog.artists.first()
    }
    val topTrack = remember(state.history) {
        state.history.firstOrNull()?.let { Catalog.getTrack(it.id, state.localTracks) } ?: Catalog.tracks.first()
    }
    val topAlbum = Catalog.getAlbum(topArtist.albumId) ?: Catalog.albums.first()
    val topGenre = Catalog.getGenre(topArtist.genre) ?: Catalog.genres.first()
    val minutes = Catalog.formatMiles(state.seconds / 60L)
    val week = listOf("L" to 42, "M" to 65, "X" to 30, "J" to 88, "V" to 54, "S" to 96, "D" to 71)
    val peak = week.maxOf { it.second }.toFloat()

    val sceneGradients = listOf(
        listOf(Color(0xFF1F1F24), Color(0xFF060607)),
        listOf(Color(0xFF7A1C4D), Color(0xFF050506)),
        listOf(Color(0xFF1B4650), Color(0xFF050506)),
        listOf(Color(0xFF3F2870), Color(0xFF050506)),
        listOf(Color(0xFF6A1D14), Color(0xFF050506)),
        listOf(Color(0xFF28282D), Color(0xFF050506)),
        listOf(Color(0xFF1C3F80), Color(0xFF050506)),
        listOf(Color(0xFF7A3A12), Color(0xFF050506)),
        listOf(Color(0xFF2F4A3A), Color(0xFF050506)),
        listOf(Color(0xFF141418), Color(0xFF000000))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(sceneGradients[scene % sceneGradients.size]))
    ) {
        // Left/Right tap zones to navigate scenes
        Row(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f).fillMaxSize().clickable { if (scene > 0) scene -= 1 })
            Box(modifier = Modifier.weight(1f).fillMaxSize().clickable { if (scene < totalScenes - 1) scene += 1 })
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Story progress bars
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                repeat(totalScenes) { i ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(if (i <= scene) OnArt.fg else OnArt.faint)
                    )
                }
            }

            // Header controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
            ) {
                EssntLogo(size = 22.dp, color = OnArt.fg)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "REPLAY 2026",
                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.5.sp),
                    color = OnArt.fg,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { playing = !playing }) {
                    Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Pausar o continuar", tint = OnArt.fg)
                }
                IconButton(onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Mi ESSNT Replay 2026: $minutes minutos escuchados · Top artista: ${topArtist.name} · Canción #1: ${topTrack.title}")
                    }
                    runCatching { context.startActivity(Intent.createChooser(send, "Compartir Replay")) }
                }) {
                    Icon(Icons.Rounded.Share, contentDescription = "Compartir Replay", tint = OnArt.fg)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = OnArt.fg)
                }
            }

            // Main Animated Scene Content
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = scene,
                    transitionSpec = {
                        (fadeIn() + slideInVertically { it / 6 }) togetherWith (fadeOut() + slideOutVertically { -it / 6 })
                    },
                    label = "replayScene"
                ) { s ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        when (s) {
                            0 -> {
                                EssntLogo(size = 64.dp, pearlescent = true)
                                Text("Tu año sonó diferente.", style = MaterialTheme.typography.displayLarge, color = OnArt.fg, textAlign = TextAlign.Center)
                                Text(Catalog.replaySeasonLabel(), style = MaterialTheme.typography.bodyMedium, color = OnArt.dim, textAlign = TextAlign.Center)
                            }
                            1 -> {
                                Text("MINUTOS ESCUCHADOS", style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp), color = OnArt.dim)
                                Text(minutes, style = MaterialTheme.typography.displayLarge.copy(fontSize = 68.sp), color = OnArt.fg)
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth().height(100.dp).padding(horizontal = 12.dp)
                                ) {
                                    week.forEach { (day, m) ->
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(((m / peak) * 72f).dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(if (m == 96) OnArt.fg else OnArt.faint)
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(day, style = MaterialTheme.typography.labelSmall, color = OnArt.dim)
                                        }
                                    }
                                }
                            }
                            2 -> {
                                Text("TU ARTISTA #1", style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp), color = OnArt.dim)
                                CoverImage(resId = topAlbum.coverRes, size = 190.dp, radius = 95.dp)
                                Text(topArtist.name, style = MaterialTheme.typography.displayLarge, color = OnArt.fg, textAlign = TextAlign.Center)
                                Text(topArtist.listeners + " oyentes mensuales", style = MaterialTheme.typography.bodyMedium, color = OnArt.dim)
                            }
                            3 -> {
                                Text("ÁLBUM DESTACADO", style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp), color = OnArt.dim)
                                CoverImage(resId = topAlbum.coverRes, size = 210.dp, radius = 22.dp)
                                Text(topAlbum.title, style = MaterialTheme.typography.headlineLarge, color = OnArt.fg, textAlign = TextAlign.Center)
                                Text("${topArtist.name} · ${topAlbum.year}", style = MaterialTheme.typography.bodyLarge, color = OnArt.dim)
                            }
                            4 -> {
                                Text("TU GÉNERO PRINCIPAL", style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp), color = OnArt.dim)
                                Text(topGenre.name, style = MaterialTheme.typography.displayLarge.copy(fontSize = 52.sp), color = OnArt.fg, textAlign = TextAlign.Center)
                                Text("El ritmo que dominó tu biblioteca.", style = MaterialTheme.typography.bodyLarge, color = OnArt.dim, textAlign = TextAlign.Center)
                            }
                            5 -> {
                                Text("CANCIONES GUARDADAS", style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp), color = OnArt.dim)
                                Text(state.liked.size.toString(), style = MaterialTheme.typography.displayLarge.copy(fontSize = 72.sp), color = OnArt.fg)
                                Text("favoritas en tu colección personal", style = MaterialTheme.typography.bodyLarge, color = OnArt.dim)
                            }
                            6 -> {
                                Text("PLAYLISTS Y DESCUBRIMIENTOS", style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp), color = OnArt.dim)
                                Text("${state.playlists.size} listas", style = MaterialTheme.typography.displayLarge, color = OnArt.fg)
                                Text("${state.followed.size} artistas seguidos · ${state.savedAlbums.size} álbumes guardados", style = MaterialTheme.typography.bodyMedium, color = OnArt.dim, textAlign = TextAlign.Center)
                            }
                            7 -> {
                                Text("MOMENTOS MUSICALES", style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp), color = OnArt.dim)
                                Text("${state.history.size}", style = MaterialTheme.typography.displayLarge.copy(fontSize = 68.sp), color = OnArt.fg)
                                Text("reproducciones registradas en tu historial reciente", style = MaterialTheme.typography.bodyLarge, color = OnArt.dim, textAlign = TextAlign.Center)
                            }
                            8 -> {
                                Text("TU CANCIÓN NÚMERO UNO", style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp), color = OnArt.dim)
                                CoverImage(resId = Catalog.coverResOf(topTrack), size = 210.dp, radius = 22.dp)
                                Text(topTrack.title, style = MaterialTheme.typography.headlineLarge, color = OnArt.fg, textAlign = TextAlign.Center)
                                Text(Catalog.artistNames(topTrack), style = MaterialTheme.typography.titleMedium, color = OnArt.dim)
                            }
                            else -> {
                                EssntLogo(size = 44.dp, pearlescent = true)
                                Text("RESUMEN ESSNT 2026", style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp), color = OnArt.dim)
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(OnArt.fill)
                                        .padding(20.dp)
                                ) {
                                    Text("• $minutes minutos escuchados", color = OnArt.fg, style = MaterialTheme.typography.titleMedium)
                                    Text("• Artista #1: ${topArtist.name}", color = OnArt.fg, style = MaterialTheme.typography.titleMedium)
                                    Text("• Canción #1: ${topTrack.title}", color = OnArt.fg, style = MaterialTheme.typography.titleMedium)
                                    Text("• Género: ${topGenre.name}", color = OnArt.fg, style = MaterialTheme.typography.titleMedium)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(OnArt.fg)
                                        .clickable { scene = 0; playing = true }
                                        .padding(horizontal = 24.dp, vertical = 14.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.Black)
                                    Text("Ver de nuevo", color = Color.Black, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = "Escena ${scene + 1} de $totalScenes · Toca izquierda o derecha" + if (state.sample) " · datos de ejemplo" else "",
                style = MaterialTheme.typography.bodySmall,
                color = OnArt.dim,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
