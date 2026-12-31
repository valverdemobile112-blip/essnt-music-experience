package com.example.vibemint

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.Catalog
import com.example.data.ReplayPlay
import com.example.data.ReplayStats
import com.example.data.VibeMintCalendar
import com.example.data.YouTubeTrack
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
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
     * Builds the complete vibeMINT 3 Annual Music Recap exclusively from real VIBEATS data.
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
                colorIndex = idx % VibeMintPalette.BrandSpectrum.size
            )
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
                hasRecords = ms.plays > 0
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

        // Day part distribution normalized across real timestamps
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

        // Comparative deep metrics derived purely from real records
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

        // Data availability audit (explicit distinction: confirmed vs unrecorded)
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
                "Aún no hay suficientes meses distintos con marcas de tiempo para comparar la evolución entre períodos de $year."
            }

        val declaredFavsSummary = buildString {
            val parts = mutableListOf<String>()
            if (favoriteGenres.isNotEmpty()) parts.add("Géneros declarados: ${favoriteGenres.take(4).joinToString(", ")}")
            if (favoriteArtists.isNotEmpty()) parts.add("Artistas seguidos: ${favoriteArtists.take(4).joinToString(", ")}")
            if (likedVideos.isNotEmpty()) parts.add("${likedVideos.size} canciones marcadas como Me Gusta")
            if (parts.isEmpty()) append("Sin preferencias declaradas registradas aparte del historial de reproducción.")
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
            append("Resumen generado exclusivamente con datos reales guardados en VIBEATS para $year. ")
            if (!dataAvailability.hasYearPlays) {
                append("Todavía no hay reproducciones de $year en este dispositivo; los contadores muestran 0 sin simular actividad. ")
            } else {
                if (!dataAvailability.hasTrackedDurationSec) {
                    append("Los minutos totales se estiman a partir de tus $totalPlays reproducciones al no haber segundos acumulados suficientes. ")
                }
                if (!dataAvailability.hasPriorYearBaseline) {
                    append("Al no haber historial previo a $year en el dispositivo, todos los artistas reproducidos aparecen como descubiertos en $year. ")
                }
            }
            append(unrecordedLabel)
        }

        val dateId = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(nowMs))
        return VibeMintAnnualReport(
            id = "vm3_${year}_$dateId",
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
     * Generates chapter-specific narrative lines synchronized to real annual metrics.
     * Adapts gracefully when datasets are sparse without inventing numbers.
     */
    fun buildChapterScript(chapter: VibeMintChapter, report: VibeMintAnnualReport): List<NarrativeSegment> {
        val noPlays = report.totalPlays == 0
        return when (chapter) {
            VibeMintChapter.INTRODUCTION -> listOf(
                NarrativeSegment(0.00f, "APERTURA", "Bienvenido a vibeMINT 3 · Tu historia musical de ${report.year} en 20 minutos."),
                NarrativeSegment(0.42f, "DATOS REALES", if (noPlays) "Analizamos tu historial en VIBEATS. Cada métrica mostrada aquí se basa únicamente en registros confirmados." else "${report.totalPlays} reproducciones reales y ${report.uniqueSongs} canciones únicas dan forma a este recorrido."),
                NarrativeSegment(0.75f, "TU VIAJE", "Puedes pausar, explorar artistas o reproducir cualquier canción destacada sin alterar la duración de 20:00.")
            )
            VibeMintChapter.YOUR_YEAR_IN_MUSIC -> listOf(
                NarrativeSegment(0.00f, "PANORAMA", if (noPlays) "Aún no hay reproducciones registradas en ${report.year} en este dispositivo." else "Acumulaste ${report.totalPlays} reproducciones en ${report.uniqueSongs} temas únicos y ${report.uniqueArtists} artistas distintos."),
                NarrativeSegment(0.48f, "TIEMPO DE ESCUCHA", if (noPlays) "Cuando reproduzcas música en VIBEATS, aquí verás tus minutos y días activos reales." else "${report.totalPlaybackMinutes} ${if (report.usesMeasuredSeconds) "minutos reales medidos" else "minutos estimados por conteo"} a lo largo de ${report.activeDays} días activos."),
                NarrativeSegment(0.78f, "CONSTANCIA", if (noPlays) "Tus preferencias declaradas siguen disponibles para orientar tu panorama." else "${report.completedPlays} escuchas completas (${report.completionRatePct}%) y una racha máxima de ${report.longestStreakDays} días seguidos.")
            )
            VibeMintChapter.YOUR_TOP_ARTISTS -> {
                val top1 = report.topArtists.firstOrNull()
                listOf(
                    NarrativeSegment(0.00f, "PODIO DE ARTISTAS", if (top1 == null) "Todavía no hay artistas con reproducciones registradas en ${report.year}." else "${top1.name} encabezó tu año con ${top1.plays} reproducciones (${top1.sharePct}% de tu actividad)."),
                    NarrativeSegment(0.50f, "RANKING COMPLETO", if (report.topArtists.size > 1) "Tu Top ${report.topArtists.size} reúne a tus voces más constantes. Toca cualquiera para abrir su perfil completo en VIBEATS." else "Cada artista que escuches se sumará automáticamente a este ranking.")
                )
            }
            VibeMintChapter.YOUR_TOP_SONGS -> {
                val top1 = report.topSongs.firstOrNull()
                listOf(
                    NarrativeSegment(0.00f, "TU HIMNO #1", if (top1 == null) "Sin canciones registradas todavía durante ${report.year}." else "\"${top1.title}\" de ${top1.artist} fue tu canción más repetida con ${top1.plays} reproducciones."),
                    NarrativeSegment(0.50f, "FAVORITAS Y RANKING", if (report.favoriteMatchedSongs.isNotEmpty()) "${report.favoriteMatchedSongs.size} de tus canciones con Me Gusta también formaron parte de tu rotación real de ${report.year}." else "Explora tu Top ${report.topSongs.size} y reproduce cualquier tema directamente en VIBEATS.")
                )
            }
            VibeMintChapter.YOUR_ALBUMS -> {
                val alb1 = report.topAlbums.firstOrNull()
                listOf(
                    NarrativeSegment(0.00f, "ÁLBUMES REALES", if (alb1 == null) "No hay suficientes discos verificados todavía para este período." else "\"${alb1.title}\" de ${alb1.artist} lideró tus escuchas de álbum con ${alb1.plays} reproducciones."),
                    NarrativeSegment(0.52f, "CURADURÍA VERIFICADA", if (alb1 == null) "Solo mostramos álbumes reales verificados en metadatos o etiquetas, sin inventar discos ni portadas." else "${report.topAlbums.size} álbumes verificados integran tu colección predominante de ${report.year}.")
                )
            }
            VibeMintChapter.YOUR_MUSICAL_TASTE -> {
                val g1 = report.topGenres.firstOrNull()
                listOf(
                    NarrativeSegment(0.00f, "GÉNEROS PREDOMINANTES", if (g1 == null) "Sin etiquetas de género en reproducciones de ${report.year}. ${report.declaredFavoritesSummary}" else "${g1.name} concentró el ${g1.sharePct}% de tus escuchas etiquetadas este año."),
                    NarrativeSegment(0.52f, "DISTRIBUCIÓN REAL", "Contrastamos tus géneros reproducidos con tu variedad sonora (${report.uniqueSongs} temas en ${report.totalPlays} plays).")
                )
            }
            VibeMintChapter.YOUR_MUSIC_THROUGH_THE_MONTHS -> listOf(
                NarrativeSegment(0.00f, "EVOLUCIÓN MENSUAL", report.evolutionNarrative),
                NarrativeSegment(0.45f, "CAMBIOS DE HÁBITO", report.habitChangeSummary),
                NarrativeSegment(0.78f, "REGISTROS DEL CALENDARIO", report.dataAvailability.unrecordedMonthsLabel)
            )
            VibeMintChapter.YOUR_DISCOVERIES -> {
                val d1 = report.discoveredArtists.firstOrNull()
                listOf(
                    NarrativeSegment(0.00f, "NUEVOS SONIDOS", if (d1 == null) "Aún no se registraron nuevos descubrimientos en ${report.year}." else "${report.discoveredArtists.size} artistas destacaron entre tus incorporaciones de ${report.year}, incluyendo a ${d1.name}."),
                    NarrativeSegment(0.50f, "PRIMER TEMA Y GÉNEROS", report.firstSongOfYear?.let { "Tu primer registro del año fue \"${it.title}\" de ${it.artist}." } ?: "Tus primeras reproducciones quedarán marcadas aquí cronológicamente.")
                )
            }
            VibeMintChapter.ADVANCED_MUSIC_STATISTICS -> listOf(
                NarrativeSegment(0.00f, "MÉTRICAS COMPARATIVAS", if (report.peakDayLabel != null) "Tu día récord fue el ${report.peakDayLabel} (${report.peakDayPlays} plays) y tu horario dominante fue ${report.peakDayPart ?: "variado"}." else "Analizamos distribución horaria, variedad frente a repetición y concentración de escucha."),
                NarrativeSegment(0.52f, "TRANSPARENCIA ESTADÍSTICA", "Cada barra comparativa muestra la proporción exacta calculada sobre tu actividad confirmada en VIBEATS.")
            )
            VibeMintChapter.YOUR_MUSIC_IDENTITY -> listOf(
                NarrativeSegment(0.00f, report.identityArchetype.uppercase(Locale.ROOT), report.identityHeadline),
                NarrativeSegment(0.50f, "PERFIL ANUAL", report.identityDescription)
            )
            VibeMintChapter.THE_FINAL_RECAP -> listOf(
                NarrativeSegment(0.00f, "CIERRE DE ${report.year}", "Estos fueron los momentos esenciales de tu año musical en VIBEATS."),
                NarrativeSegment(0.52f, "INFORME Y COMPARTIR", "Guarda tu resumen anual completo, compártelo o vuelve a cualquier capítulo cuando quieras.")
            )
        }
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
                methodology = "$uniqueSongs canciones únicas divididas entre $totalPlays reproducciones registradas."
            ),
            HabitComparisonMetric(
                id = "cmp_semester",
                leftLabel = "Ene–Jun ($h1Plays)",
                rightLabel = "Jul–Dic ($h2Plays)",
                rightPct = h2Pct,
                methodology = "Distribución real de reproducciones entre la primera y segunda mitad del año."
            ),
            HabitComparisonMetric(
                id = "cmp_daynight",
                leftLabel = "Escucha diurna",
                rightLabel = "Escucha nocturna",
                rightPct = nightPct,
                methodology = "Proporción de marcas horarias entre 06:00–18:59 frente a 19:00–05:59."
            ),
            HabitComparisonMetric(
                id = "cmp_top3",
                leftLabel = "Resto del catálogo",
                rightLabel = "Concentración Top 3 Artistas",
                rightPct = top3ArtistShare,
                methodology = "Porcentaje real de tus reproducciones concentradas en tus 3 artistas principales."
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
                append("Tu mayor pico de intensidad ocurrió en ${peak.fullLabel} (${peak.plays} plays). ")
            }
            if (dominantPart != null) {
                append("Tu franja horaria favorita fue $dominantPart. ")
            }
            if (longestStreak > 1) {
                append("Lograste una racha activa de $longestStreak días consecutivos.")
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
                    title = "Listo para registrar tu banda sonora",
                    detail = "Reproduce tus primeros temas en VIBEATS para poblar automáticamente tus rankings reales."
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
            appendLine("VIBEATS · vibeMINT 3 — TU AÑO EN MÚSICA (${report.year})")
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
            val outFile = File(dir, "VIBEATS_vibeMINT3_${report.year}_${report.id}.$ext")
            val content = if (asJson) VibeMintEngine.exportReportJson(report) else VibeMintEngine.formatReadableAnnualReport(report)
            outFile.writeText(content)

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val mime = if (asJson) "application/json" else "text/plain"
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Mi Resumen Anual VIBEATS ${report.year} · vibeMINT 3")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Mi año musical ${report.year} en VIBEATS · ${report.identityArchetype}: ${report.totalPlays} reproducciones, ${report.uniqueSongs} canciones únicas."
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Compartir informe vibeMINT 3").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            outFile
        }
    }

    fun shareHighlightText(context: Context, moment: HighlightMoment, year: Int) {
        val text = buildString {
            appendLine("VIBEATS · vibeMINT 3 ($year)")
            appendLine("${moment.chapterTitle} · ${moment.badge}")
            appendLine(moment.title)
            append(moment.detail)
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Momento destacado vibeMINT 3 · $year")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(shareIntent, "Compartir momento vibeMINT 3").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
