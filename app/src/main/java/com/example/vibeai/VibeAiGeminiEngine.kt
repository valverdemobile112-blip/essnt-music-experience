package com.example.vibeai

import android.util.Log
import com.example.data.EssntUiState
import com.google.firebase.Firebase
import com.google.firebase.ai.Chat
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.FunctionCallPart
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
    val actions: List<VibeAiActionChip>,
    val progressStages: List<VibeAiProgressStage> = emptyList(),
    val latencyMs: Long = 0L
)

private class SideEffectAlreadyExecutedException(
    val partialOutcome: VibeAiTurnOutcome,
    cause: Throwable
) : Exception(cause)

/**
 * Hardened Google Gemini engine for VIBE AI powered by Firebase AI Logic (`Firebase.ai`) + App Check.
 * Separates model HTTP timeouts from tool execution time, deduplicates tool calls per round,
 * prevents duplicate side effects during model failover, performs at most one forced App Check
 * token refresh on invalid/expired token errors, and preserves long-conversation continuity.
 */
class VibeAiGeminiEngine(
    private val toolsExecutor: VibeAiToolsExecutor,
    private val connectivityChecker: () -> Boolean = { true },
    private val appCheckPreflightChecker: suspend () -> VibeAiTokenCheckResult = {
        VibeAiAppCheckManager.acquireValidAppCheckToken(forceRefresh = false, timeoutMs = 10_000L)
    },
    private val appCheckTokenRefresher: suspend () -> VibeAiTokenCheckResult = {
        VibeAiAppCheckManager.acquireValidAppCheckToken(forceRefresh = true, timeoutMs = 10_000L)
    }
) {
    companion object {
        private const val TAG = "VibeAiGeminiEngine"
        private const val PRIMARY_MODEL_CALL_TIMEOUT_MS = 25_000L
        private const val FALLBACK_MODEL_CALL_TIMEOUT_MS = 35_000L
        private const val MAX_TOOL_ROUNDS = 5
        internal const val MAX_HISTORY_TURNS = 18
        internal const val MAX_HISTORY_CHARS = 12_000
        internal const val MAX_MERGED_STAGES = 12
        internal const val MAX_CONTINUITY_CHARS = 900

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
                name = "get_track_info",
                description = "Obtiene información real de una canción, artista o álbum (o de la pista actualmente sonando si query se omite).",
                parameters = mapOf(
                    "query" to Schema.string("Nombre de la canción, artista o álbum a consultar")
                ),
                optionalParameters = listOf("query")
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
                description = "Crea una playlist real dentro de VIBEATS buscando y añadiendo canciones reales según las consultas proporcionadas en formato 'Título - Artista'.",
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
                name = "edit_playlist",
                description = "Edita una playlist existente del usuario: renombra, actualiza descripción, quita una canción o la elimina.",
                parameters = mapOf(
                    "playlist_title_or_id" to Schema.string("Nombre o ID de la playlist"),
                    "action" to Schema.enumeration(listOf("rename", "update", "remove_track", "delete"), "Acción de edición"),
                    "new_title" to Schema.string("Nuevo título si se renombra"),
                    "new_description" to Schema.string("Nueva descripción si se actualiza"),
                    "track_title" to Schema.string("Título de la canción a quitar si action='remove_track'")
                ),
                optionalParameters = listOf("new_title", "new_description", "track_title")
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
                description = "Marca o quita de favoritos la canción actual (si query se omite) o una canción buscada.",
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
         * Appends a compact, strictly factual summary of cards/actions produced on an assistant turn
         * so follow-up references ("pon la segunda", "agrega esa") resolve against real IDs.
         */
        internal fun formatAssistantHistoryContext(msg: VibeAiMessage): String {
            val base = msg.text.trim()
            val extras = mutableListOf<String>()
            if (msg.musicCards.isNotEmpty()) {
                val cardsRef = msg.musicCards.take(8).mapIndexed { idx, card ->
                    val refId = when {
                        !card.youtubeVideoId.isNullOrBlank() -> "yt:${card.youtubeVideoId}"
                        !card.localTrackId.isNullOrBlank() -> "local:${card.localTrackId}"
                        else -> "sin_id"
                    }
                    "#${idx + 1} ${card.title.take(48)} — ${card.artist.take(32)} ($refId)"
                }.joinToString(" | ")
                extras.add("[Tarjetas reales mostradas: $cardsRef]")
            }
            if (msg.actions.isNotEmpty()) {
                val actionsRef = msg.actions.distinctBy { it.label }.take(6).joinToString(" | ") { it.label.take(48) }
                extras.add("[Acciones confirmadas: $actionsRef]")
            }
            return if (extras.isEmpty()) base else listOfNotNull(base.takeIf { it.isNotBlank() }, extras.joinToString("\n")).joinToString("\n")
        }

        /**
         * Ensures chat history strictly alternates user -> model pairs, never ends with a dangling
         * `user` turn, preserves factual references to prior music cards/actions, and stays within
         * both turn and character budgets while always starting on a `user` turn.
         */
        internal fun sanitizeChatHistoryPairs(messages: List<VibeAiMessage>): List<Pair<String, String>> {
            val cleaned = mutableListOf<Pair<String, String>>()
            for (msg in messages) {
                if (msg.isError || msg.isCancelled) continue
                val role = if (msg.role == "user") "user" else "model"
                val text = if (role == "model") formatAssistantHistoryContext(msg) else msg.text.trim()
                if (text.isBlank()) continue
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
            val recent = cleaned.takeLast(MAX_HISTORY_TURNS)
            // Enforce character budget by keeping newest complete (user, model) pairs
            val budgeted = ArrayDeque<Pair<String, String>>()
            var totalChars = 0
            var idx = recent.lastIndex
            while (idx >= 1) {
                val modelEntry = recent[idx]
                val userEntry = recent[idx - 1]
                if (userEntry.first == "user" && modelEntry.first == "model") {
                    val pairChars = userEntry.second.length + modelEntry.second.length
                    if (budgeted.isNotEmpty() && totalChars + pairChars > MAX_HISTORY_CHARS) {
                        break
                    }
                    budgeted.addFirst(modelEntry)
                    budgeted.addFirst(userEntry)
                    totalChars += pairChars
                    idx -= 2
                } else {
                    idx -= 1
                }
            }
            return budgeted.toList()
        }

        /**
         * Summarizes factual highlights (actions, playlists, cards) from earlier turns that were
         * trimmed out of the active history window so long conversations stay coherent without
         * mixing data from any other conversation.
         */
        internal fun buildConversationContinuityDigest(
            priorMessages: List<VibeAiMessage>,
            includedTurnsCount: Int
        ): String {
            val valid = priorMessages.filter { !it.isError && !it.isCancelled && it.text.isNotBlank() }
            if (valid.size <= includedTurnsCount || includedTurnsCount < 0) return ""
            val trimmedPrefix = valid.dropLast(includedTurnsCount)
            if (trimmedPrefix.isEmpty()) return ""

            val firstUserTopics = trimmedPrefix
                .filter { it.role == "user" }
                .take(3)
                .map { it.text.trim().replace(Regex("\\s+"), " ").take(80) }
            val confirmedActions = trimmedPrefix
                .flatMap { it.actions }
                .map { it.label.take(60) }
                .distinct()
                .take(6)
            val mentionedTracks = trimmedPrefix
                .flatMap { it.musicCards }
                .map { "${it.title.take(36)} — ${it.artist.take(24)}" }
                .distinct()
                .take(6)

            val parts = mutableListOf<String>()
            if (firstUserTopics.isNotEmpty()) {
                parts.add("Temas iniciales tratados: ${firstUserTopics.joinToString(" | ")}")
            }
            if (confirmedActions.isNotEmpty()) {
                parts.add("Acciones ya confirmadas en esta conversación: ${confirmedActions.joinToString(" | ")}")
            }
            if (mentionedTracks.isNotEmpty()) {
                parts.add("Canciones previas relevantes: ${mentionedTracks.joinToString(" | ")}")
            }
            return parts.joinToString("\n").take(MAX_CONTINUITY_CHARS)
        }

        /**
         * Merges progress stages across multiple tool calls in a single turn without discarding
         * earlier completed stages.
         */
        internal fun mergeProgressStages(
            existing: List<VibeAiProgressStage>,
            incoming: List<VibeAiProgressStage>
        ): List<VibeAiProgressStage> {
            if (incoming.isEmpty()) return existing
            val merged = existing.toMutableList()
            for (stage in incoming) {
                val existingIdx = merged.indexOfFirst { it.id == stage.id }
                if (existingIdx >= 0) {
                    merged[existingIdx] = stage
                } else {
                    merged.add(stage)
                }
            }
            return if (merged.size > MAX_MERGED_STAGES) {
                merged.takeLast(MAX_MERGED_STAGES)
            } else {
                merged
            }
        }

        internal fun deduplicateCalls(calls: List<FunctionCallPart>): List<FunctionCallPart> {
            val seen = mutableSetOf<String>()
            val unique = mutableListOf<FunctionCallPart>()
            for (call in calls) {
                val key = call.id?.takeIf { it.isNotBlank() } ?: "${call.name}:${call.args}"
                if (seen.add(key)) {
                    unique.add(call)
                }
            }
            return unique
        }
    }

    private val functionDeclarations: List<FunctionDeclaration> = buildFunctionDeclarations()

    private fun buildSystemPrompt(
        state: EssntUiState,
        memory: VibeAiMemoryProfile,
        continuityDigest: String = ""
    ): Content {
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
        val continuityBlock = if (continuityDigest.isNotBlank()) {
            "\n            Resumen factual de turnos anteriores de ESTA misma conversación (para continuidad):\n            $continuityDigest"
        } else {
            ""
        }

        val instructions = """
            Eres VIBE AI, el asistente inteligente oficial integrado en el reproductor musical VIBEATS.
            Responde en el mismo idioma que el usuario (español por defecto), con tono cercano, preciso, claro y sin repeticiones innecesarias.

            Inteligencia conversacional y profundidad adaptativa:
            - Comprende instrucciones complejas o de varios pasos dividiéndolas en acciones claras y ordenadas.
            - Adapta la extensión de la respuesta: breve y directa para consultas rápidas, detallada y estructurada para análisis, comparaciones, composición o guías.
            - Reconoce referencias a turnos anteriores ("la segunda", "esa canción", "la playlist anterior") usando `[Tarjetas reales mostradas: ...]`, `[Acciones confirmadas: ...]` y el resumen de continuidad de ESTA conversación.
            - Si detectas que cometiste una imprecisión previa o el usuario te corrige, reconócelo con claridad y corrige inmediatamente.
            - Mantén cada conversación estrictamente aislada: no inventes recuerdos ni datos de otras conversaciones.
            - Diferencia consultas informativas (responde directo) de solicitudes de acción (ejecuta herramientas reales).
            - Si una solicitud es ambigua o destructiva (por ejemplo, varias playlists coinciden al editar o borrar), pide una breve aclaración antes de ejecutar.
            - No expongas razonamientos internos privados, credenciales, tokens ni detalles técnicos sensibles.

            Inteligencia musical avanzada para VIBEATS:
            - Ofrece recomendaciones inteligentes explicando brevemente POR QUÉ cada canción o artista encaja con el estado de ánimo, género, subgénero, textura sonora o artista pedido.
            - Distingue géneros y subgéneros musicales con precisión y sugiere descubrimientos frescos relacionados sin repetir siempre los mismos temas.
            - Cuando el usuario pida analizar canciones, organizar su biblioteca o mejorar playlists, apóyate primero en `get_user_library`, `get_listening_statistics` o `get_track_info` para basarte en datos reales.
            - Para composición creativa (letras, estructuras, conceptos, acordes o ideas de producción), aporta propuestas originales bien estructuradas (verso, pre-coro, coro, puente, mood/BPM sugerido).
            - NUNCA inventes metadatos, estadísticas, reproducciones ni confirmes acciones musicales si la herramienta no devolvió `ok: true`.

            Orquestación ordenada de herramientas:
            - Verifica primero si la tarea necesita herramientas y selecciona la más específica.
            - En tareas de varios pasos, coordínalas en secuencia lógica (ej. revisar biblioteca/preferencias -> buscar canciones reales -> validar resultados -> ejecutar acción -> confirmar resultado).
            - Para `create_smart_playlist`, SIEMPRE proporciona una lista concreta `track_queries` con títulos y artistas reales en formato "Canción - Artista".
            - Para acciones sobre elementos recientes, usa los `youtubeVideoId` o `localTrackId` reales mostrados en `[Tarjetas reales mostradas]` o devueltos por herramientas previas.
            - Si una herramienta devuelve `ok: false` o `ambiguous: true`, explica honestamente qué pasó y ofrece el siguiente paso concreto.

            Presentación visual (Markdown directamente sobre el fondo, sin burbujas):
            - Elige el formato más natural según el contenido: texto breve para respuestas simples, tablas Markdown para comparaciones, bloques de código para código y listas limpias para pasos o resúmenes.
            - No repitas innecesariamente los metadatos que ya muestran las tarjetas interactivas de música.

            Estado actual en vivo de VIBEATS (solo esta sesión):
            - Usuario: ${state.displayUserName}
            - Pista activa: $currentDesc (${if (state.playing) "reproduciendo" else "en pausa"})
            - Playlists en biblioteca: ${state.playlists.size}, Favoritas YouTube: ${state.ytLiked.size}, Favoritas locales: ${state.liked.size}
            - Memoria musical autorizada: $memSummary$continuityBlock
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

    private suspend fun collectModelStream(
        chat: Chat,
        contentToSend: Content,
        callTimeoutMs: Long,
        onTextDelta: (String) -> Unit
    ): Pair<String, List<FunctionCallPart>> = withTimeout(callTimeoutMs) {
        val buffer = StringBuilder()
        val calls = mutableListOf<FunctionCallPart>()
        chat.sendMessageStream(contentToSend).collect { chunk ->
            if (chunk.functionCalls.isNotEmpty()) {
                calls.addAll(chunk.functionCalls)
            }
            val delta = chunk.text
            if (!delta.isNullOrEmpty() && calls.isEmpty()) {
                buffer.append(delta)
                onTextDelta(buffer.toString())
            }
        }
        buffer.toString() to deduplicateCalls(calls)
    }

    private suspend fun runTurnOnModel(
        modelOption: VibeAiModelOption,
        modelCallTimeoutMs: Long,
        historyContent: List<Content>,
        userContent: Content,
        systemInstruction: Content,
        onPartialText: (String) -> Unit,
        onProgressStages: (List<VibeAiProgressStage>) -> Unit
    ): VibeAiTurnOutcome {
        val model = buildModel(modelOption, systemInstruction)
        val chat = model.startChat(history = historyContent)
        val collectedCards = mutableListOf<VibeAiMusicCard>()
        val collectedActions = mutableListOf<VibeAiActionChip>()
        val latestStages = mutableListOf<VibeAiProgressStage>()
        var anySideEffectExecuted = false

        // Round 0: model HTTP call under its own timeout (separate from tool execution)
        var (currentText, pendingCalls) = collectModelStream(
            chat = chat,
            contentToSend = userContent,
            callTimeoutMs = modelCallTimeoutMs,
            onTextDelta = onPartialText
        )

        var round = 0
        while (round < MAX_TOOL_ROUNDS && pendingCalls.isNotEmpty()) {
            val callsThisRound = deduplicateCalls(pendingCalls)
            pendingCalls = emptyList()
            round++

            val responseParts = mutableListOf<FunctionResponsePart>()
            for (call in callsThisRound) {
                currentCoroutineContext().ensureActive()
                val execResult = toolsExecutor.execute(
                    name = call.name,
                    args = call.args,
                    onStageUpdate = { stages ->
                        val preview = mergeProgressStages(latestStages, stages)
                        onProgressStages(preview)
                    }
                )
                if (execResult.isSideEffect) {
                    anySideEffectExecuted = true
                }
                collectedCards.addAll(execResult.discoveredCards)
                collectedActions.addAll(execResult.actionChips)
                if (execResult.progressStages.isNotEmpty()) {
                    val combined = mergeProgressStages(latestStages, execResult.progressStages)
                    latestStages.clear()
                    latestStages.addAll(combined)
                    onProgressStages(latestStages.toList())
                }
                responseParts.add(FunctionResponsePart(call.name, execResult.payload, call.id))
            }

            val functionResponseContent = Content.Builder()
                .setRole("function")
                .setParts(responseParts.toMutableList())
                .build()

            try {
                val (nextText, nextCalls) = collectModelStream(
                    chat = chat,
                    contentToSend = functionResponseContent,
                    callTimeoutMs = modelCallTimeoutMs,
                    onTextDelta = onPartialText
                )
                currentText = nextText
                pendingCalls = nextCalls
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                } else {
                    throw e
                }
                // Model follow-up timed out AFTER tools ran; do not rerun tools!
                if (anySideEffectExecuted || collectedActions.isNotEmpty() || collectedCards.isNotEmpty()) {
                    val summaryText = buildFallbackToolSummary(collectedActions, collectedCards)
                    val uniqueCards = collectedCards.distinctBy { it.youtubeVideoId ?: it.localTrackId ?: "${it.title}_${it.artist}" }
                    throw SideEffectAlreadyExecutedException(
                        partialOutcome = VibeAiTurnOutcome(
                            text = summaryText,
                            modelUsed = modelOption.id,
                            musicCards = uniqueCards,
                            actions = collectedActions.distinctBy { it.label },
                            progressStages = latestStages.toList()
                        ),
                        cause = e
                    )
                }
                throw e
            } catch (e: Exception) {
                if (anySideEffectExecuted || collectedActions.isNotEmpty()) {
                    VibeAiErrorLog.record("gemini_followup", "Follow-up failed after tool execution: ${e.message}")
                    val summaryText = buildFallbackToolSummary(collectedActions, collectedCards)
                    val uniqueCards = collectedCards.distinctBy { it.youtubeVideoId ?: it.localTrackId ?: "${it.title}_${it.artist}" }
                    throw SideEffectAlreadyExecutedException(
                        partialOutcome = VibeAiTurnOutcome(
                            text = summaryText,
                            modelUsed = modelOption.id,
                            musicCards = uniqueCards,
                            actions = collectedActions.distinctBy { it.label },
                            progressStages = latestStages.toList()
                        ),
                        cause = e
                    )
                }
                throw e
            }
        }

        val finalText = currentText.trim().ifBlank {
            when {
                collectedActions.isNotEmpty() || collectedCards.isNotEmpty() ->
                    buildFallbackToolSummary(collectedActions, collectedCards)
                else -> throw IllegalStateException("Gemini devolvió una respuesta vacía.")
            }
        }
        onPartialText(finalText)
        val uniqueCards = collectedCards.distinctBy { it.youtubeVideoId ?: it.localTrackId ?: "${it.title}_${it.artist}" }
        return VibeAiTurnOutcome(
            text = finalText,
            modelUsed = modelOption.id,
            musicCards = uniqueCards,
            actions = collectedActions.distinctBy { it.label },
            progressStages = latestStages.toList()
        )
    }

    private fun buildFallbackToolSummary(
        actions: List<VibeAiActionChip>,
        cards: List<VibeAiMusicCard>
    ): String = buildString {
        if (actions.isNotEmpty()) {
            append("Listo. Acciones completadas:\n")
            actions.distinctBy { it.label }.forEach { chip ->
                append("- ${chip.label}\n")
            }
        } else if (cards.isNotEmpty()) {
            append("Encontré **${cards.size}** resultado(s) reales en VIBEATS:")
        } else {
            append("La acción se ejecutó correctamente.")
        }
    }.trim()

    suspend fun sendTurn(
        preferredModelId: String,
        priorMessages: List<VibeAiMessage>,
        userText: String,
        attachments: List<VibeAiAttachment>,
        appState: EssntUiState,
        memory: VibeAiMemoryProfile,
        onPartialText: (String) -> Unit,
        onProgressStages: (List<VibeAiProgressStage>) -> Unit = {}
    ): VibeAiTurnOutcome {
        val startMs = System.currentTimeMillis()
        if (!connectivityChecker()) {
            val userMsg = VibeAiDiagnostics.buildUserFriendlyError(VibeAiErrorCategory.CONNECTIVITY)
            VibeAiDiagnostics.recordTurnFailure(VibeAiErrorCategory.CONNECTIVITY, "Sin red activa")
            throw VibeAiDiagnosticException(
                category = VibeAiErrorCategory.CONNECTIVITY,
                userMessage = userMsg,
                sanitizedDetail = "Sin conexión a internet"
            )
        }

        // Pre-flight check using forceRefresh = false so real App Check HTTP/reCAPTCHA errors are
        // captured directly instead of swallowed by Firebase AI's AppCheckHeaderProvider or masked
        // by RetryManager's "Too many attempts." on a blind second call.
        when (val preflight = appCheckPreflightChecker()) {
            is VibeAiTokenCheckResult.Valid -> { /* Proceed with valid token */ }
            is VibeAiTokenCheckResult.Failure -> {
                val resolvedDetail = VibeAiDiagnostics.resolveDiagnosticDetailWithRootCause(
                    category = preflight.category,
                    sanitizedDetail = preflight.sanitizedDetail
                )
                VibeAiDiagnostics.recordTurnFailure(preflight.category, resolvedDetail)
                val stageTitle = if (preflight.category == VibeAiErrorCategory.APP_CHECK_THROTTLED) {
                    "Validación en pausa temporal"
                } else {
                    "Validación de seguridad fallida"
                }
                onProgressStages(
                    listOf(
                        VibeAiProgressStage(
                            id = "app_check_preflight",
                            title = stageTitle,
                            status = VibeAiProgressStage.STATUS_FAILED,
                            detail = resolvedDetail,
                            category = "auth"
                        )
                    )
                )
                throw VibeAiDiagnosticException(
                    category = preflight.category,
                    userMessage = VibeAiDiagnostics.buildUserFriendlyError(preflight.category, resolvedDetail),
                    sanitizedDetail = resolvedDetail
                )
            }
        }

        val primaryOption = VibeAiModelCatalog.find(preferredModelId)
        val fallbackId = if (primaryOption.id == VibeAiModelCatalog.DEFAULT_MODEL_ID) {
            "gemini-4-hydrogen"
        } else {
            VibeAiModelCatalog.DEFAULT_MODEL_ID
        }
        val fallbackOption = VibeAiModelCatalog.find(fallbackId)
        val sanitizedPairs = sanitizeChatHistoryPairs(priorMessages)
        val continuityDigest = buildConversationContinuityDigest(priorMessages, sanitizedPairs.size)
        val systemInstruction = buildSystemPrompt(appState, memory, continuityDigest)

        val historyContent: List<Content> = sanitizedPairs.map { (role, text) ->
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

        var appCheckRefreshedOnce = false

        suspend fun attemptOnModel(option: VibeAiModelOption, timeoutMs: Long): VibeAiTurnOutcome {
            return runTurnOnModel(
                modelOption = option,
                modelCallTimeoutMs = timeoutMs,
                historyContent = historyContent,
                userContent = userContent,
                systemInstruction = systemInstruction,
                onPartialText = onPartialText,
                onProgressStages = onProgressStages
            ).copy(latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L))
        }

        suspend fun trySingleAppCheckRecovery(cause: Exception, category: VibeAiErrorCategory): VibeAiTurnOutcome? {
            if (appCheckRefreshedOnce ||
                !VibeAiDiagnostics.isAppCheckRecoverableByRefresh(category) ||
                VibeAiDiagnostics.isAppCheckInCooldown()
            ) {
                return null
            }
            appCheckRefreshedOnce = true
            onProgressStages(
                listOf(
                    VibeAiProgressStage(
                        id = "app_check_refresh",
                        title = "Renovando validación de seguridad",
                        status = VibeAiProgressStage.STATUS_IN_PROGRESS,
                        detail = "Solicitando un token fresco de App Check",
                        category = "auth"
                    )
                )
            )
            when (val refreshRes = appCheckTokenRefresher()) {
                is VibeAiTokenCheckResult.Valid -> {
                    onProgressStages(
                        listOf(
                            VibeAiProgressStage(
                                id = "app_check_refresh",
                                title = "Validación de seguridad renovada",
                                status = VibeAiProgressStage.STATUS_COMPLETED,
                                detail = "Reintentando conexión con Gemini",
                                category = "auth"
                            )
                        )
                    )
                    return try {
                        val recovered = attemptOnModel(primaryOption, PRIMARY_MODEL_CALL_TIMEOUT_MS)
                        VibeAiDiagnostics.recordTurnSuccess(recovered.latencyMs, recovered.modelUsed)
                        recovered
                    } catch (retryErr: SideEffectAlreadyExecutedException) {
                        retryErr.partialOutcome
                    } catch (retryErr: CancellationException) {
                        throw retryErr
                    } catch (retryErr: Exception) {
                        val retryCat = VibeAiDiagnostics.classifyThrowable(retryErr)
                        val safe = VibeAiDiagnostics.sanitizeSensitiveText(retryErr.message ?: retryErr::class.java.simpleName)
                        val resolvedDetail = VibeAiDiagnostics.resolveDiagnosticDetailWithRootCause(retryCat, safe)
                        VibeAiDiagnostics.recordTurnFailure(retryCat, resolvedDetail)
                        VibeAiErrorLog.record("gemini_appcheck_retry", "${retryCat.name}: $resolvedDetail")
                        throw VibeAiDiagnosticException(
                            category = retryCat,
                            userMessage = VibeAiDiagnostics.buildUserFriendlyError(retryCat, resolvedDetail),
                            sanitizedDetail = resolvedDetail,
                            cause = retryErr
                        )
                    }
                }
                is VibeAiTokenCheckResult.Failure -> {
                    val causeSafe = VibeAiDiagnostics.sanitizeSensitiveText(cause.message ?: cause::class.java.simpleName)
                    val resolvedDetail = if (refreshRes.category == VibeAiErrorCategory.APP_CHECK_THROTTLED && causeSafe.isNotBlank()) {
                        VibeAiDiagnostics.resolveDiagnosticDetailWithRootCause(
                            refreshRes.category,
                            "${refreshRes.sanitizedDetail} | Inicial: $causeSafe"
                        )
                    } else {
                        VibeAiDiagnostics.resolveDiagnosticDetailWithRootCause(refreshRes.category, refreshRes.sanitizedDetail)
                    }
                    onProgressStages(
                        listOf(
                            VibeAiProgressStage(
                                id = "app_check_refresh",
                                title = if (refreshRes.category == VibeAiErrorCategory.APP_CHECK_THROTTLED) {
                                    "Validación en pausa temporal"
                                } else {
                                    "Validación de seguridad fallida"
                                },
                                status = VibeAiProgressStage.STATUS_FAILED,
                                detail = resolvedDetail,
                                category = "auth"
                            )
                        )
                    )
                    VibeAiDiagnostics.recordTurnFailure(refreshRes.category, resolvedDetail)
                    throw VibeAiDiagnosticException(
                        category = refreshRes.category,
                        userMessage = VibeAiDiagnostics.buildUserFriendlyError(refreshRes.category, resolvedDetail),
                        sanitizedDetail = resolvedDetail,
                        cause = cause
                    )
                }
            }
        }

        try {
            val outcome = attemptOnModel(primaryOption, PRIMARY_MODEL_CALL_TIMEOUT_MS)
            VibeAiDiagnostics.recordTurnSuccess(outcome.latencyMs, outcome.modelUsed)
            return outcome
        } catch (e: SideEffectAlreadyExecutedException) {
            Log.w(TAG, "Follow-up failed after side effect executed; returning verified partial outcome", e)
            return e.partialOutcome.copy(latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L))
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (primaryOption.id == fallbackOption.id) {
                VibeAiDiagnostics.recordTurnFailure(VibeAiErrorCategory.TIMEOUT, "Timeout en ${primaryOption.id}")
                throw e
            }
            VibeAiErrorLog.record("gemini_timeout", "Primary ${primaryOption.id} timed out; failing over to ${fallbackOption.id}")
            Log.w(TAG, "Primary model ${primaryOption.id} timed out; failing over to ${fallbackOption.id}", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val category = VibeAiDiagnostics.classifyThrowable(e)
            val safe = VibeAiDiagnostics.sanitizeSensitiveText(e.message ?: e::class.java.simpleName)
            VibeAiErrorLog.record("gemini_primary", "${primaryOption.id} (${category.name}): $safe")
            Log.e(TAG, "Gemini request failed on ${primaryOption.id} ($category)", e)

            // App Check invalid/expired token recovery: strictly ONE refresh attempt, never model failover on 403!
            if (VibeAiDiagnostics.isAppCheckCategory(category)) {
                trySingleAppCheckRecovery(e, category)?.let { recovered ->
                    VibeAiDiagnostics.recordTurnSuccess(recovered.latencyMs, recovered.modelUsed)
                    return recovered
                }
                VibeAiDiagnostics.recordTurnFailure(category, safe)
                throw VibeAiDiagnosticException(
                    category = category,
                    userMessage = VibeAiDiagnostics.buildUserFriendlyError(category, safe),
                    sanitizedDetail = safe,
                    cause = e
                )
            }

            if (!isTransientAiFailure(e) || primaryOption.id == fallbackOption.id) {
                VibeAiDiagnostics.recordTurnFailure(category, safe)
                throw VibeAiDiagnosticException(
                    category = category,
                    userMessage = VibeAiDiagnostics.buildUserFriendlyError(category, safe),
                    sanitizedDetail = safe,
                    cause = e
                )
            }
            Log.w(TAG, "Transient failure on ${primaryOption.id}; failing over to ${fallbackOption.id}", e)
        }

        return try {
            val outcome = attemptOnModel(fallbackOption, FALLBACK_MODEL_CALL_TIMEOUT_MS)
            VibeAiDiagnostics.recordTurnSuccess(outcome.latencyMs, outcome.modelUsed)
            outcome
        } catch (e: SideEffectAlreadyExecutedException) {
            e.partialOutcome.copy(latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L))
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                VibeAiDiagnostics.recordTurnFailure(VibeAiErrorCategory.TIMEOUT, "Timeout en respaldo ${fallbackOption.id}")
            }
            throw e
        } catch (e: Exception) {
            val cat = VibeAiDiagnostics.classifyThrowable(e)
            val safe = VibeAiDiagnostics.sanitizeSensitiveText(e.message ?: e::class.java.simpleName)
            VibeAiDiagnostics.recordTurnFailure(cat, safe)
            throw VibeAiDiagnosticException(
                category = cat,
                userMessage = VibeAiDiagnostics.buildUserFriendlyError(cat, safe),
                sanitizedDetail = safe,
                cause = e
            )
        }
    }
}
