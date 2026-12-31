package com.example.vibemint

import android.widget.Toast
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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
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
import com.example.data.YouTubeTrack
import com.example.ui.components.RemoteCoverImage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AnnualReportTab(val label: String) {
    SUMMARY("Resumen"),
    RANKINGS("Rankings"),
    MONTHS("Meses"),
    STATS("Estadísticas"),
    SAVED("Guardados")
}

@Composable
fun VibeMintReportScreen(
    report: VibeMintAnnualReport,
    savedReports: List<VibeMintAnnualReport>,
    isSaved: Boolean,
    onSaveReport: (VibeMintAnnualReport) -> Unit,
    onSelectSavedReport: (VibeMintAnnualReport) -> Unit,
    onPlayTrack: (YouTubeTrack, String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onRestartVideo: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(AnnualReportTab.SUMMARY) }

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
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Volver al video", tint = VibeMintPalette.CrispWhite)
                }
                Image(
                    painter = painterResource(id = R.drawable.vibeats_logo_v2),
                    contentDescription = "Logo oficial VIBEATS",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(32.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = "vibeMINT 3 · INFORME ANUAL ${report.year}",
                        color = VibeMintPalette.NeonPink,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    )
                    Text(
                        text = report.identityArchetype,
                        color = VibeMintPalette.CrispWhite,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onRestartVideo,
                    modifier = Modifier.testTag("vibemint3_report_restart")
                ) {
                    Icon(Icons.Rounded.Replay, "Ver desde 00:00", tint = VibeMintPalette.CrispWhite)
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                AnnualReportTab.entries.forEach { tab ->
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

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                when (activeTab) {
                    AnnualReportTab.SUMMARY -> {
                        item {
                            ReportPanel(title = "${report.year} en cifras confirmadas") {
                                Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                                    VibeMetricRing(report.completionRatePct, "Completas", VibeMintPalette.ElectricBlue, VibeMintPalette.Magenta)
                                    VibeMetricRing(
                                        percent = ((report.dataAvailability.recordedMonthsCount / 12f) * 100f).toInt().coerceIn(0, 100),
                                        label = "Meses c/datos",
                                        accentStart = VibeMintPalette.VibrantPurple,
                                        accentEnd = VibeMintPalette.NeonPink
                                    )
                                }
                                Text(
                                    text = "${report.totalPlays} reproducciones · ${report.uniqueSongs} canciones únicas · ${report.uniqueArtists} artistas · ${report.totalPlaybackMinutes} ${if (report.usesMeasuredSeconds) "min reales" else "min estimados"}",
                                    color = VibeMintPalette.CrispWhite,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = "Días activos: ${report.activeDays} · Racha más larga: ${report.longestStreakDays} días",
                                    color = VibeMintPalette.MutedIce,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        item {
                            ReportPanel(title = "Identidad musical anual") {
                                Text(report.identityArchetype, color = VibeMintPalette.NeonPink, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                                Text(report.identityDescription, color = VibeMintPalette.CrispWhite, style = MaterialTheme.typography.bodyMedium)
                                Text(report.declaredFavoritesSummary, color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        item {
                            ReportPanel(title = "Momentos destacados (${report.year})") {
                                report.highlightMoments.forEach { m ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.White.copy(alpha = 0.05f))
                                            .clickable {
                                                m.sampleTrack?.let { onPlayTrack(it, "vibeMINT 3 · ${m.title}") }
                                                    ?: m.artistToOpen?.let(onOpenArtist)
                                            }
                                            .padding(10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${m.chapterTitle} · ${m.badge}", color = VibeMintPalette.ElectricBlue, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                            Text(m.title, color = VibeMintPalette.CrispWhite, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            Text(m.detail, color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.bodySmall)
                                        }
                                        IconButton(onClick = { VibeMintReportStorage.shareHighlightText(context, m, report.year) }) {
                                            Icon(Icons.Rounded.Share, "Compartir momento", tint = VibeMintPalette.NeonPink)
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            ReportPanel(title = "Disponibilidad e integridad de datos") {
                                Text(report.dataIntegrityNotice, color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    AnnualReportTab.RANKINGS -> {
                        item {
                            ReportPanel(title = "Top Artistas (${report.topArtists.size})") {
                                if (report.topArtists.isEmpty()) {
                                    Text("Sin registros de artistas para ${report.year}.", color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.bodySmall)
                                } else {
                                    report.topArtists.forEach { art ->
                                        ReportMediaRow(
                                            rank = art.rank,
                                            title = art.name,
                                            subtitle = "${art.plays} plays · ${art.sharePct}%",
                                            imageUrl = art.coverUrl,
                                            onClick = { onOpenArtist(art.name) }
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            ReportPanel(title = "Top Canciones (${report.topSongs.size})") {
                                if (report.topSongs.isEmpty()) {
                                    Text("Sin registros de canciones para ${report.year}.", color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.bodySmall)
                                } else {
                                    report.topSongs.forEach { song ->
                                        ReportMediaRow(
                                            rank = song.rank,
                                            title = song.title,
                                            subtitle = "${song.artist} · ${song.plays} plays" + if (song.isFavorite) " ♥" else "",
                                            imageUrl = song.track.thumbnailUrl,
                                            onClick = { onPlayTrack(song.track, "vibeMINT 3 · Informe ${report.year}") }
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            ReportPanel(title = "Álbumes Verificados (${report.topAlbums.size})") {
                                if (report.topAlbums.isEmpty()) {
                                    Text("No hay álbumes verificados disponibles para ${report.year}.", color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.bodySmall)
                                } else {
                                    report.topAlbums.forEach { alb ->
                                        ReportMediaRow(
                                            rank = alb.rank,
                                            title = alb.title,
                                            subtitle = "${alb.artist} · ${alb.plays} plays",
                                            imageUrl = alb.coverUrl,
                                            onClick = {
                                                alb.sampleTrack?.let { onPlayTrack(it, "vibeMINT 3 · ${alb.title}") }
                                                    ?: onOpenArtist(alb.artist)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AnnualReportTab.MONTHS -> {
                        item {
                            ReportPanel(title = "Actividad mes a mes · ${report.year}") {
                                VibeMonthlyBarChart(months = report.monthlyBreakdown)
                                Spacer(Modifier.height(6.dp))
                                Text(report.evolutionNarrative, color = VibeMintPalette.CrispWhite, style = MaterialTheme.typography.bodyMedium)
                                Text(report.habitChangeSummary, color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.bodySmall)
                                Text(report.dataAvailability.unrecordedMonthsLabel, color = VibeMintPalette.ElectricBlue, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        items(report.monthlyBreakdown.size) { idx ->
                            val m = report.monthlyBreakdown[idx]
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(VibeMintPalette.GlassDark)
                                    .border(0.7.dp, VibeMintPalette.SubtleBorder, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(m.fullLabel, color = VibeMintPalette.CrispWhite, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        text = if (m.hasRecords) {
                                            listOfNotNull(m.topArtist?.let { "Artista: $it" }, m.topGenre?.let { "Género: $it" }).joinToString(" · ")
                                                .ifBlank { "${m.plays} reproducciones registradas" }
                                        } else {
                                            "Sin registros en VIBEATS"
                                        },
                                        color = if (m.hasRecords) VibeMintPalette.MutedIce else VibeMintPalette.MutedIce.copy(alpha = 0.55f),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                Text(
                                    text = if (m.hasRecords) "${m.plays} plays" else "—",
                                    color = if (m.hasRecords) VibeMintPalette.NeonPink else VibeMintPalette.MutedIce.copy(alpha = 0.45f),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }

                    AnnualReportTab.STATS -> {
                        if (report.topGenres.isNotEmpty()) {
                            item {
                                ReportPanel(title = "Distribución de géneros") {
                                    VibeAnimatedDonutChart(
                                        items = report.topGenres.map { LabelPercent(it.name, it.sharePct, it.colorIndex) },
                                        centerValue = "${report.topGenres.size}",
                                        centerSubtitle = "Géneros"
                                    )
                                }
                            }
                        }
                        item {
                            ReportPanel(title = "Perfil radial de ${report.year}") {
                                VibeRadarChart(metrics = report.radarProfile)
                            }
                        }
                        item {
                            ReportPanel(title = "Ritmo horario (00h–23h)") {
                                VibeHourlyPulseChart(hourBuckets = report.hourBuckets)
                            }
                        }
                        item {
                            ReportPanel(title = "Comparativas estadísticas") {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    report.comparativeMetrics.forEach { VibeComparativeBalanceBar(it) }
                                }
                            }
                        }
                    }

                    AnnualReportTab.SAVED -> {
                        if (savedReports.isEmpty()) {
                            item {
                                ReportPanel(title = "Historial de informes anuales") {
                                    Text("Aún no hay informes guardados en este dispositivo. Usa el botón Guardar inferior para conservar esta edición.", color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.bodyMedium)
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
                                        .border(1.dp, if (isCurrent) VibeMintPalette.Magenta else VibeMintPalette.SubtleBorder, RoundedCornerShape(16.dp))
                                        .clickable { onSelectSavedReport(item) }
                                        .padding(14.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${item.year} · ${item.identityArchetype}", color = VibeMintPalette.CrispWhite, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text("$dateStr · ${item.totalPlays} plays", color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Text(if (isCurrent) "Activo" else "Ver", color = VibeMintPalette.ElectricBlue, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VibeMintPalette.DeepBlack.copy(alpha = 0.94f))
                    .border(0.6.dp, VibeMintPalette.SubtleBorder)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Button(
                    onClick = {
                        onSaveReport(report)
                        Toast.makeText(context, "Resumen anual guardado", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSaved) VibeMintPalette.IntenseViolet else VibeMintPalette.ElectricBlue,
                        contentColor = VibeMintPalette.CrispWhite
                    ),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("vibemint3_save_report_btn")
                ) {
                    Icon(Icons.Rounded.BookmarkAdded, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isSaved) "Guardado" else "Guardar", maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        VibeMintReportStorage.exportAndShareReport(context, report, asJson = false)
                            .onFailure { Toast.makeText(context, "Error al compartir informe", Toast.LENGTH_SHORT).show() }
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("vibemint3_export_txt_btn")
                ) {
                    Icon(Icons.Rounded.Share, null, tint = VibeMintPalette.CrispWhite, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Compartir", color = VibeMintPalette.CrispWhite, maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        VibeMintReportStorage.exportAndShareReport(context, report, asJson = true)
                            .onFailure { Toast.makeText(context, "Error al exportar JSON", Toast.LENGTH_SHORT).show() }
                    },
                    modifier = Modifier.height(48.dp).testTag("vibemint3_export_json_btn")
                ) {
                    Icon(Icons.Rounded.DataObject, "Exportar JSON", tint = VibeMintPalette.NeonPink, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun ReportPanel(title: String, content: @Composable () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(VibeMintPalette.GlassDark)
            .border(0.8.dp, VibeMintPalette.SubtleBorder, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Text(title, color = VibeMintPalette.CrispWhite, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        content()
    }
}

@Composable
private fun ReportMediaRow(
    rank: Int,
    title: String,
    subtitle: String,
    imageUrl: String?,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text("#$rank", color = VibeMintPalette.NeonPink, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), modifier = Modifier.width(28.dp))
        if (!imageUrl.isNullOrBlank()) {
            RemoteCoverImage(url = imageUrl, size = 38.dp, radius = 8.dp, contentDescription = title)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = VibeMintPalette.CrispWhite, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Rounded.PlayArrow, "Abrir", tint = VibeMintPalette.ElectricBlue, modifier = Modifier.size(18.dp))
    }
}
