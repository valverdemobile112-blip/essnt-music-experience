package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.Catalog
import com.example.data.EssntUiState
import com.example.data.FlowSession
import com.example.ui.components.EmptyState
import com.example.ui.components.GlassIconButton
import com.example.ui.theme.LocalEssntVisuals

@Composable
fun FlowSessionsScreen(
    state: EssntUiState,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onSaveSession: (String, String) -> Boolean,
    onPlaySession: (FlowSession) -> Unit,
    onDeleteSession: (String) -> Unit
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    var name by remember { mutableStateOf("") }
    var selectedMood by remember { mutableStateOf("Enfoque") }
    val moods = listOf("Enfoque", "Noche", "Energía", "Viaje", "Relax", "Libre")
    val queueSize = if (state.ytQueue.isNotEmpty()) state.ytQueue.size else if (state.activeYouTubeTrack != null) 1 else state.queue.size

    LazyColumn(
        contentPadding = PaddingValues(bottom = bottomPadding),
        modifier = Modifier
            .fillMaxSize()
            .background(visuals.background)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                GlassIconButton(icon = Icons.AutoMirrored.Rounded.ArrowBack, label = "Atrás", onClick = onBack)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("VIBEATS Flow", style = MaterialTheme.typography.headlineMedium, color = visuals.foreground)
                    Text("Sesiones inteligentes y colas guardadas", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                }
            }
        }

        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(visuals.surface)
                    .border(0.7.dp, visuals.border, RoundedCornerShape(24.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = "Guardar cola actual ($queueSize pistas)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = visuals.foreground
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("Ej. Sesión nocturna") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("flow_session_name_input")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(moods) { mood ->
                        val active = mood == selectedMood
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) visuals.foreground else visuals.surfaceElevated)
                                .clickable { selectedMood = mood }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = mood,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) visuals.background else visuals.foreground
                            )
                        }
                    }
                }
                Button(
                    onClick = {
                        if (onSaveSession(name, selectedMood)) name = ""
                    },
                    enabled = name.isNotBlank() && queueSize > 0,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = visuals.foreground,
                        contentColor = visuals.background
                    ),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("flow_save_session_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Guardar sesión Flow")
                }
            }
        }

        if (state.flowSessions.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Sin sesiones guardadas",
                    body = "Reproduce una cola y guárdala aquí para retomarla cuando quieras."
                )
            }
        } else {
            items(state.flowSessions, key = { it.id }) { session ->
                val count = if (session.ytTracks.isNotEmpty()) session.ytTracks.size else session.localTrackIds.size
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(visuals.surface)
                        .border(0.7.dp, visuals.border, RoundedCornerShape(22.dp))
                        .clickable { onPlaySession(session) }
                        .padding(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(visuals.surfaceElevated)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Reproducir sesión", tint = visuals.foreground)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(session.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = visuals.foreground)
                        Text(
                            text = "${session.mood} · $count pistas · ${Catalog.timeAgo(session.createdAtMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = visuals.mutedForeground
                        )
                    }
                    IconButton(onClick = { onDeleteSession(session.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar sesión", tint = visuals.mutedForeground)
                    }
                }
            }
        }
    }
}
