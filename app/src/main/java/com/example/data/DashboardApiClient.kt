package com.example.data

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Live HTTPS auto-connector and verifier for user-added external music APIs in My Dashboard
 * (Spotify, Apple Music, YouTube Data API v3, or Custom HTTPS endpoints).
 * Never mutates the app's built-in configuration.
 */
object DashboardApiClient {

    suspend fun connectAndVerify(conn: DashboardApiConnection): DashboardApiConnection =
        withContext(Dispatchers.IO) {
            val key = conn.apiKeyOrToken.trim()
            val secret = conn.secondarySecret.trim()
            val customUrl = conn.baseUrl.trim()
            val checkedAt = System.currentTimeMillis()

            if (key.isEmpty()) {
                return@withContext conn.copy(
                    connected = false,
                    verifying = false,
                    statusDetail = "Ingresa una API key o token válido.",
                    lastCheckedAtMs = checkedAt
                )
            }

            when (conn.provider) {
                ApiProviderType.YOUTUBE -> verifyYouTube(conn, key, checkedAt)
                ApiProviderType.SPOTIFY -> verifySpotify(conn, key, secret, checkedAt)
                ApiProviderType.APPLE_MUSIC -> verifyAppleMusic(conn, key, checkedAt)
                ApiProviderType.CUSTOM -> verifyCustom(conn, key, customUrl, checkedAt)
            }
        }

    private fun verifyYouTube(
        conn: DashboardApiConnection,
        key: String,
        checkedAt: Long
    ): DashboardApiConnection {
        return runCatching {
            val enc = URLEncoder.encode(key, "UTF-8")
            val endpoint = "https://www.googleapis.com/youtube/v3/videos?part=id&chart=mostPopular&maxResults=1&key=$enc"
            val (code, _) = request("GET", endpoint)
            if (code in 200..299) {
                conn.copy(
                    connected = true,
                    verifying = false,
                    statusDetail = "YouTube Data API v3 conectada automáticamente",
                    lastCheckedAtMs = checkedAt
                )
            } else {
                conn.copy(
                    connected = false,
                    verifying = false,
                    statusDetail = "YouTube devolvió HTTP $code · Revisa clave o permisos.",
                    lastCheckedAtMs = checkedAt
                )
            }
        }.getOrElse { err ->
            conn.copy(
                connected = false,
                verifying = false,
                statusDetail = err.message ?: "Error de red al conectar con YouTube",
                lastCheckedAtMs = checkedAt
            )
        }
    }

    private fun verifySpotify(
        conn: DashboardApiConnection,
        keyOrClientId: String,
        clientSecret: String,
        checkedAt: Long
    ): DashboardApiConnection {
        return runCatching {
            if (clientSecret.isNotEmpty()) {
                val rawCreds = "$keyOrClientId:$clientSecret".toByteArray(StandardCharsets.UTF_8)
                val basic = Base64.encodeToString(rawCreds, Base64.NO_WRAP)
                val (code, body) = request(
                    method = "POST",
                    urlString = "https://accounts.spotify.com/api/token",
                    headers = mapOf(
                        "Authorization" to "Basic $basic",
                        "Content-Type" to "application/x-www-form-urlencoded"
                    ),
                    body = "grant_type=client_credentials"
                )
                if (code in 200..299 && body.contains("access_token")) {
                    conn.copy(
                        connected = true,
                        verifying = false,
                        statusDetail = "Spotify Web API conectada (Client Credentials)",
                        lastCheckedAtMs = checkedAt
                    )
                } else {
                    conn.copy(
                        connected = false,
                        verifying = false,
                        statusDetail = "Spotify rechazó las credenciales (HTTP $code).",
                        lastCheckedAtMs = checkedAt
                    )
                }
            } else {
                val bearer = keyOrClientId.removePrefix("Bearer ").trim()
                val (meCode, _) = request(
                    method = "GET",
                    urlString = "https://api.spotify.com/v1/me",
                    headers = mapOf("Authorization" to "Bearer $bearer")
                )
                if (meCode in 200..299) {
                    conn.copy(
                        connected = true,
                        verifying = false,
                        statusDetail = "Spotify conectada con tu cuenta",
                        lastCheckedAtMs = checkedAt
                    )
                } else {
                    val (browseCode, _) = request(
                        method = "GET",
                        urlString = "https://api.spotify.com/v1/browse/new-releases?limit=1",
                        headers = mapOf("Authorization" to "Bearer $bearer")
                    )
                    if (browseCode in 200..299) {
                        conn.copy(
                            connected = true,
                            verifying = false,
                            statusDetail = "Spotify Web API conectada",
                            lastCheckedAtMs = checkedAt
                        )
                    } else {
                        conn.copy(
                            connected = false,
                            verifying = false,
                            statusDetail = "Token de Spotify inválido o vencido (HTTP $browseCode).",
                            lastCheckedAtMs = checkedAt
                        )
                    }
                }
            }
        }.getOrElse { err ->
            conn.copy(
                connected = false,
                verifying = false,
                statusDetail = err.message ?: "Error de conexión con Spotify",
                lastCheckedAtMs = checkedAt
            )
        }
    }

    private fun verifyAppleMusic(
        conn: DashboardApiConnection,
        token: String,
        checkedAt: Long
    ): DashboardApiConnection {
        return runCatching {
            val bearer = token.removePrefix("Bearer ").trim()
            val (code, _) = request(
                method = "GET",
                urlString = "https://api.music.apple.com/v1/catalog/us/charts?types=songs&limit=1",
                headers = mapOf("Authorization" to "Bearer $bearer")
            )
            if (code in 200..299) {
                conn.copy(
                    connected = true,
                    verifying = false,
                    statusDetail = "Apple MusicKit API conectada en vivo",
                    lastCheckedAtMs = checkedAt
                )
            } else {
                conn.copy(
                    connected = false,
                    verifying = false,
                    statusDetail = "Apple Music devolvió HTTP $code · Verifica el JWT token.",
                    lastCheckedAtMs = checkedAt
                )
            }
        }.getOrElse { err ->
            conn.copy(
                connected = false,
                verifying = false,
                statusDetail = err.message ?: "Error de conexión con Apple Music",
                lastCheckedAtMs = checkedAt
            )
        }
    }

    private fun verifyCustom(
        conn: DashboardApiConnection,
        tokenOrKey: String,
        baseUrl: String,
        checkedAt: Long
    ): DashboardApiConnection {
        if (!baseUrl.startsWith("https://", ignoreCase = true) &&
            !baseUrl.startsWith("http://", ignoreCase = true)
        ) {
            return conn.copy(
                connected = false,
                verifying = false,
                statusDetail = "Ingresa una URL válida que empiece con https://",
                lastCheckedAtMs = checkedAt
            )
        }
        return runCatching {
            val bearer = tokenOrKey.removePrefix("Bearer ").trim()
            val (code, _) = request(
                method = "GET",
                urlString = baseUrl,
                headers = mapOf(
                    "Authorization" to "Bearer $bearer",
                    "X-API-Key" to bearer
                )
            )
            if (code in 200..299) {
                conn.copy(
                    connected = true,
                    verifying = false,
                    statusDetail = "API conectada automáticamente (HTTP $code)",
                    lastCheckedAtMs = checkedAt
                )
            } else {
                conn.copy(
                    connected = false,
                    verifying = false,
                    statusDetail = "El endpoint respondió HTTP $code",
                    lastCheckedAtMs = checkedAt
                )
            }
        }.getOrElse { err ->
            conn.copy(
                connected = false,
                verifying = false,
                statusDetail = err.message ?: "No se pudo contactar al endpoint",
                lastCheckedAtMs = checkedAt
            )
        }
    }

    private fun request(
        method: String,
        urlString: String,
        headers: Map<String, String> = emptyMap(),
        body: String? = null
    ): Pair<Int, String> {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 7000
            readTimeout = 7000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
            if (body != null) {
                doOutput = true
            }
        }
        return try {
            if (body != null) {
                conn.outputStream.use { os ->
                    os.write(body.toByteArray(StandardCharsets.UTF_8))
                }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val resp = stream?.bufferedReader()?.use { it.readText() } ?: ""
            code to resp
        } finally {
            conn.disconnect()
        }
    }
}
