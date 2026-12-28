package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Real lrclib.net client (no API key required) matching src/lib/music.server.ts.
 * Includes timeout handling, memory cache, and LRC timestamp parsing.
 */
object LyricsApi {
    private val cache = object : LinkedHashMap<String, LyricsResult>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, LyricsResult>?): Boolean {
            return size > 48
        }
    }

    private val lrcRegex = Regex("""^\[(\d+):(\d+(?:\.\d+)?)\]\s*(.*)$""")

    fun parseLrc(lrc: String): List<LyricLine> {
        val out = mutableListOf<LyricLine>()
        for (raw in lrc.lineSequence()) {
            val match = lrcRegex.matchEntire(raw.trim()) ?: continue
            val minutes = match.groupValues[1].toFloatOrNull() ?: continue
            val seconds = match.groupValues[2].toFloatOrNull() ?: continue
            val text = match.groupValues[3].trim()
            if (text.isNotEmpty()) {
                out.add(LyricLine(at = minutes * 60f + seconds, text = text))
            }
        }
        return out
    }

    suspend fun fetchLyrics(title: String, artist: String, trackId: String? = null): Result<LyricsResult> =
        withContext(Dispatchers.IO) {
            val cacheKey = "${title.lowercase().trim()}::${artist.lowercase().trim()}"
            synchronized(cache) {
                cache[cacheKey]?.let { return@withContext Result.success(it) }
            }

            try {
                val encTitle = URLEncoder.encode(title.trim(), "UTF-8")
                val encArtist = URLEncoder.encode(artist.trim(), "UTF-8")
                val exactUrl = "https://lrclib.net/api/get?track_name=$encTitle&artist_name=$encArtist"
                val exactResponse = httpGet(exactUrl)
                var record: JSONObject? = null

                if (exactResponse.first == 200) {
                    record = JSONObject(exactResponse.second)
                } else if (exactResponse.first == 404) {
                    val searchUrl = "https://lrclib.net/api/search?track_name=$encTitle&artist_name=$encArtist"
                    val searchResponse = httpGet(searchUrl)
                    if (searchResponse.first == 200) {
                        val arr = JSONArray(searchResponse.second)
                        var fallback: JSONObject? = null
                        for (i in 0 until arr.length()) {
                            val item = arr.optJSONObject(i) ?: continue
                            val hasSynced = !item.optString("syncedLyrics", "").isNullOrBlank() && item.optString("syncedLyrics") != "null"
                            val hasPlain = !item.optString("plainLyrics", "").isNullOrBlank() && item.optString("plainLyrics") != "null"
                            if (hasSynced) {
                                record = item
                                break
                            }
                            if (hasPlain && fallback == null) fallback = item
                        }
                        if (record == null) record = fallback
                    }
                }

                if (record != null) {
                    val rawSynced = record.optString("syncedLyrics", "").takeIf { it.isNotBlank() && it != "null" }
                    val rawPlain = record.optString("plainLyrics", "").takeIf { it.isNotBlank() && it != "null" }
                    val synced = rawSynced?.let { parseLrc(it) }?.takeIf { it.isNotEmpty() }
                    if (synced != null || rawPlain != null) {
                        val result = LyricsResult(
                            synced = synced,
                            plain = rawPlain?.trim(),
                            source = "LRCLIB"
                        )
                        synchronized(cache) { cache[cacheKey] = result }
                        return@withContext Result.success(result)
                    }
                }

                // Fall back to bundled sample lyrics for sample tracks when lrclib has no match
                trackId?.let { Catalog.sampleLyricsFor(it) }?.let { sample ->
                    return@withContext Result.success(sample)
                }
                Result.success(LyricsResult(synced = null, plain = null, source = "LRCLIB"))
            } catch (e: Exception) {
                trackId?.let { Catalog.sampleLyricsFor(it) }?.let { sample ->
                    return@withContext Result.success(sample)
                }
                Result.failure(e)
            }
        }

    suspend fun searchLyricsByQuery(query: String): Result<Triple<String, String, LyricsResult>?> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.isEmpty()) return@withContext Result.success(null)
            try {
                val encQ = URLEncoder.encode(clean, "UTF-8")
                val searchUrl = "https://lrclib.net/api/search?q=$encQ"
                val (code, body) = httpGet(searchUrl)
                if (code == 200) {
                    val arr = JSONArray(body)
                    var best: JSONObject? = null
                    var fallback: JSONObject? = null
                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        val hasSynced = !item.optString("syncedLyrics", "").isNullOrBlank() && item.optString("syncedLyrics") != "null"
                        val hasPlain = !item.optString("plainLyrics", "").isNullOrBlank() && item.optString("plainLyrics") != "null"
                        if (hasSynced) {
                            best = item
                            break
                        }
                        if (hasPlain && fallback == null) fallback = item
                    }
                    val chosen = best ?: fallback
                    if (chosen != null) {
                        val trackName = chosen.optString("trackName", clean)
                        val artistName = chosen.optString("artistName", "LRCLIB")
                        val rawSynced = chosen.optString("syncedLyrics", "").takeIf { it.isNotBlank() && it != "null" }
                        val rawPlain = chosen.optString("plainLyrics", "").takeIf { it.isNotBlank() && it != "null" }
                        val synced = rawSynced?.let { parseLrc(it) }?.takeIf { it.isNotEmpty() }
                        if (synced != null || rawPlain != null) {
                            return@withContext Result.success(
                                Triple(
                                    trackName,
                                    artistName,
                                    LyricsResult(synced = synced, plain = rawPlain?.trim(), source = "LRCLIB")
                                )
                            )
                        }
                    }
                }
                Result.success(null)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private val albumCache = HashMap<String, String>()

    /**
     * Album name for a song, read from the same LRCLIB record that holds its lyrics.
     * Returns null when LRCLIB does not know the song; YouTube itself reports no album.
     */
    suspend fun fetchAlbumName(title: String, artist: String): String? =
        withContext(Dispatchers.IO) {
            val key = "${title.lowercase().trim()}::${artist.lowercase().trim()}"
            synchronized(albumCache) {
                albumCache[key]?.let { return@withContext it.takeIf { name -> name.isNotEmpty() } }
            }
            val found = runCatching {
                val encTitle = URLEncoder.encode(title.trim(), "UTF-8")
                val encArtist = URLEncoder.encode(artist.trim(), "UTF-8")
                val (code, body) = httpGet("https://lrclib.net/api/search?track_name=$encTitle&artist_name=$encArtist")
                if (code != 200) return@runCatching null
                val arr = JSONArray(body)
                var name: String? = null
                for (i in 0 until arr.length()) {
                    val candidate = arr.optJSONObject(i)?.optString("albumName", "")?.trim().orEmpty()
                    if (candidate.isNotEmpty() && candidate != "null") {
                        name = candidate
                        break
                    }
                }
                name
            }.getOrNull()
            // A failed request is not cached, so the next visit retries it.
            if (found != null) synchronized(albumCache) { albumCache[key] = found }
            found
        }

    fun clearCache() {
        synchronized(cache) { cache.clear() }
    }

    private fun httpGet(urlString: String): Pair<Int, String> {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6000
            readTimeout = 6000
            setRequestProperty("User-Agent", "ESSNT-MUSIC/2.0 (Android)")
            setRequestProperty("Accept", "application/json")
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
