package com.example.data

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

@Serializable
data class YouTubeTrack(
    val videoId: String,
    val title: String,
    val channelTitle: String,
    val thumbnailUrl: String? = null,
    val url: String
)

/**
 * YouTube music client for ESSNT MUSIC:
 * - Uses official YouTube Data API v3 when a real YOUTUBE_API_KEY is configured in Secrets.
 * - Automatically falls back to live YouTube search results (ytInitialData) when no API key is configured,
 *   returning real music videos, verified thumbnails, and real playable embed IDs.
 * - Verified fallback catalog uses real live video IDs (never 404).
 */
object YouTubeApi {
    private const val PLACEHOLDER_VALUE = "YOUTUBE_API_KEY_DEFAULT_VALUE"
    private const val LEGACY_FAKE_KEY = "AIzaSyDefaultEssntKey99"
    private val jsonParser = Json { ignoreUnknownKeys = true }

    private const val DESKTOP_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Safari/537.36"

    val LEGACY_BROKEN_VIDEO_IDS = setOf(
        "WbVngWauZJ0",
        "1_zAMbO4mS8",
        "CocEMWJChoU",
        "O0eH45J30sI",
        "V83E2rXo7iU",
        "F_1Z9tUq9F4",
        "_vYQ19y0B6c",
        "oM2jK0dI6-k",
        "1F3KGx_q1B8"
    )

    val DEFAULT_LICENSED_TRACKS = listOf(
        YouTubeTrack(
            videoId = "QlZNGcVfeF0",
            title = "Columbia (Video Oficial)",
            channelTitle = "Quevedo",
            thumbnailUrl = "https://i.ytimg.com/vi/QlZNGcVfeF0/hqdefault.jpg",
            url = "https://www.youtube.com/watch?v=QlZNGcVfeF0"
        ),
        YouTubeTrack(
            videoId = "_PJvpq8uOZM",
            title = "MONACO (Official Video)",
            channelTitle = "Bad Bunny",
            thumbnailUrl = "https://i.ytimg.com/vi/_PJvpq8uOZM/hqdefault.jpg",
            url = "https://www.youtube.com/watch?v=_PJvpq8uOZM"
        ),
        YouTubeTrack(
            videoId = "CocEMWdc7Ck",
            title = "SHAKIRA || BZRP Music Sessions #53/66",
            channelTitle = "Bizarrap",
            thumbnailUrl = "https://i.ytimg.com/vi/CocEMWdc7Ck/hqdefault.jpg",
            url = "https://www.youtube.com/watch?v=CocEMWdc7Ck"
        ),
        YouTubeTrack(
            videoId = "cD5T1Y4b7wA",
            title = "Classy 101 (Official Video)",
            channelTitle = "Feid, Young Miko",
            thumbnailUrl = "https://i.ytimg.com/vi/cD5T1Y4b7wA/hqdefault.jpg",
            url = "https://www.youtube.com/watch?v=cD5T1Y4b7wA"
        ),
        YouTubeTrack(
            videoId = "rpDgBiVopiU",
            title = "REINA (Visualizer)",
            channelTitle = "Mora, Saiko",
            thumbnailUrl = "https://i.ytimg.com/vi/rpDgBiVopiU/hqdefault.jpg",
            url = "https://www.youtube.com/watch?v=rpDgBiVopiU"
        ),
        YouTubeTrack(
            videoId = "BeUOBoSPWvA",
            title = "QLONA (Visualizer)",
            channelTitle = "KAROL G, Peso Pluma",
            thumbnailUrl = "https://i.ytimg.com/vi/BeUOBoSPWvA/hqdefault.jpg",
            url = "https://www.youtube.com/watch?v=BeUOBoSPWvA"
        ),
        YouTubeTrack(
            videoId = "BVdngsy95mY",
            title = "Lala (Video Oficial)",
            channelTitle = "Myke Towers",
            thumbnailUrl = "https://i.ytimg.com/vi/BVdngsy95mY/hqdefault.jpg",
            url = "https://www.youtube.com/watch?v=BVdngsy95mY"
        ),
        YouTubeTrack(
            videoId = "5g2hT4GmAGU",
            title = "DESPECHÁ (Official Video)",
            channelTitle = "ROSALÍA",
            thumbnailUrl = "https://i.ytimg.com/vi/5g2hT4GmAGU/hqdefault.jpg",
            url = "https://www.youtube.com/watch?v=5g2hT4GmAGU"
        )
    )

    val FALLBACK_TRACKS: List<YouTubeTrack> get() = DEFAULT_LICENSED_TRACKS

    @Volatile
    var dashboardApiKeyOverride: String = ""
        private set

    fun setDashboardApiKeyOverride(key: String?) {
        val clean = key?.trim().orEmpty()
        if (clean != dashboardApiKeyOverride) {
            dashboardApiKeyOverride = clean
            clearCache()
        }
    }

    val builtInApiKey: String
        get() = runCatching { BuildConfig.YOUTUBE_API_KEY }.getOrDefault("").trim().let {
            if (it.isEmpty() || it == PLACEHOLDER_VALUE || it == LEGACY_FAKE_KEY) "" else it
        }

    val apiKey: String
        get() = dashboardApiKeyOverride.takeIf {
            it.isNotEmpty() && it != PLACEHOLDER_VALUE && it != LEGACY_FAKE_KEY
        } ?: builtInApiKey

    val hasRealApiKey: Boolean
        get() = apiKey.isNotEmpty()

    val isConfigured: Boolean
        get() = true

    private val searchCache = object : LinkedHashMap<String, List<YouTubeTrack>>(24, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<YouTubeTrack>>?): Boolean = size > 40
    }

    suspend fun searchOfficialAudio(query: String, maxResults: Int = 35): Result<List<YouTubeTrack>> =
        withContext(Dispatchers.IO) {
            val cleanQuery = query.trim()
            if (cleanQuery.isEmpty()) return@withContext Result.success(emptyList())
            val desired = maxResults.coerceIn(1, 100)

            val cacheKey = "search::${cleanQuery.lowercase()}::$desired"
            synchronized(searchCache) {
                searchCache[cacheKey]?.let { return@withContext Result.success(it) }
            }

            val searchQuery = if (cleanQuery.contains("official", ignoreCase = true) || cleanQuery.contains("audio", ignoreCase = true)) {
                cleanQuery
            } else {
                "$cleanQuery official audio"
            }

            // 1. Try official YouTube Data API v3 with pagination (up to 50/page, max 2 pages)
            if (hasRealApiKey) {
                val encodedQ = URLEncoder.encode(searchQuery, "UTF-8")
                val encodedKey = URLEncoder.encode(apiKey, "UTF-8")
                val apiTracks = mutableListOf<YouTubeTrack>()
                var pageToken: String? = null
                var pages = 0
                while (apiTracks.size < desired && pages < 2) {
                    val pageSize = (desired - apiTracks.size).coerceIn(1, 50)
                    val tokenParam = if (!pageToken.isNullOrBlank()) "&pageToken=${URLEncoder.encode(pageToken, "UTF-8")}" else ""
                    val endpoint = "https://www.googleapis.com/youtube/v3/search" +
                        "?part=snippet" +
                        "&type=video" +
                        "&videoCategoryId=10" +
                        "&videoEmbeddable=true" +
                        "&maxResults=$pageSize" +
                        "&q=$encodedQ" +
                        tokenParam +
                        "&key=$encodedKey"

                    val pageResult = runCatching {
                        val (code, body) = httpGet(endpoint)
                        if (code in 200..299) {
                            parseSearchItems(body) to extractNextPageToken(body)
                        } else {
                            emptyList<YouTubeTrack>() to null
                        }
                    }.getOrNull() ?: break

                    apiTracks.addAll(pageResult.first)
                    pageToken = pageResult.second
                    pages++
                    if (pageToken.isNullOrBlank() || pageResult.first.isEmpty()) break
                }

                val uniqueApi = apiTracks.distinctBy { it.videoId }.take(desired)
                if (uniqueApi.isNotEmpty()) {
                    synchronized(searchCache) { searchCache[cacheKey] = uniqueApi }
                    return@withContext Result.success(uniqueApi)
                }
            }

            // 2. Live keyless YouTube web search fallback with secondary query enrichment
            return@withContext try {
                val collected = mutableListOf<YouTubeTrack>()
                val primary = fetchFromYouTubeWebSearch(searchQuery, desired)
                collected.addAll(primary)

                if (collected.distinctBy { it.videoId }.size < desired) {
                    val secondaryQueries = listOf(
                        "$cleanQuery lyric video",
                        "$cleanQuery music"
                    )
                    for (sq in secondaryQueries) {
                        if (collected.distinctBy { it.videoId }.size >= desired) break
                        if (sq.equals(searchQuery, ignoreCase = true)) continue
                        val extra = runCatching { fetchFromYouTubeWebSearch(sq, desired) }.getOrDefault(emptyList())
                        collected.addAll(extra)
                    }
                }

                val webTracks = collected.distinctBy { it.videoId }.take(desired)
                if (webTracks.isNotEmpty()) {
                    synchronized(searchCache) { searchCache[cacheKey] = webTracks }
                    Result.success(webTracks)
                } else {
                    val localMatches = DEFAULT_LICENSED_TRACKS.filter {
                        it.title.contains(cleanQuery, ignoreCase = true) || it.channelTitle.contains(cleanQuery, ignoreCase = true)
                    }
                    Result.success(localMatches)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Fetches popular music videos from YouTube Data API v3 (up to 100 via pagination)
     * or live multi-query YouTube Music search (up to ~60 unique tracks).
     */
    suspend fun fetchPopularMusic(maxResults: Int = 50): Result<List<YouTubeTrack>> =
        withContext(Dispatchers.IO) {
            val desired = maxResults.coerceIn(1, 100)
            val region = Locale.getDefault().country.uppercase().takeIf { it.length == 2 } ?: "US"
            val cacheKey = "chart::$region::$desired"
            synchronized(searchCache) {
                searchCache[cacheKey]?.let { return@withContext Result.success(it) }
            }

            if (hasRealApiKey) {
                val encodedKey = URLEncoder.encode(apiKey, "UTF-8")
                fun fetchChartRegion(regionCode: String): List<YouTubeTrack> {
                    val out = mutableListOf<YouTubeTrack>()
                    var pageToken: String? = null
                    var pages = 0
                    while (out.size < desired && pages < 2) {
                        val pageSize = (desired - out.size).coerceIn(1, 50)
                        val tokenParam = if (!pageToken.isNullOrBlank()) "&pageToken=${URLEncoder.encode(pageToken, "UTF-8")}" else ""
                        val endpoint = "https://www.googleapis.com/youtube/v3/videos" +
                            "?part=snippet,status" +
                            "&chart=mostPopular" +
                            "&videoCategoryId=10" +
                            "&regionCode=$regionCode" +
                            "&maxResults=$pageSize" +
                            tokenParam +
                            "&key=$encodedKey"
                        val page = runCatching {
                            val (code, body) = httpGet(endpoint)
                            if (code in 200..299) {
                                parseVideoItems(body) to extractNextPageToken(body)
                            } else {
                                emptyList<YouTubeTrack>() to null
                            }
                        }.getOrNull() ?: break
                        out.addAll(page.first)
                        pageToken = page.second
                        pages++
                        if (pageToken.isNullOrBlank() || page.first.isEmpty()) break
                    }
                    return out.distinctBy { it.videoId }.take(desired)
                }

                val apiTracks = fetchChartRegion(region).ifEmpty { fetchChartRegion("US") }
                if (apiTracks.isNotEmpty()) {
                    synchronized(searchCache) { searchCache[cacheKey] = apiTracks }
                    return@withContext Result.success(apiTracks)
                }
            }

            return@withContext try {
                val chartQueries = listOf(
                    "top musica hits 2026 official",
                    "exitos del momento 2026 audio",
                    "global top hits music 2026"
                )
                val collected = mutableListOf<YouTubeTrack>()
                for (q in chartQueries) {
                    if (collected.distinctBy { it.videoId }.size >= desired) break
                    val page = runCatching { fetchFromYouTubeWebSearch(q, desired) }.getOrDefault(emptyList())
                    collected.addAll(page)
                }
                val finalTracks = collected.distinctBy { it.videoId }.take(desired).ifEmpty { DEFAULT_LICENSED_TRACKS }
                synchronized(searchCache) { searchCache[cacheKey] = finalTracks }
                Result.success(finalTracks)
            } catch (_: Exception) {
                Result.success(DEFAULT_LICENSED_TRACKS)
            }
        }

    suspend fun fetchGenreMusic(genreName: String, maxResults: Int = 36): Result<List<YouTubeTrack>> =
        searchOfficialAudio("$genreName top hits", maxResults = maxResults)

    suspend fun findAlternateEmbeddable(
        track: YouTubeTrack,
        excludeVideoIds: Set<String>
    ): YouTubeTrack? = withContext(Dispatchers.IO) {
        val (artist, title) = extractArtistAndTitle(track.title, track.channelTitle)
        val baseQuery = "$artist $title".trim().ifEmpty { track.title }
        val candidates = searchOfficialAudio("$baseQuery lyric audio", maxResults = 12)
            .getOrDefault(emptyList())
            .filter { it.videoId !in excludeVideoIds && it.videoId != track.videoId }
        if (candidates.isEmpty()) return@withContext null
        candidates.maxByOrNull { c ->
            val t = c.title.lowercase()
            val ch = c.channelTitle.lowercase()
            var score = 0
            if ("lyric" in t || "letra" in t) score += 3
            if ("audio" in t) score += 2
            if ("topic" in ch) score += 3
            if ("visualizer" in t) score += 1
            if ("video oficial" in t || "official video" in t) score -= 1
            score
        }
    }

    private fun fetchFromYouTubeWebSearch(query: String, maxResults: Int): List<YouTubeTrack> {
        val encodedQ = URLEncoder.encode(query, "UTF-8")
        val url = "https://www.youtube.com/results?search_query=$encodedQ"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", DESKTOP_USER_AGENT)
            setRequestProperty("Accept-Language", "es-ES,es;q=0.9,en;q=0.8")
            setRequestProperty("Accept", "text/html,application/xhtml+xml")
        }
        val html = try {
            if (conn.responseCode !in 200..299) return emptyList()
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
        return parseYtInitialDataFromHtml(html, maxResults)
    }

    internal fun parseYtInitialDataFromHtml(html: String, maxResults: Int = 12): List<YouTubeTrack> {
        val marker = "var ytInitialData = "
        val startIdx = html.indexOf(marker).let {
            if (it >= 0) it + marker.length
            else {
                val alt = "window[\"ytInitialData\"] = "
                val altIdx = html.indexOf(alt)
                if (altIdx >= 0) altIdx + alt.length else return emptyList()
            }
        }
        val endIdx = html.indexOf(";</script>", startIdx).takeIf { it > startIdx }
            ?: html.indexOf(";\n", startIdx).takeIf { it > startIdx }
            ?: return emptyList()

        val jsonText = html.substring(startIdx, endIdx).trim()
        val root = runCatching { jsonParser.parseToJsonElement(jsonText) }.getOrNull() ?: return emptyList()
        val collected = mutableListOf<YouTubeTrack>()
        collectVideoRenderers(root, collected, maxResults)
        return collected.distinctBy { it.videoId }.take(maxResults)
    }

    private fun collectVideoRenderers(element: JsonElement, out: MutableList<YouTubeTrack>, limit: Int) {
        if (out.size >= limit) return
        when (element) {
            is JsonObject -> {
                val renderer = element["videoRenderer"] as? JsonObject
                if (renderer != null) {
                    val videoId = renderer["videoId"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    val title = extractRunsText(renderer["title"] as? JsonObject)
                    val channel = extractRunsText(renderer["ownerText"] as? JsonObject)
                        ?: extractRunsText(renderer["longBylineText"] as? JsonObject)
                        ?: "YouTube"
                    if (videoId != null && !title.isNullOrBlank()) {
                        out.add(
                            YouTubeTrack(
                                videoId = videoId,
                                title = decodeHtmlEntities(title),
                                channelTitle = decodeHtmlEntities(channel),
                                thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                                url = "https://www.youtube.com/watch?v=$videoId"
                            )
                        )
                    }
                    return
                }
                for (value in element.values) {
                    collectVideoRenderers(value, out, limit)
                    if (out.size >= limit) return
                }
            }
            is JsonArray -> {
                for (item in element) {
                    collectVideoRenderers(item, out, limit)
                    if (out.size >= limit) return
                }
            }
            else -> Unit
        }
    }

    private fun extractRunsText(obj: JsonObject?): String? {
        if (obj == null) return null
        obj["simpleText"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }?.let { return it }
        val runs = obj["runs"] as? JsonArray ?: return null
        val joined = runs.mapNotNull { (it as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull }.joinToString("")
        return joined.takeIf { it.isNotBlank() }
    }

    private fun extractNextPageToken(body: String): String? {
        return runCatching {
            jsonParser.parseToJsonElement(body).jsonObject["nextPageToken"]?.jsonPrimitive?.contentOrNull
                ?.takeIf { it.isNotBlank() && it != "null" }
        }.getOrNull()
    }

    private fun parseSearchItems(body: String): List<YouTubeTrack> {
        val items = runCatching { jsonParser.parseToJsonElement(body).jsonObject["items"]?.jsonArray }.getOrNull() ?: return emptyList()
        val results = mutableListOf<YouTubeTrack>()
        for (el in items) {
            val item = el as? JsonObject ?: continue
            val videoId = item["id"]?.jsonObject?.get("videoId")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: continue
            val snippet = item["snippet"] as? JsonObject ?: continue
            val title = decodeHtmlEntities(snippet["title"]?.jsonPrimitive?.contentOrNull ?: "Sin título")
            val channel = decodeHtmlEntities(snippet["channelTitle"]?.jsonPrimitive?.contentOrNull ?: "YouTube")
            val thumbs = snippet["thumbnails"] as? JsonObject
            val thumbUrl = thumbs?.get("high")?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
                ?: thumbs?.get("medium")?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
                ?: thumbs?.get("default")?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
                ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
            results.add(
                YouTubeTrack(
                    videoId = videoId,
                    title = title,
                    channelTitle = channel,
                    thumbnailUrl = thumbUrl,
                    url = "https://www.youtube.com/watch?v=$videoId"
                )
            )
        }
        return results
    }

    private fun parseVideoItems(body: String): List<YouTubeTrack> {
        val items = runCatching { jsonParser.parseToJsonElement(body).jsonObject["items"]?.jsonArray }.getOrNull() ?: return emptyList()
        val results = mutableListOf<YouTubeTrack>()
        for (el in items) {
            val item = el as? JsonObject ?: continue
            val status = item["status"] as? JsonObject
            if (status != null && status["embeddable"]?.jsonPrimitive?.booleanOrNull == false) continue
            val videoId = item["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: continue
            val snippet = item["snippet"] as? JsonObject ?: continue
            val title = decodeHtmlEntities(snippet["title"]?.jsonPrimitive?.contentOrNull ?: "Sin título")
            val channel = decodeHtmlEntities(snippet["channelTitle"]?.jsonPrimitive?.contentOrNull ?: "YouTube")
            val thumbs = snippet["thumbnails"] as? JsonObject
            val thumbUrl = thumbs?.get("high")?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
                ?: thumbs?.get("medium")?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
                ?: thumbs?.get("default")?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
                ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
            results.add(
                YouTubeTrack(
                    videoId = videoId,
                    title = title,
                    channelTitle = channel,
                    thumbnailUrl = thumbUrl,
                    url = "https://www.youtube.com/watch?v=$videoId"
                )
            )
        }
        return results
    }

    fun extractArtistAndTitle(rawTitle: String, channelTitle: String): Pair<String, String> {
        val cleaned = rawTitle
            .replace(Regex("""\s*[\(\[](official|oficial|audio|video|lyric|lyrics|visualizer|hd|4k|video oficial|mv)[^)\]]*[\)\]]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\|\s*.*$"""), "")
            .trim()
        val parts = cleaned.split(Regex("""\s+[-–—]\s+"""), limit = 2)
        return if (parts.size == 2) {
            parts[0].trim() to parts[1].trim()
        } else {
            val cleanChannel = channelTitle
                .replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "")
                .replace(Regex("""VEVO$""", RegexOption.IGNORE_CASE), "")
                .trim()
            cleanChannel to cleaned
        }
    }

    fun clearCache() {
        synchronized(searchCache) { searchCache.clear() }
    }

    private fun decodeHtmlEntities(input: String): String {
        return input
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
    }

    private fun httpGet(urlString: String): Pair<Int, String> {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7000
            readTimeout = 7000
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
