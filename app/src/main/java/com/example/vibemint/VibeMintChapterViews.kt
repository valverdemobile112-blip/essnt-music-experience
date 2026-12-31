package com.example.vibemint

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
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
import androidx.compose.material.icons.rounded.MusicNote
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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

/**
 * Renders automatic Spotify Wrapped-inspired audiovisual compositions for all 11 chapters
 * (20:00 total) of vibeMIT 4.
 * Pure music + large covers + artist photos + vibrant changing gradients + animated stats.
 * ZERO AI voices, ZERO narration, ZERO quizzes, ZERO static slides.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VibeMintChapterBody(
    chapter: VibeMintChapter,
    beatIndex: Int,
    report: VibeMintAnnualReport,
    visualCue: StageVisualCue,
    activeSoundtrack: SoundtrackCue?,
    isPlaying: Boolean,
    onPlayTrack: (YouTubeTrack, String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onShareHighlight: (HighlightMoment) -> Unit,
    onOpenFullReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        // Bold Spotify Wrapped-style graphic poster headline (no AI narrator box)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = visualCue.badge,
                    color = VibeMintPalette.CyanGlow,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 1.4.sp)
                )
                repeat(chapter.beatCount) { idx ->
                    Box(
                        modifier = Modifier
                            .size(width = if (idx == beatIndex) 16.dp else 5.dp, height = 5.dp)
                            .clip(CircleShape)
                            .background(if (idx == beatIndex) VibeMintPalette.NeonPink else Color.White.copy(alpha = 0.28f))
                    )
                }
            }
            Text(
                text = visualCue.headline,
                color = VibeMintPalette.CrispWhite,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, lineHeight = 26.sp),
                textAlign = TextAlign.Center
            )
        }

        AnimatedContent(
            targetState = Triple(chapter, beatIndex, activeSoundtrack?.track?.videoId),
            transitionSpec = {
                (fadeIn(tween(420)) + scaleIn(initialScale = 0.94f, animationSpec = tween(420, easing = FastOutSlowInEasing))) togetherWith
                    (fadeOut(tween(240)) + scaleOut(targetScale = 1.03f, animationSpec = tween(240)))
            },
            label = "wrappedSceneTransition"
        ) { (ch, beat, _) ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                when (ch) {
                    VibeMintChapter.INTRODUCTION -> {
                        when (beat) {
                            0 -> {
                                WrappedLogoHeroCard(year = report.year, isPlaying = isPlaying)
                                activeSoundtrack?.let { cue ->
                                    WrappedHeroArtwork(
                                        imageUrl = cue.artworkUrl,
                                        videoId = cue.track.videoId,
                                        title = cue.displayTitle,
                                        subtitle = "Sonando ahora · ${cue.displayArtist}",
                                        badge = cue.roleLabel,
                                        accent = VibeMintPalette.NeonPink,
                                        isPlaying = isPlaying,
                                        isCircle = false,
                                        onClick = { onPlayTrack(cue.track, "vibeMIT 4 · Intro") }
                                    )
                                }
                            }
                            1 -> {
                                val mosaic = remember(report) { collectDistinctArtworks(report) }
                                WrappedArtworkMosaic(
                                    items = mosaic,
                                    caption = "${report.uniqueSongs} canciones · ${report.uniqueArtists} artistas reales",
                                    isPlaying = isPlaying
                                )
                            }
                            else -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    BigMetricPoster("${report.totalPlays}", "Reproducciones", VibeMintPalette.CyanGlow, Modifier.weight(1f))
                                    BigMetricPoster("${report.totalPlaybackMinutes}", if (report.usesMeasuredSeconds) "Min. reales" else "Min. est.", VibeMintPalette.NeonPink, Modifier.weight(1f))
                                }
                                activeSoundtrack?.let { cue ->
                                    WrappedHeroArtwork(
                                        imageUrl = cue.artworkUrl,
                                        videoId = cue.track.videoId,
                                        title = cue.displayTitle,
                                        subtitle = cue.displayArtist,
                                        badge = cue.roleLabel,
                                        accent = VibeMintPalette.ElectricBlue,
                                        isPlaying = isPlaying,
                                        isCircle = false,
                                        onClick = { onPlayTrack(cue.track, "vibeMIT 4 · Intro") }
                                    )
                                }
                            }
                        }
                    }

                    VibeMintChapter.YOUR_YEAR_IN_MUSIC -> {
                        if (report.totalPlays == 0) {
                            SparseDataCard("Sin reproducciones registradas en ${report.year}", report.dataIntegrityNotice)
                        } else {
                            when (beat) {
                                0 -> {
                                    KineticHeroNumberPoster(
                                        targetNumber = report.totalPlaybackMinutes,
                                        unitLabel = if (report.usesMeasuredSeconds) "MINUTOS REALES DE MÚSICA" else "MINUTOS ESTIMADOS",
                                        subLabel = "${report.activeDays} días activos en ${report.year}",
                                        accent = VibeMintPalette.CyanGlow
                                    )
                                    report.topSongs.firstOrNull()?.let { s1 ->
                                        WrappedHeroArtwork(
                                            imageUrl = s1.track.thumbnailUrl,
                                            videoId = s1.track.videoId,
                                            title = s1.title,
                                            subtitle = "${s1.artist} · ${s1.plays} plays",
                                            badge = "BANDA SONORA #1",
                                            accent = VibeMintPalette.NeonPink,
                                            isPlaying = isPlaying,
                                            isCircle = false,
                                            onClick = { onPlayTrack(s1.track, "vibeMIT 4 · Año") }
                                        )
                                    }
                                }
                                1 -> {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        BigMetricPoster("${report.totalPlays}", "Reproducciones", VibeMintPalette.ElectricBlue, Modifier.weight(1f))
                                        BigMetricPoster("${report.uniqueSongs}", "Canciones únicas", VibeMintPalette.Magenta, Modifier.weight(1f))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        BigMetricPoster("${report.uniqueArtists}", "Artistas reales", VibeMintPalette.NeonPink, Modifier.weight(1f))
                                        BigMetricPoster("${report.longestStreakDays} d", "Racha máxima", VibeMintPalette.CyanGlow, Modifier.weight(1f))
                                    }
                                }
                                else -> {
                                    Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                                        VibeMetricRing(report.completionRatePct, "Completas", VibeMintPalette.CyanGlow, VibeMintPalette.NeonPink, size = 108.dp)
                                        VibeMetricRing(
                                            percent = ((report.dataAvailability.recordedMonthsCount / 12f) * 100f).toInt().coerceIn(0, 100),
                                            label = "${report.dataAvailability.recordedMonthsCount}/12 meses",
                                            accentStart = VibeMintPalette.ElectricBlue,
                                            accentEnd = VibeMintPalette.Magenta,
                                            size = 108.dp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    VibeMintChapter.YOUR_TOP_ARTISTS -> {
                        if (report.topArtists.isEmpty()) {
                            SparseDataCard("Sin artistas registrados aún", "Escucha música en VIBEATS durante ${report.year} para ver tu podio.")
                        } else if (beat in 0..2) {
                            val artist = report.topArtists.getOrNull(beat) ?: report.topArtists.first()
                            val accent = VibeMintPalette.BrandSpectrum[(artist.rank - 1) % VibeMintPalette.BrandSpectrum.size]
                            WrappedHeroArtwork(
                                imageUrl = artist.coverUrl,
                                videoId = artist.sampleTrack?.videoId,
                                title = artist.name,
                                subtitle = "${artist.plays} reproducciones · ${artist.sharePct}% de tu año" +
                                    if (artist.trackedMinutes > 0) " · ${artist.trackedMinutes} min" else "",
                                badge = "PUESTO #${artist.rank} · SONANDO SU MÚSICA",
                                accent = accent,
                                isPlaying = isPlaying,
                                isCircle = true,
                                onClick = { onOpenArtist(artist.name) }
                            )
                            artist.sampleTrack?.let { sample ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(onClick = { onOpenArtist(artist.name) }, modifier = Modifier.weight(1f).height(48.dp)) {
                                        Icon(Icons.Rounded.Person, null, tint = VibeMintPalette.CrispWhite, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Perfil completo", color = VibeMintPalette.CrispWhite)
                                    }
                                    Button(
                                        onClick = { onPlayTrack(sample, "vibeMIT 4 · ${artist.name}") },
                                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = VibeMintPalette.CrispWhite),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Abrir tema")
                                    }
                                }
                            }
                        } else {
                            report.topArtists.take(10).forEach { art ->
                                RankedRowCard(
                                    rank = art.rank,
                                    title = art.name,
                                    subtitle = "${art.plays} plays · ${art.sharePct}%",
                                    imageUrl = art.coverUrl,
                                    videoId = art.sampleTrack?.videoId,
                                    accent = VibeMintPalette.BrandSpectrum[(art.rank - 1) % VibeMintPalette.BrandSpectrum.size],
                                    isCircle = true,
                                    onClick = { onOpenArtist(art.name) }
                                )
                            }
                        }
                    }

                    VibeMintChapter.YOUR_TOP_SONGS -> {
                        if (report.topSongs.isEmpty()) {
                            SparseDataCard("Sin canciones registradas aún", "Tus himnos de ${report.year} aparecerán aquí con su portada original.")
                        } else {
                            when (beat) {
                                0, 1 -> {
                                    val song = report.topSongs.getOrNull(beat) ?: report.topSongs.first()
                                    val accent = if (beat == 0) VibeMintPalette.NeonPink else VibeMintPalette.CyanGlow
                                    WrappedHeroArtwork(
                                        imageUrl = song.track.thumbnailUrl,
                                        videoId = song.track.videoId,
                                        title = song.title,
                                        subtitle = "${song.artist} · ${song.plays} reproducciones (${song.sharePct}%)",
                                        badge = if (beat == 0) "TU HIMNO #1 · SONANDO AHORA" else "CANCIÓN #2 DE ${report.year}",
                                        accent = accent,
                                        isPlaying = isPlaying,
                                        isCircle = false,
                                        onClick = { onPlayTrack(song.track, "vibeMIT 4 · Top #${song.rank}") }
                                    )
                                }
                                2 -> {
                                    val favList = report.favoriteMatchedSongs.ifEmpty { report.topSongs.drop(2).take(4) }
                                    favList.firstOrNull()?.let { lead ->
                                        WrappedHeroArtwork(
                                            imageUrl = lead.track.thumbnailUrl,
                                            videoId = lead.track.videoId,
                                            title = lead.title,
                                            subtitle = "${lead.artist} · ${lead.plays} plays",
                                            badge = if (lead.isFavorite) "FAVORITA ♥ EN ROTACIÓN" else "TOP ROTACIÓN",
                                            accent = VibeMintPalette.Magenta,
                                            isPlaying = isPlaying,
                                            isCircle = false,
                                            onClick = { onPlayTrack(lead.track, "vibeMIT 4 · Favoritas") }
                                        )
                                    }
                                    favList.drop(1).take(3).forEach { fav ->
                                        RankedRowCard(
                                            rank = fav.rank,
                                            title = fav.title,
                                            subtitle = "${fav.artist} · ${fav.plays} plays",
                                            imageUrl = fav.track.thumbnailUrl,
                                            videoId = fav.track.videoId,
                                            accent = VibeMintPalette.NeonPink,
                                            onClick = { onPlayTrack(fav.track, "vibeMIT 4 · Favoritas") }
                                        )
                                    }
                                }
                                else -> {
                                    report.topSongs.take(10).forEach { song ->
                                        RankedRowCard(
                                            rank = song.rank,
                                            title = song.title,
                                            subtitle = "${song.artist} · ${song.plays} plays" + if (song.isFavorite) " ♥" else "",
                                            imageUrl = song.track.thumbnailUrl,
                                            videoId = song.track.videoId,
                                            accent = VibeMintPalette.BrandSpectrum[(song.rank - 1) % VibeMintPalette.BrandSpectrum.size],
                                            onClick = { onPlayTrack(song.track, "vibeMIT 4 · Top Canciones") }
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
                                body = "No inventamos discos ni portadas cuando las pistas no tienen metadatos de álbum verificados."
                            )
                        } else if (beat in 0..1 && report.topAlbums.getOrNull(beat) != null) {
                            val alb = report.topAlbums[beat]
                            WrappedHeroArtwork(
                                imageUrl = alb.coverUrl,
                                videoId = alb.sampleTrack?.videoId,
                                title = alb.title,
                                subtitle = "${alb.artist} · ${alb.plays} reproducciones (${alb.sharePct}%)",
                                badge = "ÁLBUM #${alb.rank} · MÚSICA DEL DISCO",
                                accent = if (beat == 0) VibeMintPalette.ElectricBlue else VibeMintPalette.Magenta,
                                isPlaying = isPlaying,
                                isCircle = false,
                                onClick = {
                                    alb.sampleTrack?.let { onPlayTrack(it, "vibeMIT 4 · ${alb.title}") }
                                        ?: onOpenArtist(alb.artist)
                                }
                            )
                        } else {
                            report.topAlbums.take(8).forEach { alb ->
                                RankedRowCard(
                                    rank = alb.rank,
                                    title = alb.title,
                                    subtitle = "${alb.artist} · ${alb.plays} plays",
                                    imageUrl = alb.coverUrl,
                                    videoId = alb.sampleTrack?.videoId,
                                    accent = VibeMintPalette.BrandSpectrum[(alb.rank - 1) % VibeMintPalette.BrandSpectrum.size],
                                    onClick = { alb.sampleTrack?.let { onPlayTrack(it, "vibeMIT 4 · ${alb.title}") } }
                                )
                            }
                        }
                    }

                    VibeMintChapter.YOUR_MUSICAL_TASTE -> {
                        when (beat) {
                            0 -> {
                                val g1 = report.topGenres.firstOrNull()
                                if (g1 != null) {
                                    BigMetricPoster("${g1.sharePct}%", g1.name.uppercase(), VibeMintPalette.NeonPink, Modifier.fillMaxWidth())
                                    activeSoundtrack?.let { cue ->
                                        WrappedHeroArtwork(
                                            imageUrl = cue.artworkUrl,
                                            videoId = cue.track.videoId,
                                            title = cue.displayTitle,
                                            subtitle = "${cue.displayArtist} · Sonido ${g1.name}",
                                            badge = "GÉNERO DOMINANTE",
                                            accent = VibeMintPalette.VibrantPurple,
                                            isPlaying = isPlaying,
                                            isCircle = false,
                                            onClick = { onPlayTrack(cue.track, "vibeMIT 4 · ${g1.name}") }
                                        )
                                    }
                                } else {
                                    SparseDataCard("Preferencias y géneros", report.declaredFavoritesSummary)
                                }
                            }
                            1 -> {
                                if (report.topGenres.isNotEmpty()) {
                                    VibeAnimatedDonutChart(
                                        items = report.topGenres.map { LabelPercent(it.name, it.sharePct, it.colorIndex) },
                                        centerValue = "${report.topGenres.size}",
                                        centerSubtitle = "Géneros"
                                    )
                                }
                                GlassInfoCard("Preferencias declaradas", report.declaredFavoritesSummary)
                            }
                            else -> {
                                if (report.topGenres.isNotEmpty()) {
                                    VibeAnimatedDonutChart(
                                        items = report.topGenres.map { LabelPercent(it.name, it.sharePct, it.colorIndex) },
                                        centerValue = "${report.uniqueSongs}",
                                        centerSubtitle = "Temas"
                                    )
                                }
                                activeSoundtrack?.let { cue ->
                                    RankedRowCard(
                                        rank = beat + 1,
                                        title = cue.displayTitle,
                                        subtitle = "${cue.roleLabel} · ${cue.displayArtist}",
                                        imageUrl = cue.artworkUrl,
                                        videoId = cue.track.videoId,
                                        accent = VibeMintPalette.CyanGlow,
                                        onClick = { onPlayTrack(cue.track, "vibeMIT 4 · Gusto") }
                                    )
                                }
                            }
                        }
                    }

                    VibeMintChapter.YOUR_MUSIC_THROUGH_THE_MONTHS -> {
                        VibeMonthlyBarChart(months = report.monthlyBreakdown)
                        val activeMonths = report.monthlyBreakdown.filter { it.hasRecords }
                        when (beat) {
                            0, 1 -> {
                                val peak = activeMonths.maxByOrNull { it.plays }
                                if (peak != null) {
                                    BigMetricPoster("${peak.plays} PLAYS", "Pico anual en ${peak.fullLabel}", VibeMintPalette.NeonPink, Modifier.fillMaxWidth())
                                    peak.sampleTrack?.let { tr ->
                                        RankedRowCard(
                                            rank = 1,
                                            title = peak.topSong ?: tr.title,
                                            subtitle = "${peak.topArtist ?: tr.channelTitle} · Banda sonora de ${peak.fullLabel}",
                                            imageUrl = tr.thumbnailUrl,
                                            videoId = tr.videoId,
                                            accent = VibeMintPalette.CyanGlow,
                                            onClick = { onPlayTrack(tr, "vibeMIT 4 · ${peak.fullLabel}") }
                                        )
                                    }
                                } else {
                                    GlassInfoCard("Evolución mensual", report.evolutionNarrative)
                                }
                            }
                            2 -> {
                                GlassInfoCard("Evolución y cambios de hábito", "${report.evolutionNarrative}\n${report.habitChangeSummary}")
                            }
                            else -> {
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
                                                    .background(Color.Black.copy(alpha = 0.36f))
                                                    .border(0.8.dp, VibeMintPalette.NeonPink.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                            ) {
                                                Text("${m.shortLabel}: ${m.plays} plays", color = VibeMintPalette.NeonPink, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                                m.topArtist?.let { Text(it, color = VibeMintPalette.CrispWhite, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                            }
                                        }
                                    }
                                }
                                GlassInfoCard("Cobertura del calendario", report.dataAvailability.unrecordedMonthsLabel)
                            }
                        }
                    }

                    VibeMintChapter.YOUR_DISCOVERIES -> {
                        when (beat) {
                            0 -> {
                                val fs = report.firstSongOfYear
                                if (fs != null) {
                                    WrappedHeroArtwork(
                                        imageUrl = fs.track.thumbnailUrl,
                                        videoId = fs.track.videoId,
                                        title = fs.title,
                                        subtitle = "${fs.artist} · Primera canción de ${report.year}",
                                        badge = "TU PRIMER TEMA · SONANDO",
                                        accent = VibeMintPalette.CyanGlow,
                                        isPlaying = isPlaying,
                                        isCircle = false,
                                        onClick = { onPlayTrack(fs.track, "vibeMIT 4 · Primer tema") }
                                    )
                                } else {
                                    SparseDataCard("Primer tema de ${report.year}", "Reproduce música en VIBEATS para registrar tu primer tema del año.")
                                }
                            }
                            1 -> {
                                val d1 = report.discoveredArtists.firstOrNull()
                                if (d1 != null) {
                                    WrappedHeroArtwork(
                                        imageUrl = d1.coverUrl,
                                        videoId = d1.sampleTrack?.videoId,
                                        title = d1.name,
                                        subtitle = "${d1.plays} plays desde que lo descubriste",
                                        badge = "NUEVO ARTISTA EXPLORADO",
                                        accent = VibeMintPalette.VibrantPurple,
                                        isPlaying = isPlaying,
                                        isCircle = true,
                                        onClick = { onOpenArtist(d1.name) }
                                    )
                                }
                                report.discoveredArtists.drop(1).take(3).forEach { art ->
                                    RankedRowCard(
                                        rank = art.rank,
                                        title = art.name,
                                        subtitle = "${art.plays} plays",
                                        imageUrl = art.coverUrl,
                                        videoId = art.sampleTrack?.videoId,
                                        accent = VibeMintPalette.Magenta,
                                        isCircle = true,
                                        onClick = { onOpenArtist(art.name) }
                                    )
                                }
                            }
                            else -> {
                                report.newSongsSample.take(4).forEach { song ->
                                    RankedRowCard(
                                        rank = song.rank,
                                        title = song.title,
                                        subtitle = "${song.artist} · ${song.plays} plays",
                                        imageUrl = song.track.thumbnailUrl,
                                        videoId = song.track.videoId,
                                        accent = VibeMintPalette.CyanGlow,
                                        onClick = { onPlayTrack(song.track, "vibeMIT 4 · Descubrimiento") }
                                    )
                                }
                                if (report.discoveredGenres.isNotEmpty()) {
                                    GlassInfoCard("Nuevos géneros explorados", report.discoveredGenres.joinToString(" · "))
                                }
                            }
                        }
                    }

                    VibeMintChapter.ADVANCED_MUSIC_STATISTICS -> {
                        when (beat) {
                            0 -> VibeRadarChart(metrics = report.radarProfile)
                            1 -> {
                                VibeHourlyPulseChart(hourBuckets = report.hourBuckets)
                                if (report.dayPartDistribution.isNotEmpty()) {
                                    VibeAnimatedDonutChart(
                                        items = report.dayPartDistribution,
                                        centerValue = report.peakDayPart ?: "Activo",
                                        centerSubtitle = "Franja top"
                                    )
                                }
                            }
                            2 -> report.comparativeMetrics.take(2).forEach { VibeComparativeBalanceBar(it) }
                            3 -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    BigMetricPoster("${report.peakDayPlays}", report.peakDayLabel ?: "Día récord", VibeMintPalette.NeonPink, Modifier.weight(1f))
                                    BigMetricPoster("${report.longestStreakDays} d", "Racha máxima", VibeMintPalette.CyanGlow, Modifier.weight(1f))
                                }
                                GlassInfoCard("Cambio de hábitos", report.habitChangeSummary)
                            }
                            else -> report.comparativeMetrics.drop(2).forEach { VibeComparativeBalanceBar(it) }
                        }
                    }

                    VibeMintChapter.YOUR_MUSIC_IDENTITY -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            VibeMintPalette.ElectricBlue.copy(alpha = 0.34f),
                                            VibeMintPalette.IntenseViolet.copy(alpha = 0.38f),
                                            VibeMintPalette.NeonPink.copy(alpha = 0.30f)
                                        )
                                    )
                                )
                                .border(1.2.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                                .padding(18.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = VibeMintPalette.CyanGlow, modifier = Modifier.size(30.dp))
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
                                            .background(Color.Black.copy(alpha = 0.30f))
                                            .border(0.7.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                        if (beat >= 2) {
                            GlassInfoCard("Transparencia y datos confirmados", report.dataIntegrityNotice)
                        }
                    }

                    VibeMintChapter.THE_FINAL_RECAP -> {
                        if (beat == 1) {
                            val mosaic = remember(report) { collectDistinctArtworks(report) }
                            WrappedArtworkMosaic(
                                items = mosaic,
                                caption = "Tus portadas y artistas que definieron ${report.year}",
                                isPlaying = isPlaying
                            )
                        }
                        report.highlightMoments.take(if (beat == 1) 2 else 4).forEach { moment ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.Black.copy(alpha = 0.38f))
                                    .border(0.9.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(16.dp))
                                    .clickable {
                                        moment.sampleTrack?.let { onPlayTrack(it, "vibeMIT 4 · ${moment.title}") }
                                            ?: moment.artistToOpen?.let(onOpenArtist)
                                    }
                                    .padding(12.dp)
                            ) {
                                moment.sampleTrack?.let { tr ->
                                    RemoteCoverImage(
                                        url = tr.thumbnailUrl,
                                        highResVideoId = tr.videoId,
                                        size = 46.dp,
                                        radius = 10.dp,
                                        contentDescription = moment.title
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${moment.chapterTitle} · ${moment.badge}", color = VibeMintPalette.CyanGlow, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(moment.title, color = VibeMintPalette.CrispWhite, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(moment.detail, color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
private fun WrappedLogoHeroCard(year: Int, isPlaying: Boolean) {
    val inf = rememberInfiniteTransition(label = "logoFloat")
    val scale by inf.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "logoScale"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.Black.copy(alpha = 0.30f))
            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
            .padding(18.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.vibeats_marca_v2),
            contentDescription = "Logotipo oficial VIBEATS",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth(0.72f)
                .height(82.dp)
                .graphicsLayer {
                    val s = if (isPlaying) scale else 1f
                    scaleX = s
                    scaleY = s
                }
        )
        Text(
            text = "YEAR IN MUSIC · $year",
            color = VibeMintPalette.CyanGlow,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 1.8.sp)
        )
        Text(
            text = "Pura música real · Cero voces",
            color = VibeMintPalette.CrispWhite,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
private fun WrappedHeroArtwork(
    imageUrl: String?,
    videoId: String?,
    title: String,
    subtitle: String,
    badge: String,
    accent: Color,
    isPlaying: Boolean,
    isCircle: Boolean,
    onClick: () -> Unit
) {
    val inf = rememberInfiniteTransition(label = "heroArtMotion")
    val pulse by inf.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(tween(1550, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "artPulse"
    )
    val tilt by inf.animateFloat(
        initialValue = -1.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "artTilt"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.Black.copy(alpha = 0.34f))
            .border(1.1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VibeLiveEqBars(isPlaying = isPlaying, accent = accent)
            Text(
                text = badge,
                color = accent,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        val shape = if (isCircle) CircleShape else RoundedCornerShape(22.dp)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(182.dp)
                .graphicsLayer {
                    if (isPlaying) {
                        scaleX = pulse
                        scaleY = pulse
                        rotationZ = if (isCircle) 0f else tilt
                    }
                }
                .shadow(20.dp, shape, ambientColor = accent, spotColor = accent)
                .clip(shape)
                .background(accent.copy(alpha = 0.28f))
                .border(2.5.dp, Color.White.copy(alpha = 0.72f), shape)
        ) {
            if (!imageUrl.isNullOrBlank() || !videoId.isNullOrBlank()) {
                RemoteCoverImage(
                    url = imageUrl,
                    highResVideoId = videoId,
                    size = 182.dp,
                    radius = if (isCircle) 91.dp else 22.dp,
                    contentDescription = title
                )
            } else {
                Icon(Icons.Rounded.Album, null, tint = VibeMintPalette.CrispWhite, modifier = Modifier.size(68.dp))
            }
        }

        Text(
            text = title,
            color = VibeMintPalette.CrispWhite,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            color = VibeMintPalette.MutedIce,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun WrappedArtworkMosaic(
    items: List<Pair<String?, String?>>,
    caption: String,
    isPlaying: Boolean
) {
    val inf = rememberInfiniteTransition(label = "mosaicAnim")
    val sway by inf.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "mosaicSway"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.Black.copy(alpha = 0.34f))
            .border(0.9.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(22.dp))
            .padding(16.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.take(3).forEachIndexed { idx, (url, vid) ->
                val rot = when (idx) {
                    0 -> -4f + if (isPlaying) sway else 0f
                    2 -> 4f - if (isPlaying) sway else 0f
                    else -> 0f
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(if (idx == 1) 104.dp else 86.dp)
                        .graphicsLayer { rotationZ = rot }
                        .clip(RoundedCornerShape(16.dp))
                        .background(VibeMintPalette.BrandSpectrum[idx % VibeMintPalette.BrandSpectrum.size].copy(alpha = 0.32f))
                        .border(1.4.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                ) {
                    if (!url.isNullOrBlank() || !vid.isNullOrBlank()) {
                        RemoteCoverImage(
                            url = url,
                            highResVideoId = vid,
                            size = if (idx == 1) 104.dp else 86.dp,
                            radius = 16.dp,
                            contentDescription = "Portada destacada"
                        )
                    } else {
                        Icon(Icons.Rounded.MusicNote, null, tint = VibeMintPalette.CrispWhite, modifier = Modifier.size(34.dp))
                    }
                }
            }
        }
        Text(
            text = caption,
            color = VibeMintPalette.CrispWhite,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun KineticHeroNumberPoster(
    targetNumber: Int,
    unitLabel: String,
    subLabel: String,
    accent: Color
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(targetNumber) {
        anim.snapTo(0f)
        anim.animateTo(targetNumber.toFloat(), tween(950, easing = FastOutSlowInEasing))
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.Black.copy(alpha = 0.34f))
            .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
            .padding(vertical = 18.dp, horizontal = 14.dp)
    ) {
        Text(
            text = "${anim.value.toInt()}",
            color = accent,
            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Black)
        )
        Text(
            text = unitLabel,
            color = VibeMintPalette.CrispWhite,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp),
            textAlign = TextAlign.Center
        )
        Text(
            text = subLabel,
            color = VibeMintPalette.MutedIce,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun BigMetricPoster(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.Black.copy(alpha = 0.36f))
            .border(0.9.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Text(value, color = accent, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, color = VibeMintPalette.CrispWhite, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun RankedRowCard(
    rank: Int,
    title: String,
    subtitle: String,
    imageUrl: String?,
    videoId: String? = null,
    accent: Color,
    isCircle: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.36f))
            .border(0.8.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Text(
            text = "#$rank",
            color = accent,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            modifier = Modifier.width(30.dp)
        )
        if (!imageUrl.isNullOrBlank() || !videoId.isNullOrBlank()) {
            RemoteCoverImage(
                url = imageUrl,
                highResVideoId = videoId,
                size = 44.dp,
                radius = if (isCircle) 22.dp else 10.dp,
                contentDescription = title
            )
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
            .background(Color.Black.copy(alpha = 0.38f))
            .border(0.9.dp, VibeMintPalette.CyanGlow.copy(alpha = 0.50f), RoundedCornerShape(18.dp))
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
            .background(Color.Black.copy(alpha = 0.36f))
            .border(0.8.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Text(title, color = VibeMintPalette.CyanGlow, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
        Text(body, color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.bodySmall)
    }
}

private fun collectDistinctArtworks(report: VibeMintAnnualReport): List<Pair<String?, String?>> = buildList {
    report.topSongs.forEach { add(it.track.thumbnailUrl to it.track.videoId) }
    report.topArtists.forEach { add(it.coverUrl to it.sampleTrack?.videoId) }
    report.topAlbums.forEach { add(it.coverUrl to it.sampleTrack?.videoId) }
    report.newSongsSample.forEach { add(it.track.thumbnailUrl to it.track.videoId) }
}.filter { !it.first.isNullOrBlank() || !it.second.isNullOrBlank() }.distinctBy { it.second ?: it.first }
