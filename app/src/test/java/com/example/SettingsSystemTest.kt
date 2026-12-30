package com.example

import com.example.audio.ExtremeAudioEngine
import com.example.audio.OnlineAudioBooster
import com.example.data.DevicesRegistryCodec
import com.example.data.EqPresetsCatalog
import com.example.data.EqualizerStateConfig
import com.example.data.GestureDirection
import com.example.data.GesturesDefaults
import com.example.data.RegisteredDeviceRecord
import com.example.data.SettingsArchitecture
import com.example.data.SettingsDestinationKind
import com.example.data.SettingsSchema
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSystemTest {

    @Test
    fun bubbleArchitecture_hasAll8UniqueBubblesAndLogicalSubSections() {
        val bubbles = SettingsArchitecture.bubbles
        assertEquals(8, bubbles.size)
        assertEquals(8, bubbles.map { it.id }.toSet().size)
        assertEquals(
            listOf("01", "02", "03", "04", "05", "06", "07", "08"),
            bubbles.map { it.numberLabel }
        )
        bubbles.forEach { b ->
            assertTrue("Bubble ${b.id} must have multiple subsections", b.subSections.size >= 3)
            assertTrue("Bubble ${b.id} description should not be blank", b.description.isNotBlank())
        }
        val flatSubIds = bubbles.flatMap { it.subSections }.map { it.id }
        assertEquals(flatSubIds.size, flatSubIds.toSet().size)
    }

    @Test
    fun globalSearch_isAccentInsensitiveAndJumpsDirectlyToTargets() {
        val eqResults = SettingsArchitecture.search("ecualizador")
        assertTrue(eqResults.any { it.subSection.kind == SettingsDestinationKind.EQUALIZER_SCREEN })

        val cacheResults = SettingsArchitecture.search("cache")
        assertTrue(cacheResults.any { it.subSection.kind == SettingsDestinationKind.STORAGE_DIAGNOSTICS })

        val gestureResults = SettingsArchitecture.search("gestos")
        assertTrue(gestureResults.any { it.subSection.kind == SettingsDestinationKind.GESTURES_HUB })

        val btResults = SettingsArchitecture.search("bluetooth")
        assertTrue(btResults.any { it.subSection.kind == SettingsDestinationKind.DEVICES_HUB })

        val privacyResults = SettingsArchitecture.search("privacidad")
        assertTrue(privacyResults.isNotEmpty())
    }

    @Test
    fun equalizerCatalog_has7Bands15BuiltInPresetsAndCustomRoundTrip() {
        assertEquals(7, EqPresetsCatalog.bands.size)
        assertEquals(listOf(60, 150, 400, 1000, 2400, 6000, 15000), EqPresetsCatalog.bands.map { it.freqHz })
        assertEquals(15, EqPresetsCatalog.builtInPresets.size)
        assertEquals(15, EqPresetsCatalog.builtInPresets.map { it.id }.toSet().size)
        EqPresetsCatalog.builtInPresets.forEach { preset ->
            assertEquals(7, preset.bandsDb.size)
        }

        val clamped = EqPresetsCatalog.clampBands(listOf(-40f, 18.24f, 3.1f, Float.NaN, 0f, -12.5f))
        assertEquals(7, clamped.size)
        assertEquals(-12f, clamped[0], 0.001f)
        assertEquals(12f, clamped[1], 0.001f)
        assertEquals(3.0f, clamped[2], 0.001f)
        assertEquals(0f, clamped[3], 0.001f)
        assertEquals(-12f, clamped[5], 0.001f)
        assertEquals(0f, clamped[6], 0.001f)

        val encoded = EqPresetsCatalog.encode(
            EqualizerStateConfig(
                enabled = true,
                activePresetId = "custom_club",
                bandsDb = listOf(5f, 4f, 1f, 0f, 2f, 4f, 5f),
                preampDb = 2.5f,
                stereoBalance = -0.35f,
                antiClipping = true,
                normalizeLoudness = true
            )
        )
        val decoded = EqPresetsCatalog.decode(encoded, "flat", normalizeDefault = false)
        assertEquals("custom_club", decoded.activePresetId)
        assertEquals(2.5f, decoded.preampDb, 0.001f)
        assertEquals(-0.35f, decoded.stereoBalance, 0.001f)
        assertEquals(5f, decoded.bandsDb[0], 0.001f)
    }

    @Test
    fun extremeAudioEngine_resolves7BandEqRespectingEnableFlag() {
        val custom = listOf(6f, 4f, 1f, 0f, 2f, 4f, 5f)
        val active = ExtremeAudioEngine.resolve7BandGains("flat", eqEnabled = true, explicitBandsDb = custom)
        assertEquals(7, active.size)
        assertEquals(6f, active[0], 0.001f)
        assertEquals(5f, active[6], 0.001f)

        val bypassed = ExtremeAudioEngine.resolve7BandGains("bass_boost", eqEnabled = false, explicitBandsDb = custom)
        assertTrue(bypassed.all { it == 0f })

        val preset = ExtremeAudioEngine.resolve7BandGains("vocal", eqEnabled = true, explicitBandsDb = null)
        assertEquals(5.0f, preset[3], 0.001f)
    }

    @Test
    fun gesturesDefaults_decodes5IndependentRulesAndPreservesIsolation() {
        val cfg = GesturesDefaults.decode(
            rawJson = null,
            legacySwipeRight = true,
            legacySwipeLeft = false,
            legacyCoverSwipe = true,
            legacyHaptics = true
        )
        assertTrue(cfg.masterEnabled)
        assertEquals(5, cfg.rules.size)
        val right = cfg.rules.first { it.id == GestureDirection.SWIPE_RIGHT.id }
        val left = cfg.rules.first { it.id == GestureDirection.SWIPE_LEFT.id }
        assertTrue(right.enabled)
        assertFalse(left.enabled)

        // Mutating one gesture leaves the remaining 4 intact on encode/decode round-trip
        val updated = cfg.copy(
            rules = cfg.rules.map {
                if (it.id == GestureDirection.SWIPE_UP.id) it.copy(sensitivity = 1.45f, minDistanceDp = 48, action = "open_lyrics") else it
            }
        )
        val decoded = GesturesDefaults.decode(
            rawJson = GesturesDefaults.encode(updated),
            legacySwipeRight = true,
            legacySwipeLeft = true,
            legacyCoverSwipe = true,
            legacyHaptics = true
        )
        val up = decoded.rules.first { it.id == GestureDirection.SWIPE_UP.id }
        assertEquals(1.45f, up.sensitivity, 0.001f)
        assertEquals(48, up.minDistanceDp)
        assertEquals("open_lyrics", up.action)
        assertEquals("play_next", decoded.rules.first { it.id == GestureDirection.SWIPE_RIGHT.id }.action)
    }

    @Test
    fun devicesRegistryCodec_roundTripsRegisteredDevices() {
        val record = RegisteredDeviceRecord(
            id = "dev_1234",
            customName = "Mi Pixel Estudio",
            manufacturer = "Google",
            model = "Pixel",
            osVersion = "Android 15",
            sdkInt = 35,
            appVersion = "13.5.0",
            versionCode = 1350,
            registeredAtMs = 1000L,
            lastActiveAtMs = 2000L,
            isCurrentDevice = true,
            isAuthorized = true
        )
        val decoded = DevicesRegistryCodec.decode(DevicesRegistryCodec.encode(listOf(record)))
        assertEquals(1, decoded.size)
        assertEquals("Mi Pixel Estudio", decoded.first().customName)
        assertTrue(decoded.first().isCurrentDevice)
    }

    @Test
    fun settingsSchemaResetKeys_includeSectionTogglesAndChoices() {
        val calidadKeys = SettingsSchema.allResettableKeysInSection("calidad")
        assertTrue(calidadKeys.contains("calidad.ecualizador"))
        assertTrue(calidadKeys.contains("calidad.ultraDsp"))
        assertTrue(calidadKeys.contains("calidad.refuerzoVolumen"))

        val aparienciaKeys = SettingsSchema.allResettableKeysInSection("apariencia")
        assertTrue(aparienciaKeys.contains("apariencia.tema"))
        assertTrue(aparienciaKeys.contains("apariencia.introAnimada"))
        assertNotNull(SettingsSchema.getItem("dispositivos", "pausarAlDesconectar"))
    }

    @Test
    fun onlineBoostSpec_preservesv1320BehaviorWhenEqIsFlat() {
        val baseline = OnlineAudioBooster.computeOnlineBoostSpec(
            volume = 0.8f,
            boostLevelKey = "alto",
            normalize = true,
            ultraDsp = true,
            extremeEnabled = false,
            extremeIntensity = 50
        )
        assertTrue(baseline.shouldEnable)
        assertTrue(baseline.effectiveGainDb > 0f)
        assertEquals(-0.6f, baseline.limiterCeilingDb, 0.001f)
    }
}
