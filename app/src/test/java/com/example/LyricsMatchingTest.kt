package com.example

import com.example.data.LyricsApi
import com.example.data.YouTubeApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsMatchingTest {

    private val sampleSynced =
        "[00:01.00] Linea 1\n[00:04.00] Linea 2\n[00:08.00] Linea 3\n[00:12.00] Linea 4\n" +
            "[00:16.00] Linea 5\n[00:20.00] Linea 6\n[00:24.00] Linea 7\n[00:28.00] Linea 8"

    private fun score(
        recTitle: String,
        recArtist: String,
        recDurSec: Int,
        targetTitle: String,
        targetArtist: String,
        targetDurSec: Int,
        recAlbum: String = "",
        instrumental: Boolean = false
    ): Int = LyricsApi.scoreCandidateFields(
        recTitleRaw = recTitle,
        recArtistRaw = recArtist,
        recAlbumRaw = recAlbum,
        recDurSec = recDurSec,
        instrumental = instrumental,
        rawSynced = sampleSynced,
        rawPlain = null,
        targetTitle = targetTitle,
        targetArtist = targetArtist,
        durationSec = targetDurSec
    )

    @Test
    fun cleanForLyrics_preservesWordWithInSongTitle() {
        assertEquals("Stay With Me", LyricsApi.cleanForLyrics("Stay With Me (Official Video)"))
        assertEquals("Dance With Me", LyricsApi.cleanForLyrics("Dance With Me [Letra]"))
        assertEquals("In Love With You", LyricsApi.cleanForLyrics("In Love With You (feat. Somebody)"))
    }

    @Test
    fun scoreCandidate_acceptsAccentNormalizedExactMatch() {
        val s = score(
            recTitle = "Titi Me Pregunto",
            recArtist = "Bad Bunny",
            recDurSec = 243,
            targetTitle = "Tití Me Preguntó",
            targetArtist = "Bad Bunny",
            targetDurSec = 244
        )
        assertTrue("Expected verified match score >= 120, got $s", s >= 120)
    }

    @Test
    fun scoreCandidate_rejectsWrongArtistEvenWithSyncedLyrics() {
        val s = score(
            recTitle = "Stay With Me",
            recArtist = "Completely Different Singer",
            recDurSec = 172,
            targetTitle = "Stay With Me",
            targetArtist = "Sam Smith",
            targetDurSec = 172
        )
        assertTrue("Expected wrong artist to be rejected (< 0), got $s", s < 0)
    }

    @Test
    fun scoreCandidate_rejectsWrongTitleEvenWithSyncedLyrics() {
        val s = score(
            recTitle = "Another Love",
            recArtist = "Bad Bunny",
            recDurSec = 240,
            targetTitle = "Tití Me Preguntó",
            targetArtist = "Bad Bunny",
            targetDurSec = 240
        )
        assertTrue("Expected wrong title to be rejected (< 0), got $s", s < 0)
    }

    @Test
    fun scoreCandidate_rejectsPartialSingleWordCollision() {
        val s = score(
            recTitle = "Stay",
            recArtist = "Sam Smith",
            recDurSec = 172,
            targetTitle = "Stay With Me",
            targetArtist = "Sam Smith",
            targetDurSec = 172
        )
        assertTrue("Expected partial title collision to be rejected (< 0), got $s", s < 0)
    }

    @Test
    fun scoreCandidate_rejectsKaraokeAndHugeDurationMismatch() {
        val karaoke = score(
            recTitle = "Blinding Lights (Karaoke Version)",
            recArtist = "The Weeknd",
            recDurSec = 200,
            targetTitle = "Blinding Lights",
            targetArtist = "The Weeknd",
            targetDurSec = 200
        )
        assertTrue("Expected karaoke version to be rejected, got $karaoke", karaoke < 0)

        val wrongDuration = score(
            recTitle = "Blinding Lights",
            recArtist = "The Weeknd",
            recDurSec = 310,
            targetTitle = "Blinding Lights",
            targetArtist = "The Weeknd",
            targetDurSec = 200
        )
        assertTrue("Expected huge duration mismatch to be rejected, got $wrongDuration", wrongDuration < 0)
    }

    @Test
    fun scoreCandidate_rejectsInstrumentalEntries() {
        val inst = score(
            recTitle = "Blinding Lights",
            recArtist = "The Weeknd",
            recDurSec = 200,
            targetTitle = "Blinding Lights",
            targetArtist = "The Weeknd",
            targetDurSec = 200,
            instrumental = true
        )
        assertTrue("Expected instrumental entry to be rejected, got $inst", inst < 0)
    }

    @Test
    fun extractArtistAndTitle_handlesStandardAndSwappedYouTubeTitles() {
        val (a1, t1) = YouTubeApi.extractArtistAndTitle("Bad Bunny - Monaco (Video Oficial)", "Bad Bunny")
        assertEquals("Bad Bunny", a1)
        assertEquals("Monaco", t1)

        val (a2, t2) = YouTubeApi.extractArtistAndTitle("Monaco - Bad Bunny (Official Audio)", "Bad Bunny Official")
        assertEquals("Bad Bunny", a2)
        assertEquals("Monaco", t2)

        val (a3, t3) = YouTubeApi.extractArtistAndTitle("Stay With Me (Official Video)", "SamSmithVEVO")
        assertEquals("SamSmith", a3)
        assertEquals("Stay With Me", t3)
    }
}
