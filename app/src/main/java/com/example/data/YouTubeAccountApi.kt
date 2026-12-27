package com.example.data

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom

@Serializable
data class YouTubeAccountProfile(
    val channelId: String,
    val title: String,
    val handle: String,
    val avatarUrl: String? = null
)

@Serializable
data class YouTubePlaylist(
    val id: String,
    val title: String,
    val description: String,
    val itemCount: Int,
    val thumbnailUrl: String? = null
)

@Serializable
data class YouTubeTokenBundle(
    val accessToken: String,
    val refreshToken: String? = null,
    val expiresAtMs: Long = System.currentTimeMillis() + 3500_000L
)

/**
 * Native Google OAuth 2.0 (PKCE) + YouTube Data API v3 account client for:
 * SCOPE: https://www.googleapis.com/auth/youtube.force-ssl
 *
 * Replaces the deprecated Colab `urn:ietf:wg:oauth:2.0:oob` console flow with
 * standard PKCE browser authorization using the app's custom redirect URI
 * (`com.aistudio.essntmusic.xqkwmr:/oauth2redirect`), plus optional direct
 * access-token/code paste fallback when the redirect URI isn't yet whitelisted.
 */
object YouTubeAccountApi {
    const val SCOPE_YOUTUBE_SSL = "https://www.googleapis.com/auth/youtube.force-ssl"
    const val REDIRECT_URI = "com.aistudio.essntmusic.xqkwmr:/oauth2redirect"
    private const val AUTH_ENDPOINT = "https://accounts.google.com/o/oauth2/v2/auth"
    private const val TOKEN_ENDPOINT = "https://oauth2.googleapis.com/token"
    private const val YT_API_BASE = "https://www.googleapis.com/youtube/v3"

    @Volatile
    private var pendingCodeVerifier: String? = null

    fun createAuthRequestUrl(clientId: String, loginHint: String = "umbertonicolas4@gmail.com"): String {
        val verifier = generateCodeVerifier()
        pendingCodeVerifier = verifier
        val challenge = generateCodeChallenge(verifier)
        return buildString {
            append(AUTH_ENDPOINT)
            append("?client_id=").append(enc(clientId.trim()))
            append("&redirect_uri=").append(enc(REDIRECT_URI))
            append("&response_type=code")
            append("&scope=").append(enc("$SCOPE_YOUTUBE_SSL openid profile email"))
            append("&access_type=offline")
            append("&prompt=consent")
            if (loginHint.isNotBlank()) {
                append("&login_hint=").append(enc(loginHint))
            }
            append("&code_challenge=").append(enc(challenge))
            append("&code_challenge_method=S256")
        }
    }

    suspend fun exchangeCodeForToken(
        clientId: String,
        code: String,
        redirectUri: String = REDIRECT_URI
    ): Result<YouTubeTokenBundle> = withContext(Dispatchers.IO) {
        try {
            val form = buildString {
                append("grant_type=authorization_code")
                append("&client_id=").append(enc(clientId.trim()))
                append("&code=").append(enc(code.trim()))
                append("&redirect_uri=").append(enc(redirectUri))
                pendingCodeVerifier?.let { v ->
                    append("&code_verifier=").append(enc(v))
                }
            }
            val (status, body) = httpPostForm(TOKEN_ENDPOINT, form)
            val json = JSONObject(body)
            if (status !in 200..299) {
                val msg = json.optString("error_description").ifBlank { json.optString("error", "Error OAuth HTTP $status") }
                return@withContext Result.failure(IllegalStateException(msg))
            }
            val access = json.optString("access_token").takeIf { it.isNotBlank() }
                ?: return@withContext Result.failure(IllegalStateException("Google no devolvió access_token."))
            val refresh = json.optString("refresh_token").takeIf { it.isNotBlank() }
            val expiresInSec = json.optLong("expires_in", 3500L)
            Result.success(
                YouTubeTokenBundle(
                    accessToken = access,
                    refreshToken = refresh,
                    expiresAtMs = System.currentTimeMillis() + (expiresInSec - 60L).coerceAtLeast(60L) * 1000L
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun refreshAccessToken(
        clientId: String,
        refreshToken: String
    ): Result<YouTubeTokenBundle> = withContext(Dispatchers.IO) {
        try {
            val form = buildString {
                append("grant_type=refresh_token")
                append("&client_id=").append(enc(clientId.trim()))
                append("&refresh_token=").append(enc(refreshToken))
            }
            val (status, body) = httpPostForm(TOKEN_ENDPOINT, form)
            val json = JSONObject(body)
            if (status !in 200..299) {
                val msg = json.optString("error_description").ifBlank { json.optString("error", "No se pudo renovar la sesión.") }
                return@withContext Result.failure(IllegalStateException(msg))
            }
            val access = json.optString("access_token").takeIf { it.isNotBlank() }
                ?: return@withContext Result.failure(IllegalStateException("Sin access_token al renovar."))
            val expiresInSec = json.optLong("expires_in", 3500L)
            Result.success(
                YouTubeTokenBundle(
                    accessToken = access,
                    refreshToken = refreshToken,
                    expiresAtMs = System.currentTimeMillis() + (expiresInSec - 60L).coerceAtLeast(60L) * 1000L
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchMyChannel(accessToken: String): Result<YouTubeAccountProfile> = withContext(Dispatchers.IO) {
        try {
            val (code, body) = httpGetAuth("$YT_API_BASE/channels?part=snippet&mine=true", accessToken)
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException(extractApiError(code, body)))
            }
            val items = JSONObject(body).optJSONArray("items")
            val first = items?.optJSONObject(0)
                ?: return@withContext Result.failure(IllegalStateException("No se encontró un canal de YouTube en esta cuenta."))
            val snippet = first.optJSONObject("snippet") ?: JSONObject()
            val thumbs = snippet.optJSONObject("thumbnails")
            val avatar = thumbs?.optJSONObject("medium")?.optString("url")
                ?: thumbs?.optJSONObject("default")?.optString("url")
            Result.success(
                YouTubeAccountProfile(
                    channelId = first.optString("id"),
                    title = snippet.optString("title", "Mi cuenta de YouTube"),
                    handle = snippet.optString("customUrl", "").ifBlank { "@youtube" },
                    avatarUrl = avatar
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchMyPlaylists(accessToken: String): Result<List<YouTubePlaylist>> = withContext(Dispatchers.IO) {
        try {
            val (code, body) = httpGetAuth("$YT_API_BASE/playlists?part=snippet,contentDetails&mine=true&maxResults=25", accessToken)
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException(extractApiError(code, body)))
            }
            val items = JSONObject(body).optJSONArray("items")
            val list = mutableListOf<YouTubePlaylist>()
            if (items != null) {
                for (i in 0 until items.length()) {
                    val obj = items.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val snippet = obj.optJSONObject("snippet") ?: continue
                    val thumbs = snippet.optJSONObject("thumbnails")
                    val thumb = thumbs?.optJSONObject("high")?.optString("url")
                        ?: thumbs?.optJSONObject("medium")?.optString("url")
                        ?: thumbs?.optJSONObject("default")?.optString("url")
                    val count = obj.optJSONObject("contentDetails")?.optInt("itemCount", 0) ?: 0
                    list.add(
                        YouTubePlaylist(
                            id = id,
                            title = snippet.optString("title", "Playlist"),
                            description = snippet.optString("description", ""),
                            itemCount = count,
                            thumbnailUrl = thumb
                        )
                    )
                }
            }
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchPlaylistItems(accessToken: String, playlistId: String): Result<List<YouTubeTrack>> =
        withContext(Dispatchers.IO) {
            try {
                val url = "$YT_API_BASE/playlistItems?part=snippet,contentDetails&playlistId=${enc(playlistId)}&maxResults=50"
                val (code, body) = httpGetAuth(url, accessToken)
                if (code !in 200..299) {
                    return@withContext Result.failure(IllegalStateException(extractApiError(code, body)))
                }
                val items = JSONObject(body).optJSONArray("items")
                val tracks = mutableListOf<YouTubeTrack>()
                if (items != null) {
                    for (i in 0 until items.length()) {
                        val obj = items.optJSONObject(i) ?: continue
                        val snippet = obj.optJSONObject("snippet") ?: continue
                        val videoId = obj.optJSONObject("contentDetails")?.optString("videoId")
                            ?.takeIf { it.isNotBlank() }
                            ?: snippet.optJSONObject("resourceId")?.optString("videoId")?.takeIf { it.isNotBlank() }
                            ?: continue
                        val title = snippet.optString("title", "Sin título")
                        if (title == "Deleted video" || title == "Private video") continue
                        val channel = snippet.optString("videoOwnerChannelTitle")
                            .ifBlank { snippet.optString("channelTitle", "YouTube") }
                        val thumbs = snippet.optJSONObject("thumbnails")
                        val thumb = thumbs?.optJSONObject("high")?.optString("url")
                            ?: thumbs?.optJSONObject("medium")?.optString("url")
                            ?: thumbs?.optJSONObject("default")?.optString("url")
                        tracks.add(
                            YouTubeTrack(
                                videoId = videoId,
                                title = title,
                                channelTitle = channel,
                                thumbnailUrl = thumb,
                                url = "https://www.youtube.com/watch?v=$videoId"
                            )
                        )
                    }
                }
                Result.success(tracks.distinctBy { it.videoId })
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun fetchMyLikedVideos(accessToken: String): Result<List<YouTubeTrack>> = withContext(Dispatchers.IO) {
        try {
            val (code, body) = httpGetAuth("$YT_API_BASE/videos?part=snippet&myRating=like&maxResults=25", accessToken)
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException(extractApiError(code, body)))
            }
            val items = JSONObject(body).optJSONArray("items")
            val tracks = mutableListOf<YouTubeTrack>()
            if (items != null) {
                for (i in 0 until items.length()) {
                    val obj = items.optJSONObject(i) ?: continue
                    val videoId = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val snippet = obj.optJSONObject("snippet") ?: continue
                    val thumbs = snippet.optJSONObject("thumbnails")
                    val thumb = thumbs?.optJSONObject("high")?.optString("url")
                        ?: thumbs?.optJSONObject("medium")?.optString("url")
                        ?: thumbs?.optJSONObject("default")?.optString("url")
                    tracks.add(
                        YouTubeTrack(
                            videoId = videoId,
                            title = snippet.optString("title", "Sin título"),
                            channelTitle = snippet.optString("channelTitle", "YouTube"),
                            thumbnailUrl = thumb,
                            url = "https://www.youtube.com/watch?v=$videoId"
                        )
                    )
                }
            }
            Result.success(tracks.distinctBy { it.videoId })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addVideoToPlaylist(
        accessToken: String,
        playlistId: String,
        videoId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply {
                put("snippet", JSONObject().apply {
                    put("playlistId", playlistId)
                    put("resourceId", JSONObject().apply {
                        put("kind", "youtube#video")
                        put("videoId", videoId)
                    })
                })
            }.toString()
            val (code, body) = httpPostJsonAuth("$YT_API_BASE/playlistItems?part=snippet", accessToken, payload)
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException(extractApiError(code, body)))
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun extractApiError(code: Int, body: String): String {
        val msg = runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message")
        }.getOrNull()?.takeIf { it.isNotBlank() }
        return msg ?: "Error HTTP $code de YouTube Data API"
    }

    private fun generateCodeVerifier(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private fun generateCodeChallenge(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun httpGetAuth(urlString: String, accessToken: String): Pair<Int, String> {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            code to (stream?.bufferedReader()?.use { it.readText() } ?: "")
        } finally {
            conn.disconnect()
        }
    }

    private fun httpPostForm(urlString: String, formBody: String): Pair<Int, String> {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            conn.outputStream.use { it.write(formBody.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            code to (stream?.bufferedReader()?.use { it.readText() } ?: "")
        } finally {
            conn.disconnect()
        }
    }

    private fun httpPostJsonAuth(urlString: String, accessToken: String, jsonBody: String): Pair<Int, String> {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            conn.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            code to (stream?.bufferedReader()?.use { it.readText() } ?: "")
        } finally {
            conn.disconnect()
        }
    }
}
