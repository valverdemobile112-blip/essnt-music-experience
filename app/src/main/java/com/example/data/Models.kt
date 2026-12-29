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
    val editorial: Boolean = false,
    val ytTracks: List<YouTubeTrack> = emptyList()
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
data class AvatarConfig(
    val style: String = "monogram",
    val gradientIndex: Int = 0,
    val iconKey: String = "music",
    val photoUri: String? = null
)

@Serializable
data class UserAccount(
    val id: String,
    val name: String,
    val firstName: String = "",
    val lastName: String = "",
    val handle: String,
    val email: String,
    val avatar: AvatarConfig = AvatarConfig(),
    val isCurrent: Boolean = false
)

/** One song the user played from YouTube, with how many times, for the yearly Replay rankings. */
@Serializable
data class ReplayPlay(
    val track: YouTubeTrack,
    val count: Int = 1,
    val lastAt: Long = 0L,
    val genreId: String? = null,
    val year: Int = 0,
    val albumName: String? = null,
    val firstAt: Long = 0L,
    val playTimestamps: List<Long> = emptyList(),
    val totalListeningSec: Long = 0L,
    val durationSec: Int = 0,
    val completedCount: Int = 0
)

enum class RepeatMode { OFF, ALL, ONE }

enum class UpdateChannel(val key: String, val label: String) {
    STABLE("stable", "Estable"),
    BETA("beta", "Beta");

    companion object {
        fun fromKey(raw: String?): UpdateChannel =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: STABLE
    }
}

@Serializable
data class FlowSession(
    val id: String,
    val name: String,
    val mood: String = "Libre",
    val createdAtMs: Long = System.currentTimeMillis(),
    val localTrackIds: List<String> = emptyList(),
    val ytTracks: List<YouTubeTrack> = emptyList()
)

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
    val isPrerelease: Boolean = false,
    val mandatory: Boolean = false
)

@Serializable
enum class ApiProviderType(val label: String, val hint: String) {
    SPOTIFY("Spotify", "Bearer token o Client ID + Client Secret"),
    APPLE_MUSIC("Apple Music", "MusicKit Developer Token (JWT)"),
    YOUTUBE("YouTube Data API v3", "Clave de API de Google Cloud (AIza...)"),
    CUSTOM("Personalizada / Otra", "Endpoint HTTPS + API Key o Bearer Token")
}

@Serializable
data class DashboardApiConnection(
    val id: String,
    val provider: ApiProviderType,
    val name: String,
    val apiKeyOrToken: String,
    val secondarySecret: String = "",
    val baseUrl: String = "",
    val connected: Boolean = false,
    val verifying: Boolean = false,
    val statusDetail: String = "Sin comprobar",
    val lastCheckedAtMs: Long = 0L
)

@Serializable
data class DownloadedPlaylist(
    val id: String,
    val title: String,
    val owner: String,
    val description: String = "",
    val isYouTubePlaylist: Boolean = false,
    val downloadedAtMs: Long = System.currentTimeMillis(),
    val localTrackIds: List<String> = emptyList(),
    val localAudioPaths: Map<String, String> = emptyMap(),
    val ytTracks: List<YouTubeTrack> = emptyList(),
    val coverArtPaths: Map<String, String> = emptyMap(),
    val cachedLyricsCount: Int = 0,
    val sizeBytes: Long = 0L
) {
    val totalTrackCount: Int get() = localTrackIds.size + ytTracks.size
    val offlineAudioCount: Int get() = localAudioPaths.size
}

data class AppStorageStats(
    val downloadsBytes: Long = 0L,
    val cacheBytes: Long = 0L,
    val appDataBytes: Long = 0L,
    val totalBytes: Long = 0L
)

fun formatStorageBytes(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    if (safe == 0L) return "0 MB"
    val kb = safe / 1024.0
    val mb = safe / (1024.0 * 1024.0)
    val gb = safe / (1024.0 * 1024.0 * 1024.0)
    return when {
        gb >= 1.0 -> String.format(java.util.Locale.US, "%.2f GB", gb)
        mb >= 0.1 -> String.format(java.util.Locale.US, "%.1f MB", mb)
        kb >= 1.0 -> String.format(java.util.Locale.US, "%.0f KB", kb)
        else -> "$safe B"
    }
}

sealed interface PlaylistMenuTarget {
    data class Local(val playlistId: String) : PlaylistMenuTarget
    data class YouTube(
        val playlist: YouTubePlaylist,
        val tracks: List<YouTubeTrack>
    ) : PlaylistMenuTarget
}

@Serializable
data class PersistedState(
    val onboardingCompleted: Boolean = false,
    val firstName: String = "",
    val lastName: String = "",
    val favoriteGenres: List<String> = emptyList(),
    val favoriteArtists: List<String> = emptyList(),
    val avatar: AvatarConfig = AvatarConfig(),
    val queue: List<String> = emptyList(),
    val index: Int = 0,
    val position: Int = 0,
    val shuffle: Boolean = false,
    val repeat: String = "OFF",
    val autoplay: Boolean = true,
    val playbackSpeed: Float = 1f,
    val volume: Float = 1.0f,
    val source: String = "YouTube",
    val liked: List<String> = emptyList(),
    val savedAlbums: List<String> = emptyList(),
    val followed: List<String> = emptyList(),
    val followedArtists: List<String> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val downloadedPlaylists: List<DownloadedPlaylist> = emptyList(),
    val history: List<HistoryEntry> = emptyList(),
    val searchHistory: List<String> = emptyList(),
    val stationHistory: List<String> = emptyList(),
    val localTracks: List<Track> = emptyList(),
    val ytHistory: List<YouTubeTrack> = emptyList(),
    val ytLiked: List<YouTubeTrack> = emptyList(),
    val replayPlays: List<ReplayPlay> = emptyList(),
    val ytTokens: YouTubeTokenBundle? = null,
    val ytProfile: YouTubeAccountProfile? = null,
    val ytUserPlaylists: List<YouTubePlaylist> = emptyList(),
    val ytAccountLiked: List<YouTubeTrack> = emptyList(),
    val sample: Boolean = false,
    val seconds: Long = 0L,
    val settings: Map<String, String> = emptyMap(),
    val accounts: List<UserAccount> = emptyList(),
    val currentAccountId: String? = null,
    val dismissedUpdateVersion: String? = null,
    val customUpdateUrl: String? = null,
    val githubUpdateToken: String? = null,
    val updateChannel: String = "stable",
    val lastUpdateCheck: String = "Nunca comprobado",
    val lastUpdatedDate: String = "28 dic 2026",
    val flowSessions: List<FlowSession> = emptyList(),
    val disabledModules: List<String> = emptyList(),
    val dashboardApis: List<DashboardApiConnection> = emptyList()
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
