package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.EssntLogo
import com.example.ui.components.RemoteCoverImage
import com.example.ui.theme.OnArt

@Composable
fun ReplayScreen(state: EssntUiState, onClose: () -> Unit,
                 onPlayYouTube: (List<YouTubeTrack>, Int) -> Unit) {
    BackHandler { onClose() }
    val context = LocalContext.current
    val year = ReplayStats.yearAt(System.currentTimeMillis())
    val summary = remember(state.replayPlays, year) { ReplayStats.summarize(state.replayPlays, year) }
    var scene by remember { mutableIntStateOf(0) }
    val titles = listOf("Tu año en música", "Top 5 artistas", "Top 5 álbumes", "Top 5 canciones", "Top 5 géneros", "Tu resumen")
    val rankings = listOf(summary.artists, summary.albums, summary.songs, summary.genres)
    fun play(rank: ReplayRank) { onPlayYouTube(listOf(rank.track), 0) }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF242426), Color(0xFF050506))))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                titles.forEachIndexed { index, title ->
                    Box(Modifier.weight(1f).height(5.dp).clip(CircleShape)
                        .background(if (index <= scene) OnArt.fg else OnArt.faint)
                        .clickable { scene = index })
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                EssntLogo(size = 26.dp, color = OnArt.fg)
                Text("REPLAY $year", color = OnArt.fg, style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp),
                    modifier = Modifier.weight(1f).padding(start = 12.dp))
                IconButton(onClick = {
                    val text = buildString {
                        append("Mi ESSNT Replay $year · ${summary.total} reproducciones iniciadas en ESSNT\n")
                        titles.drop(1).take(4).zip(rankings).forEach { (title, ranks) ->
                            append("$title:\n")
                            ranks.forEachIndexed { i, r -> append("${i + 1}. ${r.name} · ${r.count}\n") }
                        }
                    }
                    runCatching { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text)
                    }, "Compartir Replay")) }
                }) { Icon(Icons.Rounded.Share, "Compartir Replay", tint = OnArt.fg) }
                IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, "Cerrar", tint = OnArt.fg) }
            }
            AnimatedContent(targetState = scene, transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "replayScene", modifier = Modifier.weight(1f).fillMaxWidth()) { current ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("${current + 1} / ${titles.size}", color = OnArt.dim, style = MaterialTheme.typography.labelMedium)
                    Text(titles[current], color = OnArt.fg,
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold))
                    when (current) {
                        0 -> {
                            Spacer(Modifier.height(24.dp))
                            EssntLogo(size = 90.dp, pearlescent = true)
                            Text("La música que\nte acompañó.", color = OnArt.fg,
                                style = MaterialTheme.typography.displayMedium)
                            Text("$year · ${summary.total} reproducciones iniciadas · ${summary.unique} canciones", color = OnArt.dim)
                            Text("Tu recorrido de YouTube dentro de ESSNT. Toca cualquier posición de un Top 5 para abrir su video en el reproductor.", color = OnArt.dim)
                            if (summary.total == 0) Text("Aún no hay escuchas registradas este año. Reproduce música y vuelve aquí.", color = OnArt.fg)
                        }
                        in 1..4 -> {
                            val ranks = rankings[current - 1]
                            Text(when(current) {
                                2 -> "Solo álbumes identificados en LRCLIB; las canciones sin álbum conocido no se clasifican."
                                4 -> "Solo géneros identificados al reproducir desde Explorar. No adivinamos el género."
                                else -> "Ordenado por reproducciones iniciadas este año en ESSNT."
                            }, color = OnArt.dim, style = MaterialTheme.typography.bodySmall)
                            if (ranks.isEmpty()) {
                                Spacer(Modifier.height(30.dp))
                                Text("Todavía no hay datos suficientes para este Top 5.", color = OnArt.fg,
                                    style = MaterialTheme.typography.titleLarge)
                            }
                            ranks.forEachIndexed { index, rank ->
                                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(OnArt.fill)
                                    .clickable { play(rank) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${index + 1}", color = OnArt.dim, style = MaterialTheme.typography.titleLarge,
                                        modifier = Modifier.width(28.dp))
                                    RemoteCoverImage(
                                        url = rank.track.thumbnailUrl,
                                        highResVideoId = rank.track.videoId,
                                        trackTitle = if (current == 1) null else rank.track.title,
                                        artistName = if (current == 1) null else rank.track.channelTitle,
                                        size = 56.dp,
                                        radius = if (current == 1) 28.dp else 12.dp,
                                        contentDescription = rank.name
                                    )
                                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                        Text(rank.name, color = OnArt.fg, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.titleMedium)
                                        Text("${rank.count} reproducciones", color = OnArt.dim, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Icon(Icons.Rounded.PlayArrow, "Ver video de ${rank.name}", tint = OnArt.fg)
                                }
                            }
                        }
                        else -> {
                            Text(summary.total.toString(), color = OnArt.fg,
                                style = MaterialTheme.typography.displayLarge.copy(fontSize = 80.sp))
                            Text("reproducciones iniciadas este año", color = OnArt.dim)
                            listOf("Artista" to summary.artists, "Álbum" to summary.albums,
                                "Canción" to summary.songs, "Género" to summary.genres).forEach { (name, ranks) ->
                                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(OnArt.fill).padding(16.dp)) {
                                    Text("$name #1", color = OnArt.dim, style = MaterialTheme.typography.labelMedium)
                                    Text(ranks.firstOrNull()?.name ?: "Sin datos", color = OnArt.fg,
                                        style = MaterialTheme.typography.titleLarge)
                                }
                            }
                            TextButton(onClick = { scene = 0 }) { Text("Ver de nuevo", color = OnArt.fg) }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { scene-- }, enabled = scene > 0) {
                    Icon(Icons.Rounded.ChevronLeft, "Escena anterior", tint = if(scene > 0) OnArt.fg else OnArt.faint)
                }
                Text("Tú marcas el ritmo", color = OnArt.dim, style = MaterialTheme.typography.bodySmall)
                IconButton(onClick = { scene++ }, enabled = scene < titles.lastIndex) {
                    Icon(Icons.Rounded.ChevronRight, "Escena siguiente", tint = if(scene < titles.lastIndex) OnArt.fg else OnArt.faint)
                }
            }
            Text("Datos guardados en este dispositivo desde que activaste el historial. No incluye el historial externo de YouTube ni música local.",
                color = OnArt.dim, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
        }
    }
}
