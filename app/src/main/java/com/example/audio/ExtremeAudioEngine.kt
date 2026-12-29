package com.example.audio

import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.os.Build

/**
 * Real platform DSP engine for VIBEATS EXTREME MODE.
 *
 * Uses Android's DynamicsProcessing (API 28+) when supported to run:
 * - Pre-EQ (sub-rumble control + warm punch + vocal clarity + airy highs)
 * - Multi-Band Compressor (intelligent dynamics for intense, consistent loudness)
 * - Post-EQ (tonal polish & presence)
 * - Limiter (anti-clipping distortion control with safety ceiling)
 *
 * Falls back cleanly to Equalizer + BassBoost + LoudnessEnhancer + Virtualizer on API 24–27
 * or when a device HAL rejects DynamicsProcessing.
 */
class ExtremeAudioEngine {
    private var dynamicsProcessing: DynamicsProcessing? = null
    private var equalizer: Equalizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var attachedSessionId: Int = -1

    data class PowerProfile(
        val enabled: Boolean,
        val intensity: Int,          // 0..100
        val estimatedGainDb: Float,  // Safe perceived loudness gain indicator
        val bassBoostDb: Float,
        val limiterActive: Boolean,
        val usesDynamicsProcessing: Boolean
    )

    fun computeProfile(
        extremeEnabled: Boolean,
        intensityRaw: Int,
        normalize: Boolean,
        ultraDsp: Boolean,
        boostLevelKey: String
    ): PowerProfile {
        val intensity = intensityRaw.coerceIn(0, 100)
        val norm = intensity / 100f
        val baseDb = when (boostLevelKey) {
            "destroza_timpanos" -> 18f
            "rompe_oido" -> 14f
            "agresivo" -> 10f
            "alto" -> 6f
            "medio" -> 3f
            "bajo" -> 1f
            else -> 0f
        }
        val extremeDb = if (extremeEnabled) {
            // Safe logarithmic-feeling loudness curve capped at +24 dB equivalent perceived gain
            4f + (norm * 16f) + (if (ultraDsp) 2f else 0f) + (if (normalize) 1f else 0f)
        } else {
            baseDb + (if (ultraDsp) 2f else 0f)
        }
        val clampedDb = extremeDb.coerceIn(0f, 24f)
        val bassDb = if (extremeEnabled) (3.5f + norm * 5.5f) else (baseDb * 0.25f).coerceAtMost(4f)
        return PowerProfile(
            enabled = extremeEnabled,
            intensity = intensity,
            estimatedGainDb = clampedDb,
            bassBoostDb = bassDb,
            limiterActive = extremeEnabled || ultraDsp || baseDb >= 6f,
            usesDynamicsProcessing = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
        )
    }

    fun apply(
        sessionId: Int,
        eqPreset: String,
        boostLevelKey: String,
        normalize: Boolean,
        ultraDsp: Boolean,
        extremeEnabled: Boolean,
        extremeIntensity: Int
    ): PowerProfile {
        release()
        attachedSessionId = sessionId
        val profile = computeProfile(extremeEnabled, extremeIntensity, normalize, ultraDsp, boostLevelKey)
        if (sessionId <= 0) return profile

        val intensityNorm = profile.intensity / 100f
        var dpAttached = false

        // API 28+: Real DynamicsProcessing (Pre-EQ + Multi-Band Compressor + Post-EQ + Safety Limiter)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            dpAttached = runCatching {
                val bandCount = 5
                val config = DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                    2,
                    true, bandCount,
                    true, bandCount,
                    true, bandCount,
                    true
                ).build()
                val dp = DynamicsProcessing(0, sessionId, config)

                val centerFreqs = floatArrayOf(60f, 230f, 910f, 3600f, 12000f)
                val eqShape = eqShapeFor(eqPreset)
                val extremeShape = if (extremeEnabled) {
                    floatArrayOf(
                        4.0f + intensityNorm * 4.5f,  // Deep sub-bass punch
                        1.2f + intensityNorm * 2.0f,  // Warm body
                        1.0f + intensityNorm * 1.6f,  // Presence
                        2.5f + intensityNorm * 2.8f,  // Vocal clarity
                        2.2f + intensityNorm * 2.6f   // Air & sparkle
                    )
                } else {
                    floatArrayOf(0f, 0f, 0f, 0f, 0f)
                }

                // Configure Pre-EQ & Post-EQ bands with anti-distortion headroom
                for (i in 0 until bandCount) {
                    val preGain = (eqShape[i] + extremeShape[i] * 0.65f).coerceIn(-8f, 12f)
                    val postGain = (extremeShape[i] * 0.45f).coerceIn(-4f, 6f)
                    dp.setPreEqBandAllChannelsTo(
                        i,
                        DynamicsProcessing.EqBand(true, centerFreqs[i], preGain)
                    )
                    dp.setPostEqBandAllChannelsTo(
                        i,
                        DynamicsProcessing.EqBand(true, centerFreqs[i], postGain)
                    )
                }

                // Intelligent Multi-Band Compressor for thick, energetic, controlled loudness
                val mbcThreshold = if (extremeEnabled) (-16f - intensityNorm * 10f) else if (ultraDsp) -14f else -8f
                val mbcRatio = if (extremeEnabled) (2.8f + intensityNorm * 2.2f) else 1.8f
                val mbcPostGain = if (extremeEnabled) (2.5f + intensityNorm * 4.5f) else if (normalize) 1.5f else 0f
                for (i in 0 until bandCount) {
                    val mbcBand = DynamicsProcessing.MbcBand(
                        extremeEnabled || ultraDsp || normalize,
                        centerFreqs[i],
                        4f,   // attackTime ms
                        120f, // releaseTime ms
                        mbcRatio,
                        mbcThreshold,
                        6f,   // kneeWidth dB
                        -70f, // noiseGateThreshold
                        1.0f, // expanderRatio
                        0f,   // preGain dB
                        mbcPostGain.coerceIn(0f, 8f)
                    )
                    dp.setMbcBandAllChannelsTo(i, mbcBand)
                }

                // Anti-clipping Limiter with strict safety ceiling (-0.3 dBFS)
                val limiter = DynamicsProcessing.Limiter(
                    true,
                    profile.limiterActive,
                    0,
                    2f,      // attackTime ms
                    60f,     // releaseTime ms
                    10f,     // ratio
                    -0.8f,   // threshold dB (safety ceiling)
                    if (extremeEnabled) (1.0f + intensityNorm * 2.0f) else 0f
                )
                dp.setLimiterAllChannelsTo(limiter)

                // Safe input gain staging (caps physical digital gain to protect ears & speakers)
                val safeInputGainDb = if (extremeEnabled) (intensityNorm * 6.5f) else 0f
                dp.setInputGainAllChannelsTo(safeInputGainDb)

                dp.enabled = true
                dynamicsProcessing = dp
                true
            }.getOrDefault(false)
        }

        // Legacy/supplementary Equalizer when DynamicsProcessing isn't active
        if (!dpAttached) {
            runCatching {
                val eq = Equalizer(0, sessionId)
                val range = eq.bandLevelRange
                val minLv = range.getOrNull(0)?.toInt() ?: -1500
                val maxLv = range.getOrNull(1)?.toInt() ?: 1500
                val shape = eqShapeFor(eqPreset)
                val bands = eq.numberOfBands.toInt()
                for (b in 0 until bands) {
                    val shapeIdx = ((b.toFloat() / (bands - 1).coerceAtLeast(1)) * 4f).toInt().coerceIn(0, 4)
                    val presetMb = (shape[shapeIdx] * 100f).toInt()
                    val extMb = if (extremeEnabled) ((200 + intensityNorm * 500f).toInt()) else 0
                    val lv = (presetMb + extMb).coerceIn(minLv, maxLv)
                    eq.setBandLevel(b.toShort(), lv.toShort())
                }
                eq.enabled = true
                equalizer = eq
            }
        }

        // LoudnessEnhancer (safe real-world millibel target to avoid clipping/ear harm)
        runCatching {
            val enhancer = LoudnessEnhancer(sessionId)
            val gainMb = if (extremeEnabled) {
                (600 + (intensityNorm * 1800f).toInt()).coerceIn(0, 2600)
            } else {
                val normBonus = if (normalize) 250 else 0
                val ultraBonus = if (ultraDsp) 200 else 0
                val baseMb = when (boostLevelKey) {
                    "destroza_timpanos" -> 2200
                    "rompe_oido" -> 1800
                    "agresivo" -> 1300
                    "alto" -> 800
                    "medio" -> 450
                    "bajo" -> 200
                    else -> 0
                }
                (baseMb + normBonus + ultraBonus).coerceIn(0, 2400)
            }
            enhancer.setTargetGain(gainMb)
            enhancer.enabled = gainMb > 0
            loudnessEnhancer = enhancer
        }

        // BassBoost for physical punch
        runCatching {
            val bb = BassBoost(0, sessionId)
            val strength = if (extremeEnabled) {
                (450 + (intensityNorm * 550f).toInt()).coerceIn(0, 1000).toShort()
            } else if (ultraDsp) {
                350.toShort()
            } else {
                when (boostLevelKey) {
                    "destroza_timpanos", "rompe_oido", "agresivo" -> 700.toShort()
                    "alto" -> 400.toShort()
                    else -> 0.toShort()
                }
            }
            if (bb.strengthSupported && strength > 0) {
                bb.setStrength(strength)
                bb.enabled = true
            } else {
                bb.enabled = false
            }
            bassBoost = bb
        }

        // Subtle Virtualizer stereo widening for Enhanced Dynamics in EXTREME MODE
        if (extremeEnabled && intensityNorm >= 0.2f) {
            runCatching {
                val virt = Virtualizer(0, sessionId)
                if (virt.strengthSupported) {
                    virt.setStrength((250 + (intensityNorm * 400f).toInt()).coerceIn(0, 650).toShort())
                    virt.enabled = true
                }
                virtualizer = virt
            }
        }

        return profile.copy(usesDynamicsProcessing = dpAttached)
    }

    fun release() {
        runCatching { dynamicsProcessing?.release() }
        dynamicsProcessing = null
        runCatching { equalizer?.release() }
        equalizer = null
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
        runCatching { bassBoost?.release() }
        bassBoost = null
        runCatching { virtualizer?.release() }
        virtualizer = null
        attachedSessionId = -1
    }

    private fun eqShapeFor(preset: String): FloatArray = when (preset) {
        "bass" -> floatArrayOf(6f, 4f, 0f, 1f, 2f)
        "vocal" -> floatArrayOf(-2f, 0f, 4f, 5f, 2f)
        "acoustic" -> floatArrayOf(2f, 1f, 1f, 3f, 3f)
        "club" -> floatArrayOf(5f, 3f, -1f, 3f, 4f)
        else -> floatArrayOf(0f, 0f, 0f, 0f, 0f)
    }
}
