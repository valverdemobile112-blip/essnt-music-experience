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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.ListeningStatsCalculator
import com.example.core.StatEntry
import com.example.core.StatsPeriod
import com.example.data.EssntUiState
import com.example.ui.components.EmptyState
import com.example.ui.components.GlassIconButton
import com.example.ui.theme.LocalEssntVisuals

@Composable
fun StatsScreen(
    state: EssntUiState,
    bottomPadding: Dp,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    var period by remember { mutableStateOf(StatsPeriod.ALL) }
    val summary = remember(period, state.history, state.localTracks, state.ytHistory, state.seconds) {
        ListeningStatsCalculator.calculate(
            period = period,
            localHistory = state.history,
            localTracks = state.localTracks,
            ytHistory = state.ytHistory,
            totalSeconds = state.seconds
        )
    }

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
                    Text("Estadísticas", style = MaterialTheme.typography.headlineMedium, color = visuals.foreground)
                    Text("Resumen real de escucha", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                StatsPeriod.entries.forEach { p ->
                    val active = p == period
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (active) visuals.foreground else visuals.surfaceElevated)
                            .clickable { period = p }
                            .padding(vertical = 12.dp)
                    ) {
                        Text(
                            text = p.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) visuals.background else visuals.foreground
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            ) {
                StatMetricCard("Reproducciones", summary.totalPlays.toString(), Modifier.weight(1f))
                StatMetricCard("Minutos", summary.totalMinutes.toString(), Modifier.weight(1f))
                StatMetricCard("Artistas", summary.uniqueArtists.toString(), Modifier.weight(1f))
            }
        }

        if (summary.topTracks.isEmpty() && summary.topArtists.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.BarChart,
                    title = "Aún sin estadísticas",
                    body = "Reproduce canciones locales o de YouTube para ver tus artistas y temas más escuchados."
                )
            }
        } else {
            if (summary.topTracks.isNotEmpty()) {
                item { StatsBarCard("Canciones más escuchadas", summary.topTracks) }
            }
            if (summary.topArtists.isNotEmpty()) {
                item { StatsBarCard("Artistas favoritos", summary.topArtists) }
            }
        }
    }
}

@Composable
private fun StatMetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    val visuals = LocalEssntVisuals.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(visuals.surface)
            .border(0.7.dp, visuals.border, RoundedCornerShape(20.dp))
            .padding(vertical = 16.dp)
    ) {
        Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = visuals.foreground)
        Text(label, style = MaterialTheme.typography.labelSmall, color = visuals.mutedForeground)
    }
}

@Composable
private fun StatsBarCard(title: String, entries: List<StatEntry>) {
    val visuals = LocalEssntVisuals.current
    val maxCount = entries.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(visuals.surface)
            .border(0.7.dp, visuals.border, RoundedCornerShape(22.dp))
            .padding(16.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = visuals.foreground)
        entries.forEach { entry ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(entry.label, style = MaterialTheme.typography.bodyMedium, color = visuals.foreground, modifier = Modifier.weight(1f))
                    Text("${entry.count}", style = MaterialTheme.typography.labelLarge, color = visuals.mutedForeground)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(visuals.surfaceElevated)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((entry.count.toFloat() / maxCount.toFloat()).coerceIn(0.08f, 1f))
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(visuals.foreground)
                    )
                }
            }
        }
    }
}
