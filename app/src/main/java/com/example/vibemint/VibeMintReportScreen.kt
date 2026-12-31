package com.example.vibemint

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ReportTab(val label: String) {
    SUMMARY("Resumen"),
    CHARTS("Gráficos"),
    CATEGORIES("Categorías"),
    RECOMMENDATIONS("Rutas"),
    HISTORY("Guardados")
}

@Composable
fun VibeMintReportScreen(
    report: VibeMintReport,
    savedReports: List<VibeMintReport>,
    isSaved: Boolean,
    onSaveReport: (VibeMintReport) -> Unit,
    onSelectSavedReport: (VibeMintReport) -> Unit,
    onExploreQuery: (String) -> Unit,
    onRestartExperience: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(ReportTab.SUMMARY) }
    var expandedCategoryId by remember { mutableStateOf<String?>(report.categoryScores.firstOrNull()?.id) }
    var showConsistencyMethod by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VibeMintPalette.Obsidian)
            .testTag("vibemint3_report_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar with unmodified official VIBEATS logo
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("vibemint3_report_close")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Volver",
                        tint = VibeMintPalette.CrispWhite
                    )
                }
                Image(
                    painter = painterResource(id = R.drawable.vibeats_logo_v2),
                    contentDescription = "Logo oficial VIBEATS",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(34.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = "vibeMINT 3 · INFORME FINAL",
                        color = VibeMintPalette.Magenta,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    )
                    Text(
                        text = report.profileArchetype,
                        color = VibeMintPalette.CrispWhite,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onRestartExperience,
                    modifier = Modifier.testTag("vibemint3_report_restart")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Replay,
                        contentDescription = "Reiniciar vibeMINT 3",
                        tint = VibeMintPalette.CrispWhite
                    )
                }
            }

            // Tab chips row (48dp touch height)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                ReportTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) VibeMintPalette.BrandGradient
                                else Brush.horizontalGradient(listOf(VibeMintPalette.GlassDark, VibeMintPalette.GlassDark))
                            )
                            .border(
                                width = 0.8.dp,
                                color = if (selected) Color.Transparent else VibeMintPalette.SubtleBorder,
                                shape = CircleShape
                            )
                            .clickable { activeTab = tab }
                            .padding(horizontal = 18.dp)
                            .testTag("vibemint3_report_tab_${tab.name.lowercase(Locale.ROOT)}")
                    ) {
                        Text(
                            text = tab.label,
                            color = VibeMintPalette.CrispWhite,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                        )
                    }
                }
            }

            // Main scrollable report body
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                when (activeTab) {
                    ReportTab.SUMMARY -> {
                        item {
                            ReportHeroCard(
                                report = report,
                                showMethodology = showConsistencyMethod,
                                onToggleMethodology = { showConsistencyMethod = !showConsistencyMethod }
                            )
                        }
                        item {
                            SectionPanel(title = "Patrones observados") {
                                report.observedPatterns.forEach { p ->
                                    BulletLine(p, VibeMintPalette.ElectricBlue)
                                }
                            }
                        }
                        item {
                            SectionPanel(title = "Historial real y trazabilidad") {
                                Text(
                                    text = report.realPlaybackSummary,
                                    color = VibeMintPalette.MutedIce,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = report.methodologyDisclaimer,
                                    color = VibeMintPalette.Magenta.copy(alpha = 0.9f),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                        item {
                            SectionPanel(title = "Conclusiones principales") {
                                report.conclusions.forEach { c ->
                                    BulletLine(c, VibeMintPalette.NeonPink)
                                }
                            }
                        }
                    }

                    ReportTab.CHARTS -> {
                        item {
                            SectionPanel(
                                title = "Distribución de afinidad musical",
                                subtitle = "Calculada a partir de tus selecciones de géneros (Cap. 3) y tu historial real cuando existe."
                            ) {
                                VibeAnimatedDonutChart(
                                    items = report.dominantGenres,
                                    centerValue = "${report.dominantGenres.size}",
                                    centerSubtitle = "Familias"
                                )
                            }
                        }
                        item {
                            SectionPanel(
                                title = "Mapa radial multidimensional",
                                subtitle = "Visión equilibrada de identidad, exploración, oído perceptivo, inmersión, expresión y consistencia."
                            ) {
                                VibeRadarChart(metrics = report.radarMetrics)
                            }
                        }
                        item {
                            SectionPanel(
                                title = "Conexión emocional declarada",
                                subtitle = "Peso relativo de los roles expresivos seleccionados en el Cap. 7."
                            ) {
                                VibeHorizontalBarChart(items = report.emotionalProfile)
                            }
                        }
                        item {
                            SectionPanel(
                                title = "Contextos y hábitos de escucha",
                                subtitle = "Escenarios principales declarados en el Cap. 6."
                            ) {
                                VibeHorizontalBarChart(items = report.listeningHabits)
                            }
                        }
                        item {
                            SectionPanel(
                                title = "Comparación entre dimensiones",
                                subtitle = "Equilibrio porcentual entre polos opuestos."
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    report.dimensions.forEach { dim ->
                                        VibeComparativeBalanceBar(dimension = dim)
                                    }
                                }
                            }
                        }
                        item {
                            SectionPanel(
                                title = "Evolución a lo largo del recorrido",
                                subtitle = "Intensidad de participación desde el Cap. 1 al Cap. 11."
                            ) {
                                VibeTrendSparkline(points = report.trendPoints)
                            }
                        }
                    }

                    ReportTab.CATEGORIES -> {
                        item {
                            Text(
                                text = "Toca cada categoría para inspeccionar cómo se calculó y qué datos la respaldan.",
                                color = VibeMintPalette.MutedIce,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        items(report.categoryScores.size, key = { report.categoryScores[it].id }) { idx ->
                            val cat = report.categoryScores[idx]
                            val expanded = expandedCategoryId == cat.id
                            val accent = VibeMintPalette.BrandSpectrum[idx % VibeMintPalette.BrandSpectrum.size]
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(VibeMintPalette.GlassDark)
                                    .border(0.9.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                                    .clickable {
                                        expandedCategoryId = if (expanded) null else cat.id
                                    }
                                    .padding(16.dp)
                                    .testTag("vibemint3_category_${cat.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cat.name,
                                            color = VibeMintPalette.CrispWhite,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = cat.dataSource,
                                            color = accent,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    Text(
                                        text = "${cat.scorePct}%",
                                        color = VibeMintPalette.CrispWhite,
                                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Icon(
                                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (expanded) "Contraer detalle" else "Expandir detalle",
                                        tint = VibeMintPalette.MutedIce
                                    )
                                }
                                AnimatedVisibility(visible = expanded) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(top = 4.dp)
                                    ) {
                                        Text(
                                            text = cat.interpretation,
                                            color = VibeMintPalette.CrispWhite,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = "Metodología: ${cat.methodology}",
                                            color = VibeMintPalette.MutedIce,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    }

                    ReportTab.RECOMMENDATIONS -> {
                        item {
                            Text(
                                text = "Rutas musicales fundamentadas en tus respuestas y preferencias de exploración:",
                                color = VibeMintPalette.MutedIce,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        items(report.recommendations.size, key = { report.recommendations[it].searchQuery }) { idx ->
                            val rec = report.recommendations[idx]
                            val accent = VibeMintPalette.BrandSpectrum[idx % VibeMintPalette.BrandSpectrum.size]
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(VibeMintPalette.GlassDark)
                                    .border(1.dp, accent.copy(alpha = 0.48f), RoundedCornerShape(20.dp))
                                    .padding(16.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = rec.genreTag.uppercase(Locale.ROOT),
                                        color = accent,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                    )
                                }
                                Text(
                                    text = rec.title,
                                    color = VibeMintPalette.CrispWhite,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = rec.rationale,
                                    color = VibeMintPalette.MutedIce,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Button(
                                    onClick = { onExploreQuery(rec.searchQuery) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent,
                                        contentColor = VibeMintPalette.CrispWhite
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("vibemint3_explore_rec_$idx")
                                ) {
                                    Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Explorar en VIBEATS")
                                }
                            }
                        }
                    }

                    ReportTab.HISTORY -> {
                        if (savedReports.isEmpty()) {
                            item {
                                SectionPanel(title = "Informes guardados en este dispositivo") {
                                    Text(
                                        text = "Todavía no has guardado informes. Pulsa 'Guardar' abajo para conservar este perfil en tu historial local.",
                                        color = VibeMintPalette.MutedIce,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        } else {
                            items(savedReports.size, key = { savedReports[it].id }) { idx ->
                                val item = savedReports[idx]
                                val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(item.generatedAtMs))
                                val isCurrent = item.id == report.id
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (isCurrent) VibeMintPalette.GlassElevated else VibeMintPalette.GlassDark)
                                        .border(
                                            width = 1.dp,
                                            color = if (isCurrent) VibeMintPalette.Magenta else VibeMintPalette.SubtleBorder,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .clickable { onSelectSavedReport(item) }
                                        .padding(14.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.profileArchetype,
                                            color = VibeMintPalette.CrispWhite,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "$dateStr · Consistencia ${item.consistencyIndexPct}%",
                                            color = VibeMintPalette.MutedIce,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    Text(
                                        text = if (isCurrent) "Activo" else "Abrir",
                                        color = VibeMintPalette.ElectricBlue,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Save & Export action bar (48dp touch targets)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VibeMintPalette.DeepBlack.copy(alpha = 0.92f))
                    .border(0.6.dp, VibeMintPalette.SubtleBorder)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Button(
                    onClick = {
                        onSaveReport(report)
                        Toast.makeText(context, "Informe vibeMINT 3 guardado", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSaved) VibeMintPalette.IntenseViolet else VibeMintPalette.ElectricBlue,
                        contentColor = VibeMintPalette.CrispWhite
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("vibemint3_save_report_btn")
                ) {
                    Icon(Icons.Rounded.BookmarkAdded, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isSaved) "Guardado" else "Guardar", maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        VibeMintReportStorage.exportAndShareReport(context, report, asJson = false)
                            .onFailure { Toast.makeText(context, "No se pudo exportar el informe", Toast.LENGTH_SHORT).show() }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("vibemint3_export_txt_btn")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = VibeMintPalette.CrispWhite, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Exportar", color = VibeMintPalette.CrispWhite, maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        VibeMintReportStorage.exportAndShareReport(context, report, asJson = true)
                            .onFailure { Toast.makeText(context, "No se pudo exportar JSON", Toast.LENGTH_SHORT).show() }
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("vibemint3_export_json_btn")
                ) {
                    Icon(Icons.Rounded.DataObject, contentDescription = "Exportar JSON", tint = VibeMintPalette.NeonPink, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun ReportHeroCard(
    report: VibeMintReport,
    showMethodology: Boolean,
    onToggleMethodology: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        VibeMintPalette.ElectricBlue.copy(alpha = 0.22f),
                        VibeMintPalette.IntenseViolet.copy(alpha = 0.26f),
                        VibeMintPalette.NeonPink.copy(alpha = 0.20f)
                    )
                )
            )
            .border(1.dp, VibeMintPalette.Magenta.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
            .padding(18.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier.fillMaxWidth()
        ) {
            VibeConsistencyRing(
                percent = report.consistencyIndexPct,
                label = "Consistencia",
                accentStart = VibeMintPalette.ElectricBlue,
                accentEnd = VibeMintPalette.Magenta
            )
            VibeConsistencyRing(
                percent = if (report.perceptualMeasuredCount > 0) report.perceptualAccuracyPct else report.overallEngagementPct,
                label = if (report.perceptualMeasuredCount > 0) "Percepción" else "Participación",
                accentStart = VibeMintPalette.VibrantPurple,
                accentEnd = VibeMintPalette.NeonPink
            )
            VibeConsistencyRing(
                percent = if (report.rhythmSyncAccuracyPct > 0) report.rhythmSyncAccuracyPct else report.overallEngagementPct,
                label = if (report.rhythmSyncAccuracyPct > 0) "Pulso rítmico" else "Progreso MIT",
                accentStart = VibeMintPalette.Magenta,
                accentEnd = VibeMintPalette.ElectricBlue
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.38f))
                .clickable(onClick = onToggleMethodology)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(Icons.Rounded.Info, contentDescription = null, tint = VibeMintPalette.ElectricBlue, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = "¿Cómo se calculó tu índice de consistencia?",
                color = VibeMintPalette.CrispWhite,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (showMethodology) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = VibeMintPalette.MutedIce
            )
        }

        AnimatedVisibility(visible = showMethodology) {
            Text(
                text = report.consistencyExplanation,
                color = VibeMintPalette.MutedIce,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun SectionPanel(
    title: String,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(VibeMintPalette.GlassDark)
            .border(0.8.dp, VibeMintPalette.SubtleBorder, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Text(
            text = title,
            color = VibeMintPalette.CrispWhite,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                color = VibeMintPalette.MutedIce,
                style = MaterialTheme.typography.bodySmall
            )
        }
        content()
    }
}

@Composable
private fun BulletLine(text: String, bulletColor: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(7.dp)
                .clip(CircleShape)
                .background(bulletColor)
        )
        Text(
            text = text,
            color = VibeMintPalette.CrispWhite.copy(alpha = 0.92f),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
