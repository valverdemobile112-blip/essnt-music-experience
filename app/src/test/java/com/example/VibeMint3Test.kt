package com.example

import com.example.data.ReplayPlay
import com.example.data.YouTubeTrack
import com.example.vibemint.AmbientPreset
import com.example.vibemint.PerceptualStimulusId
import com.example.vibemint.PromptResponse
import com.example.vibemint.VibeMintChapter
import com.example.vibemint.VibeMintDsp
import com.example.vibemint.VibeMintEngine
import com.example.vibemint.VibeMintPromptType
import com.example.vibemint.VibeMintQuestionBank
import com.example.vibemint.VibeMintReport
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VibeMint3Test {

    @Test
    fun twelveChaptersTargetFifteenMinuteAudiovisualExperience() {
        val chapters = VibeMintChapter.entries
        assertEquals(12, chapters.size)
        assertEquals(VibeMintChapter.INTRODUCTION, chapters.first())
        assertEquals(VibeMintChapter.FINAL_REPORT, chapters.last())
        assertEquals(900, VibeMintChapter.totalDurationSec) // Exact 15:00 within 10-20 min target
        assertTrue(chapters.all { it.narrationCues.isNotEmpty() })
        assertTrue(chapters.all { it.durationSec in 45..120 })
    }

    @Test
    fun adaptiveQuestionBankAvoidsDuplicatesAndBranchesOnUserInput() {
        val basePrompts = VibeMintQuestionBank.buildSessionPrompts(emptyMap(), hasRealPlaybackHistory = false)
        assertEquals(basePrompts.size, basePrompts.map { it.id }.distinct().size)
        assertTrue(basePrompts.size >= 14)

        val explorerResponses = mapOf(
            "welcome_focus" to PromptResponse("welcome_focus", 1, VibeMintPromptType.RATING_SCALE, ratingValue = 5),
            "id_genres" to PromptResponse("id_genres", 2, VibeMintPromptType.GENRE_SELECTION, selectedOptionIds = listOf("electronic", "indie")),
            "id_pair_energy" to PromptResponse("id_pair_energy", 2, VibeMintPromptType.PAIRWISE_COMPARISON, selectedOptionIds = listOf("dynamic")),
            "disc_mode" to PromptResponse("disc_mode", 3, VibeMintPromptType.SINGLE_CHOICE, selectedOptionIds = listOf("explorer"))
        )
        val adaptedPrompts = VibeMintQuestionBank.buildSessionPrompts(explorerResponses, hasRealPlaybackHistory = true)
        val ch4Prompt = adaptedPrompts.first { it.id == "disc_mode" }
        val ch11Prompt = adaptedPrompts.first { it.id == "pers_routes" }
        assertNotNull(ch4Prompt.adaptiveReason)
        assertTrue(ch11Prompt.adaptiveReason?.contains("Explorador") == true)
    }

    @Test
    fun dspGeneratorsProduceValidAudioAndSpectrumSnapshots() {
        PerceptualStimulusId.entries.forEach { stimulus ->
            val pcm = VibeMintDsp.generateStimulusPcm(stimulus)
            assertTrue("Stimulus $stimulus should not be empty", pcm.isNotEmpty())
            val rms = VibeMintDsp.rmsEnergy(pcm)
            assertTrue("Stimulus $stimulus should have audible energy ($rms)", rms > 0.03f)
        }

        val bands = VibeMintDsp.computeSpectrumSnapshot(
            preset = AmbientPreset.IDENTITY_SYNTH,
            timeSec = 2.5,
            intensity = 0.8f,
            activeGain = 0.6f,
            bandCount = 24
        )
        assertEquals(24, bands.size)
        assertTrue(bands.all { it in 0.05f..1f })
    }

    @Test
    fun reportComputationIsDeterministicTransparentAndNonClinical() {
        val responses = mapOf(
            "intro_goal" to PromptResponse("intro_goal", 0, VibeMintPromptType.SINGLE_CHOICE, listOf("full_exp")),
            "welcome_focus" to PromptResponse("welcome_focus", 1, VibeMintPromptType.RATING_SCALE, ratingValue = 4),
            "id_genres" to PromptResponse("id_genres", 2, VibeMintPromptType.GENRE_SELECTION, listOf("electronic", "rnb", "indie")),
            "id_pair_energy" to PromptResponse("id_pair_energy", 2, VibeMintPromptType.PAIRWISE_COMPARISON, listOf("dynamic")),
            "disc_mode" to PromptResponse("disc_mode", 3, VibeMintPromptType.SINGLE_CHOICE, listOf("explorer")),
            "disc_novelty_scale" to PromptResponse("disc_novelty_scale", 3, VibeMintPromptType.RATING_SCALE, ratingValue = 5),
            "perc_tempo" to PromptResponse("perc_tempo", 4, VibeMintPromptType.PERCEPTUAL_AUDIO_TEST, listOf("b_faster"), isPerceptualCorrect = true),
            "perc_harmony" to PromptResponse("perc_harmony", 4, VibeMintPromptType.PERCEPTUAL_AUDIO_TEST, listOf("a_consonant"), isPerceptualCorrect = true),
            "listen_contexts" to PromptResponse("listen_contexts", 5, VibeMintPromptType.MULTI_SELECT, listOf("focus", "movement")),
            "listen_immersion_scale" to PromptResponse("listen_immersion_scale", 5, VibeMintPromptType.RATING_SCALE, ratingValue = 4),
            "emo_roles" to PromptResponse("emo_roles", 6, VibeMintPromptType.MULTI_SELECT, listOf("euphoria", "flow")),
            "emo_pair_focus" to PromptResponse("emo_pair_focus", 6, VibeMintPromptType.PAIRWISE_COMPARISON, listOf("groove_sound")),
            "chal_timbre" to PromptResponse("chal_timbre", 7, VibeMintPromptType.PERCEPTUAL_AUDIO_TEST, listOf("b_bright"), isPerceptualCorrect = false),
            "chal_rhythm_tap" to PromptResponse("chal_rhythm_tap", 7, VibeMintPromptType.RHYTHMIC_CHALLENGE, tappedBpm = 98f, targetBpm = 100f),
            "adv_lens" to PromptResponse("adv_lens", 8, VibeMintPromptType.SINGLE_CHOICE, listOf("balance")),
            "insights_reaction" to PromptResponse("insights_reaction", 9, VibeMintPromptType.RATING_SCALE, ratingValue = 5),
            "pers_routes" to PromptResponse("pers_routes", 10, VibeMintPromptType.MULTI_SELECT, listOf("route_fresh_pulse", "route_hybrid_fusion"))
        )

        val reportEmptyHistory = VibeMintEngine.computeReport(
            responses = responses,
            replayPlays = emptyList(),
            durationSecCompleted = 890,
            nowMs = 1_798_700_000_000L
        )
        assertEquals(67, reportEmptyHistory.perceptualAccuracyPct) // 2/3 exact
        assertEquals(3, reportEmptyHistory.perceptualMeasuredCount)
        assertTrue(reportEmptyHistory.rhythmSyncAccuracyPct >= 90)
        assertTrue(reportEmptyHistory.consistencyIndexPct in 75..100)
        assertEquals(100, reportEmptyHistory.dominantGenres.sumOf { it.percent })
        assertEquals(6, reportEmptyHistory.radarMetrics.size)
        assertTrue(reportEmptyHistory.recommendations.isNotEmpty())
        assertTrue(reportEmptyHistory.realPlaybackSummary.contains("Sin historial previo"))
        assertFalse(reportEmptyHistory.methodologyDisclaimer.contains("diagnóstico psicológico válido", ignoreCase = true))

        // Verify with real VIBEATS playback record
        val sampleNowMs = 1_798_700_000_000L
        val calYear = com.example.data.VibeMintCalendar.currentState(sampleNowMs).year
        val realPlays = listOf(
            ReplayPlay(
                track = YouTubeTrack("vid1", "Artist A - Midnight Pulse", "Artist A", null, "https://youtube.com/watch?v=vid1"),
                count = 7,
                lastAt = sampleNowMs,
                genreId = "electronic",
                year = calYear,
                totalListeningSec = 1400L
            )
        )
        val reportWithHistory = VibeMintEngine.computeReport(responses, realPlays, 890, sampleNowMs)
        assertTrue(reportWithHistory.realPlaybackSummary.contains("Datos reales en VIBEATS"))

        // Verify JSON & text export roundtrip
        val json = VibeMintEngine.exportReportJson(reportWithHistory)
        val decoded = Json { ignoreUnknownKeys = true }.decodeFromString<VibeMintReport>(json)
        assertEquals(reportWithHistory.id, decoded.id)
        assertEquals(reportWithHistory.consistencyIndexPct, decoded.consistencyIndexPct)

        val readable = VibeMintEngine.formatReadableReportText(reportWithHistory)
        assertTrue(readable.contains("vibeMINT 3"))
        assertTrue(readable.contains("RESULTADOS POR SECCIÓN"))
    }
}
