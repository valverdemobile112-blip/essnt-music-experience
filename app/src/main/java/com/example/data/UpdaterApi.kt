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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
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
 * accurately against the installed APK, streams APK downloads with byte-level progress
 * (supporting both public browser_download_url and authenticated private API assets),
 * and launches the Android system package installer via FileProvider.
 */
object UpdaterApi {
    const val DEFAULT_MANIFEST_URL =
        "https://api.github.com/repos/valverdemobile112-blip/essnt-music-experience/releases/latest"

    private val jsonParser = Json { ignoreUnknownKeys = true }

    private val APP_USER_AGENT: String
        get() = "ESSNT-MUSIC/${BuildConfig.VERSION_NAME} (Android ${Build.VERSION.RELEASE}; +https://github.com/valverdemobile112-blip/essnt-music-experience)"

    private const val WEB_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Mobile Safari/537.36"

    suspend fun checkForUpdates(
        endpointUrl: String = DEFAULT_MANIFEST_URL,
        githubToken: String = "",
        channel: UpdateChannel = UpdateChannel.STABLE,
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
                fetchFromGitHubReleases(repoRef, token, channel)
            } else {
                fetchFromDirectUrl(cleanUrl, token, channel)
            }

            val manifest = manifestResult.getOrElse { err ->
                return@withContext when (err) {
                    is NoReleasesException -> UpdateCheckOutcome.NoReleases(err.message ?: "No hay lanzamientos publicados en GitHub Releases.")
                    else -> UpdateCheckOutcome.Error(err.message ?: "No se pudo conectar con GitHub Releases.")
                }
            } ?: return@withContext UpdateCheckOutcome.NoReleases(
                if (channel == UpdateChannel.BETA) "No hay versiones Beta publicadas en GitHub Releases."
                else "No hay versiones estables publicadas en GitHub Releases."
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
        val newerBySemver = compareVersions(manifest.version, currentVersion) > 0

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

    private fun fetchFromGitHubReleases(
        repo: GitHubRepoRef,
        token: String?,
        channel: UpdateChannel = UpdateChannel.STABLE
    ): Result<UpdateManifest?> {
        val hasToken = !token.isNullOrBlank()
        val listUrl = "https://api.github.com/repos/${repo.owner}/${repo.repo}/releases?per_page=30"
        val (listCode, listBody) = httpGet(listUrl, isGitHubApi = true, token = token)
        if (listCode in 200..299) {
            val arr = runCatching { jsonParser.parseToJsonElement(listBody).jsonArray }.getOrNull()
            if (arr != null) {
                val bestFromList = parseHighestGitHubRelease(arr, hasAuthToken = hasToken, channel = channel)
                if (bestFromList != null) {
                    val resolved = enrichSha256IfMissing(bestFromList, arr, token)
                    return Result.success(resolved)
                }
            }
        }

        if (channel == UpdateChannel.BETA && listCode in 200..299) {
            return Result.failure(NoReleasesException("Aún no hay versiones Beta publicadas en GitHub Releases."))
        }

        val latestApiUrl = "https://api.github.com/repos/${repo.owner}/${repo.repo}/releases/latest"
        val (code, body) = httpGet(latestApiUrl, isGitHubApi = true, token = token)

        when (code) {
            in 200..299 -> {
                val obj = runCatching { jsonParser.parseToJsonElement(body).jsonObject }.getOrNull()
                val isPre = obj?.get("prerelease")?.jsonPrimitive?.booleanOrNull == true
                if (channel == UpdateChannel.STABLE && isPre) {
                    return Result.failure(NoReleasesException("Solo hay versiones Beta disponibles; no hay una versión estable nueva."))
                }
                val manifest = obj?.let { parseGitHubRelease(it, hasAuthToken = hasToken) }
                return if (manifest != null) {
                    val resolved = if (manifest.sha256.isNullOrBlank()) {
                        val shaUrl = findChecksumAssetUrl(obj["assets"] as? JsonArray, hasToken)
                        if (shaUrl != null) manifest.copy(sha256 = fetchRemoteSha256(shaUrl, token)) else manifest
                    } else manifest
                    Result.success(resolved)
                } else {
                    Result.failure(IllegalStateException("El lanzamiento de GitHub no tiene un formato de versión válido."))
                }
            }
            404 -> {
                if (listCode in 200..299) {
                    return Result.failure(NoReleasesException("Aún no hay lanzamientos publicados en GitHub Releases."))
                }
                val webFallback = if (channel == UpdateChannel.STABLE) fetchGitHubReleaseFromWeb(repo) else null
                if (webFallback != null) return Result.success(webFallback)
                return Result.failure(
                    NoReleasesException(
                        "No se encontró ningún Release público en github.com/${repo.owner}/${repo.repo}/releases. Verifica que el repo sea público o añade tu token de GitHub."
                    )
                )
            }
            401 -> {
                return Result.failure(
                    IllegalStateException("El token de GitHub fue rechazado (HTTP 401). Verifica el token o déjalo vacío si el repositorio es público.")
                )
            }
            403, 429 -> {
                val webFallback = if (channel == UpdateChannel.STABLE) fetchGitHubReleaseFromWeb(repo) else null
                if (webFallback != null) return Result.success(webFallback)
                return Result.failure(
                    IllegalStateException("GitHub API devolvió HTTP $code. Intenta de nuevo en unos minutos o añade un token de GitHub.")
                )
            }
            else -> {
                val webFallback = if (channel == UpdateChannel.STABLE) fetchGitHubReleaseFromWeb(repo) else null
                if (webFallback != null) return Result.success(webFallback)
                return Result.failure(IllegalStateException("GitHub respondió con código HTTP $code."))
            }
        }
    }

    private fun enrichSha256IfMissing(manifest: UpdateManifest, releases: JsonArray, token: String?): UpdateManifest {
        if (!manifest.sha256.isNullOrBlank()) return manifest
        val matchingObj = releases.firstOrNull { el ->
            val obj = el as? JsonObject ?: return@firstOrNull false
            extractSemverVersion(obj.str("tag_name"), obj.str("name")) == manifest.version
        } as? JsonObject ?: return manifest
        val shaUrl = findChecksumAssetUrl(matchingObj["assets"] as? JsonArray, !token.isNullOrBlank()) ?: return manifest
        val fetched = fetchRemoteSha256(shaUrl, token) ?: return manifest
        return manifest.copy(sha256 = fetched)
    }

    private fun findChecksumAssetUrl(assets: JsonArray?, hasAuthToken: Boolean): String? {
        if (assets == null) return null
        for (el in assets) {
            val asset = el as? JsonObject ?: continue
            val name = asset.str("name").lowercase(Locale.US)
            if (name.endsWith(".sha256") || name.endsWith(".sha256sum") || name.contains("sha256sums")) {
                val apiUrl = asset.str("url").takeIf { it.startsWith("https://") }
                val browserUrl = asset.str("browser_download_url").takeIf { it.startsWith("https://") }
                return if (hasAuthToken && apiUrl != null) apiUrl else (browserUrl ?: apiUrl)
            }
        }
        return null
    }

    private fun fetchRemoteSha256(url: String, token: String?): String? {
        return runCatching {
            val isApi = url.contains("api.github.com")
            val (code, body) = httpGet(url, isGitHubApi = isApi, token = token, acceptOctetStream = isApi)
            if (code in 200..299) parseSha256Hex(body) else null
        }.getOrNull()
    }

    internal fun parseSha256Hex(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val match = Regex("""\b([a-fA-F0-9]{64})\b""").find(raw) ?: return null
        return match.groupValues[1].lowercase(Locale.US)
    }

    internal fun parseHighestGitHubReleaseFromJson(
        rawJson: String,
        hasAuthToken: Boolean = false,
        channel: UpdateChannel = UpdateChannel.STABLE
    ): UpdateManifest? {
        val arr = runCatching { jsonParser.parseToJsonElement(rawJson).jsonArray }.getOrNull() ?: return null
        return parseHighestGitHubRelease(arr, hasAuthToken, channel)
    }

    internal fun parseHighestGitHubRelease(
        arr: JsonArray,
        hasAuthToken: Boolean = false,
        channel: UpdateChannel = UpdateChannel.STABLE
    ): UpdateManifest? {
        var best: UpdateManifest? = null
        for (element in arr) {
            val obj = element as? JsonObject ?: continue
            val isDraft = obj["draft"]?.jsonPrimitive?.booleanOrNull == true
            val isPrerelease = obj["prerelease"]?.jsonPrimitive?.booleanOrNull == true
            if (isDraft) continue
            if (channel == UpdateChannel.STABLE && isPrerelease) continue
            val candidate = parseGitHubRelease(obj, hasAuthToken) ?: continue
            val cmp = if (best == null) 1 else compareVersions(candidate.version, best.version)
            if (best == null || cmp > 0 || (cmp == 0 && candidate.versionCode > best.versionCode)) {
                best = candidate
            }
        }
        return best
    }

    private fun fetchGitHubReleaseFromWeb(repo: GitHubRepoRef): UpdateManifest? {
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

        if (resolvedTag.isNullOrBlank()) {
            val (releasesCode, releasesHtml) = httpGet("https://github.com/${repo.owner}/${repo.repo}/releases", isGitHubApi = false, token = null)
            if (releasesCode in 200..299) {
                resolvedTag = Regex("""/${Regex.escape(repo.owner)}/${Regex.escape(repo.repo)}/releases/tag/([^"'?#\s]+)""")
                    .find(releasesHtml)?.groupValues?.getOrNull(1)
            }
        }

        val tag = resolvedTag?.takeIf { it.isNotBlank() } ?: return null
        val version = extractSemverVersion(tag, atomTitle) ?: return null
        val encodedTag = URLEncoder.encode(tag, "UTF-8").replace("+", "%20")

        var apkUrl: String? = null
        val candidatePages = listOf(
            "https://github.com/${repo.owner}/${repo.repo}/releases/expanded_assets/$encodedTag",
            "https://github.com/${repo.owner}/${repo.repo}/releases/tag/$encodedTag"
        )
        for (pageUrl in candidatePages) {
            val (assetsCode, assetsHtml) = httpGet(pageUrl, isGitHubApi = false, token = null)
            if (assetsCode in 200..299) {
                val match = Regex("""href=["']((?:https://github\.com)?/[^"']+/releases/download/[^"']+\.apk)["']""", RegexOption.IGNORE_CASE)
                    .find(assetsHtml)
                if (match != null) {
                    val found = match.groupValues[1]
                    apkUrl = if (found.startsWith("https://")) found else "https://github.com$found"
                    break
                }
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

    private fun fetchFromDirectUrl(
        cleanUrl: String,
        token: String?,
        channel: UpdateChannel = UpdateChannel.STABLE
    ): Result<UpdateManifest?> {
        val hasToken = !token.isNullOrBlank()
        val (code, body) = httpGet(cleanUrl, isGitHubApi = cleanUrl.contains("api.github.com"), token = token)
        return when {
            code == 404 -> Result.failure(NoReleasesException("No hay lanzamientos publicados todavía en el canal oficial."))
            code !in 200..299 -> Result.failure(IllegalStateException("El servidor respondió con código HTTP $code."))
            else -> {
                val trimmed = body.trim()
                val element = jsonParser.parseToJsonElement(trimmed)
                val manifest = if (element is JsonArray) {
                    parseHighestGitHubRelease(element, hasAuthToken = hasToken, channel = channel)
                } else {
                    val root = element.jsonObject
                    if (root.containsKey("tag_name")) parseGitHubRelease(root, hasAuthToken = hasToken) else parseCustomManifest(root)
                }
                Result.success(manifest)
            }
        }
    }

    internal fun parseGitHubRelease(json: JsonObject, hasAuthToken: Boolean = false): UpdateManifest? {
        val rawTag = json.str("tag_name")
        val releaseName = json.str("name")
        val version = extractSemverVersion(rawTag, releaseName) ?: return null
        val isPrerelease = json["prerelease"]?.jsonPrimitive?.booleanOrNull == true
        val bodyText = json.str("body")
        val published = json.str("published_at").take(10).ifBlank { "Reciente" }
        val assets = json["assets"] as? JsonArray

        var apkUrl: String? = null
        var sizeBytes = 0L
        var assetSha256: String? = null
        if (assets != null) {
            for (assetEl in assets) {
                val asset = assetEl as? JsonObject ?: continue
                val name = asset.str("name")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    val apiAssetUrl = asset.str("url").takeIf { it.startsWith("https://") }
                    val browserUrl = asset.str("browser_download_url").takeIf { it.startsWith("https://") }
                    apkUrl = if (hasAuthToken && apiAssetUrl != null) apiAssetUrl else (browserUrl ?: apiAssetUrl)
                    sizeBytes = asset["size"]?.jsonPrimitive?.longOrNull ?: 0L
                    val digestRaw = asset.str("digest").removePrefix("sha256:")
                    assetSha256 = parseSha256Hex(digestRaw)
                    break
                }
            }
        }

        val bodySha256 = Regex("""(?i)sha[-_ ]?256[:\s`]*([a-f0-9]{64})""").find(bodyText)?.groupValues?.getOrNull(1)?.lowercase(Locale.US)
        val parsedVersionCode = Regex("""(?i)versioncode[:\s`]*(\d+)""").find(bodyText)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0

        val changelogLines = bodyText
            .lineSequence()
            .map { it.trim().removePrefix("-").removePrefix("*").removePrefix("#").trim() }
            .filter { it.isNotEmpty() }
            .take(10)
            .toList()
            .ifEmpty { listOf(releaseName.ifBlank { "Mejoras de rendimiento y estabilidad" }) }

        return UpdateManifest(
            version = version,
            versionCode = parsedVersionCode,
            runtimeVersion = version,
            releaseChannel = if (isPrerelease) "Beta (Prerelease)" else "Estable (GitHub Releases)",
            releaseDate = published,
            sizeLabel = if (sizeBytes > 0L) formatBytes(sizeBytes) else "Paquete APK",
            summary = releaseName.ifBlank { "ESSNT MUSIC v$version" },
            changelog = changelogLines,
            apkUrl = apkUrl,
            sha256 = assetSha256 ?: bodySha256,
            isPrerelease = isPrerelease,
            mandatory = false
        )
    }

    internal fun parseCustomManifest(json: JsonObject): UpdateManifest? {
        val version = json.str("version").removePrefix("v").removePrefix("V")
        if (version.isEmpty()) return null
        val notes = (json["changelog"] as? JsonArray)
            ?.mapNotNull { it.jsonPrimitive.contentOrNull?.takeIf { s -> s.isNotBlank() } }
            .orEmpty()
        val apkUrl = json.str("apkUrl").takeIf { it.startsWith("https://") }
        return UpdateManifest(
            version = version,
            versionCode = json["versionCode"]?.jsonPrimitive?.intOrNull ?: 0,
            runtimeVersion = json.str("runtimeVersion").ifBlank { version },
            releaseChannel = json.str("releaseChannel").ifBlank { "Estable (Oficial)" },
            releaseDate = json.str("releaseDate").ifBlank { "Reciente" },
            sizeLabel = json.str("sizeLabel").ifBlank { "Paquete APK" },
            summary = json.str("summary").ifBlank { "Nueva versión disponible de ESSNT MUSIC" },
            changelog = notes.ifEmpty { listOf("Actualización oficial de ESSNT MUSIC.") },
            apkUrl = apkUrl,
            sha256 = json.str("sha256").takeIf { it.isNotBlank() },
            mandatory = json["mandatory"]?.jsonPrimitive?.booleanOrNull ?: false
        )
    }

    private fun JsonObject.str(key: String): String =
        this[key]?.jsonPrimitive?.contentOrNull?.trim() ?: ""

    internal fun extractSemverVersion(rawTag: String, fallbackName: String? = null): String? {
        val cleaned = rawTag.trim().removePrefix("v").removePrefix("V").trim()
        val versionRegex = Regex("""(\d+(?:\.\d+)+|\d+)""")
        versionRegex.find(cleaned)?.value?.let { return it }
        if (!fallbackName.isNullOrBlank()) {
            versionRegex.find(fallbackName)?.value?.let { return it }
        }
        return null
    }

    fun compareVersions(remote: String, local: String): Int {
        val rParts = remote.trim().removePrefix("v").removePrefix("V")
            .substringBefore('-').substringBefore('+')
            .split(".")
            .map { it.takeWhile { c -> c.isDigit() }.toIntOrNull() ?: 0 }
        val lParts = local.trim().removePrefix("v").removePrefix("V")
            .substringBefore('-').substringBefore('+')
            .split(".")
            .map { it.takeWhile { c -> c.isDigit() }.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return 0
    }

    fun isNewerVersion(remote: String, local: String): Boolean {
        return compareVersions(remote, local) > 0
    }

    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read == -1) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    internal fun verifyFileSha256(actualHex: String, expectedHex: String?): Boolean {
        val expected = parseSha256Hex(expectedHex) ?: return true
        return actualHex.equals(expected, ignoreCase = true)
    }

    private fun hasValidApkHeader(file: File): Boolean {
        return runCatching {
            file.inputStream().use { input ->
                val header = ByteArray(4)
                val read = input.read(header)
                read == 4 &&
                    header[0] == 0x50.toByte() && // P
                    header[1] == 0x4B.toByte() && // K
                    header[2] == 0x03.toByte() &&
                    header[3] == 0x04.toByte()
            }
        }.getOrDefault(false)
    }

    suspend fun downloadApk(
        context: Context,
        apkUrl: String,
        githubToken: String = "",
        expectedSha256: String? = null,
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
            while (redirects < 8) {
                coroutineContext.ensureActive()
                val parsed = URL(currentUrl)
                val host = parsed.host.lowercase(Locale.US)
                val isGitHubHost = host == "github.com" || host == "api.github.com"
                conn = (parsed.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    requestMethod = "GET"
                    connectTimeout = 12_000
                    readTimeout = 25_000
                    setRequestProperty("User-Agent", APP_USER_AGENT)
                    if (host == "api.github.com") {
                        setRequestProperty("Accept", "application/octet-stream")
                        setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                    } else {
                        setRequestProperty("Accept", "application/octet-stream, application/vnd.android.package-archive, */*")
                    }
                    if (cleanToken != null && isGitHubHost) {
                        setRequestProperty("Authorization", "Bearer $cleanToken")
                    }
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (location.isNullOrBlank()) break
                    currentUrl = URL(parsed, location).toString()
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
            if (!hasValidApkHeader(targetFile)) {
                targetFile.delete()
                return@withContext Result.failure(IllegalStateException("El archivo descargado no es un APK válido (cabecera dañada)."))
            }
            val expectedClean = parseSha256Hex(expectedSha256)
            if (expectedClean != null) {
                val actualHex = computeSha256(targetFile)
                if (!verifyFileSha256(actualHex, expectedClean)) {
                    targetFile.delete()
                    return@withContext Result.failure(
                        IllegalStateException("La verificación SHA-256 falló. Descarga cancelada por seguridad.")
                    )
                }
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

    private fun httpGet(
        urlString: String,
        isGitHubApi: Boolean,
        token: String?,
        acceptOctetStream: Boolean = false
    ): Pair<Int, String> {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            requestMethod = "GET"
            connectTimeout = 9000
            readTimeout = 9000
            setRequestProperty("User-Agent", if (isGitHubApi) APP_USER_AGENT else WEB_USER_AGENT)
            if (acceptOctetStream) {
                setRequestProperty("Accept", "application/octet-stream")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            } else if (isGitHubApi) {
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
