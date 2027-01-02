package com.example.data

import java.text.Normalizer
import java.util.Locale

data class SmartHomeContextSummary(
    val topArtist: String?,
    val topGenre: String?,
    val trackedMinutes: Int,
    val continueTrack: YouTubeTrack?,
    val recentCount: Int
)

/**
 * Pure, deterministic helpers for Smart Queue ranking, Smart Home real-context summaries,
 * and typo-tolerant local search suggestions. Uses only real user data — zero fabricated items.
 */
object SmartQueueEngine {
    private val diacriticsRegex = Regex("""\p{InCombiningDiacriticalMarks}+""")

    private fun norm(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD)
            .replace(diacriticsRegex, "")
            .lowercase(Locale.ROOT)
            .trim()

    /**
     * Suggests up to [limit] deduplicated YouTube tracks tailored to the user's active track,
     * listening history, and home charts, excluding anything already in [activeQueue].
     */
    fun buildSmartQueueSuggestions(
        activeTrack: YouTubeTrack?,
        activeQueue: List<YouTubeTrack>,
        history: List<YouTubeTrack>,
        homeCharts: List<YouTubeTrack>,
        liked: List<YouTubeTrack>,
        limit: Int = 6
    ): List<YouTubeTrack> {
        val excludedIds = HashSet<String>(activeQueue.size + 4)
        activeTrack?.let { excludedIds.add(it.videoId) }
        activeQueue.forEach { excludedIds.add(it.videoId) }

        val targetArtist = activeTrack?.let {
            norm(ReplayStats.primaryArtistName(it.title, it.channelTitle))
        }.orEmpty()
        val targetGenre = activeTrack?.let {
            val (artist, title) = YouTubeApi.extractArtistAndTitle(it.title, it.channelTitle)
            norm(ReplayStats.classifyGenre(artist, title).orEmpty())
        }.orEmpty()

        val likedIds = liked.map { it.videoId }.toSet()
        val recentArtists = history.take(16).map {
            norm(ReplayStats.primaryArtistName(it.title, it.channelTitle))
        }.filter { it.length >= 2 }.toSet()

        val pool = (liked + history + homeCharts)
            .distinctBy { it.videoId }
            .filter { it.videoId.isNotBlank() && it.videoId !in excludedIds }

        return pool
            .map { candidate ->
                val (cArt, cTitle) = YouTubeApi.extractArtistAndTitle(candidate.title, candidate.channelTitle)
                val cArtist = norm(ReplayStats.primaryArtistName(candidate.title, candidate.channelTitle))
                val cGenre = norm(ReplayStats.classifyGenre(cArt, cTitle).orEmpty())
                var score = 0
                if (targetArtist.isNotEmpty() && cArtist == targetArtist) score += 50
                if (targetGenre.isNotEmpty() && targetGenre != "otro" && cGenre == targetGenre) score += 28
                if (cArtist in recentArtists) score += 18
                if (candidate.videoId in likedIds) score += 12
                candidate to score
            }
            .sortedByDescending { it.second }
            .map { it.first }
            .take(limit.coerceAtLeast(1))
    }

    /**
     * Builds an honest contextual summary for Smart Home strictly from recorded listening state.
     */
    fun buildSmartHomeSummary(
        ytHistory: List<YouTubeTrack>,
        replayPlays: List<ReplayPlay>
    ): SmartHomeContextSummary {
        val continueTrack = ytHistory.firstOrNull { it.videoId.isNotBlank() }
        val totalSeconds = replayPlays.sumOf { it.totalListeningSec.coerceAtLeast(0L) }
        val trackedMinutes = (totalSeconds / 60L).toInt()

        val artistSeconds = LinkedHashMap<String, Long>()
        val genreSeconds = LinkedHashMap<String, Long>()
        for (entry in replayPlays) {
            val weight = entry.totalListeningSec.coerceAtLeast(1L)
            val artist = ReplayStats.primaryArtistName(entry.track.title, entry.track.channelTitle)
            if (artist.length >= 2 && !artist.equals("Desconocido", ignoreCase = true)) {
                artistSeconds[artist] = (artistSeconds[artist] ?: 0L) + weight
            }
            val (eArt, eTitle) = YouTubeApi.extractArtistAndTitle(entry.track.title, entry.track.channelTitle)
            val genre = ReplayStats.classifyGenre(eArt, eTitle).orEmpty()
            if (genre.isNotBlank() && !genre.equals("Otro", ignoreCase = true)) {
                genreSeconds[genre] = (genreSeconds[genre] ?: 0L) + weight
            }
        }
        val topArtist = artistSeconds.maxByOrNull { it.value }?.key
            ?: continueTrack?.let { ReplayStats.primaryArtistName(it.title, it.channelTitle) }
                ?.takeIf { it.length >= 2 && !it.equals("Desconocido", ignoreCase = true) }
        val topGenre = genreSeconds.maxByOrNull { it.value }?.key

        return SmartHomeContextSummary(
            topArtist = topArtist,
            topGenre = topGenre,
            trackedMinutes = trackedMinutes,
            continueTrack = continueTrack,
            recentCount = ytHistory.distinctBy { it.videoId }.size
        )
    }

    /**
     * Fast, accent-insensitive suggestions combining real search history, recently played
     * artists, and catalog genres.
     */
    fun buildSearchSuggestions(
        query: String,
        historyQueries: List<String>,
        recentTracks: List<YouTubeTrack>,
        genreNames: List<String>,
        limit: Int = 8
    ): List<String> {
        val nq = norm(query)
        val candidates = LinkedHashSet<String>()
        historyQueries.forEach { if (it.isNotBlank()) candidates.add(it.trim()) }
        recentTracks.take(20).forEach {
            val artist = ReplayStats.primaryArtistName(it.title, it.channelTitle)
            if (artist.length in 2..32 && !artist.equals("Desconocido", ignoreCase = true)) {
                candidates.add(artist)
            }
        }
        genreNames.forEach { if (it.isNotBlank()) candidates.add(it.trim()) }

        if (nq.isBlank()) return candidates.take(limit)

        return candidates
            .mapNotNull { label ->
                val nl = norm(label)
                if (nl == nq) return@mapNotNull null
                val score = when {
                    nl.startsWith(nq) -> 100
                    nl.split(" ").any { it.startsWith(nq) } -> 80
                    nl.contains(nq) -> 60
                    isSubsequenceMatch(nq, nl) && nq.length >= 3 -> 35
                    else -> return@mapNotNull null
                }
                label to score
            }
            .sortedByDescending { it.second }
            .map { it.first }
            .take(limit)
    }

    private fun isSubsequenceMatch(needle: String, haystack: String): Boolean {
        var i = 0
        for (ch in haystack) {
            if (i < needle.length && ch == needle[i]) i++
            if (i == needle.length) return true
        }
        return false
    }
}
