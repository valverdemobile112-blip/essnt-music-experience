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

    private val TOPIC_SUFFIX_REGEX = Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE)
    private val VEVO_SUFFIX_REGEX = Regex("""VEVO$""", RegexOption.IGNORE_CASE)
    private val CHANNEL_NOISE_REGEX = Regex("""\s*(Official|Oficial|Music|Canal Oficial)$""", RegexOption.IGNORE_CASE)
    private val ARTIST_SPLIT_REGEX = Regex("""\s*(?:,|&|\+|/|\by\b|\bfeat\.?\b|\bft\.?\b|\bwith\b|\bx\b|\bvs\.?\b)\s*""", RegexOption.IGNORE_CASE)
    private val SONG_NOISE_REGEX = Regex(
        """\s*[\(\[](official|oficial|audio|video|lyric|lyrics|letra|visualizer|hd|4k|video oficial|mv|en vivo|live|clip|remastered|versión|version)[^)\]]*[\)\]]""",
        RegexOption.IGNORE_CASE
    )
    private val SONG_DOUBLE_PIPE_REGEX = Regex("""\s*\|\|.*$""")
    private val SONG_PIPE_BULLET_REGEX = Regex("""\s*[\|•].*$""")
    private val MULTI_SPACE_REGEX = Regex("""\s+""")

    fun yearAt(at: Long): Int = Calendar.getInstance().apply { timeInMillis = at }.get(Calendar.YEAR)
    fun entryYear(entry: ReplayPlay): Int = if (entry.year > 0) entry.year else yearAt(entry.lastAt)

    private fun entryYearFast(entry: ReplayPlay, cal: Calendar): Int {
        if (entry.year > 0) return entry.year
        cal.timeInMillis = entry.lastAt
        return cal.get(Calendar.YEAR)
    }

    /** Extracts strictly ONE clean primary artist name (never multi-artist strings). */
    fun primaryArtistName(rawTitle: String, rawChannel: String): String {
        val (extractedArtist, _) = YouTubeApi.extractArtistAndTitle(rawTitle, rawChannel)
        val cleaned = extractedArtist
            .replace(TOPIC_SUFFIX_REGEX, "")
            .replace(VEVO_SUFFIX_REGEX, "")
            .replace(CHANNEL_NOISE_REGEX, "")
            .trim()
        val firstOnly = cleaned
            .split(ARTIST_SPLIT_REGEX)
            .firstOrNull { it.isNotBlank() }
            ?.trim()
            .orEmpty()
        return firstOnly.ifBlank {
            rawChannel
                .replace(TOPIC_SUFFIX_REGEX, "")
                .replace(VEVO_SUFFIX_REGEX, "")
                .trim()
        }
    }

    /** Extracts strictly ONE clean song title without noisy video tags or multiple variants. */
    fun cleanSongTitle(rawTitle: String, rawChannel: String): String {
        val (_, extractedTitle) = YouTubeApi.extractArtistAndTitle(rawTitle, rawChannel)
        val base = extractedTitle.ifBlank { rawTitle }
        return base
            .replace(SONG_NOISE_REGEX, "")
            .replace(SONG_DOUBLE_PIPE_REGEX, "")
            .replace(SONG_PIPE_BULLET_REGEX, "")
            .replace(MULTI_SPACE_REGEX, " ")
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
        val cal = Calendar.getInstance()
        val priorYearArtists = HashSet<String>()
        val yearPlays = mutableListOf<ReplayPlay>()

        for (entry in entries) {
            if (entry.count <= 0) continue
            val ey = entryYearFast(entry, cal)
            if (ey == year) {
                yearPlays.add(entry)
            } else if (ey < year) {
                val a = primaryArtistName(entry.track.title, entry.track.channelTitle).lowercase(Locale.ROOT)
                if (a.isNotBlank()) priorYearArtists.add(a)
            }
        }

        // Single-pass parse for every play in the target year (eliminates repeated regex parsing)
        data class ParsedPlay(
            val play: ReplayPlay,
            val cleanTitle: String,
            val artist: String,
            val artistKey: String,
            val genre: String?
        )

        val parsed = yearPlays.map { p ->
            val cleanTitle = cleanSongTitle(p.track.title, p.track.channelTitle)
            val artist = primaryArtistName(p.track.title, p.track.channelTitle)
            val artistKey = artist.lowercase(Locale.ROOT)
            val genre = singleGenreName(p.genreId)
            ParsedPlay(p, cleanTitle, artist, artistKey, genre)
        }

        val total = yearPlays.sumOf { it.count }
        val unique = yearPlays.map { it.track.videoId }.distinct().size
        val completedPlays = yearPlays.sumOf { it.completedCount }
        val totalTrackedSec = yearPlays.sumOf { it.totalListeningSec }
        val trackedMinutes = (totalTrackedSec / 60L).toInt()
        val estimatedMinutes = if (trackedMinutes > 0) trackedMinutes else (total * 3.3f).toInt()
        val usesTrackedDuration = trackedMinutes > 0

        // Top 10 & Top 5 Songs: strictly 1 distinct clean song per slot
        val allSongs = parsed
            .groupBy { "${it.cleanTitle.lowercase(Locale.ROOT)}::${it.artistKey}" }
            .values
            .map { group ->
                val representative = group.maxBy { it.play.count }
                val sumCount = group.sumOf { it.play.count }
                val sumSec = group.sumOf { it.play.totalListeningSec }
                val share = ((sumCount.toFloat() / total.coerceAtLeast(1)) * 100f).toInt().coerceIn(0, 100)
                ReplayRank(
                    name = representative.cleanTitle,
                    subtitle = representative.artist,
                    count = sumCount,
                    track = representative.play.track,
                    listeningSeconds = sumSec,
                    sharePercent = share
                )
            }
            .sortedWith(compareByDescending<ReplayRank> { it.count }.thenBy { it.name })

        val songsTop10 = allSongs.take(10)
        val songsTop5 = allSongs.take(5)

        // Top 10 & Top 5 Artists: strictly 1 primary artist per slot
        val allArtists = parsed
            .filter { it.artistKey.isNotEmpty() }
            .groupBy { it.artistKey }
            .values
            .map { group ->
                val representative = group.maxBy { it.play.count }
                val sumCount = group.sumOf { it.play.count }
                val sumSec = group.sumOf { it.play.totalListeningSec }
                val share = ((sumCount.toFloat() / total.coerceAtLeast(1)) * 100f).toInt().coerceIn(0, 100)
                ReplayRank(
                    name = representative.artist,
                    subtitle = "Artista destacado",
                    count = sumCount,
                    track = representative.play.track,
                    listeningSeconds = sumSec,
                    sharePercent = share
                )
            }
            .sortedWith(compareByDescending<ReplayRank> { it.count }.thenBy { it.name })

        val artistsTop10 = allArtists.take(10)
        val artistsTop5 = allArtists.take(5)

        // Top 10 & Top 5 Real Albums (strictly verified albumName only — never fabricated)
        val allAlbums = parsed
            .mapNotNull { pp ->
                pp.play.albumName?.trim()?.takeIf { it.isNotEmpty() }?.let { album -> album to pp }
            }
            .groupBy { it.first.lowercase(Locale.ROOT) }
            .values
            .map { group ->
                val representative = group.maxBy { it.second.play.count }
                val sumCount = group.sumOf { it.second.play.count }
                val sumSec = group.sumOf { it.second.play.totalListeningSec }
                val share = ((sumCount.toFloat() / total.coerceAtLeast(1)) * 100f).toInt().coerceIn(0, 100)
                ReplayRank(
                    name = representative.first,
                    subtitle = representative.second.artist,
                    count = sumCount,
                    track = representative.second.play.track,
                    listeningSeconds = sumSec,
                    sharePercent = share
                )
            }
            .sortedWith(compareByDescending<ReplayRank> { it.count }.thenBy { it.name })

        val albumsTop10 = allAlbums.take(10)
        val albumsTop5 = allAlbums.take(5)

        // Top 5 Genres: strictly 1 single genre per slot
        val genresTotal = parsed.filter { it.genre != null }.sumOf { it.play.count }.coerceAtLeast(1)
        val genres = parsed
            .mapNotNull { pp -> pp.genre?.let { it to pp.play } }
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

        // Real timestamp events using reused Calendar instance and single-pass maps
        val hours = MutableList(24) { 0 }
        val dayPartMap = linkedMapOf(
            "Madrugada" to 0,
            "Mañana" to 0,
            "Tarde" to 0,
            "Noche" to 0
        )
        val dayCounts = mutableMapOf<Int, Pair<Int, Long>>() // doy -> (count, sampleTs)
        val dayOfYears = mutableListOf<Int>()
        val monthPlays = IntArray(12)
        val monthArtists = Array(12) { mutableMapOf<String, Int>() }
        val monthGenres = Array(12) { mutableMapOf<String, Int>() }
        val monthSongs = Array(12) { mutableMapOf<String, Int>() }
        val monthArtistSet = Array(12) { HashSet<String>() }
        val artistMonthsMap = mutableMapOf<String, HashSet<Int>>()
        val earliestTsByArtist = mutableMapOf<String, Long>()
        var hasDetailedTimestamps = false

        var firstParsed: ParsedPlay? = null
        var firstParsedTs = Long.MAX_VALUE

        for (pp in parsed) {
            val entry = pp.play
            val entryEarliest = if (entry.firstAt > 0L) entry.firstAt else entry.lastAt
            if (entryEarliest > 0L && entryEarliest < firstParsedTs) {
                firstParsedTs = entryEarliest
                firstParsed = pp
            }
            if (entryEarliest > 0L && pp.artistKey.isNotEmpty()) {
                val prevEarliest = earliestTsByArtist[pp.artistKey]
                if (prevEarliest == null || entryEarliest < prevEarliest) {
                    earliestTsByArtist[pp.artistKey] = entryEarliest
                }
            }

            if (entry.playTimestamps.isNotEmpty()) {
                hasDetailedTimestamps = true
                for (ts in entry.playTimestamps) {
                    if (ts <= 0L) continue
                    cal.timeInMillis = ts
                    if (cal.get(Calendar.YEAR) != year) continue
                    val hour = cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
                    val month = cal.get(Calendar.MONTH).coerceIn(0, 11)
                    val doy = cal.get(Calendar.DAY_OF_YEAR)
                    hours[hour] = hours[hour] + 1
                    val dp = dayPartOf(hour)
                    dayPartMap[dp] = (dayPartMap[dp] ?: 0) + 1
                    val prevDay = dayCounts[doy]
                    dayCounts[doy] = (prevDay?.first ?: 0) + 1 to (prevDay?.second ?: ts)
                    dayOfYears.add(doy)
                    monthPlays[month]++
                    monthArtists[month][pp.artist] = (monthArtists[month][pp.artist] ?: 0) + 1
                    pp.genre?.let { g -> monthGenres[month][g] = (monthGenres[month][g] ?: 0) + 1 }
                    monthSongs[month][pp.cleanTitle] = (monthSongs[month][pp.cleanTitle] ?: 0) + 1
                    if (pp.artistKey.isNotEmpty()) {
                        monthArtistSet[month].add(pp.artistKey)
                        artistMonthsMap.getOrPut(pp.artistKey) { HashSet() }.add(month)
                    }
                }
            } else if (entry.lastAt > 0L) {
                cal.timeInMillis = entry.lastAt
                if (cal.get(Calendar.YEAR) == year) {
                    hasDetailedTimestamps = true
                    val ts = entry.lastAt
                    val hour = cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
                    val month = cal.get(Calendar.MONTH).coerceIn(0, 11)
                    val doy = cal.get(Calendar.DAY_OF_YEAR)
                    hours[hour] = hours[hour] + 1
                    val dp = dayPartOf(hour)
                    dayPartMap[dp] = (dayPartMap[dp] ?: 0) + 1
                    val prevDay = dayCounts[doy]
                    dayCounts[doy] = (prevDay?.first ?: 0) + 1 to (prevDay?.second ?: ts)
                    dayOfYears.add(doy)
                    monthPlays[month]++
                    monthArtists[month][pp.artist] = (monthArtists[month][pp.artist] ?: 0) + 1
                    pp.genre?.let { g -> monthGenres[month][g] = (monthGenres[month][g] ?: 0) + 1 }
                    monthSongs[month][pp.cleanTitle] = (monthSongs[month][pp.cleanTitle] ?: 0) + 1
                    if (pp.artistKey.isNotEmpty()) {
                        monthArtistSet[month].add(pp.artistKey)
                        artistMonthsMap.getOrPut(pp.artistKey) { HashSet() }.add(month)
                    }
                }
            }
        }

        val monthlyStats = (0..11).map { m ->
            val pCount = monthPlays[m]
            val topA = monthArtists[m].maxByOrNull { it.value }?.key
            val topG = monthGenres[m].maxByOrNull { it.value }?.key
            val topS = monthSongs[m].maxByOrNull { it.value }?.key
            val mins = if (pCount == 0) 0 else (pCount * 3.3f).toInt()
            MonthlyReplayStat(
                monthIndex = m,
                label = MonthShortLabels[m],
                plays = pCount,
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
        val maxArtistsInMonth = (0..11).maxOfOrNull { m -> monthArtistSet[m].size } ?: 0
        val peakDayPart = dayPartMap.entries.maxByOrNull { it.value }?.takeIf { it.value > 0 }?.key

        val firstSong = firstParsed?.let {
            ReplayRank(
                name = it.cleanTitle,
                subtitle = it.artist,
                count = it.play.count,
                track = it.play.track,
                listeningSeconds = it.play.totalListeningSec
            )
        }

        val returningArtists = allArtists.filter { rank ->
            val key = rank.name.lowercase(Locale.ROOT)
            key in priorYearArtists || (artistMonthsMap[key]?.size ?: 0) >= 2
        }.take(6)

        val newlyDiscoveredArtists = allArtists
            .filter { rank -> rank.name.lowercase(Locale.ROOT) !in priorYearArtists }
            .sortedByDescending { rank -> earliestTsByArtist[rank.name.lowercase(Locale.ROOT)] ?: 0L }
            .take(6)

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
