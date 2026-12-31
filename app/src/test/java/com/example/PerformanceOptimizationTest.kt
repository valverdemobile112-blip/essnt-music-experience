package com.example

import com.example.data.CandidateTrack
import com.example.data.Catalog
import com.example.data.LyricsApi
import com.example.data.MusicMetadataApi
import com.example.data.ReplayPlay
import com.example.data.ReplayStats
import com.example.data.YouTubeApi
import com.example.data.YouTubeTrack
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class PerformanceOptimizationTest {

    @Test
    fun benchmarkCoreHotPathsAndVerifyCorrectness() {
        val sampleCandidates = (1..120).map { i ->
            CandidateTrack(
                track = YouTubeTrack(
                    videoId = "vid_$i",
                    title = if (i % 5 == 0) "Artista $i - Canción Épica Remix (Official Audio)" else "Artista $i - Canción Épica $i (Official Video) | Álbum",
                    channelTitle = if (i % 3 == 0) "Artista $i - Topic" else "Artista${i}VEVO",
                    thumbnailUrl = "https://i.ytimg.com/vi/vid_$i/hqdefault.jpg",
                    url = "https://www.youtube.com/watch?v=vid_$i"
                ),
                durationSec = 180 + (i % 60),
                isLive = false
            )
        }

        // Warmup JVM JIT
        repeat(15) {
            YouTubeApi.rankAndDeduplicate(sampleCandidates, "Canción Épica Official", 35)
            YouTubeApi.buildProgressiveQueries("Bad Bunny - Mónaco feat. Quevedo (Official Audio)")
            MusicMetadataApi.cleanTrackQuery("Shakira - BZRP Music Sessions #53 (Video Oficial)", "Bizarrap - Topic")
            LyricsApi.parseLrc("[00:12.34]Hola mundo\n[00:15.50]Segunda línea de canción\n[00:22.10]Tercera línea")
        }

        val t0 = System.nanoTime()
        repeat(250) {
            val ranked = YouTubeApi.rankAndDeduplicate(sampleCandidates, "Canción Épica", 35)
            assertTrue(ranked.isNotEmpty())
            YouTubeApi.buildProgressiveQueries("Feid & Karol G - Verano Rosa (Official Audio)")
        }
        val ytMs = (System.nanoTime() - t0) / 1_000_000.0

        val t1 = System.nanoTime()
        repeat(1500) {
            val (artist, title) = MusicMetadataApi.cleanTrackQuery("Quevedo - Columbia (Video Oficial) | 2026", "QuevedoVEVO")
            assertTrue(artist.isNotBlank() && title.isNotBlank())
        }
        val metaMs = (System.nanoTime() - t1) / 1_000_000.0

        val sampleLrc = (1..45).joinToString("\n") { idx ->
            val sec = idx * 3
            val m = sec / 60
            val s = sec % 60
            String.format("[%02d:%02d.50]Línea musical número %d con melodía", m, s, idx)
        }
        val t2 = System.nanoTime()
        repeat(400) {
            val lines = LyricsApi.parseLrc(sampleLrc)
            assertTrue(lines.size == 45)
        }
        val lrcMs = (System.nanoTime() - t2) / 1_000_000.0

        val cal = Calendar.getInstance().apply { clear(); set(2026, Calendar.MAY, 10) }
        val plays = (1..250).map { idx ->
            ReplayPlay(
                track = YouTubeTrack("v$idx", "Artista ${idx % 25} - Tema $idx", "Artista ${idx % 25}", null, "https://www.youtube.com/watch?v=v$idx"),
                count = (idx % 14) + 1,
                lastAt = cal.timeInMillis + idx * 3_600_000L,
                genreId = if (idx % 2 == 0) "pop" else "urbano",
                year = 2026,
                albumName = "Álbum ${idx % 12}",
                totalListeningSec = 190L * ((idx % 14) + 1)
            )
        }
        val t3 = System.nanoTime()
        repeat(150) {
            val summary = ReplayStats.summarize(plays, 2026)
            assertTrue(summary.total > 0)
        }
        val replayMs = (System.nanoTime() - t3) / 1_000_000.0

        val t4 = System.nanoTime()
        repeat(1000) {
            Catalog.search("pop", emptyList(), emptyList())
        }
        val catalogMs = (System.nanoTime() - t4) / 1_000_000.0

        println("PERF_BENCH:: ytMs=$ytMs metaMs=$metaMs lrcMs=$lrcMs replayMs=$replayMs catalogMs=$catalogMs")
    }
}
