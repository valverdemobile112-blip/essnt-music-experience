package com.example.audio

import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Dedicated progressive digital audio amplifier exclusively for ONLINE streaming tracks
 * (YouTube embeds playing through Chromium WebView).
 *
 * Also applies the user's 7-band graphic equalizer & preamp cleanly in v13.5.0 whenever
 * non-flat EQ bands or preamp are active, while keeping Pre-EQ bypassed (bit-identical to v13.2.0)
 * when EQ is flat or disabled.
 */
class OnlineAudioBooster {
    private var dynamicsProcessing: DynamicsProcessing? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var lastAppliedKey: String? = null
    private var dpPreEqConfigured: Boolean = false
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
        val shouldEnable: Boolean,
        val eqEnabled: Boolean = false,
        val eqBandsDb: List<Float> = listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f),
        val preampDb: Float = 0f,
        val antiClipping: Boolean = true
    ) {
        val hasActiveEqShape: Boolean
            get() = eqEnabled && (eqBandsDb.any { abs(it) > 0.1f } || abs(preampDb) > 0.1f)

        fun cacheKey(): String {
            val eqTag = if (hasActiveEqShape) {
                eqBandsDb.joinToString(",") { (it * 2f).roundToInt().toString() } + "@${(preampDb * 2f).roundToInt()}"
            } else {
                "flat"
            }
            return "${shouldEnable}|${(effectiveGainDb * 10f).roundToInt()}|${(mbcRatio * 10f).roundToInt()}|$loudnessTargetMb|$eqTag|$antiClipping"
        }
    }

    fun apply(
        volume: Float,
        boostLevelKey: String,
        normalize: Boolean,
        ultraDsp: Boolean,
        extremeEnabled: Boolean,
        extremeIntensity: Int,
        eqEnabled: Boolean = false,
        eqBandsDb: List<Float> = listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f),
        preampDb: Float = 0f,
        antiClipping: Boolean = true
    ): BoostSpec {
        val baseSpec = computeOnlineBoostSpec(
            volume = volume,
            boostLevelKey = boostLevelKey,
            normalize = normalize,
            ultraDsp = ultraDsp,
            extremeEnabled = extremeEnabled,
            extremeIntensity = extremeIntensity
        )
        val clampedBands = List(7) { idx -> eqBandsDb.getOrElse(idx) { 0f }.coerceIn(-12f, 12f) }
        val safePreamp = preampDb.coerceIn(-12f, 12f)
        val hasEq = eqEnabled && (clampedBands.any { abs(it) > 0.1f } || abs(safePreamp) > 0.1f)
        val spec = baseSpec.copy(
            eqEnabled = eqEnabled,
            eqBandsDb = clampedBands,
            preampDb = safePreamp,
            antiClipping = antiClipping,
            shouldEnable = baseSpec.shouldEnable || (hasEq && volume > 0.01f)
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

        // Primary (API 28+): Real DynamicsProcessing on session 0 (optional 7-band Pre-EQ + input gain + MBC + limiter)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && !dpUnavailable) {
            applied = runCatching {
                val needPreEq = spec.hasActiveEqShape
                if (dynamicsProcessing != null && dpPreEqConfigured != needPreEq) {
                    releaseDynamicsProcessingOnly()
                }
                val dp = dynamicsProcessing ?: createDynamicsProcessing(enablePreEq = needPreEq).also {
                    dynamicsProcessing = it
                    dpPreEqConfigured = needPreEq
                }
                updateDynamicsProcessing(dp, spec, needPreEq)
                if (!dp.enabled) dp.enabled = true
                releaseLoudnessEnhancerOnly()
                true
            }.getOrElse {
                releaseDynamicsProcessingOnly()
                dpUnavailable = true
                false
            }
        }

        // Fallback (API 24-27 or OEM HAL rejecting DynamicsProcessing on session 0): LoudnessEnhancer(0)
        if (!applied && !leUnavailable) {
            applied = runCatching {
                val le = loudnessEnhancer ?: LoudnessEnhancer(0).also {
                    loudnessEnhancer = it
                }
                val extraMb = if (spec.hasActiveEqShape) (spec.preampDb * 70f).roundToInt() else 0
                le.setTargetGain((spec.loudnessTargetMb + extraMb).coerceIn(0, MAX_LOUDNESS_MB))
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
        dpPreEqConfigured = false
    }

    private fun releaseLoudnessEnhancerOnly() {
        runCatching {
            loudnessEnhancer?.enabled = false
            loudnessEnhancer?.release()
        }
        loudnessEnhancer = null
    }

    private fun createDynamicsProcessing(enablePreEq: Boolean): DynamicsProcessing {
        val bandCount = BAND_CENTER_FREQS_HZ.size
        val preEqBands = if (enablePreEq) EQ_7_CENTER_FREQS_HZ.size else 0
        val config = DynamicsProcessing.Config.Builder(
            DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
            2,
            enablePreEq, preEqBands,
            true, bandCount,
            false, 0,
            true
        ).build()
        return DynamicsProcessing(0, 0, config)
    }

    private fun updateDynamicsProcessing(dp: DynamicsProcessing, spec: BoostSpec, hasPreEq: Boolean) {
        val combinedInputGain = (spec.inputGainDb + (if (hasPreEq) spec.preampDb * 0.65f else 0f))
            .coerceIn(-8f, 10.5f)
        dp.setInputGainAllChannelsTo(combinedInputGain)

        if (hasPreEq) {
            for (i in EQ_7_CENTER_FREQS_HZ.indices) {
                dp.setPreEqBandAllChannelsTo(
                    i,
                    DynamicsProcessing.EqBand(
                        true,
                        EQ_7_CENTER_FREQS_HZ[i],
                        spec.eqBandsDb.getOrElse(i) { 0f }.coerceIn(-12f, 12f)
                    )
                )
            }
        }

        for (i in BAND_CENTER_FREQS_HZ.indices) {
            dp.setMbcBandAllChannelsTo(
                i,
                DynamicsProcessing.MbcBand(
                    true,
                    BAND_CENTER_FREQS_HZ[i],
                    6f,
                    140f,
                    spec.mbcRatio,
                    spec.mbcThresholdDb,
                    8f,
                    -70f,
                    1.0f,
                    0f,
                    spec.mbcPostGainDb
                )
            )
        }
        dp.setLimiterAllChannelsTo(
            DynamicsProcessing.Limiter(
                true,
                spec.antiClipping || spec.effectiveGainDb > 0.25f,
                0,
                1.5f,
                55f,
                12f,
                spec.limiterCeilingDb,
                0f
            )
        )
    }

    companion object {
        internal const val MAX_ONLINE_GAIN_DB = 15.0f
        internal const val MAX_LOUDNESS_MB = 1400
        internal const val LIMITER_CEILING_DB = -0.6f
        private val BAND_CENTER_FREQS_HZ = floatArrayOf(120f, 1200f, 8000f)
        private val EQ_7_CENTER_FREQS_HZ = floatArrayOf(60f, 150f, 400f, 1000f, 2400f, 6000f, 15000f)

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

            val progressiveScale = ((safeVol - 0.01f) / 0.99f).coerceIn(0f, 1f).pow(0.55f)
            val effectiveDb = (rawTargetDb * progressiveScale).coerceIn(0f, MAX_ONLINE_GAIN_DB)
            val normGain = (effectiveDb / MAX_ONLINE_GAIN_DB).coerceIn(0f, 1f)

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
