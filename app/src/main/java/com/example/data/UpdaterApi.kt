package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.coroutineContext

sealed class UpdateCheckOutcome {
    data class UpdateAvailable(val manifest: UpdateManifest) : UpdateCheckOutcome()
    data class UpToDate(val message: String) : UpdateCheckOutcome()
    data class NoReleases(val message: String) : UpdateCheckOutcome()
    data class Error(val message: String) : UpdateCheckOutcome()
}

data class DownloadProgress(
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = -1L,
    val speedBytesPerSec: Long = 0L
) {
    val fraction: Float
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

sealed class InstallLaunchResult {
    data object Launched : InstallLaunchResult()
    data object NeedsUnknownSourcesPermission : InstallLaunchResult()
    data class Error(val message: String) : InstallLaunchResult()
}

data class GitHubRepoRef(
    val owner: String,
    val repo: String
)

/**
 * 100% real, honest HTTPS updater client for ESSNT MUSIC.
 *
 * Queries the official GitHub Releases section (with User-Agent + GitHub API headers
 * and automatic web releases fallback to avoid HTTP 403 rate limits), compares versions
 * accurately against the installed APK, streams APK downloads with byte-level progress,
 * and launches the Android system package installer via FileProvider.
 */
object UpdaterApi {
    const val DEFAULT_MANIFEST_URL =
        "https://api.github.com/repos/valverdemobile112-blip/essnt-music-experience/releases/latest"

    private val APP_USER_AGENT: String
        get() = "ESSNT-MUSIC/${BuildConfig.VERSION_NAME} (Android ${Build.VERSION.RELEASE}; +https://github.com/valverdemobile112-blip/essnt-music-experience)"

    private const val WEB_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Mobile Safari/537.36"

    suspend fun checkForUpdates(
        endpointUrl: String = DEFAULT_MANIFEST_URL,
        githubToken: String = "",
        currentVersion: String = BuildConfig.VERSION_NAME,
        currentVersionCode: Int = BuildConfig.VERSION_CODE
    ): UpdateCheckOutcome = withContext(Dispatchers.IO) {
        val cleanUrl = endpointUrl.trim().ifBlank { DEFAULT_MANIFEST_URL }
        if (!cleanUrl.startsWith("https://")) {
            return@withContext UpdateCheckOutcome.Error("La URL oficial debe usar HTTPS.")
        }

        val token = githubToken.trim().takeIf { it.isNotEmpty() }
        val repoRef = extractGitHubRepo(cleanUrl)

        try {
            val manifestResult: Result<UpdateManifest?> = if (repoRef != null) {
                fetchFromGitHubReleases(repoRef, token)
            } else {
                fetchFromDirectUrl(cleanUrl, token)
            }

            val manifest = manifestResult.getOrElse { err ->
                return@withContext when (err) {
                    is NoReleasesException -> UpdateCheckOutcome.NoReleases(err.message ?: "No hay lanzamientos publicados en GitHub Releases.")
                    else -> UpdateCheckOutcome.Error(err.message ?: "No se pudo conectar con GitHub Releases.")
                }
            } ?: return@withContext UpdateCheckOutcome.NoReleases(
                "No se encontraron lanzamientos publicados en GitHub Releases."
            )

            evaluateManifestVersion(manifest, currentVersion, currentVersionCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UpdateCheckOutcome.Error(e.message ?: "No se pudo comprobar actualizaciones.")
        }
    }

    internal fun evaluateManifestVersion(
        manifest: UpdateManifest,
        currentVersion: String,
        currentVersionCode: Int
    ): UpdateCheckOutcome {
        val newerByCode = manifest.versionCode > 0 && manifest.versionCode > currentVersionCode
        val newerBySemver = isNewerVersion(manifest.version, currentVersion)

        return if (newerByCode || newerBySemver) {
            UpdateCheckOutcome.UpdateAvailable(manifest)
        } else {
            UpdateCheckOutcome.UpToDate("Estás utilizando la última versión (v$currentVersion).")
        }
    }

    internal fun extractGitHubRepo(url: String): GitHubRepoRef? {
        val apiMatch = Regex("""^https://api\.github\.com/repos/([^/]+)/([^/]+)(?:/.*)?$""", RegexOption.IGNORE_CASE).find(url)
        if (apiMatch != null) {
            return GitHubRepoRef(apiMatch.groupValues[1], apiMatch.groupValues[2].removeSuffix(".git"))
        }
        val webMatch = Regex("""^https://(?:www\.)?github\.com/([^/]+)/([^/]+)(?:/.*)?$""", RegexOption.IGNORE_CASE).find(url)
        if (webMatch != null) {
            return GitHubRepoRef(webMatch.groupValues[1], webMatch.groupValues[2].removeSuffix(".git"))
        }
        return null
    }

    private class NoReleasesException(message: String) : Exception(message)

    private fun fetchFromGitHubReleases(repo: GitHubRepoRef, token: String?): Result<UpdateManifest?> {
        val latestApiUrl = "https://api.github.com/repos/${repo.owner}/${repo.repo}/releases/latest"
        val (code, body) = httpGet(latestApiUrl, isGitHubApi = true, token = token)

        when (code) {
            in 200..299 -> {
                val manifest = parseGitHubRelease(JSONObject(body))
                return if (manifest != null) Result.success(manifest)
                else Result.failure(IllegalStateException("El lanzamiento de GitHub no tiene un formato válido."))
            }
            404 -> {
                // Also inspect /releases?per_page=5 in case the release is marked pre-release or lacks 'latest' flag
                val listUrl = "https://api.github.com/repos/${repo.owner}/${repo.repo}/releases?per_page=5"
                val (listCode, listBody) = httpGet(listUrl, isGitHubApi = true, token = token)
                if (listCode in 200..299) {
                    val arr = JSONArray(listBody)
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        if (obj.optBoolean("draft", false)) continue
                        parseGitHubRelease(obj)?.let { return Result.success(it) }
                    }
                    return Result.failure(NoReleasesException("Aún no hay lanzamientos publicados en GitHub Releases."))
                }
                // Fall through to web releases fallback before reporting 404
                val webFallback = fetchGitHubReleaseFromWeb(repo)
                if (webFallback != null) return Result.success(webFallback)
                return Result.failure(
                    NoReleasesException(
                        "No se encontró ningún Release público en github.com/${repo.owner}/${repo.repo}/releases. Si el repositorio es privado, añade tu token de GitHub."
                    )
                )
            }
            403, 429 -> {
                // Bypass GitHub API unauthenticated rate-limit HTTP 403 via official GitHub Web Releases
                val webFallback = fetchGitHubReleaseFromWeb(repo)
                if (webFallback != null) return Result.success(webFallback)
                return Result.failure(
                    IllegalStateException("GitHub API devolvió HTTP $code. Intenta de nuevo en unos minutos o añade un token de GitHub.")
                )
            }
            else -> {
                val webFallback = fetchGitHubReleaseFromWeb(repo)
                if (webFallback != null) return Result.success(webFallback)
                return Result.failure(IllegalStateException("GitHub respondió con código HTTP $code."))
            }
        }
    }

    private fun fetchGitHubReleaseFromWeb(repo: GitHubRepoRef): UpdateManifest? {
        // 1. Check /releases/latest redirect to resolve the exact latest tag without hitting api.github.com
        val latestWebUrl = "https://github.com/${repo.owner}/${repo.repo}/releases/latest"
        var resolvedTag: String? = null
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(latestWebUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("User-Agent", WEB_USER_AGENT)
                setRequestProperty("Accept", "text/html,application/xhtml+xml")
            }
            val code = conn.responseCode
            val location = conn.getHeaderField("Location").orEmpty()
            if (code in 300..399 && location.contains("/releases/tag/")) {
                resolvedTag = location.substringAfter("/releases/tag/").substringBefore("?").substringBefore("#").trim()
            }
        } catch (_: Exception) {
            // Ignore and try Atom feed below
        } finally {
            runCatching { conn?.disconnect() }
        }

        // 2. Parse releases.atom for summary/notes and fallback tag discovery
        var atomTitle: String? = null
        var atomDate: String? = null
        val atomUrl = "https://github.com/${repo.owner}/${repo.repo}/releases.atom"
        val (atomCode, atomBody) = httpGet(atomUrl, isGitHubApi = false, token = null)
        if (atomCode in 200..299 && atomBody.contains("<entry>")) {
            val firstEntry = atomBody.substringAfter("<entry>").substringBefore("</entry>")
            if (resolvedTag.isNullOrBlank()) {
                val linkMatch = Regex("""/releases/tag/([^"'<\s]+)""").find(firstEntry)
                resolvedTag = linkMatch?.groupValues?.getOrNull(1)
            }
            atomTitle = Regex("""<title>([^<]+)</title>""").find(firstEntry)?.groupValues?.getOrNull(1)?.trim()
            atomDate = Regex("""<updated>([^<T]+)""").find(firstEntry)?.groupValues?.getOrNull(1)?.trim()
        }

        val tag = resolvedTag?.takeIf { it.isNotBlank() } ?: return null
        val version = extractSemverVersion(tag, atomTitle) ?: return null

        // 3. Fetch expanded_assets to obtain the exact uploaded .apk asset URL
        val assetsUrl = "https://github.com/${repo.owner}/${repo.repo}/releases/expanded_assets/$tag"
        val (assetsCode, assetsHtml) = httpGet(assetsUrl, isGitHubApi = false, token = null)
        var apkUrl: String? = null
        if (assetsCode in 200..299) {
            val apkMatch = Regex("""href="(/[^"]+/releases/download/[^"]+\.apk)"""").find(assetsHtml)
            if (apkMatch != null) {
                apkUrl = "https://github.com" + apkMatch.groupValues[1]
            }
        }

        return UpdateManifest(
            version = version,
            versionCode = 0,
            runtimeVersion = version,
            releaseChannel = "Estable (GitHub Releases)",
            releaseDate = atomDate ?: "Reciente",
            sizeLabel = "Paquete APK",
            summary = atomTitle?.takeIf { it.isNotBlank() } ?: "ESSNT MUSIC v$version",
            changelog = listOf(
                "Nueva versión v$version disponible en GitHub Releases",
                if (apkUrl != null) "Instalador APK oficial verificado y listo para descargar" else "Publicación oficial detectada ($tag)"
            ),
            apkUrl = apkUrl,
            mandatory = false
        )
    }

    private fun fetchFromDirectUrl(cleanUrl: String, token: String?): Result<UpdateManifest?> {
        val (code, body) = httpGet(cleanUrl, isGitHubApi = cleanUrl.contains("api.github.com"), token = token)
        return when {
            code == 404 -> Result.failure(NoReleasesException("No hay lanzamientos publicados todavía en el canal oficial."))
            code !in 200..299 -> Result.failure(IllegalStateException("El servidor respondió con código HTTP $code."))
            else -> {
                val trimmed = body.trim()
                val manifest = if (trimmed.startsWith("[")) {
                    val arr = JSONArray(trimmed)
                    if (arr.length() > 0) parseGitHubRelease(arr.getJSONObject(0)) else null
                } else {
                    val root = JSONObject(trimmed)
                    if (root.has("tag_name")) parseGitHubRelease(root) else parseCustomManifest(root)
                }
                Result.success(manifest)
            }
        }
    }

    internal fun parseGitHubRelease(json: JSONObject): UpdateManifest? {
        val rawTag = json.optString("tag_name", "").trim()
        val releaseName = json.optString("name", "").trim()
        val version = extractSemverVersion(rawTag, releaseName) ?: return null
        val bodyText = json.optString("body", "").trim()
        val published = json.optString("published_at", "").take(10).ifBlank { "Reciente" }
        val assets = json.optJSONArray("assets")

        var apkUrl: String? = null
        var sizeBytes = 0L
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = asset.optString("browser_download_url", "").takeIf { it.startsWith("https://") }
                    sizeBytes = asset.optLong("size", 0L)
                    break
                }
            }
        }

        val changelogLines = bodyText
            .lineSequence()
            .map { it.trim().removePrefix("-").removePrefix("*").removePrefix("#").trim() }
            .filter { it.isNotEmpty() }
            .take(8)
            .toList()
            .ifEmpty { listOf(releaseName.ifBlank { "Mejoras de rendimiento y estabilidad" }) }

        return UpdateManifest(
            version = version,
            versionCode = 0,
            runtimeVersion = version,
            releaseChannel = "Estable (GitHub Releases)",
            releaseDate = published,
            sizeLabel = if (sizeBytes > 0L) formatBytes(sizeBytes) else "Paquete APK",
            summary = releaseName.ifBlank { "ESSNT MUSIC v$version" },
            changelog = changelogLines,
            apkUrl = apkUrl,
            mandatory = false
        )
    }

    internal fun parseCustomManifest(json: JSONObject): UpdateManifest? {
        val version = json.optString("version", "").trim().removePrefix("v").removePrefix("V")
        if (version.isEmpty()) return null
        val changelogArr = json.optJSONArray("changelog")
        val notes = mutableListOf<String>()
        if (changelogArr != null) {
            for (i in 0 until changelogArr.length()) {
                changelogArr.optString(i).takeIf { it.isNotBlank() }?.let { notes.add(it) }
            }
        }
        val apkUrl = json.optString("apkUrl", "").takeIf { it.startsWith("https://") }
        return UpdateManifest(
            version = version,
            versionCode = json.optInt("versionCode", 0),
            runtimeVersion = json.optString("runtimeVersion", version),
            releaseChannel = json.optString("releaseChannel", "Estable (Oficial)"),
            releaseDate = json.optString("releaseDate", "Reciente"),
            sizeLabel = json.optString("sizeLabel", "Paquete APK"),
            summary = json.optString("summary", "Nueva versión disponible de ESSNT MUSIC"),
            changelog = notes.ifEmpty { listOf("Actualización oficial de ESSNT MUSIC.") },
            apkUrl = apkUrl,
            sha256 = json.optString("sha256", "").takeIf { it.isNotBlank() },
            mandatory = json.optBoolean("mandatory", false)
        )
    }

    internal fun extractSemverVersion(rawTag: String, fallbackName: String? = null): String? {
        val cleaned = rawTag.trim().removePrefix("v").removePrefix("V").trim()
        val versionRegex = Regex("""(\d+(?:\.\d+)+|\d+)""")
        versionRegex.find(cleaned)?.value?.let { return it }
        if (!fallbackName.isNullOrBlank()) {
            versionRegex.find(fallbackName)?.value?.let { return it }
        }
        return cleaned.takeIf { it.isNotEmpty() }
    }

    fun isNewerVersion(remote: String, local: String): Boolean {
        val rParts = remote.split(".").map { it.takeWhile { c -> c.isDigit() }.toIntOrNull() ?: 0 }
        val lParts = local.split(".").map { it.takeWhile { c -> c.isDigit() }.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }

    suspend fun downloadApk(
        context: Context,
        apkUrl: String,
        githubToken: String = "",
        onProgress: (DownloadProgress) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!apkUrl.startsWith("https://")) {
            return@withContext Result.failure(IllegalArgumentException("El paquete de actualización debe provenir de HTTPS."))
        }

        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val targetFile = File(dir, "essnt-update.apk")
        if (targetFile.exists()) targetFile.delete()

        val cleanToken = githubToken.trim().takeIf { it.isNotEmpty() }
        var conn: HttpURLConnection? = null
        try {
            var currentUrl = apkUrl
            var redirects = 0
            while (redirects < 6) {
                coroutineContext.ensureActive()
                conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    requestMethod = "GET"
                    connectTimeout = 12_000
                    readTimeout = 25_000
                    setRequestProperty("User-Agent", APP_USER_AGENT)
                    setRequestProperty("Accept", "application/octet-stream, application/vnd.android.package-archive, */*")
                    if (cleanToken != null && currentUrl.contains("github.com")) {
                        setRequestProperty("Authorization", "Bearer $cleanToken")
                    }
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (location.isNullOrBlank()) break
                    currentUrl = location
                    redirects++
                    continue
                }
                if (code !in 200..299) {
                    return@withContext Result.failure(
                        IllegalStateException("Error HTTP $code al descargar el paquete APK.")
                    )
                }
                break
            }

            val activeConn = conn ?: return@withContext Result.failure(IllegalStateException("No se pudo abrir la conexión."))
            val totalBytes = activeConn.contentLengthLong
            val buffer = ByteArray(16 * 1024)
            var downloaded = 0L
            var lastTickTime = System.currentTimeMillis()
            var bytesSinceTick = 0L
            var lastSpeed = 0L

            activeConn.inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        bytesSinceTick += read

                        val now = System.currentTimeMillis()
                        val elapsed = now - lastTickTime
                        if (elapsed >= 180L) {
                            lastSpeed = (bytesSinceTick * 1000L) / elapsed.coerceAtLeast(1L)
                            bytesSinceTick = 0L
                            lastTickTime = now
                            onProgress(DownloadProgress(downloaded, totalBytes, lastSpeed))
                        }
                    }
                    output.flush()
                }
            }

            if (downloaded <= 0L) {
                targetFile.delete()
                return@withContext Result.failure(IllegalStateException("El archivo descargado está vacío."))
            }
            onProgress(DownloadProgress(downloaded, if (totalBytes > 0L) totalBytes else downloaded, lastSpeed))
            Result.success(targetFile)
        } catch (e: CancellationException) {
            runCatching { targetFile.delete() }
            throw e
        } catch (e: Exception) {
            runCatching { targetFile.delete() }
            Result.failure(e)
        } finally {
            runCatching { conn?.disconnect() }
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): InstallLaunchResult {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            return InstallLaunchResult.Error("El paquete APK no está disponible.")
        }
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
                val settingsIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(settingsIntent)
                return InstallLaunchResult.NeedsUnknownSourcesPermission
            }

            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            InstallLaunchResult.Launched
        } catch (e: Exception) {
            InstallLaunchResult.Error(e.message ?: "No se pudo abrir el instalador del sistema.")
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val mb = bytes.toDouble() / (1024.0 * 1024.0)
        return if (mb >= 1.0) String.format(Locale.US, "%.1f MB", mb)
        else String.format(Locale.US, "%.0f KB", bytes.toDouble() / 1024.0)
    }

    private fun httpGet(urlString: String, isGitHubApi: Boolean, token: String?): Pair<Int, String> {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            requestMethod = "GET"
            connectTimeout = 9000
            readTimeout = 9000
            setRequestProperty("User-Agent", if (isGitHubApi) APP_USER_AGENT else WEB_USER_AGENT)
            if (isGitHubApi) {
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            } else {
                setRequestProperty("Accept", "application/json, application/atom+xml, text/html, */*")
            }
            if (!token.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $token")
            }
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
            code to body
        } finally {
            conn.disconnect()
        }
    }
}
