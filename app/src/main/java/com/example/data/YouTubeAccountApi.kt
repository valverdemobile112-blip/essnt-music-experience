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
    val avatarUrl: String? = null,
    val likesPlaylistId: String? = null
)

class YouTubeApiException(
    val httpCode: Int,
    val reason: String,
    override val message: String
) : IllegalStateException(message)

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
    private const val YT_API_BASE_ALT = "https://youtube.googleapis.com/youtube/v3"
    private const val ANDROID_PACKAGE = "com.aistudio.essntmusic.xqkwmr"
    private const val ANDROID_CERT_SHA1 = "3dfbb682f8a1d492876c3fd08622b4224033b473"

    @Volatile
    private var pendingCodeVerifier: String? = null

    fun createAuthRequestUrl(clientId: String, loginHint: String = ""): String {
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
            val (code, body) = httpGetAuth("$YT_API_BASE/channels?part=snippet,contentDetails&mine=true", accessToken)
            if (code !in 200..299) {
                return@withContext Result.failure(buildApiException(code, body))
            }
            val items = JSONObject(body).optJSONArray("items")
            val first = items?.optJSONObject(0)
                ?: return@withContext Result.failure(
                    YouTubeApiException(
                        httpCode = 404,
                        reason = "channelNotFound",
                        message = "Esta cuenta de Google aún no tiene un canal de YouTube creado."
                    )
                )
            val snippet = first.optJSONObject("snippet") ?: JSONObject()
            val thumbs = snippet.optJSONObject("thumbnails")
            val avatar = thumbs?.optJSONObject("medium")?.optString("url")
                ?: thumbs?.optJSONObject("default")?.optString("url")
            val likesPlaylistId = first.optJSONObject("contentDetails")
                ?.optJSONObject("relatedPlaylists")
                ?.optString("likes")
                ?.takeIf { it.isNotBlank() && it != "null" }
            Result.success(
                YouTubeAccountProfile(
                    channelId = first.optString("id"),
                    title = snippet.optString("title", "Mi cuenta de YouTube"),
                    handle = snippet.optString("customUrl", "").ifBlank { "@youtube" },
                    avatarUrl = avatar,
                    likesPlaylistId = likesPlaylistId
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchMyPlaylists(accessToken: String): Result<List<YouTubePlaylist>> = withContext(Dispatchers.IO) {
        try {
            val list = mutableListOf<YouTubePlaylist>()
            var pageToken: String? = null
            var pages = 0
            while (pages < 3) {
                val tokenParam = if (!pageToken.isNullOrBlank()) "&pageToken=${enc(pageToken)}" else ""
                val (code, body) = httpGetAuth(
                    "$YT_API_BASE/playlists?part=snippet,contentDetails&mine=true&maxResults=50$tokenParam",
                    accessToken
                )
                if (code !in 200..299) {
                    if (list.isNotEmpty()) break
                    return@withContext Result.failure(buildApiException(code, body))
                }
                val root = JSONObject(body)
                val items = root.optJSONArray("items")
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
                pageToken = root.optString("nextPageToken", "").takeIf { it.isNotBlank() && it != "null" }
                pages++
                if (pageToken == null) break
            }
            Result.success(list.distinctBy { it.id })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchPlaylistItems(accessToken: String, playlistId: String): Result<List<YouTubeTrack>> =
        withContext(Dispatchers.IO) {
            try {
                val tracks = mutableListOf<YouTubeTrack>()
                var pageToken: String? = null
                var pages = 0
                while (pages < 5) {
                    val tokenParam = if (!pageToken.isNullOrBlank()) "&pageToken=${enc(pageToken)}" else ""
                    val url = "$YT_API_BASE/playlistItems?part=snippet,contentDetails&playlistId=${enc(playlistId)}&maxResults=50$tokenParam"
                    val (code, body) = httpGetAuth(url, accessToken)
                    if (code !in 200..299) {
                        if (tracks.isNotEmpty()) break
                        return@withContext Result.failure(buildApiException(code, body))
                    }
                    val root = JSONObject(body)
                    val items = root.optJSONArray("items")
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
                    pageToken = root.optString("nextPageToken", "").takeIf { it.isNotBlank() && it != "null" }
                    pages++
                    if (pageToken == null) break
                }
                Result.success(tracks.distinctBy { it.videoId })
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun fetchMyLikedVideos(accessToken: String): Result<List<YouTubeTrack>> = withContext(Dispatchers.IO) {
        try {
            val tracks = mutableListOf<YouTubeTrack>()
            var pageToken: String? = null
            var pages = 0
            while (pages < 4) {
                val tokenParam = if (!pageToken.isNullOrBlank()) "&pageToken=${enc(pageToken)}" else ""
                val (code, body) = httpGetAuth(
                    "$YT_API_BASE/videos?part=snippet&myRating=like&maxResults=50$tokenParam",
                    accessToken
                )
                if (code !in 200..299) {
                    if (tracks.isNotEmpty()) break
                    return@withContext Result.failure(buildApiException(code, body))
                }
                val root = JSONObject(body)
                val items = root.optJSONArray("items")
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
                pageToken = root.optString("nextPageToken", "").takeIf { it.isNotBlank() && it != "null" }
                pages++
                if (pageToken == null) break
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
                return@withContext Result.failure(buildApiException(code, body))
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildApiException(code: Int, body: String): YouTubeApiException {
        val parsed = runCatching {
            val errObj = JSONObject(body).optJSONObject("error")
            val rawMsg = errObj?.optString("message").orEmpty()
            val reason = errObj?.optJSONArray("errors")?.optJSONObject(0)?.optString("reason").orEmpty()
            reason to rawMsg
        }.getOrDefault("" to "")
        val reason = parsed.first
        val rawMsg = parsed.second

        val friendly = when {
            code == 401 || reason.equals("authError", true) || rawMsg.contains("invalid authentication", true) ->
                "La sesión de YouTube expiró (HTTP 401). Toca Reconectar con Google para renovarla."
            reason.equals("accessNotConfigured", true) || rawMsg.contains("has not been used in project", true) || rawMsg.contains("is disabled", true) ->
                "La música funciona mediante el buscador web, pero para sincronizar tus playlists privadas debes habilitar \"YouTube Data API v3\" en Google Cloud (proyecto 909743592597)."
            reason.equals("insufficientPermissions", true) || reason.equals("ACCESS_TOKEN_SCOPE_INSUFFICIENT", true) || rawMsg.contains("insufficient authentication scopes", true) ->
                "Faltan permisos de YouTube (403 scope). Toca Reconectar con Google y acepta el permiso de YouTube."
            reason.equals("quotaExceeded", true) || reason.equals("dailyLimitExceeded", true) ->
                "Se agotó la cuota diaria de YouTube Data API v3. Intenta más tarde."
            reason.equals("channelNotFound", true) ->
                "Esta cuenta de Google aún no tiene un canal de YouTube creado."
            reason.equals("playlistNotFound", true) ->
                "No se encontró esta playlist (puede ser privada o no existir en este canal)."
            rawMsg.isNotBlank() -> "YouTube ($code${if (reason.isNotBlank()) " · $reason" else ""}): $rawMsg"
            else -> "Error HTTP $code de YouTube Data API."
        }
        return YouTubeApiException(httpCode = code, reason = reason, message = friendly)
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
        return try {
            executeGetAuth(urlString, accessToken)
        } catch (primaryErr: Exception) {
            if (urlString.startsWith(YT_API_BASE)) {
                executeGetAuth(urlString.replaceFirst(YT_API_BASE, YT_API_BASE_ALT), accessToken)
            } else {
                throw primaryErr
            }
        }
    }

    private fun executeGetAuth(urlString: String, accessToken: String): Pair<Int, String> {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 12000
            setRequestProperty("Authorization", "Bearer ${accessToken.trim()}")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("X-Android-Package", ANDROID_PACKAGE)
            setRequestProperty("X-Android-Cert", ANDROID_CERT_SHA1)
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
            connectTimeout = 10000
            readTimeout = 12000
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
        return try {
            executePostJsonAuth(urlString, accessToken, jsonBody)
        } catch (primaryErr: Exception) {
            if (urlString.startsWith(YT_API_BASE)) {
                executePostJsonAuth(urlString.replaceFirst(YT_API_BASE, YT_API_BASE_ALT), accessToken, jsonBody)
            } else {
                throw primaryErr
            }
        }
    }

    private fun executePostJsonAuth(urlString: String, accessToken: String, jsonBody: String): Pair<Int, String> {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 10000
            readTimeout = 12000
            setRequestProperty("Authorization", "Bearer ${accessToken.trim()}")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("X-Android-Package", ANDROID_PACKAGE)
            setRequestProperty("X-Android-Cert", ANDROID_CERT_SHA1)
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
