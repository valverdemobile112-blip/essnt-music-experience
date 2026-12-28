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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.SmartLibraryAnalyzer
import com.example.data.EssntUiState
import com.example.ui.components.EmptyState
import com.example.ui.components.GlassIconButton
import com.example.ui.theme.LocalEssntVisuals

@Composable
fun SmartLibraryScreen(
    state: EssntUiState,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onCleanLocalDuplicates: () -> Unit
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    val combinedYt = remember(state.ytLiked, state.ytHistory) {
        (state.ytLiked + state.ytHistory)
    }
    val report = remember(state.localTracks, combinedYt) {
        SmartLibraryAnalyzer.analyze(state.localTracks, combinedYt)
    }
    var filter by remember { mutableStateOf("Todas") }
    val filters = listOf("Todas", "Duplicadas", "Metadatos incompletos", "Locales", "YouTube")

    val filteredIssues = report.issues.filter { issue ->
        when (filter) {
            "Duplicadas" -> issue.isDuplicate
            "Metadatos incompletos" -> issue.isIncomplete
            "Locales" -> issue.isLocal
            "YouTube" -> !issue.isLocal
            else -> true
        }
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
                    Text("Biblioteca inteligente", style = MaterialTheme.typography.headlineMedium, color = visuals.foreground)
                    Text("Duplicados y metadatos", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                }
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                SmartStatChip("Pistas", report.totalTracks.toString(), Modifier.weight(1f))
                SmartStatChip("Duplicados", (report.duplicateLocalCount + report.duplicateYtCount).toString(), Modifier.weight(1f))
                SmartStatChip("Incompletas", report.incompleteCount.toString(), Modifier.weight(1f))
            }
            if (report.duplicateLocalCount > 0) {
                Button(
                    onClick = onCleanLocalDuplicates,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .height(50.dp)
                        .testTag("smart_library_clean_button")
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Limpiar ${report.duplicateLocalCount} duplicado(s) local(es)")
                }
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filters) { item ->
                    val active = item == filter
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) visuals.foreground else visuals.surfaceElevated)
                            .clickable { filter = item }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = item,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) visuals.background else visuals.foreground
                        )
                    }
                }
            }
        }

        if (filteredIssues.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.CheckCircle,
                    title = "Todo en orden",
                    body = "No detectamos elementos con este filtro en tu biblioteca actual."
                )
            }
        } else {
            items(filteredIssues, key = { "${it.isLocal}-${it.trackId}-${it.reason}" }) { issue ->
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 5.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(visuals.surface)
                        .border(0.7.dp, visuals.border, RoundedCornerShape(20.dp))
                        .padding(14.dp)
                ) {
                    Text(issue.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = visuals.foreground)
                    Text("${issue.artist} · ${if (issue.isLocal) "Local" else "YouTube"}", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                    Text(issue.reason, style = MaterialTheme.typography.labelSmall, color = visuals.destructive)
                }
            }
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun SmartStatChip(label: String, value: String, modifier: Modifier = Modifier) {
    val visuals = LocalEssntVisuals.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(visuals.surface)
            .border(0.7.dp, visuals.border, RoundedCornerShape(20.dp))
            .padding(vertical = 14.dp)
    ) {
        Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = visuals.foreground)
        Text(label, style = MaterialTheme.typography.labelSmall, color = visuals.mutedForeground)
    }
}
