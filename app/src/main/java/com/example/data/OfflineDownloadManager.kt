package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Manages real app-scoped offline playlist downloads inside internal storage
 * (`context.filesDir/vibeats_downloads`), requiring zero external storage permissions,
 * and measures exact on-disk storage consumption for Downloads, Cache, and App Data.
 */
class OfflineDownloadManager(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private companion object {
        val SAFE_ID_REGEX = Regex("[^A-Za-z0-9._-]")
    }

    private val downloadsRoot: File
        get() = File(context.filesDir, "vibeats_downloads").apply {
            if (!exists()) mkdirs()
        }

    suspend fun downloadLocalOrHybridPlaylist(
        playlist: Playlist,
        allLocalTracks: List<Track>
    ): Result<DownloadedPlaylist> = withContext(Dispatchers.IO) {
        runCatching {
            val safeId = sanitizeId(playlist.id)
            val plDir = File(downloadsRoot, safeId).apply {
                if (exists()) deleteRecursively()
                mkdirs()
            }
            val coversDir = File(plDir, "covers").apply { mkdirs() }
            val lyricsDir = File(plDir, "lyrics").apply { mkdirs() }
            val audioDir = File(plDir, "audio").apply { mkdirs() }

            val resolvedLocalTracks = playlist.trackIds.mapNotNull { Catalog.getTrack(it, allLocalTracks) }
            val localAudioPaths = LinkedHashMap<String, String>()
            val coverArtPaths = LinkedHashMap<String, String>()
            var cachedLyricsCount = 0

            // 1. Save local audio files (real bytes copied into app storage) + cover + lyrics
            for (track in resolvedLocalTracks) {
                val uriStr = track.localUri
                if (!uriStr.isNullOrBlank()) {
                    val outAudio = File(audioDir, "${sanitizeId(track.id)}.audio")
                    val copied = copyUriToFile(Uri.parse(uriStr), outAudio)
                    if (copied && outAudio.length() > 0L) {
                        localAudioPaths[track.id] = Uri.fromFile(outAudio).toString()
                    }
                }
                val coverFile = File(coversDir, "${sanitizeId(track.id)}.jpg")
                if (saveDrawableCover(Catalog.coverResOf(track), coverFile)) {
                    coverArtPaths[track.id] = coverFile.absolutePath
                }
                val artist = Catalog.artistNames(track)
                if (fetchAndSaveLyrics(track.title, artist, File(lyricsDir, "${sanitizeId(track.id)}.json"))) {
                    cachedLyricsCount++
                }
            }

            // 2. Save YouTube track high-res artwork, metadata, and LRCLIB synced/plain lyrics
            for (yt in playlist.ytTracks) {
                val safeVid = sanitizeId(yt.videoId)
                val coverFile = File(coversDir, "$safeVid.jpg")
                if (downloadThumbnail(yt.videoId, yt.thumbnailUrl, coverFile)) {
                    coverArtPaths[yt.videoId] = coverFile.absolutePath
                }
                val (artist, title) = YouTubeApi.extractArtistAndTitle(yt.title, yt.channelTitle)
                if (fetchAndSaveLyrics(title, artist, File(lyricsDir, "$safeVid.json"))) {
                    cachedLyricsCount++
                }
            }

            val draft = DownloadedPlaylist(
                id = playlist.id,
                title = playlist.title,
                owner = playlist.owner,
                description = playlist.description,
                isYouTubePlaylist = false,
                downloadedAtMs = System.currentTimeMillis(),
                localTrackIds = playlist.trackIds,
                localAudioPaths = localAudioPaths,
                ytTracks = playlist.ytTracks,
                coverArtPaths = coverArtPaths,
                cachedLyricsCount = cachedLyricsCount,
                sizeBytes = 0L
            )
            val manifestFile = File(plDir, "manifest.json")
            manifestFile.writeText(json.encodeToString(draft))

            val exactBytes = directoryBytes(plDir)
            val finalEntry = draft.copy(sizeBytes = exactBytes)
            manifestFile.writeText(json.encodeToString(finalEntry))
            finalEntry
        }
    }

    suspend fun downloadYouTubePlaylist(
        playlist: YouTubePlaylist,
        tracks: List<YouTubeTrack>
    ): Result<DownloadedPlaylist> = withContext(Dispatchers.IO) {
        runCatching {
            val distinct = tracks.distinctBy { it.videoId }
            val safeId = sanitizeId("yt_${playlist.id}")
            val plDir = File(downloadsRoot, safeId).apply {
                if (exists()) deleteRecursively()
                mkdirs()
            }
            val coversDir = File(plDir, "covers").apply { mkdirs() }
            val lyricsDir = File(plDir, "lyrics").apply { mkdirs() }

            val coverArtPaths = LinkedHashMap<String, String>()
            var cachedLyricsCount = 0

            playlist.thumbnailUrl?.takeIf { it.isNotBlank() }?.let { thumb ->
                val heroFile = File(coversDir, "playlist_cover.jpg")
                if (downloadUrlToFile(thumb, heroFile)) {
                    coverArtPaths["playlist_cover"] = heroFile.absolutePath
                }
            }

            for (yt in distinct) {
                val safeVid = sanitizeId(yt.videoId)
                val coverFile = File(coversDir, "$safeVid.jpg")
                if (downloadThumbnail(yt.videoId, yt.thumbnailUrl, coverFile)) {
                    coverArtPaths[yt.videoId] = coverFile.absolutePath
                }
                val (artist, title) = YouTubeApi.extractArtistAndTitle(yt.title, yt.channelTitle)
                if (fetchAndSaveLyrics(title, artist, File(lyricsDir, "$safeVid.json"))) {
                    cachedLyricsCount++
                }
            }

            val draft = DownloadedPlaylist(
                id = "yt_${playlist.id}",
                title = playlist.title,
                owner = "YouTube",
                description = playlist.description,
                isYouTubePlaylist = true,
                downloadedAtMs = System.currentTimeMillis(),
                localTrackIds = emptyList(),
                localAudioPaths = emptyMap(),
                ytTracks = distinct,
                coverArtPaths = coverArtPaths,
                cachedLyricsCount = cachedLyricsCount,
                sizeBytes = 0L
            )
            val manifestFile = File(plDir, "manifest.json")
            manifestFile.writeText(json.encodeToString(draft))

            val exactBytes = directoryBytes(plDir)
            val finalEntry = draft.copy(sizeBytes = exactBytes)
            manifestFile.writeText(json.encodeToString(finalEntry))
            finalEntry
        }
    }

    suspend fun removeDownloadedPlaylist(playlistId: String): AppStorageStats = withContext(Dispatchers.IO) {
        val primary = File(downloadsRoot, sanitizeId(playlistId))
        val ytVariant = File(downloadsRoot, sanitizeId("yt_$playlistId"))
        runCatching { if (primary.exists()) primary.deleteRecursively() }
        runCatching { if (ytVariant.exists()) ytVariant.deleteRecursively() }
        measureStorageStats()
    }

    suspend fun measureStorageStats(): AppStorageStats = withContext(Dispatchers.IO) {
        val breakdown = measureStorageBreakdown()
        AppStorageStats(
            downloadsBytes = breakdown.downloadsBytes,
            cacheBytes = breakdown.lyricsCacheBytes + breakdown.imageCacheBytes + breakdown.tempFilesBytes,
            appDataBytes = breakdown.appDataBytes,
            totalBytes = breakdown.totalBytes
        )
    }

    suspend fun measureStorageBreakdown(
        inMemoryLyricsCount: Int = 0
    ): AppStorageBreakdown = withContext(Dispatchers.IO) {
        var downloadsBytes = 0L
        var lyricsBytes = 0L
        if (downloadsRoot.exists()) {
            runCatching {
                downloadsRoot.walkBottomUp().forEach { f ->
                    if (f.isFile) {
                        val len = f.length()
                        downloadsBytes += len
                        if (f.parentFile?.name == "lyrics") lyricsBytes += len
                    }
                }
            }
        }
        val imageDir = File(context.cacheDir, "image_cache")
        val coilDir = File(context.cacheDir, "coil3_disk_cache")
        val imageCacheBytes = directoryBytes(imageDir) + directoryBytes(coilDir)
        val tempFilesBytes = (directoryBytes(context.cacheDir) - imageCacheBytes).coerceAtLeast(0L) +
            directoryBytes(context.codeCacheDir)

        val memLyricsApprox = inMemoryLyricsCount.coerceAtLeast(0) * 2048L
        val lyricsCacheBytes = lyricsBytes + memLyricsApprox

        val prefsDir = context.filesDir.parentFile?.let { File(it, "shared_prefs") }
        val prefsBytes = directoryBytes(prefsDir)
        val totalFilesBytes = directoryBytes(context.filesDir)
        val otherFilesBytes = (totalFilesBytes - downloadsBytes).coerceAtLeast(0L)
        val appDataBytes = prefsBytes + otherFilesBytes
        val total = downloadsBytes + imageCacheBytes + tempFilesBytes + appDataBytes
        AppStorageBreakdown(
            downloadsBytes = downloadsBytes,
            lyricsCacheBytes = lyricsCacheBytes,
            imageCacheBytes = imageCacheBytes,
            tempFilesBytes = tempFilesBytes,
            appDataBytes = appDataBytes,
            totalBytes = total
        )
    }

    suspend fun clearAppCache(): AppStorageStats = withContext(Dispatchers.IO) {
        LyricsApi.clearCache()
        YouTubeApi.clearCache()
        runCatching {
            context.cacheDir.listFiles()?.forEach { child ->
                if (child.name != "vibeats_downloads") {
                    child.deleteRecursively()
                }
            }
        }
        runCatching {
            context.codeCacheDir.listFiles()?.forEach { it.deleteRecursively() }
        }
        measureStorageStats()
    }

    suspend fun clearTempFilesOnly(): AppStorageBreakdown = withContext(Dispatchers.IO) {
        runCatching {
            context.cacheDir.listFiles()?.forEach { child ->
                if (child.name != "vibeats_downloads" && child.name != "image_cache" && child.name != "coil3_disk_cache") {
                    child.deleteRecursively()
                }
            }
            context.codeCacheDir.listFiles()?.forEach { it.deleteRecursively() }
        }
        measureStorageBreakdown()
    }

    suspend fun clearImageCacheOnly(): AppStorageBreakdown = withContext(Dispatchers.IO) {
        runCatching {
            File(context.cacheDir, "image_cache").deleteRecursively()
            File(context.cacheDir, "coil3_disk_cache").deleteRecursively()
        }
        measureStorageBreakdown()
    }

    private fun copyUriToFile(uri: Uri, target: File): Boolean {
        return runCatching {
            if (uri.scheme.equals("file", ignoreCase = true)) {
                val src = uri.path?.let { File(it) } ?: return false
                if (!src.exists()) return false
                src.inputStream().use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                true
            } else {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                    true
                } ?: false
            }
        }.getOrDefault(false)
    }

    private fun saveDrawableCover(resId: Int, target: File): Boolean {
        return runCatching {
            val bmp = BitmapFactory.decodeResource(context.resources, resId) ?: return false
            target.outputStream().use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            bmp.recycle()
            target.exists() && target.length() > 0L
        }.getOrDefault(false)
    }

    private fun downloadThumbnail(videoId: String, fallbackUrl: String?, target: File): Boolean {
        val candidates = listOfNotNull(
            "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
            fallbackUrl?.takeIf { it.isNotBlank() }
        ).distinct()
        for (url in candidates) {
            if (downloadUrlToFile(url, target)) return true
        }
        return false
    }

    private fun downloadUrlToFile(urlStr: String, target: File): Boolean {
        return runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 6000
                setRequestProperty("User-Agent", "VIBEATS/10.0 (Android)")
            }
            try {
                if (conn.responseCode !in 200..299) return false
                conn.inputStream.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                target.exists() && target.length() > 0L
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(false)
    }

    private suspend fun fetchAndSaveLyrics(title: String, artist: String, target: File): Boolean {
        val res = runCatching {
            LyricsApi.fetchLyrics(title, artist).getOrNull()
        }.getOrNull() ?: return false
        return runCatching {
            target.writeText(json.encodeToString(res))
            true
        }.getOrDefault(false)
    }

    private fun directoryBytes(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        return runCatching {
            dir.walkBottomUp().filter { it.isFile }.sumOf { it.length() }
        }.getOrDefault(0L)
    }

    private fun sanitizeId(raw: String): String =
        raw.replace(SAFE_ID_REGEX, "_").ifBlank { "playlist" }
}
