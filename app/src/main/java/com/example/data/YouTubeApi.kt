package com.example.data

import com.example.BuildConfig
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
import java.text.Normalizer
import java.util.Locale

@Serializable
data class YouTubeTrack(
    val videoId: String,
    val title: String,
    val channelTitle: String,
    val thumbnailUrl: String? = null,
    val url: String
)

internal data class CandidateTrack(
    val track: YouTubeTrack,
    val durationSec: Int? = null,
    val isLive: Boolean = false,
    val categoryId: String? = null
)

/**
 * YouTube music client for VIBEATS:
 * - Uses official YouTube Data API v3 when a real YOUTUBE_API_KEY is configured in Secrets.
 * - Automatically falls back to public YouTube web search results (ytInitialData) when no API key is set.
 * - Uses progressive query expansion, accent-insensitive normalization, musical relevance ranking,
 *   variant preservation (remix, live, acoustic, indie), and unavailable/noise filtering.
 */
object YouTubeApi {
    private const val PLACEHOLDER_VALUE = "YOUTUBE_API_KEY_DEFAULT_VALUE"
    private const val LEGACY_FAKE_KEY = "AIzaSyDefaultEssntKey99"
    private val jsonParser = Json { ignoreUnknownKeys = true }

    private const val DESKTOP_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Safari/537.36"

    private val EXTRACT_NOISE_REGEX = Regex(
        """\s*[\(\[](?:official|oficial|audio|video|lyric|lyrics|letra|visualizer|hd|4k|video oficial|audio oficial|lyric video|mv|en vivo|live|clip|subtitulad[oa]|sub español|remastered|remaster)[^)\]]*[\)\]]""",
        RegexOption.IGNORE_CASE
    )
    private val EXTRACT_PIPE_REGEX = Regex("""\s*[|•]\s*.*$""")
    private val EXTRACT_DASH_SPLIT_REGEX = Regex("""\s+[-–—]\s+""")
    private val TOPIC_SUFFIX_REGEX = Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE)
    private val VEVO_SUFFIX_REGEX = Regex("""VEVO$""", RegexOption.IGNORE_CASE)
    private val CHANNEL_NOISE_SUFFIX_REGEX = Regex("""\s*(?:official|oficial|music|canal oficial|records|entertainment|tv)$""", RegexOption.IGNORE_CASE)
    private val WHITESPACE_REGEX = Regex("""\s+""")
    private val FEAT_WORD_REGEX = Regex("""\b(feat\.?|ft\.?|con|with)\b""", RegexOption.IGNORE_CASE)
    private val SEARCH_SYMBOLS_REGEX = Regex("""[|•·()\[\]"']""")
    private val CANONICAL_TITLE_NOISE_REGEX = Regex("""\b(official|oficial|audio|video|lyric|lyrics|letra|visualizer|hd|4k|mv|remastered)\b""")
    private val CANONICAL_ARTIST_NOISE_REGEX = Regex("""\b(topic|vevo|official|oficial|music)\b""")
    private val DIACRITICS_REGEX = Regex("""\p{InCombiningDiacriticalMarks}+""")
    private val NON_ALNUM_REGEX = Regex("""[^a-z0-9\s]+""")
    private val HTML_DEC_ENTITY_REGEX = Regex("""&#(\d+);""")
    private val HTML_HEX_ENTITY_REGEX = Regex("""&#x([0-9a-fA-F]+);""")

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

    private val UNAVAILABLE_TITLES = setOf(
        "deleted video",
        "[deleted video]",
        "private video",
        "[private video]",
        "video no disponible",
        "unavailable video"
    )

    private val NOISE_KEYWORDS = listOf(
        "reaction", "reaccion", "reacts to", "reaccionando", "tutorial", "review",
        "podcast", "unboxing", "gameplay", "interview", "entrevista", "documentary",
        "behind the scenes", "making of", "trailer", "#shorts", "shorts"
    )

    private val VARIANT_KEYWORDS = listOf(
        "remix", "acoustic", "acustico", "live", "en vivo", "cover", "karaoke",
        "instrumental", "slowed", "reverb", "sped up", "nightcore", "version", "session", "unplugged"
    )

    private val LONG_FORM_INTENT = listOf(
        "mix", "playlist", "album", "full album", "session", "sesion", "hour", "hora", "horas", "concert", "concierto"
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

    private val searchCache = object : LinkedHashMap<String, List<YouTubeTrack>>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<YouTubeTrack>>?): Boolean = size > 56
    }

    private val inFlightMutex = Mutex()
    private val inFlightSearches = HashMap<String, CompletableDeferred<Result<List<YouTubeTrack>>>>()

    suspend fun searchOfficialAudio(query: String, maxResults: Int = 35): Result<List<YouTubeTrack>> {
        val cleanQuery = query.trim().replace(WHITESPACE_REGEX, " ")
        if (cleanQuery.isEmpty()) return Result.success(emptyList())
        val desired = maxResults.coerceIn(1, 100)
        val cacheKey = "search_v2::${normalizeText(cleanQuery)}::$desired"
        synchronized(searchCache) {
            searchCache[cacheKey]?.let { return Result.success(it) }
        }

        val (deferred, isOwner) = inFlightMutex.withLock {
            val existing = inFlightSearches[cacheKey]
            if (existing != null) {
                existing to false
            } else {
                val created = CompletableDeferred<Result<List<YouTubeTrack>>>()
                inFlightSearches[cacheKey] = created
                created to true
            }
        }
        if (!isOwner) return deferred.await()

        return try {
            val res = executeSearchOfficialAudio(cleanQuery, desired, cacheKey)
            deferred.complete(res)
            res
        } catch (t: Throwable) {
            deferred.completeExceptionally(t)
            throw t
        } finally {
            inFlightMutex.withLock { inFlightSearches.remove(cacheKey) }
        }
    }

    private suspend fun executeSearchOfficialAudio(
        cleanQuery: String,
        desired: Int,
        cacheKey: String
    ): Result<List<YouTubeTrack>> =
        withContext(Dispatchers.IO) {
            val queryPlan = buildProgressiveQueries(cleanQuery)

            // 1. Official YouTube Data API v3 with progressive fallback (up to 2 pages per top query)
            if (hasRealApiKey) {
                val collected = mutableListOf<CandidateTrack>()
                for ((idx, qVariant) in queryPlan.withIndex()) {
                    if (collected.distinctBy { it.track.videoId }.size >= desired && idx >= 1) break
                    val encodedQ = URLEncoder.encode(qVariant, "UTF-8")
                    val encodedKey = URLEncoder.encode(apiKey, "UTF-8")
                    var pageToken: String? = null
                    var pages = 0
                    val maxPages = if (idx == 0) 2 else 1
                    while (collected.distinctBy { it.track.videoId }.size < desired + 10 && pages < maxPages) {
                        val pageSize = (desired - collected.size).coerceIn(10, 50)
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
                                parseSearchItems(body).map { CandidateTrack(it, categoryId = "10") } to extractNextPageToken(body)
                            } else {
                                emptyList<CandidateTrack>() to null
                            }
                        }.getOrNull() ?: break

                        collected.addAll(pageResult.first)
                        pageToken = pageResult.second
                        pages++
                        if (pageToken.isNullOrBlank() || pageResult.first.isEmpty()) break
                    }
                    // If the exact primary query already returned plenty of strong matches, skip extra API calls
                    if (idx == 0 && collected.distinctBy { it.track.videoId }.size >= desired) break
                }

                val rankedApi = rankAndDeduplicate(collected, cleanQuery, desired)
                if (rankedApi.isNotEmpty()) {
                    synchronized(searchCache) { searchCache[cacheKey] = rankedApi }
                    return@withContext Result.success(rankedApi)
                }
            }

            // 2. Public keyless YouTube web search with progressive discovery & relevance ranking
            return@withContext try {
                val collected = mutableListOf<CandidateTrack>()
                val targetPool = (desired + 18).coerceAtMost(85)
                for ((idx, qVariant) in queryPlan.withIndex()) {
                    val uniqueSoFar = collected.distinctBy { it.track.videoId }.size
                    if (uniqueSoFar >= targetPool && idx >= 1) break
                    if (idx >= 2 && uniqueSoFar >= desired) break
                    val extra = runCatching { fetchCandidatesFromWebSearch(qVariant, desired) }.getOrDefault(emptyList())
                    collected.addAll(extra)
                }

                val rankedWeb = rankAndDeduplicate(collected, cleanQuery, desired)
                if (rankedWeb.isNotEmpty()) {
                    synchronized(searchCache) { searchCache[cacheKey] = rankedWeb }
                    Result.success(rankedWeb)
                } else {
                    val normQ = normalizeText(cleanQuery)
                    val localMatches = MusicContentFilter.filterTracks(DEFAULT_LICENSED_TRACKS, trustedMusicCatalog = true).filter {
                        normalizeText(it.title).contains(normQ) || normalizeText(it.channelTitle).contains(normQ)
                    }
                    Result.success(localMatches)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Generates progressive query variants without restricting results to "official audio" on pass 1,
     * allowing indie uploads, Topic tracks, alternate spellings, acoustic, remix, and live versions.
     */
    internal fun buildProgressiveQueries(rawQuery: String): List<String> {
        val clean = rawQuery.trim().replace(WHITESPACE_REGEX, " ")
        val stripped = stripDiacritics(clean)
        val simplified = clean
            .replace(FEAT_WORD_REGEX, " ")
            .replace(SEARCH_SYMBOLS_REGEX, " ")
            .replace(EXTRACT_DASH_SPLIT_REGEX, " ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
        val normClean = normalizeText(clean)
        val hasMusicHint = normClean.contains("official") || normClean.contains("audio") ||
            normClean.contains("music") || normClean.contains("lyric") || normClean.contains("topic") ||
            VARIANT_KEYWORDS.any { normClean.contains(it) }

        return buildList {
            // 1. Exact user query (discovers official, indie, Topic, acoustic, live, remix naturally)
            add(clean)
            // 2. Diacritic-free variant if accents/characters differed
            if (!stripped.equals(clean, ignoreCase = true) && stripped.length >= 2) {
                add(stripped)
            }
            // 3. Simplified punctuation / feat-stripped query
            if (!simplified.equals(clean, ignoreCase = true) && !simplified.equals(stripped, ignoreCase = true) && simplified.length >= 2) {
                add(simplified)
            }
            // 4. Music-focused enrichment queries when primary pool needs depth
            if (!hasMusicHint) {
                add("$simplified audio")
                add("$simplified lyrics")
                add("$simplified music")
            } else {
                add("$simplified official")
                add("$simplified audio")
            }
        }.distinctBy { it.lowercase(Locale.ROOT) }.take(5)
    }

    internal fun rankAndDeduplicate(
        candidates: List<CandidateTrack>,
        query: String,
        limit: Int
    ): List<YouTubeTrack> {
        val normQuery = normalizeText(query)
        val queryTokens = tokenize(query)
        val wantsVariant = VARIANT_KEYWORDS.any { normQuery.contains(it) }
        val wantsLongForm = LONG_FORM_INTENT.any { normQuery.contains(it) }

        val valid = candidates
            .filter {
                isPlayableCandidate(it.track) &&
                    MusicContentFilter.isMusicTrack(
                        track = it.track,
                        durationSec = it.durationSec,
                        isLive = it.isLive,
                        categoryId = it.categoryId
                    )
            }
            .distinctBy { it.track.videoId }

        val scored = valid.map { cand ->
            cand to scoreCandidate(cand, normQuery, queryTokens, wantsVariant, wantsLongForm)
        }.sortedWith(compareByDescending<Pair<CandidateTrack, Double>> { it.second })

        // Collapse near-duplicate exact uploads (same artist + clean title + variant tag) keeping best score
        val seenKeys = mutableSetOf<String>()
        val result = mutableListOf<YouTubeTrack>()
        for ((cand, score) in scored) {
            // Filter out strongly negative pure noise when we already have decent matches
            if (score < -2.5 && result.size >= 5) continue
            val dedupKey = canonicalTrackKey(cand.track)
            if (seenKeys.add(dedupKey)) {
                result.add(cand.track)
                if (result.size >= limit) break
            }
        }
        return result
    }

    private fun isPlayableCandidate(track: YouTubeTrack): Boolean {
        if (track.videoId.isBlank() || track.videoId in LEGACY_BROKEN_VIDEO_IDS) return false
        val tLow = track.title.trim().lowercase(Locale.ROOT)
        if (tLow.isEmpty() || tLow in UNAVAILABLE_TITLES) return false
        return true
    }

    private fun canonicalTrackKey(track: YouTubeTrack, preNormalizedTitle: String? = null): String {
        val (artist, title) = extractArtistAndTitle(track.title, track.channelTitle)
        val normTitle = normalizeText(title)
            .replace(CANONICAL_TITLE_NOISE_REGEX, " ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
        val normArtist = normalizeText(artist)
            .replace(CANONICAL_ARTIST_NOISE_REGEX, " ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
        val fullNormTitle = preNormalizedTitle ?: normalizeText(track.title)
        // Keep meaningful variants distinct (remix vs original vs live vs acoustic)
        val variantTag = VARIANT_KEYWORDS.firstOrNull { fullNormTitle.contains(it) }.orEmpty()
        return "$normArtist::$normTitle::$variantTag"
    }

    private fun scoreCandidate(
        cand: CandidateTrack,
        normQuery: String,
        queryTokens: List<String>,
        wantsVariant: Boolean,
        wantsLongForm: Boolean
    ): Double {
        val track = cand.track
        val normTitle = normalizeText(track.title)
        val normChannel = normalizeText(track.channelTitle)
        val combined = "$normTitle $normChannel"
        var score = 0.0

        // Token relevance (primary driver)
        if (queryTokens.isNotEmpty()) {
            val titleHits = queryTokens.count { normTitle.contains(it) }
            val channelHits = queryTokens.count { normChannel.contains(it) }
            val combinedHits = queryTokens.count { combined.contains(it) }
            val coverage = combinedHits.toDouble() / queryTokens.size.toDouble()
            score += coverage * 6.0
            score += (titleHits.toDouble() / queryTokens.size.toDouble()) * 3.0
            if (channelHits > 0) score += 1.2
        }
        if (normQuery.length >= 3 && normTitle.contains(normQuery)) {
            score += 3.5
        } else if (normQuery.length >= 3 && normChannel.contains(normQuery)) {
            score += 1.8
        }

        // Music authenticity signals (without suppressing valid indie / lesser-known uploads)
        if (normChannel.contains("topic")) score += 2.1
        if (normChannel.contains("vevo")) score += 1.7
        if (normTitle.contains("official audio") || normTitle.contains("audio oficial")) score += 1.8
        if (normTitle.contains("official video") || normTitle.contains("video oficial")) score += 1.4
        if (normTitle.contains("visualizer")) score += 1.1
        if (normTitle.contains("lyric") || normTitle.contains("letra")) score += 0.9

        // Duration sanity check (from public lengthText metadata when available)
        val dur = cand.durationSec
        if (dur != null && dur > 0) {
            when {
                dur in 60..480 -> score += 1.5
                dur < 35 && !wantsLongForm -> score -= 3.5
                dur > 1500 && !wantsLongForm -> score -= 2.5
                dur in 35..59 -> score -= 0.4
            }
        }
        if (cand.isLive && !normQuery.contains("live") && !normQuery.contains("vivo")) {
            score -= 0.8
        }

        // Filter unrequested noise
        val hasNoise = NOISE_KEYWORDS.any { kw -> combined.contains(kw) && !normQuery.contains(kw) }
        if (hasNoise) score -= 4.0

        // Softly prefer original release over unrequested variants (still keeps variants discoverable!)
        if (!wantsVariant && VARIANT_KEYWORDS.any { normTitle.contains(it) }) {
            score -= 0.6
        }

        return score
    }

    /**
     * Fetches popular music videos from YouTube Data API v3 (up to 100 via pagination)
     * or live multi-query YouTube Music search (up to ~60 unique tracks).
     */
    suspend fun fetchPopularMusic(maxResults: Int = 50): Result<List<YouTubeTrack>> {
        val desired = maxResults.coerceIn(1, 100)
        val region = Locale.getDefault().country.uppercase().takeIf { it.length == 2 } ?: "US"
        val cacheKey = "chart::$region::$desired"
        synchronized(searchCache) {
            searchCache[cacheKey]?.let { return Result.success(it) }
        }
        val (deferred, isOwner) = inFlightMutex.withLock {
            val existing = inFlightSearches[cacheKey]
            if (existing != null) existing to false
            else CompletableDeferred<Result<List<YouTubeTrack>>>().also { inFlightSearches[cacheKey] = it } to true
        }
        if (!isOwner) return deferred.await()

        return try {
            val res = executeFetchPopularMusic(desired, region, cacheKey)
            deferred.complete(res)
            res
        } catch (t: Throwable) {
            deferred.completeExceptionally(t)
            throw t
        } finally {
            inFlightMutex.withLock { inFlightSearches.remove(cacheKey) }
        }
    }

    private suspend fun executeFetchPopularMusic(
        desired: Int,
        region: String,
        cacheKey: String
    ): Result<List<YouTubeTrack>> =
        withContext(Dispatchers.IO) {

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
                    return out
                        .filter { isPlayableCandidate(it) && MusicContentFilter.isMusicTrack(it, categoryId = "10") }
                        .distinctBy { it.videoId }
                        .take(desired)
                }

                val apiTracks = fetchChartRegion(region).ifEmpty { fetchChartRegion("US") }
                if (apiTracks.isNotEmpty()) {
                    synchronized(searchCache) { searchCache[cacheKey] = apiTracks }
                    return@withContext Result.success(apiTracks)
                }
            }

            return@withContext try {
                val chartQueries = listOf(
                    "top musica hits 2026",
                    "exitos del momento 2026 audio",
                    "global top hits music 2026"
                )
                val collected = mutableListOf<CandidateTrack>()
                for (q in chartQueries) {
                    if (collected.distinctBy { it.track.videoId }.size >= desired) break
                    val page = runCatching { fetchCandidatesFromWebSearch(q, desired) }.getOrDefault(emptyList())
                    collected.addAll(page)
                }
                val finalTracks = collected
                    .filter {
                        isPlayableCandidate(it.track) &&
                            MusicContentFilter.isMusicTrack(
                                track = it.track,
                                durationSec = it.durationSec,
                                isLive = it.isLive,
                                categoryId = it.categoryId
                            )
                    }
                    .distinctBy { it.track.videoId }
                    .map { it.track }
                    .take(desired)
                    .ifEmpty { MusicContentFilter.filterTracks(DEFAULT_LICENSED_TRACKS, trustedMusicCatalog = true) }
                synchronized(searchCache) { searchCache[cacheKey] = finalTracks }
                Result.success(finalTracks)
            } catch (_: Exception) {
                Result.success(DEFAULT_LICENSED_TRACKS)
            }
        }

    suspend fun fetchGenreMusic(genreName: String, maxResults: Int = 36): Result<List<YouTubeTrack>> =
        searchOfficialAudio("$genreName hits", maxResults = maxResults)

    suspend fun findAlternateEmbeddable(
        track: YouTubeTrack,
        excludeVideoIds: Set<String>
    ): YouTubeTrack? = withContext(Dispatchers.IO) {
        val (artist, title) = extractArtistAndTitle(track.title, track.channelTitle)
        val baseQuery = "$artist $title".trim().ifEmpty { track.title }
        val queries = listOf(
            "$baseQuery audio",
            "$baseQuery topic",
            "$baseQuery lyric",
            baseQuery
        ).distinct()
        val gathered = mutableListOf<YouTubeTrack>()
        for (q in queries) {
            val hits = searchOfficialAudio(q, maxResults = 14)
                .getOrDefault(emptyList())
                .filter { it.videoId !in excludeVideoIds && it.videoId != track.videoId && isPlayableCandidate(it) }
            gathered.addAll(hits)
            if (gathered.distinctBy { it.videoId }.size >= 8) break
        }
        val unique = gathered.distinctBy { it.videoId }
        if (unique.isEmpty()) return@withContext null
        unique.maxByOrNull { c ->
            val t = normalizeText(c.title)
            val ch = normalizeText(c.channelTitle)
            var score = 0
            if ("topic" in ch) score += 4
            if ("lyric" in t || "letra" in t) score += 3
            if ("audio" in t) score += 2
            if ("visualizer" in t) score += 1
            if ("video oficial" in t || "official video" in t) score -= 1
            score
        }
    }

    private fun fetchCandidatesFromWebSearch(query: String, maxResults: Int): List<CandidateTrack> {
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
            val maxChars = 1_600_000
            conn.inputStream.bufferedReader().use { reader ->
                val sb = StringBuilder(64 * 1024)
                val buf = CharArray(8192)
                while (sb.length < maxChars) {
                    val read = reader.read(buf)
                    if (read <= 0) break
                    sb.append(buf, 0, minOf(read, maxChars - sb.length))
                }
                sb.toString()
            }
        } finally {
            conn.disconnect()
        }
        return parseCandidateRenderersFromHtml(html, (maxResults + 12).coerceAtMost(70))
    }

    internal fun parseYtInitialDataFromHtml(html: String, maxResults: Int = 12): List<YouTubeTrack> {
        return parseCandidateRenderersFromHtml(html, maxResults).map { it.track }
    }

    private fun parseCandidateRenderersFromHtml(html: String, maxResults: Int): List<CandidateTrack> {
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
        val collected = mutableListOf<CandidateTrack>()
        collectVideoRenderers(root, collected, maxResults)
        return collected.distinctBy { it.track.videoId }.take(maxResults)
    }

    private fun collectVideoRenderers(element: JsonElement, out: MutableList<CandidateTrack>, limit: Int) {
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
                    val lengthText = extractRunsText(renderer["lengthText"] as? JsonObject)
                    val durationSec = parseDurationSeconds(lengthText)
                    val badgesJson = renderer["badges"]?.toString().orEmpty()
                    val isLive = badgesJson.contains("LIVE", ignoreCase = true) || lengthText == null && badgesJson.contains("DIRECTO", ignoreCase = true)
                    if (videoId != null && !title.isNullOrBlank()) {
                        out.add(
                            CandidateTrack(
                                track = YouTubeTrack(
                                    videoId = videoId,
                                    title = decodeHtmlEntities(title),
                                    channelTitle = decodeHtmlEntities(channel),
                                    thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                                    url = "https://www.youtube.com/watch?v=$videoId"
                                ),
                                durationSec = durationSec,
                                isLive = isLive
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

    internal fun parseDurationSeconds(text: String?): Int? {
        if (text.isNullOrBlank()) return null
        val parts = text.trim().split(":").mapNotNull { it.toIntOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60 + parts[1]
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            else -> null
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
            .replace(EXTRACT_NOISE_REGEX, "")
            .replace(EXTRACT_PIPE_REGEX, "")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
            .trim('"', '“', '”', '«', '»', '\'')
        val cleanChannel = channelTitle
            .replace(TOPIC_SUFFIX_REGEX, "")
            .replace(VEVO_SUFFIX_REGEX, "")
            .replace(CHANNEL_NOISE_SUFFIX_REGEX, "")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
        val parts = cleaned.split(EXTRACT_DASH_SPLIT_REGEX, limit = 2)
        return if (parts.size == 2) {
            val left = parts[0].trim().trim('"', '“', '”', '«', '»', '\'')
            val right = parts[1].trim().trim('"', '“', '”', '«', '»', '\'')
            val chNorm = normalizeText(cleanChannel)
            val leftNorm = normalizeText(left)
            val rightNorm = normalizeText(right)
            // If the video title is formatted "Song Title - Artist" (channel matches right side), flip it.
            val rightMatchesChannel = chNorm.length >= 3 &&
                (rightNorm == chNorm || rightNorm.contains(chNorm) || chNorm.contains(rightNorm)) &&
                !(leftNorm == chNorm || leftNorm.contains(chNorm) || chNorm.contains(leftNorm))
            if (rightMatchesChannel) right to left else left to right
        } else {
            cleanChannel to cleaned
        }
    }

    fun clearCache() {
        synchronized(searchCache) { searchCache.clear() }
    }

    private fun stripDiacritics(input: String): String {
        val normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
        return normalized.replace(DIACRITICS_REGEX, "")
    }

    private fun normalizeText(input: String): String {
        return stripDiacritics(input)
            .lowercase(Locale.ROOT)
            .replace(NON_ALNUM_REGEX, " ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
    }

    private fun tokenize(input: String): List<String> =
        normalizeText(input).split(" ").filter { it.length >= 2 }

    private fun decodeHtmlEntities(input: String): String {
        var out = input
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&#x27;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
        out = HTML_DEC_ENTITY_REGEX.replace(out) { m ->
            m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: m.value
        }
        out = HTML_HEX_ENTITY_REGEX.replace(out) { m ->
            m.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: m.value
        }
        return out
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
