package com.example

import com.example.data.ReplayPlay
import com.example.data.YouTubeTrack
import com.example.vibemint.AmbientPreset
import com.example.vibemint.VibeMintAnnualReport
import com.example.vibemint.VibeMintChapter
import com.example.vibemint.VibeMintDsp
import com.example.vibemint.VibeMintEngine
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class VibeMint3Test {

    private val testJson = Json { ignoreUnknownKeys = true }

    @Test
    fun elevenChaptersSumToExactlyTwentyMinutesWithContinuousTimeWindows() {
        val chapters = VibeMintChapter.entries
        assertEquals(11, chapters.size)
        assertEquals(VibeMintChapter.INTRODUCTION, chapters.first())
        assertEquals(VibeMintChapter.THE_FINAL_RECAP, chapters.last())
        assertEquals(0, chapters.first().startSec)
        assertEquals(1200, chapters.last().endSec)
        assertEquals(1200, VibeMintChapter.TOTAL_DURATION_SEC)
        assertEquals(1200, chapters.sumOf { it.durationSec })

        // Verify contiguous non-overlapping boundaries across all 11 chapters
        for (i in 1 until chapters.size) {
            assertEquals(chapters[i - 1].endSec, chapters[i].startSec)
        }
        assertEquals(VibeMintChapter.INTRODUCTION, VibeMintChapter.forSecond(0f))
        assertEquals(VibeMintChapter.YOUR_YEAR_IN_MUSIC, VibeMintChapter.forSecond(60f))
        assertEquals(VibeMintChapter.ADVANCED_MUSIC_STATISTICS, VibeMintChapter.forSecond(810f))
        assertEquals(VibeMintChapter.THE_FINAL_RECAP, VibeMintChapter.forSecond(1199f))
    }

    @Test
    fun sparseOrEmptyHistoryNeverFabricatesStatsAndPreservesTwentyMinuteNarrative() {
        val emptyReport = VibeMintEngine.buildAnnualRecap(
            replayPlays = emptyList(),
            likedVideos = emptyList(),
            favoriteGenres = listOf("Electrónica"),
            targetYear = 2026
        )

        assertEquals(0, emptyReport.totalPlays)
        assertEquals(0, emptyReport.uniqueSongs)
        assertTrue(emptyReport.topArtists.isEmpty())
        assertTrue(emptyReport.topSongs.isEmpty())
        assertTrue(emptyReport.topAlbums.isEmpty())
        assertFalse(emptyReport.dataAvailability.hasYearPlays)
        assertEquals(0, emptyReport.dataAvailability.recordedMonthsCount)
        assertTrue(emptyReport.dataIntegrityNotice.contains("no hay reproducciones", ignoreCase = true))

        VibeMintChapter.entries.forEach { chapter ->
            val cues = VibeMintEngine.buildChapterScript(chapter, emptyReport)
            assertTrue("Chapter $chapter must remain populated over 20:00", cues.isNotEmpty())
        }
    }

    @Test
    fun fullAnnualRecapBuildsRealRankingsDiscoveriesAlbumsAndJsonExport() {
        val janCal = Calendar.getInstance().apply { clear(); set(2026, Calendar.JANUARY, 12, 21, 30) }
        val augCal = Calendar.getInstance().apply { clear(); set(2026, Calendar.AUGUST, 18, 14, 15) }
        val priorCal = Calendar.getInstance().apply { clear(); set(2025, Calendar.OCTOBER, 5, 19, 0) }

        val t1 = YouTubeTrack("v1", "Artist A - Anthem One (Official Audio)", "Artist A", null, "https://youtube.com/watch?v=v1")
        val t2 = YouTubeTrack("v2", "Artist B - Neon Drift", "Artist B", null, "https://youtube.com/watch?v=v2")

        val plays = listOf(
            ReplayPlay(
                track = t1,
                count = 14,
                lastAt = augCal.timeInMillis,
                genreId = "electronica",
                year = 2026,
                albumName = "Pulse Album",
                firstAt = janCal.timeInMillis,
                playTimestamps = listOf(janCal.timeInMillis, augCal.timeInMillis),
                totalListeningSec = 2800L,
                completedCount = 12
            ),
            ReplayPlay(
                track = t2,
                count = 6,
                lastAt = augCal.timeInMillis,
                genreId = "pop",
                year = 2026,
                firstAt = augCal.timeInMillis,
                playTimestamps = listOf(augCal.timeInMillis),
                totalListeningSec = 1100L,
                completedCount = 5
            ),
            ReplayPlay(
                track = t2,
                count = 3,
                lastAt = priorCal.timeInMillis,
                genreId = "pop",
                year = 2025
            )
        )

        val report = VibeMintEngine.buildAnnualRecap(
            replayPlays = plays,
            likedVideos = listOf(t1),
            favoriteGenres = listOf("Electrónica", "Pop"),
            favoriteArtists = listOf("Artist A"),
            targetYear = 2026,
            nowMs = augCal.timeInMillis
        )

        assertEquals(20, report.totalPlays)
        assertEquals(2, report.uniqueSongs)
        assertEquals(17, report.completedPlays)
        assertTrue(report.usesMeasuredSeconds)
        assertEquals("Artist A", report.topArtists.first().name)
        assertEquals("Anthem One", report.topSongs.first().title)
        assertTrue(report.topSongs.first().isFavorite)
        assertEquals(1, report.favoriteMatchedSongs.size)
        assertEquals("Pulse Album", report.topAlbums.first().title)
        assertTrue(report.discoveredArtists.any { it.name == "Artist A" })
        assertTrue(report.dataAvailability.hasPriorYearBaseline)
        assertTrue(report.discoveredGenres.any { it.contains("Electr", ignoreCase = true) })
        assertTrue(report.dataAvailability.unrecordedMonthsLabel.contains("Feb"))
        assertEquals(4, report.comparativeMetrics.size)
        assertEquals(6, report.radarProfile.size)

        // Verify JSON & readable text export
        val jsonStr = VibeMintEngine.exportReportJson(report)
        val decoded = testJson.decodeFromString<VibeMintAnnualReport>(jsonStr)
        assertEquals(report.id, decoded.id)
        assertEquals(report.totalPlays, decoded.totalPlays)

        val readable = VibeMintEngine.formatReadableAnnualReport(report)
        assertTrue(readable.contains("TU AÑO EN MÚSICA (2026)"))
        assertTrue(readable.contains("Artist A"))

        // Verify DSP spectrum continuity
        val spectrum = VibeMintDsp.computeSpectrumSnapshot(AmbientPreset.GRAND_FINALE, 4.2, 0.8f, 0.6f)
        assertEquals(24, spectrum.size)
        assertTrue(spectrum.all { it in 0.05f..1f })
    }
}
