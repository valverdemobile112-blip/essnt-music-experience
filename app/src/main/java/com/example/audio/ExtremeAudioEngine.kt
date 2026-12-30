package com.example.audio

import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.os.Build
import com.example.data.EqPresetsCatalog
import kotlin.math.abs

/**
 * Real platform DSP engine for VIBEATS local audio & EXTREME MODE.
 *
 * Upgraded in v13.5.0 to support full 7-band parametric graphic equalization
 * (`60 Hz, 150 Hz, 400 Hz, 1 kHz, 2.4 kHz, 6 kHz, 15 kHz`), preamp staging,
 * and configurable anti-clipping limiter while remaining 100% compatible with
 * EXTREME MODE and older Android API 24-27 Equalizer fallback.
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
        extremeIntensity: Int,
        eqEnabled: Boolean = true,
        eqBandsDb: List<Float>? = null,
        preampDb: Float = 0f,
        antiClipping: Boolean = true
    ): PowerProfile {
        release()
        attachedSessionId = sessionId
        val profile = computeProfile(extremeEnabled, extremeIntensity, normalize, ultraDsp, boostLevelKey)
        if (sessionId <= 0) return profile

        val intensityNorm = profile.intensity / 100f
        var dpAttached = false
        val resolvedEq7 = resolve7BandGains(eqPreset, eqEnabled, eqBandsDb)
        val safePreamp = if (eqEnabled) preampDb.coerceIn(-12f, 12f) else 0f

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            dpAttached = runCatching {
                val bandCount = CENTER_FREQS_7_HZ.size
                val config = DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                    2,
                    true, bandCount,
                    true, bandCount,
                    true, bandCount,
                    true
                ).build()
                val dp = DynamicsProcessing(0, sessionId, config)

                val extremeShape = if (extremeEnabled) {
                    floatArrayOf(
                        4.0f + intensityNorm * 4.5f,  // 60 Hz
                        2.2f + intensityNorm * 2.8f,  // 150 Hz
                        1.0f + intensityNorm * 1.4f,  // 400 Hz
                        0.8f + intensityNorm * 1.4f,  // 1 kHz
                        2.2f + intensityNorm * 2.6f,  // 2.4 kHz
                        2.5f + intensityNorm * 2.8f,  // 6 kHz
                        2.0f + intensityNorm * 2.4f   // 15 kHz
                    )
                } else {
                    FloatArray(bandCount) { 0f }
                }

                for (i in 0 until bandCount) {
                    val preGain = (resolvedEq7[i] + extremeShape[i] * 0.65f).coerceIn(-12f, 12f)
                    val postGain = (extremeShape[i] * 0.45f).coerceIn(-4f, 6f)
                    dp.setPreEqBandAllChannelsTo(
                        i,
                        DynamicsProcessing.EqBand(true, CENTER_FREQS_7_HZ[i], preGain)
                    )
                    dp.setPostEqBandAllChannelsTo(
                        i,
                        DynamicsProcessing.EqBand(true, CENTER_FREQS_7_HZ[i], postGain)
                    )
                }

                val mbcThreshold = if (extremeEnabled) (-16f - intensityNorm * 10f) else if (ultraDsp) -14f else -8f
                val mbcRatio = if (extremeEnabled) (2.8f + intensityNorm * 2.2f) else 1.8f
                val mbcPostGain = if (extremeEnabled) (2.5f + intensityNorm * 4.5f) else if (normalize) 1.5f else 0f
                for (i in 0 until bandCount) {
                    val mbcBand = DynamicsProcessing.MbcBand(
                        extremeEnabled || ultraDsp || normalize,
                        CENTER_FREQS_7_HZ[i],
                        4f,
                        120f,
                        mbcRatio,
                        mbcThreshold,
                        6f,
                        -70f,
                        1.0f,
                        0f,
                        mbcPostGain.coerceIn(0f, 8f)
                    )
                    dp.setMbcBandAllChannelsTo(i, mbcBand)
                }

                val limiterActive = antiClipping || profile.limiterActive
                val limiter = DynamicsProcessing.Limiter(
                    true,
                    limiterActive,
                    0,
                    2f,
                    60f,
                    10f,
                    -0.8f,
                    if (extremeEnabled) (1.0f + intensityNorm * 2.0f) else 0f
                )
                dp.setLimiterAllChannelsTo(limiter)

                val baseInputGain = if (extremeEnabled) (intensityNorm * 6.5f) else 0f
                val totalInputGain = (baseInputGain + safePreamp).coerceIn(-12f, 12f)
                dp.setInputGainAllChannelsTo(totalInputGain)

                dp.enabled = true
                dynamicsProcessing = dp
                true
            }.getOrDefault(false)
        }

        if (!dpAttached) {
            runCatching {
                val eq = Equalizer(0, sessionId)
                val range = eq.bandLevelRange
                val minLv = range.getOrNull(0)?.toInt() ?: -1500
                val maxLv = range.getOrNull(1)?.toInt() ?: 1500
                val bands = eq.numberOfBands.toInt()
                for (b in 0 until bands) {
                    val centerHz = runCatching { eq.getCenterFreq(b.toShort()) / 1000f }.getOrDefault(1000f)
                    val nearestGainDb = nearest7BandGain(centerHz, resolvedEq7) + safePreamp * 0.6f
                    val presetMb = (nearestGainDb * 100f).toInt()
                    val extMb = if (extremeEnabled) ((200 + intensityNorm * 500f).toInt()) else 0
                    val lv = (presetMb + extMb).coerceIn(minLv, maxLv)
                    eq.setBandLevel(b.toShort(), lv.toShort())
                }
                eq.enabled = true
                equalizer = eq
            }
        }

        runCatching {
            val enhancer = LoudnessEnhancer(sessionId)
            val gainMb = if (extremeEnabled) {
                (600 + (intensityNorm * 1800f).toInt()).coerceIn(0, 2600)
            } else {
                val normBonus = if (normalize) 250 else 0
                val ultraBonus = if (ultraDsp) 200 else 0
                val preampBonus = if (!dpAttached && safePreamp > 0f) (safePreamp * 65f).toInt() else 0
                val baseMb = when (boostLevelKey) {
                    "destroza_timpanos" -> 2200
                    "rompe_oido" -> 1800
                    "agresivo" -> 1300
                    "alto" -> 800
                    "medio" -> 450
                    "bajo" -> 200
                    else -> 0
                }
                (baseMb + normBonus + ultraBonus + preampBonus).coerceIn(0, 2400)
            }
            enhancer.setTargetGain(gainMb)
            enhancer.enabled = gainMb > 0
            loudnessEnhancer = enhancer
        }

        runCatching {
            val bb = BassBoost(0, sessionId)
            val extraSub = if (eqEnabled && resolvedEq7[0] >= 4f) ((resolvedEq7[0] - 3f) * 55f).toInt() else 0
            val strength = if (extremeEnabled) {
                (450 + (intensityNorm * 550f).toInt()).coerceIn(0, 1000).toShort()
            } else if (ultraDsp) {
                (350 + extraSub).coerceIn(0, 1000).toShort()
            } else {
                val base = when (boostLevelKey) {
                    "destroza_timpanos", "rompe_oido", "agresivo" -> 700
                    "alto" -> 400
                    else -> 0
                }
                (base + extraSub).coerceIn(0, 1000).toShort()
            }
            if (bb.strengthSupported && strength > 0) {
                bb.setStrength(strength)
                bb.enabled = true
            } else {
                bb.enabled = false
            }
            bassBoost = bb
        }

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

    companion object {
        val CENTER_FREQS_7_HZ = floatArrayOf(60f, 150f, 400f, 1000f, 2400f, 6000f, 15000f)

        fun resolve7BandGains(
            preset: String,
            eqEnabled: Boolean,
            explicitBandsDb: List<Float>?
        ): FloatArray {
            if (!eqEnabled) return FloatArray(7) { 0f }
            if (explicitBandsDb != null && explicitBandsDb.size == 7) {
                return FloatArray(7) { idx -> explicitBandsDb[idx].coerceIn(-12f, 12f) }
            }
            val found = EqPresetsCatalog.resolveBandsForPreset(preset, emptyList())
            return if (found != null) {
                FloatArray(7) { idx -> found.bandsDb.getOrElse(idx) { 0f }.coerceIn(-12f, 12f) }
            } else {
                FloatArray(7) { 0f }
            }
        }

        fun nearest7BandGain(freqHz: Float, gains7: FloatArray): Float {
            var bestIdx = 0
            var bestDist = Float.MAX_VALUE
            for (i in CENTER_FREQS_7_HZ.indices) {
                val dist = abs(CENTER_FREQS_7_HZ[i] - freqHz)
                if (dist < bestDist) {
                    bestDist = dist
                    bestIdx = i
                }
            }
            return gains7[bestIdx]
        }
    }
}
