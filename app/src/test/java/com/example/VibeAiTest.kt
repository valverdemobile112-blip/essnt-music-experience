package com.example

import com.example.vibeai.VibeAiAttachment
import com.example.vibeai.VibeAiAttachmentKind
import com.example.vibeai.VibeAiConversation
import com.example.vibeai.VibeAiMemoryProfile
import com.example.vibeai.VibeAiMessage
import com.example.vibeai.VibeAiModelCatalog
import com.example.vibeai.VibeAiMoodCatalog
import com.example.vibeai.VibeAiStorage
import com.example.vibeai.VibeAiTab
import com.example.vibeai.VibeAiVoiceController
import com.example.vibeai.ui.VibeAiMenuTool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}
