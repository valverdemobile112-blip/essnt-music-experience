package com.example.audio

import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Dedicated progressive digital audio amplifier exclusively for ONLINE streaming tracks
 * (YouTube embeds playing through Chromium WebView).
 *
 * Why this is needed:
 * YouTube's cross-origin iframe blocks DOM/WebAudio inspection (`frame.contentDocument == null`),
 * so JS-side gain boosts never execute and online playback is capped at YouTube's 0 dBFS ceiling.
 *
 * How this works without touching local MediaPlayer, playback logic, or UI:
 * - Attaches Android's native DSP (`DynamicsProcessing` on API 28+, falling back to
 *   `LoudnessEnhancer` on API 24–27 or HALs rejecting DynamicsProcessing) to output mix session 0
 *   ONLY while an online track is actively playing (`activeYouTubeTrack != null && playing`).
 * - Applies split gain staging (input gain + soft-knee multi-band compressor makeup) behind a
 *   strict anti-clipping safety limiter (-0.6 dBFS ceiling) for higher real perceived loudness
 *   with minimal distortion and maximum fidelity.
 * - Immediately disables and releases whenever playback pauses, stops, or switches to a local
 *   track, leaving local audio completely untouched.
 */
class OnlineAudioBooster {
    private var dynamicsProcessing: DynamicsProcessing? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var lastAppliedKey: String? = null
    private var dpUnavailable = false
    private var leUnavailable = false

    data class BoostSpec(
        val effectiveGainDb: Float,
        val inputGainDb: Float,
        val mbcPostGainDb: Float,
        val mbcThresholdDb: Float,
        val mbcRatio: Float,
        val limiterCeilingDb: Float,
        val loudnessTargetMb: Int,
        val shouldEnable: Boolean
    ) {
        fun cacheKey(): String =
            "${shouldEnable}|${(effectiveGainDb * 10f).roundToInt()}|${(mbcRatio * 10f).roundToInt()}|$loudnessTargetMb"
    }

    fun apply(
        volume: Float,
        boostLevelKey: String,
        normalize: Boolean,
        ultraDsp: Boolean,
        extremeEnabled: Boolean,
        extremeIntensity: Int
    ): BoostSpec {
        val spec = computeOnlineBoostSpec(
            volume = volume,
            boostLevelKey = boostLevelKey,
            normalize = normalize,
            ultraDsp = ultraDsp,
            extremeEnabled = extremeEnabled,
            extremeIntensity = extremeIntensity
        )
        if (!spec.shouldEnable) {
            disableAndRelease()
            return spec
        }

        val key = spec.cacheKey()
        if (key == lastAppliedKey && (dynamicsProcessing != null || loudnessEnhancer != null)) {
            return spec
        }

        var applied = false

        // Primary (API 28+): Real DynamicsProcessing on session 0 (input gain + MBC + anti-clipping limiter)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && !dpUnavailable) {
            applied = runCatching {
                val dp = dynamicsProcessing ?: createDynamicsProcessing().also {
                    dynamicsProcessing = it
                }
                updateDynamicsProcessing(dp, spec)
                if (!dp.enabled) dp.enabled = true
                // Ensure fallback enhancer isn't double-boosting when DynamicsProcessing is active
                releaseLoudnessEnhancerOnly()
                true
            }.getOrElse {
                releaseDynamicsProcessingOnly()
                dpUnavailable = true
                false
            }
        }

        // Fallback (API 24–27 or OEM HAL rejecting DynamicsProcessing on session 0): LoudnessEnhancer(0)
        if (!applied && !leUnavailable) {
            applied = runCatching {
                val le = loudnessEnhancer ?: LoudnessEnhancer(0).also {
                    loudnessEnhancer = it
                }
                le.setTargetGain(spec.loudnessTargetMb)
                if (!le.enabled) le.enabled = true
                true
            }.getOrElse {
                releaseLoudnessEnhancerOnly()
                leUnavailable = true
                false
            }
        }

        lastAppliedKey = if (applied) key else null
        return spec
    }

    fun disableAndRelease() {
        lastAppliedKey = null
        releaseDynamicsProcessingOnly()
        releaseLoudnessEnhancerOnly()
    }

    private fun releaseDynamicsProcessingOnly() {
        runCatching {
            dynamicsProcessing?.enabled = false
            dynamicsProcessing?.release()
        }
        dynamicsProcessing = null
    }

    private fun releaseLoudnessEnhancerOnly() {
        runCatching {
            loudnessEnhancer?.enabled = false
            loudnessEnhancer?.release()
        }
        loudnessEnhancer = null
    }

    private fun createDynamicsProcessing(): DynamicsProcessing {
        val bandCount = BAND_CENTER_FREQS_HZ.size
        val config = DynamicsProcessing.Config.Builder(
            DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
            2,
            false, 0,          // Pre-EQ disabled to preserve natural tonal fidelity
            true, bandCount,   // Soft-knee 3-band compressor for controlled perceived loudness
            false, 0,          // Post-EQ disabled to preserve original mix balance
            true               // Strict anti-clipping output limiter
        ).build()
        return DynamicsProcessing(0, 0, config)
    }

    private fun updateDynamicsProcessing(dp: DynamicsProcessing, spec: BoostSpec) {
        dp.setInputGainAllChannelsTo(spec.inputGainDb)
        for (i in BAND_CENTER_FREQS_HZ.indices) {
            dp.setMbcBandAllChannelsTo(
                i,
                DynamicsProcessing.MbcBand(
                    true,
                    BAND_CENTER_FREQS_HZ[i],
                    6f,                   // Gentle attack (ms) preserves transients
                    140f,                 // Smooth release (ms) prevents pumping
                    spec.mbcRatio,
                    spec.mbcThresholdDb,
                    8f,                   // Wide soft knee (dB) keeps sound natural
                    -70f,                 // Noise gate safely out of the way
                    1.0f,                 // Expander neutral
                    0f,                   // Pre-gain neutral
                    spec.mbcPostGainDb
                )
            )
        }
        dp.setLimiterAllChannelsTo(
            DynamicsProcessing.Limiter(
                true,
                true,
                0,
                1.5f,                     // Fast attack (ms) stops digital peaks
                55f,                      // Clean release (ms)
                12f,                      // Firm limiting ratio
                spec.limiterCeilingDb,    // Strict anti-clipping ceiling (-0.6 dBFS)
                0f                        // Zero post-limiter gain to prevent clipping
            )
        )
    }

    companion object {
        internal const val MAX_ONLINE_GAIN_DB = 15.0f
        internal const val MAX_LOUDNESS_MB = 1400
        internal const val LIMITER_CEILING_DB = -0.6f
        private val BAND_CENTER_FREQS_HZ = floatArrayOf(120f, 1200f, 8000f)

        /**
         * Pure gain-staging curve for online playback:
         * - Scales progressively with the active volume slider (zero hiss near mute).
         * - Always gives online tracks real additional headroom compared to YouTube's 0 dB cap.
         * - Splits boost cleanly between input gain (~58%) and MBC makeup (~42%) ahead of a
         *   -0.6 dBFS limiter to prevent clipping, saturation, or excessive distortion.
         */
        fun computeOnlineBoostSpec(
            volume: Float,
            boostLevelKey: String,
            normalize: Boolean,
            ultraDsp: Boolean,
            extremeEnabled: Boolean,
            extremeIntensity: Int
        ): BoostSpec {
            val safeVol = volume.coerceIn(0f, 1f)
            if (safeVol <= 0.01f) {
                return BoostSpec(
                    effectiveGainDb = 0f,
                    inputGainDb = 0f,
                    mbcPostGainDb = 0f,
                    mbcThresholdDb = -10f,
                    mbcRatio = 1.0f,
                    limiterCeilingDb = LIMITER_CEILING_DB,
                    loudnessTargetMb = 0,
                    shouldEnable = false
                )
            }

            val baseDb = when (boostLevelKey) {
                "indigencia", "aburrido" -> 0f
                "bajo" -> 2.5f
                "medio" -> 5.0f
                "alto" -> 7.5f
                "agresivo" -> 9.5f
                "rompe_oido" -> 11.5f
                "destroza_timpanos" -> 13.0f
                else -> 6.5f
            }
            val intensityNorm = extremeIntensity.coerceIn(0, 100) / 100f
            val extremeTargetDb = if (extremeEnabled) (6.0f + intensityNorm * 7.5f) else 0f
            val bonusDb = (if (normalize) 1.5f else 0f) + (if (ultraDsp) 1.5f else 0f)
            val rawTargetDb = (maxOf(baseDb, extremeTargetDb) + bonusDb).coerceIn(0f, MAX_ONLINE_GAIN_DB)

            if (rawTargetDb <= 0.05f) {
                return BoostSpec(
                    effectiveGainDb = 0f,
                    inputGainDb = 0f,
                    mbcPostGainDb = 0f,
                    mbcThresholdDb = -10f,
                    mbcRatio = 1.0f,
                    limiterCeilingDb = LIMITER_CEILING_DB,
                    loudnessTargetMb = 0,
                    shouldEnable = false
                )
            }

            // Smooth progressive curve so quiet listening stays gentle while high volume gets full output
            val progressiveScale = ((safeVol - 0.01f) / 0.99f).coerceIn(0f, 1f).pow(0.55f)
            val effectiveDb = (rawTargetDb * progressiveScale).coerceIn(0f, MAX_ONLINE_GAIN_DB)
            val normGain = (effectiveDb / MAX_ONLINE_GAIN_DB).coerceIn(0f, 1f)

            // Split gain cleanly across input gain + multi-band makeup to prevent single-stage saturation
            val inputGainDb = (effectiveDb * 0.58f).coerceIn(0f, 8.7f)
            val mbcPostGainDb = (effectiveDb * 0.42f).coerceIn(0f, 6.5f)
            val mbcThresholdDb = -12f - (normGain * 10f)
            val mbcRatio = 1.8f + (normGain * 1.6f)
            val loudnessTargetMb = (effectiveDb * 100f).roundToInt().coerceIn(0, MAX_LOUDNESS_MB)

            return BoostSpec(
                effectiveGainDb = effectiveDb,
                inputGainDb = inputGainDb,
                mbcPostGainDb = mbcPostGainDb,
                mbcThresholdDb = mbcThresholdDb,
                mbcRatio = mbcRatio,
                limiterCeilingDb = LIMITER_CEILING_DB,
                loudnessTargetMb = loudnessTargetMb,
                shouldEnable = effectiveDb >= 0.25f
            )
        }
    }
}
