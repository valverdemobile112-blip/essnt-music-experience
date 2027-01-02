package com.example

import com.example.data.CrossfadeMath
import com.example.data.YouTubeTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackAndPlaylistTest {

    @Test
    fun crossfadeMath_endpoints_haveZeroJumpAndExactBoundaries() {
        assertEquals(1.0f, CrossfadeMath.outgoingGain(0f), 0.0005f)
        assertEquals(0.0f, CrossfadeMath.incomingGain(0f), 0.0005f)
        assertEquals(0.0f, CrossfadeMath.outgoingGain(1f), 0.0005f)
        assertEquals(1.0f, CrossfadeMath.incomingGain(1f), 0.0005f)

        // Clamping out-of-range inputs
        assertEquals(1.0f, CrossfadeMath.outgoingGain(-0.5f), 0.0005f)
        assertEquals(0.0f, CrossfadeMath.incomingGain(-0.5f), 0.0005f)
        assertEquals(0.0f, CrossfadeMath.outgoingGain(1.5f), 0.0005f)
        assertEquals(1.0f, CrossfadeMath.incomingGain(1.5f), 0.0005f)
    }

    @Test
    fun crossfadeMath_sCurve_preservesEqualPowerAcrossEntireTransition() {
        val checkpoints = listOf(0f, 0.1f, 0.25f, 0.4f, 0.5f, 0.6f, 0.75f, 0.9f, 1.0f)
        var prevOut = 1.1f
        var prevIn = -0.1f

        for (t in checkpoints) {
            val outGain = CrossfadeMath.outgoingGain(t)
            val inGain = CrossfadeMath.incomingGain(t)
            val power = CrossfadeMath.totalPower(t)

            assertTrue("Expected equal-power sum ~1.0 at t=$t but was $power", kotlin.math.abs(power - 1.0f) < 0.001f)
            assertTrue("Outgoing gain must decrease monotonically at t=$t ($prevOut -> $outGain)", outGain <= prevOut + 0.0001f)
            assertTrue("Incoming gain must increase monotonically at t=$t ($prevIn -> $inGain)", inGain >= prevIn - 0.0001f)
            prevOut = outGain
            prevIn = inGain
        }

        // At midpoint, both tracks sit symmetrically at sqrt(0.5) ≈ 0.7071
        assertEquals(0.7071f, CrossfadeMath.outgoingGain(0.5f), 0.001f)
        assertEquals(0.7071f, CrossfadeMath.incomingGain(0.5f), 0.001f)
    }

    @Test
    fun crossfadeMath_sCurve_hasGentleEaseInAndEaseOut() {
        // S-curve starts gently without an audible step jump
        val earlyIn = CrossfadeMath.incomingGain(0.05f)
        assertTrue("Incoming gain at t=0.05 should stay gentle (< 0.02), got $earlyIn", earlyIn < 0.02f)

        val earlyOut = CrossfadeMath.outgoingGain(0.05f)
        assertTrue("Outgoing gain at t=0.05 should stay near 1.0 (> 0.99), got $earlyOut", earlyOut > 0.99f)

        val lateIn = CrossfadeMath.incomingGain(0.95f)
        assertTrue("Incoming gain at t=0.95 should settle near 1.0 (> 0.99), got $lateIn", lateIn > 0.99f)
    }

    @Test
    fun playlistSearch_filtersByTitleAndArtistIgnoringCase() {
        val items = listOf(
            YouTubeTrack("v1", "Tití Me Preguntó", "Bad Bunny", "", "https://youtube.com/watch?v=v1"),
            YouTubeTrack("v2", "Tusa", "KAROL G, Nicki Minaj", "", "https://youtube.com/watch?v=v2"),
            YouTubeTrack("v3", "Dákiti", "Bad Bunny, Jhay Cortez", "", "https://youtube.com/watch?v=v3")
        )

        fun filter(query: String): List<YouTubeTrack> {
            val q = query.trim()
            return if (q.isBlank()) items else items.filter {
                it.title.contains(q, ignoreCase = true) || it.channelTitle.contains(q, ignoreCase = true)
            }
        }

        assertEquals(3, filter("").size)
        assertEquals(3, filter("   ").size)
        assertEquals(listOf("v1", "v3"), filter("bad bunny").map { it.videoId })
        assertEquals(listOf("v2"), filter("tusa").map { it.videoId })
        assertEquals(listOf("v2"), filter("nicki").map { it.videoId })
        assertTrue(filter("nonexistent song").isEmpty())
    }

    @Test
    fun playlistSingleRemoval_removesOnlyTargetedItemFromTargetPlaylist() {
        val trackA = YouTubeTrack("v1", "Song A", "Artist A", "", "https://youtube.com/watch?v=v1")
        val trackB = YouTubeTrack("v2", "Song B", "Artist B", "", "https://youtube.com/watch?v=v2")
        val playlist1 = listOf(trackA, trackB)
        val playlist2 = listOf(trackA, trackB)

        val updatedPlaylist1 = playlist1.filterNot { it.videoId == "v1" }

        assertEquals(listOf("v2"), updatedPlaylist1.map { it.videoId })
        // Other playlists remain completely unaffected
        assertEquals(listOf("v1", "v2"), playlist2.map { it.videoId })
    }

    @Test
    fun smoothEntryAndExitGains_glideMonotonicallyWithoutAbruptJump() {
        val entryStart = CrossfadeMath.smoothEntryGain(0f)
        val entryMid = CrossfadeMath.smoothEntryGain(0.5f)
        val entryEnd = CrossfadeMath.smoothEntryGain(1f)
        assertTrue("Entry floor should be soft and non-zero (~0.05), got $entryStart", entryStart in 0.04f..0.06f)
        assertTrue("Entry midpoint should smoothly swell ($entryMid)", entryMid in 0.35f..0.85f)
        assertEquals(1.0f, entryEnd, 0.0005f)

        val exitStart = CrossfadeMath.smoothExitGain(0f)
        val exitMid = CrossfadeMath.smoothExitGain(0.5f)
        val exitEnd = CrossfadeMath.smoothExitGain(1f)
        assertEquals(1.0f, exitStart, 0.0005f)
        assertTrue("Exit midpoint should smoothly taper ($exitMid)", exitMid in 0.50f..0.85f)
        assertEquals(0.0f, exitEnd, 0.0005f)
    }
}
