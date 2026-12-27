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
import com.example.ui.components.EssntLogo
import com.example.ui.components.RemoteCoverImage
import com.example.ui.theme.OnArt
import kotlinx.coroutines.delay

@Composable
fun ReplayScreen(
    state: EssntUiState,
    onClose: () -> Unit
) {
    BackHandler { onClose() }
    val context = LocalContext.current
    val totalScenes = 6
    var scene by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(true) }

    LaunchedEffect(scene, playing) {
        if (playing && scene < totalScenes - 1) {
            delay(4500)
            scene += 1
        }
    }

    val topYt = state.ytHistory.firstOrNull() ?: state.ytLiked.firstOrNull() ?: state.homeCharts.firstOrNull()
    val totalSongs = state.ytHistory.size + state.history.size
    val totalLiked = (state.ytAccountLiked + state.ytLiked).distinctBy { it.videoId }.size + state.liked.size
    val totalPlaylists = state.ytUserPlaylists.size + state.playlists.size
    val minutes = Catalog.formatMiles(state.seconds / 60L)
    val topChannel = state.ytHistory
        .groupingBy { it.channelTitle }
        .eachCount()
        .maxByOrNull { it.value }?.key
        ?: topYt?.channelTitle
        ?: "Sin datos aún"

    val sceneGradients = listOf(
        listOf(Color(0xFF1F1F24), Color(0xFF060607)),
        listOf(Color(0xFF7A1C4D), Color(0xFF050506)),
        listOf(Color(0xFF1B4650), Color(0xFF050506)),
        listOf(Color(0xFF3F2870), Color(0xFF050506)),
        listOf(Color(0xFF6A1D14), Color(0xFF050506)),
        listOf(Color(0xFF141418), Color(0xFF000000))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(sceneGradients[scene % sceneGradients.size]))
    ) {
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
                    val shareText = buildString {
                        append("Mi ESSNT Replay 2026: ")
                        append("$totalSongs escuchadas · $totalLiked favoritas · $totalPlaylists playlists")
                        if (topYt != null) append(" · Top: ${topYt.title}")
                    }
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    runCatching { context.startActivity(Intent.createChooser(send, "Compartir Replay")) }
                }) {
                    Icon(Icons.Rounded.Share, contentDescription = "Compartir Replay", tint = OnArt.fg)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = OnArt.fg)
                }
            }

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
                                Text("Tu música real.", style = MaterialTheme.typography.displayLarge, color = OnArt.fg, textAlign = TextAlign.Center)
                                Text(Catalog.replaySeasonLabel(), style = MaterialTheme.typography.bodyMedium, color = OnArt.dim, textAlign = TextAlign.Center)
                            }
                            1 -> {
                                Text("CANAL / ARTISTA #1", style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp), color = OnArt.dim)
                                if (topYt != null) {
                                    RemoteCoverImage(url = topYt.thumbnailUrl, highResVideoId = topYt.videoId, size = 190.dp, radius = 95.dp, contentDescription = topChannel)
                                }
                                Text(topChannel, style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold), color = OnArt.fg, textAlign = TextAlign.Center)
                            }
                            2 -> {
                                Text("FAVORITAS GUARDADAS", style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp), color = OnArt.dim)
                                Text(totalLiked.toString(), style = MaterialTheme.typography.displayLarge.copy(fontSize = 72.sp), color = OnArt.fg)
                                Text("canciones reales en tu colección", style = MaterialTheme.typography.bodyLarge, color = OnArt.dim, textAlign = TextAlign.Center)
                            }
                            3 -> {
                                Text("PLAYLISTS Y ESCUCHAS", style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp), color = OnArt.dim)
                                Text("$totalSongs", style = MaterialTheme.typography.displayLarge.copy(fontSize = 68.sp), color = OnArt.fg)
                                Text("$totalPlaylists playlists · $minutes min locales", style = MaterialTheme.typography.bodyMedium, color = OnArt.dim, textAlign = TextAlign.Center)
                            }
                            4 -> {
                                Text("DESTACADA", style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp), color = OnArt.dim)
                                if (topYt != null) {
                                    RemoteCoverImage(url = topYt.thumbnailUrl, highResVideoId = topYt.videoId, size = 210.dp, radius = 22.dp, contentDescription = topYt.title)
                                    Text(topYt.title, style = MaterialTheme.typography.headlineMedium, color = OnArt.fg, textAlign = TextAlign.Center)
                                    Text(topYt.channelTitle, style = MaterialTheme.typography.titleMedium, color = OnArt.dim, textAlign = TextAlign.Center)
                                } else {
                                    Text("Empieza a reproducir canciones reales para ver tu #1 aquí.", style = MaterialTheme.typography.titleLarge, color = OnArt.dim, textAlign = TextAlign.Center)
                                }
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
                                    Text("• Canciones escuchadas: $totalSongs", color = OnArt.fg, style = MaterialTheme.typography.titleMedium)
                                    Text("• Favoritas: $totalLiked", color = OnArt.fg, style = MaterialTheme.typography.titleMedium)
                                    Text("• Playlists: $totalPlaylists", color = OnArt.fg, style = MaterialTheme.typography.titleMedium)
                                    Text("• Artista #1: $topChannel", color = OnArt.fg, style = MaterialTheme.typography.titleMedium)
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
                text = "Escena ${scene + 1} de $totalScenes · Toca izquierda o derecha",
                style = MaterialTheme.typography.bodySmall,
                color = OnArt.dim,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
