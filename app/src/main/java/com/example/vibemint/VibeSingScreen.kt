package com.example.vibemint

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.EssntUiState
import com.example.data.YouTubeApi
import com.example.data.YouTubeTrack
import com.example.ui.components.RemoteCoverImage
import com.example.ui.theme.LocalEssntVisuals

@Composable
fun VibeSingScreen(
    state: EssntUiState,
    onClose: () -> Unit,
    onPlayYouTubeQueue: (List<YouTubeTrack>, Int, String) -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit
) {
    val visuals = LocalEssntVisuals.current
    var searchQuery by remember { mutableStateOf("") }
    var karaokeMode by remember { mutableStateOf("KARAOKE") } // KARAOKE, COMPACT, FULL
    var volume by remember { mutableFloatStateOf(0.8f) }

    val popularTracks: List<YouTubeTrack> = remember { YouTubeApi.FALLBACK_TRACKS }
    val filteredTracks: List<YouTubeTrack> = remember(searchQuery, popularTracks) {
        if (searchQuery.isBlank()) popularTracks
        else popularTracks.filter {
            it.title.contains(searchQuery, ignoreCase = true) || it.channelTitle.contains(searchQuery, ignoreCase = true)
        }
    }

    val activeTrack = state.activeYouTubeTrack ?: popularTracks.firstOrNull()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF2E0854),
                        Color(0xFF130326),
                        Color(0xFF000000)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            // Top Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver", tint = Color.White)
                    }
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Mic, contentDescription = null, tint = Color(0xFFFF1EB8), modifier = Modifier.size(18.dp))
                            Text("VIBE SING", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black), color = Color.White)
                        }
                        Text("Karaoke inteligente · Sincronización palabra por palabra", style = MaterialTheme.typography.bodySmall, color = Color(0xFFD9A6FF))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf("KARAOKE", "COMPACT", "FULL").forEach { mode ->
                        val selected = karaokeMode == mode
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) Color(0xFF9333EA) else Color.White.copy(alpha = 0.1f))
                                .clickable { karaokeMode = mode }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(mode, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Buscar canción para cantar...", color = Color.White.copy(alpha = 0.5f)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Color(0xFFD946EF)) },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Active Karaoke Stage / Player View
            if (activeTrack != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (karaokeMode == "COMPACT") 140.dp else 260.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color(0xFF1D1336).copy(alpha = 0.85f))
                        .padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        RemoteCoverImage(
                            url = activeTrack.thumbnailUrl,
                            highResVideoId = activeTrack.videoId,
                            size = if (karaokeMode == "COMPACT") 80.dp else 120.dp,
                            radius = 20.dp,
                            contentDescription = activeTrack.title
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "EN VIVO EN VIBE SING",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFFF1EB8)
                            )
                            Text(
                                text = activeTrack.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 2
                            )
                            Text(
                                text = activeTrack.channelTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD9C2FF),
                                maxLines = 1
                            )
                            // Progressive Word Illumination preview line
                            Text(
                                text = "♪ Iluminación progresiva palabra por palabra activa ♪",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = Color(0xFF00E5FF)
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconButton(
                                onClick = onTogglePlay,
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(Color(0xFF6D28D9), Color(0xFFFF1EB8))))
                            ) {
                                Icon(
                                    imageVector = if (state.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Reproducir",
                                    tint = Color.White
                                )
                            }
                            IconButton(onClick = onNext) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Siguiente", tint = Color.White)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Canciones populares para Karaoke",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                contentPadding = PaddingValues(bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                itemsIndexed(filteredTracks) { idx: Int, track: YouTubeTrack ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .clickable {
                                onPlayYouTubeQueue(filteredTracks, idx, "Vibe Sing")
                            }
                            .padding(12.dp)
                    ) {
                        RemoteCoverImage(
                            url = track.thumbnailUrl,
                            highResVideoId = track.videoId,
                            size = 54.dp,
                            radius = 14.dp,
                            contentDescription = track.title
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = track.channelTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD9C2FF),
                                maxLines = 1
                            )
                        }
                        IconButton(onClick = {
                            onPlayYouTubeQueue(filteredTracks, idx, "Vibe Sing")
                        }) {
                            Icon(Icons.Rounded.Mic, contentDescription = "Cantar", tint = Color(0xFFFF1EB8))
                        }
                    }
                }
            }
        }
    }
}
