package com.example

import com.example.data.CachedLyricsEntry
import com.example.data.EnergyBand
import com.example.data.LyricsResult
import com.example.data.ReplayPlay
import com.example.data.SmartQueueEngine
import com.example.data.VibeAudioIntelligence
import com.example.data.VibeHelloEngine
import com.example.data.VibeHelloStrategy
import com.example.data.YouTubeTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeepEvolutionTest {

    @Test
    fun audioIntelligence_marksMetadataHonestly_neverClaimsPcmAnalysis() {
        val profile = VibeAudioIntelligence.analyzeTrack(
            title = "Tití Me Preguntó",
            artist = "Bad Bunny",
            durationSec = 243
        )
        assertFalse(profile.isMeasuredFromPcm)
        assertEquals("METADATA_HEURISTIC", profile.source)
        assertEquals(243, profile.durationSec)
    }

    @Test
    fun audioIntelligence_selectsShortPunchyForShortOrLiveTracks() {
        val shortTrack = VibeAudioIntelligence.analyzeTrack("Intro", "Artist A", durationSec = 28)
        val normalTrack = VibeAudioIntelligence.analyzeTrack("Main Song", "Artist B", durationSec = 200)
        val plan = VibeAudioIntelligence.recommendTransition(shortTrack, normalTrack, configuredCrossfadeSec = 10)
        assertEquals(VibeHelloStrategy.SHORT_PUNCHY, plan.strategy)
        assertTrue("Short track crossfade must stay clamped safely (got ${plan.durationMs}ms)", plan.durationMs <= 7000L)

        val liveTrack = VibeAudioIntelligence.analyzeTrack("Canción (Live En Vivo)", "Artist C", durationSec = 220)
        val livePlan = VibeAudioIntelligence.recommendTransition(normalTrack, liveTrack, configuredCrossfadeSec = 6)
        assertEquals(VibeHelloStrategy.SHORT_PUNCHY, livePlan.strategy)
    }

    @Test
    fun audioIntelligence_selectsLowEnergyBridgeForCalmAcousticPairs() {
        val a = VibeAudioIntelligence.analyzeTrack("Noche (Acoustic)", "Artist A", durationSec = 210)
        val b = VibeAudioIntelligence.analyzeTrack("Piano Lento (Ballad)", "Artist B", durationSec = 240)
        assertEquals(EnergyBand.CALM, a.energyBand)
        assertEquals(EnergyBand.CALM, b.energyBand)

        val plan = VibeAudioIntelligence.recommendTransition(a, b, configuredCrossfadeSec = 6)
        assertEquals(VibeHelloStrategy.LOW_ENERGY_BRIDGE, plan.strategy)
        assertTrue(plan.durationMs >= 6000L)
    }

    @Test
    fun audioIntelligence_respectsDisabledCrossfade() {
        val a = VibeAudioIntelligence.analyzeTrack("Song A", "Artist A", durationSec = 200)
        val b = VibeAudioIntelligence.analyzeTrack("Song B", "Artist B", durationSec = 200)
        val plan = VibeAudioIntelligence.recommendTransition(a, b, configuredCrossfadeSec = 0)
        assertEquals(0L, plan.durationMs)
    }

    @Test
    fun vibeHelloEngine_allStrategiesPreserveEqualPowerAndMonotonicity() {
        val checkpoints = listOf(0f, 0.1f, 0.25f, 0.4f, 0.5f, 0.6f, 0.75f, 0.9f, 1.0f)
        for (strategy in VibeHelloStrategy.entries) {
            assertEquals(1.0f, VibeHelloEngine.outgoingGain(0f, strategy), 0.001f)
            assertEquals(0.0f, VibeHelloEngine.incomingGain(0f, strategy), 0.001f)
            assertEquals(0.0f, VibeHelloEngine.outgoingGain(1f, strategy), 0.001f)
            assertEquals(1.0f, VibeHelloEngine.incomingGain(1f, strategy), 0.001f)

            var prevOut = 1.1f
            var prevIn = -0.1f
            for (t in checkpoints) {
                val outG = VibeHelloEngine.outgoingGain(t, strategy)
                val inG = VibeHelloEngine.incomingGain(t, strategy)
                val power = VibeHelloEngine.totalPower(t, strategy)
                assertTrue("$strategy power mismatch at t=$t: $power", kotlin.math.abs(power - 1.0f) < 0.002f)
                assertTrue("$strategy outgoing not monotonic at t=$t", outG <= prevOut + 0.0005f)
                assertTrue("$strategy incoming not monotonic at t=$t", inG >= prevIn - 0.0005f)
                prevOut = outG
                prevIn = inG
            }
            assertEquals(0.7071f, VibeHelloEngine.outgoingGain(0.5f, strategy), 0.002f)
            assertEquals(0.7071f, VibeHelloEngine.incomingGain(0.5f, strategy), 0.002f)
        }
    }

    @Test
    fun lyricsCacheEntry_expiresEmptyMissesFasterThanHits() {
        val dummy = LyricsResult(synced = null, plain = "hello", source = "LRCLIB")
        val now = 1_000_000_000L
        val hit = CachedLyricsEntry(dummy, storedAtMs = now, isEmptyMiss = false)
        val miss = CachedLyricsEntry(LyricsResult(null, null, "LRCLIB"), storedAtMs = now, isEmptyMiss = true)

        val oneHourLater = now + 60L * 60L * 1000L
        val twoDaysLater = now + 48L * 60L * 60L * 1000L

        assertFalse(hit.isExpired(oneHourLater))
        assertTrue(miss.isExpired(oneHourLater))
        assertTrue(hit.isExpired(twoDaysLater))
    }

    @Test
    fun smartQueue_excludesActiveAndQueuedTracks_andRanksArtistMatchesFirst() {
        val active = YouTubeTrack("v0", "Active Song", "Bad Bunny", "", "https://youtube.com/watch?v=v0")
        val queued = YouTubeTrack("v1", "Queued Song", "KAROL G", "", "https://youtube.com/watch?v=v1")
        val sameArtist = YouTubeTrack("v2", "Another Hit", "Bad Bunny", "", "https://youtube.com/watch?v=v2")
        val other = YouTubeTrack("v3", "Other Song", "Coldplay", "", "https://youtube.com/watch?v=v3")

        val suggestions = SmartQueueEngine.buildSmartQueueSuggestions(
            activeTrack = active,
            activeQueue = listOf(active, queued),
            history = listOf(other, sameArtist),
            homeCharts = listOf(queued, other),
            liked = emptyList(),
            limit = 5
        )

        assertEquals(listOf("v2", "v3"), suggestions.map { it.videoId })
    }

    @Test
    fun smartHomeSummary_usesExactTrackedSecondsWithoutSimulation() {
        val track = YouTubeTrack("v1", "Song One", "Bad Bunny", "", "https://youtube.com/watch?v=v1")
        val plays = listOf(ReplayPlay(track = track, count = 2, totalListeningSec = 180L))
        val summary = SmartQueueEngine.buildSmartHomeSummary(listOf(track), plays)

        assertEquals(3, summary.trackedMinutes)
        assertEquals("Bad Bunny", summary.topArtist)
        assertEquals("v1", summary.continueTrack?.videoId)
    }

    @Test
    fun searchSuggestions_supportsAccentInsensitivePrefixAndSubsequence() {
        val track = YouTubeTrack("v1", "Tití Me Preguntó", "Bad Bunny", "", "https://youtube.com/watch?v=v1")
        val results = SmartQueueEngine.buildSearchSuggestions(
            query = "bunn",
            historyQueries = listOf("Reggaetón Mix", "Música Urbana"),
            recentTracks = listOf(track),
            genreNames = listOf("Pop", "Reggaetón", "Rock")
        )
        assertTrue(results.contains("Bad Bunny"))
        assertFalse(results.contains("Rock"))
    }

    @Test
    fun realAudioVisualizer_fftBinning_handlesSilenceAndRealToneSpikes() {
        val silence = ByteArray(64)
        val silentBands = com.example.audio.RealAudioVisualizerEngine.computeLogSpectrumBands(silence, 16)
        assertEquals(16, silentBands.size)
        assertTrue(silentBands.all { it == 0f })

        val tone = ByteArray(64)
        tone[10] = 90
        tone[11] = 70
        val toneBands = com.example.audio.RealAudioVisualizerEngine.computeLogSpectrumBands(tone, 16)
        assertEquals(16, toneBands.size)
        assertTrue("Expected non-zero energy for real FFT spike", toneBands.maxOrNull()!! > 0.5f)
        assertTrue("All bands must remain clamped in 0..1", toneBands.all { it in 0f..1f })
    }

    @Test
    fun lyricsProviderRegistry_prefersPrimaryHitWithoutCallingFallback() = kotlinx.coroutines.runBlocking {
        var fallbackCalled = false
        val primary = object : com.example.data.LyricsProvider {
            override val providerName = "PRIMARY"
            override suspend fun lookup(title: String, artist: String, durationSec: Int, rawTitle: String, trackId: String?) =
                Result.success(LyricsResult(synced = listOf(com.example.data.LyricLine(1f, "line")), plain = "line", source = "PRIMARY"))
        }
        val fallback = object : com.example.data.LyricsProvider {
            override val providerName = "FALLBACK"
            override suspend fun lookup(title: String, artist: String, durationSec: Int, rawTitle: String, trackId: String?): Result<LyricsResult> {
                fallbackCalled = true
                return Result.success(LyricsResult(synced = null, plain = "fallback", source = "FALLBACK"))
            }
        }
        val res = com.example.data.LyricsProviderRegistry.lookup("Song", "Artist", providers = listOf(primary, fallback))
        assertTrue(res.isSuccess)
        assertEquals("PRIMARY", res.getOrNull()?.source)
        assertFalse(fallbackCalled)
    }

    @Test
    fun lyricsProviderRegistry_fallsBackToSecondaryOnEmptyOrFailure() = kotlinx.coroutines.runBlocking {
        val emptyPrimary = object : com.example.data.LyricsProvider {
            override val providerName = "PRIMARY"
            override suspend fun lookup(title: String, artist: String, durationSec: Int, rawTitle: String, trackId: String?) =
                Result.success(LyricsResult(synced = null, plain = null, source = "PRIMARY"))
        }
        val failingPrimary = object : com.example.data.LyricsProvider {
            override val providerName = "FAILING"
            override suspend fun lookup(title: String, artist: String, durationSec: Int, rawTitle: String, trackId: String?): Result<LyricsResult> =
                Result.failure(RuntimeException("Network down"))
        }
        val plainFallback = object : com.example.data.LyricsProvider {
            override val providerName = "LYRICS.OVH"
            override suspend fun lookup(title: String, artist: String, durationSec: Int, rawTitle: String, trackId: String?) =
                Result.success(LyricsResult(synced = null, plain = "Real unsynced lyrics", source = "LYRICS.OVH"))
        }

        val r1 = com.example.data.LyricsProviderRegistry.lookup("Song", "Artist", providers = listOf(emptyPrimary, plainFallback))
        assertEquals("LYRICS.OVH", r1.getOrNull()?.source)
        assertEquals(null, r1.getOrNull()?.synced)
        assertEquals("Real unsynced lyrics", r1.getOrNull()?.plain)

        val r2 = com.example.data.LyricsProviderRegistry.lookup("Song", "Artist", providers = listOf(failingPrimary, plainFallback))
        assertEquals("LYRICS.OVH", r2.getOrNull()?.source)
        assertEquals("Real unsynced lyrics", r2.getOrNull()?.plain)
    }

    @Test
    fun lyricsProviderRegistry_returnsFailureWhenAllProvidersFail() = kotlinx.coroutines.runBlocking {
        val f1 = object : com.example.data.LyricsProvider {
            override val providerName = "F1"
            override suspend fun lookup(title: String, artist: String, durationSec: Int, rawTitle: String, trackId: String?): Result<LyricsResult> =
                Result.failure(IllegalStateException("timeout"))
        }
        val res = com.example.data.LyricsProviderRegistry.lookup("Song", "Artist", providers = listOf(f1))
        assertTrue(res.isFailure)
    }

    @Test
    fun playlistSuggestions_derivesTailoredQueries_andSelects7UniqueRelevantTracks() {
        val existing = listOf(
            YouTubeTrack("ex1", "Bad Bunny - Tití Me Preguntó", "Bad Bunny", "", "https://youtube.com/watch?v=ex1"),
            YouTubeTrack("ex2", "FEID - LUNA", "Feid", "", "https://youtube.com/watch?v=ex2")
        )
        val queries = SmartQueueEngine.buildPlaylistSuggestionQueries(
            playlistTitle = "Perreo Nocturno",
            localTracks = emptyList(),
            ytTracks = existing
        )
        assertTrue(queries.isNotEmpty())
        assertTrue("Expected query anchored to Bad Bunny or Feid, got $queries", queries.first().contains("Bad Bunny", ignoreCase = true))

        val candidates = listOf(
            YouTubeTrack("ex1", "Bad Bunny - Tití Me Preguntó", "Bad Bunny", "", "https://youtube.com/watch?v=ex1"),
            YouTubeTrack("dupByName", "FEID - LUNA (Official Video)", "Feid", "", "https://youtube.com/watch?v=dupByName"),
            YouTubeTrack("s1", "Bad Bunny - Monaco", "Bad Bunny", "", "https://youtube.com/watch?v=s1"),
            YouTubeTrack("s2", "Feid - Classy 101", "Feid", "", "https://youtube.com/watch?v=s2"),
            YouTubeTrack("s3", "Mora - La Inocente", "Mora", "", "https://youtube.com/watch?v=s3"),
            YouTubeTrack("s4", "Rauw Alejandro - Todo De Ti", "Rauw Alejandro", "", "https://youtube.com/watch?v=s4"),
            YouTubeTrack("s5", "Karol G - Provenza", "Karol G", "", "https://youtube.com/watch?v=s5"),
            YouTubeTrack("otherPop", "Mozart - Symphony 40", "Classical", "", "https://youtube.com/watch?v=otherPop")
        )
        val fallback = listOf(
            YouTubeTrack("f1", "Quevedo - Columbia", "Quevedo", "", "https://youtube.com/watch?v=f1"),
            YouTubeTrack("f2", "Myke Towers - Lala", "Myke Towers", "", "https://youtube.com/watch?v=f2"),
            YouTubeTrack("f3", "Ozuna - Caramelo", "Ozuna", "", "https://youtube.com/watch?v=f3")
        )
        val selected = SmartQueueEngine.selectPlaylistSuggestions(
            targetCount = 7,
            candidates = candidates,
            existingLocalTracks = emptyList(),
            existingYtTracks = existing,
            fallbackPool = fallback
        )
        assertEquals(7, selected.size)
        assertFalse(selected.any { it.videoId == "ex1" || it.videoId == "ex2" || it.videoId == "dupByName" })
        // Artist matches from the playlist rank at the very top
        assertTrue(selected.take(2).map { it.videoId }.containsAll(listOf("s1", "s2")))
    }
}

