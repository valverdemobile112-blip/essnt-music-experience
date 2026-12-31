package com.example.vibeai

import android.util.Log
import com.example.data.EssntUiState
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.FunctionDeclaration
import com.google.firebase.ai.type.FunctionResponsePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

data class VibeAiTurnOutcome(
    val text: String,
    val modelUsed: String,
    val musicCards: List<VibeAiMusicCard>,
    val actions: List<VibeAiActionChip>
)

/**
 * Google Gemini engine for VIBE AI powered by Firebase AI Logic (`Firebase.ai`) + App Check.
 * Uses `gemini-3.5-flash-lite` as target model (with user switcher for `gemini-4-hydrogen` / `gemini-3.8-flash`),
 * supports streaming text output, multimodal content, and multi-round real Function Calling.
 */
class VibeAiGeminiEngine(
    private val toolsExecutor: VibeAiToolsExecutor
) {
    companion object {
        private const val TAG = "VibeAiGeminiEngine"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private const val MAX_TOOL_ROUNDS = 5

        private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_PHRASES = listOf(
            "unavailable", "overloaded", "high demand",
            "resource exhausted", "resource_exhausted",
            "quota", "rate limit", "too many requests", "deadline exceeded"
        )

        /**
         * All tool declarations MUST define non-empty `parameters` so Firebase AI Logic / Gemini API
         * never receives an `OBJECT` schema with empty `properties: {}` (which causes HTTP 400 INVALID_ARGUMENT).
         */
        internal fun buildFunctionDeclarations(): List<FunctionDeclaration> = listOf(
            FunctionDeclaration(
                name = "search_music",
                description = "Busca canciones reales en el catálogo de VIBEATS y YouTube Music por título, artista, género o descripción.",
                parameters = mapOf(
                    "query" to Schema.string("Consulta de búsqueda musical, canción, artista o género"),
                    "limit" to Schema.integer("Cantidad máxima de resultados entre 1 y 12")
                ),
                optionalParameters = listOf("limit")
            ),
            FunctionDeclaration(
                name = "get_current_track",
                description = "Obtiene la canción actual en reproducción, artista, álbum, progreso, estado de pausa y volumen.",
                parameters = mapOf(
                    "include_audio_details" to Schema.boolean("Opcional: true para incluir volumen, shuffle y repetición")
                ),
                optionalParameters = listOf("include_audio_details")
            ),
            FunctionDeclaration(
                name = "play_track",
                description = "Reproduce inmediatamente una canción real buscando por texto o usando IDs devueltos por search_music.",
                parameters = mapOf(
                    "query" to Schema.string("Nombre de la canción y artista a reproducir"),
                    "track_id" to Schema.string("ID local exacto si proviene de búsqueda previa"),
                    "youtube_video_id" to Schema.string("ID de YouTube exacto si proviene de búsqueda previa")
                ),
                optionalParameters = listOf("query", "track_id", "youtube_video_id")
            ),
            FunctionDeclaration(
                name = "control_playback",
                description = "Controla la reproducción real de VIBEATS: pause, resume, toggle, next, previous, seek, set_volume, shuffle_toggle, repeat_cycle.",
                parameters = mapOf(
                    "action" to Schema.enumeration(
                        listOf("pause", "resume", "toggle", "next", "previous", "seek", "set_volume", "shuffle_toggle", "repeat_cycle"),
                        "Acción a ejecutar en el reproductor"
                    ),
                    "position_seconds" to Schema.integer("Posición en segundos para seek"),
                    "volume_percent" to Schema.double("Volumen 0..100 para set_volume")
                ),
                optionalParameters = listOf("position_seconds", "volume_percent")
            ),
            FunctionDeclaration(
                name = "get_queue",
                description = "Consulta la cola de reproducción actual en VIBEATS.",
                parameters = mapOf(
                    "limit" to Schema.integer("Opcional: cantidad máxima de pistas de la cola a inspeccionar")
                ),
                optionalParameters = listOf("limit")
            ),
            FunctionDeclaration(
                name = "add_to_queue",
                description = "Busca una canción real y la añade a la cola o justo a continuación.",
                parameters = mapOf(
                    "query" to Schema.string("Canción y artista a encolar"),
                    "play_next" to Schema.boolean("True para insertar justo después de la canción actual")
                ),
                optionalParameters = listOf("play_next")
            ),
            FunctionDeclaration(
                name = "remove_from_queue",
                description = "Elimina una canción de la cola según su índice basado en 0.",
                parameters = mapOf(
                    "index" to Schema.integer("Índice base 0 dentro de la cola")
                )
            ),
            FunctionDeclaration(
                name = "clear_or_reorder_queue",
                description = "Vacía la cola activa (action='clear') o reordena dos elementos locales (action='move').",
                parameters = mapOf(
                    "action" to Schema.enumeration(listOf("clear", "move"), "Operación sobre la cola"),
                    "from_index" to Schema.integer("Índice origen"),
                    "to_index" to Schema.integer("Índice destino")
                ),
                optionalParameters = listOf("from_index", "to_index")
            ),
            FunctionDeclaration(
                name = "create_smart_playlist",
                description = "Crea una playlist real dentro de VIBEATS buscando y añadiendo canciones reales según las consultas proporcionadas.",
                parameters = mapOf(
                    "title" to Schema.string("Título de la playlist"),
                    "description" to Schema.string("Descripción corta"),
                    "track_queries" to Schema.array(Schema.string("Canción - Artista"), "Lista de 3 a 12 canciones concretas"),
                    "autoplay" to Schema.boolean("True si el usuario quiere empezar a reproducirla")
                ),
                optionalParameters = listOf("description", "autoplay")
            ),
            FunctionDeclaration(
                name = "add_to_playlist",
                description = "Agrega una canción real a una playlist existente en la biblioteca del usuario.",
                parameters = mapOf(
                    "playlist_title_or_id" to Schema.string("Nombre o ID de la playlist"),
                    "track_query" to Schema.string("Canción y artista a añadir")
                )
            ),
            FunctionDeclaration(
                name = "get_user_library",
                description = "Consulta playlists, canciones favoritas, artistas seguidos, historial reciente y memoria musical opcional.",
                parameters = mapOf(
                    "section" to Schema.string("Opcional: all, playlists, favorites o history")
                ),
                optionalParameters = listOf("section")
            ),
            FunctionDeclaration(
                name = "toggle_favorite",
                description = "Marca o quita de favoritos la canción actual (si query es null) o una canción buscada.",
                parameters = mapOf(
                    "query" to Schema.string("Canción a buscar o vacío para la canción actual")
                ),
                optionalParameters = listOf("query")
            ),
            FunctionDeclaration(
                name = "get_listening_statistics",
                description = "Obtiene estadísticas reales de escucha de VIBEATS (minutos, reproducciones, top artistas y top canciones).",
                parameters = mapOf(
                    "period" to Schema.string("Opcional: resumen general o top reciente")
                ),
                optionalParameters = listOf("period")
            ),
            FunctionDeclaration(
                name = "navigate_to_section",
                description = "Navega a una pantalla real de VIBEATS: inicio, explorar, radio, biblioteca, buscar, perfil, configuracion, descargas, local, historial o reproductor.",
                parameters = mapOf(
                    "section" to Schema.enumeration(
                        listOf("inicio", "explorar", "radio", "biblioteca", "buscar", "perfil", "configuracion", "descargas", "local", "historial", "reproductor"),
                        "Sección destino dentro de VIBEATS"
                    )
                )
            ),
            FunctionDeclaration(
                name = "save_musical_memory",
                description = "Guarda preferencias musicales opcionales del usuario (artistas favoritos, géneros, moods o notas) cuando el usuario expresa gustos claros.",
                parameters = mapOf(
                    "favorite_artists" to Schema.array(Schema.string(), "Artistas mencionados como favoritos"),
                    "favorite_genres" to Schema.array(Schema.string(), "Géneros musicales preferidos"),
                    "mood_preferences" to Schema.array(Schema.string(), "Estados de ánimo frecuentes"),
                    "note" to Schema.string("Resumen corto de gusto musical")
                ),
                optionalParameters = listOf("favorite_artists", "favorite_genres", "mood_preferences", "note")
            )
        )

        /**
         * Ensures chat history strictly alternates user -> model pairs and never ends with a dangling
         * `user` turn (e.g., when a prior turn failed with an error message).
         */
        internal fun sanitizeChatHistoryPairs(messages: List<VibeAiMessage>): List<Pair<String, String>> {
            val cleaned = mutableListOf<Pair<String, String>>()
            for (msg in messages) {
                if (msg.isError || msg.text.isBlank()) continue
                val role = if (msg.role == "user") "user" else "model"
                val text = msg.text.trim()
                if (cleaned.isEmpty()) {
                    if (role == "user") cleaned.add(role to text)
                } else if (cleaned.last().first == role) {
                    val prev = cleaned.removeAt(cleaned.lastIndex)
                    cleaned.add(role to "${prev.second}\n\n$text")
                } else {
                    cleaned.add(role to text)
                }
            }
            if (cleaned.isNotEmpty() && cleaned.last().first == "user") {
                cleaned.removeAt(cleaned.lastIndex)
            }
            return cleaned.takeLast(18)
        }
    }

    private val functionDeclarations: List<FunctionDeclaration> = buildFunctionDeclarations()

    private fun buildSystemPrompt(state: EssntUiState, memory: VibeAiMemoryProfile): Content {
        val currentDesc = when {
            state.activeYouTubeTrack != null && (state.isPureYouTubeSession || state.currentTrack == null) -> {
                val yt = state.activeYouTubeTrack
                val artist = com.example.data.YouTubeApi.extractArtistAndTitle(yt.title, yt.channelTitle).first
                    .ifBlank { yt.channelTitle }
                "${yt.title} por $artist"
            }
            state.currentTrack != null ->
                "${state.currentTrack?.title} por ${state.currentTrack?.let { com.example.data.Catalog.artistNames(it) }}"
            else -> "Ninguna canción activa"
        }
        val memSummary = if (memory.enabled) {
            buildString {
                if (memory.favoriteArtists.isNotEmpty()) append("Artistas preferidos: ${memory.favoriteArtists.joinToString()}. ")
                if (memory.favoriteGenres.isNotEmpty()) append("Géneros: ${memory.favoriteGenres.joinToString()}. ")
                if (memory.moodPreferences.isNotEmpty()) append("Moods: ${memory.moodPreferences.joinToString()}. ")
                if (memory.customNotes.isNotEmpty()) append("Notas: ${memory.customNotes.joinToString("; ")}.")
            }.ifBlank { "Sin preferencias previas guardadas aún." }
        } else {
            "Memoria musical desactivada por privacidad."
        }

        val instructions = """
            Eres VIBE AI, el asistente inteligente oficial integrado en el reproductor musical VIBEATS.
            Responde en el mismo idioma que el usuario (español por defecto), con tono cercano, preciso, claro y útil.
            
            Capacidades:
            1. Conversación general experta sobre cualquier tema: tecnología, ciencia, matemáticas, historia, geografía, programación, educación, cultura, escritura y preguntas cotidianas.
            2. Inteligencia musical avanzada: búsqueda real, análisis, contexto de canciones, recomendación por estado de ánimo (Mood Engine), Music Match y Smart Playlists.
            3. Control real de VIBEATS mediante tus herramientas (function calling). NUNCA inventes canciones ni finjas haber reproducido o creado playlists: SIEMPRE llama a las herramientas reales (`search_music`, `play_track`, `create_smart_playlist`, `control_playback`, `get_user_library`, etc.) antes de confirmar una acción.
            4. Formato limpio en Markdown (negritas, listas, bloques breves). No envuelvas respuestas normales en JSON salvo cuando corresponda a una herramienta.
            
            Estado actual en vivo de VIBEATS:
            - Usuario: ${state.displayUserName}
            - Pista activa: $currentDesc (${if (state.playing) "reproduciendo" else "en pausa"})
            - Playlists en biblioteca: ${state.playlists.size}, Favoritas YouTube: ${state.ytLiked.size}, Favoritas locales: ${state.liked.size}
            - Memoria musical: $memSummary
        """.trimIndent()

        return content { text(instructions) }
    }

    private fun buildModel(modelOption: VibeAiModelOption, systemInstruction: Content): GenerativeModel {
        val level = when (modelOption.thinkingMode) {
            VibeAiThinkingMode.MINIMAL -> ThinkingLevel.MINIMAL
            VibeAiThinkingMode.LOW -> ThinkingLevel.LOW
        }
        return Firebase.ai.generativeModel(
            modelName = modelOption.id,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            tools = listOf(Tool.functionDeclarations(functionDeclarations)),
            systemInstruction = systemInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun runTurnOnModel(
        modelOption: VibeAiModelOption,
        historyContent: List<Content>,
        userContent: Content,
        systemInstruction: Content,
        onPartialText: (String) -> Unit
    ): VibeAiTurnOutcome {
        val model = buildModel(modelOption, systemInstruction)
        val chat = model.startChat(history = historyContent)
        val collectedCards = mutableListOf<VibeAiMusicCard>()
        val collectedActions = mutableListOf<VibeAiActionChip>()
        val textBuffer = StringBuilder()

        var pendingCalls = mutableListOf<com.google.firebase.ai.type.FunctionCallPart>()

        // Round 0: stream user turn (captures either direct streamed text or tool calls)
        chat.sendMessageStream(userContent).collect { chunk ->
            if (chunk.functionCalls.isNotEmpty()) {
                pendingCalls.addAll(chunk.functionCalls)
            }
            val delta = chunk.text
            if (!delta.isNullOrEmpty() && pendingCalls.isEmpty()) {
                textBuffer.append(delta)
                onPartialText(textBuffer.toString())
            }
        }

        var round = 0
        while (round < MAX_TOOL_ROUNDS && pendingCalls.isNotEmpty()) {
            val callsThisRound = pendingCalls.toList()
            pendingCalls = mutableListOf()
            round++
            onPartialText("Ejecutando acciones en VIBEATS...")

            val responseParts = mutableListOf<FunctionResponsePart>()
            for (call in callsThisRound) {
                val execResult = toolsExecutor.execute(call.name, call.args)
                collectedCards.addAll(execResult.discoveredCards)
                collectedActions.addAll(execResult.actionChips)
                responseParts.add(FunctionResponsePart(call.name, execResult.payload, call.id))
            }

            val functionResponseContent = Content.Builder()
                .setRole("function")
                .setParts(responseParts.toMutableList())
                .build()

            textBuffer.clear()
            chat.sendMessageStream(functionResponseContent).collect { chunk ->
                if (chunk.functionCalls.isNotEmpty()) {
                    pendingCalls.addAll(chunk.functionCalls)
                }
                val delta = chunk.text
                if (!delta.isNullOrEmpty() && pendingCalls.isEmpty()) {
                    textBuffer.append(delta)
                    onPartialText(textBuffer.toString())
                }
            }
        }

        val finalText = textBuffer.toString().ifBlank {
            if (collectedActions.isNotEmpty()) {
                "Listo: ${collectedActions.joinToString(", ") { it.label }}."
            } else {
                "No recibí texto en la respuesta de Gemini."
            }
        }
        onPartialText(finalText)
        val uniqueCards = collectedCards.distinctBy { it.youtubeVideoId ?: it.localTrackId ?: "${it.title}_${it.artist}" }
        return VibeAiTurnOutcome(
            text = finalText,
            modelUsed = modelOption.id,
            musicCards = uniqueCards,
            actions = collectedActions.distinctBy { it.label }
        )
    }

    /**
     * Streams cleanly when the turn does not require function calls, or runs tool loop seamlessly.
     */
    suspend fun sendTurn(
        preferredModelId: String,
        priorMessages: List<VibeAiMessage>,
        userText: String,
        attachments: List<VibeAiAttachment>,
        appState: EssntUiState,
        memory: VibeAiMemoryProfile,
        onPartialText: (String) -> Unit
    ): VibeAiTurnOutcome {
        val primaryOption = VibeAiModelCatalog.find(preferredModelId)
        val fallbackId = if (primaryOption.id == VibeAiModelCatalog.DEFAULT_MODEL_ID) {
            "gemini-4-hydrogen"
        } else {
            VibeAiModelCatalog.DEFAULT_MODEL_ID
        }
        val fallbackOption = VibeAiModelCatalog.find(fallbackId)
        val systemInstruction = buildSystemPrompt(appState, memory)

        val historyContent: List<Content> = sanitizeChatHistoryPairs(priorMessages)
            .map { (role, text) ->
                content(role) { text(text) }
            }

        val userContent = content("user") {
            attachments.forEach { att ->
                att.bitmap?.let { bmp ->
                    image(bmp)
                }
                val metaText = buildString {
                    append("[Adjunto ${att.kind.label}: ${att.displayName}")
                    if (att.subtitle.isNotBlank()) append(" — ${att.subtitle}")
                    if (!att.url.isNullOrBlank()) append(" | URL: ${att.url}")
                    if (!att.youtubeVideoId.isNullOrBlank()) append(" | YouTubeVideoId: ${att.youtubeVideoId}")
                    append("]")
                    if (!att.textContent.isNullOrBlank()) {
                        append("\nContenido del adjunto:\n")
                        append(att.textContent.take(6000))
                    }
                }
                text(metaText)
            }
            if (userText.isNotBlank()) {
                text(userText)
            } else if (attachments.isNotEmpty()) {
                text("Analiza este archivo o imagen y dime cómo ayudarte con él en VIBEATS.")
            }
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                runTurnOnModel(primaryOption, historyContent, userContent, systemInstruction, onPartialText)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (primaryOption.id == fallbackOption.id) throw e
            Log.w(TAG, "Primary model ${primaryOption.id} timed out; failing over to ${fallbackOption.id}", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini request failed on ${primaryOption.id}", e)
            if (!isTransientAiFailure(e) || primaryOption.id == fallbackOption.id) {
                throw e
            }
            Log.w(TAG, "Transient failure on ${primaryOption.id}; failing over to ${fallbackOption.id}", e)
        }

        return withTimeout(FALLBACK_TIMEOUT_MS) {
            runTurnOnModel(fallbackOption, historyContent, userContent, systemInstruction, onPartialText)
        }
    }
}
