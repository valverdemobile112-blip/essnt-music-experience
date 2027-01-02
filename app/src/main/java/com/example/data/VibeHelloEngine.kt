package com.example.data

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Immutable live state emitted by VIBE HELLO during a real audio crossfade.
 * Never triggered as a fake decorative animation.
 */
data class VibeHelloTransitionState(
    val active: Boolean = false,
    val strategy: VibeHelloStrategy = VibeHelloStrategy.OUTRO_SAFE_FADE,
    val label: String = "",
    val reason: String = "",
    val outgoingTitle: String = "",
    val incomingTitle: String = "",
    val progress: Float = 0f,
    val durationMs: Long = 0L
)

/**
 * VIBE HELLO — Intelligent Crossfade Engine.
 * Drives equal-power shaped curves across all [VibeHelloStrategy] modes so every
 * transition maintains steady perceived loudness (out² + in² ≈ 1.0) with zero jumps.
 */
object VibeHelloEngine {
    private fun shapedProgress(t: Float, strategy: VibeHelloStrategy): Float {
        val c = t.coerceIn(0f, 1f)
        val smooth = c * c * (3f - 2f * c)
        val exp = strategy.powerExponent.coerceIn(0.5f, 2.2f)
        if (exp == 1.0f) return smooth
        // Symmetric S-curve power shaping preserving exact 0.0 -> 0.5 -> 1.0 mapping
        return if (smooth < 0.5f) {
            0.5f * (2f * smooth).pow(exp)
        } else {
            1f - 0.5f * (2f * (1f - smooth)).pow(exp)
        }
    }

    fun outgoingGain(t: Float, strategy: VibeHelloStrategy = VibeHelloStrategy.OUTRO_SAFE_FADE): Float {
        val e = shapedProgress(t, strategy)
        return cos(e * (PI / 2.0)).toFloat().coerceIn(0f, 1f)
    }

    fun incomingGain(t: Float, strategy: VibeHelloStrategy = VibeHelloStrategy.OUTRO_SAFE_FADE): Float {
        val e = shapedProgress(t, strategy)
        return sin(e * (PI / 2.0)).toFloat().coerceIn(0f, 1f)
    }

    /** Perceived energy check: out² + in² should stay ≈ 1.0 across all strategies. */
    fun totalPower(t: Float, strategy: VibeHelloStrategy = VibeHelloStrategy.OUTRO_SAFE_FADE): Float {
        val outG = outgoingGain(t, strategy)
        val inG = incomingGain(t, strategy)
        return outG * outG + inG * inG
    }

    fun planForYouTubeTransition(
        outgoing: YouTubeTrack?,
        incoming: YouTubeTrack?,
        outgoingDurationSec: Int,
        configuredCrossfadeSec: Int
    ): VibeHelloPlan {
        val outProfile = outgoing?.let {
            val (artist, title) = YouTubeApi.extractArtistAndTitle(it.title, it.channelTitle)
            VibeAudioIntelligence.analyzeTrack(title = title, artist = artist, durationSec = outgoingDurationSec)
        }
        val inProfile = incoming?.let {
            val (artist, title) = YouTubeApi.extractArtistAndTitle(it.title, it.channelTitle)
            VibeAudioIntelligence.analyzeTrack(title = title, artist = artist, durationSec = 0)
        }
        return VibeAudioIntelligence.recommendTransition(outProfile, inProfile, configuredCrossfadeSec)
    }

    fun planForLocalTransition(
        outgoing: Track?,
        incoming: Track?,
        configuredCrossfadeSec: Int
    ): VibeHelloPlan {
        val outProfile = outgoing?.let {
            VibeAudioIntelligence.analyzeTrack(
                title = it.title,
                artist = Catalog.artistNames(it),
                durationSec = it.duration
            )
        }
        val inProfile = incoming?.let {
            VibeAudioIntelligence.analyzeTrack(
                title = it.title,
                artist = Catalog.artistNames(it),
                durationSec = it.duration
            )
        }
        return VibeAudioIntelligence.recommendTransition(outProfile, inProfile, configuredCrossfadeSec)
    }
}
