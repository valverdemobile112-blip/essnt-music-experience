package com.example.data

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure, testable S-curve equal-power crossfade math.
 * Keeps perceived loudness steady across simultaneous dual-deck transitions
 * with zero jump at t=0/t=1 and zero silence dip at midpoint (t=0.5).
 */
object CrossfadeMath {
    private fun smoothstep(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        return c * c * (3f - 2f * c)
    }

    fun outgoingGain(t: Float): Float {
        val e = smoothstep(t)
        return cos(e * (PI / 2.0)).toFloat().coerceIn(0f, 1f)
    }

    fun incomingGain(t: Float): Float {
        val e = smoothstep(t)
        return sin(e * (PI / 2.0)).toFloat().coerceIn(0f, 1f)
    }

    /** Equal-power sum energy (out² + in² ≈ 1.0 across the full transition). */
    fun totalPower(t: Float): Float {
        val outG = outgoingGain(t)
        val inG = incomingGain(t)
        return outG * outG + inG * inG
    }

    /**
     * Gentle entry gain curve (smooth floor 0.05 -> 1.0) so songs enter softly and cleanly
     * without an initial abrupt pop, even when crossfade is disabled.
     */
    fun smoothEntryGain(t: Float): Float {
        val e = smoothstep(t)
        val curved = sin(e * (PI / 2.0)).toFloat().coerceIn(0f, 1f)
        return (0.05f + 0.95f * curved).coerceIn(0f, 1f)
    }

    /** Smooth exit taper (1.0 -> 0.0) so outgoing tracks never cut abruptly mid-waveform. */
    fun smoothExitGain(t: Float): Float {
        val e = smoothstep(t)
        return cos(e * (PI / 2.0)).toFloat().coerceIn(0f, 1f)
    }
}
