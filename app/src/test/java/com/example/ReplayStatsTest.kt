package com.example

import com.example.data.*
import java.util.Calendar
import org.junit.Assert.*
import org.junit.Test

class ReplayStatsTest {
    private fun track(id: String, title: String = "Artista $id - Canción $id") =
        YouTubeTrack(id, title, "Artista $id", null, "https://www.youtube.com/watch?v=$id")
    private fun at(year: Int) = Calendar.getInstance().apply { clear(); set(year, Calendar.JUNE, 1) }.timeInMillis

    @Test fun privateOrDisabledHistoryDoesNotRecordReplay() {
        val current = listOf(ReplayPlay(track("a"), 3, at(2026), year = 2026))
        assertEquals(current, ReplayStats.record(current, track("b"), at(2026), null, false))
    }
    @Test fun repeatedStartsIncrementButNewYearStartsFresh() {
        var plays = ReplayStats.record(emptyList(), track("a"), at(2026), "pop", true)
        plays = ReplayStats.record(plays, track("a"), at(2026), null, true)
        plays = ReplayStats.record(plays, track("a"), at(2027), null, true)
        assertEquals(2, ReplayStats.summarize(plays, 2026).total)
        assertEquals(1, ReplayStats.summarize(plays, 2027).total)
        assertEquals("pop", plays.first { it.year == 2026 }.genreId)
    }
    @Test fun topFiveSongsAndArtistsAreRankedByPlayCount() {
        val plays = (1..7).map { ReplayPlay(track("$it"), it, at(2026), year = 2026) }
        val ranks = ReplayStats.summarize(plays, 2026)
        assertEquals(listOf(7, 6, 5, 4, 3), ranks.songs.map { it.count })
        assertEquals(listOf(7, 6, 5, 4, 3), ranks.artists.map { it.count })
        assertEquals(28, ranks.total)
    }
    @Test fun unknownAlbumsAndGenresAreNotInvented() {
        val plays = listOf(
            ReplayPlay(track("a"), 3, at(2026), "pop", 2026, "Álbum real"),
            ReplayPlay(track("b"), 2, at(2026), "pop", 2026, "Álbum real"),
            ReplayPlay(track("c"), 8, at(2026), year = 2026)
        )
        val ranks = ReplayStats.summarize(plays, 2026)
        assertEquals(5, ranks.albums.single().count)
        assertEquals("Álbum real", ranks.albums.single().name)
        assertEquals(5, ranks.genres.single().count)
        assertEquals("Pop", ranks.genres.single().name)
    }
    @Test fun previousSavedEntriesUseTheirTimestampYear() {
        val plays = listOf(ReplayPlay(track("a"), 4, at(2025)), ReplayPlay(track("b"), 2, at(2026)))
        assertEquals(2, ReplayStats.summarize(plays, 2026).total)
    }
}
