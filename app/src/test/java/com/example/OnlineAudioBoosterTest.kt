package com.example

import com.example.audio.OnlineAudioBooster
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnlineAudioBoosterTest {

    @Test
    fun mutedOrDisabledBoost_doesNotEnableBooster() {
        val muted = OnlineAudioBooster.computeOnlineBoostSpec(
            volume = 0f,
            boostLevelKey = "alto",
            normalize = true,
            ultraDsp = true,
            extremeEnabled = true,
            extremeIntensity = 100
        )
        assertFalse(muted.shouldEnable)
        assertEquals(0f, muted.effectiveGainDb, 0.001f)
        assertEquals(0, muted.loudnessTargetMb)

        val disabled = OnlineAudioBooster.computeOnlineBoostSpec(
            volume = 1f,
            boostLevelKey = "indigencia",
            normalize = false,
            ultraDsp = false,
            extremeEnabled = false,
            extremeIntensity = 0
        )
        assertFalse(disabled.shouldEnable)
        assertEquals(0f, disabled.effectiveGainDb, 0.001f)
    }

    @Test
    fun gainScalesProgressivelyWithVolumeAndStaysBelowClippingCeiling() {
        val low = OnlineAudioBooster.computeOnlineBoostSpec(
            volume = 0.25f,
            boostLevelKey = "alto",
            normalize = false,
            ultraDsp = false,
            extremeEnabled = false,
            extremeIntensity = 0
        )
        val mid = OnlineAudioBooster.computeOnlineBoostSpec(
            volume = 0.6f,
            boostLevelKey = "alto",
            normalize = false,
            ultraDsp = false,
            extremeEnabled = false,
            extremeIntensity = 0
        )
        val high = OnlineAudioBooster.computeOnlineBoostSpec(
            volume = 1.0f,
            boostLevelKey = "alto",
            normalize = false,
            ultraDsp = false,
            extremeEnabled = false,
            extremeIntensity = 0
        )

        assertTrue(low.shouldEnable)
        assertTrue(mid.effectiveGainDb > low.effectiveGainDb)
        assertTrue(high.effectiveGainDb > mid.effectiveGainDb)
        assertEquals(high.effectiveGainDb, high.inputGainDb + high.mbcPostGainDb, 0.05f)
        assertTrue(high.limiterCeilingDb < 0f)
    }

    @Test
    fun extremeAndMaxBoostLevels_areMonotonicAndSafelyCapped() {
        val defaultSpec = OnlineAudioBooster.computeOnlineBoostSpec(
            volume = 1f,
            boostLevelKey = "default",
            normalize = false,
            ultraDsp = false,
            extremeEnabled = false,
            extremeIntensity = 0
        )
        val aggressiveSpec = OnlineAudioBooster.computeOnlineBoostSpec(
            volume = 1f,
            boostLevelKey = "agresivo",
            normalize = false,
            ultraDsp = false,
            extremeEnabled = false,
            extremeIntensity = 0
        )
        val maxSpec = OnlineAudioBooster.computeOnlineBoostSpec(
            volume = 1f,
            boostLevelKey = "destroza_timpanos",
            normalize = true,
            ultraDsp = true,
            extremeEnabled = true,
            extremeIntensity = 100
        )

        assertTrue(defaultSpec.shouldEnable)
        assertTrue(defaultSpec.effectiveGainDb > 5f)
        assertTrue(aggressiveSpec.effectiveGainDb > defaultSpec.effectiveGainDb)
        assertTrue(maxSpec.effectiveGainDb <= OnlineAudioBooster.MAX_ONLINE_GAIN_DB)
        assertTrue(maxSpec.loudnessTargetMb <= OnlineAudioBooster.MAX_LOUDNESS_MB)
        assertEquals(-0.6f, maxSpec.limiterCeilingDb, 0.001f)
    }
}
