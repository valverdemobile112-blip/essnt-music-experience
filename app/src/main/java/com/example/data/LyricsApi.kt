package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

/**
 * Verified lrclib.net client (no API key required).
 * Enforces strict normalized title + artist + duration + variant matching so wrong songs'
 * lyrics are rejected instead of being shown for the wrong track.
 */
/**
 * Decoupled provider contract so future licensed lyrics sources can plug in without
 * coupling callers to a single upstream client.
 */
interface LyricsProvider {
    val providerName: String
    suspend fun lookup(
        title: String,
        artist: String,
        durationSec: Int,
        rawTitle: String,
        trackId: String?
    ): Result<LyricsResult>
}

internal data class CachedLyricsEntry(
    val result: LyricsResult,
    val storedAtMs: Long,
    val isEmptyMiss: Boolean
) {
    fun isExpired(nowMs: Long): Boolean {
        val ttlMs = if (isEmptyMiss) 30L * 60L * 1000L else 24L * 60L * 60L * 1000L
        return (nowMs - storedAtMs) > ttlMs
    }
}

/**
 * Calibrated synchronization timing and viewport-centered scroll math for synced lyrics.
 * Compensates WebView/audio pipeline latency so verses highlight right on beat rather than late,
 * and computes viewport-proportional scroll offsets so the active line never hides off-screen
 * in compact non-fullscreen layouts.
 */
object LyricsSyncTiming {
    fun leadSeconds(isYouTube: Boolean): Float = if (isYouTube) 0.78f else 0.36f

    fun activeLineIndex(synced: List<LyricLine>, playbackPosSec: Float, isYouTube: Boolean): Int {
        if (synced.isEmpty()) return -1
        val calibratedPos = (playbackPosSec + leadSeconds(isYouTube)).coerceAtLeast(0f)
        return synced.indexOfLast { it.at <= calibratedPos }
    }

    /**
     * Negative scrollOffset places [activeIndex] cleanly in the upper-middle sweet spot of
     * the visible LazyColumn viewport regardless of whether full-screen mode is active.
     */
    fun scrollAnchorOffsetPx(activeIndex: Int, viewportHeightPx: Int, isImmersive: Boolean): Int {
        if (activeIndex <= 0 || viewportHeightPx <= 0) return 0
        val fraction = if (isImmersive) 0.24f else 0.14f
        val maxOffset = if (isImmersive) 200 else 110
        return -(viewportHeightPx * fraction).toInt().coerceIn(28, maxOffset)
    }
}

object LyricsApi : LyricsProvider {
    override val providerName: String = "LRCLIB"

    private const val MAX_CACHE_ENTRIES = 128
    private val cache = object : LinkedHashMap<String, CachedLyricsEntry>(MAX_CACHE_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedLyricsEntry>?): Boolean {
            return size > MAX_CACHE_ENTRIES
        }
    }

    private val multiTimeRegex = Regex("""\[(\d+):(\d+(?:[.:]\d+)?)\]""")
    private val offsetRegex = Regex("""^\[offset:\s*([+-]?\d+)\s*\]$""", RegexOption.IGNORE_CASE)

    // Safe noise removal: removes bracketed tags like "(Official Video)", "[Letra]", "(feat. X)",
    // and trailing unbracketed "feat./ft./featuring ..." WITHOUT stripping normal title words like "with".
    private val cleanBracketNoiseRegex = Regex(
        """\s*[\(\[]\s*(?:official|oficial|audio|video|lyric|lyrics|letra|visualizer|hd|4k|video oficial|audio oficial|lyric video|mv|en vivo|live|clip|subtitulad[oa]|sub español|remastered|remaster|prod\.?|music video|explicit|clean|version)[^)\]]*[\)\]]""",
        RegexOption.IGNORE_CASE
    )
    private val cleanBracketFeatRegex = Regex(
        """\s*[\(\[]\s*(?:feat\.?|ft\.?|featuring|with|con|prod\.?)\s+[^)\]]+[\)\]]""",
        RegexOption.IGNORE_CASE
    )
    private val cleanTrailingFeatRegex = Regex(
        """\s+(?:feat\.?|ft\.?|featuring)\s+.*$""",
        RegexOption.IGNORE_CASE
    )
    private val cleanPipeRegex = Regex("""\s*[|•].*$""")
    private val cleanTopicRegex = Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE)
    private val cleanVevoRegex = Regex("""VEVO$""", RegexOption.IGNORE_CASE)
    private val cleanChannelSuffixRegex = Regex(
        """\s*(?:official|oficial|music|canal oficial|records|entertainment|tv)$""",
        RegexOption.IGNORE_CASE
    )
    private val whitespaceRegex = Regex("""\s+""")
    private val diacriticsRegex = Regex("""\p{InCombiningDiacriticalMarks}+""")
    private val nonAlnumRegex = Regex("""[^a-z0-9\s]+""")
    private val artistSplitRegex = Regex("""\s*(?:,|&|/|;|\bfeat\.?\b|\bft\.?\b|\bfeaturing\b|\bx\b|\by\b)\s*""", RegexOption.IGNORE_CASE)

    private val variantKeywords = listOf(
        "remix", "live", "en vivo", "acoustic", "acustico", "slowed", "sped up", "speed up",
        "nightcore", "karaoke", "instrumental", "cover", "parody", "parodia", "8d", "mashup",
        "demo", "reverb"
    )

    private val genericArtistTerms = setOf(
        "lyrics", "lyric", "letra", "letras", "music", "musica", "audio", "official", "oficial",
        "vevo", "topic", "records", "entertainment", "channel", "canal", "tv", "radio", "hits",
        "songs", "canciones", "sub", "espanol", "english", "video", "videos", "hd", "4k", "mix"
    )

    // Minimum verified score required to accept a lyrics record (rejects mismatches cleanly).
    private const val MIN_ACCEPTABLE_SCORE = 120
    private const val REJECTED_SCORE = Int.MIN_VALUE / 4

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
            if (text.isEmpty() || (text.startsWith("♪") && text.length == 1)) continue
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

    internal fun cleanForLyrics(raw: String): String {
        return raw
            .replace(cleanBracketFeatRegex, "")
            .replace(cleanBracketNoiseRegex, "")
            .replace(cleanTrailingFeatRegex, "")
            .replace(cleanPipeRegex, "")
            .replace(cleanTopicRegex, "")
            .replace(cleanVevoRegex, "")
            .replace(cleanChannelSuffixRegex, "")
            .replace(whitespaceRegex, " ")
            .trim()
            .trim('"', '“', '”', '«', '»', '\'')
    }

    internal fun normalizeForMatch(raw: String): String {
        val decomposed = Normalizer.normalize(raw, Normalizer.Form.NFD)
        return decomposed
            .replace(diacriticsRegex, "")
            .lowercase(Locale.ROOT)
            .replace(nonAlnumRegex, " ")
            .replace(whitespaceRegex, " ")
            .trim()
    }

    private fun tokenize(norm: String): Set<String> {
        if (norm.isBlank()) return emptySet()
        return norm.split(" ").filter { it.isNotEmpty() }.toSet()
    }

    private fun significantTokens(tokens: Set<String>): Set<String> {
        val stop = setOf("the", "a", "an", "of", "to", "in", "on", "el", "la", "los", "las", "de", "del", "en", "y")
        val filtered = tokens.filterNot { it in stop || it.length < 2 }.toSet()
        return filtered.ifEmpty { tokens }
    }

    private fun extractArtistParts(rawArtist: String): List<String> {
        val cleaned = cleanForLyrics(rawArtist)
        if (cleaned.isBlank()) return emptyList()
        return cleaned.split(artistSplitRegex)
            .map { normalizeForMatch(it) }
            .filter { it.isNotBlank() }
            .distinct()
    }

    private fun isGenericUploader(artistNorm: String): Boolean {
        if (artistNorm.isBlank()) return true
        val toks = tokenize(artistNorm)
        if (toks.isEmpty()) return true
        return toks.all { it in genericArtistTerms }
    }

    private fun detectedVariants(raw: String): Set<String> {
        val norm = normalizeForMatch(raw)
        if (norm.isEmpty()) return emptySet()
        return variantKeywords.filter { kw ->
            val kwNorm = normalizeForMatch(kw)
            Regex("""\b${Regex.escape(kwNorm)}\b""").containsMatchIn(norm)
        }.toSet()
    }

    private fun titleSimilarityScore(recTitleNorm: String, targetTitleNorm: String): Int {
        if (recTitleNorm.isBlank() || targetTitleNorm.isBlank()) return REJECTED_SCORE
        if (recTitleNorm == targetTitleNorm) return 140

        val recTokens = significantTokens(tokenize(recTitleNorm))
        val targetTokens = significantTokens(tokenize(targetTitleNorm))
        if (recTokens.isEmpty() || targetTokens.isEmpty()) return REJECTED_SCORE

        val intersection = recTokens.intersect(targetTokens).size
        if (intersection == 0) return REJECTED_SCORE

        val targetCoverage = intersection.toFloat() / targetTokens.size
        val recCoverage = intersection.toFloat() / recTokens.size
        val jaccard = intersection.toFloat() / recTokens.union(targetTokens).size

        // Whole-word containment check for subtitle extensions like "(From Barbie)" or "Pt. 2"
        val minSize = minOf(recTokens.size, targetTokens.size)
        if (minSize >= 2 && (targetCoverage >= 1f || recCoverage >= 1f) && jaccard >= 0.55f) {
            return 95 + (jaccard * 30).toInt()
        }
        if (jaccard >= 0.72f) {
            return 100 + (jaccard * 25).toInt()
        }
        if (targetCoverage >= 0.65f && recCoverage >= 0.60f) {
            return 72 + (jaccard * 30).toInt()
        }
        // Reject partial single-word collisions like "Love" vs "I Love You So" or "Stay" vs "Stay With Me"
        return REJECTED_SCORE
    }

    private fun artistSimilarityScore(
        recArtistRaw: String,
        targetArtistRaw: String,
        allowMissingArtistMatch: Boolean,
        durationDiffSec: Int?
    ): Int {
        val recArtistNorm = normalizeForMatch(cleanForLyrics(recArtistRaw))
        val targetParts = extractArtistParts(targetArtistRaw)
        if (targetParts.isEmpty()) {
            // If we have no target artist at all, only accept if duration is very tightly verified
            return if (durationDiffSec != null && durationDiffSec <= 5) 20 else REJECTED_SCORE
        }

        val recParts = extractArtistParts(recArtistRaw)
        var bestPartScore = REJECTED_SCORE

        for (targetPart in targetParts) {
            if (targetPart == recArtistNorm) return 110
            if (recParts.any { it == targetPart }) return 100

            val tToks = significantTokens(tokenize(targetPart))
            val rToks = significantTokens(tokenize(recArtistNorm))
            if (tToks.isNotEmpty() && rToks.isNotEmpty()) {
                val overlap = tToks.intersect(rToks).size
                if (overlap > 0) {
                    val tCov = overlap.toFloat() / tToks.size
                    val rCov = overlap.toFloat() / rToks.size
                    if (tCov >= 1f || (tToks.size >= 2 && tCov >= 0.66f)) {
                        bestPartScore = maxOf(bestPartScore, 75)
                    } else if (rCov >= 1f && rToks.size >= 2) {
                        bestPartScore = maxOf(bestPartScore, 65)
                    } else if (tToks.size == 1 && targetPart.length >= 4 && rToks.contains(targetPart)) {
                        bestPartScore = maxOf(bestPartScore, 68)
                    }
                }
            }
            // Safe substring match only for reasonably long exact artist names with word boundaries
            if (targetPart.length >= 4 && Regex("""\b${Regex.escape(targetPart)}\b""").containsMatchIn(recArtistNorm)) {
                bestPartScore = maxOf(bestPartScore, 72)
            }
        }

        if (bestPartScore > REJECTED_SCORE) return bestPartScore

        // Narrow exception: generic uploader channels (e.g. "Letras HD", "Top Hits Music")
        // ONLY accepted if title matched exactly AND duration matches tightly (<= 5s).
        if (allowMissingArtistMatch && durationDiffSec != null && durationDiffSec <= 5) {
            return 10
        }
        return REJECTED_SCORE
    }

    internal fun scoreCandidateFields(
        recTitleRaw: String,
        recArtistRaw: String,
        recAlbumRaw: String,
        recDurSec: Int,
        instrumental: Boolean,
        rawSynced: String?,
        rawPlain: String?,
        targetTitle: String,
        targetArtist: String,
        durationSec: Int,
        rawTitleForVariants: String = targetTitle,
        allowGenericArtistBypass: Boolean = false
    ): Int {
        if (instrumental) return REJECTED_SCORE
        if (rawSynced.isNullOrBlank() && rawPlain.isNullOrBlank()) return REJECTED_SCORE

        val cleanTargetTitle = cleanForLyrics(targetTitle).ifBlank { targetTitle.trim() }
        val recTitleNorm = normalizeForMatch(cleanForLyrics(recTitleRaw).ifBlank { recTitleRaw })
        val targetTitleNorm = normalizeForMatch(cleanTargetTitle)

        // 1. Hard gate: Title MUST genuinely match
        val titleScore = titleSimilarityScore(recTitleNorm, targetTitleNorm)
        if (titleScore <= REJECTED_SCORE) return REJECTED_SCORE

        // 2. Duration check (computed before artist gate for generic-channel verification)
        val durationDiff = if (durationSec > 15 && recDurSec > 15) abs(recDurSec - durationSec) else null
        if (durationDiff != null && durationDiff > 45) {
            return REJECTED_SCORE
        }

        // 3. Hard gate: Artist MUST genuinely match (except strict exact-title + tight-duration generic channel case)
        val targetArtistNorm = normalizeForMatch(cleanForLyrics(targetArtist))
        val canBypassArtist = allowGenericArtistBypass &&
            titleScore >= 140 &&
            (isGenericUploader(targetArtistNorm) || (durationDiff != null && durationDiff <= 4))
        val artistScore = artistSimilarityScore(
            recArtistRaw = recArtistRaw,
            targetArtistRaw = targetArtist,
            allowMissingArtistMatch = canBypassArtist,
            durationDiffSec = durationDiff
        )
        if (artistScore <= REJECTED_SCORE) return REJECTED_SCORE

        var score = titleScore + artistScore

        // 4. Duration fidelity adjustment
        if (durationDiff != null) {
            score += when {
                durationDiff <= 2 -> 90
                durationDiff <= 5 -> 65
                durationDiff <= 10 -> 35
                durationDiff <= 18 -> 5
                durationDiff <= 30 -> -45
                else -> -100
            }
        }

        // 5. Variant protection: avoid matching covers/karaoke/remixes/slowed/live against studio tracks
        val targetVariants = detectedVariants(rawTitleForVariants)
        val recVariants = detectedVariants(recTitleRaw) + detectedVariants(recAlbumRaw)
        if (recVariants != targetVariants) {
            val unwantedRec = recVariants - targetVariants
            val missingTarget = targetVariants - recVariants
            if (unwantedRec.any { it in setOf("karaoke", "instrumental", "cover", "parody", "parodia", "slowed", "sped up", "speed up", "nightcore", "8d", "mashup") }) {
                return REJECTED_SCORE
            }
            if (unwantedRec.isNotEmpty()) score -= 55
            if (missingTarget.isNotEmpty()) score -= 45
        }

        // 6. Synced lyrics & completeness are tie-breakers AFTER identity passes (never overpower mismatches!)
        val parsedCount = if (!rawSynced.isNullOrBlank()) parseLrc(rawSynced).size else 0
        if (!rawSynced.isNullOrBlank() && parsedCount > 0) {
            score += 55
            score += parsedCount.coerceAtMost(25)
            if (parsedCount < 6) score -= 45
        } else if (!rawPlain.isNullOrBlank()) {
            val plainLines = rawPlain.lines().count { it.isNotBlank() }
            if (plainLines < 4) return REJECTED_SCORE
            score += plainLines.coerceAtMost(20)
        }

        return score
    }

    internal fun scoreRecord(
        item: JSONObject,
        targetTitle: String,
        targetArtist: String,
        durationSec: Int,
        rawTitleForVariants: String = targetTitle,
        allowGenericArtistBypass: Boolean = false
    ): Int {
        val rawSynced = item.optString("syncedLyrics", "").takeIf { it.isNotBlank() && it != "null" }
        val rawPlain = item.optString("plainLyrics", "").takeIf { it.isNotBlank() && it != "null" }
        return scoreCandidateFields(
            recTitleRaw = item.optString("trackName", ""),
            recArtistRaw = item.optString("artistName", ""),
            recAlbumRaw = item.optString("albumName", ""),
            recDurSec = item.optDouble("duration", 0.0).toInt(),
            instrumental = item.optBoolean("instrumental", false),
            rawSynced = rawSynced,
            rawPlain = rawPlain,
            targetTitle = targetTitle,
            targetArtist = targetArtist,
            durationSec = durationSec,
            rawTitleForVariants = rawTitleForVariants,
            allowGenericArtistBypass = allowGenericArtistBypass
        )
    }

    private fun scoreFreeTextQueryRecord(item: JSONObject, query: String): Int {
        if (item.optBoolean("instrumental", false)) return REJECTED_SCORE
        val rawSynced = item.optString("syncedLyrics", "").takeIf { it.isNotBlank() && it != "null" }
        val rawPlain = item.optString("plainLyrics", "").takeIf { it.isNotBlank() && it != "null" }
        if (rawSynced == null && rawPlain == null) return REJECTED_SCORE

        val qNorm = normalizeForMatch(cleanForLyrics(query).ifBlank { query })
        val qTokens = significantTokens(tokenize(qNorm))
        if (qTokens.isEmpty()) return REJECTED_SCORE

        val recCombinedNorm = normalizeForMatch("${item.optString("artistName", "")} ${item.optString("trackName", "")}")
        val recTokens = significantTokens(tokenize(recCombinedNorm))
        val matched = qTokens.intersect(recTokens).size
        val coverage = matched.toFloat() / qTokens.size
        if (matched == 0 || coverage < 0.6f) return REJECTED_SCORE

        var score = (coverage * 180).toInt()
        val recTitleNorm = normalizeForMatch(item.optString("trackName", ""))
        if (recTitleNorm == qNorm) score += 80
        else if (recCombinedNorm == qNorm) score += 100

        val parsedCount = if (rawSynced != null) parseLrc(rawSynced).size else 0
        if (rawSynced != null && parsedCount >= 6) score += 50
        return score
    }

    private fun pickBestRecord(
        arr: JSONArray,
        targetTitle: String,
        targetArtist: String,
        durationSec: Int,
        rawTitleForVariants: String,
        allowGenericArtistBypass: Boolean
    ): Pair<JSONObject, Int>? {
        var best: JSONObject? = null
        var bestScore = Int.MIN_VALUE
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val sc = scoreRecord(
                item = item,
                targetTitle = targetTitle,
                targetArtist = targetArtist,
                durationSec = durationSec,
                rawTitleForVariants = rawTitleForVariants,
                allowGenericArtistBypass = allowGenericArtistBypass
            )
            if (sc > bestScore) {
                bestScore = sc
                best = item
            }
        }
        return if (best != null && bestScore >= MIN_ACCEPTABLE_SCORE) best to bestScore else null
    }

    private fun recordToResult(record: JSONObject): LyricsResult? {
        val rawSynced = record.optString("syncedLyrics", "").takeIf { it.isNotBlank() && it != "null" }
        val rawPlain = record.optString("plainLyrics", "").takeIf { it.isNotBlank() && it != "null" }
        val synced = rawSynced?.let { parseLrc(it) }?.takeIf { it.isNotEmpty() }
        if (synced == null && rawPlain == null) return null
        return LyricsResult(synced = synced, plain = rawPlain?.trim(), source = "LRCLIB")
    }

    override suspend fun lookup(
        title: String,
        artist: String,
        durationSec: Int,
        rawTitle: String,
        trackId: String?
    ): Result<LyricsResult> = fetchLyrics(
        title = title,
        artist = artist,
        trackId = trackId,
        durationSec = durationSec,
        rawTitle = rawTitle
    )

    suspend fun fetchLyrics(
        title: String,
        artist: String,
        trackId: String? = null,
        durationSec: Int = 0,
        rawTitle: String = title,
        channelTitle: String = ""
    ): Result<LyricsResult> =
        withContext(Dispatchers.IO) {
            val cleanTitle = cleanForLyrics(title).ifBlank { title.trim() }
            val cleanArtist = cleanForLyrics(artist).ifBlank { artist.trim() }
            val primaryArtist = cleanArtist
                .split(artistSplitRegex)
                .firstOrNull()?.trim().orEmpty()
                .ifBlank { cleanArtist }
            val cacheKey = "${normalizeForMatch(cleanTitle)}::${normalizeForMatch(primaryArtist)}::${if (durationSec > 10) durationSec / 5 else 0}"
            val nowMs = System.currentTimeMillis()
            synchronized(cache) {
                val entry = cache[cacheKey]
                if (entry != null) {
                    if (!entry.isExpired(nowMs)) {
                        return@withContext Result.success(entry.result)
                    } else {
                        cache.remove(cacheKey)
                    }
                }
            }

            try {
                var bestRecord: JSONObject? = null
                var bestScore = Int.MIN_VALUE

                fun consider(candidate: JSONObject?, t: String, a: String, allowBypass: Boolean) {
                    if (candidate == null) return
                    val sc = scoreRecord(
                        item = candidate,
                        targetTitle = t,
                        targetArtist = a,
                        durationSec = durationSec,
                        rawTitleForVariants = rawTitle,
                        allowGenericArtistBypass = allowBypass
                    )
                    if (sc >= MIN_ACCEPTABLE_SCORE && sc > bestScore) {
                        bestScore = sc
                        bestRecord = candidate
                    }
                }

                suspend fun tryPair(pairTitle: String, pairArtist: String, allowBypass: Boolean) {
                    val encTitle = URLEncoder.encode(pairTitle, "UTF-8")
                    val encArtist = URLEncoder.encode(pairArtist, "UTF-8")

                    // 1. Exact endpoint (with duration hint when known)
                    if (pairArtist.isNotBlank()) {
                        val durParam = if (durationSec > 15) "&duration=$durationSec" else ""
                        val exactResp = httpGet("https://lrclib.net/api/get?track_name=$encTitle&artist_name=$encArtist$durParam")
                        if (exactResp.first == 200) {
                            consider(JSONObject(exactResp.second), pairTitle, pairArtist, allowBypass)
                        }
                    }

                    // 2. Structured search by track + artist
                    if (bestScore < 280 && pairArtist.isNotBlank()) {
                        val searchResp = httpGet("https://lrclib.net/api/search?track_name=$encTitle&artist_name=$encArtist")
                        if (searchResp.first == 200) {
                            val picked = pickBestRecord(
                                JSONArray(searchResp.second),
                                pairTitle,
                                pairArtist,
                                durationSec,
                                rawTitle,
                                allowBypass
                            )
                            if (picked != null && picked.second > bestScore) {
                                bestScore = picked.second
                                bestRecord = picked.first
                            }
                        }
                    }

                    // 3. Combined free-text query (handles "Artist A, Artist B - Title" variations)
                    if (bestScore < 230) {
                        val q = URLEncoder.encode("$pairArtist $pairTitle".trim(), "UTF-8")
                        val qResp = httpGet("https://lrclib.net/api/search?q=$q")
                        if (qResp.first == 200) {
                            val picked = pickBestRecord(
                                JSONArray(qResp.second),
                                pairTitle,
                                pairArtist,
                                durationSec,
                                rawTitle,
                                allowBypass
                            )
                            if (picked != null && picked.second > bestScore) {
                                bestScore = picked.second
                                bestRecord = picked.first
                            }
                        }
                    }
                }

                // Attempt primary parsed (title, artist)
                tryPair(cleanTitle, primaryArtist, allowBypass = false)

                // If channel name differs meaningfully from primaryArtist (e.g. collaboration/label), try full artist string
                if (bestScore < MIN_ACCEPTABLE_SCORE && cleanArtist != primaryArtist) {
                    tryPair(cleanTitle, cleanArtist, allowBypass = false)
                }

                // Attempt swapped (artist, title) if raw YouTube title was likely "Title - Artist"
                if (bestScore < MIN_ACCEPTABLE_SCORE && primaryArtist.isNotBlank() && cleanTitle.isNotBlank() &&
                    normalizeForMatch(primaryArtist) != normalizeForMatch(cleanTitle)
                ) {
                    tryPair(primaryArtist, cleanTitle, allowBypass = false)
                }

                // Narrow strict fallback ONLY for generic uploader channels with exact title + tight duration match
                if (bestScore < MIN_ACCEPTABLE_SCORE && cleanTitle.length >= 3 && durationSec > 15) {
                    val encTitle = URLEncoder.encode(cleanTitle, "UTF-8")
                    val tResp = httpGet("https://lrclib.net/api/search?track_name=$encTitle")
                    if (tResp.first == 200) {
                        val picked = pickBestRecord(
                            JSONArray(tResp.second),
                            cleanTitle,
                            primaryArtist,
                            durationSec,
                            rawTitle,
                            allowGenericArtistBypass = true
                        )
                        if (picked != null && picked.second > bestScore) {
                            bestScore = picked.second
                            bestRecord = picked.first
                        }
                    }
                }

                val result = bestRecord?.let { recordToResult(it) }
                if (result != null) {
                    synchronized(cache) {
                        cache[cacheKey] = CachedLyricsEntry(
                            result = result,
                            storedAtMs = System.currentTimeMillis(),
                            isEmptyMiss = false
                        )
                    }
                    return@withContext Result.success(result)
                }

                trackId?.let { Catalog.sampleLyricsFor(it) }?.let { sample ->
                    return@withContext Result.success(sample)
                }
                val emptyResult = LyricsResult(synced = null, plain = null, source = "LRCLIB")
                synchronized(cache) {
                    cache[cacheKey] = CachedLyricsEntry(
                        result = emptyResult,
                        storedAtMs = System.currentTimeMillis(),
                        isEmptyMiss = true
                    )
                }
                Result.success(emptyResult)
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
                    var bestScore = Int.MIN_VALUE
                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        val sc = scoreFreeTextQueryRecord(item, clean)
                        if (sc > bestScore) {
                            bestScore = sc
                            best = item
                        }
                    }
                    val chosen = if (best != null && bestScore >= 100) best else null
                    if (chosen != null) {
                        val trackName = chosen.optString("trackName", clean)
                        val artistName = chosen.optString("artistName", "LRCLIB")
                        val res = recordToResult(chosen)
                        if (res != null) {
                            return@withContext Result.success(Triple(trackName, artistName, res))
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
     * Album name for a song, verified against normalized title + artist from LRCLIB.
     */
    suspend fun fetchAlbumName(title: String, artist: String): String? =
        withContext(Dispatchers.IO) {
            val key = "${normalizeForMatch(cleanForLyrics(title))}::${normalizeForMatch(cleanForLyrics(artist))}"
            synchronized(albumCache) {
                albumCache[key]?.let { return@withContext it.takeIf { name -> name.isNotEmpty() } }
            }
            val found = runCatching {
                val encTitle = URLEncoder.encode(cleanForLyrics(title).ifBlank { title.trim() }, "UTF-8")
                val encArtist = URLEncoder.encode(cleanForLyrics(artist).ifBlank { artist.trim() }, "UTF-8")
                val (code, body) = httpGet("https://lrclib.net/api/search?track_name=$encTitle&artist_name=$encArtist")
                if (code != 200) return@runCatching null
                val arr = JSONArray(body)
                var bestName: String? = null
                var bestScore = Int.MIN_VALUE
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val candidate = item.optString("albumName", "").trim()
                    if (candidate.isEmpty() || candidate == "null") continue
                    val sc = scoreRecord(item, title, artist, durationSec = 0)
                    if (sc >= MIN_ACCEPTABLE_SCORE && sc > bestScore) {
                        bestScore = sc
                        bestName = candidate
                    }
                }
                bestName
            }.getOrNull()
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
            setRequestProperty("User-Agent", "VIBEATS/29.0 (Android)")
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

/**
 * Secondary public plain-lyrics fallback provider (lyrics.ovh REST API).
 * Honesty contract: returns unsynced plain text ONLY ([LyricsResult.synced] is always null).
 * Never fabricates timestamps.
 */
object LyricsOvhProvider : LyricsProvider {
    override val providerName: String = "LYRICS.OVH"

    override suspend fun lookup(
        title: String,
        artist: String,
        durationSec: Int,
        rawTitle: String,
        trackId: String?
    ): Result<LyricsResult> = withContext(Dispatchers.IO) {
        val cleanTitle = LyricsApi.cleanForLyrics(title).ifBlank { title.trim() }
        val cleanArtist = LyricsApi.cleanForLyrics(artist).ifBlank { artist.trim() }
        if (cleanTitle.isBlank() || cleanArtist.isBlank()) {
            return@withContext Result.success(LyricsResult(synced = null, plain = null, source = providerName))
        }
        try {
            val encArtist = URLEncoder.encode(cleanArtist, "UTF-8").replace("+", "%20")
            val encTitle = URLEncoder.encode(cleanTitle, "UTF-8").replace("+", "%20")
            val conn = (URL("https://api.lyrics.ovh/v1/$encArtist/$encTitle").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("User-Agent", "VIBEATS/29.0 (Android)")
                setRequestProperty("Accept", "application/json")
            }
            val (code, body) = try {
                val c = conn.responseCode
                val stream = if (c in 200..299) conn.inputStream else conn.errorStream
                c to (stream?.bufferedReader()?.use { it.readText() } ?: "")
            } finally {
                conn.disconnect()
            }
            if (code == 200 && body.isNotBlank()) {
                val plain = JSONObject(body).optString("lyrics", "").trim().takeIf { it.isNotBlank() }
                if (plain != null) {
                    return@withContext Result.success(LyricsResult(synced = null, plain = plain, source = providerName))
                }
            }
            Result.success(LyricsResult(synced = null, plain = null, source = providerName))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

/**
 * Decoupled multi-provider lyrics registry with ordered fallback.
 * Prefers synced results from primary providers and falls back cleanly to plain lyrics
 * when a provider returns empty or fails, without ever fabricating timestamps.
 */
object LyricsProviderRegistry {
    val defaultProviders: List<LyricsProvider> = listOf(LyricsApi, LyricsOvhProvider)

    suspend fun lookup(
        title: String,
        artist: String,
        durationSec: Int = 0,
        rawTitle: String = title,
        trackId: String? = null,
        providers: List<LyricsProvider> = defaultProviders
    ): Result<LyricsResult> {
        var lastFailure: Throwable? = null
        var lastEmpty: LyricsResult? = null
        for (provider in providers) {
            val res = provider.lookup(
                title = title,
                artist = artist,
                durationSec = durationSec,
                rawTitle = rawTitle,
                trackId = trackId
            )
            res.onSuccess { lyrics ->
                if (!lyrics.synced.isNullOrEmpty() || !lyrics.plain.isNullOrBlank()) {
                    return Result.success(lyrics)
                }
                lastEmpty = lyrics
            }.onFailure { err ->
                lastFailure = err
            }
        }
        lastEmpty?.let { return Result.success(it) }
        return if (lastFailure != null) {
            Result.failure(lastFailure!!)
        } else {
            Result.success(LyricsResult(synced = null, plain = null, source = "LRCLIB"))
        }
    }
}

