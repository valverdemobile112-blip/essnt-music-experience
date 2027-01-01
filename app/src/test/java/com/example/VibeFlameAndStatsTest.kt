package com.example

import com.example.data.ReplayPlay
import com.example.data.ReplayStats
import com.example.data.YouTubeTrack
import com.example.vibeflame.DayStatus
import com.example.vibeflame.VibeFlameEngine
import com.example.vibeflame.VibeFlameLevel
import com.example.vibeflame.VibeFlameState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VibeFlameAndStatsTest {

    @Test
    fun allTwelveFlameLevelsHaveExactNamesAndIntervals() {
        val expected = listOf(
            Triple(1, "CHISPA", 1 to 3),
            Triple(2, "BRASA", 4 to 6),
            Triple(3, "LLAMA", 7 to 13),
            Triple(4, "FOGATA", 14 to 20),
            Triple(5, "INCENDIO", 21 to 29),
            Triple(6, "INFERNO", 30 to 44),
            Triple(7, "FUEGO ETERNO", 45 to 59),
            Triple(8, "SOLAR", 60 to 89),
            Triple(9, "FÉNIX", 90 to 119),
            Triple(10, "CÓSMICA", 120 to 179),
            Triple(11, "SUPREMA", 180 to 249),
            Triple(12, "LEGENDARIA", 250 to null)
        )
        assertEquals(12, VibeFlameLevel.entries.size)
        expected.forEachIndexed { idx, (num, name, range) ->
            val lvl = VibeFlameLevel.entries[idx]
            assertEquals(num, lvl.number)
            assertEquals(name, lvl.displayName)
            assertEquals(range.first, lvl.minDays)
            assertEquals(range.second, lvl.maxDays)
            assertEquals(lvl, VibeFlameLevel.forDays(range.first))
            range.second?.let { assertEquals(lvl, VibeFlameLevel.forDays(it)) }
        }
        assertEquals(VibeFlameLevel.LEGENDARIA, VibeFlameLevel.forDays(999))
    }

    @Test
    fun firstEntryInitializesDayOne() {
        val state = VibeFlameEngine.ensureSyncedForDate(VibeFlameState(), "2027-01-01")
        assertTrue(state.initializedFirstDay)
        assertEquals(1, state.currentStreak)
        assertEquals(1, state.bestStreak)
        assertEquals(DayStatus.COMPLETED, state.dayStatuses["2027-01-01"])
        assertEquals(5, state.recoveriesAvailable)
    }

    @Test
    fun dailyRuleRequiresStrictlyMoreThanFiveMinutes() {
        var s = VibeFlameEngine.ensureSyncedForDate(VibeFlameState(), "2027-01-01")
        // Next day: sync rollover
        s = VibeFlameEngine.ensureSyncedForDate(s, "2027-01-02")
        assertEquals(1, s.currentStreak)
        assertEquals(DayStatus.PENDING, s.dayStatuses["2027-01-02"])

        // Exactly 300s (5:00) is NOT > 5 min yet
        repeat(60) { s = VibeFlameEngine.recordEffectiveSeconds(s, 5L, "2027-01-02") }
        assertEquals(300L, s.secondsFor("2027-01-02"))
        assertEquals(1, s.currentStreak)
        assertEquals(DayStatus.PENDING, s.dayStatuses["2027-01-02"])

        // 1 more second (301s) crosses > 5 min and completes day 2!
        s = VibeFlameEngine.recordEffectiveSeconds(s, 1L, "2027-01-02")
        assertEquals(2, s.currentStreak)
        assertEquals(2, s.bestStreak)
        assertEquals(DayStatus.COMPLETED, s.dayStatuses["2027-01-02"])

        // Additional playback on same day must NOT double-increment streak
        repeat(10) { s = VibeFlameEngine.recordEffectiveSeconds(s, 5L, "2027-01-02") }
        assertEquals(2, s.currentStreak)
    }

    @Test
    fun recoveryRestoresLostStreakOnceAndRespectsCap() {
        var s = VibeFlameEngine.ensureSyncedForDate(VibeFlameState(), "2027-01-01")
        // Complete days 2, 3, 4 -> reach BRASA (4 days)
        for (day in listOf("2027-01-02", "2027-01-03", "2027-01-04")) {
            repeat(61) { s = VibeFlameEngine.recordEffectiveSeconds(s, 5L, day) }
        }
        assertEquals(4, s.currentStreak)
        assertEquals(VibeFlameLevel.BRASA, s.currentLevel)

        // Skip Jan 5, arrive Jan 6 -> streak broken & recoverable
        s = VibeFlameEngine.ensureSyncedForDate(s, "2027-01-06")
        assertEquals(0, s.currentStreak)
        assertTrue(s.canRecoverStreak)
        assertEquals(DayStatus.MISSED, s.dayStatuses["2027-01-05"])

        // Recover streak
        val beforeAvail = s.recoveriesAvailable
        s = VibeFlameEngine.recoverStreak(s, "2027-01-06")
        assertEquals(4, s.currentStreak)
        assertEquals(beforeAvail - 1, s.recoveriesAvailable)
        assertEquals(1, s.recoveriesUsed)
        assertEquals(DayStatus.RECOVERED, s.dayStatuses["2027-01-05"])
        assertFalse(s.canRecoverStreak)

        // Trying to recover again does nothing (no duplication)
        val afterSecondAttempt = VibeFlameEngine.recoverStreak(s, "2027-01-06")
        assertEquals(s.recoveriesAvailable, afterSecondAttempt.recoveriesAvailable)
        assertEquals(s.recoveriesUsed, afterSecondAttempt.recoveriesUsed)
    }

    @Test
    fun smartGenreClassifierSeparatesReggaetonPopAndTrapHipHop() {
        assertEquals("Reggaetón", ReplayStats.classifyGenre("Bad Bunny", "Tití Me Preguntó"))
        assertEquals("Reggaetón", ReplayStats.classifyGenre("Feid", "Luna"))
        assertEquals("Reggaetón", ReplayStats.classifyGenre("Karol G", "Provenza"))
        assertEquals("Pop", ReplayStats.classifyGenre("Taylor Swift", "Cruel Summer"))
        assertEquals("Pop", ReplayStats.classifyGenre("Dua Lipa", "Levitating"))
        assertEquals("Trap", ReplayStats.classifyGenre("Duki", "Goteo"))
        assertEquals("Trap", ReplayStats.classifyGenre("Travis Scott", "FE!N"))
        assertEquals("Trap", ReplayStats.classifyGenre("Eladio Carrión", "Coco Chanel"))
        assertEquals("Hip-Hop", ReplayStats.classifyGenre("Kendrick Lamar", "HUMBLE."))
        assertEquals("Hip-Hop", ReplayStats.classifyGenre("Canserbero", "Es Épico"))
        assertEquals("Hip-Hop", ReplayStats.classifyGenre("Eminem", "Lose Yourself"))
    }

    @Test
    fun summarizeUsesExactTrackedMinutesWithoutFakeFallbackAndRanksBySeconds() {
        val longTrack = YouTubeTrack(videoId = "v1", title = "Duki - Goteo", channelTitle = "Duki", thumbnailUrl = null, url = "https://youtube.com/watch?v=v1")
        val shortSpammedTrack = YouTubeTrack(videoId = "v2", title = "Bad Bunny - Dakiti", channelTitle = "Bad Bunny", thumbnailUrl = null, url = "https://youtube.com/watch?v=v2")

        val plays = listOf(
            // Played 1 time for 600s (10 min exact)
            ReplayPlay(track = longTrack, count = 1, lastAt = System.currentTimeMillis(), year = 2027, totalListeningSec = 600L, albumName = "Desde el Fin del Mundo"),
            // Played 5 times for only 120s (2 min exact)
            ReplayPlay(track = shortSpammedTrack, count = 5, lastAt = System.currentTimeMillis(), year = 2027, totalListeningSec = 120L, albumName = "Dakiti") // duplicates song title -> filtered out!
        )
        val summary = ReplayStats.summarize(plays, 2027)
        // Exact total = (600 + 120) / 60 = 12 min (NO fake 3.3f * 6 = 19 min!)
        assertEquals(12, summary.trackedMinutes)
        assertEquals(12, summary.estimatedMinutes)
        assertTrue(summary.usesTrackedDuration)

        // Ranked by listeningSeconds -> v1 (600s) MUST beat v2 (120s) despite fewer plays!
        assertEquals("Goteo", summary.songs.first().name)
        assertEquals("Duki", summary.artists.first().name)

        // Only official album kept; "Dakiti" duplicates song title so excluded!
        assertEquals(1, summary.albums.size)
        assertEquals("Desde el Fin del Mundo", summary.albums.first().name)
    }

    @Test
    fun zeroTrackedSecondsNeverFabricatesSimulatedMinutes() {
        val t = YouTubeTrack(videoId = "vx", title = "Artist - Song", channelTitle = "Artist", thumbnailUrl = null, url = "https://youtube.com/watch?v=vx")
        val summary = ReplayStats.summarize(
            listOf(ReplayPlay(track = t, count = 10, lastAt = System.currentTimeMillis(), year = 2027, totalListeningSec = 0L)),
            2027
        )
        assertEquals(0, summary.trackedMinutes)
        assertEquals(0, summary.estimatedMinutes)
    }

    @Test
    fun officialAlbumFilterRejectsSinglesAndSongDuplicates() {
        assertFalse(ReplayStats.isValidOfficialAlbum("Single", "Mi Canción"))
        assertFalse(ReplayStats.isValidOfficialAlbum("Mi Canción - Single", "Mi Canción"))
        assertFalse(ReplayStats.isValidOfficialAlbum("Mi Canción", "Mi Canción"))
        assertTrue(ReplayStats.isValidOfficialAlbum("Un Verano Sin Ti", "Tití Me Preguntó"))
    }
}
