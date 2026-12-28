package com.example.core

import com.example.data.HistoryEntry
import com.example.data.Track
import com.example.data.YouTubeTrack
import java.util.Locale

data class SmartLibraryIssue(
    val trackId: String,
    val title: String,
    val artist: String,
    val isLocal: Boolean,
    val isDuplicate: Boolean,
    val isIncomplete: Boolean,
    val reason: String
)

data class SmartLibraryReport(
    val totalTracks: Int = 0,
    val duplicateLocalCount: Int = 0,
    val duplicateYtCount: Int = 0,
    val incompleteCount: Int = 0,
    val issues: List<SmartLibraryIssue> = emptyList()
)

object SmartLibraryAnalyzer {
    private fun normalize(value: String): String =
        value.lowercase(Locale.ROOT)
            .replace(Regex("""[\(\[][^)\]]*[\)\]]"""), "")
            .replace(Regex("""[^a-z0-9áéíóúñü]+"""), " ")
            .trim()

    fun analyze(
        localTracks: List<Track>,
        ytTracks: List<YouTubeTrack>
    ): SmartLibraryReport = EssntModuleRegistry.runSafely(
        moduleId = EssntModuleId.SMART_LIBRARY,
        fallback = SmartLibraryReport()
    ) {
        val issues = mutableListOf<SmartLibraryIssue>()

        val localBuckets = localTracks.groupBy { t ->
            "${normalize(t.title)}::${normalize(t.localArtist.orEmpty())}"
        }
        val duplicateLocalIds = localBuckets.values
            .filter { it.size > 1 }
            .flatMap { group -> group.drop(1).map { it.id } }
            .toSet()

        val ytByIdCounts = ytTracks.groupingBy { it.videoId }.eachCount()
        val ytBuckets = ytTracks.groupBy { y ->
            "${normalize(y.title)}::${normalize(y.channelTitle)}"
        }
        val duplicateYtIds = buildSet {
            ytTracks.forEach { y ->
                if ((ytByIdCounts[y.videoId] ?: 0) > 1) add(y.videoId)
            }
            ytBuckets.values
                .filter { it.size > 1 }
                .forEach { group -> group.drop(1).forEach { add(it.videoId) } }
        }

        var incomplete = 0

        for (track in localTracks) {
            val isDup = track.id in duplicateLocalIds
            val missingArtist = track.localArtist.isNullOrBlank() || track.localArtist.equals("Archivo local", true)
            val missingAlbum = track.localAlbum.isNullOrBlank() || track.localAlbum.equals("Música local", true)
            val badDuration = track.duration <= 0
            val isInc = missingArtist || missingAlbum || badDuration
            if (isInc) incomplete++
            if (isDup || isInc) {
                val reasons = buildList {
                    if (isDup) add("Posible duplicado")
                    if (missingArtist) add("Sin artista")
                    if (missingAlbum) add("Sin álbum")
                    if (badDuration) add("Duración desconocida")
                }
                issues.add(
                    SmartLibraryIssue(
                        trackId = track.id,
                        title = track.title,
                        artist = track.localArtist ?: "Desconocido",
                        isLocal = true,
                        isDuplicate = isDup,
                        isIncomplete = isInc,
                        reason = reasons.joinToString(" · ")
                    )
                )
            }
        }

        for (yt in ytTracks.distinctBy { it.videoId }) {
            val isDup = yt.videoId in duplicateYtIds
            val missingChannel = yt.channelTitle.isBlank() || yt.channelTitle.equals("YouTube", true)
            val missingThumb = yt.thumbnailUrl.isNullOrBlank()
            val isInc = missingChannel || missingThumb
            if (isInc) incomplete++
            if (isDup || isInc) {
                val reasons = buildList {
                    if (isDup) add("Posible duplicado")
                    if (missingChannel) add("Sin artista/canal")
                    if (missingThumb) add("Sin portada")
                }
                issues.add(
                    SmartLibraryIssue(
                        trackId = yt.videoId,
                        title = yt.title,
                        artist = yt.channelTitle,
                        isLocal = false,
                        isDuplicate = isDup,
                        isIncomplete = isInc,
                        reason = reasons.joinToString(" · ")
                    )
                )
            }
        }

        SmartLibraryReport(
            totalTracks = localTracks.size + ytTracks.distinctBy { it.videoId }.size,
            duplicateLocalCount = duplicateLocalIds.size,
            duplicateYtCount = duplicateYtIds.size,
            incompleteCount = incomplete,
            issues = issues
        )
    }

    fun removeDuplicateLocalTracks(localTracks: List<Track>): Pair<List<Track>, Int> {
        val seenKeys = mutableSetOf<String>()
        val kept = mutableListOf<Track>()
        var removed = 0
        for (track in localTracks) {
            val key = "${normalize(track.title)}::${normalize(track.localArtist.orEmpty())}"
            if (seenKeys.add(key)) {
                kept.add(track)
            } else {
                removed++
            }
        }
        return kept to removed
    }
}

enum class StatsPeriod(val label: String, val windowMs: Long?) {
    DAYS_7("7 días", 7L * 24L * 60L * 60L * 1000L),
    DAYS_30("30 días", 30L * 24L * 60L * 60L * 1000L),
    ALL("Todo", null)
}

data class StatEntry(
    val label: String,
    val subtitle: String,
    val count: Int
)

data class ListeningStatsSummary(
    val period: StatsPeriod,
    val totalPlays: Int = 0,
    val totalMinutes: Long = 0L,
    val uniqueArtists: Int = 0,
    val topTracks: List<StatEntry> = emptyList(),
    val topArtists: List<StatEntry> = emptyList()
)

object ListeningStatsCalculator {
    fun calculate(
        period: StatsPeriod,
        localHistory: List<HistoryEntry>,
        localTracks: List<Track>,
        ytHistory: List<YouTubeTrack>,
        totalSeconds: Long,
        nowMs: Long = System.currentTimeMillis()
    ): ListeningStatsSummary = EssntModuleRegistry.runSafely(
        moduleId = EssntModuleId.STATS,
        fallback = ListeningStatsSummary(period)
    ) {
        val cutoff = period.windowMs?.let { nowMs - it } ?: Long.MIN_VALUE
        val filteredLocal = localHistory.filter { it.at >= cutoff }
        val localById = localTracks.associateBy { it.id }

        val trackCounts = mutableMapOf<String, Pair<String, Int>>()
        val artistCounts = mutableMapOf<String, Int>()

        for (entry in filteredLocal) {
            val t = localById[entry.id] ?: continue
            val artist = t.localArtist?.takeIf { it.isNotBlank() } ?: "Archivo local"
            val prev = trackCounts[t.title]
            trackCounts[t.title] = artist to ((prev?.second ?: 0) + 1)
            artistCounts[artist] = (artistCounts[artist] ?: 0) + 1
        }

        val ytSample = when (period) {
            StatsPeriod.DAYS_7 -> ytHistory.take(15)
            StatsPeriod.DAYS_30 -> ytHistory.take(30)
            StatsPeriod.ALL -> ytHistory
        }
        for (yt in ytSample) {
            val artist = yt.channelTitle.ifBlank { "YouTube" }
            val prev = trackCounts[yt.title]
            trackCounts[yt.title] = artist to ((prev?.second ?: 0) + 1)
            artistCounts[artist] = (artistCounts[artist] ?: 0) + 1
        }

        val topTracks = trackCounts.entries
            .sortedByDescending { it.value.second }
            .take(6)
            .map { StatEntry(label = it.key, subtitle = it.value.first, count = it.value.second) }

        val topArtists = artistCounts.entries
            .sortedByDescending { it.value }
            .take(6)
            .map { StatEntry(label = it.key, subtitle = "Artista / canal", count = it.value) }

        ListeningStatsSummary(
            period = period,
            totalPlays = filteredLocal.size + ytSample.size,
            totalMinutes = (totalSeconds / 60L).coerceAtLeast(0L),
            uniqueArtists = artistCounts.size,
            topTracks = topTracks,
            topArtists = topArtists
        )
    }
}
