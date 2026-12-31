package com.example

import com.example.data.CandidateTrack
import com.example.data.MusicContentFilter
import com.example.data.YouTubeApi
import com.example.data.YouTubeTrack
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicContentFilterTest {

    private fun yt(id: String, title: String, channel: String) = YouTubeTrack(
        videoId = id,
        title = title,
        channelTitle = channel,
        thumbnailUrl = "https://i.ytimg.com/vi/$id/hqdefault.jpg",
        url = "https://www.youtube.com/watch?v=$id"
    )

    @Test
    fun allowsLegitimateMusicFormatsAndCatalogTracks() {
        val legitimate = listOf(
            yt("m1", "Bad Bunny - MONACO (Official Video)", "Bad Bunny"),
            yt("m2", "Instant Crush", "Daft Punk - Topic"),
            yt("m3", "Columbia (Audio Oficial)", "QuevedoVEVO"),
            yt("m4", "Tame Impala - Let It Happen (Remix)", "Electro Mixes"),
            yt("m5", "Soda Stereo - De Música Ligera (En Vivo)", "Soda Stereo"),
            yt("m6", "Coldplay - Yellow (Acoustic Cover)", "Indie Acoustic Music"),
            yt("m7", "Midnight Piano Instrumental Beats", "LoFi Records"),
            yt("m8", "Quevedo - Punto G (Letra / Lyrics)", "LatinaHits")
        )
        for (track in legitimate) {
            val decision = MusicContentFilter.classify(track, durationSec = 215)
            assertTrue("Expected music to be allowed: ${track.title} -> ${decision.reason}", decision.allowed)
        }
        for (track in YouTubeApi.DEFAULT_LICENSED_TRACKS) {
            assertTrue("Default licensed track should pass: ${track.title}", MusicContentFilter.isMusicTrack(track, trustedMusicCatalog = true))
        }
    }

    @Test
    fun rejectsNonMusicChallengesReactionsVlogsHumorAndBackgroundAudio() {
        val excluded = listOf(
            yt("x1", "RETO 24 HORAS escuchando solo una canción CHALLENGE", "ElRubiusTV"),
            yt("x2", "BROMA PESADA con altavoz en el metro PRANK", "HumorDiario"),
            yt("x3", "PROFESOR DE CANTO REACCIONA a Bizarrap y Shakira", "VocalReact"),
            yt("x4", "Mi VLOG en Tokyo · GRWM y rutina de mañana", "LifestyleVlog"),
            yt("x5", "Vlog de viaje por Italia (música de fondo relajante)", "Viajero"),
            yt("x6", "Unboxing micrófono profesional + review completa", "TechReviews"),
            yt("x7", "Podcast #42 charla y entrevista sobre cine", "MesaRedonda"),
            yt("x8", "Gameplay GTA VI trailer análisis completo", "GamerZone"),
            yt("x9", "Top momentos divertidos meme compilation #shorts", "MemeHub"),
            yt("x10", "[Deleted video]", "Unknown")
        )
        for (track in excluded) {
            val decision = MusicContentFilter.classify(track, durationSec = 600, categoryId = "10")
            assertFalse("Expected non-music to be strictly rejected: ${track.title}", decision.allowed)
        }
    }

    @Test
    fun rejectsAmbiguousUnverifiedContentWithoutMusicSignals() {
        val ambiguous = listOf(
            yt("u1", "Domingo en la playa con mis amigos", "CarlosTV"),
            yt("u2", "Caminando por el centro de noche", "CiudadHD"),
            yt("u3", "Resumen del fin de semana", "CanalGeneral")
        )
        for (track in ambiguous) {
            val decision = MusicContentFilter.classify(track, durationSec = 180, categoryId = null)
            assertFalse("Expected unverified ambiguous content to be excluded: ${track.title}", decision.allowed)
        }
    }

    @Test
    fun youtubeApiRankingEnforcesStrictFilterBeforeReturningResults() {
        val pool = listOf(
            CandidateTrack(yt("ok1", "Daft Punk - Get Lucky (Official Audio)", "Daft Punk - Topic"), durationSec = 248),
            CandidateTrack(yt("bad1", "Reacción a Daft Punk - Get Lucky", "ReactChannel"), durationSec = 720),
            CandidateTrack(yt("bad2", "Daft Punk Get Lucky 24 horas Challenge", "VlogChannel"), durationSec = 900),
            CandidateTrack(yt("bad3", "Daft Punk Get Lucky vlog música de fondo", "TravelVlog"), durationSec = 500),
            CandidateTrack(yt("ok2", "Daft Punk - Get Lucky (Remix)", "ClubMusic"), durationSec = 260)
        )
        val ranked = YouTubeApi.rankAndDeduplicate(pool, "Daft Punk Get Lucky", limit = 10)
        assertTrue(ranked.any { it.videoId == "ok1" })
        assertTrue(ranked.any { it.videoId == "ok2" })
        assertFalse(ranked.any { it.videoId == "bad1" })
        assertFalse(ranked.any { it.videoId == "bad2" })
        assertFalse(ranked.any { it.videoId == "bad3" })
    }
}
