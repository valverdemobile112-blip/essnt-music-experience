package com.example.vibemint

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.YouTubeTrack
import com.example.ui.components.RemoteCoverImage
import java.util.Locale

/**
 * Renders choreographed, real-data animated visuals for each of the 11 timed chapters
 * inside the 20-minute vibeMINT 3 experience. Zero quizzes or questionnaires.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VibeMintChapterBody(
    chapter: VibeMintChapter,
    chapterProgress: Float,
    report: VibeMintAnnualReport,
    currentCue: NarrativeSegment,
    onPlayTrack: (YouTubeTrack, String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onShareHighlight: (HighlightMoment) -> Unit,
    onOpenFullReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Sub-beat inside the chapter (0 -> spotlight, 1 -> ranking/chart, 2 -> deep highlight)
    val subBeat = when {
        chapterProgress < 0.34f -> 0
        chapterProgress < 0.68f -> 1
        else -> 2
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 4.dp, vertical = 6.dp)
    ) {
        // Narrative synchronized banner
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(VibeMintPalette.GlassDark.copy(alpha = 0.86f))
                .border(0.9.dp, chapter.accentEnd.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = currentCue.tag,
                    color = chapter.accentEnd,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                )
                Text(
                    text = chapter.timeRangeLabel,
                    color = VibeMintPalette.MutedIce,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Text(
                text = currentCue.text,
                color = VibeMintPalette.CrispWhite,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp)
            )
        }

        AnimatedContent(
            targetState = chapter to subBeat,
            transitionSpec = { fadeIn(tween(340)) togetherWith fadeOut(tween(240)) },
            label = "chapterBeat"
        ) { (ch, beat) ->
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                when (ch) {
                    VibeMintChapter.INTRODUCTION -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(VibeMintPalette.GlassDark.copy(alpha = 0.82f))
                                .border(1.dp, VibeMintPalette.ElectricBlue.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                                .padding(20.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.vibeats_marca_v2),
                                contentDescription = "Logotipo oficial VIBEATS",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth(0.75f).height(96.dp)
                            )
                            Text(
                                text = "YOUR YEAR IN MUSIC · ${report.year}",
                                color = VibeMintPalette.NeonPink,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 1.6.sp)
                            )
                            Text(
                                text = "Your Year. Your Music. Your Story.",
                                color = VibeMintPalette.CrispWhite,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Producción audiovisual de 20:00 basada 100 % en tus registros reales dentro de VIBEATS.",
                                color = VibeMintPalette.MutedIce,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    VibeMintChapter.YOUR_YEAR_IN_MUSIC -> {
                        if (report.totalPlays == 0) {
                            SparseDataCard(
                                title = "Sin reproducciones registradas en ${report.year}",
                                body = report.dataIntegrityNotice
                            )
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                BigMetricBox("${report.totalPlays}", "Reproducciones", VibeMintPalette.ElectricBlue, Modifier.weight(1f))
                                BigMetricBox("${report.uniqueSongs}", "Canciones únicas", VibeMintPalette.Magenta, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                BigMetricBox("${report.totalPlaybackMinutes}", if (report.usesMeasuredSeconds) "Min. reales" else "Min. est.", VibeMintPalette.NeonPink, Modifier.weight(1f))
                                BigMetricBox("${report.uniqueArtists}", "Artistas distintos", VibeMintPalette.VibrantPurple, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                BigMetricBox("${report.activeDays}", "Días activos", VibeMintPalette.CrispWhite, Modifier.weight(1f))
                                BigMetricBox("${report.completedPlays}", "Completas (${report.completionRatePct}%)", VibeMintPalette.ElectricBlue, Modifier.weight(1f))
                            }
                        }
                    }

                    VibeMintChapter.YOUR_TOP_ARTISTS -> {
                        if (report.topArtists.isEmpty()) {
                            SparseDataCard("Sin artistas registrados aún", "Escucha música en VIBEATS durante ${report.year} para generar tu podio real.")
                        } else {
                            if (beat == 0) {
                                val top1 = report.topArtists.first()
                                HeroMediaSpotlightCard(
                                    badge = "ARTISTA #1 DE ${report.year}",
                                    title = top1.name,
                                    subtitle = "${top1.plays} reproducciones · ${top1.sharePct}% de tu año" +
                                        if (top1.trackedMinutes > 0) " · ${top1.trackedMinutes} min reales" else "",
                                    imageUrl = top1.coverUrl,
                                    accent = VibeMintPalette.ElectricBlue,
                                    primaryActionLabel = "Abrir artista",
                                    onPrimaryAction = { onOpenArtist(top1.name) },
                                    secondaryActionLabel = top1.sampleTrack?.let { "Reproducir" },
                                    onSecondaryAction = { top1.sampleTrack?.let { onPlayTrack(it, "vibeMINT 3 · ${top1.name}") } }
                                )
                            } else {
                                report.topArtists.take(if (beat == 1) 5 else 10).forEach { art ->
                                    RankedRowCard(
                                        rank = art.rank,
                                        title = art.name,
                                        subtitle = "${art.plays} plays · ${art.sharePct}%",
                                        imageUrl = art.coverUrl,
                                        accent = VibeMintPalette.BrandSpectrum[(art.rank - 1) % VibeMintPalette.BrandSpectrum.size],
                                        onClick = { onOpenArtist(art.name) }
                                    )
                                }
                            }
                        }
                    }

                    VibeMintChapter.YOUR_TOP_SONGS -> {
                        if (report.topSongs.isEmpty()) {
                            SparseDataCard("Sin canciones registradas aún", "Tus himnos más escuchados en ${report.year} aparecerán automáticamente aquí.")
                        } else {
                            if (beat == 0) {
                                val s1 = report.topSongs.first()
                                HeroMediaSpotlightCard(
                                    badge = "TU HIMNO #1 · ${s1.plays} PLAYS",
                                    title = s1.title,
                                    subtitle = "${s1.artist} · ${s1.sharePct}% de tu escucha" + if (s1.isFavorite) " · ♥ Favorita" else "",
                                    imageUrl = s1.track.thumbnailUrl,
                                    accent = VibeMintPalette.NeonPink,
                                    primaryActionLabel = "Reproducir tema",
                                    onPrimaryAction = { onPlayTrack(s1.track, "vibeMINT 3 · Himno #1") },
                                    secondaryActionLabel = "Ver artista",
                                    onSecondaryAction = { onOpenArtist(s1.artist) }
                                )
                            } else {
                                report.topSongs.take(if (beat == 1) 5 else 10).forEach { song ->
                                    RankedRowCard(
                                        rank = song.rank,
                                        title = song.title,
                                        subtitle = "${song.artist} · ${song.plays} plays" + if (song.isFavorite) " ♥" else "",
                                        imageUrl = song.track.thumbnailUrl,
                                        accent = VibeMintPalette.BrandSpectrum[(song.rank - 1) % VibeMintPalette.BrandSpectrum.size],
                                        onClick = { onPlayTrack(song.track, "vibeMINT 3 · Top Canciones") }
                                    )
                                }
                                if (beat == 2 && report.favoriteMatchedSongs.isNotEmpty()) {
                                    Text(
                                        text = "Favoritas en rotación (${report.favoriteMatchedSongs.size} temas)",
                                        color = VibeMintPalette.NeonPink,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    report.favoriteMatchedSongs.take(3).forEach { fav ->
                                        RankedRowCard(
                                            rank = fav.rank,
                                            title = fav.title,
                                            subtitle = "${fav.artist} · ${fav.plays} plays · Favorita",
                                            imageUrl = fav.track.thumbnailUrl,
                                            accent = VibeMintPalette.NeonPink,
                                            onClick = { onPlayTrack(fav.track, "vibeMINT 3 · Favoritas") }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    VibeMintChapter.YOUR_ALBUMS -> {
                        if (report.topAlbums.isEmpty()) {
                            SparseDataCard(
                                title = "Álbumes reales pendientes de verificación",
                                body = "No inventamos discos cuando las pistas no tienen álbum verificado. En cuanto se resuelvan metadatos de tus canciones de ${report.year}, aparecerán aquí."
                            )
                        } else {
                            if (beat == 0) {
                                val alb1 = report.topAlbums.first()
                                HeroMediaSpotlightCard(
                                    badge = "ÁLBUM #1 VERIFICADO",
                                    title = alb1.title,
                                    subtitle = "${alb1.artist} · ${alb1.plays} plays (${alb1.sharePct}%)",
                                    imageUrl = alb1.coverUrl,
                                    accent = VibeMintPalette.Magenta,
                                    primaryActionLabel = alb1.sampleTrack?.let { "Reproducir del álbum" } ?: "Ver artista",
                                    onPrimaryAction = {
                                        alb1.sampleTrack?.let { onPlayTrack(it, "vibeMINT 3 · ${alb1.title}") }
                                            ?: onOpenArtist(alb1.artist)
                                    },
                                    secondaryActionLabel = "Abrir artista",
                                    onSecondaryAction = { onOpenArtist(alb1.artist) }
                                )
                            } else {
                                report.topAlbums.take(8).forEach { alb ->
                                    RankedRowCard(
                                        rank = alb.rank,
                                        title = alb.title,
                                        subtitle = "${alb.artist} · ${alb.plays} plays",
                                        imageUrl = alb.coverUrl,
                                        accent = VibeMintPalette.BrandSpectrum[(alb.rank - 1) % VibeMintPalette.BrandSpectrum.size],
                                        onClick = { alb.sampleTrack?.let { onPlayTrack(it, "vibeMINT 3 · ${alb.title}") } }
                                    )
                                }
                            }
                        }
                    }

                    VibeMintChapter.YOUR_MUSICAL_TASTE -> {
                        if (report.topGenres.isEmpty()) {
                            SparseDataCard("Preferencias y géneros", report.declaredFavoritesSummary)
                        } else {
                            VibeAnimatedDonutChart(
                                items = report.topGenres.map { LabelPercent(it.name, it.sharePct, it.colorIndex) },
                                centerValue = "${report.topGenres.size}",
                                centerSubtitle = "Géneros"
                            )
                        }
                        GlassInfoCard(
                            title = "Preferencias declaradas vs historial",
                            body = report.declaredFavoritesSummary
                        )
                    }

                    VibeMintChapter.YOUR_MUSIC_THROUGH_THE_MONTHS -> {
                        VibeMonthlyBarChart(months = report.monthlyBreakdown)
                        GlassInfoCard(
                            title = "Evolución anual y cambios de hábito",
                            body = "${report.evolutionNarrative}\n${report.habitChangeSummary}"
                        )
                        if (beat >= 1) {
                            val activeMonths = report.monthlyBreakdown.filter { it.hasRecords }
                            if (activeMonths.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    activeMonths.forEach { m ->
                                        Column(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(VibeMintPalette.GlassElevated)
                                                .border(0.7.dp, VibeMintPalette.SubtleBorder, RoundedCornerShape(12.dp))
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Text("${m.shortLabel}: ${m.plays} plays", color = VibeMintPalette.NeonPink, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                            m.topArtist?.let { Text(it, color = VibeMintPalette.CrispWhite, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    VibeMintChapter.YOUR_DISCOVERIES -> {
                        report.firstSongOfYear?.let { fs ->
                            HeroMediaSpotlightCard(
                                badge = "TU PRIMER TEMA DE ${report.year}",
                                title = fs.title,
                                subtitle = "${fs.artist} · ${fs.plays} reproducciones acumuladas",
                                imageUrl = fs.track.thumbnailUrl,
                                accent = VibeMintPalette.ElectricBlue,
                                primaryActionLabel = "Reproducir",
                                onPrimaryAction = { onPlayTrack(fs.track, "vibeMINT 3 · Primer tema") },
                                secondaryActionLabel = "Abrir artista",
                                onSecondaryAction = { onOpenArtist(fs.artist) }
                            )
                        }
                        if (report.discoveredArtists.isNotEmpty()) {
                            Text(
                                text = if (report.dataAvailability.hasPriorYearBaseline) "Nuevos artistas respecto a años previos"
                                else "Artistas explorados en ${report.year} (sin línea base previa)",
                                color = VibeMintPalette.ElectricBlue,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            report.discoveredArtists.take(4).forEach { art ->
                                RankedRowCard(
                                    rank = art.rank,
                                    title = art.name,
                                    subtitle = "${art.plays} plays",
                                    imageUrl = art.coverUrl,
                                    accent = VibeMintPalette.VibrantPurple,
                                    onClick = { onOpenArtist(art.name) }
                                )
                            }
                        }
                        if (report.discoveredGenres.isNotEmpty()) {
                            GlassInfoCard(
                                title = "Géneros incorporados",
                                body = report.discoveredGenres.joinToString(" · ")
                            )
                        }
                    }

                    VibeMintChapter.ADVANCED_MUSIC_STATISTICS -> {
                        if (beat == 0) {
                            VibeRadarChart(metrics = report.radarProfile)
                        } else if (beat == 1) {
                            VibeHourlyPulseChart(hourBuckets = report.hourBuckets)
                            if (report.dayPartDistribution.isNotEmpty()) {
                                VibeAnimatedDonutChart(
                                    items = report.dayPartDistribution,
                                    centerValue = report.peakDayPart ?: "Activo",
                                    centerSubtitle = "Franja top"
                                )
                            }
                        } else {
                            report.comparativeMetrics.forEach { metric ->
                                VibeComparativeBalanceBar(metric = metric)
                            }
                        }
                    }

                    VibeMintChapter.YOUR_MUSIC_IDENTITY -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            VibeMintPalette.ElectricBlue.copy(alpha = 0.24f),
                                            VibeMintPalette.IntenseViolet.copy(alpha = 0.30f),
                                            VibeMintPalette.NeonPink.copy(alpha = 0.22f)
                                        )
                                    )
                                )
                                .border(1.1.dp, VibeMintPalette.Magenta.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                                .padding(18.dp)
                        ) {
                            Text(
                                text = "IDENTIDAD MUSICAL ${report.year}",
                                color = VibeMintPalette.NeonPink,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                            )
                            Text(
                                text = report.identityArchetype,
                                color = VibeMintPalette.CrispWhite,
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = report.identityDescription,
                                color = VibeMintPalette.MutedIce,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                report.identityTraits.forEach { trait ->
                                    Text(
                                        text = trait,
                                        color = VibeMintPalette.CrispWhite,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.14f))
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                        GlassInfoCard("Disponibilidad y transparencia", report.dataIntegrityNotice)
                    }

                    VibeMintChapter.THE_FINAL_RECAP -> {
                        report.highlightMoments.take(4).forEach { moment ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(VibeMintPalette.GlassDark.copy(alpha = 0.90f))
                                    .border(0.8.dp, VibeMintPalette.Magenta.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                    .clickable {
                                        moment.sampleTrack?.let { onPlayTrack(it, "vibeMINT 3 · ${moment.title}") }
                                            ?: moment.artistToOpen?.let(onOpenArtist)
                                    }
                                    .padding(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${moment.chapterTitle} · ${moment.badge}",
                                        color = VibeMintPalette.ElectricBlue,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = moment.title,
                                        color = VibeMintPalette.CrispWhite,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = moment.detail,
                                        color = VibeMintPalette.MutedIce,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                IconButton(onClick = { onShareHighlight(moment) }) {
                                    Icon(Icons.Rounded.Share, "Compartir momento", tint = VibeMintPalette.NeonPink)
                                }
                            }
                        }
                        Button(
                            onClick = onOpenFullReport,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VibeMintPalette.NeonPink,
                                contentColor = VibeMintPalette.CrispWhite
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("vibemint3_open_annual_report_cta")
                        ) {
                            Text("Abrir Informe Anual Completo ${report.year}", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BigMetricBox(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(VibeMintPalette.GlassDark.copy(alpha = 0.88f))
            .border(0.8.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(value, color = accent, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold))
        Text(label, color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun HeroMediaSpotlightCard(
    badge: String,
    title: String,
    subtitle: String,
    imageUrl: String?,
    accent: Color,
    primaryActionLabel: String,
    onPrimaryAction: () -> Unit,
    secondaryActionLabel: String? = null,
    onSecondaryAction: () -> Unit = {}
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(VibeMintPalette.GlassDark.copy(alpha = 0.92f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!imageUrl.isNullOrBlank()) {
                RemoteCoverImage(
                    url = imageUrl,
                    size = 64.dp,
                    radius = 14.dp,
                    contentDescription = title
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.25f))
                ) {
                    Icon(Icons.Rounded.Album, null, tint = VibeMintPalette.CrispWhite)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(badge, color = accent, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                Text(title, color = VibeMintPalette.CrispWhite, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.bodySmall)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onPrimaryAction,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = VibeMintPalette.CrispWhite),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(primaryActionLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (secondaryActionLabel != null) {
                OutlinedButton(
                    onClick = onSecondaryAction,
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.Person, null, tint = VibeMintPalette.CrispWhite, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(secondaryActionLabel, color = VibeMintPalette.CrispWhite, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun RankedRowCard(
    rank: Int,
    title: String,
    subtitle: String,
    imageUrl: String?,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(VibeMintPalette.GlassDark.copy(alpha = 0.85f))
            .border(0.7.dp, VibeMintPalette.SubtleBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Text(
            text = "#$rank",
            color = accent,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            modifier = Modifier.width(30.dp)
        )
        if (!imageUrl.isNullOrBlank()) {
            RemoteCoverImage(url = imageUrl, size = 40.dp, radius = 9.dp, contentDescription = title)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = VibeMintPalette.CrispWhite, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Rounded.PlayArrow, "Abrir", tint = accent, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SparseDataCard(title: String, body: String) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(VibeMintPalette.GlassDark.copy(alpha = 0.90f))
            .border(0.9.dp, VibeMintPalette.ElectricBlue.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Text(title, color = VibeMintPalette.CrispWhite, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        Text(body, color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun GlassInfoCard(title: String, body: String) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(VibeMintPalette.GlassDark.copy(alpha = 0.86f))
            .border(0.8.dp, VibeMintPalette.SubtleBorder, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Text(title, color = VibeMintPalette.Magenta, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
        Text(body, color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.bodySmall)
    }
}
