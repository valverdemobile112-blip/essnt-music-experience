package com.example

import com.example.vibeai.VibeAiActionChip
import com.example.vibeai.VibeAiAttachment
import com.example.vibeai.VibeAiAttachmentKind
import com.example.vibeai.VibeAiConversation
import com.example.vibeai.VibeAiErrorLog
import com.example.vibeai.VibeAiGeminiEngine
import com.example.vibeai.VibeAiMemoryProfile
import com.example.vibeai.VibeAiMessage
import com.example.vibeai.VibeAiModelCatalog
import com.example.vibeai.VibeAiMusicCard
import com.example.vibeai.VibeAiMoodCatalog
import com.example.vibeai.VibeAiPersistedState
import com.example.vibeai.VibeAiProgressStage
import com.example.vibeai.VibeAiStorage
import com.example.vibeai.VibeAiTab
import com.example.vibeai.VibeAiToolsExecutor
import com.example.vibeai.VibeAiVoiceController
import com.example.vibeai.ui.VibeAiMenuTool
import com.example.vibeai.ui.tryParseMarkdownTable
import com.google.firebase.ai.type.FunctionCallPart
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VibeAiTest {

    @Test
    fun modelCatalog_keepsGemini35FlashLiteAsDefaultTarget() {
        assertEquals("gemini-3.5-flash-lite", VibeAiModelCatalog.DEFAULT_MODEL_ID)
        assertEquals("gemini-3.5-flash-lite", VibeAiModelCatalog.models.first().id)
        assertTrue(VibeAiModelCatalog.models.any { it.id == "gemini-4-hydrogen" })
        assertTrue(VibeAiModelCatalog.models.any { it.id == "gemini-3.8-flash" })
        assertEquals("gemini-3.5-flash-lite", VibeAiModelCatalog.find("unknown-id").id)
    }

    @Test
    fun moodCatalog_hasAll8UniqueMoodPresets() {
        val moods = VibeAiMoodCatalog.moods
        assertEquals(8, moods.size)
        assertEquals(8, moods.map { it.id }.toSet().size)
        moods.forEach { preset ->
            assertTrue(preset.title.isNotBlank())
            assertTrue(preset.subtitle.isNotBlank())
            assertTrue(preset.prompt.isNotBlank())
        }
    }

    @Test
    fun bottomTabsAndMenuTools_matchReferenceStructure() {
        assertEquals(listOf("Inicio", "Explorar", "Historial", "Ajustes"), VibeAiTab.entries.map { it.label })
        assertEquals(
            listOf("Archivo", "Cámara", "Galería", "Drive", "YouTube", "Enlace", "Voz", "Documento"),
            VibeAiMenuTool.entries.map { it.label }
        )
    }

    @Test
    fun storageShareFormat_rendersCleanConversationTranscript() {
        val conv = VibeAiConversation(
            title = "Música para programar",
            messages = listOf(
                VibeAiMessage(
                    role = "user",
                    text = "Recomiéndame synthwave",
                    attachments = listOf(
                        VibeAiAttachment(kind = VibeAiAttachmentKind.LINK, displayName = "ejemplo")
                    )
                ),
                VibeAiMessage(
                    role = "assistant",
                    text = "Aquí tienes varias opciones reales."
                )
            )
        )
        val encoded = VibeAiStorage.encodeForShare(conv)
        assertTrue(encoded.contains("VIBE AI · Música para programar"))
        assertTrue(encoded.contains("Tú:\nRecomiéndame synthwave"))
        assertTrue(encoded.contains("VIBE AI:\nAquí tienes varias opciones reales."))
    }

    @Test
    fun voiceMarkdownCleaner_stripsFormattingForSpeech() {
        val cleaned = VibeAiVoiceController.cleanForSpeech(
            "## Hola **VIBEATS**\n- Escucha `Daft Punk`\n[Link](https://example.com)"
        )
        assertFalse(cleaned.contains("##"))
        assertFalse(cleaned.contains("**"))
        assertFalse(cleaned.contains("`"))
        assertTrue(cleaned.contains("Hola VIBEATS"))
        assertTrue(cleaned.contains("Escucha Daft Punk"))
        assertTrue(cleaned.contains("Link"))
    }

    @Test
    fun memoryProfile_defaultsEnabledAndEmpty() {
        val mem = VibeAiMemoryProfile()
        assertTrue(mem.enabled)
        assertTrue(mem.favoriteArtists.isEmpty())
        assertTrue(mem.favoriteGenres.isEmpty())
        assertTrue(mem.customNotes.isEmpty())
    }

    @Test
    fun functionDeclarations_haveUniqueNamesAndNonEmptyParameters() {
        val decls = VibeAiGeminiEngine.buildFunctionDeclarations()
        assertTrue("Expected at least 15 tool declarations", decls.size >= 15)

        val getName = decls.first().javaClass.methods.first { it.name.startsWith("getName") }
        val getParams = decls.first().javaClass.methods.first { it.name.startsWith("getParameters") }

        val entries = decls.map { decl ->
            val name = getName.invoke(decl) as String
            @Suppress("UNCHECKED_CAST")
            val params = getParams.invoke(decl) as Map<String, *>
            name to params
        }

        val names = entries.map { it.first }
        assertEquals("Tool declaration names must be unique", names.size, names.toSet().size)

        val requiredTools = listOf(
            "search_music",
            "get_track_info",
            "get_current_track",
            "play_track",
            "control_playback",
            "get_queue",
            "add_to_queue",
            "remove_from_queue",
            "clear_or_reorder_queue",
            "create_smart_playlist",
            "add_to_playlist",
            "edit_playlist",
            "toggle_favorite",
            "get_user_library",
            "get_listening_statistics",
            "navigate_to_section",
            "save_musical_memory"
        )
        requiredTools.forEach { expected ->
            assertTrue("Missing tool declaration: $expected", expected in names)
        }
        entries.forEach { (name, params) ->
            assertTrue("Declaration $name must have non-empty parameters", params.isNotEmpty())
        }
    }

    @Test
    fun sideEffectTools_includeMutatorsAndExcludeReadOnlyTools() {
        val sideEffects = VibeAiToolsExecutor.SIDE_EFFECT_TOOLS
        assertTrue("create_smart_playlist" in sideEffects)
        assertTrue("edit_playlist" in sideEffects)
        assertTrue("play_track" in sideEffects)
        assertTrue("control_playback" in sideEffects)
        assertTrue("add_to_queue" in sideEffects)
        assertTrue("toggle_favorite" in sideEffects)

        assertFalse("search_music" in sideEffects)
        assertFalse("get_track_info" in sideEffects)
        assertFalse("get_current_track" in sideEffects)
        assertFalse("get_queue" in sideEffects)
        assertFalse("get_user_library" in sideEffects)
        assertFalse("get_listening_statistics" in sideEffects)
    }

    @Test
    fun sanitizeChatHistoryPairs_filtersErrorsCancelledAndTrailingUserTurns() {
        val history = listOf(
            VibeAiMessage(role = "assistant", text = "Orphan greeting should drop"),
            VibeAiMessage(role = "user", text = "Hola"),
            VibeAiMessage(role = "assistant", text = "Error previo", isError = true),
            VibeAiMessage(role = "assistant", text = "Cancelado", isCancelled = true),
            VibeAiMessage(role = "user", text = "¿Qué hay?"),
            VibeAiMessage(role = "assistant", text = "   "),
            VibeAiMessage(role = "assistant", text = "Todo bien por aquí."),
            VibeAiMessage(role = "user", text = "Dangling last prompt")
        )
        val pairs = VibeAiGeminiEngine.sanitizeChatHistoryPairs(history)
        assertEquals(2, pairs.size)
        assertEquals("user", pairs[0].first)
        assertEquals("Hola\n\n¿Qué hay?", pairs[0].second)
        assertEquals("model", pairs[1].first)
        assertEquals("Todo bien por aquí.", pairs[1].second)
    }

    @Test
    fun deduplicateCalls_removesDuplicateCallsByIdOrSignature() {
        val c1 = FunctionCallPart(name = "search_music", args = mapOf("query" to JsonPrimitive("daft punk")), id = null)
        val c2 = FunctionCallPart(name = "search_music", args = mapOf("query" to JsonPrimitive("daft punk")), id = null)
        val c3 = FunctionCallPart(name = "search_music", args = mapOf("query" to JsonPrimitive("tame impala")), id = null)
        val c4 = FunctionCallPart(name = "get_current_track", args = emptyMap(), id = "call-1")
        val c5 = FunctionCallPart(name = "get_current_track", args = emptyMap(), id = "call-1")

        val unique = VibeAiGeminiEngine.deduplicateCalls(listOf(c1, c2, c3, c4, c5))
        assertEquals(3, unique.size)
        assertEquals("search_music", unique[0].name)
        assertEquals("search_music", unique[1].name)
        assertEquals("get_current_track", unique[2].name)
    }

    @Test
    fun markdownTableParser_parsesValidTableAndRejectsMalformedInput() {
        val validLines = listOf(
            "| Canción | Artista | Duración |",
            "| :--- | :---: | ---: |",
            "| Midnight City | M83 | 4:03 |",
            "| Instant Crush | Daft Punk | 5:37 |",
            "",
            "Texto siguiente"
        )
        val parsed = tryParseMarkdownTable(validLines, 0)
        assertNotNull(parsed)
        assertEquals(listOf("Canción", "Artista", "Duración"), parsed!!.headers)
        assertEquals(2, parsed.rows.size)
        assertEquals(listOf("Midnight City", "M83", "4:03"), parsed.rows[0])
        assertEquals(listOf("Instant Crush", "Daft Punk", "5:37"), parsed.rows[1])
        assertEquals(4, parsed.nextIndex)

        val invalidLines = listOf(
            "| Col A | Col B |",
            "| not a separator | --- |",
            "| 1 | 2 |"
        )
        assertNull(tryParseMarkdownTable(invalidLines, 0))
    }

    @Test
    fun errorLog_isBoundedAndReturnsNewestFirst() {
        VibeAiErrorLog.clear()
        for (i in 1..48) {
            VibeAiErrorLog.record("unit", "error-$i")
        }
        val snap = VibeAiErrorLog.snapshot()
        assertEquals(40, snap.size)
        assertEquals("error-48", snap.first().message)
        assertEquals("error-9", snap.last().message)
        VibeAiErrorLog.clear()
        assertTrue(VibeAiErrorLog.snapshot().isEmpty())
    }

    @Test
    fun storageCodec_roundTripsProgressStagesAndErrorMetadataAndRejectsCorruptJson() {
        val stage = VibeAiProgressStage(
            id = "pl_search",
            title = "Buscando canciones",
            status = VibeAiProgressStage.STATUS_COMPLETED,
            detail = "6 temas encontrados"
        )
        val state = VibeAiPersistedState(
            selectedModelId = "gemini-3.5-flash-lite",
            conversations = listOf(
                VibeAiConversation(
                    title = "Test",
                    messages = listOf(
                        VibeAiMessage(
                            role = "assistant",
                            text = "Lista creada",
                            progressStages = listOf(stage),
                            isCancelled = true,
                            retryPrompt = "reintenta esto",
                            errorDetail = "timeout detail"
                        )
                    )
                )
            )
        )
        val json = VibeAiStorage.encode(state)
        val decoded = VibeAiStorage.decode(json)
        assertNotNull(decoded)
        val msg = decoded!!.conversations.single().messages.single()
        assertEquals(1, msg.progressStages.size)
        assertEquals(VibeAiProgressStage.STATUS_COMPLETED, msg.progressStages.first().status)
        assertEquals("6 temas encontrados", msg.progressStages.first().detail)
        assertTrue(msg.isCancelled)
        assertEquals("reintenta esto", msg.retryPrompt)
        assertEquals("timeout detail", msg.errorDetail)

        assertNull(VibeAiStorage.decode(""))
        assertNull(VibeAiStorage.decode("{invalid json"))
    }

    @Test
    fun formatAssistantHistoryContext_includesRealCardIdsAndConfirmedActions() {
        val msg = VibeAiMessage(
            role = "assistant",
            text = "Aquí tienes dos canciones.",
            musicCards = listOf(
                VibeAiMusicCard(title = "Midnight City", artist = "M83", youtubeVideoId = "dX3k_QDnzHE"),
                VibeAiMusicCard(title = "Track Local", artist = "Artista", localTrackId = "loc_42")
            ),
            actions = listOf(
                VibeAiActionChip(label = "Playlist creada: Noche")
            )
        )
        val formatted = VibeAiGeminiEngine.formatAssistantHistoryContext(msg)
        assertTrue(formatted.contains("Aquí tienes dos canciones."))
        assertTrue(formatted.contains("#1 Midnight City — M83 (yt:dX3k_QDnzHE)"))
        assertTrue(formatted.contains("#2 Track Local — Artista (local:loc_42)"))
        assertTrue(formatted.contains("Playlist creada: Noche"))
    }

    @Test
    fun sanitizeChatHistoryPairs_enforcesCharBudgetAndAlwaysStartsWithUser() {
        val hugeText = "A".repeat(4500)
        val messages = buildList {
            for (i in 1..6) {
                add(VibeAiMessage(role = "user", text = "user-$i $hugeText"))
                add(VibeAiMessage(role = "assistant", text = "model-$i $hugeText"))
            }
        }
        val pairs = VibeAiGeminiEngine.sanitizeChatHistoryPairs(messages)
        assertTrue("Expected non-empty budgeted pairs", pairs.isNotEmpty())
        assertTrue("Expected budget to trim oldest turns", pairs.size < messages.size)
        assertEquals("History must always start with user role", "user", pairs.first().first)
        assertEquals("History must end with model role", "model", pairs.last().first)
        val totalChars = pairs.sumOf { it.second.length }
        assertTrue("Total chars ($totalChars) must stay within MAX_HISTORY_CHARS", totalChars <= VibeAiGeminiEngine.MAX_HISTORY_CHARS)
        assertTrue("Newest turn should be preserved", pairs.last().second.startsWith("model-6"))
    }

    @Test
    fun mergeProgressStages_updatesMatchingIdsWithoutDroppingPriorStagesAndCapsSize() {
        val existing = listOf(
            VibeAiProgressStage(id = "s1", title = "Buscando", status = VibeAiProgressStage.STATUS_COMPLETED, detail = "4 temas"),
            VibeAiProgressStage(id = "s2", title = "Creando", status = VibeAiProgressStage.STATUS_IN_PROGRESS)
        )
        val incoming = listOf(
            VibeAiProgressStage(id = "s2", title = "Creando", status = VibeAiProgressStage.STATUS_COMPLETED, detail = "Listo"),
            VibeAiProgressStage(id = "s3", title = "Confirmando", status = VibeAiProgressStage.STATUS_COMPLETED)
        )
        val merged = VibeAiGeminiEngine.mergeProgressStages(existing, incoming)
        assertEquals(3, merged.size)
        assertEquals("s1", merged[0].id)
        assertEquals(VibeAiProgressStage.STATUS_COMPLETED, merged[1].status)
        assertEquals("Listo", merged[1].detail)
        assertEquals("s3", merged[2].id)

        val many = (1..20).map { VibeAiProgressStage(id = "k$it", title = "Stage $it") }
        val capped = VibeAiGeminiEngine.mergeProgressStages(emptyList(), many)
        assertEquals(VibeAiGeminiEngine.MAX_MERGED_STAGES, capped.size)
        assertEquals("k20", capped.last().id)
    }
}
