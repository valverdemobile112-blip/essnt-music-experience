package com.example.data

import java.util.Calendar
import java.util.Locale

data class ReplayRank(val name: String, val count: Int, val track: YouTubeTrack)
data class ReplaySummary(
    val songs: List<ReplayRank>, val artists: List<ReplayRank>,
    val albums: List<ReplayRank>, val genres: List<ReplayRank>,
    val total: Int, val unique: Int
)

/** Rankings count playback starts recorded by ESSNT, not YouTube's account history. */
object ReplayStats {
    const val MAX_ENTRIES = 2000
    fun yearAt(at: Long): Int = Calendar.getInstance().apply { timeInMillis = at }.get(Calendar.YEAR)
    fun entryYear(entry: ReplayPlay): Int = if (entry.year > 0) entry.year else yearAt(entry.lastAt)

    fun record(current: List<ReplayPlay>, track: YouTubeTrack, at: Long,
               genreId: String?, enabled: Boolean): List<ReplayPlay> {
        if (!enabled) return current
        val year = yearAt(at)
        val previous = current.firstOrNull { it.track.videoId == track.videoId && entryYear(it) == year }
        val next = ReplayPlay(track, (previous?.count ?: 0) + 1, at,
            genreId ?: previous?.genreId, year, previous?.albumName)
        return (listOf(next) + current.filterNot {
            it.track.videoId == track.videoId && entryYear(it) == year
        }).take(MAX_ENTRIES)
    }

    fun summarize(entries: List<ReplayPlay>, year: Int): ReplaySummary {
        val plays = entries.filter { entryYear(it) == year && it.count > 0 }
        fun rank(key: (ReplayPlay) -> String?): List<ReplayRank> = plays
            .mapNotNull { p -> key(p)?.trim()?.takeIf { it.isNotEmpty() }?.let { it to p } }
            .groupBy { it.first.lowercase(Locale.ROOT) }
            .values.map { group ->
                val representative = group.maxBy { it.second.count }
                ReplayRank(representative.first, group.sumOf { it.second.count }, representative.second.track)
            }.sortedWith(compareByDescending<ReplayRank> { it.count }.thenBy { it.name }).take(5)
        return ReplaySummary(
            rank { it.track.title },
            rank { YouTubeApi.extractArtistAndTitle(it.track.title, it.track.channelTitle).first },
            rank { it.albumName },
            rank { Catalog.getGenre(it.genreId)?.name },
            plays.sumOf { it.count }, plays.map { it.track.videoId }.distinct().size
        )
    }
}
