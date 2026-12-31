package com.example.vibeai

import android.content.Context
import android.graphics.Bitmap
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

/**
 * Isolated domain models and persistent storage for VIBE AI.
 * Stored exclusively in `filesDir/vibe_ai_store.json` without touching Store.kt schemas.
 */

enum class VibeAiTab(val label: String) {
    HOME("Inicio"),
    EXPLORE("Explorar"),
    HISTORY("Historial"),
    SETTINGS("Ajustes")
}

enum class VibeAiScreenMode {
    MAIN_TABS,
    CONVERSATION,
    VOICE
}

enum class VibeAiVoiceState(val statusLabel: String) {
    IDLE("Listo para escuchar"),
    LISTENING("Escuchando..."),
    PROCESSING("Procesando..."),
    SPEAKING("Hablando..."),
    PAUSED("En pausa"),
    ERROR("Error de conexión")
}

enum class VibeAiAttachmentKind(val label: String) {
    FILE("Archivo"),
    CAMERA("Cámara"),
    GALLERY("Galería"),
    DRIVE("Drive"),
    YOUTUBE("YouTube"),
    LINK("Enlace"),
    DOCUMENT("Documento")
}

enum class VibeAiThinkingMode {
    MINIMAL,
    LOW
}

data class VibeAiModelOption(
    val id: String,
    val displayName: String,
    val badge: String,
    val description: String,
    val thinkingBudget: Int,
    val thinkingMode: VibeAiThinkingMode
)

object VibeAiModelCatalog {
    const val DEFAULT_MODEL_ID = "gemini-3.5-flash-lite"

    val models: List<VibeAiModelOption> = listOf(
        VibeAiModelOption(
            id = "gemini-3.5-flash-lite",
            displayName = "Gemini 3.5 Flash-Lite",
            badge = "Objetivo · Veloz",
            description = "Modelo oficial rápido y conversacional de baja latencia",
            thinkingBudget = 0,
            thinkingMode = VibeAiThinkingMode.MINIMAL
        ),
        VibeAiModelOption(
            id = "gemini-4-hydrogen",
            displayName = "Gemini 4 Hydrogen",
            badge = "Profundo · Multimodal",
            description = "Mayor razonamiento general, análisis visual y playlists complejas",
            thinkingBudget = 512,
            thinkingMode = VibeAiThinkingMode.LOW
        ),
        VibeAiModelOption(
            id = "gemini-3.8-flash",
            displayName = "Gemini 3.8 Flash",
            badge = "Equilibrado",
            description = "Balance versátil para música, herramientas y respuestas largas",
            thinkingBudget = 512,
            thinkingMode = VibeAiThinkingMode.LOW
        )
    )

    fun find(modelId: String): VibeAiModelOption =
        models.firstOrNull { it.id == modelId } ?: models.first()
}

data class VibeAiMoodPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val prompt: String
)

object VibeAiMoodCatalog {
    val moods: List<VibeAiMoodPreset> = listOf(
        VibeAiMoodPreset(
            id = "energetic",
            title = "Energético",
            subtitle = "Ritmo alto y beats intensos",
            prompt = "Crea una playlist de 8 canciones con vibra energética e intensa y reprodúcela."
        ),
        VibeAiMoodPreset(
            id = "calm",
            title = "Tranquilo",
            subtitle = "Lo-fi, acústico y suave",
            prompt = "Recomiéndame 6 canciones tranquilas para relajarme ahora mismo."
        ),
        VibeAiMoodPreset(
            id = "romantic",
            title = "Romántico",
            subtitle = "Melodías cálidas e íntimas",
            prompt = "Arma una sesión romántica especial con canciones reales y agrégalas a una playlist nueva."
        ),
        VibeAiMoodPreset(
            id = "night",
            title = "Nocturno",
            subtitle = "Late night drive y synth",
            prompt = "Quiero música nocturna atmosférica para manejar de noche; busca temas y muéstramelos."
        ),
        VibeAiMoodPreset(
            id = "focus",
            title = "Concentración",
            subtitle = "Sin distracciones para estudiar",
            prompt = "Crea una playlist llamada Enfoque Profundo con 6 temas instrumentales o lo-fi."
        ),
        VibeAiMoodPreset(
            id = "workout",
            title = "Entrenamiento",
            subtitle = "Cardio, gimnasio y fuerza",
            prompt = "Busca 8 canciones potentes para entrenar fuerte hoy y pon la primera en cola."
        ),
        VibeAiMoodPreset(
            id = "travel",
            title = "Viajes",
            subtitle = "Roadtrip y carretera abierta",
            prompt = "Recomienda 6 canciones perfectas para un viaje por ruta con buenas vibras."
        ),
        VibeAiMoodPreset(
            id = "discovery",
            title = "Descubrimiento",
            subtitle = "Artistas frescos según mi gusto",
            prompt = "Analiza mi biblioteca y estadísticas reales y descúbreme 6 canciones nuevas afines."
        )
    )
}

@Serializable
data class VibeAiAttachment(
    val id: String = UUID.randomUUID().toString(),
    val kind: VibeAiAttachmentKind,
    val displayName: String,
    val subtitle: String = "",
    val mimeType: String? = null,
    val textContent: String? = null,
    val url: String? = null,
    val youtubeVideoId: String? = null,
    @Transient val bitmap: Bitmap? = null
)

@Serializable
data class VibeAiMusicCard(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val artist: String,
    val album: String = "Sencillo",
    val coverUrl: String? = null,
    val localTrackId: String? = null,
    val youtubeVideoId: String? = null,
    val durationSec: Int = 0
)

@Serializable
data class VibeAiActionChip(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val category: String = "action"
)

@Serializable
data class VibeAiProgressStage(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val status: String = STATUS_PENDING, // "pending", "in_progress", "completed", "failed"
    val detail: String = "",
    val category: String = "general" // "search", "playlist", "playback", "library", "analysis", "memory", "nav", "auth"
) {
    companion object {
        const val STATUS_PENDING = "pending"
        const val STATUS_IN_PROGRESS = "in_progress"
        const val STATUS_COMPLETED = "completed"
        const val STATUS_FAILED = "failed"
    }
}

@Serializable
data class VibeAiMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: String, // "user" or "assistant"
    val text: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val attachments: List<VibeAiAttachment> = emptyList(),
    val musicCards: List<VibeAiMusicCard> = emptyList(),
    val actions: List<VibeAiActionChip> = emptyList(),
    val progressStages: List<VibeAiProgressStage> = emptyList(),
    val isError: Boolean = false,
    val isCancelled: Boolean = false,
    val retryPrompt: String? = null,
    val errorDetail: String? = null,
    val errorCategory: String? = null,
    val modelUsed: String? = null
)

@Serializable
data class VibeAiConversation(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Nueva conversación",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
    val modelId: String = VibeAiModelCatalog.DEFAULT_MODEL_ID,
    val messages: List<VibeAiMessage> = emptyList()
)

@Serializable
data class VibeAiMemoryProfile(
    val enabled: Boolean = true,
    val favoriteArtists: List<String> = emptyList(),
    val favoriteGenres: List<String> = emptyList(),
    val moodPreferences: List<String> = emptyList(),
    val customNotes: List<String> = emptyList(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Serializable
data class VibeAiPersistedState(
    val selectedModelId: String = VibeAiModelCatalog.DEFAULT_MODEL_ID,
    val autoSpeakRepliesInVoiceMode: Boolean = true,
    val voiceLanguageTag: String = "es-ES",
    val memory: VibeAiMemoryProfile = VibeAiMemoryProfile(),
    val conversations: List<VibeAiConversation> = emptyList()
)

data class VibeAiErrorEntry(
    val timestampMs: Long = System.currentTimeMillis(),
    val source: String,
    val message: String
)

/**
 * Thread-safe bounded ring buffer for technical diagnostics inside VIBE AI (never stores secrets).
 */
object VibeAiErrorLog {
    private const val MAX_ENTRIES = 40
    private val entries = ArrayDeque<VibeAiErrorEntry>()

    @Synchronized
    fun record(source: String, message: String) {
        val safeMsg = VibeAiDiagnostics.sanitizeSensitiveText(message, maxLen = 280)
        if (entries.size >= MAX_ENTRIES) {
            entries.removeFirst()
        }
        entries.addLast(VibeAiErrorEntry(source = source, message = safeMsg))
    }

    @Synchronized
    fun snapshot(): List<VibeAiErrorEntry> = entries.toList().reversed()

    @Synchronized
    fun clear() {
        entries.clear()
    }
}

object VibeAiStorage {
    private const val FILE_NAME = "vibe_ai_store.json"
    private const val BACKUP_FILE_NAME = "vibe_ai_store.json.bak"
    private const val TEMP_FILE_NAME = "vibe_ai_store.json.tmp"
    private val codec = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
        isLenient = true
    }

    fun decode(raw: String): VibeAiPersistedState? = runCatching {
        if (raw.isBlank()) null else codec.decodeFromString<VibeAiPersistedState>(raw)
    }.getOrNull()

    fun encode(data: VibeAiPersistedState): String = codec.encodeToString(data)

    fun load(context: Context): VibeAiPersistedState {
        val primary = File(context.filesDir, FILE_NAME)
        val backup = File(context.filesDir, BACKUP_FILE_NAME)
        if (primary.exists()) {
            val decoded = runCatching { decode(primary.readText()) }.getOrNull()
            if (decoded != null) return decoded
            VibeAiErrorLog.record("storage", "Primary store JSON corrupted; attempting backup recovery.")
        }
        if (backup.exists()) {
            val recovered = runCatching { decode(backup.readText()) }.getOrNull()
            if (recovered != null) return recovered
            VibeAiErrorLog.record("storage", "Backup store JSON also unreadable; starting clean.")
        }
        return VibeAiPersistedState()
    }

    fun save(context: Context, data: VibeAiPersistedState) {
        runCatching {
            val dir = context.filesDir
            val primary = File(dir, FILE_NAME)
            val backup = File(dir, BACKUP_FILE_NAME)
            val tmp = File(dir, TEMP_FILE_NAME)
            val payload = encode(data)
            tmp.writeText(payload)
            if (primary.exists()) {
                runCatching { primary.copyTo(backup, overwrite = true) }
            }
            if (!tmp.renameTo(primary)) {
                primary.writeText(payload)
                tmp.delete()
            }
        }.onFailure { err ->
            VibeAiErrorLog.record("storage", "Failed to persist store: ${err.message}")
        }
    }

    fun encodeForShare(conversation: VibeAiConversation): String {
        val sb = StringBuilder()
        sb.append("VIBE AI · ${conversation.title}\n")
        sb.append("========================\n\n")
        conversation.messages.forEach { msg ->
            val who = if (msg.role == "user") "Tú" else "VIBE AI"
            sb.append("$who:\n${msg.text}\n\n")
        }
        return sb.toString().trim()
    }
}
