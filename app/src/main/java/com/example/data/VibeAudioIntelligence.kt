package com.example.data

import java.text.Normalizer
import java.util.Locale

enum class EnergyBand(val label: String, val score: Float) {
    CALM("Calma", 0.25f),
    MEDIUM("Equilibrada", 0.55f),
    HIGH("Alta energía", 0.85f)
}

enum class VocalDensity {
    LOW,
    MEDIUM,
    HIGH
}

enum class VibeHelloStrategy(
    val displayLabel: String,
    val shortBadge: String,
    val powerExponent: Float,
    val durationMultiplier: Float
) {
    TEMPO_COMPATIBLE_SMOOTH(
        displayLabel = "Fusión armónica",
        shortBadge = "SMOOTH",
        powerExponent = 1.0f,
        durationMultiplier = 1.15f
    ),
    LOW_ENERGY_BRIDGE(
        displayLabel = "Puente suave",
        shortBadge = "BRIDGE",
        powerExponent = 0.78f,
        durationMultiplier = 1.25f
    ),
    SHORT_PUNCHY(
        displayLabel = "Cruce dinámico",
        shortBadge = "PUNCH",
        powerExponent = 1.45f,
        durationMultiplier = 0.62f
    ),
    OUTRO_SAFE_FADE(
        displayLabel = "Transición segura",
        shortBadge = "SAFE",
        powerExponent = 1.0f,
        durationMultiplier = 1.0f
    )
}

/**
 * Real metadata-driven audio profile.
 * Honesty contract: [isMeasuredFromPcm] is explicitly false for streaming/WebView sources
 * because raw PCM buffers are not exposed by the embedded YouTube player. No BPM or
 * musical key values are fabricated here.
 */
data class TrackAudioProfile(
    val title: String,
    val artist: String,
    val genre: String,
    val energyBand: EnergyBand,
    val vocalDensity: VocalDensity,
    val isAcousticOrBallad: Boolean,
    val isElectronicOrRemix: Boolean,
    val isLive: Boolean,
    val durationSec: Int,
    val isMeasuredFromPcm: Boolean = false,
    val source: String = "METADATA_HEURISTIC"
)

data class VibeHelloPlan(
    val strategy: VibeHelloStrategy,
    val durationMs: Long,
    val label: String,
    val reason: String,
    val prefetchLeadMs: Long,
    val usesRealMetadata: Boolean = true,
    val isMeasuredFromPcm: Boolean = false
)

/**
 * Original VIBEATS Audio Intelligence analyzer.
 * Classifies tracks deterministically using real title/artist/genre/duration metadata
 * without claiming unperformed neural inference or fabricating BPM/key values.
 */
object VibeAudioIntelligence {
    private val diacriticsRegex = Regex("""\p{InCombiningDiacriticalMarks}+""")
    private val spaceRegex = Regex("""\s+""")

    private val calmKeywords = listOf(
        "acoustic", "acustico", "ballad", "balada", "slowed", "ambient", "piano",
        "lofi", "lo fi", "unplugged", "sleep", "chill", "bolero", "calm", "soft"
    )
    private val highEnergyKeywords = listOf(
        "remix", "club", "trap", "drill", "punk", "metal", "hardstyle", "techno",
        "house", "edm", "dubstep", "dembow", "perreo", "sped up", "speed up", "phonk"
    )
    private val liveKeywords = listOf("live", "en vivo", "concierto", "session", "sesión", "bzrp")
    private val instrumentalKeywords = listOf("instrumental", "beat", "karaoke", "ambient", "intro", "interlude", "outro")

    private fun normalize(raw: String): String {
        return Normalizer.normalize(raw, Normalizer.Form.NFD)
            .replace(diacriticsRegex, "")
            .lowercase(Locale.ROOT)
            .replace(spaceRegex, " ")
            .trim()
    }

    private fun containsAnyWord(text: String, keywords: List<String>): Boolean {
        return keywords.any { kw ->
            val nkw = normalize(kw)
            if (nkw.contains(' ')) text.contains(nkw)
            else Regex("""\b${Regex.escape(nkw)}\b""").containsMatchIn(text)
        }
    }

    fun analyzeTrack(
        title: String,
        artist: String,
        durationSec: Int = 0
    ): TrackAudioProfile {
        val normTitle = normalize(title)
        val normArtist = normalize(artist)
        val combined = "$normTitle $normArtist".trim()
        val genre = ReplayStats.classifyGenre(artist, title) ?: "Otro"
        val normGenre = normalize(genre)

        val isAcousticOrBallad = containsAnyWord(combined, calmKeywords) ||
            normGenre.contains("balada") || normGenre.contains("acust") ||
            normGenre.contains("jazz") || normGenre.contains("clasic") ||
            normGenre.contains("bolero") || normGenre.contains("lofi")
        val isElectronicOrRemix = containsAnyWord(combined, highEnergyKeywords) ||
            normGenre.contains("electr") || normGenre.contains("house") ||
            normGenre.contains("techno") || normGenre.contains("reggaeton") ||
            normGenre.contains("urbano")
        val isLive = containsAnyWord(normTitle, liveKeywords)
        val isInstrumental = containsAnyWord(normTitle, instrumentalKeywords)

        val energyBand = when {
            isAcousticOrBallad -> EnergyBand.CALM
            isElectronicOrRemix || normGenre.contains("rock") || normGenre.contains("trap") || normGenre.contains("hip hop") -> EnergyBand.HIGH
            else -> EnergyBand.MEDIUM
        }

        val vocalDensity = when {
            isInstrumental -> VocalDensity.LOW
            normGenre.contains("trap") || normGenre.contains("hip hop") || normGenre.contains("rap") -> VocalDensity.HIGH
            isAcousticOrBallad -> VocalDensity.LOW
            else -> VocalDensity.MEDIUM
        }

        return TrackAudioProfile(
            title = title,
            artist = artist,
            genre = genre,
            energyBand = energyBand,
            vocalDensity = vocalDensity,
            isAcousticOrBallad = isAcousticOrBallad,
            isElectronicOrRemix = isElectronicOrRemix,
            isLive = isLive,
            durationSec = durationSec.coerceAtLeast(0),
            isMeasuredFromPcm = false,
            source = "METADATA_HEURISTIC"
        )
    }

    /**
     * Selects the safest, most musical transition plan between two tracks,
     * respecting the user's configured crossfade length and protecting short tracks
     * from mid-song truncation.
     */
    fun recommendTransition(
        outgoing: TrackAudioProfile?,
        incoming: TrackAudioProfile?,
        configuredCrossfadeSec: Int
    ): VibeHelloPlan {
        val baseSec = configuredCrossfadeSec.coerceIn(0, 12)
        if (baseSec <= 0) {
            return VibeHelloPlan(
                strategy = VibeHelloStrategy.OUTRO_SAFE_FADE,
                durationMs = 0L,
                label = "Crossfade desactivado",
                reason = "Cambio directo configurado por el usuario",
                prefetchLeadMs = 6000L
            )
        }
        val baseMs = baseSec * 1000L

        if (outgoing == null || incoming == null) {
            return VibeHelloPlan(
                strategy = VibeHelloStrategy.OUTRO_SAFE_FADE,
                durationMs = baseMs,
                label = VibeHelloStrategy.OUTRO_SAFE_FADE.displayLabel,
                reason = "Metadatos incompletos: curva segura equal-power",
                prefetchLeadMs = (baseMs + 5000L).coerceIn(7000L, 18000L)
            )
        }

        val sameGenre = outgoing.genre.isNotBlank() &&
            incoming.genre.isNotBlank() &&
            !outgoing.genre.equals("Otro", ignoreCase = true) &&
            outgoing.genre.equals(incoming.genre, ignoreCase = true)

        val bothCalm = outgoing.energyBand == EnergyBand.CALM && incoming.energyBand == EnergyBand.CALM
        val eitherCalm = outgoing.energyBand == EnergyBand.CALM || incoming.energyBand == EnergyBand.CALM
        val highVocalClash = outgoing.vocalDensity == VocalDensity.HIGH && incoming.vocalDensity == VocalDensity.HIGH
        val bothGroove = outgoing.isElectronicOrRemix && incoming.isElectronicOrRemix
        val shortTrack = (outgoing.durationSec in 1..45) || (incoming.durationSec in 1..45)

        val (strategy, reason) = when {
            shortTrack -> VibeHelloStrategy.SHORT_PUNCHY to "Pista corta: cruce rápido para proteger el contenido"
            highVocalClash -> VibeHelloStrategy.SHORT_PUNCHY to "Alta densidad vocal: cruce breve para evitar choques"
            outgoing.isLive || incoming.isLive -> VibeHelloStrategy.SHORT_PUNCHY to "Versión en vivo: entrada limpia y contenida"
            bothCalm -> VibeHelloStrategy.LOW_ENERGY_BRIDGE to "Ambientes suaves: puente progresivo extendido"
            bothGroove || (sameGenre && outgoing.energyBand == incoming.energyBand) ->
                VibeHelloStrategy.TEMPO_COMPATIBLE_SMOOTH to "Energía y género compatibles (${outgoing.genre})"
            eitherCalm -> VibeHelloStrategy.LOW_ENERGY_BRIDGE to "Cambio de intensidad: transición suave adaptativa"
            else -> VibeHelloStrategy.OUTRO_SAFE_FADE to "Géneros distintos: mezcla segura equal-power"
        }

        val scaledMs = (baseMs * strategy.durationMultiplier).toLong()
        val maxAllowedByTrack = buildList {
            if (outgoing.durationSec > 10) add((outgoing.durationSec * 1000L) / 4L)
            if (incoming.durationSec > 10) add((incoming.durationSec * 1000L) / 4L)
        }.minOrNull() ?: 12000L

        val finalDurationMs = scaledMs
            .coerceAtMost(maxAllowedByTrack.coerceAtLeast(1500L))
            .coerceIn(1200L, 12000L)

        return VibeHelloPlan(
            strategy = strategy,
            durationMs = finalDurationMs,
            label = strategy.displayLabel,
            reason = reason,
            prefetchLeadMs = (finalDurationMs + 5000L).coerceIn(7000L, 18000L)
        )
    }
}
