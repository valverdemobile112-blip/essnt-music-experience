package com.example.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

/**
 * Strongly-typed, persistent configuration models for VIBEATS 13.5.0 Ultimate Settings System.
 * Stored as JSON payloads under well-known keys inside `PersistedState.settings` so all
 * existing persistence, Firestore/local migrations, and safe backups remain 100% compatible.
 */

@Serializable
data class EqBandSpec(
    val index: Int,
    val freqHz: Int,
    val label: String
)

@Serializable
data class EqPresetDefinition(
    val id: String,
    val name: String,
    val category: String = "Sistema",
    val isCustom: Boolean = false,
    val bandsDb: List<Float>, // 7 bands in dB (-12f..+12f)
    val preampDb: Float = 0f
)

@Serializable
data class EqualizerStateConfig(
    val enabled: Boolean = true,
    val activePresetId: String = "flat",
    val bandsDb: List<Float> = listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f),
    val preampDb: Float = 0f,
    val stereoBalance: Float = 0f, // -1.0 (Izquierda) .. 0.0 (Centro) .. +1.0 (Derecha)
    val antiClipping: Boolean = true,
    val normalizeLoudness: Boolean = true,
    val customPresets: List<EqPresetDefinition> = emptyList()
)

enum class GestureDirection(val id: String, val title: String, val defaultAction: String) {
    SWIPE_RIGHT("swipe_right", "Deslizar a la derecha", "play_next"),
    SWIPE_LEFT("swipe_left", "Deslizar a la izquierda", "remove_or_add"),
    SWIPE_UP("swipe_up", "Deslizar hacia arriba", "open_queue"),
    SWIPE_DOWN("swipe_down", "Deslizar hacia abajo", "collapse_player"),
    COVER_HORIZONTAL("cover_horizontal", "Deslizar portada horizontalmente", "change_track")
}

data class GestureActionOption(
    val id: String,
    val label: String,
    val detail: String
)

@Serializable
data class GestureRuleConfig(
    val id: String,
    val title: String,
    val description: String,
    val enabled: Boolean = true,
    val action: String = "none",
    val sensitivity: Float = 1.0f, // 0.5f .. 1.5f
    val minDistanceDp: Int = 72,   // 36 .. 140
    val visualFeedback: Boolean = true,
    val hapticFeedback: Boolean = true,
    val applyToRows: Boolean = true,
    val applyToQueue: Boolean = true,
    val applyToCards: Boolean = true
)

@Serializable
data class GesturesManagerConfig(
    val masterEnabled: Boolean = true,
    val rules: List<GestureRuleConfig> = GesturesDefaults.defaultRules()
)

@Serializable
data class RegisteredDeviceRecord(
    val id: String,
    val customName: String,
    val manufacturer: String,
    val model: String,
    val osVersion: String,
    val sdkInt: Int,
    val appVersion: String,
    val versionCode: Int,
    val registeredAtMs: Long,
    val lastActiveAtMs: Long,
    val isCurrentDevice: Boolean = false,
    val isAuthorized: Boolean = true
)

@Serializable
data class AppStorageBreakdown(
    val downloadsBytes: Long = 0L,
    val lyricsCacheBytes: Long = 0L,
    val imageCacheBytes: Long = 0L,
    val tempFilesBytes: Long = 0L,
    val appDataBytes: Long = 0L,
    val totalBytes: Long = 0L
)

object EqPresetsCatalog {
    const val SETTINGS_KEY_EQ_CONFIG = "calidad.eqConfigJson"
    const val MIN_GAIN_DB = -12f
    const val MAX_GAIN_DB = 12f

    val bands: List<EqBandSpec> = listOf(
        EqBandSpec(0, 60, "60 Hz"),
        EqBandSpec(1, 150, "150 Hz"),
        EqBandSpec(2, 400, "400 Hz"),
        EqBandSpec(3, 1000, "1 kHz"),
        EqBandSpec(4, 2400, "2.4 kHz"),
        EqBandSpec(5, 6000, "6 kHz"),
        EqBandSpec(6, 15000, "15 kHz")
    )

    val builtInPresets: List<EqPresetDefinition> = listOf(
        EqPresetDefinition("flat", "Flat", "Referencia", bandsDb = listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f)),
        EqPresetDefinition("bass_boost", "Bass Boost", "Graves", bandsDb = listOf(6.5f, 5.0f, 2.0f, 0f, 0.5f, 1.0f, 1.5f)),
        EqPresetDefinition("deep_bass", "Deep Bass", "Graves", bandsDb = listOf(9.0f, 6.5f, 2.5f, -0.5f, 0f, 1.0f, 1.0f)),
        EqPresetDefinition("hip_hop", "Hip-Hop", "Urbano", bandsDb = listOf(6.0f, 4.5f, 1.0f, -1.0f, 1.5f, 2.5f, 3.0f)),
        EqPresetDefinition("trap", "Trap", "Urbano", bandsDb = listOf(8.5f, 5.5f, 0.5f, -1.5f, 1.5f, 4.0f, 4.5f)),
        EqPresetDefinition("reggaeton", "Reggaetón", "Urbano", bandsDb = listOf(7.0f, 5.5f, 1.5f, 0.5f, 2.0f, 3.0f, 2.5f)),
        EqPresetDefinition("urbano", "Urbano", "Urbano", bandsDb = listOf(5.5f, 4.0f, 1.5f, 1.0f, 2.5f, 3.0f, 2.0f)),
        EqPresetDefinition("pop", "Pop", "Moderno", bandsDb = listOf(2.0f, 1.0f, -0.5f, 1.5f, 3.5f, 3.0f, 2.0f)),
        EqPresetDefinition("rock", "Rock", "Instrumentos", bandsDb = listOf(4.5f, 3.0f, -1.5f, 0.5f, 2.5f, 4.5f, 4.0f)),
        EqPresetDefinition("electronic", "Electronic", "Moderno", bandsDb = listOf(6.0f, 4.5f, -1.0f, 0.5f, 2.0f, 4.5f, 5.5f)),
        EqPresetDefinition("vocal", "Vocal", "Voz", bandsDb = listOf(-2.5f, -1.0f, 2.5f, 5.0f, 4.5f, 2.0f, 0.5f)),
        EqPresetDefinition("acoustic", "Acoustic", "Instrumentos", bandsDb = listOf(2.5f, 1.5f, 1.0f, 1.5f, 3.0f, 3.5f, 2.5f)),
        EqPresetDefinition("classical", "Classical", "Instrumentos", bandsDb = listOf(3.0f, 1.5f, 0f, 0f, 1.5f, 3.0f, 4.0f)),
        EqPresetDefinition("treble_boost", "Treble Boost", "Brillo", bandsDb = listOf(-1.0f, -0.5f, 0f, 1.5f, 4.0f, 6.5f, 8.0f)),
        EqPresetDefinition("club", "Club", "Moderno", bandsDb = listOf(6.5f, 4.5f, 0f, 1.0f, 3.0f, 4.0f, 4.5f))
    )

    private val codec = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun clampBands(bands: List<Float>): List<Float> {
        return List(7) { idx ->
            val v = bands.getOrElse(idx) { 0f }
            val safe = if (v.isFinite()) v else 0f
            ((safe * 2f).roundToInt() / 2f).coerceIn(MIN_GAIN_DB, MAX_GAIN_DB)
        }
    }

    fun resolveLegacyPresetId(legacyId: String): String = when (legacyId.lowercase()) {
        "bass" -> "bass_boost"
        "flat", "" -> "flat"
        else -> legacyId
    }

    fun resolveBandsForPreset(presetId: String, customPresets: List<EqPresetDefinition>): EqPresetDefinition? {
        val normalized = resolveLegacyPresetId(presetId)
        return (builtInPresets + customPresets).firstOrNull { it.id == normalized }
    }

    fun decode(rawJson: String?, legacyPresetKey: String, normalizeDefault: Boolean): EqualizerStateConfig {
        if (!rawJson.isNullOrBlank()) {
            val parsed = runCatching { codec.decodeFromString<EqualizerStateConfig>(rawJson) }.getOrNull()
            if (parsed != null) {
                return parsed.copy(
                    bandsDb = clampBands(parsed.bandsDb),
                    preampDb = parsed.preampDb.coerceIn(MIN_GAIN_DB, MAX_GAIN_DB),
                    stereoBalance = parsed.stereoBalance.coerceIn(-1f, 1f),
                    customPresets = parsed.customPresets.map {
                        it.copy(
                            isCustom = true,
                            bandsDb = clampBands(it.bandsDb),
                            preampDb = it.preampDb.coerceIn(MIN_GAIN_DB, MAX_GAIN_DB)
                        )
                    }
                )
            }
        }
        val legacyMapped = resolveLegacyPresetId(legacyPresetKey)
        val preset = builtInPresets.firstOrNull { it.id == legacyMapped } ?: builtInPresets.first()
        return EqualizerStateConfig(
            enabled = true,
            activePresetId = preset.id,
            bandsDb = preset.bandsDb,
            preampDb = preset.preampDb,
            stereoBalance = 0f,
            antiClipping = true,
            normalizeLoudness = normalizeDefault,
            customPresets = emptyList()
        )
    }

    fun encode(config: EqualizerStateConfig): String = codec.encodeToString(
        config.copy(
            bandsDb = clampBands(config.bandsDb),
            preampDb = config.preampDb.coerceIn(MIN_GAIN_DB, MAX_GAIN_DB),
            stereoBalance = config.stereoBalance.coerceIn(-1f, 1f)
        )
    )
}

object GesturesDefaults {
    const val SETTINGS_KEY_GESTURES_CONFIG = "gestos.managerConfigJson"
    private val codec = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val availableActions: Map<String, List<GestureActionOption>> = mapOf(
        GestureDirection.SWIPE_RIGHT.id to listOf(
            GestureActionOption("play_next", "Reproducir a continuación", "Inserta la canción justo después de la actual"),
            GestureActionOption("add_queue", "Añadir al final de la cola", "Envía la pista al final de la reproducción"),
            GestureActionOption("toggle_like", "Marcar / quitar Me gusta", "Guarda o quita la canción de tus favoritas"),
            GestureActionOption("open_menu", "Abrir opciones", "Muestra el menú completo de acciones"),
            GestureActionOption("none", "Sin acción", "No ejecutar acción al deslizar")
        ),
        GestureDirection.SWIPE_LEFT.id to listOf(
            GestureActionOption("remove_or_add", "Eliminar o añadir a lista", "Quita en cola/playlist; en otras vistas añade"),
            GestureActionOption("add_playlist", "Añadir a playlist", "Abre el selector de playlists"),
            GestureActionOption("play_next", "Reproducir a continuación", "Inserta justo después de la pista actual"),
            GestureActionOption("toggle_like", "Marcar / quitar Me gusta", "Alterna favorito rápidamente"),
            GestureActionOption("none", "Sin acción", "No ejecutar acción al deslizar")
        ),
        GestureDirection.SWIPE_UP.id to listOf(
            GestureActionOption("open_queue", "Abrir cola de reproducción", "Muestra las próximas canciones"),
            GestureActionOption("open_lyrics", "Abrir letras sincronizadas", "Muestra la letra de la canción actual"),
            GestureActionOption("open_player", "Expandir reproductor", "Abre el reproductor a pantalla completa"),
            GestureActionOption("none", "Sin acción", "Desactivado en desplazamiento vertical")
        ),
        GestureDirection.SWIPE_DOWN.id to listOf(
            GestureActionOption("collapse_player", "Minimizar reproductor", "Cierra el reproductor hacia el minirreproductor"),
            GestureActionOption("dismiss_sheet", "Cerrar panel activo", "Oculta modales o paneles emergentes"),
            GestureActionOption("pause_playback", "Pausar reproducción", "Detiene la música con un gesto rápido"),
            GestureActionOption("none", "Sin acción", "Desactivado")
        ),
        GestureDirection.COVER_HORIZONTAL.id to listOf(
            GestureActionOption("change_track", "Cambiar de canción", "Pasa a la anterior o siguiente sobre la portada"),
            GestureActionOption("seek_10s", "Saltar ±10 segundos", "Adelanta o retrocede 10 s en la pista"),
            GestureActionOption("none", "Desactivado", "Bloquea el deslizamiento sobre la carátula")
        )
    )

    fun defaultRule(id: String): GestureRuleConfig = when (id) {
        GestureDirection.SWIPE_RIGHT.id -> GestureRuleConfig(
            id = id,
            title = "Deslizar derecha en listas",
            description = "Gesto horizontal de izquierda a derecha en filas de canciones",
            enabled = true,
            action = "play_next",
            sensitivity = 1.0f,
            minDistanceDp = 72,
            visualFeedback = true,
            hapticFeedback = true,
            applyToRows = true,
            applyToQueue = true,
            applyToCards = false
        )
        GestureDirection.SWIPE_LEFT.id -> GestureRuleConfig(
            id = id,
            title = "Deslizar izquierda en listas",
            description = "Gesto horizontal de derecha a izquierda en playlists, cola y búsquedas",
            enabled = true,
            action = "remove_or_add",
            sensitivity = 1.0f,
            minDistanceDp = 72,
            visualFeedback = true,
            hapticFeedback = true,
            applyToRows = true,
            applyToQueue = true,
            applyToCards = false
        )
        GestureDirection.SWIPE_UP.id -> GestureRuleConfig(
            id = id,
            title = "Deslizar hacia arriba",
            description = "Gesto vertical ascendente en minirreproductor y controles",
            enabled = true,
            action = "open_queue",
            sensitivity = 1.0f,
            minDistanceDp = 64,
            visualFeedback = true,
            hapticFeedback = true,
            applyToRows = false,
            applyToQueue = true,
            applyToCards = true
        )
        GestureDirection.SWIPE_DOWN.id -> GestureRuleConfig(
            id = id,
            title = "Deslizar hacia abajo",
            description = "Gesto descendente para minimizar el reproductor o cerrar vistas",
            enabled = true,
            action = "collapse_player",
            sensitivity = 1.0f,
            minDistanceDp = 80,
            visualFeedback = true,
            hapticFeedback = false,
            applyToRows = false,
            applyToQueue = true,
            applyToCards = true
        )
        else -> GestureRuleConfig(
            id = GestureDirection.COVER_HORIZONTAL.id,
            title = "Deslizar carátula en reproductor",
            description = "Gesto sobre la portada principal para navegar entre canciones",
            enabled = true,
            action = "change_track",
            sensitivity = 1.0f,
            minDistanceDp = 88,
            visualFeedback = true,
            hapticFeedback = true,
            applyToRows = false,
            applyToQueue = false,
            applyToCards = true
        )
    }

    fun defaultRules(): List<GestureRuleConfig> = listOf(
        defaultRule(GestureDirection.SWIPE_RIGHT.id),
        defaultRule(GestureDirection.SWIPE_LEFT.id),
        defaultRule(GestureDirection.SWIPE_UP.id),
        defaultRule(GestureDirection.SWIPE_DOWN.id),
        defaultRule(GestureDirection.COVER_HORIZONTAL.id)
    )

    fun decode(
        rawJson: String?,
        legacySwipeRight: Boolean,
        legacySwipeLeft: Boolean,
        legacyCoverSwipe: Boolean,
        legacyHaptics: Boolean
    ): GesturesManagerConfig {
        if (!rawJson.isNullOrBlank()) {
            val parsed = runCatching { codec.decodeFromString<GesturesManagerConfig>(rawJson) }.getOrNull()
            if (parsed != null) {
                val byId = parsed.rules.associateBy { it.id }
                val merged = defaultRules().map { def ->
                    val r = byId[def.id] ?: def
                    r.copy(
                        sensitivity = r.sensitivity.coerceIn(0.5f, 1.5f),
                        minDistanceDp = r.minDistanceDp.coerceIn(36, 140)
                    )
                }
                return parsed.copy(rules = merged)
            }
        }
        return GesturesManagerConfig(
            masterEnabled = true,
            rules = defaultRules().map { r ->
                when (r.id) {
                    GestureDirection.SWIPE_RIGHT.id -> r.copy(enabled = legacySwipeRight, hapticFeedback = legacyHaptics)
                    GestureDirection.SWIPE_LEFT.id -> r.copy(enabled = legacySwipeLeft, hapticFeedback = legacyHaptics)
                    GestureDirection.COVER_HORIZONTAL.id -> r.copy(enabled = legacyCoverSwipe, hapticFeedback = legacyHaptics)
                    else -> r.copy(hapticFeedback = legacyHaptics)
                }
            }
        )
    }

    fun encode(config: GesturesManagerConfig): String = codec.encodeToString(config)

    fun actionLabelFor(gestureId: String, actionId: String): String {
        return availableActions[gestureId]?.firstOrNull { it.id == actionId }?.label ?: "Sin acción"
    }
}

object DevicesRegistryCodec {
    const val SETTINGS_KEY_DEVICES_JSON = "dispositivos.registeredDevicesJson"
    const val SETTINGS_KEY_CURRENT_DEVICE_ID = "dispositivos.currentDeviceId"
    private val codec = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun decode(rawJson: String?): List<RegisteredDeviceRecord> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching { codec.decodeFromString<List<RegisteredDeviceRecord>>(rawJson) }
            .getOrDefault(emptyList())
    }

    fun encode(list: List<RegisteredDeviceRecord>): String = codec.encodeToString(list)
}
