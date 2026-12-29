package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Smart lyrics translator (zero API key required).
 * Translates lyrics lines into the user's selected app language while the original audio keeps playing
 * in the singer's original language. Uses batched newline requests to keep exact 1-to-1 line alignment
 * with synchronized LRC timestamps.
 */
object LyricsTranslator {
    private val cache = object : LinkedHashMap<String, List<String>>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<String>>?): Boolean = size > 40
    }

    /** Maps VIBEATS app language codes to ISO translation target codes. */
    fun normalizeTargetLang(appLang: String): String = when (appLang.lowercase()) {
        "es", "es_latam", "es_ar", "es_mx", "es_co", "es_cl", "es_es" -> "es"
        "ca" -> "ca"
        "gl" -> "gl"
        "en", "en_us", "en_gb" -> "en"
        "pt", "pt_br", "pt_pt" -> "pt"
        "zh", "zh_cn" -> "zh-CN"
        "zh_tw" -> "zh-TW"
        "ja" -> "ja"
        "ko" -> "ko"
        "fr" -> "fr"
        "it" -> "it"
        "de" -> "de"
        "ru" -> "ru"
        "ar" -> "ar"
        "hi" -> "hi"
        "tr" -> "tr"
        "pl" -> "pl"
        "nl" -> "nl"
        "sv" -> "sv"
        "id" -> "id"
        "vi" -> "vi"
        "th" -> "th"
        else -> "es"
    }

    fun languageDisplayName(appLang: String): String = when (appLang.lowercase()) {
        "es" -> "Español"
        "es_latam" -> "Español (Latinoamérica)"
        "es_ar" -> "Español (Argentina)"
        "ca" -> "Català"
        "gl" -> "Galego"
        "en" -> "English"
        "pt" -> "Português"
        "pt_br" -> "Português (Brasil)"
        "zh_cn" -> "中文 (简体)"
        "zh_tw" -> "中文 (繁體)"
        "ja" -> "日本語"
        "ko" -> "한국어"
        "fr" -> "Français"
        "it" -> "Italiano"
        "de" -> "Deutsch"
        "ru" -> "Русский"
        "ar" -> "العربية"
        "hi" -> "हिन्दी"
        "tr" -> "Türkçe"
        "pl" -> "Polski"
        "nl" -> "Nederlands"
        "sv" -> "Svenska"
        "id" -> "Bahasa Indonesia"
        "vi" -> "Tiếng Việt"
        "th" -> "ไทย"
        else -> "Español"
    }

    /**
     * Returns translated lines aligned 1-to-1 with [lines], or null if the source text already
     * matches the target language or translation couldn't complete.
     */
    suspend fun translateLines(
        cacheKey: String,
        lines: List<String>,
        appLang: String
    ): List<String>? = withContext(Dispatchers.IO) {
        if (lines.isEmpty()) return@withContext null
        val target = normalizeTargetLang(appLang)
        val fullKey = "$cacheKey::$target"
        synchronized(cache) {
            cache[fullKey]?.let { if (it.size == lines.size) return@withContext it }
        }

        // Batch into chunks so URL stays well under HTTP limits
        val translatedAll = MutableList(lines.size) { "" }
        var detectedSource = ""
        val chunkSize = 25
        var anyDifferent = false

        var offset = 0
        while (offset < lines.size) {
            val end = (offset + chunkSize).coerceAtMost(lines.size)
            val chunk = lines.subList(offset, end)
            val joined = chunk.joinToString("\n")
            val result = fetchBatch(joined, target)
            if (result == null) return@withContext null
            val (srcLang, translatedText) = result
            if (detectedSource.isEmpty()) detectedSource = srcLang
            // Skip if detected language is already the user's language
            if (srcLang.equals(target, ignoreCase = true) ||
                (srcLang.startsWith("zh", ignoreCase = true) && target.startsWith("zh", ignoreCase = true)) ||
                (srcLang.equals("es", ignoreCase = true) && target == "es")
            ) {
                return@withContext null
            }
            val split = translatedText.split("\n")
            for (i in chunk.indices) {
                val orig = chunk[i].trim()
                val tr = split.getOrNull(i)?.trim().orEmpty()
                translatedAll[offset + i] = tr
                if (tr.isNotEmpty() && !tr.equals(orig, ignoreCase = true)) {
                    anyDifferent = true
                }
            }
            offset = end
        }

        if (!anyDifferent) return@withContext null
        synchronized(cache) { cache[fullKey] = translatedAll }
        translatedAll
    }

    private fun fetchBatch(text: String, target: String): Pair<String, String>? {
        return runCatching {
            val enc = URLEncoder.encode(text, "UTF-8")
            val url = URL("https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$target&dt=t&q=$enc")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 7000
                setRequestProperty("User-Agent", "VIBEATS/9.0 (Android)")
            }
            try {
                if (conn.responseCode !in 200..299) return@runCatching null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONArray(body)
                val segments = root.optJSONArray(0) ?: return@runCatching null
                val sb = StringBuilder()
                for (i in 0 until segments.length()) {
                    val seg = segments.optJSONArray(i) ?: continue
                    sb.append(seg.optString(0, ""))
                }
                val detected = root.optString(2, "")
                detected to sb.toString()
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    fun clearCache() {
        synchronized(cache) { cache.clear() }
    }
}
