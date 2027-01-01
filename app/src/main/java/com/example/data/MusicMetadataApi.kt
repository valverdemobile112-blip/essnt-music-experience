package com.example.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class ArtistAlbumItem(
    val id: String,
    val title: String,
    val artistName: String,
    val coverUrl: String?,
    val year: String,
    val trackCount: Int
)

data class DynamicArtistProfile(
    val name: String,
    val avatarUrl: String?,
    val bannerUrl: String?,
    val subscribersLabel: String?,
    val genre: String?,
    val bio: String?,
    val albums: List<ArtistAlbumItem>,
    val topTracks: List<YouTubeTrack>
)

/**
 * Fetches real official song/album cover art (iTunes Search API, zero key) and
 * real artist profiles (YouTube channel avatar, banner, subscriber count & bio + iTunes albums).
 */
object MusicMetadataApi {
    private val jsonParser = Json { ignoreUnknownKeys = true }

    private const val DESKTOP_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Safari/537.36"

    private val coverCache = object : LinkedHashMap<String, String>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean = size > 240
    }

    private val artistAvatarCache = object : LinkedHashMap<String, String>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean = size > 80
    }

    private val networkSemaphore = Semaphore(2)

    private val profileCache = object : LinkedHashMap<String, DynamicArtistProfile>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, DynamicArtistProfile>?): Boolean = size > 24
    }

    private val CLEAN_TITLE_PARENS_REGEX = Regex(
        """\s*[\(\[](official|oficial|audio|video|lyric|lyrics|letra|visualizer|hd|4k|video oficial|mv|en vivo|live|clip|remastered|remix|versión|version)[^)\]]*[\)\]]""",
        RegexOption.IGNORE_CASE
    )
    private val CLEAN_FEAT_REGEX = Regex("""\s*[\(\[]?(feat\.?|ft\.?|with)\s+[^)\]|]+[\)\]]?""", RegexOption.IGNORE_CASE)
    private val CLEAN_PIPE2_REGEX = Regex("""\|\|.*$""")
    private val CLEAN_PIPE_REGEX = Regex("""\s*[\|•].*$""")
    private val WHITESPACE_REGEX = Regex("""\s+""")
    private val TOPIC_SUFFIX_REGEX = Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE)
    private val VEVO_SUFFIX_REGEX = Regex("""VEVO$""", RegexOption.IGNORE_CASE)
    private val CHANNEL_OFFICIAL_REGEX = Regex("""\s*(Official|Oficial|Music|Canal Oficial)$""", RegexOption.IGNORE_CASE)
    private val SINGLE_SUFFIX_REGEX = Regex("""\s*-\s*Single$""", RegexOption.IGNORE_CASE)
    private val GOOGLE_IMG_S_REGEX = Regex("=s\\d+.*$")
    private val GOOGLE_IMG_W_REGEX = Regex("=w\\d+.*$")

    private val inFlightMutex = Mutex()
    private val inFlightStringLookups = HashMap<String, CompletableDeferred<String?>>()

    private suspend fun dedupStringLookup(key: String, block: suspend () -> String?): String? {
        val (deferred, isOwner) = inFlightMutex.withLock {
            val existing = inFlightStringLookups[key]
            if (existing != null) existing to false
            else CompletableDeferred<String?>().also { inFlightStringLookups[key] = it } to true
        }
        if (!isOwner) return deferred.await()
        return try {
            val res = block()
            deferred.complete(res)
            res
        } catch (t: Throwable) {
            deferred.completeExceptionally(t)
            throw t
        } finally {
            inFlightMutex.withLock { inFlightStringLookups.remove(key) }
        }
    }

    fun cleanTrackQuery(rawTitle: String, rawChannel: String): Pair<String, String> {
        val (extractedArtist, extractedTitle) = YouTubeApi.extractArtistAndTitle(rawTitle, rawChannel)
        val cleanTitle = extractedTitle
            .replace(CLEAN_TITLE_PARENS_REGEX, "")
            .replace(CLEAN_FEAT_REGEX, "")
            .replace(CLEAN_PIPE2_REGEX, "")
            .replace(CLEAN_PIPE_REGEX, "")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
        val cleanArtist = extractedArtist
            .replace(TOPIC_SUFFIX_REGEX, "")
            .replace(VEVO_SUFFIX_REGEX, "")
            .replace(CHANNEL_OFFICIAL_REGEX, "")
            .split(",", "&", "/", " x ", " X ")
            .firstOrNull()?.trim().orEmpty()
        return cleanArtist to cleanTitle.ifBlank { rawTitle.trim() }
    }

    /**
     * Resolves the official square album or single cover (600×600) for a song.
     * Returns null when no studio match is found so callers can fall back gracefully.
     */
    suspend fun resolveTrackCoverUrl(rawTitle: String, rawChannel: String): String? =
        withContext(Dispatchers.IO) {
            val (artist, title) = cleanTrackQuery(rawTitle, rawChannel)
            val cacheKey = "${artist.lowercase()}::${title.lowercase()}"
            synchronized(coverCache) {
                coverCache[cacheKey]?.let { return@withContext it.ifEmpty { null } }
            }
            val query = listOf(artist, title).filter { it.isNotBlank() }.joinToString(" ").trim()
            if (query.length < 2) return@withContext null

            val found = runCatching {
                val enc = URLEncoder.encode(query, "UTF-8")
                val (code, body) = httpGet("https://itunes.apple.com/search?term=$enc&media=music&entity=song&limit=5")
                if (code !in 200..299) return@runCatching null
                val results = jsonParser.parseToJsonElement(body).jsonObject["results"]?.jsonArray ?: return@runCatching null
                var bestUrl: String? = null
                var bestScore = -1
                val targetTitleLow = title.lowercase()
                val targetArtistLow = artist.lowercase()
                for (el in results) {
                    val obj = el as? JsonObject ?: continue
                    val art100 = obj["artworkUrl100"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: continue
                    val trackName = obj["trackName"]?.jsonPrimitive?.contentOrNull.orEmpty().lowercase()
                    val artistName = obj["artistName"]?.jsonPrimitive?.contentOrNull.orEmpty().lowercase()
                    var score = 0
                    if (trackName == targetTitleLow) score += 5
                    else if (targetTitleLow.isNotEmpty() && (trackName.contains(targetTitleLow) || targetTitleLow.contains(trackName))) score += 3
                    if (targetArtistLow.isNotEmpty() && (artistName.contains(targetArtistLow) || targetArtistLow.contains(artistName))) score += 4
                    if (score > bestScore) {
                        bestScore = score
                        bestUrl = art100.replace("100x100bb", "600x600bb")
                    }
                }
                if (bestScore >= 3) bestUrl else results.firstOrNull()?.let { el ->
                    (el as? JsonObject)?.get("artworkUrl100")?.jsonPrimitive?.contentOrNull
                        ?.replace("100x100bb", "600x600bb")
                }
            }.getOrNull()

            // Only cache hits or definitive empty results; network failures retry next time
            if (found != null) {
                synchronized(coverCache) { coverCache[cacheKey] = found }
            }
            found
        }

    private val albumNameCache = object : LinkedHashMap<String, Pair<String, String?>>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pair<String, String?>>?): Boolean = size > 200
    }

    /**
     * Resolves the real studio album name (and artwork URL) from iTunes Search API.
     * Falls back to cleaning single suffixes only if no full album entry exists.
     */
    suspend fun resolveAlbumInfo(rawTitle: String, rawChannel: String): Pair<String, String?>? =
        withContext(Dispatchers.IO) {
            val (artist, title) = cleanTrackQuery(rawTitle, rawChannel)
            val cacheKey = "${artist.lowercase()}::${title.lowercase()}"
            synchronized(albumNameCache) {
                albumNameCache[cacheKey]?.let { return@withContext it }
            }
            val query = listOf(artist, title).filter { it.isNotBlank() }.joinToString(" ").trim()
            if (query.length < 2) return@withContext null

            val found = networkSemaphore.withPermit {
                runCatching {
                    val enc = URLEncoder.encode(query, "UTF-8")
                    val (code, body) = httpGet("https://itunes.apple.com/search?term=$enc&media=music&entity=song&limit=6")
                    if (code !in 200..299) return@runCatching null
                    val results = jsonParser.parseToJsonElement(body).jsonObject["results"]?.jsonArray ?: return@runCatching null
                    val tLow = title.lowercase()
                    val aLow = artist.lowercase()
                    var best: Pair<String, String?>? = null
                    var bestScore = -1
                    for (el in results) {
                        val obj = el as? JsonObject ?: continue
                        val collection = obj["collectionName"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                        if (collection.isEmpty()) continue
                        val trackName = obj["trackName"]?.jsonPrimitive?.contentOrNull.orEmpty().lowercase()
                        val artistName = obj["artistName"]?.jsonPrimitive?.contentOrNull.orEmpty().lowercase()
                        val art = obj["artworkUrl100"]?.jsonPrimitive?.contentOrNull?.replace("100x100bb", "600x600bb")
                        // Prefer full official albums over " - Single" releases
                        val isSingle = collection.endsWith("- Single", ignoreCase = true) ||
                            collection.endsWith("Single", ignoreCase = true) ||
                            collection.equals("Single", ignoreCase = true)
                        val cleanAlbum = collection
                            .replace(SINGLE_SUFFIX_REGEX, "")
                            .trim()
                            .ifBlank { collection }
                        val sameAsSong = tLow.isNotEmpty() &&
                            cleanAlbum.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "") ==
                            tLow.replace(Regex("[^\\p{L}\\p{N}]"), "")
                        if (isSingle || sameAsSong) continue
                        var score = 4
                        if (trackName == tLow) score += 6
                        else if (tLow.isNotEmpty() && (trackName.contains(tLow) || tLow.contains(trackName))) score += 3
                        if (aLow.isNotEmpty() && (artistName.contains(aLow) || aLow.contains(artistName))) score += 5
                        if (score > bestScore) {
                            bestScore = score
                            best = cleanAlbum to art
                        }
                    }
                    if (bestScore >= 7) best else null
                }.getOrNull()
            }
            if (found != null) {
                synchronized(albumNameCache) { albumNameCache[cacheKey] = found }
            }
            found
        }

    /**
     * Lightweight rate-limited portrait lookup for HomeScreen's circular "Artistas destacados" shelf.
     * Avoids heavy HTML scraping on app launch so memory and UI stay completely smooth.
     */
    suspend fun resolveArtistPortraitLight(artistName: String): String? = withContext(Dispatchers.IO) {
        val clean = artistName.trim()
        if (clean.length < 2) return@withContext null
        val key = clean.lowercase()
        synchronized(artistAvatarCache) {
            artistAvatarCache[key]?.let { return@withContext it.ifEmpty { null } }
        }
        dedupStringLookup("portrait::$key") {
            synchronized(artistAvatarCache) {
                artistAvatarCache[key]?.let { return@dedupStringLookup it.ifEmpty { null } }
            }
            val avatar = networkSemaphore.withPermit {
                runCatching {
                    val enc = URLEncoder.encode(clean, "UTF-8")
                    val (code, body) = httpGet("https://itunes.apple.com/search?term=$enc&media=music&entity=album&limit=1")
                    if (code !in 200..299) return@runCatching null
                    val results = jsonParser.parseToJsonElement(body).jsonObject["results"]?.jsonArray ?: return@runCatching null
                    (results.firstOrNull() as? JsonObject)
                        ?.get("artworkUrl100")?.jsonPrimitive?.contentOrNull
                        ?.replace("100x100bb", "300x300bb")
                }.getOrNull()
            }
            if (!avatar.isNullOrBlank()) {
                synchronized(artistAvatarCache) { artistAvatarCache[key] = avatar }
            }
            avatar
        }
    }

    /**
     * Quick artist portrait lookup using YouTube channel info + iTunes fallback.
     */
    suspend fun resolveArtistAvatar(artistName: String): String? = withContext(Dispatchers.IO) {
        val clean = artistName.trim()
        if (clean.length < 2) return@withContext null
        val key = clean.lowercase()
        synchronized(artistAvatarCache) {
            artistAvatarCache[key]?.let { return@withContext it.ifEmpty { null } }
        }
        val avatar = networkSemaphore.withPermit {
            val channelInfo = runCatching { fetchYouTubeChannelInfo(clean) }.getOrNull()
            channelInfo?.avatarUrl
                ?: runCatching {
                    fetchItunesAlbums(clean).firstOrNull()?.coverUrl
                }.getOrNull()
        }
        if (!avatar.isNullOrBlank()) {
            synchronized(artistAvatarCache) { artistAvatarCache[key] = avatar }
        }
        avatar
    }

    /**
     * Fetches a complete real artist profile: full-width YouTube banner, circular avatar,
     * real subscriber count, description, official iTunes discography, and top YouTube tracks.
     */
    suspend fun fetchArtistProfile(artistName: String): Result<DynamicArtistProfile> =
        withContext(Dispatchers.IO) {
            val cleanName = artistName
                .replace(TOPIC_SUFFIX_REGEX, "")
                .replace(VEVO_SUFFIX_REGEX, "")
                .trim()
            if (cleanName.isBlank()) return@withContext Result.failure(IllegalArgumentException("Nombre de artista vacío"))

            val cacheKey = cleanName.lowercase()
            synchronized(profileCache) {
                profileCache[cacheKey]?.let { return@withContext Result.success(it) }
            }

            runCatching {
                coroutineScope {
                    val channelDef = async { runCatching { fetchYouTubeChannelInfo(cleanName) }.getOrNull() }
                    val albumsDef = async { runCatching { fetchItunesAlbums(cleanName) }.getOrDefault(emptyList()) }
                    val tracksDef = async { YouTubeApi.searchOfficialAudio("$cleanName canciones", maxResults = 24).getOrDefault(emptyList()) }
                    val genreDef = async { runCatching { fetchArtistGenre(cleanName) }.getOrNull() }

                    val channel = channelDef.await()
                    val albums = albumsDef.await()
                    val tracks = tracksDef.await()
                    val genre = genreDef.await()

                    val avatar = channel?.avatarUrl ?: albums.firstOrNull()?.coverUrl
                        ?: tracks.firstOrNull()?.thumbnailUrl
                    val banner = channel?.bannerUrl
                        ?: tracks.firstOrNull()?.let { "https://i.ytimg.com/vi/${it.videoId}/maxresdefault.jpg" }
                        ?: albums.firstOrNull()?.coverUrl

                    val profile = DynamicArtistProfile(
                        name = channel?.title?.takeIf { it.isNotBlank() } ?: cleanName,
                        avatarUrl = avatar,
                        bannerUrl = banner,
                        subscribersLabel = channel?.subscribersLabel,
                        genre = genre,
                        bio = channel?.description?.takeIf { it.isNotBlank() },
                        albums = albums,
                        topTracks = tracks
                    )
                    synchronized(profileCache) { profileCache[cacheKey] = profile }
                    if (!avatar.isNullOrBlank()) {
                        synchronized(artistAvatarCache) { artistAvatarCache[cacheKey] = avatar }
                    }
                    profile
                }
            }
        }

    private data class YouTubeChannelInfo(
        val channelId: String,
        val title: String,
        val avatarUrl: String?,
        val bannerUrl: String?,
        val subscribersLabel: String?,
        val description: String?
    )

    private fun fetchYouTubeChannelInfo(artistName: String): YouTubeChannelInfo? {
        val enc = URLEncoder.encode(artistName, "UTF-8")
        // sp=EgIQAg%3D%3D filters YouTube search strictly to Channels
        val searchHtml = httpGetHtml("https://www.youtube.com/results?search_query=$enc&sp=EgIQAg%3D%3D") ?: return null
        val searchRoot = extractYtInitialData(searchHtml) ?: return null
        val renderer = findFirstObject(searchRoot, "channelRenderer") ?: return null
        val channelId = renderer["channelId"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return null
        val title = extractText(renderer["title"] as? JsonObject) ?: artistName
        val searchAvatar = extractBestThumbnail(renderer["thumbnail"] as? JsonObject)
        val searchSubs = extractText(renderer["videoCountText"] as? JsonObject)
            ?.takeIf { it.contains("sub", ignoreCase = true) || it.contains("susc", ignoreCase = true) }
            ?: extractText(renderer["subscriberCountText"] as? JsonObject)

        // Fetch full channel page for high-res banner, exact subscriber count & description
        val chanHtml = httpGetHtml("https://www.youtube.com/channel/$channelId")
        val chanRoot = chanHtml?.let { extractYtInitialData(it) }
        val meta = chanRoot?.let { findFirstObject(it, "channelMetadataRenderer") }
        val header = chanRoot?.let { findFirstObject(it, "c4TabbedHeaderRenderer") }
        val pageHeader = chanRoot?.let { findFirstObject(it, "pageHeaderViewModel") }

        val bannerFromHeader = extractBestThumbnail(header?.get("banner") as? JsonObject)
        val bannerFromPageHeader = pageHeader?.let { extractBannerFromPageHeader(it) }
        val bannerFromMeta = (meta?.get("avatar") as? JsonObject)?.let { null } // keep separate
        val rawBanner = bannerFromPageHeader ?: bannerFromHeader ?: bannerFromMeta
        val hdBanner = rawBanner?.let { upgradeGoogleImageWidth(it, 1920) }

        val avatarFromMeta = extractBestThumbnail(meta?.get("avatar") as? JsonObject)
        val avatarFromHeader = extractBestThumbnail(header?.get("avatar") as? JsonObject)
        val rawAvatar = avatarFromHeader ?: avatarFromMeta ?: searchAvatar
        val hdAvatar = rawAvatar?.let { upgradeGoogleImageWidth(it, 600) }

        val subsFromHeader = extractText(header?.get("subscriberCountText") as? JsonObject)
        val subsFromPage = pageHeader?.let { extractSubscriberTextDeep(it) }
        val subs = subsFromHeader ?: subsFromPage ?: searchSubs

        val desc = meta?.get("description")?.jsonPrimitive?.contentOrNull?.trim()
            ?.takeIf { it.isNotBlank() }

        return YouTubeChannelInfo(
            channelId = channelId,
            title = meta?.get("title")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: title,
            avatarUrl = hdAvatar,
            bannerUrl = hdBanner,
            subscribersLabel = subs,
            description = desc
        )
    }

    private fun extractBannerFromPageHeader(pageHeader: JsonObject): String? {
        val bannerObj = pageHeader["banner"] as? JsonObject ?: return null
        val imageView = findFirstObject(bannerObj, "imageBannerViewModel") ?: bannerObj
        val imageObj = imageView["image"] as? JsonObject ?: return null
        val sources = imageObj["sources"] as? JsonArray ?: return null
        return sources.mapNotNull { it as? JsonObject }
            .maxByOrNull { it["width"]?.jsonPrimitive?.intOrNull ?: 0 }
            ?.get("url")?.jsonPrimitive?.contentOrNull
            ?.let { normalizeProtocol(it) }
    }

    private fun extractSubscriberTextDeep(el: JsonElement): String? {
        when (el) {
            is JsonObject -> {
                val content = el["content"]?.jsonPrimitive?.contentOrNull
                if (!content.isNullOrBlank() &&
                    (content.contains("suscriptor", ignoreCase = true) || content.contains("subscriber", ignoreCase = true))
                ) {
                    return content.trim()
                }
                for (v in el.values) {
                    val found = extractSubscriberTextDeep(v)
                    if (found != null) return found
                }
            }
            is JsonArray -> {
                for (item in el) {
                    val found = extractSubscriberTextDeep(item)
                    if (found != null) return found
                }
            }
            else -> Unit
        }
        return null
    }

    fun fetchItunesAlbums(artistName: String): List<ArtistAlbumItem> {
        val enc = URLEncoder.encode(artistName, "UTF-8")
        val (code, body) = httpGet("https://itunes.apple.com/search?term=$enc&media=music&entity=album&limit=20")
        if (code !in 200..299) return emptyList()
        val results = jsonParser.parseToJsonElement(body).jsonObject["results"]?.jsonArray ?: return emptyList()
        val targetLow = artistName.lowercase()
        val out = mutableListOf<ArtistAlbumItem>()
        for (el in results) {
            val obj = el as? JsonObject ?: continue
            val colName = obj["collectionName"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: continue
            val artName = obj["artistName"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (targetLow.length >= 3 && !artName.lowercase().contains(targetLow) && !targetLow.contains(artName.lowercase())) {
                continue
            }
            val id = obj["collectionId"]?.jsonPrimitive?.contentOrNull ?: colName
            val cover = obj["artworkUrl100"]?.jsonPrimitive?.contentOrNull?.replace("100x100bb", "600x600bb")
            val releaseDate = obj["releaseDate"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val year = releaseDate.take(4).takeIf { it.length == 4 && it.all(Char::isDigit) }.orEmpty()
            val count = obj["trackCount"]?.jsonPrimitive?.intOrNull ?: 0
            out.add(
                ArtistAlbumItem(
                    id = id,
                    title = colName,
                    artistName = artName.ifBlank { artistName },
                    coverUrl = cover,
                    year = year,
                    trackCount = count
                )
            )
        }
        return out
            .distinctBy { it.title.lowercase() }
            .sortedByDescending { it.year.toIntOrNull() ?: 0 }
            .take(16)
    }

    private fun fetchArtistGenre(artistName: String): String? {
        val enc = URLEncoder.encode(artistName, "UTF-8")
        val (code, body) = httpGet("https://itunes.apple.com/search?term=$enc&media=music&entity=musicArtist&limit=3")
        if (code !in 200..299) return null
        val results = jsonParser.parseToJsonElement(body).jsonObject["results"]?.jsonArray ?: return null
        val first = results.firstOrNull() as? JsonObject ?: return null
        return first["primaryGenreName"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
    }

    private fun upgradeGoogleImageWidth(url: String, width: Int): String {
        val normalized = normalizeProtocol(url)
        return when {
            normalized.contains("=s") && normalized.contains("googleusercontent.com") ->
                normalized.replace(GOOGLE_IMG_S_REGEX, "=s$width-c-k-c0x00ffffff-no-rj")
            normalized.contains("=w") && normalized.contains("googleusercontent.com") ->
                normalized.replace(GOOGLE_IMG_W_REGEX, "=w$width-fcrop64=1,00005a57ffffa5a8-k-c0xffffffff-no-nd-rj")
            else -> normalized
        }
    }

    private fun normalizeProtocol(url: String): String =
        if (url.startsWith("//")) "https:$url" else url

    private fun extractBestThumbnail(obj: JsonObject?): String? {
        val arr = obj?.get("thumbnails") as? JsonArray ?: return null
        return arr.mapNotNull { it as? JsonObject }
            .maxByOrNull { it["width"]?.jsonPrimitive?.intOrNull ?: 0 }
            ?.get("url")?.jsonPrimitive?.contentOrNull
            ?.let { normalizeProtocol(it) }
    }

    private fun extractText(obj: JsonObject?): String? {
        if (obj == null) return null
        obj["simpleText"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }?.let { return it }
        val runs = obj["runs"] as? JsonArray ?: return null
        return runs.mapNotNull { (it as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull }
            .joinToString("")
            .takeIf { it.isNotBlank() }
    }

    private fun findFirstObject(element: JsonElement, key: String): JsonObject? {
        when (element) {
            is JsonObject -> {
                val direct = element[key] as? JsonObject
                if (direct != null) return direct
                for (v in element.values) {
                    val found = findFirstObject(v, key)
                    if (found != null) return found
                }
            }
            is JsonArray -> {
                for (item in element) {
                    val found = findFirstObject(item, key)
                    if (found != null) return found
                }
            }
            else -> Unit
        }
        return null
    }

    private fun extractYtInitialData(html: String): JsonElement? {
        val marker = "var ytInitialData = "
        val startIdx = html.indexOf(marker).let {
            if (it >= 0) it + marker.length
            else {
                val alt = "window[\"ytInitialData\"] = "
                val altIdx = html.indexOf(alt)
                if (altIdx >= 0) altIdx + alt.length else return null
            }
        }
        val endIdx = html.indexOf(";</script>", startIdx).takeIf { it > startIdx }
            ?: html.indexOf(";\n", startIdx).takeIf { it > startIdx }
            ?: return null
        val jsonText = html.substring(startIdx, endIdx).trim()
        return runCatching { jsonParser.parseToJsonElement(jsonText) }.getOrNull()
    }

    private fun httpGet(urlString: String): Pair<Int, String> {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6000
            readTimeout = 6000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "ESSNT-MUSIC/5.2 (Android)")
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

    private fun httpGetHtml(urlString: String): String? {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7000
            readTimeout = 7000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", DESKTOP_UA)
            setRequestProperty("Accept-Language", "es-ES,es;q=0.9,en;q=0.8")
            setRequestProperty("Accept", "text/html,application/xhtml+xml")
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            val maxChars = 1_800_000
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
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }
}
