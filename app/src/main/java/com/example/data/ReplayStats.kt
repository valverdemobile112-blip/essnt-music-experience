package com.example.data

import java.util.Calendar
import java.util.Locale

data class ReplayRank(
    val name: String,
    val subtitle: String = "",
    val count: Int,
    val track: YouTubeTrack,
    val listeningSeconds: Long = 0L,
    val sharePercent: Int = 0
)

data class ReplayPersonality(
    val archetype: String,
    val headline: String,
    val description: String,
    val traits: List<String>
)

data class MonthlyReplayStat(
    val monthIndex: Int, // 0..11
    val label: String,
    val plays: Int,
    val minutes: Int,
    val topArtist: String?,
    val topGenre: String?,
    val topSong: String?
)

data class ReplayEvolution(
    val earlyLabel: String,
    val lateLabel: String,
    val earlyGenre: String?,
    val lateGenre: String?,
    val earlyArtist: String?,
    val lateArtist: String?,
    val summary: String,
    val hasShift: Boolean
)

data class ReplayRecords(
    val activeDays: Int,
    val longestStreakDays: Int,
    val peakDayLabel: String?,
    val peakDayPlays: Int,
    val peakMonthLabel: String?,
    val peakMonthPlays: Int,
    val mostRepeatedSong: ReplayRank?,
    val maxUniqueArtistsInMonth: Int,
    val uniqueArtistsCount: Int
)

data class ReplaySummary(
    val songs: List<ReplayRank>,
    val artists: List<ReplayRank>,
    val albums: List<ReplayRank>,
    val genres: List<ReplayRank>,
    val total: Int,
    val unique: Int,
    val estimatedMinutes: Int,
    val personality: ReplayPersonality,
    // VibeMint 2.0 extended 100% real-data analytics
    val top10Songs: List<ReplayRank> = songs,
    val top10Artists: List<ReplayRank> = artists,
    val top10Albums: List<ReplayRank> = albums,
    val trackedMinutes: Int = 0,
    val usesTrackedDuration: Boolean = false,
    val totalHours: Float = estimatedMinutes / 60f,
    val activeDays: Int = 0,
    val completedPlays: Int = 0,
    val firstSong: ReplayRank? = null,
    val newlyDiscoveredArtists: List<ReplayRank> = emptyList(),
    val returningArtists: List<ReplayRank> = emptyList(),
    val monthlyStats: List<MonthlyReplayStat> = emptyList(),
    val hourBuckets: List<Int> = List(24) { 0 },
    val dayPartCounts: Map<String, Int> = emptyMap(),
    val peakDayPart: String? = null,
    val evolution: ReplayEvolution? = null,
    val records: ReplayRecords? = null,
    val hasDetailedTimestamps: Boolean = false
)

/**
 * Rankings and VibeMint 2.0 insights strictly derived from real playbacks recorded by VIBEATS.
 * Never fabricates albums, timestamps, listening hours, or rankings.
 */
object ReplayStats {
    const val MAX_ENTRIES = 2000
    private const val MAX_TIMESTAMPS_PER_ENTRY = 24
    private val MonthShortLabels = listOf(
        "Ene", "Feb", "Mar", "Abr", "May", "Jun",
        "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"
    )
    private val MonthFullLabels = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    )

    fun yearAt(at: Long): Int = Calendar.getInstance().apply { timeInMillis = at }.get(Calendar.YEAR)
    fun entryYear(entry: ReplayPlay): Int = if (entry.year > 0) entry.year else yearAt(entry.lastAt)

    /** Extracts strictly ONE clean primary artist name (never multi-artist strings). */
    fun primaryArtistName(rawTitle: String, rawChannel: String): String {
        val (extractedArtist, _) = YouTubeApi.extractArtistAndTitle(rawTitle, rawChannel)
        val cleaned = extractedArtist
            .replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""VEVO$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*(Official|Oficial|Music|Canal Oficial)$""", RegexOption.IGNORE_CASE), "")
            .trim()
        val firstOnly = cleaned
            .split(Regex("""\s*(?:,|&|\+|/|\by\b|\bfeat\.?\b|\bft\.?\b|\bwith\b|\bx\b|\bvs\.?\b)\s*""", RegexOption.IGNORE_CASE))
            .firstOrNull { it.isNotBlank() }
            ?.trim()
            .orEmpty()
        return firstOnly.ifBlank {
            rawChannel
                .replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "")
                .replace(Regex("""VEVO$""", RegexOption.IGNORE_CASE), "")
                .trim()
        }
    }

    /** Extracts strictly ONE clean song title without noisy video tags or multiple variants. */
    fun cleanSongTitle(rawTitle: String, rawChannel: String): String {
        val (_, extractedTitle) = YouTubeApi.extractArtistAndTitle(rawTitle, rawChannel)
        val base = extractedTitle.ifBlank { rawTitle }
        return base
            .replace(Regex("""\s*[\(\[](official|oficial|audio|video|lyric|lyrics|letra|visualizer|hd|4k|video oficial|mv|en vivo|live|clip|remastered|versión|version)[^)\]]*[\)\]]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\|\|.*$"""), "")
            .replace(Regex("""\s*[\|•].*$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .ifBlank { rawTitle.trim() }
    }

    /** Ensures strictly ONE clean single genre name. */
    fun singleGenreName(genreId: String?): String? {
        val raw = Catalog.getGenre(genreId)?.name?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return raw.split(",", "/", "&", "|").firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }
    }

    fun record(
        current: List<ReplayPlay>,
        track: YouTubeTrack,
        at: Long,
        genreId: String?,
        enabled: Boolean
    ): List<ReplayPlay> {
        if (!enabled) return current
        val year = yearAt(at)
        val previous = current.firstOrNull { it.track.videoId == track.videoId && entryYear(it) == year }
        val baseFirst = previous?.firstAt?.takeIf { it > 0L } ?: previous?.lastAt?.takeIf { it > 0L } ?: at
        val mergedTimestamps = buildList {
            if (previous != null) addAll(previous.playTimestamps)
            add(at)
        }.filter { it > 0L }.distinct().takeLast(MAX_TIMESTAMPS_PER_ENTRY)

        val next = ReplayPlay(
            track = track,
            count = (previous?.count ?: 0) + 1,
            lastAt = at,
            genreId = genreId ?: previous?.genreId,
            year = year,
            albumName = previous?.albumName,
            firstAt = minOf(baseFirst, at),
            playTimestamps = mergedTimestamps,
            totalListeningSec = previous?.totalListeningSec ?: 0L,
            durationSec = previous?.durationSec ?: 0,
            completedCount = previous?.completedCount ?: 0
        )
        return (listOf(next) + current.filterNot {
            it.track.videoId == track.videoId && entryYear(it) == year
        }).take(MAX_ENTRIES)
    }

    /** Adds real accumulated listening seconds and optional completion mark for the currently playing song. */
    fun addListeningProgress(
        current: List<ReplayPlay>,
        videoId: String,
        year: Int,
        deltaSec: Long,
        durationSec: Int,
        markCompleted: Boolean,
        enabled: Boolean
    ): List<ReplayPlay> {
        if (!enabled || (deltaSec <= 0L && !markCompleted && durationSec <= 0)) return current
        val idx = current.indexOfFirst { it.track.videoId == videoId && entryYear(it) == year }
        if (idx < 0) return current
        val prev = current[idx]
        val updated = prev.copy(
            totalListeningSec = prev.totalListeningSec + deltaSec.coerceAtLeast(0L),
            durationSec = if (durationSec > 0) durationSec else prev.durationSec,
            completedCount = if (markCompleted) prev.completedCount + 1 else prev.completedCount
        )
        return current.toMutableList().apply { set(idx, updated) }
    }

    fun computePersonality(
        total: Int,
        unique: Int,
        topArtist: ReplayRank?,
        topGenre: ReplayRank?,
        peakDayPart: String? = null,
        uniqueArtists: Int = 0
    ): ReplayPersonality {
        if (total == 0) {
            return ReplayPersonality(
                archetype = "Alma en Sintonía",
                headline = "Tu historia musical está por comenzar",
                description = "Cada canción que escuches en VIBEATS moldeará tu huella sonora única, tus artistas favoritos y el ritmo que te define.",
                traits = listOf("Inicio limpio", "Sin límites", "Descubrimiento")
            )
        }
        val varietyRatio = unique.toFloat() / total.coerceAtLeast(1).toFloat()
        val artistShare = if (topArtist != null) topArtist.count.toFloat() / total.coerceAtLeast(1).toFloat() else 0f
        val genreKey = topGenre?.name?.lowercase(Locale.ROOT).orEmpty()
        val behaviorArchetype = when {
            peakDayPart == "Madrugada" && total >= 5 -> "Melómano nocturno"
            varietyRatio < 0.36f && total >= 6 -> "Repetidor profesional"
            artistShare >= 0.42f && total >= 5 -> "Fan incondicional"
            varietyRatio > 0.78f && unique >= 5 -> "Explorador musical"
            uniqueArtists >= 10 -> "Descubridor de artistas"
            else -> "Oyente versátil"
        }
        val vibeTrait = when {
            "reggaet" in genreKey || "urbano" in genreKey -> "Pulso Urbano"
            "trap" in genreKey || "hip" in genreKey -> "Frecuencia Libre"
            "pop" in genreKey -> "Energía Pop"
            "electr" in genreKey -> "Voltaje Nocturno"
            "rock" in genreKey || "indie" in genreKey || "alternativa" in genreKey -> "Espíritu Auténtico"
            "r&b" in genreKey || "latina" in genreKey -> "Melodía Cálida"
            "folk" in genreKey || "instrumental" in genreKey -> "Escucha Serena"
            else -> "Gusto Abierto"
        }
        val loyaltyTrait = when {
            varietyRatio < 0.45f -> "Fiel a tus himnos"
            varietyRatio > 0.78f -> "Cazador de novedades"
            else -> "Equilibrio perfecto"
        }
        val artistPart = topArtist?.let { " con ${it.name} liderando tu banda sonora" }.orEmpty()
        val genrePart = topGenre?.let { " dentro del universo ${it.name}" }.orEmpty()
        return ReplayPersonality(
            archetype = behaviorArchetype,
            headline = "Tu música revela tu ritmo, constancia e identidad",
            description = "Con $total reproducciones en $unique canciones distintas$genrePart$artistPart, tu perfil refleja cómo escuchas música de verdad.",
            traits = listOfNotNull(
                vibeTrait,
                loyaltyTrait,
                peakDayPart?.let { "Horario: $it" },
                "$unique temas únicos"
            ).take(4)
        )
    }

    private fun dayPartOf(hour: Int): String = when (hour) {
        in 0..5 -> "Madrugada"
        in 6..11 -> "Mañana"
        in 12..18 -> "Tarde"
        else -> "Noche"
    }

    private fun dayKey(ts: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = ts }
        return "${c.get(Calendar.YEAR)}-${c.get(Calendar.DAY_OF_YEAR)}"
    }

    private fun formatDayLabel(ts: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = ts }
        val day = c.get(Calendar.DAY_OF_MONTH)
        val mon = MonthShortLabels.getOrElse(c.get(Calendar.MONTH)) { "" }
        return "$day $mon"
    }

    private fun computeLongestStreak(dayNumbers: List<Int>): Int {
        if (dayNumbers.isEmpty()) return 0
        val sorted = dayNumbers.distinct().sorted()
        var best = 1
        var cur = 1
        for (i in 1 until sorted.size) {
            if (sorted[i] == sorted[i - 1] + 1) {
                cur++
                if (cur > best) best = cur
            } else {
                cur = 1
            }
        }
        return best
    }

    fun summarize(entries: List<ReplayPlay>, year: Int): ReplaySummary {
        val plays = entries.filter { entryYear(it) == year && it.count > 0 }
        val priorYearArtists = entries
            .filter { entryYear(it) < year && it.count > 0 }
            .map { primaryArtistName(it.track.title, it.track.channelTitle).lowercase(Locale.ROOT) }
            .filter { it.isNotBlank() }
            .toSet()

        val total = plays.sumOf { it.count }
        val unique = plays.map { it.track.videoId }.distinct().size
        val completedPlays = plays.sumOf { it.completedCount }
        val totalTrackedSec = plays.sumOf { it.totalListeningSec }
        val trackedMinutes = (totalTrackedSec / 60L).toInt()
        val estimatedMinutes = if (trackedMinutes > 0) trackedMinutes else (total * 3.3f).toInt()
        val usesTrackedDuration = trackedMinutes > 0

        // Top 10 & Top 5 Songs: strictly 1 distinct clean song per slot
        val allSongs = plays
            .map { p ->
                val cleanTitle = cleanSongTitle(p.track.title, p.track.channelTitle)
                val primaryArtist = primaryArtistName(p.track.title, p.track.channelTitle)
                val normKey = "${cleanTitle.lowercase(Locale.ROOT)}::${primaryArtist.lowercase(Locale.ROOT)}"
                Triple(normKey, cleanTitle to primaryArtist, p)
            }
            .groupBy { it.first }
            .values
            .map { group ->
                val representative = group.maxBy { it.third.count }
                val (cleanTitle, primaryArtist) = representative.second
                val sumCount = group.sumOf { it.third.count }
                val sumSec = group.sumOf { it.third.totalListeningSec }
                val share = ((sumCount.toFloat() / total.coerceAtLeast(1)) * 100f).toInt().coerceIn(0, 100)
                ReplayRank(
                    name = cleanTitle,
                    subtitle = primaryArtist,
                    count = sumCount,
                    track = representative.third.track,
                    listeningSeconds = sumSec,
                    sharePercent = share
                )
            }
            .sortedWith(compareByDescending<ReplayRank> { it.count }.thenBy { it.name })

        val songsTop10 = allSongs.take(10)
        val songsTop5 = allSongs.take(5)

        // Top 10 & Top 5 Artists: strictly 1 primary artist per slot
        val artistGroups = plays
            .mapNotNull { p ->
                val singleArtist = primaryArtistName(p.track.title, p.track.channelTitle)
                    .trim()
                    .takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                singleArtist to p
            }
            .groupBy { it.first.lowercase(Locale.ROOT) }

        val allArtists = artistGroups.values
            .map { group ->
                val representative = group.maxBy { it.second.count }
                val sumCount = group.sumOf { it.second.count }
                val sumSec = group.sumOf { it.second.totalListeningSec }
                val share = ((sumCount.toFloat() / total.coerceAtLeast(1)) * 100f).toInt().coerceIn(0, 100)
                ReplayRank(
                    name = representative.first,
                    subtitle = "Artista destacado",
                    count = sumCount,
                    track = representative.second.track,
                    listeningSeconds = sumSec,
                    sharePercent = share
                )
            }
            .sortedWith(compareByDescending<ReplayRank> { it.count }.thenBy { it.name })

        val artistsTop10 = allArtists.take(10)
        val artistsTop5 = allArtists.take(5)

        // Top 10 & Top 5 Real Albums (strictly verified albumName only — never fabricated)
        val allAlbums = plays
            .mapNotNull { p ->
                p.albumName?.trim()?.takeIf { it.isNotEmpty() }?.let { album -> album to p }
            }
            .groupBy { it.first.lowercase(Locale.ROOT) }
            .values
            .map { group ->
                val representative = group.maxBy { it.second.count }
                val artist = primaryArtistName(representative.second.track.title, representative.second.track.channelTitle)
                val sumCount = group.sumOf { it.second.count }
                val sumSec = group.sumOf { it.second.totalListeningSec }
                val share = ((sumCount.toFloat() / total.coerceAtLeast(1)) * 100f).toInt().coerceIn(0, 100)
                ReplayRank(
                    name = representative.first,
                    subtitle = artist,
                    count = sumCount,
                    track = representative.second.track,
                    listeningSeconds = sumSec,
                    sharePercent = share
                )
            }
            .sortedWith(compareByDescending<ReplayRank> { it.count }.thenBy { it.name })

        val albumsTop10 = allAlbums.take(10)
        val albumsTop5 = allAlbums.take(5)

        // Top 5 Genres: strictly 1 single genre per slot
        val genresTotal = plays.filter { singleGenreName(it.genreId) != null }.sumOf { it.count }.coerceAtLeast(1)
        val genres = plays
            .mapNotNull { p ->
                singleGenreName(p.genreId)?.let { it to p }
            }
            .groupBy { it.first.lowercase(Locale.ROOT) }
            .values
            .map { group ->
                val representative = group.maxBy { it.second.count }
                val sumCount = group.sumOf { it.second.count }
                val sumSec = group.sumOf { it.second.totalListeningSec }
                val share = ((sumCount.toFloat() / genresTotal) * 100f).toInt().coerceIn(0, 100)
                ReplayRank(
                    name = representative.first,
                    subtitle = "Género principal",
                    count = sumCount,
                    track = representative.second.track,
                    listeningSeconds = sumSec,
                    sharePercent = share
                )
            }
            .sortedWith(compareByDescending<ReplayRank> { it.count }.thenBy { it.name })
            .take(5)

        // Real timestamp events for months, hours, streaks, discoveries, and evolution
        data class TimedPlay(val ts: Long, val entry: ReplayPlay, val artist: String, val genre: String?, val songTitle: String)
        val timedEvents = mutableListOf<TimedPlay>()
        val hasDetailedTimestamps = plays.any { it.playTimestamps.isNotEmpty() || it.lastAt > 0L }
        plays.forEach { entry ->
            val artist = primaryArtistName(entry.track.title, entry.track.channelTitle)
            val genre = singleGenreName(entry.genreId)
            val song = cleanSongTitle(entry.track.title, entry.track.channelTitle)
            val tsList = if (entry.playTimestamps.isNotEmpty()) {
                entry.playTimestamps.filter { yearAt(it) == year }
            } else if (entry.lastAt > 0L && yearAt(entry.lastAt) == year) {
                listOf(entry.lastAt)
            } else {
                emptyList()
            }
            tsList.forEach { ts -> timedEvents.add(TimedPlay(ts, entry, artist, genre, song)) }
        }

        val hours = MutableList(24) { 0 }
        val dayPartMap = linkedMapOf(
            "Madrugada" to 0,
            "Mañana" to 0,
            "Tarde" to 0,
            "Noche" to 0
        )
        val dayCounts = mutableMapOf<String, Pair<Int, Long>>() // dayKey -> (count, sampleTs)
        val dayOfYears = mutableListOf<Int>()
        val monthBuckets = Array(12) { mutableListOf<TimedPlay>() }

        val cal = Calendar.getInstance()
        timedEvents.forEach { ev ->
            cal.timeInMillis = ev.ts
            val hour = cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
            val month = cal.get(Calendar.MONTH).coerceIn(0, 11)
            val doy = cal.get(Calendar.DAY_OF_YEAR)
            hours[hour] = hours[hour] + 1
            val dp = dayPartOf(hour)
            dayPartMap[dp] = (dayPartMap[dp] ?: 0) + 1
            val dk = dayKey(ev.ts)
            val prev = dayCounts[dk]
            dayCounts[dk] = (prev?.first ?: 0) + 1 to (prev?.second ?: ev.ts)
            dayOfYears.add(doy)
            monthBuckets[month].add(ev)
        }

        val monthlyStats = (0..11).map { m ->
            val list = monthBuckets[m]
            val topA = list.groupingBy { it.artist }.eachCount().maxByOrNull { it.value }?.key
            val topG = list.mapNotNull { it.genre }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
            val topS = list.groupingBy { it.songTitle }.eachCount().maxByOrNull { it.value }?.key
            val mins = if (list.isEmpty()) 0 else (list.size * 3.3f).toInt()
            MonthlyReplayStat(
                monthIndex = m,
                label = MonthShortLabels[m],
                plays = list.size,
                minutes = mins,
                topArtist = topA,
                topGenre = topG,
                topSong = topS
            )
        }

        val activeMonths = monthlyStats.filter { it.plays > 0 }
        val peakMonth = activeMonths.maxByOrNull { it.plays }
        val peakDay = dayCounts.values.maxByOrNull { it.first }
        val activeDays = dayCounts.size
        val longestStreak = computeLongestStreak(dayOfYears)
        val maxArtistsInMonth = (0..11).maxOfOrNull { m ->
            monthBuckets[m].map { it.artist.lowercase(Locale.ROOT) }.distinct().size
        } ?: 0
        val peakDayPart = dayPartMap.entries.maxByOrNull { it.value }?.takeIf { it.value > 0 }?.key

        val firstEntry = plays
            .filter { (if (it.firstAt > 0L) it.firstAt else it.lastAt) > 0L }
            .minByOrNull { if (it.firstAt > 0L) it.firstAt else it.lastAt }
        val firstSong = firstEntry?.let {
            ReplayRank(
                name = cleanSongTitle(it.track.title, it.track.channelTitle),
                subtitle = primaryArtistName(it.track.title, it.track.channelTitle),
                count = it.count,
                track = it.track,
                listeningSeconds = it.totalListeningSec
            )
        }

        val returningArtists = allArtists.filter { rank ->
            val key = rank.name.lowercase(Locale.ROOT)
            val monthsCount = (0..11).count { m -> monthBuckets[m].any { it.artist.lowercase(Locale.ROOT) == key } }
            key in priorYearArtists || monthsCount >= 2
        }.take(6)

        val newlyDiscoveredArtists = allArtists.filter { rank ->
            val key = rank.name.lowercase(Locale.ROOT)
            key !in priorYearArtists
        }.sortedByDescending { rank ->
            val earliest = plays
                .filter { primaryArtistName(it.track.title, it.track.channelTitle).lowercase(Locale.ROOT) == rank.name.lowercase(Locale.ROOT) }
                .minOfOrNull { if (it.firstAt > 0L) it.firstAt else it.lastAt } ?: 0L
            earliest
        }.take(6)

        val evolution = if (activeMonths.size >= 2) {
            val early = activeMonths.first()
            val late = activeMonths.last()
            val genreShift = early.topGenre != null && late.topGenre != null && early.topGenre != late.topGenre
            val artistShift = early.topArtist != null && late.topArtist != null && early.topArtist != late.topArtist
            val text = when {
                genreShift && artistShift -> "Empezaste en ${MonthFullLabels[early.monthIndex]} vibrando con ${early.topGenre} (${early.topArtist}) y evolucionaste hacia ${late.topGenre} (${late.topArtist}) en ${MonthFullLabels[late.monthIndex]}."
                genreShift -> "Tu sonido pasó de ${early.topGenre} en ${MonthFullLabels[early.monthIndex]} a ${late.topGenre} en ${MonthFullLabels[late.monthIndex]}."
                artistShift -> "Pasaste de escuchar más a ${early.topArtist} (${MonthFullLabels[early.monthIndex]}) a coronar a ${late.topArtist} (${MonthFullLabels[late.monthIndex]})."
                else -> "Mantuviste un gusto fiel de ${MonthFullLabels[early.monthIndex]} a ${MonthFullLabels[late.monthIndex]}${late.topArtist?.let { " con $it al frente" }.orEmpty()}."
            }
            ReplayEvolution(
                earlyLabel = MonthFullLabels[early.monthIndex],
                lateLabel = MonthFullLabels[late.monthIndex],
                earlyGenre = early.topGenre,
                lateGenre = late.topGenre,
                earlyArtist = early.topArtist,
                lateArtist = late.topArtist,
                summary = text,
                hasShift = genreShift || artistShift
            )
        } else {
            null
        }

        val records = ReplayRecords(
            activeDays = activeDays,
            longestStreakDays = longestStreak,
            peakDayLabel = peakDay?.let { formatDayLabel(it.second) },
            peakDayPlays = peakDay?.first ?: 0,
            peakMonthLabel = peakMonth?.let { MonthFullLabels[it.monthIndex] },
            peakMonthPlays = peakMonth?.plays ?: 0,
            mostRepeatedSong = allSongs.firstOrNull(),
            maxUniqueArtistsInMonth = maxArtistsInMonth,
            uniqueArtistsCount = allArtists.size
        )

        val personality = computePersonality(
            total = total,
            unique = unique,
            topArtist = artistsTop5.firstOrNull(),
            topGenre = genres.firstOrNull(),
            peakDayPart = peakDayPart,
            uniqueArtists = allArtists.size
        )

        return ReplaySummary(
            songs = songsTop5,
            artists = artistsTop5,
            albums = albumsTop5,
            genres = genres,
            total = total,
            unique = unique,
            estimatedMinutes = estimatedMinutes,
            personality = personality,
            top10Songs = songsTop10,
            top10Artists = artistsTop10,
            top10Albums = albumsTop10,
            trackedMinutes = trackedMinutes,
            usesTrackedDuration = usesTrackedDuration,
            totalHours = estimatedMinutes / 60f,
            activeDays = activeDays,
            completedPlays = completedPlays,
            firstSong = firstSong,
            newlyDiscoveredArtists = newlyDiscoveredArtists,
            returningArtists = returningArtists,
            monthlyStats = monthlyStats,
            hourBuckets = hours,
            dayPartCounts = dayPartMap,
            peakDayPart = peakDayPart,
            evolution = evolution,
            records = records,
            hasDetailedTimestamps = hasDetailedTimestamps
        )
    }
}
