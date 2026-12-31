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

    private val multiTimeRegex = Regex("""\[(\d+):(\d+(?:[.:]\d+)?)\]""")
    private val offsetRegex = Regex("""^\[offset:\s*([+-]?\d+)\s*\]$""", RegexOption.IGNORE_CASE)
    private val cleanTagRegex = Regex(
        """\s*[\(\[](official|oficial|audio|video|lyric|lyrics|letra|visualizer|hd|4k|video oficial|mv|en vivo|live|clip|version|remastered|remix|prod\.?|visualizer)[^)\]]*[\)\]]""",
        RegexOption.IGNORE_CASE
    )
    private val cleanFeatRegex = Regex("""\s*[\(\[]?(feat\.?|ft\.?|with)\s+[^)\]|]+[\)\]]?""", RegexOption.IGNORE_CASE)
    private val cleanPipeRegex = Regex("""\s*[\|•].*$""")
    private val cleanTopicRegex = Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE)
    private val cleanVevoRegex = Regex("""VEVO$""", RegexOption.IGNORE_CASE)
    private val whitespaceRegex = Regex("""\s+""")

    fun parseLrc(lrc: String): List<LyricLine> {
        val out = mutableListOf<LyricLine>()
        var offsetSec = 0f
        for (raw in lrc.lineSequence()) {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) continue
            val offMatch = offsetRegex.matchEntire(trimmed)
            if (offMatch != null) {
                offsetSec = (offMatch.groupValues[1].toFloatOrNull() ?: 0f) / 1000f
                continue
            }
            val matches = multiTimeRegex.findAll(trimmed).toList()
            if (matches.isEmpty()) continue
            val text = trimmed.replace(multiTimeRegex, "").trim()
            if (text.isEmpty() || text.startsWith("♪") && text.length == 1) continue
            for (m in matches) {
                val minutes = m.groupValues[1].toFloatOrNull() ?: continue
                val secondsRaw = m.groupValues[2].replace(':', '.')
                val seconds = secondsRaw.toFloatOrNull() ?: continue
                val at = (minutes * 60f + seconds + offsetSec).coerceAtLeast(0f)
                out.add(LyricLine(at = at, text = text))
            }
        }
        return out.sortedBy { it.at }
    }

    private fun cleanForLyrics(raw: String): String {
        return raw
            .replace(cleanTagRegex, "")
            .replace(cleanFeatRegex, "")
            .replace(cleanPipeRegex, "")
            .replace(cleanTopicRegex, "")
            .replace(cleanVevoRegex, "")
            .replace(whitespaceRegex, " ")
            .trim()
    }

    private fun scoreRecord(
        item: JSONObject,
        targetTitle: String,
        targetArtist: String,
        durationSec: Int
    ): Int {
        val rawSynced = item.optString("syncedLyrics", "").takeIf { it.isNotBlank() && it != "null" }
        val rawPlain = item.optString("plainLyrics", "").takeIf { it.isNotBlank() && it != "null" }
        if (rawSynced == null && rawPlain == null) return -10_000

        var score = 0
        val parsedCount = if (rawSynced != null) parseLrc(rawSynced).size else 0
        if (rawSynced != null && parsedCount > 0) {
            score += 200
            // Prefer complete lyrics over short/partial snippets
            score += parsedCount.coerceAtMost(80)
            if (parsedCount < 8) score -= 90
        } else if (rawPlain != null) {
            score += rawPlain.lines().count { it.isNotBlank() }.coerceAtMost(40)
        }

        val recTitle = item.optString("trackName", "").lowercase().trim()
        val recArtist = item.optString("artistName", "").lowercase().trim()
        val tLow = targetTitle.lowercase().trim()
        val aLow = targetArtist.lowercase().trim()

        if (tLow.isNotEmpty()) {
            when {
                recTitle == tLow -> score += 80
                recTitle.contains(tLow) || tLow.contains(recTitle) -> score += 45
                else -> score -= 25
            }
        }
        if (aLow.isNotEmpty()) {
            when {
                recArtist == aLow -> score += 70
                recArtist.contains(aLow) || aLow.contains(recArtist) -> score += 40
                else -> score -= 15
            }
        }

        val recDur = item.optDouble("duration", 0.0).toInt()
        if (durationSec > 10 && recDur > 10) {
            val diff = kotlin.math.abs(recDur - durationSec)
            score += when {
                diff <= 2 -> 120
                diff <= 5 -> 85
                diff <= 10 -> 45
                diff <= 20 -> 10
                diff <= 40 -> -40
                else -> -120
            }
        }
        return score
    }

    private fun pickBestRecord(
        arr: JSONArray,
        targetTitle: String = "",
        targetArtist: String = "",
        durationSec: Int = 0
    ): JSONObject? {
        var best: JSONObject? = null
        var bestScore = Int.MIN_VALUE
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val sc = scoreRecord(item, targetTitle, targetArtist, durationSec)
            if (sc > bestScore) {
                bestScore = sc
                best = item
            }
        }
        return if (bestScore > -5000) best else null
    }

    private fun recordToResult(record: JSONObject): LyricsResult? {
        val rawSynced = record.optString("syncedLyrics", "").takeIf { it.isNotBlank() && it != "null" }
        val rawPlain = record.optString("plainLyrics", "").takeIf { it.isNotBlank() && it != "null" }
        val synced = rawSynced?.let { parseLrc(it) }?.takeIf { it.isNotEmpty() }
        if (synced == null && rawPlain == null) return null
        return LyricsResult(synced = synced, plain = rawPlain?.trim(), source = "LRCLIB")
    }

    suspend fun fetchLyrics(
        title: String,
        artist: String,
        trackId: String? = null,
        durationSec: Int = 0
    ): Result<LyricsResult> =
        withContext(Dispatchers.IO) {
            val cleanTitle = cleanForLyrics(title).ifBlank { title.trim() }
            val primaryArtist = cleanForLyrics(artist)
                .split(",", "&", "/", " x ", " X ")
                .firstOrNull()?.trim().orEmpty()
                .ifBlank { cleanForLyrics(artist) }
            val cacheKey = "${cleanTitle.lowercase()}::${primaryArtist.lowercase()}::${if (durationSec > 10) durationSec / 5 else 0}"
            synchronized(cache) {
                cache[cacheKey]?.let { return@withContext Result.success(it) }
            }

            try {
                val encTitle = URLEncoder.encode(cleanTitle, "UTF-8")
                val encArtist = URLEncoder.encode(primaryArtist, "UTF-8")
                var bestRecord: JSONObject? = null
                var bestScore = Int.MIN_VALUE

                fun consider(candidate: JSONObject?) {
                    if (candidate == null) return
                    val sc = scoreRecord(candidate, cleanTitle, primaryArtist, durationSec)
                    if (sc > bestScore) {
                        bestScore = sc
                        bestRecord = candidate
                    }
                }

                // 1. Exact match (with duration hint if available)
                val durParam = if (durationSec > 10) "&duration=$durationSec" else ""
                val exactResponse = httpGet("https://lrclib.net/api/get?track_name=$encTitle&artist_name=$encArtist$durParam")
                if (exactResponse.first == 200) {
                    consider(JSONObject(exactResponse.second))
                }

                // 2. Structured search by track + artist (duration-aware & completeness-aware)
                if (bestScore < 330) {
                    val searchResp = httpGet("https://lrclib.net/api/search?track_name=$encTitle&artist_name=$encArtist")
                    if (searchResp.first == 200) {
                        consider(pickBestRecord(JSONArray(searchResp.second), cleanTitle, primaryArtist, durationSec))
                    }
                }

                // 3. Broad free-text query fallback (handles "Artist - Title" YouTube variations)
                if (bestScore < 260) {
                    val q = URLEncoder.encode("$primaryArtist $cleanTitle".trim(), "UTF-8")
                    val qResp = httpGet("https://lrclib.net/api/search?q=$q")
                    if (qResp.first == 200) {
                        consider(pickBestRecord(JSONArray(qResp.second), cleanTitle, primaryArtist, durationSec))
                    }
                }

                // 4. Title-only fallback if artist was a channel name / mismatch
                if (bestScore < 200 && cleanTitle.length >= 3) {
                    val tResp = httpGet("https://lrclib.net/api/search?q=$encTitle")
                    if (tResp.first == 200) {
                        consider(pickBestRecord(JSONArray(tResp.second), cleanTitle, primaryArtist, durationSec))
                    }
                }

                val result = bestRecord?.let { recordToResult(it) }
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

    private val albumCache = object : LinkedHashMap<String, String>(48, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean = size > 160
    }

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
        synchronized(albumCache) { albumCache.clear() }
    }

    private fun httpGet(urlString: String): Pair<Int, String> {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6000
            readTimeout = 6000
            setRequestProperty("User-Agent", "VIBEATS/9.0 (Android)")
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
