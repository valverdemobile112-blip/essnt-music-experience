package com.example.vibemint

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.ReplayPlay
import com.example.data.ReplayStats
import com.example.data.VibeMintCalendar
import com.example.data.YouTubeTrack
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object VibeMintEngine {

    private val MonthFullNames = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    )

    private val jsonFormat = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    /**
     * Builds the complete vibeMIT 4 Annual Music Recap exclusively from real VIBEATS data.
     * Never fabricates plays, timestamps, albums, or metrics when records are unavailable.
     */
    fun buildAnnualRecap(
        replayPlays: List<ReplayPlay>,
        likedVideos: List<YouTubeTrack> = emptyList(),
        favoriteGenres: List<String> = emptyList(),
        favoriteArtists: List<String> = emptyList(),
        resolvedAlbums: Map<String, Pair<String, String?>> = emptyMap(),
        artistAvatars: Map<String, String> = emptyMap(),
        targetYear: Int? = null,
        nowMs: Long = System.currentTimeMillis()
    ): VibeMintAnnualReport {
        val year = targetYear ?: VibeMintCalendar.currentState(nowMs).year
        val baseSummary = ReplayStats.summarize(replayPlays, year)
        val yearPlays = replayPlays.filter { ReplayStats.entryYear(it) == year && it.count > 0 }
        val priorYearPlays = replayPlays.filter { ReplayStats.entryYear(it) < year && it.count > 0 }
        val likedVideoIds = likedVideos.map { it.videoId }.toHashSet()

        val totalPlays = baseSummary.total
        val totalMinutes = baseSummary.estimatedMinutes
        val completionRatePct = if (totalPlays > 0) {
            ((baseSummary.completedPlays.toFloat() / totalPlays) * 100f).roundToInt().coerceIn(0, 100)
        } else 0

        val topArtists = baseSummary.top10Artists.mapIndexed { idx, rank ->
            val key = rank.name.lowercase(Locale.ROOT)
            ArtistStatEntry(
                rank = idx + 1,
                name = rank.name,
                plays = rank.count,
                sharePct = rank.sharePercent,
                trackedMinutes = (rank.listeningSeconds / 60L).toInt(),
                coverUrl = artistAvatars[key] ?: rank.track.thumbnailUrl,
                sampleTrack = rank.track
            )
        }

        val topSongs = baseSummary.top10Songs.mapIndexed { idx, rank ->
            SongStatEntry(
                rank = idx + 1,
                title = rank.name,
                artist = rank.subtitle,
                plays = rank.count,
                sharePct = rank.sharePercent,
                trackedMinutes = (rank.listeningSeconds / 60L).toInt(),
                isFavorite = rank.track.videoId in likedVideoIds,
                track = rank.track
            )
        }

        // Cross-reference favorite/liked songs played in target year
        val favoriteMatchedSongs = yearPlays
            .filter { it.track.videoId in likedVideoIds }
            .sortedByDescending { it.count }
            .take(8)
            .mapIndexed { idx, play ->
                val cleanTitle = ReplayStats.cleanSongTitle(play.track.title, play.track.channelTitle)
                val artist = ReplayStats.primaryArtistName(play.track.title, play.track.channelTitle)
                val share = ((play.count.toFloat() / totalPlays.coerceAtLeast(1)) * 100f).roundToInt().coerceIn(0, 100)
                SongStatEntry(
                    rank = idx + 1,
                    title = cleanTitle,
                    artist = artist,
                    plays = play.count,
                    sharePct = share,
                    trackedMinutes = (play.totalListeningSec / 60L).toInt(),
                    isFavorite = true,
                    track = play.track
                )
            }

        // Real albums combining embedded albumName + MusicMetadataApi verified resolution (never invented)
        val albumGroups = linkedMapOf<String, MutableList<Pair<ReplayPlay, String?>>>()
        yearPlays.forEach { play ->
            val resolved = resolvedAlbums[play.track.videoId]
            val verifiedAlbum = play.albumName?.trim()?.takeIf { it.isNotEmpty() }
                ?: resolved?.first?.trim()?.takeIf { it.isNotEmpty() }
                ?: return@forEach
            albumGroups.getOrPut(verifiedAlbum.lowercase(Locale.ROOT)) { mutableListOf() }
                .add(play to resolved?.second)
        }
        val topAlbums = albumGroups.values.mapNotNull { group ->
            val lead = group.maxByOrNull { it.first.count } ?: return@mapNotNull null
            val resolved = resolvedAlbums[lead.first.track.videoId]
            val albumTitle = lead.first.albumName?.trim()?.takeIf { it.isNotEmpty() }
                ?: resolved?.first?.trim()?.takeIf { it.isNotEmpty() }
                ?: return@mapNotNull null
            val playsSum = group.sumOf { it.first.count }
            val share = ((playsSum.toFloat() / totalPlays.coerceAtLeast(1)) * 100f).roundToInt().coerceIn(0, 100)
            AlbumStatEntry(
                rank = 0,
                title = albumTitle,
                artist = ReplayStats.primaryArtistName(lead.first.track.title, lead.first.track.channelTitle),
                plays = playsSum,
                sharePct = share,
                coverUrl = lead.second ?: lead.first.track.thumbnailUrl,
                sampleTrack = lead.first.track
            )
        }.sortedWith(compareByDescending<AlbumStatEntry> { it.plays }.thenBy { it.title })
            .take(10)
            .mapIndexed { idx, entry -> entry.copy(rank = idx + 1) }

        val topGenres = baseSummary.genres.mapIndexed { idx, rank ->
            GenreShareEntry(
                name = rank.name,
                plays = rank.count,
                sharePct = rank.sharePercent,
                colorIndex = idx % VibeMintPalette.BrandSpectrum.size,
                sampleTrack = rank.track
            )
        }

        // Map top real track recorded in each month for synchronized monthly soundtrack
        val monthTopTrack = HashMap<Int, Pair<Int, YouTubeTrack>>()
        val cal = Calendar.getInstance()
        yearPlays.forEach { play ->
            val timestamps = play.playTimestamps.takeIf { it.isNotEmpty() }
                ?: listOfNotNull(play.lastAt.takeIf { it > 0L }, play.firstAt.takeIf { it > 0L })
            timestamps.forEach { ts ->
                cal.timeInMillis = ts
                if (cal.get(Calendar.YEAR) == year) {
                    val mIdx = cal.get(Calendar.MONTH)
                    val curBest = monthTopTrack[mIdx]
                    if (curBest == null || play.count > curBest.first) {
                        monthTopTrack[mIdx] = play.count to play.track
                    }
                }
            }
        }

        val monthlyBreakdown = baseSummary.monthlyStats.map { ms ->
            MonthlyRecapEntry(
                monthIndex = ms.monthIndex,
                shortLabel = ms.label,
                fullLabel = MonthFullNames.getOrElse(ms.monthIndex) { ms.label },
                plays = ms.plays,
                minutes = ms.minutes,
                topArtist = ms.topArtist,
                topSong = ms.topSong,
                topGenre = ms.topGenre,
                hasRecords = ms.plays > 0,
                sampleTrack = monthTopTrack[ms.monthIndex]?.second
            )
        }

        val discoveredArtists = baseSummary.newlyDiscoveredArtists.mapIndexed { idx, rank ->
            val key = rank.name.lowercase(Locale.ROOT)
            ArtistStatEntry(
                rank = idx + 1,
                name = rank.name,
                plays = rank.count,
                sharePct = rank.sharePercent,
                trackedMinutes = (rank.listeningSeconds / 60L).toInt(),
                coverUrl = artistAvatars[key] ?: rank.track.thumbnailUrl,
                sampleTrack = rank.track
            )
        }

        // New songs discovered in target year (not seen in priorYearPlays)
        val priorVideoIds = priorYearPlays.map { it.track.videoId }.toHashSet()
        val newSongsSample = yearPlays
            .filter { it.track.videoId !in priorVideoIds }
            .sortedWith(compareByDescending<ReplayPlay> { it.firstAt.takeIf { ts -> ts > 0L } ?: it.lastAt }.thenByDescending { it.count })
            .take(8)
            .mapIndexed { idx, play ->
                SongStatEntry(
                    rank = idx + 1,
                    title = ReplayStats.cleanSongTitle(play.track.title, play.track.channelTitle),
                    artist = ReplayStats.primaryArtistName(play.track.title, play.track.channelTitle),
                    plays = play.count,
                    sharePct = ((play.count.toFloat() / totalPlays.coerceAtLeast(1)) * 100f).roundToInt().coerceIn(0, 100),
                    trackedMinutes = (play.totalListeningSec / 60L).toInt(),
                    isFavorite = play.track.videoId in likedVideoIds,
                    track = play.track
                )
            }

        // Genres present in target year but absent in prior-year plays
        val priorGenres = priorYearPlays.mapNotNull { ReplayStats.singleGenreName(it.genreId)?.lowercase(Locale.ROOT) }.toHashSet()
        val discoveredGenres = yearPlays
            .mapNotNull { ReplayStats.singleGenreName(it.genreId) }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .filter { it.lowercase(Locale.ROOT) !in priorGenres }
            .take(6)

        val firstSong = baseSummary.firstSong?.let { fs ->
            SongStatEntry(
                rank = 1,
                title = fs.name,
                artist = fs.subtitle,
                plays = fs.count,
                sharePct = fs.sharePercent,
                trackedMinutes = (fs.listeningSeconds / 60L).toInt(),
                isFavorite = fs.track.videoId in likedVideoIds,
                track = fs.track
            )
        }

        val totalDayPartEvents = baseSummary.dayPartCounts.values.sum().coerceAtLeast(1)
        val dayPartDistribution = if (baseSummary.dayPartCounts.values.sum() > 0) {
            baseSummary.dayPartCounts.entries.mapIndexed { idx, (label, cnt) ->
                LabelPercent(
                    label = label,
                    percent = ((cnt.toFloat() / totalDayPartEvents) * 100f).roundToInt().coerceIn(0, 100),
                    colorIndex = idx % VibeMintPalette.BrandSpectrum.size
                )
            }
        } else {
            emptyList()
        }

        val comparativeMetrics = buildComparativeMetrics(
            totalPlays = totalPlays,
            uniqueSongs = baseSummary.unique,
            topArtists = topArtists,
            monthlyBreakdown = monthlyBreakdown,
            hourBuckets = baseSummary.hourBuckets
        )

        val radarProfile = buildRadarProfile(
            totalPlays = totalPlays,
            uniqueSongs = baseSummary.unique,
            uniqueArtists = baseSummary.records?.uniqueArtistsCount ?: topArtists.size,
            completionRatePct = completionRatePct,
            activeDays = baseSummary.activeDays,
            recordedMonths = monthlyBreakdown.count { it.hasRecords },
            genreCount = topGenres.size
        )

        val unrecordedMonths = monthlyBreakdown.filter { !it.hasRecords }.map { it.shortLabel }
        val recordedMonthsCount = 12 - unrecordedMonths.size
        val unrecordedLabel = when {
            unrecordedMonths.isEmpty() -> "Actividad registrada en los 12 meses de $year."
            recordedMonthsCount == 0 -> "Sin marcas de tiempo mensuales registradas en este dispositivo durante $year."
            else -> "Meses sin registros en VIBEATS: ${unrecordedMonths.joinToString(", ")} (no implica ausencia de escucha musical)."
        }

        val dataAvailability = DataAvailabilityStatus(
            hasYearPlays = totalPlays > 0,
            hasDetailedTimestamps = baseSummary.hasDetailedTimestamps,
            hasTrackedDurationSec = baseSummary.usesTrackedDuration,
            hasVerifiedAlbums = topAlbums.isNotEmpty(),
            hasGenreTags = topGenres.isNotEmpty(),
            hasPriorYearBaseline = priorYearPlays.isNotEmpty(),
            hasLikedSongs = likedVideos.isNotEmpty(),
            recordedMonthsCount = recordedMonthsCount,
            unrecordedMonthsLabel = unrecordedLabel
        )

        val habitChangeSummary = buildHabitChangeSummary(monthlyBreakdown, baseSummary.dayPartCounts, baseSummary.records?.longestStreakDays ?: 0)
        val evolutionNarrative = baseSummary.evolution?.summary
            ?: if (recordedMonthsCount == 1) {
                val activeMonth = monthlyBreakdown.firstOrNull { it.hasRecords }
                "Tus registros confirmados de $year se concentran en ${activeMonth?.fullLabel ?: "un período"} con ${activeMonth?.plays ?: totalPlays} reproducciones."
            } else {
                "Aún no hay suficientes meses distintos con marcas de tiempo para comparar períodos de $year."
            }

        val declaredFavsSummary = buildString {
            val parts = mutableListOf<String>()
            if (favoriteGenres.isNotEmpty()) parts.add("Géneros declarados: ${favoriteGenres.take(4).joinToString(", ")}")
            if (favoriteArtists.isNotEmpty()) parts.add("Artistas seguidos: ${favoriteArtists.take(4).joinToString(", ")}")
            if (likedVideos.isNotEmpty()) parts.add("${likedVideos.size} canciones con Me Gusta")
            if (parts.isEmpty()) append("Sin preferencias declaradas aparte del historial real.")
            else append(parts.joinToString(" · "))
        }

        val highlightMoments = buildHighlights(
            year = year,
            totalPlays = totalPlays,
            totalMinutes = totalMinutes,
            topArtists = topArtists,
            topSongs = topSongs,
            topAlbums = topAlbums,
            topGenres = topGenres,
            peakMonthLabel = baseSummary.records?.peakMonthLabel,
            peakMonthPlays = baseSummary.records?.peakMonthPlays ?: 0,
            peakDayLabel = baseSummary.records?.peakDayLabel,
            peakDayPlays = baseSummary.records?.peakDayPlays ?: 0,
            firstSong = firstSong
        )

        val dataIntegrityNotice = buildString {
            append("Resumen visual y sonoro construido 100 % con datos reales guardados en VIBEATS para $year. ")
            if (!dataAvailability.hasYearPlays) {
                append("Todavía no hay reproducciones de $year en este dispositivo; los contadores muestran 0 sin simular actividad. ")
            } else {
                if (!dataAvailability.hasTrackedDurationSec) {
                    append("Los minutos se estiman a partir de tus $totalPlays reproducciones al no haber segundos acumulados suficientes. ")
                }
                if (!dataAvailability.hasPriorYearBaseline) {
                    append("Sin historial previo a $year en el dispositivo, los artistas de este año figuran como nuevos hallazgos. ")
                }
            }
            append(unrecordedLabel)
        }

        val dateId = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(nowMs))
        return VibeMintAnnualReport(
            id = "vm4_${year}_$dateId",
            year = year,
            generatedAtMs = nowMs,
            totalPlays = totalPlays,
            uniqueSongs = baseSummary.unique,
            uniqueArtists = baseSummary.records?.uniqueArtistsCount ?: topArtists.size,
            completedPlays = baseSummary.completedPlays,
            completionRatePct = completionRatePct,
            totalPlaybackMinutes = totalMinutes,
            usesMeasuredSeconds = baseSummary.usesTrackedDuration,
            activeDays = baseSummary.activeDays,
            longestStreakDays = baseSummary.records?.longestStreakDays ?: 0,
            topArtists = topArtists,
            topSongs = topSongs,
            favoriteMatchedSongs = favoriteMatchedSongs,
            topAlbums = topAlbums,
            topGenres = topGenres,
            monthlyBreakdown = monthlyBreakdown,
            discoveredArtists = discoveredArtists,
            newSongsSample = newSongsSample,
            discoveredGenres = discoveredGenres,
            firstSongOfYear = firstSong,
            peakMonthLabel = baseSummary.records?.peakMonthLabel,
            peakMonthPlays = baseSummary.records?.peakMonthPlays ?: 0,
            peakDayLabel = baseSummary.records?.peakDayLabel,
            peakDayPlays = baseSummary.records?.peakDayPlays ?: 0,
            peakDayPart = baseSummary.peakDayPart,
            hourBuckets = baseSummary.hourBuckets,
            dayPartDistribution = dayPartDistribution,
            comparativeMetrics = comparativeMetrics,
            radarProfile = radarProfile,
            evolutionNarrative = evolutionNarrative,
            habitChangeSummary = habitChangeSummary,
            identityArchetype = baseSummary.personality.archetype,
            identityHeadline = baseSummary.personality.headline,
            identityDescription = baseSummary.personality.description,
            identityTraits = baseSummary.personality.traits,
            declaredFavoritesSummary = declaredFavsSummary,
            dataAvailability = dataAvailability,
            highlightMoments = highlightMoments,
            dataIntegrityNotice = dataIntegrityNotice
        )
    }

    /**
     * Pure graphic stage titles per chapter beat (Spotify Wrapped visual style).
     * Strictly visual headings — NEVER spoken or fed to any TTS/AI voice.
     */
    fun buildChapterVisualCues(chapter: VibeMintChapter, report: VibeMintAnnualReport): List<StageVisualCue> {
        val noPlays = report.totalPlays == 0
        return when (chapter) {
            VibeMintChapter.INTRODUCTION -> listOf(
                StageVisualCue(0.00f, "VIBEMIT 4 · ${report.year}", "Tu banda sonora real en 20 minutos."),
                StageVisualCue(0.34f, "TU COLECCIÓN EN VIVO", if (noPlays) "Listo para estrenar tus portadas reales." else "${report.uniqueSongs} canciones y ${report.uniqueArtists} artistas te acompañaron."),
                StageVisualCue(0.67f, "DESPEGUE AUTOMÁTICO", if (noPlays) "Escucha música en VIBEATS para llenar cada escena." else "${report.totalPlays} momentos musicales listos para sonar.")
            )
            VibeMintChapter.YOUR_YEAR_IN_MUSIC -> listOf(
                StageVisualCue(0.00f, "TIEMPO EN VIBEATS", if (noPlays) "0 minutos registrados aún en ${report.year}." else "${report.totalPlaybackMinutes} ${if (report.usesMeasuredSeconds) "minutos reales" else "minutos estimados"}."),
                StageVisualCue(0.34f, "VOLUMEN REAL", if (noPlays) "Historial en cero sin datos simulados." else "${report.totalPlays} plays · ${report.uniqueSongs} temas únicos."),
                StageVisualCue(0.67f, "CONSTANCIA DIARIA", if (noPlays) "Tu actividad diaria aparecerá aquí." else "${report.activeDays} días activos · ${report.completionRatePct}% completas.")
            )
            VibeMintChapter.YOUR_TOP_ARTISTS -> {
                val a1 = report.topArtists.getOrNull(0)
                val a2 = report.topArtists.getOrNull(1)
                val a3 = report.topArtists.getOrNull(2)
                listOf(
                    StageVisualCue(0.00f, "ARTISTA #1 DE ${report.year}", a1?.let { "${it.name} · ${it.plays} plays (${it.sharePct}%)" } ?: "Sin artistas aún en ${report.year}"),
                    StageVisualCue(0.25f, "ARTISTA #2 EN ESCENA", a2?.let { "${it.name} · ${it.plays} reproducciones" } ?: "Tu segundo artista favorito aparecerá aquí"),
                    StageVisualCue(0.50f, "ARTISTA #3 DEL PODIO", a3?.let { "${it.name} · ${it.plays} reproducciones" } ?: "Sigue sumando escuchas reales"),
                    StageVisualCue(0.75f, "TOP ${report.topArtists.size.coerceAtLeast(1)} ARTISTAS", "Las voces que definieron tu ${report.year}.")
                )
            }
            VibeMintChapter.YOUR_TOP_SONGS -> {
                val s1 = report.topSongs.getOrNull(0)
                val s2 = report.topSongs.getOrNull(1)
                listOf(
                    StageVisualCue(0.00f, "HIMNO #1 DE ${report.year}", s1?.let { "${it.title} — ${it.artist}" } ?: "Sin himno #1 todavía"),
                    StageVisualCue(0.25f, "SUBCAMPEÓN DEL AÑO", s2?.let { "#2 ${it.title} · ${it.plays} plays" } ?: "Tu ranking de canciones reales"),
                    StageVisualCue(0.50f, "FAVORITAS EN ROTACIÓN", if (report.favoriteMatchedSongs.isNotEmpty()) "${report.favoriteMatchedSongs.size} temas con Me Gusta sonando en tu año" else "Tus temas mejor posicionados en VIBEATS"),
                    StageVisualCue(0.75f, "TOP ${report.topSongs.size.coerceAtLeast(1)} CANCIONES", "Ranking completo de tus temas más repetidos.")
                )
            }
            VibeMintChapter.YOUR_ALBUMS -> {
                val alb1 = report.topAlbums.getOrNull(0)
                val alb2 = report.topAlbums.getOrNull(1)
                listOf(
                    StageVisualCue(0.00f, "ÁLBUM #1 VERIFICADO", alb1?.let { "${it.title} · ${it.artist}" } ?: "Sin álbumes verificados aún"),
                    StageVisualCue(0.34f, "ÁLBUM #2 DESTACADO", alb2?.let { "${it.title} · ${it.plays} plays" } ?: "Portadas verificadas sin obras inventadas"),
                    StageVisualCue(0.67f, "COLECCIÓN DE DISCOS", "${report.topAlbums.size} álbumes confirmados en ${report.year}.")
                )
            }
            VibeMintChapter.YOUR_MUSICAL_TASTE -> {
                val g1 = report.topGenres.getOrNull(0)
                val g2 = report.topGenres.getOrNull(1)
                listOf(
                    StageVisualCue(0.00f, "GÉNERO #1", g1?.let { "${it.name} · ${it.sharePct}% de tu año" } ?: "Sin etiquetas de género en ${report.year}"),
                    StageVisualCue(0.25f, "MAPA DE GÉNEROS", g2?.let { "${it.name} y ${report.topGenres.size} estilos en rotación" } ?: report.declaredFavoritesSummary),
                    StageVisualCue(0.50f, "GUSTO VS HISTORIAL", report.declaredFavoritesSummary),
                    StageVisualCue(0.75f, "PALETA SONORA", "Variedad de ${report.uniqueSongs} temas en ${report.totalPlays} plays.")
                )
            }
            VibeMintChapter.YOUR_MUSIC_THROUGH_THE_MONTHS -> listOf(
                StageVisualCue(0.00f, "RITMO MENSUAL", report.evolutionNarrative),
                StageVisualCue(0.25f, "MES RÉCORD", report.peakMonthLabel?.let { "$it lideró con ${report.peakMonthPlays} reproducciones" } ?: "Esperando más registros mensuales"),
                StageVisualCue(0.50f, "CAMBIOS DE HÁBITO", report.habitChangeSummary),
                StageVisualCue(0.75f, "CALENDARIO CONFIRMADO", report.dataAvailability.unrecordedMonthsLabel)
            )
            VibeMintChapter.YOUR_DISCOVERIES -> listOf(
                StageVisualCue(0.00f, "PRIMER TEMA DE ${report.year}", report.firstSongOfYear?.let { "${it.title} · ${it.artist}" } ?: "Sin primer registro cronológico aún"),
                StageVisualCue(0.34f, "NUEVOS ARTISTAS", report.discoveredArtists.firstOrNull()?.let { "${report.discoveredArtists.size} descubrimientos · ${it.name}" } ?: "Nuevos artistas aparecerán aquí"),
                StageVisualCue(0.67f, "NUEVAS CANCIONES Y GÉNEROS", if (report.newSongsSample.isNotEmpty()) "${report.newSongsSample.size} canciones estrenadas en ${report.year}" else "Explora nuevos temas para ver tus hallazgos")
            )
            VibeMintChapter.ADVANCED_MUSIC_STATISTICS -> listOf(
                StageVisualCue(0.00f, "RADAR DE 6 EJES", "Volumen, variedad, constancia, descubrimiento, finalización y amplitud."),
                StageVisualCue(0.20f, "PULSO DE 24 HORAS", report.peakDayPart?.let { "Tu franja dominante: $it" } ?: "Distribución horaria real"),
                StageVisualCue(0.40f, "BALANCE DE ESCUCHA", "Repetición vs variedad · Día vs noche"),
                StageVisualCue(0.60f, "RÉCORDS DE ${report.year}", report.peakDayLabel?.let { "Día pico: $it (${report.peakDayPlays} plays)" } ?: "Racha máxima: ${report.longestStreakDays} días"),
                StageVisualCue(0.80f, "CONCENTRACIÓN REAL", "${report.completedPlays} escuchas completas de ${report.totalPlays} registradas.")
            )
            VibeMintChapter.YOUR_MUSIC_IDENTITY -> listOf(
                StageVisualCue(0.00f, "TU IDENTIDAD ${report.year}", report.identityArchetype),
                StageVisualCue(0.25f, "ADN MUSICAL", report.identityHeadline),
                StageVisualCue(0.50f, "SELLO PERSONAL", report.identityDescription),
                StageVisualCue(0.75f, "TRANSPARENCIA REAL", report.dataIntegrityNotice)
            )
            VibeMintChapter.THE_FINAL_RECAP -> listOf(
                StageVisualCue(0.00f, "GRANDES HITOS ${report.year}", "Los momentos esenciales de tu año musical."),
                StageVisualCue(0.25f, "GALERÍA DE PORTADAS", "Cada portada que sonó contigo en ${report.year}."),
                StageVisualCue(0.50f, "LISTO PARA COMPARTIR", "Tarjetas y momentos destacados de vibeMIT 4."),
                StageVisualCue(0.75f, "INFORME ANUAL ${report.year}", "Explora cada ranking, gráfico o exportación completa.")
            )
        }
    }

    /**
     * Maps every (chapter, beatIndex) across the 20:00 showcase to a REAL song from the user's history/library.
     * Guarantees: Top Artists play songs by that artist; Top Songs play each ranked track; Albums play verified album tracks;
     * Discoveries play the actual newly discovered tracks & first song of the year!
     */
    fun buildSoundtrackSchedule(
        report: VibeMintAnnualReport,
        fallbackTracks: List<YouTubeTrack> = emptyList()
    ): Map<Pair<VibeMintChapter, Int>, SoundtrackCue> {
        val pool: List<YouTubeTrack> = buildList {
            report.topSongs.forEach { add(it.track) }
            report.favoriteMatchedSongs.forEach { add(it.track) }
            report.topArtists.mapNotNullTo(this) { it.sampleTrack }
            report.topAlbums.mapNotNullTo(this) { it.sampleTrack }
            report.newSongsSample.forEach { add(it.track) }
            report.firstSongOfYear?.track?.let { add(it) }
            addAll(fallbackTracks)
        }.distinctBy { it.videoId }

        if (pool.isEmpty()) return emptyMap()

        fun songAt(idx: Int): YouTubeTrack = pool[idx % pool.size]

        fun cleanTitle(track: YouTubeTrack): String =
            ReplayStats.cleanSongTitle(track.title, track.channelTitle)

        fun cleanArtist(track: YouTubeTrack): String =
            ReplayStats.primaryArtistName(track.title, track.channelTitle)

        fun cueFor(
            chapter: VibeMintChapter,
            beat: Int,
            role: String,
            track: YouTubeTrack,
            customTitle: String? = null,
            customArtist: String? = null,
            customArt: String? = null
        ): SoundtrackCue = SoundtrackCue(
            chapterOrdinal = chapter.ordinal,
            beatIndex = beat,
            track = track,
            roleLabel = role,
            displayTitle = customTitle ?: cleanTitle(track),
            displayArtist = customArtist ?: cleanArtist(track),
            artworkUrl = customArt ?: track.thumbnailUrl
        )

        val result = linkedMapOf<Pair<VibeMintChapter, Int>, SoundtrackCue>()

        // 01 INTRODUCTION
        run {
            val ch = VibeMintChapter.INTRODUCTION
            val t0 = report.topSongs.getOrNull(0)?.track ?: report.firstSongOfYear?.track ?: songAt(0)
            val t1 = report.topSongs.getOrNull(1)?.track ?: songAt(1)
            val t2 = report.topArtists.getOrNull(0)?.sampleTrack ?: report.topSongs.getOrNull(2)?.track ?: songAt(2)
            result[ch to 0] = cueFor(ch, 0, "Obertura · Tu Himno #1", t0)
            result[ch to 1] = cueFor(ch, 1, "Apertura · En tu rotación", t1)
            result[ch to 2] = cueFor(ch, 2, "Despegue · ${report.topArtists.firstOrNull()?.name ?: "Tu Año"}", t2)
        }

        // 02 YOUR YEAR IN MUSIC
        run {
            val ch = VibeMintChapter.YOUR_YEAR_IN_MUSIC
            result[ch to 0] = cueFor(ch, 0, "Cifras Reales · Top #1", report.topSongs.getOrNull(0)?.track ?: songAt(0))
            result[ch to 1] = cueFor(ch, 1, "Pulso Anual · Top #2", report.topSongs.getOrNull(1)?.track ?: songAt(1))
            result[ch to 2] = cueFor(ch, 2, "Constancia · Top #3", report.topSongs.getOrNull(2)?.track ?: songAt(2))
        }

        // 03 YOUR TOP ARTISTS (each featured artist plays THEIR music!)
        run {
            val ch = VibeMintChapter.YOUR_TOP_ARTISTS
            for (beat in 0 until ch.beatCount) {
                val art = report.topArtists.getOrNull(beat) ?: report.topArtists.firstOrNull()
                val track = art?.sampleTrack ?: songAt(beat)
                result[ch to beat] = cueFor(
                    ch,
                    beat,
                    if (art != null) "Artista #${art.rank} · ${art.name}" else "Banda sonora de artistas",
                    track,
                    customArtist = art?.name ?: cleanArtist(track),
                    customArt = art?.coverUrl ?: track.thumbnailUrl
                )
            }
        }

        // 04 YOUR TOP SONGS (ranked songs & favorites play themselves!)
        run {
            val ch = VibeMintChapter.YOUR_TOP_SONGS
            val s0 = report.topSongs.getOrNull(0)
            val s1 = report.topSongs.getOrNull(1)
            val sFav = report.favoriteMatchedSongs.firstOrNull() ?: report.topSongs.getOrNull(2)
            val s3 = report.topSongs.getOrNull(3) ?: report.topSongs.getOrNull(2)
            result[ch to 0] = cueFor(ch, 0, "Himno #1", s0?.track ?: songAt(0), s0?.title, s0?.artist)
            result[ch to 1] = cueFor(ch, 1, "Top #2", s1?.track ?: songAt(1), s1?.title, s1?.artist)
            result[ch to 2] = cueFor(ch, 2, "Favorita ♥", sFav?.track ?: songAt(2), sFav?.title, sFav?.artist)
            result[ch to 3] = cueFor(ch, 3, "Ranking Top Canciones", s3?.track ?: songAt(3), s3?.title, s3?.artist)
        }

        // 05 YOUR ALBUMS (plays tracks belonging to verified albums!)
        run {
            val ch = VibeMintChapter.YOUR_ALBUMS
            for (beat in 0 until ch.beatCount) {
                val alb = report.topAlbums.getOrNull(beat) ?: report.topAlbums.firstOrNull()
                val track = alb?.sampleTrack ?: songAt(beat)
                result[ch to beat] = cueFor(
                    ch,
                    beat,
                    if (alb != null) "Álbum #${alb.rank} · ${alb.title}" else "Colección musical",
                    track,
                    customArtist = alb?.artist ?: cleanArtist(track),
                    customArt = alb?.coverUrl ?: track.thumbnailUrl
                )
            }
        }

        // 06 YOUR MUSICAL TASTE (plays tracks matching top genres!)
        run {
            val ch = VibeMintChapter.YOUR_MUSICAL_TASTE
            for (beat in 0 until ch.beatCount) {
                val genre = report.topGenres.getOrNull(beat % (report.topGenres.size.coerceAtLeast(1)))
                val track = genre?.sampleTrack
                    ?: report.favoriteMatchedSongs.getOrNull(beat)?.track
                    ?: songAt(beat)
                result[ch to beat] = cueFor(
                    ch,
                    beat,
                    if (genre != null) "Género · ${genre.name} (${genre.sharePct}%)" else "Tu gusto musical",
                    track
                )
            }
        }

        // 07 YOUR MUSIC THROUGH THE MONTHS (plays tracks from peak & active months!)
        run {
            val ch = VibeMintChapter.YOUR_MUSIC_THROUGH_THE_MONTHS
            val activeMonths = report.monthlyBreakdown.filter { it.hasRecords && it.sampleTrack != null }
                .sortedByDescending { it.plays }
            for (beat in 0 until ch.beatCount) {
                val m = activeMonths.getOrNull(beat % activeMonths.size.coerceAtLeast(1))
                val track = m?.sampleTrack ?: songAt(beat)
                result[ch to beat] = cueFor(
                    ch,
                    beat,
                    if (m != null) "Mes · ${m.fullLabel}" else "Travesía mensual",
                    track
                )
            }
        }

        // 08 YOUR DISCOVERIES (first song + discovered artist + new song!)
        run {
            val ch = VibeMintChapter.YOUR_DISCOVERIES
            val fs = report.firstSongOfYear
            val dArt = report.discoveredArtists.firstOrNull { it.sampleTrack != null && it.sampleTrack.videoId != fs?.track?.videoId }
                ?: report.discoveredArtists.firstOrNull()
            val nSong = report.newSongsSample.firstOrNull {
                it.track.videoId != fs?.track?.videoId && it.track.videoId != dArt?.sampleTrack?.videoId
            } ?: report.newSongsSample.firstOrNull()
            result[ch to 0] = cueFor(ch, 0, "Primer tema de ${report.year}", fs?.track ?: songAt(0), fs?.title, fs?.artist)
            result[ch to 1] = cueFor(ch, 1, "Descubrimiento · ${dArt?.name ?: "Nuevo sonido"}", dArt?.sampleTrack ?: songAt(1), customArtist = dArt?.name, customArt = dArt?.coverUrl)
            result[ch to 2] = cueFor(ch, 2, "Nuevo hallazgo", nSong?.track ?: songAt(2), nSong?.title, nSong?.artist)
        }

        // 09 ADVANCED MUSIC STATISTICS
        run {
            val ch = VibeMintChapter.ADVANCED_MUSIC_STATISTICS
            for (beat in 0 until ch.beatCount) {
                val song = report.topSongs.getOrNull(beat % report.topSongs.size.coerceAtLeast(1))
                val track = song?.track ?: songAt(beat)
                result[ch to beat] = cueFor(ch, beat, "Analítica · En tu historial", track, song?.title, song?.artist)
            }
        }

        // 10 YOUR MUSIC IDENTITY
        run {
            val ch = VibeMintChapter.YOUR_MUSIC_IDENTITY
            val candidates = listOfNotNull(
                report.favoriteMatchedSongs.firstOrNull()?.track,
                report.topSongs.firstOrNull()?.track,
                report.topArtists.firstOrNull()?.sampleTrack,
                report.topSongs.getOrNull(1)?.track
            ).ifEmpty { pool }
            for (beat in 0 until ch.beatCount) {
                val track = candidates[beat % candidates.size]
                result[ch to beat] = cueFor(ch, beat, "ADN Musical · ${report.identityArchetype}", track)
            }
        }

        // 11 THE FINAL RECAP
        run {
            val ch = VibeMintChapter.THE_FINAL_RECAP
            val medley = listOfNotNull(
                report.topSongs.firstOrNull()?.let { it.track to "Cierre · Himno #1" },
                report.topArtists.firstOrNull()?.sampleTrack?.let { it to "Cierre · Artista #1" },
                report.topAlbums.firstOrNull()?.sampleTrack?.let { it to "Cierre · Álbum #1" },
                report.firstSongOfYear?.track?.let { it to "Cierre · Primer tema" }
            )
            for (beat in 0 until ch.beatCount) {
                val pair = medley.getOrNull(beat % medley.size.coerceAtLeast(1))
                val track = pair?.first ?: songAt(beat)
                result[ch to beat] = cueFor(ch, beat, pair?.second ?: "Gran Cierre ${report.year}", track)
            }
        }

        return result
    }

    private fun buildComparativeMetrics(
        totalPlays: Int,
        uniqueSongs: Int,
        topArtists: List<ArtistStatEntry>,
        monthlyBreakdown: List<MonthlyRecapEntry>,
        hourBuckets: List<Int>
    ): List<HabitComparisonMetric> {
        val varietyPct = if (totalPlays > 0) ((uniqueSongs.toFloat() / totalPlays) * 100f).roundToInt().coerceIn(5, 100) else 50
        val h1Plays = monthlyBreakdown.take(6).sumOf { it.plays }
        val h2Plays = monthlyBreakdown.drop(6).sumOf { it.plays }
        val hTotal = (h1Plays + h2Plays).coerceAtLeast(1)
        val h2Pct = if (h1Plays + h2Plays > 0) ((h2Plays.toFloat() / hTotal) * 100f).roundToInt().coerceIn(0, 100) else 50

        val dayEvents = (6..18).sumOf { hourBuckets.getOrElse(it) { 0 } }
        val nightEvents = ((0..5) + (19..23)).sumOf { hourBuckets.getOrElse(it) { 0 } }
        val dnTotal = (dayEvents + nightEvents).coerceAtLeast(1)
        val nightPct = if (dayEvents + nightEvents > 0) ((nightEvents.toFloat() / dnTotal) * 100f).roundToInt().coerceIn(0, 100) else 50

        val top3ArtistShare = topArtists.take(3).sumOf { it.sharePct }.coerceIn(0, 100)

        return listOf(
            HabitComparisonMetric(
                id = "cmp_variety",
                leftLabel = "Repetición de himnos",
                rightLabel = "Variedad de temas",
                rightPct = varietyPct,
                methodology = "$uniqueSongs canciones únicas divididas entre $totalPlays reproducciones."
            ),
            HabitComparisonMetric(
                id = "cmp_semester",
                leftLabel = "Ene–Jun ($h1Plays)",
                rightLabel = "Jul–Dic ($h2Plays)",
                rightPct = h2Pct,
                methodology = "Distribución real entre la primera y segunda mitad del año."
            ),
            HabitComparisonMetric(
                id = "cmp_daynight",
                leftLabel = "Escucha diurna",
                rightLabel = "Escucha nocturna",
                rightPct = nightPct,
                methodology = "Proporción de registros entre 06:00–18:59 frente a 19:00–05:59."
            ),
            HabitComparisonMetric(
                id = "cmp_top3",
                leftLabel = "Resto del catálogo",
                rightLabel = "Concentración Top 3 Artistas",
                rightPct = top3ArtistShare,
                methodology = "Porcentaje real de escuchas en tus 3 artistas principales."
            )
        )
    }

    private fun buildRadarProfile(
        totalPlays: Int,
        uniqueSongs: Int,
        uniqueArtists: Int,
        completionRatePct: Int,
        activeDays: Int,
        recordedMonths: Int,
        genreCount: Int
    ): List<LabelPercent> {
        if (totalPlays == 0) {
            return listOf(
                LabelPercent("Volumen", 0, 0),
                LabelPercent("Variedad", 0, 1),
                LabelPercent("Constancia", 0, 2),
                LabelPercent("Descubrimiento", 0, 3),
                LabelPercent("Finalización", 0, 4),
                LabelPercent("Amplitud", 0, 0)
            )
        }
        val volumeScore = ((totalPlays / 120f) * 100f).roundToInt().coerceIn(12, 100)
        val varietyScore = ((uniqueSongs.toFloat() / totalPlays) * 100f).roundToInt().coerceIn(12, 100)
        val consistencyScore = ((recordedMonths / 12f) * 65f + (activeDays.coerceAtMost(60) / 60f) * 35f).roundToInt().coerceIn(10, 100)
        val discoveryScore = ((uniqueArtists / 25f) * 100f).roundToInt().coerceIn(12, 100)
        val completionScore = completionRatePct.coerceIn(if (completionRatePct > 0) 15 else 10, 100)
        val genreAmplitude = ((genreCount / 5f) * 100f).roundToInt().coerceIn(15, 100)

        return listOf(
            LabelPercent("Volumen", volumeScore, 0),
            LabelPercent("Variedad", varietyScore, 1),
            LabelPercent("Constancia", consistencyScore, 2),
            LabelPercent("Descubrimiento", discoveryScore, 3),
            LabelPercent("Finalización", completionScore, 4),
            LabelPercent("Amplitud", genreAmplitude, 0)
        )
    }

    private fun buildHabitChangeSummary(
        monthly: List<MonthlyRecapEntry>,
        dayParts: Map<String, Int>,
        longestStreak: Int
    ): String {
        val active = monthly.filter { it.hasRecords }
        val peak = active.maxByOrNull { it.plays }
        val dominantPart = dayParts.entries.maxByOrNull { it.value }?.takeIf { it.value > 0 }?.key
        return buildString {
            if (peak != null) {
                append("Tu pico de intensidad ocurrió en ${peak.fullLabel} (${peak.plays} plays). ")
            }
            if (dominantPart != null) {
                append("Franja favorita: $dominantPart. ")
            }
            if (longestStreak > 1) {
                append("Racha activa de $longestStreak días consecutivos.")
            } else if (active.isEmpty()) {
                append("Sin datos horarios ni mensuales suficientes en este período.")
            }
        }.trim()
    }

    private fun buildHighlights(
        year: Int,
        totalPlays: Int,
        totalMinutes: Int,
        topArtists: List<ArtistStatEntry>,
        topSongs: List<SongStatEntry>,
        topAlbums: List<AlbumStatEntry>,
        topGenres: List<GenreShareEntry>,
        peakMonthLabel: String?,
        peakMonthPlays: Int,
        peakDayLabel: String?,
        peakDayPlays: Int,
        firstSong: SongStatEntry?
    ): List<HighlightMoment> = buildList {
        if (totalPlays == 0) {
            add(
                HighlightMoment(
                    chapterTitle = "TU HISTORIA $year",
                    badge = "INICIO LIMPIO",
                    title = "Listo para tu banda sonora",
                    detail = "Reproduce tus primeros temas en VIBEATS para poblar tus rankings reales."
                )
            )
            return@buildList
        }
        topArtists.firstOrNull()?.let { a ->
            add(
                HighlightMoment(
                    chapterTitle = "ARTISTA #1 DEL AÑO",
                    badge = "${a.plays} PLAYS",
                    title = a.name,
                    detail = "Concentró el ${a.sharePct}% de tus reproducciones anuales en VIBEATS.",
                    sampleTrack = a.sampleTrack,
                    artistToOpen = a.name
                )
            )
        }
        topSongs.firstOrNull()?.let { s ->
            add(
                HighlightMoment(
                    chapterTitle = "HIMNO #1 DE $year",
                    badge = "${s.plays} REPRODUCCIONES",
                    title = s.title,
                    detail = "De ${s.artist} · ${if (s.isFavorite) "En tus Favoritas" else "Líder absoluto del ranking"}.",
                    sampleTrack = s.track,
                    artistToOpen = s.artist
                )
            )
        }
        topAlbums.firstOrNull()?.let { alb ->
            add(
                HighlightMoment(
                    chapterTitle = "ÁLBUM LÍDER",
                    badge = "${alb.plays} PLAYS",
                    title = alb.title,
                    detail = "Por ${alb.artist} (${alb.sharePct}% de participación verificada).",
                    sampleTrack = alb.sampleTrack,
                    artistToOpen = alb.artist
                )
            )
        }
        if (peakMonthLabel != null && peakMonthPlays > 0) {
            add(
                HighlightMoment(
                    chapterTitle = "MES DE MAYOR ACTIVIDAD",
                    badge = "$peakMonthPlays PLAYS",
                    title = peakMonthLabel,
                    detail = peakDayLabel?.let { "Incluyó tu día récord ($it con $peakDayPlays reproducciones)." }
                        ?: "Tu período más intenso durante $year."
                )
            )
        }
        firstSong?.let { fs ->
            add(
                HighlightMoment(
                    chapterTitle = "PRIMER REGISTRO DE $year",
                    badge = "INICIO",
                    title = fs.title,
                    detail = "Con ${fs.artist} comenzó tu historial musical de este año.",
                    sampleTrack = fs.track,
                    artistToOpen = fs.artist
                )
            )
        }
        topGenres.firstOrNull()?.let { g ->
            add(
                HighlightMoment(
                    chapterTitle = "GÉNERO DOMINANTE",
                    badge = "${g.sharePct}%",
                    title = g.name,
                    detail = "Encabezó tu año con $totalMinutes minutos totales de escucha en VIBEATS."
                )
            )
        }
    }

    fun formatReadableAnnualReport(report: VibeMintAnnualReport): String {
        val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(report.generatedAtMs))
        return buildString {
            appendLine("====================================================")
            appendLine("VIBEATS · vibeMIT 4 — TU AÑO EN MÚSICA (${report.year})")
            appendLine("====================================================")
            appendLine("Generado: $dateStr")
            appendLine("Perfil anual: ${report.identityArchetype} — ${report.identityHeadline}")
            appendLine("Reproducciones totales: ${report.totalPlays}")
            appendLine("Canciones únicas: ${report.uniqueSongs} | Artistas únicos: ${report.uniqueArtists}")
            appendLine("Tiempo total (${if (report.usesMeasuredSeconds) "real" else "estimado"}): ${report.totalPlaybackMinutes} min")
            appendLine("Días activos: ${report.activeDays} | Racha máxima: ${report.longestStreakDays} días")
            appendLine()
            appendLine("TOP ARTISTAS:")
            if (report.topArtists.isEmpty()) appendLine("- Sin registros en ${report.year}")
            else report.topArtists.forEach { appendLine("${it.rank}. ${it.name} — ${it.plays} plays (${it.sharePct}%)") }
            appendLine()
            appendLine("TOP CANCIONES:")
            if (report.topSongs.isEmpty()) appendLine("- Sin registros en ${report.year}")
            else report.topSongs.forEach { appendLine("${it.rank}. ${it.title} · ${it.artist} — ${it.plays} plays (${it.sharePct}%)") }
            appendLine()
            appendLine("ÁLBUMES VERIFICADOS:")
            if (report.topAlbums.isEmpty()) appendLine("- Sin álbumes verificados registrados")
            else report.topAlbums.forEach { appendLine("${it.rank}. ${it.title} · ${it.artist} — ${it.plays} plays") }
            appendLine()
            appendLine("GÉNEROS PREDOMINANTES:")
            if (report.topGenres.isEmpty()) appendLine("- Sin etiquetas de género registradas")
            else report.topGenres.forEach { appendLine("- ${it.name}: ${it.sharePct}% (${it.plays} plays)") }
            appendLine()
            appendLine("EVOLUCIÓN Y DISPONIBILIDAD DE DATOS:")
            appendLine(report.evolutionNarrative)
            appendLine(report.habitChangeSummary)
            appendLine(report.dataIntegrityNotice)
        }
    }

    fun exportReportJson(report: VibeMintAnnualReport): String = jsonFormat.encodeToString(report)
}

object VibeMintReportStorage {
    private const val FILE_NAME = "vibemint3_annual_reports.json"
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    fun loadSavedReports(context: Context): List<VibeMintAnnualReport> {
        return runCatching {
            val file = File(context.filesDir, FILE_NAME)
            if (!file.exists()) return emptyList()
            json.decodeFromString<List<VibeMintAnnualReport>>(file.readText())
                .sortedByDescending { it.generatedAtMs }
        }.getOrDefault(emptyList())
    }

    fun saveReport(context: Context, report: VibeMintAnnualReport): List<VibeMintAnnualReport> {
        val current = loadSavedReports(context).filterNot { it.id == report.id }
        val updated = (listOf(report) + current).take(12)
        runCatching {
            val file = File(context.filesDir, FILE_NAME)
            file.writeText(json.encodeToString(updated))
        }
        return updated
    }

    fun exportAndShareReport(context: Context, report: VibeMintAnnualReport, asJson: Boolean): Result<File> {
        return runCatching {
            val dir = File(context.cacheDir, "vibemint_reports").apply { mkdirs() }
            val ext = if (asJson) "json" else "txt"
            val outFile = File(dir, "VIBEATS_vibeMIT4_${report.year}_${report.id}.$ext")
            val content = if (asJson) VibeMintEngine.exportReportJson(report) else VibeMintEngine.formatReadableAnnualReport(report)
            outFile.writeText(content)

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val mime = if (asJson) "application/json" else "text/plain"
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Mi Resumen Anual VIBEATS ${report.year} · vibeMIT 4")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Mi año musical ${report.year} en VIBEATS · ${report.identityArchetype}: ${report.totalPlays} reproducciones, ${report.uniqueSongs} canciones únicas."
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Compartir informe vibeMIT 4").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            outFile
        }
    }

    fun shareHighlightText(context: Context, moment: HighlightMoment, year: Int) {
        val text = buildString {
            appendLine("VIBEATS · vibeMIT 4 ($year)")
            appendLine("${moment.chapterTitle} · ${moment.badge}")
            appendLine(moment.title)
            append(moment.detail)
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Momento destacado vibeMIT 4 · $year")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(shareIntent, "Compartir momento vibeMIT 4").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
