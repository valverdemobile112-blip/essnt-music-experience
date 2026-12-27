package com.example.data

import androidx.annotation.DrawableRes
import kotlinx.serialization.Serializable

data class Artist(
    val id: String,
    val name: String,
    val genre: String,
    val listeners: String,
    val bio: String,
    val albumId: String,
    val emerging: Boolean = false
)

data class Album(
    val id: String,
    val title: String,
    val artistId: String,
    val year: Int,
    val kind: String, // Álbum | Sencillo | EP
    @DrawableRes val coverRes: Int,
    val tintHex: String
)

@Serializable
data class Track(
    val id: String,
    val title: String,
    val artistIds: List<String>,
    val albumId: String,
    val duration: Int,
    val explicit: Boolean = false,
    val localUri: String? = null,
    val localArtist: String? = null,
    val localAlbum: String? = null
)

data class Genre(
    val id: String,
    val name: String,
    val tintHex: String
)

@Serializable
data class Playlist(
    val id: String,
    val title: String,
    val description: String,
    val owner: String,
    val trackIds: List<String>,
    val editorial: Boolean = false
)

data class RadioStation(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String, // Emisora | Género | Personalizada | Artista
    val tintHex: String,
    val trackIds: List<String>,
    val artistId: String? = null,
    @DrawableRes val coverRes: Int? = null
)

@Serializable
data class LyricLine(
    val at: Float,
    val text: String
)

@Serializable
data class LyricsResult(
    val synced: List<LyricLine>? = null,
    val plain: String? = null,
    val source: String = "Muestra"
)

@Serializable
data class HistoryEntry(
    val id: String,
    val at: Long
)

@Serializable
data class UserAccount(
    val id: String,
    val name: String,
    val handle: String,
    val email: String,
    val isCurrent: Boolean = false
)

enum class RepeatMode { OFF, ALL, ONE }

@Serializable
data class UpdateManifest(
    val version: String,
    val versionCode: Int,
    val runtimeVersion: String,
    val releaseChannel: String,
    val releaseDate: String,
    val sizeLabel: String,
    val summary: String,
    val changelog: List<String>,
    val apkUrl: String? = null,
    val sha256: String? = null,
    val mandatory: Boolean = false
)

@Serializable
data class PersistedState(
    val queue: List<String> = listOf("neon-1", "calle-2", "marea-1", "vidrio-2", "rojo-1", "ambar-1"),
    val index: Int = 0,
    val position: Int = 42,
    val shuffle: Boolean = false,
    val repeat: String = "OFF",
    val autoplay: Boolean = true,
    val playbackSpeed: Float = 1f,
    val volume: Float = 0.8f,
    val source: String = "Mis gustos",
    val liked: List<String> = listOf("neon-1", "marea-1", "vidrio-2", "calle-1", "rojo-1", "ambar-2", "grafito-3"),
    val savedAlbums: List<String> = listOf("marea", "vidrio", "calle"),
    val followed: List<String> = listOf("kairo", "lia", "novak", "mila"),
    val playlists: List<Playlist> = emptyList(),
    val history: List<HistoryEntry> = emptyList(),
    val searchHistory: List<String> = listOf("KAIRO", "Marea Baja", "Neón Sur"),
    val stationHistory: List<String> = listOf("rad-essnt-1", "rad-nocturna"),
    val localTracks: List<Track> = emptyList(),
    val sample: Boolean = true,
    val seconds: Long = 1429L * 60L,
    val settings: Map<String, String> = emptyMap(),
    val accounts: List<UserAccount> = emptyList(),
    val currentAccountId: String? = null,
    val dismissedUpdateVersion: String? = null,
    val lastUpdateCheck: String = "Nunca comprobado",
    val lastUpdatedDate: String = "27 dic 2026"
)

data class SearchResults(
    val tracks: List<Track> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val genres: List<Genre> = emptyList()
)

data class ToastMessage(
    val message: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
    val id: Long = System.currentTimeMillis()
)
