package com.example.data

import com.example.R
import java.util.Calendar
import kotlin.math.abs

/**
 * Clean catalog with ZERO fake/sample songs, artists, albums, or playlists.
 * All music displayed across Home, Explore, Radio, Search, and Genres comes
 * from real licensed YouTube Data API v3 feeds, the user's connected YouTube
 * account (OAuth youtube.force-ssl), or local audio files imported by the user.
 */
object Catalog {
    val avatarRes: Int = R.drawable.cover_avatar

    val artists: List<Artist> = emptyList()
    val albums: List<Album> = emptyList()
    val tracks: List<Track> = emptyList()

    val genres: List<Genre> = listOf(
        Genre("reggaeton", "Reggaetón", "#8C2B32"),
        Genre("trap", "Trap", "#5B1E49"),
        Genre("latina", "Música latina", "#9E4614"),
        Genre("pop", "Pop", "#1B4650"),
        Genre("hiphop", "Hip-hop", "#1C3F80"),
        Genre("electronica", "Electrónica", "#3F2870"),
        Genre("rnb", "R&B", "#6A1D14"),
        Genre("urbano", "Urbano", "#7A1C4D"),
        Genre("rock", "Rock", "#2F4A3A"),
        Genre("alternativa", "Alternativa", "#3A4048"),
        Genre("indie", "Indie", "#4B4B50"),
        Genre("folk", "Folk", "#7A3A12"),
        Genre("instrumental", "Instrumental", "#2D3B3E")
    )

    val editorial: List<Playlist> = emptyList()
    val radioStations: List<RadioStation> = emptyList()
    val trendingIds: List<String> = emptyList()
    val defaultPlaylists: List<Playlist> = emptyList()

    fun defaultHistory(now: Long = System.currentTimeMillis()): List<HistoryEntry> = emptyList()

    private val genreById = genres.associateBy { it.id }

    fun getArtist(id: String?): Artist? = null
    fun getAlbum(id: String?): Album? = null
    fun getGenre(id: String?): Genre? = id?.let { genreById[it] }
    fun getTrack(id: String?, localTracks: List<Track> = emptyList()): Track? {
        if (id == null) return null
        return localTracks.firstOrNull { it.id == id }
    }

    fun albumOf(track: Track): Album? = null
    fun coverResOf(track: Track): Int = R.drawable.cover_grafito
    fun tintOf(track: Track): String = "#2B2B30"
    fun artistNames(track: Track): String = track.localArtist?.takeIf { it.isNotBlank() } ?: "Archivo local"

    fun albumTracks(albumId: String): List<Track> = emptyList()
    fun artistTracks(artistId: String): List<Track> = emptyList()
    fun artistAlbums(artistId: String): List<Album> = emptyList()
    fun genreTracks(genreId: String): List<Track> = emptyList()

    fun sampleLyricsFor(trackId: String): LyricsResult? = null

    fun formatTime(seconds: Int): String {
        val s = seconds.coerceAtLeast(0)
        return "%d:%02d".format(s / 60, s % 60)
    }

    fun totalLabel(ids: List<String>, localTracks: List<Track> = emptyList()): String {
        val total = ids.sumOf { getTrack(it, localTracks)?.duration ?: 0 }
        val h = total / 3600
        val m = ((total % 3600) / 60.0).toInt()
        return if (h > 0) "$h h $m min" else "$m min"
    }

    fun search(query: String, localTracks: List<Track> = emptyList(), userPlaylists: List<Playlist> = emptyList()): SearchResults {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return SearchResults()
        val allTracks = (localTracks + tracks).distinctBy { it.id }
        return SearchResults(
            tracks = allTracks.filter { it.title.lowercase().contains(q) || artistNames(it).lowercase().contains(q) },
            albums = albums.filter { it.title.lowercase().contains(q) },
            artists = artists.filter { it.name.lowercase().contains(q) },
            playlists = userPlaylists.filter { it.title.lowercase().contains(q) || it.description.lowercase().contains(q) },
            genres = genres.filter { it.name.lowercase().contains(q) }
        )
    }

    fun formatMiles(n: Long): String {
        return abs(n).toString().reversed().chunked(3).joinToString(".").reversed()
    }

    fun timeAgo(at: Long, now: Long = System.currentTimeMillis()): String {
        val min = ((now - at) / 60_000L).coerceAtLeast(0L)
        if (min < 1L) return "ahora"
        if (min < 60L) return "hace $min min"
        val h = min / 60L
        if (h < 24L) return "hace $h h"
        val d = h / 24L
        return if (d == 1L) "ayer" else "hace $d días"
    }

    fun isReplaySeasonActive(): Boolean {
        val cal = Calendar.getInstance()
        val month = cal.get(Calendar.MONTH)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return month == Calendar.DECEMBER || (month == Calendar.JANUARY && day == 1)
    }

    fun replaySeasonLabel(): String {
        return if (isReplaySeasonActive()) {
            "REPLAY 2026 disponible hasta el 1 de enero"
        } else {
            "Edición anterior · Nueva temporada disponible el 1 de diciembre"
        }
    }
}
