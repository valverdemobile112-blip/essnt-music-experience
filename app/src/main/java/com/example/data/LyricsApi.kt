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
        return out.sortedBy { it.at }
    }

    private fun cleanForLyrics(raw: String): String {
        return raw
            .replace(Regex("""\s*[\(\[](official|oficial|audio|video|lyric|lyrics|letra|visualizer|hd|4k|video oficial|mv|en vivo|live|clip|version|remastered)[^)\]]*[\)\]]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*[\(\[]?(feat\.?|ft\.?|with)\s+[^)\]|]+[\)\]]?""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*[\|•].*$"""), "")
            .replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""VEVO$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun pickBestRecord(arr: JSONArray): JSONObject? {
        var bestSynced: JSONObject? = null
        var bestPlain: JSONObject? = null
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val rawSynced = item.optString("syncedLyrics", "")
            val rawPlain = item.optString("plainLyrics", "")
            val hasSynced = rawSynced.isNotBlank() && rawSynced != "null"
            val hasPlain = rawPlain.isNotBlank() && rawPlain != "null"
            if (hasSynced) {
                bestSynced = item
                break
            }
            if (hasPlain && bestPlain == null) bestPlain = item
        }
        return bestSynced ?: bestPlain
    }

    private fun recordToResult(record: JSONObject): LyricsResult? {
        val rawSynced = record.optString("syncedLyrics", "").takeIf { it.isNotBlank() && it != "null" }
        val rawPlain = record.optString("plainLyrics", "").takeIf { it.isNotBlank() && it != "null" }
        val synced = rawSynced?.let { parseLrc(it) }?.takeIf { it.isNotEmpty() }
        if (synced == null && rawPlain == null) return null
        return LyricsResult(synced = synced, plain = rawPlain?.trim(), source = "LRCLIB")
    }

    suspend fun fetchLyrics(title: String, artist: String, trackId: String? = null): Result<LyricsResult> =
        withContext(Dispatchers.IO) {
            val cleanTitle = cleanForLyrics(title).ifBlank { title.trim() }
            val primaryArtist = cleanForLyrics(artist)
                .split(",", "&", "/", " x ", " X ")
                .firstOrNull()?.trim().orEmpty()
                .ifBlank { cleanForLyrics(artist) }
            val cacheKey = "${cleanTitle.lowercase()}::${primaryArtist.lowercase()}"
            synchronized(cache) {
                cache[cacheKey]?.let { return@withContext Result.success(it) }
            }

            try {
                val encTitle = URLEncoder.encode(cleanTitle, "UTF-8")
                val encArtist = URLEncoder.encode(primaryArtist, "UTF-8")
                var record: JSONObject? = null

                // 1. Exact match
                val exactResponse = httpGet("https://lrclib.net/api/get?track_name=$encTitle&artist_name=$encArtist")
                if (exactResponse.first == 200) {
                    record = JSONObject(exactResponse.second)
                }

                // 2. Structured search by track + artist (prefer synced LRC)
                if (record == null || recordToResult(record)?.synced.isNullOrEmpty()) {
                    val searchResp = httpGet("https://lrclib.net/api/search?track_name=$encTitle&artist_name=$encArtist")
                    if (searchResp.first == 200) {
                        val candidate = pickBestRecord(JSONArray(searchResp.second))
                        if (candidate != null && (record == null || !recordToResult(candidate)?.synced.isNullOrEmpty())) {
                            record = candidate
                        }
                    }
                }

                // 3. Broad free-text query fallback (handles "Artist - Title" YouTube variations)
                if (record == null || recordToResult(record)?.synced.isNullOrEmpty()) {
                    val q = URLEncoder.encode("$primaryArtist $cleanTitle".trim(), "UTF-8")
                    val qResp = httpGet("https://lrclib.net/api/search?q=$q")
                    if (qResp.first == 200) {
                        val candidate = pickBestRecord(JSONArray(qResp.second))
                        if (candidate != null && (record == null || !recordToResult(candidate)?.synced.isNullOrEmpty())) {
                            record = candidate
                        }
                    }
                }

                // 4. Title-only fallback if artist was a channel name / mismatch
                if (record == null && cleanTitle.length >= 3) {
                    val tResp = httpGet("https://lrclib.net/api/search?q=$encTitle")
                    if (tResp.first == 200) {
                        record = pickBestRecord(JSONArray(tResp.second))
                    }
                }

                val result = record?.let { recordToResult(it) }
                if (result != null) {
                    synchronized(cache) { cache[cacheKey] = result }
                    return@withContext Result.success(result)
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
