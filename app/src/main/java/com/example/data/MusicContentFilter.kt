package com.example.data

import java.text.Normalizer
import java.util.Locale

data class MusicFilterDecision(
    val allowed: Boolean,
    val confidence: Double,
    val reason: String
)

/**
 * Strict Music-Only Content Filter for VIBEATS 18.0.0.
 * Evaluates video/track metadata BEFORE display or playback queueing across
 * search, discovery, home charts, genres, recommendations, and VIBE AI tools.
 */
object MusicContentFilter {

    private val DIACRITICS_REGEX = Regex("""\p{InCombiningDiacriticalMarks}+""")
    private val NON_ALNUM_REGEX = Regex("""[^a-z0-9\s#]+""")
    private val WHITESPACE_REGEX = Regex("""\s+""")
    private val ARTIST_TITLE_SEP_REGEX = Regex(""".+(\s+[-–—]\s+|\s*\|\|\s*).+""")

    private val UNAVAILABLE_TITLES = setOf(
        "deleted video",
        "[deleted video]",
        "private video",
        "[private video]",
        "video no disponible",
        "unavailable video"
    )

    private val EXCLUSION_PATTERNS: List<Pair<Regex, String>> = listOf(
        Regex("""\b(challenge|reto|24\s*horas|24\s*hours|try not to|no te rias|sin reir)\b""") to "Challenge / Reto no musical",
        Regex("""\b(prank|broma|bromas|comedy|comedia|meme|memes|sketch|parody|parodia|funny moments|momentos divertidos|chistes|fail compilation)\b""") to "Humor / Broma / Parodia no musical",
        Regex("""\b(reaction|reactions|reaccion|reacciones|reacciona|reaccionando|reacts to|reacting|first time hearing|reacciono a)\b""") to "Video de reacción",
        Regex("""\b(vlog|vlogs|daily vlog|storytime|grwm|get ready with me|morning routine|rutina de|day in my life|un dia conmigo|house tour|haul)\b""") to "Vlog / Estilo de vida",
        Regex("""\b(unboxing|review|resena|tutorial|how to|como hacer|gameplay|walkthrough|lets play|let s play|podcast|podcasts|charla|entrevista|interview|trailer|teoria|documentary|documental|making of|behind the scenes|detras de camaras)\b""") to "Tutorial / Review / Podcast / Gameplay",
        Regex("""\b(background music|musica de fondo|song in the background|bgm for|vlog music|no copyright vlog|musica para vlogs|musica para videos)\b""") to "Video no musical con música de fondo",
        Regex("""(#shorts\b|\bshorts\b|\btiktok compilation\b|\bcompilation\b|\brecopilacion\b)""") to "Clip / Shorts no musical"
    )

    private val POSITIVE_TITLE_REGEX = Regex(
        """\b(official audio|audio oficial|official video|video oficial|official music video|music video|lyric|lyrics|letra|visualizer|remix|cover|acoustic|acustico|unplugged|instrumental|live|en vivo|album|ep|single|sencillo|song|cancion|tema|track|music|musica|bzrp|music sessions|tiny desk|colors show|soundtrack|ost|bso|beats|lofi|lo fi|slowed|reverb|nightcore|sped up|karaoke|mashup|radio edit|extended mix|feat|ft|prod|session|sesion|concierto|concert)\b"""
    )

    private val POSITIVE_CHANNEL_REGEX = Regex(
        """(\btopic\b|\bvevo\b|\brecords\b|\brecordings\b|\bmusic\b|\bmusica\b|\bofficial\b|\boficial\b|\blabel\b|\bsound\b|\baudio\b|\bband\b|\borchestra\b|\borquesta\b)"""
    )

    private val LONG_FORM_MUSIC_REGEX = Regex(
        """\b(album|full album|dj set|set|mix|concierto|concert|symphony|sinfonia|session|sesion|lofi|beats|orchestra)\b"""
    )

    fun classify(
        track: YouTubeTrack,
        durationSec: Int? = null,
        isLive: Boolean = false,
        categoryId: String? = null,
        trustedMusicCatalog: Boolean = false
    ): MusicFilterDecision = classify(
        title = track.title,
        channelTitle = track.channelTitle,
        videoId = track.videoId,
        durationSec = durationSec,
        isLive = isLive,
        categoryId = categoryId,
        trustedMusicCatalog = trustedMusicCatalog
    )

    fun classify(
        title: String,
        channelTitle: String,
        videoId: String = "check",
        durationSec: Int? = null,
        isLive: Boolean = false,
        categoryId: String? = null,
        trustedMusicCatalog: Boolean = false
    ): MusicFilterDecision {
        val rawTitle = title.trim()
        if (videoId.isBlank() || rawTitle.isEmpty()) {
            return MusicFilterDecision(false, 0.0, "Metadatos vacíos")
        }
        val titleLow = rawTitle.lowercase(Locale.ROOT)
        if (titleLow in UNAVAILABLE_TITLES) {
            return MusicFilterDecision(false, 0.0, "Video no disponible")
        }

        val normTitle = normalize(rawTitle)
        val normChannel = normalize(channelTitle)
        val combined = "$normTitle $normChannel".trim()

        // 1. Strict negative exclusions (always rejected even if artist/song name appears)
        for ((pattern, reason) in EXCLUSION_PATTERNS) {
            if (pattern.containsMatchIn(combined)) {
                return MusicFilterDecision(false, 0.05, reason)
            }
        }

        // 2. Duration bounds check when duration metadata is present
        val hasTitleMusicMarker = POSITIVE_TITLE_REGEX.containsMatchIn(normTitle)
        val hasChannelMusicMarker = POSITIVE_CHANNEL_REGEX.containsMatchIn(normChannel)
        val hasStructuredArtistTitle = ARTIST_TITLE_SEP_REGEX.matches(rawTitle)

        if (durationSec != null && durationSec > 0) {
            if (durationSec < 25 && !trustedMusicCatalog && categoryId != "10") {
                return MusicFilterDecision(false, 0.15, "Duración insuficiente para contenido musical")
            }
            if (durationSec > 5400 && !LONG_FORM_MUSIC_REGEX.containsMatchIn(combined) && categoryId != "10") {
                return MusicFilterDecision(false, 0.20, "Duración extensa sin verificación de álbum/set musical")
            }
        }

        // 3. Trusted YouTube Music Category (videoCategoryId=10) or verified studio catalog
        if (categoryId == "10" || trustedMusicCatalog) {
            return MusicFilterDecision(true, 0.95, "Verificado en categoría o catálogo musical")
        }

        // 4. Positive music verification score for uncategorized web/external sources
        var score = 0.0
        if (hasTitleMusicMarker) score += 0.55
        if (hasChannelMusicMarker) score += 0.45
        if (hasStructuredArtistTitle) score += 0.40
        if (durationSec != null && durationSec in 55..660 && isLive.not()) score += 0.15

        return if (score >= 0.40) {
            MusicFilterDecision(
                allowed = true,
                confidence = score.coerceIn(0.40, 0.99),
                reason = "Contenido musical verificado"
            )
        } else {
            MusicFilterDecision(
                allowed = false,
                confidence = score.coerceIn(0.0, 0.39),
                reason = "No fue posible verificar que el contenido sea musical"
            )
        }
    }

    fun isMusicTrack(
        track: YouTubeTrack,
        durationSec: Int? = null,
        isLive: Boolean = false,
        categoryId: String? = null,
        trustedMusicCatalog: Boolean = false
    ): Boolean = classify(track, durationSec, isLive, categoryId, trustedMusicCatalog).allowed

    fun filterTracks(
        tracks: List<YouTubeTrack>,
        categoryId: String? = null,
        trustedMusicCatalog: Boolean = false
    ): List<YouTubeTrack> = tracks.filter {
        isMusicTrack(it, categoryId = categoryId, trustedMusicCatalog = trustedMusicCatalog)
    }

    private fun normalize(input: String): String {
        val stripped = Normalizer.normalize(input, Normalizer.Form.NFD)
            .replace(DIACRITICS_REGEX, "")
        return stripped
            .lowercase(Locale.ROOT)
            .replace(NON_ALNUM_REGEX, " ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
    }
}
