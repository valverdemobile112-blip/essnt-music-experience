package com.example.core

import com.example.BuildConfig
import com.example.data.AvatarConfig
import com.example.data.EssntUiState
import com.example.data.FlowSession
import com.example.data.Playlist
import com.example.data.YouTubeTrack
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class EssntBackupPayload(
    val schemaVersion: Int = 1,
    val appVersion: String = BuildConfig.VERSION_NAME,
    val createdAtMs: Long = System.currentTimeMillis(),
    val firstName: String = "",
    val lastName: String = "",
    val favoriteGenres: List<String> = emptyList(),
    val favoriteArtists: List<String> = emptyList(),
    val avatar: AvatarConfig = AvatarConfig(),
    val settings: Map<String, String> = emptyMap(),
    val playlists: List<Playlist> = emptyList(),
    val flowSessions: List<FlowSession> = emptyList(),
    val likedIds: List<String> = emptyList(),
    val ytLiked: List<YouTubeTrack> = emptyList(),
    val disabledModules: List<String> = emptyList()
)

/**
 * Safe backup serializer/deserializer.
 * Deliberately EXCLUDES all sensitive credentials, OAuth tokens, GitHub tokens, emails, and auth UIDs.
 */
object EssntBackupManager {
    private const val CURRENT_SCHEMA = 1
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private val forbiddenSettingSubstrings = listOf("token", "secret", "password", "credential", "apikey", "api_key")

    fun exportJson(state: EssntUiState): String {
        val safeSettings = state.settings.filterKeys { key ->
            val lower = key.lowercase()
            forbiddenSettingSubstrings.none { lower.contains(it) }
        }
        val payload = EssntBackupPayload(
            schemaVersion = CURRENT_SCHEMA,
            appVersion = BuildConfig.VERSION_NAME,
            createdAtMs = System.currentTimeMillis(),
            firstName = state.userFirstName,
            lastName = state.userLastName,
            favoriteGenres = state.favoriteGenres,
            favoriteArtists = state.favoriteArtists,
            avatar = state.userAvatar,
            settings = safeSettings,
            playlists = state.playlists,
            flowSessions = state.flowSessions,
            likedIds = state.liked,
            ytLiked = state.ytLiked.take(200),
            disabledModules = state.disabledModules.toList()
        )
        return json.encodeToString(payload)
    }

    fun parseBackup(rawJson: String): Result<EssntBackupPayload> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty() || trimmed.length > 5_000_000) {
            return Result.failure(IllegalArgumentException("Archivo de copia de seguridad vacío o demasiado grande."))
        }
        return runCatching {
            val parsed = json.decodeFromString<EssntBackupPayload>(trimmed)
            require(parsed.schemaVersion in 1..CURRENT_SCHEMA) {
                "Versión de copia no compatible (${parsed.schemaVersion})."
            }
            val safeSettings = parsed.settings.filterKeys { key ->
                val lower = key.lowercase()
                forbiddenSettingSubstrings.none { lower.contains(it) }
            }
            parsed.copy(
                firstName = parsed.firstName.take(60),
                lastName = parsed.lastName.take(60),
                favoriteGenres = parsed.favoriteGenres.take(20),
                favoriteArtists = parsed.favoriteArtists.take(20),
                settings = safeSettings,
                playlists = parsed.playlists.take(100),
                flowSessions = parsed.flowSessions.take(50),
                likedIds = parsed.likedIds.take(500),
                ytLiked = parsed.ytLiked.take(200),
                disabledModules = parsed.disabledModules.take(20)
            )
        }
    }
}
