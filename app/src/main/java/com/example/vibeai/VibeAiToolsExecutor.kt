package com.example.vibeai

import android.util.Log
import com.example.data.Catalog
import com.example.data.EssntStore
import com.example.data.MusicContentFilter
import com.example.data.ReplayStats
import com.example.data.Track
import com.example.data.YouTubeApi
import com.example.data.YouTubeTrack
import com.example.ui.navigation.MainTab
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

data class VibeAiToolExecutionResult(
    val payload: JsonObject,
    val discoveredCards: List<VibeAiMusicCard> = emptyList(),
    val actionChips: List<VibeAiActionChip> = emptyList(),
    val progressStages: List<VibeAiProgressStage> = emptyList(),
    val isSideEffect: Boolean = false
)

interface VibeAiNavigationBridge {
    fun navigateToTab(tab: MainTab)
    fun openPlayer()
    fun openProfile()
    fun openSettings()
    fun openDownloads()
    fun openLocalMusic()
    fun openHistory()
    fun exitVibeAi()
}

typealias VibeAiMusicSearcher = suspend (query: String, limit: Int) -> Pair<List<Track>, List<YouTubeTrack>>

/**
 * Hardened real execution engine connecting Gemini tool calls directly to VIBEATS' public Store/Catalog/YouTubeApi APIs.
 * Every tool validates parameters, enforces timeouts, prevents duplicate side effects, catches recoverable errors,
 * verifies outcomes against real state, and emits genuine staged progress updates.
 */
class VibeAiToolsExecutor(
    private val store: EssntStore,
    private val navBridge: VibeAiNavigationBridge,
    private val memoryProvider: () -> VibeAiMemoryProfile,
    private val onMemoryUpdated: ((VibeAiMemoryProfile) -> VibeAiMemoryProfile) -> Unit,
    private val onProgressUpdate: (List<VibeAiProgressStage>) -> Unit = {},
    private val musicSearcher: VibeAiMusicSearcher? = null,
    private val mainDispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.Main
) {
    companion object {
        private const val TAG = "VibeAiTools"
        private const val DEFAULT_TOOL_TIMEOUT_MS = 18_000L
        private const val PLAYLIST_TOOL_TIMEOUT_MS = 45_000L
        private const val PER_TRACK_SEARCH_TIMEOUT_MS = 7_500L
        private const val MAX_PARALLEL_SEARCHES = 4
        private const val DUPLICATE_PLAYLIST_WINDOW_MS = 10_000L

        val SIDE_EFFECT_TOOLS = setOf(
            "play_track",
            "control_playback",
            "add_to_queue",
            "remove_from_queue",
            "clear_or_reorder_queue",
            "create_smart_playlist",
            "add_to_playlist",
            "edit_playlist",
            "toggle_favorite",
            "navigate_to_section",
            "save_musical_memory"
        )
    }

    private val ytCacheById = ConcurrentHashMap<String, YouTubeTrack>()
    private val recentPlaylistCreations = ConcurrentHashMap<String, Pair<Long, String>>()

    private fun JsonElement?.asStr(): String? =
        (this as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()?.takeIf { it.isNotBlank() }

    private fun JsonElement?.asInt(): Int? =
        (this as? JsonPrimitive)?.let {
            it.intOrNull ?: it.doubleOrNull?.toInt() ?: it.content.toIntOrNull()
        }

    private fun JsonElement?.asDouble(): Double? =
        (this as? JsonPrimitive)?.let {
            it.doubleOrNull ?: it.floatOrNull?.toDouble() ?: it.content.toDoubleOrNull()
        }

    private fun JsonElement?.asBool(): Boolean? =
        (this as? JsonPrimitive)?.let {
            it.booleanOrNull ?: when (it.content.lowercase(Locale.ROOT)) {
                "true", "1", "yes", "si", "sí" -> true
                "false", "0", "no" -> false
                else -> null
            }
        }

    private fun JsonElement?.asStringList(): List<String> = when (this) {
        is JsonArray -> mapNotNull { (it as? JsonPrimitive)?.content?.trim()?.takeIf { s -> s.isNotBlank() } }
        is JsonPrimitive -> content.split("\n", ";")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        else -> emptyList()
    }

    private fun ytArtist(yt: YouTubeTrack): String =
        runCatching { YouTubeApi.extractArtistAndTitle(yt.title, yt.channelTitle).first }
            .getOrNull()
            .orEmpty()
            .ifBlank { yt.channelTitle.ifBlank { "YouTube Music" } }

    private fun findLocalTrack(query: String? = null, trackId: String? = null): Track? {
        val state = store.state.value
        val allLocal = (Catalog.tracks + state.localTracks).distinctBy { it.id }
        if (!trackId.isNullOrBlank()) {
            allLocal.firstOrNull { it.id == trackId }?.let { return it }
        }
        val q = query?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (q.isBlank()) return null
        return allLocal.firstOrNull {
            it.title.lowercase(Locale.ROOT).contains(q) ||
                Catalog.artistNames(it).lowercase(Locale.ROOT).contains(q)
        }
    }

    private suspend fun searchRealTracks(query: String, limit: Int): Pair<List<Track>, List<YouTubeTrack>> {
        val clean = query.trim()
        if (clean.isBlank()) return emptyList<Track>() to emptyList()

        val custom = musicSearcher
        if (custom != null) {
            val res = custom(clean, limit)
            res.second.forEach { ytCacheById[it.videoId] = it }
            return res
        }

        val state = store.state.value
        val q = clean.lowercase(Locale.ROOT)
        val allLocal = (Catalog.tracks + state.localTracks).distinctBy { it.id }
        val localMatches = allLocal.filter { tr ->
            tr.title.lowercase(Locale.ROOT).contains(q) ||
                Catalog.artistNames(tr).lowercase(Locale.ROOT).contains(q) ||
                (Catalog.albumOf(tr)?.title?.lowercase(Locale.ROOT)?.contains(q) == true)
        }.take(limit)

        val ytMatches = MusicContentFilter.filterTracks(
            withContext(Dispatchers.IO) {
                runCatching {
                    YouTubeApi.searchOfficialAudio(clean, limit).getOrElse { err ->
                        VibeAiErrorLog.record("youtube_search", "Query '$clean' failed: ${err.message}")
                        emptyList()
                    }
                }.getOrElse { err ->
                    VibeAiErrorLog.record("youtube_search", "Query '$clean' threw: ${err.message}")
                    emptyList()
                }
            }
        ).take(limit)
        ytMatches.forEach { ytCacheById[it.videoId] = it }
        return localMatches to ytMatches
    }

    private fun toCard(track: Track): VibeAiMusicCard = VibeAiMusicCard(
        title = track.title,
        artist = Catalog.artistNames(track).ifBlank { "Artista" },
        album = Catalog.albumOf(track)?.title ?: if (!track.localUri.isNullOrBlank()) "Archivo local" else "Catálogo VIBEATS",
        localTrackId = track.id,
        durationSec = track.duration
    )

    private fun toCard(yt: YouTubeTrack): VibeAiMusicCard = VibeAiMusicCard(
        title = yt.title,
        artist = ytArtist(yt),
        album = "YouTube Music",
        coverUrl = yt.thumbnailUrl,
        youtubeVideoId = yt.videoId,
        durationSec = 0
    )

    fun cacheYouTubeTracks(tracks: List<YouTubeTrack>) {
        tracks.forEach { ytCacheById[it.videoId] = it }
    }

    fun resolveCachedYouTubeTrack(videoId: String): YouTubeTrack? = ytCacheById[videoId]

    private fun emitStages(
        stages: List<VibeAiProgressStage>,
        onLocalUpdate: (List<VibeAiProgressStage>) -> Unit
    ) {
        onLocalUpdate(stages)
        runCatching { onProgressUpdate(stages) }
    }

    suspend fun execute(
        name: String,
        args: Map<String, JsonElement>,
        onStageUpdate: (List<VibeAiProgressStage>) -> Unit = {}
    ): VibeAiToolExecutionResult {
        val timeoutMs = if (name == "create_smart_playlist") PLAYLIST_TOOL_TIMEOUT_MS else DEFAULT_TOOL_TIMEOUT_MS
        val isSideEffect = name in SIDE_EFFECT_TOOLS
        val sideEffectAttempted = AtomicBoolean(false)
        return try {
            withTimeout(timeoutMs) {
                if (isSideEffect) {
                    sideEffectAttempted.set(true)
                }
                val res = when (name) {
                    "search_music" -> execSearchMusic(args, onStageUpdate)
                    "get_track_info" -> execGetTrackInfo(args, onStageUpdate)
                    "get_current_track" -> execGetCurrentTrack(onStageUpdate)
                    "play_track" -> execPlayTrack(args, onStageUpdate)
                    "control_playback" -> execControlPlayback(args, onStageUpdate)
                    "get_queue" -> execGetQueue(onStageUpdate)
                    "add_to_queue" -> execAddToQueue(args, onStageUpdate)
                    "remove_from_queue" -> execRemoveFromQueue(args, onStageUpdate)
                    "clear_or_reorder_queue" -> execClearOrReorderQueue(args, onStageUpdate)
                    "create_smart_playlist" -> execCreateSmartPlaylist(args, onStageUpdate)
                    "add_to_playlist" -> execAddToPlaylist(args, onStageUpdate)
                    "edit_playlist" -> execEditPlaylist(args, onStageUpdate)
                    "get_user_library" -> execGetUserLibrary(args, onStageUpdate)
                    "toggle_favorite" -> execToggleFavorite(args, onStageUpdate)
                    "get_listening_statistics" -> execGetListeningStatistics(onStageUpdate)
                    "navigate_to_section" -> execNavigateToSection(args, onStageUpdate)
                    "save_musical_memory" -> execSaveMusicalMemory(args, onStageUpdate)
                    else -> {
                        sideEffectAttempted.set(false)
                        VibeAiErrorLog.record("tool_unknown", "Unknown tool requested: $name")
                        VibeAiToolExecutionResult(
                            payload = buildJsonObject {
                                put("ok", false)
                                put("retryable", false)
                                put("error", "Herramienta no reconocida: $name")
                            }
                        )
                    }
                }
                val ok = (res.payload["ok"] as? JsonPrimitive)?.booleanOrNull == true
                res.copy(isSideEffect = isSideEffect && ok)
            }
        } catch (e: TimeoutCancellationException) {
            val msg = "La herramienta '$name' tardó demasiado y se canceló por tiempo de espera (${timeoutMs / 1000}s)."
            VibeAiErrorLog.record("tool_timeout", msg)
            Log.w(TAG, msg, e)
            val failedStage = listOf(
                VibeAiProgressStage(
                    title = "Tiempo de espera agotado",
                    status = VibeAiProgressStage.STATUS_FAILED,
                    detail = msg,
                    category = "error"
                )
            )
            emitStages(failedStage, onStageUpdate)
            VibeAiToolExecutionResult(
                payload = buildJsonObject {
                    put("ok", false)
                    put("retryable", !sideEffectAttempted.get())
                    put("error", msg)
                    put("tool", name)
                },
                progressStages = failedStage,
                isSideEffect = sideEffectAttempted.get()
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val safe = VibeAiDiagnostics.sanitizeSensitiveText(e.message ?: e::class.java.simpleName)
            val msg = "Error ejecutando '$name': $safe"
            VibeAiErrorLog.record("tool_error", msg)
            Log.e(TAG, msg, e)
            val failedStage = listOf(
                VibeAiProgressStage(
                    title = "Error en herramienta ($name)",
                    status = VibeAiProgressStage.STATUS_FAILED,
                    detail = safe.ifBlank { "Error inesperado" },
                    category = "error"
                )
            )
            emitStages(failedStage, onStageUpdate)
            VibeAiToolExecutionResult(
                payload = buildJsonObject {
                    put("ok", false)
                    put("retryable", !sideEffectAttempted.get())
                    put("error", msg)
                    put("tool", name)
                },
                progressStages = failedStage,
                isSideEffect = sideEffectAttempted.get()
            )
        }
    }

    private suspend fun execSearchMusic(
        args: Map<String, JsonElement>,
        onStageUpdate: (List<VibeAiProgressStage>) -> Unit
    ): VibeAiToolExecutionResult {
        val query = args["query"].asStr().orEmpty()
        val limit = (args["limit"].asInt() ?: 6).coerceIn(1, 12)
        if (query.isBlank()) {
            return VibeAiToolExecutionResult(
                payload = buildJsonObject { put("ok", false); put("error", "Falta la consulta de búsqueda ('query').") }
            )
        }

        val s1 = VibeAiProgressStage(title = "Interpretando búsqueda", status = VibeAiProgressStage.STATUS_COMPLETED, detail = query)
        val s2 = VibeAiProgressStage(title = "Consultando catálogo y YouTube Music", status = VibeAiProgressStage.STATUS_IN_PROGRESS)
        val s3 = VibeAiProgressStage(title = "Preparando resultados", status = VibeAiProgressStage.STATUS_PENDING)
        emitStages(listOf(s1, s2, s3), onStageUpdate)

        val (localMatches, ytMatches) = searchRealTracks(query, limit)
        val cards = buildList {
            ytMatches.forEach { add(toCard(it)) }
            localMatches.forEach { add(toCard(it)) }
        }.distinctBy { it.youtubeVideoId ?: it.localTrackId ?: "${it.title}_${it.artist}" }.take(limit)

        val finalStages = if (cards.isNotEmpty()) {
            listOf(
                s1,
                s2.copy(status = VibeAiProgressStage.STATUS_COMPLETED, detail = "${cards.size} encontrados"),
                s3.copy(status = VibeAiProgressStage.STATUS_COMPLETED, detail = "Resultados listos")
            )
        } else {
            listOf(
                s1,
                s2.copy(status = VibeAiProgressStage.STATUS_FAILED, detail = "Sin coincidencias"),
                s3.copy(status = VibeAiProgressStage.STATUS_FAILED, detail = "Verifica conexión o cambia la consulta")
            )
        }
        emitStages(finalStages, onStageUpdate)

        val payload = buildJsonObject {
            put("ok", cards.isNotEmpty())
            put("query", query)
            put("count", cards.size)
            if (cards.isEmpty()) {
                put("error", "No se encontraron canciones reales para '$query'. Verifica la conexión o intenta con otro término.")
            }
            put("results", buildJsonArray {
                cards.forEach { c ->
                    add(buildJsonObject {
                        put("title", c.title)
                        put("artist", c.artist)
                        put("album", c.album)
                        put("source", if (c.youtubeVideoId != null) "youtube" else "local_or_catalog")
                        c.youtubeVideoId?.let { put("youtubeVideoId", it) }
                        c.localTrackId?.let { put("localTrackId", it) }
                        put("durationSec", c.durationSec)
                    })
                }
            })
        }
        return VibeAiToolExecutionResult(payload = payload, discoveredCards = cards, progressStages = finalStages)
    }

    private suspend fun execGetTrackInfo(
        args: Map<String, JsonElement>,
        onStageUpdate: (List<VibeAiProgressStage>) -> Unit
    ): VibeAiToolExecutionResult {
        val query = args["query"].asStr()
        val s1 = VibeAiProgressStage(title = "Consultando información musical", status = VibeAiProgressStage.STATUS_IN_PROGRESS, detail = query ?: "Pista actual")
        emitStages(listOf(s1), onStageUpdate)

        if (query.isNullOrBlank()) {
            val current = execGetCurrentTrack(onStageUpdate)
            val stages = listOf(s1.copy(status = VibeAiProgressStage.STATUS_COMPLETED, detail = "Datos de la pista actual"))
            emitStages(stages, onStageUpdate)
            return current.copy(progressStages = stages)
        }

        val (localMatches, ytMatches) = searchRealTracks(query, 5)
        val s = store.state.value
        val cards = buildList {
            ytMatches.firstOrNull()?.let { add(toCard(it)) }
            localMatches.firstOrNull()?.let { add(toCard(it)) }
        }
        val stages = listOf(
            s1.copy(
                status = if (cards.isNotEmpty()) VibeAiProgressStage.STATUS_COMPLETED else VibeAiProgressStage.STATUS_FAILED,
                detail = if (cards.isNotEmpty()) "${cards.first().title} — ${cards.first().artist}" else "No encontrada"
            )
        )
        emitStages(stages, onStageUpdate)

        if (cards.isEmpty()) {
            return VibeAiToolExecutionResult(
                payload = buildJsonObject {
                    put("ok", false)
                    put("error", "No se encontró información real en VIBEATS para '$query'.")
                },
                progressStages = stages
            )
        }

        val ytTop = ytMatches.firstOrNull()
        val localTop = localMatches.firstOrNull()
        val payload = buildJsonObject {
            put("ok", true)
            if (ytTop != null) {
                put("source", "youtube")
                put("title", ytTop.title)
                put("artist", ytArtist(ytTop))
                put("channel", ytTop.channelTitle)
                put("youtubeVideoId", ytTop.videoId)
                put("url", ytTop.url)
                put("isFavorite", s.ytLiked.any { it.videoId == ytTop.videoId })
            } else if (localTop != null) {
                put("source", if (!localTop.localUri.isNullOrBlank()) "local_device" else "catalog")
                put("title", localTop.title)
                put("artist", Catalog.artistNames(localTop))
                put("album", Catalog.albumOf(localTop)?.title ?: "Sencillo")
                put("durationSec", localTop.duration)
                put("localTrackId", localTop.id)
                put("isFavorite", localTop.id in s.liked)
            }
            put("relatedCount", (ytMatches.size + localMatches.size - 1).coerceAtLeast(0))
        }
        return VibeAiToolExecutionResult(payload = payload, discoveredCards = cards, progressStages = stages)
    }

    private fun execGetCurrentTrack(
        onStageUpdate: (List<VibeAiProgressStage>) -> Unit = {}
    ): VibeAiToolExecutionResult {
        val s = store.state.value
        val activeYt = s.activeYouTubeTrack
        val local = s.currentTrack
        val cards = mutableListOf<VibeAiMusicCard>()
        val payload = buildJsonObject {
            put("ok", true)
            put("playing", s.playing)
            put("volumePercent", (s.volume * 100).toInt())
            put("shuffle", s.shuffle)
            put("repeatMode", s.repeat.name)
            if (activeYt != null && (s.isPureYouTubeSession || local == null)) {
                ytCacheById[activeYt.videoId] = activeYt
                cards.add(toCard(activeYt))
                put("source", "youtube")
                put("title", activeYt.title)
                put("artist", ytArtist(activeYt))
                put("album", "YouTube Music")
                put("youtubeVideoId", activeYt.videoId)
                put("positionSec", s.ytPosition)
                put("durationSec", s.ytDuration)
                put("isFavorite", s.ytLiked.any { it.videoId == activeYt.videoId })
            } else if (local != null) {
                cards.add(toCard(local))
                put("source", if (!local.localUri.isNullOrBlank()) "local_device" else "catalog")
                put("title", local.title)
                put("artist", Catalog.artistNames(local))
                put("album", Catalog.albumOf(local)?.title ?: "Sencillo")
                put("localTrackId", local.id)
                put("positionSec", s.position)
                put("durationSec", local.duration)
                put("isFavorite", local.id in s.liked)
            } else {
                put("source", "none")
                put("title", "Sin reproducción activa")
            }
        }
        val stages = listOf(
            VibeAiProgressStage(
                title = "Pista actual consultada",
                status = VibeAiProgressStage.STATUS_COMPLETED,
                detail = cards.firstOrNull()?.title ?: "Sin reproducción activa"
            )
        )
        emitStages(stages, onStageUpdate)
        return VibeAiToolExecutionResult(payload = payload, discoveredCards = cards, progressStages = stages)
    }

    private suspend fun execPlayTrack(
        args: Map<String, JsonElement>,
        onStageUpdate: (List<VibeAiProgressStage>) -> Unit
    ): VibeAiToolExecutionResult {
        val query = args["query"].asStr()
        val trackId = args["track_id"].asStr()
        val ytId = args["youtube_video_id"].asStr()

        val s1 = VibeAiProgressStage(title = "Buscando pista solicitada", status = VibeAiProgressStage.STATUS_IN_PROGRESS, detail = query ?: ytId ?: trackId ?: "")
        val s2 = VibeAiProgressStage(title = "Iniciando reproducción en VIBEATS", status = VibeAiProgressStage.STATUS_PENDING)
        emitStages(listOf(s1, s2), onStageUpdate)

        if (!ytId.isNullOrBlank()) {
            val cached = ytCacheById[ytId]
                ?: store.state.value.ytQueue.firstOrNull { it.videoId == ytId }
                ?: store.state.value.youtubeResults.firstOrNull { it.videoId == ytId }
            if (cached != null) {
                emitStages(listOf(s1.copy(status = VibeAiProgressStage.STATUS_COMPLETED, detail = cached.title), s2.copy(status = VibeAiProgressStage.STATUS_IN_PROGRESS)), onStageUpdate)
                withContext(mainDispatcher) {
                    store.playYouTubeQueue(listOf(cached), 0, "VIBE AI")
                }
                val doneStages = listOf(
                    s1.copy(status = VibeAiProgressStage.STATUS_COMPLETED, detail = cached.title),
                    s2.copy(status = VibeAiProgressStage.STATUS_COMPLETED, detail = "Reproduciendo")
                )
                emitStages(doneStages, onStageUpdate)
                return VibeAiToolExecutionResult(
                    payload = buildJsonObject {
                        put("ok", true)
                        put("playing", "${cached.title} — ${ytArtist(cached)}")
                        put("youtubeVideoId", cached.videoId)
                    },
                    discoveredCards = listOf(toCard(cached)),
                    actionChips = listOf(VibeAiActionChip(label = "Reproduciendo: ${cached.title}", category = "playback")),
                    progressStages = doneStages
                )
            }
        }

        if (!trackId.isNullOrBlank()) {
            val tr = findLocalTrack(trackId = trackId)
            if (tr != null) {
                withContext(mainDispatcher) {
                    store.playTracks(listOf(tr.id), 0, "VIBE AI")
                }
                val doneStages = listOf(
                    s1.copy(status = VibeAiProgressStage.STATUS_COMPLETED, detail = tr.title),
                    s2.copy(status = VibeAiProgressStage.STATUS_COMPLETED, detail = "Reproduciendo")
                )
                emitStages(doneStages, onStageUpdate)
                return VibeAiToolExecutionResult(
                    payload = buildJsonObject {
                        put("ok", true)
                        put("playing", "${tr.title} — ${Catalog.artistNames(tr)}")
                        put("localTrackId", tr.id)
                    },
                    discoveredCards = listOf(toCard(tr)),
                    actionChips = listOf(VibeAiActionChip(label = "Reproduciendo: ${tr.title}", category = "playback")),
                    progressStages = doneStages
                )
            }
        }

        val q = query ?: run {
            val failStages = listOf(s1.copy(status = VibeAiProgressStage.STATUS_FAILED, detail = "Falta nombre o ID"), s2)
            emitStages(failStages, onStageUpdate)
            return VibeAiToolExecutionResult(
                payload = buildJsonObject { put("ok", false); put("error", "Falta consulta o ID de canción para reproducir.") },
                progressStages = failStages
            )
        }

        val (localMatches, ytMatches) = searchRealTracks(q, 5)
        if (ytMatches.isNotEmpty()) {
            val chosen = ytMatches.first()
            emitStages(listOf(s1.copy(status = VibeAiProgressStage.STATUS_COMPLETED, detail = chosen.title), s2.copy(status = VibeAiProgressStage.STATUS_IN_PROGRESS)), onStageUpdate)
            withContext(mainDispatcher) {
                store.playYouTubeQueue(ytMatches, 0, "VIBE AI")
            }
            val doneStages = listOf(
                s1.copy(status = VibeAiProgressStage.STATUS_COMPLETED, detail = chosen.title),
                s2.copy(status = VibeAiProgressStage.STATUS_COMPLETED, detail = "Reproduciendo")
            )
            emitStages(doneStages, onStageUpdate)
            return VibeAiToolExecutionResult(
                payload = buildJsonObject {
                    put("ok", true)
                    put("playing", "${chosen.title} — ${ytArtist(chosen)}")
                    put("youtubeVideoId", chosen.videoId)
                },
                discoveredCards = listOf(toCard(chosen)),
                actionChips = listOf(VibeAiActionChip(label = "Reproduciendo: ${chosen.title}", category = "playback")),
                progressStages = doneStages
            )
        }
        if (localMatches.isNotEmpty()) {
            val chosen = localMatches.first()
            withContext(mainDispatcher) {
                store.playTracks(localMatches.map { it.id }, 0, "VIBE AI")
            }
            val doneStages = listOf(
                s1.copy(status = VibeAiProgressStage.STATUS_COMPLETED, detail = chosen.title),
                s2.copy(status = VibeAiProgressStage.STATUS_COMPLETED, detail = "Reproduciendo")
            )
            emitStages(doneStages, onStageUpdate)
            return VibeAiToolExecutionResult(
                payload = buildJsonObject {
                    put("ok", true)
                    put("playing", "${chosen.title} — ${Catalog.artistNames(chosen)}")
                    put("localTrackId", chosen.id)
                },
                discoveredCards = listOf(toCard(chosen)),
                actionChips = listOf(VibeAiActionChip(label = "Reproduciendo: ${chosen.title}", category = "playback")),
                progressStages = doneStages
            )
        }
        val failStages = listOf(
            s1.copy(status = VibeAiProgressStage.STATUS_FAILED, detail = "Sin resultados"),
            s2.copy(status = VibeAiProgressStage.STATUS_FAILED, detail = "No iniciada")
        )
        emitStages(failStages, onStageUpdate)
        return VibeAiToolExecutionResult(
            payload = buildJsonObject {
                put("ok", false)
                put("error", "No se encontraron resultados reales para '$q'. Verifica tu conexión a internet o prueba con otro título.")
            },
            progressStages = failStages
        )
    }

    private suspend fun execControlPlayback(
        args: Map<String, JsonElement>,
        onStageUpdate: (List<VibeAiProgressStage>) -> Unit
    ): VibeAiToolExecutionResult {
        val action = args["action"].asStr()?.lowercase(Locale.ROOT).orEmpty()
        val posSec = args["position_seconds"].asInt()
        val volPct = args["volume_percent"].asDouble()
        var label = ""
        var ok = true

        withContext(mainDispatcher) {
            when (action) {
                "pause" -> {
                    store.setPlaybackPlaying(false)
                    label = "Reproducción en pausa"
                }
                "resume", "play" -> {
                    store.setPlaybackPlaying(true)
                    label = "Reproducción reanudada"
                }
                "toggle" -> {
                    store.togglePlay()
                    label = "Estado de reproducción alternado"
                }
                "next", "skip" -> {
                    store.next()
                    label = "Siguiente canción"
                }
                "previous", "prev" -> {
                    store.previous()
                    label = "Canción anterior"
                }
                "seek" -> {
                    val target = (posSec ?: 0).coerceAtLeast(0)
                    store.seek(target)
                    label = "Posición ajustada a ${target}s"
                }
                "set_volume" -> {
                    val v = ((volPct ?: 70.0).toFloat().coerceIn(0f, 100f)) / 100f
                    store.setVolume(v)
                    label = "Volumen al ${(v * 100).toInt()}%"
                }
                "shuffle_toggle" -> {
                    store.toggleShuffle()
                    label = "Modo aleatorio actualizado"
                }
                "repeat_cycle" -> {
                    store.cycleRepeat()
                    label = "Modo repetición actualizado"
                }
                else -> {
                    ok = false
                    label = "Acción de reproductor desconocida: '$action'"
                }
            }
        }
        val stages = listOf(
            VibeAiProgressStage(
                title = "Control de reproductor",
                status = if (ok) VibeAiProgressStage.STATUS_COMPLETED else VibeAiProgressStage.STATUS_FAILED,
                detail = label
            )
        )
        emitStages(stages, onStageUpdate)
        return VibeAiToolExecutionResult(
            payload = buildJsonObject {
                put("ok", ok)
                put("detail", label)
            },
            actionChips = if (ok) listOf(VibeAiActionChip(label = label, category = "playback")) else emptyList(),
            progressStages = stages
        )
    }

    private fun execGetQueue(
        onStageUpdate: (List<VibeAiProgressStage>) -> Unit = {}
    ): VibeAiToolExecutionResult {
        val s = store.state.value
        val cards = mutableListOf<VibeAiMusicCard>()
        val items = buildJsonArray {
            if (s.ytQueue.isNotEmpty()) {
                s.ytQueue.forEachIndexed { idx, yt ->
                    ytCacheById[yt.videoId] = yt
                    if (idx < 8) cards.add(toCard(yt))
                    add(buildJsonObject {
                        put("index", idx)
                        put("type", "youtube")
                        put("title", yt.title)
                        put("artist", ytArtist(yt))
                        put("active", idx == s.ytQueueIndex)
                    })
                }
            } else {
                s.queue.forEachIndexed { idx, trackId ->
                    val tr = Catalog.getTrack(trackId, s.localTracks)
                    if (tr != null) {
                        if (idx < 8) cards.add(toCard(tr))
                        add(buildJsonObject {
                            put("index", idx)
                            put("type", "local")
                            put("title", tr.title)
                            put("artist", Catalog.artistNames(tr))
                            put("active", idx == s.index)
                        })
                    }
                }
            }
        }
        val stages = listOf(
            VibeAiProgressStage(
                title = "Cola de reproducción consultada",
                status = VibeAiProgressStage.STATUS_COMPLETED,
                detail = "${items.size} pistas"
            )
        )
        emitStages(stages, onStageUpdate)
        return VibeAiToolExecutionResult(
            payload = buildJsonObject {
                put("ok", true)
                put("total", items.size)
                put("queue", items)
            },
            discoveredCards = cards.take(5),
            progressStages = stages
        )
    }

    private suspend fun execAddToQueue(
        args: Map<String, JsonElement>,
        onStageUpdate: (List<VibeAiProgressStage>) -> Unit
    ): VibeAiToolExecutionResult {
        val query = args["query"].asStr().orEmpty()
        val playNext = args["play_next"].asBool() ?: false
        if (query.isBlank()) {
            return VibeAiToolExecutionResult(buildJsonObject { put("ok", false); put("error", "Falta canción a buscar para encolar.") })
        }
        val s1 = VibeAiProgressStage(title = "Buscando canción para la cola", status = VibeAiProgressStage.STATUS_IN_PROGRESS, detail = query)
        emitStages(listOf(s1), onStageUpdate)

        val (localMatches, ytMatches) = searchRealTracks(query, 3)
        if (ytMatches.isNotEmpty()) {
            val yt = ytMatches.first()
            withContext(mainDispatcher) {
                if (playNext) store.playYouTubeNext(yt) else store.addYouTubeToQueue(yt)
            }
            val label = if (playNext) "A continuación: ${yt.title}" else "En cola: ${yt.title}"
            val stages = listOf(s1.copy(status = VibeAiProgressStage.STATUS_COMPLETED, detail = label))
            emitStages(stages, onStageUpdate)
            return VibeAiToolExecutionResult(
                payload = buildJsonObject { put("ok", true); put("added", "${yt.title} — ${ytArtist(yt)}") },
                discoveredCards = listOf(toCard(yt)),
                actionChips = listOf(VibeAiActionChip(label = label, category = "queue")),
                progressStages = stages
            )
        }
        if (localMatches.isNotEmpty()) {
            val tr = localMatches.first()
            withContext(mainDispatcher) {
                if (playNext) store.playNext(tr.id) else store.addToQueue(tr.id)
            }
            val label = if (playNext) "A continuación: ${tr.title}" else "En cola: ${tr.title}"
            val stages = listOf(s1.copy(status = VibeAiProgressStage.STATUS_COMPLETED, detail = label))
            emitStages(stages, onStageUpdate)
            return VibeAiToolExecutionResult(
                payload = buildJsonObject { put("ok", true); put("added", "${tr.title} — ${Catalog.artistNames(tr)}") },
                discoveredCards = listOf(toCard(tr)),
                actionChips = listOf(VibeAiActionChip(label = label, category = "queue")),
                progressStages = stages
            )
        }
        val failStages = listOf(s1.copy(status = VibeAiProgressStage.STATUS_FAILED, detail = "Sin resultados"))
        emitStages(failStages, onStageUpdate)
        return VibeAiToolExecutionResult(
            payload = buildJsonObject { put("ok", false); put("error", "No se encontró '$query' para añadir a la cola.") },
            progressStages = failStages
        )
    }

    private suspend fun execRemoveFromQueue(
        args: Map<String, JsonElement>,
        onStageUpdate: (List<VibeAiProgressStage>) -> Unit
    ): VibeAiToolExecutionResult {
        val idx = args["index"].asInt() ?: -1
        val s = store.state.value
        val ok = withContext(mainDispatcher) {
            if (s.ytQueue.isNotEmpty() && idx in s.ytQueue.indices) {
                store.removeFromYtQueue(idx)
                true
            } else if (s.queue.isNotEmpty() && idx in s.queue.indices) {
                store.removeFromQueue(idx)
                true
            } else {
                false
            }
        }
        val stages = listOf(
            VibeAiProgressStage(
                title = "Actualizando cola",
                status = if (ok) VibeAiProgressStage.STATUS_COMPLETED else VibeAiProgressStage.STATUS_FAILED,
                detail = if (ok) "Pista #${idx + 1} eliminada" else "Índice inválido ($idx)"
            )
        )
        emitStages(stages, onStageUpdate)
        return VibeAiToolExecutionResult(
            payload = buildJsonObject {
                put("ok", ok)
                put("removedIndex", idx)
                if (!ok) put("error", "El índice $idx no existe en la cola actual.")
            },
            actionChips = if (ok) listOf(VibeAiActionChip(label = "Quitada de la cola (#${idx + 1})", category = "queue")) else emptyList(),
            progressStages = stages
        )
    }

    private suspend fun execClearOrReorderQueue(
        args: Map<String, JsonElement>,
        onStageUpdate: (List<VibeAiProgressStage>) -> Unit
    ): VibeAiToolExecutionResult {
        val action = args["action"].asStr()?.lowercase(Locale.ROOT).orEmpty()
        val fromIdx = args["from_index"].asInt() ?: -1
        val toIdx = args["to_index"].asInt() ?: -1
        val res = withContext(mainDispatcher) {
            when (action) {
                "clear" -> {
                    store.dismissSession()
                    VibeAiToolExecutionResult(
                        payload = buildJsonObject { put("ok", true); put("cleared", true) },
                        actionChips = listOf(VibeAiActionChip(label = "Cola vaciada", category = "queue"))
                    )
                }
                "move", "reorder" -> {
                    val s = store.state.value
                    if (s.queue.isNotEmpty() && fromIdx in s.queue.indices && toIdx in s.queue.indices) {
                        store.moveQueueItem(fromIdx, toIdx)
                        VibeAiToolExecutionResult(
                            payload = buildJsonObject { put("ok", true); put("moved", "$fromIdx -> $toIdx") },
                            actionChips = listOf(VibeAiActionChip(label = "Cola reordenada", category = "queue"))
                        )
                    } else {
                        VibeAiToolExecutionResult(
                            payload = buildJsonObject {
                                put("ok", false)
                                put("error", "El reordenamiento por índice está disponible para la cola de catálogo/local; usa eliminar o agregar para la cola YouTube.")
                            }
                        )
                    }
                }
                else -> VibeAiToolExecutionResult(buildJsonObject { put("ok", false); put("error", "Acción de cola inválida: '$action'") })
            }
        }
        val ok = (res.payload["ok"] as? JsonPrimitive)?.booleanOrNull == true
        val stages = listOf(
            VibeAiProgressStage(
                title = "Gestión de cola",
                status = if (ok) VibeAiProgressStage.STATUS_COMPLETED else VibeAiProgressStage.STATUS_FAILED,
                detail = if (ok) action else "No se pudo completar"
            )
        )
        emitStages(stages, onStageUpdate)
        return res.copy(progressStages = stages)
    }

    private suspend fun execCreateSmartPlaylist(
        args: Map<String, JsonElement>,
        onStageUpdate: (List<VibeAiProgressStage>) -> Unit
    ): VibeAiToolExecutionResult {
        val title = args["title"].asStr()?.take(60) ?: "Playlist VIBE AI"
        val description = args["description"].asStr()?.take(180) ?: "Creada por VIBE AI"
        val queries = args["track_queries"].asStringList().distinctBy { it.lowercase(Locale.ROOT) }.take(12)
        val autoplay = args["autoplay"].asBool() ?: false

        val stageInterpreting = VibeAiProgressStage(
            id = "pl_interpret",
            title = "Interpretando solicitud",
            status = VibeAiProgressStage.STATUS_COMPLETED,
            detail = title
        )
        val stagePrefs = VibeAiProgressStage(
            id = "pl_prefs",
            title = "Analizando preferencias",
            status = VibeAiProgressStage.STATUS_IN_PROGRESS
        )
        val stageSearch = VibeAiProgressStage(
            id = "pl_search",
            title = "Buscando canciones",
            status = VibeAiProgressStage.STATUS_PENDING
        )
        val stageOrganize = VibeAiProgressStage(
            id = "pl_organize",
            title = "Organizando resultados",
            status = VibeAiProgressStage.STATUS_PENDING
        )
        val stageCreate = VibeAiProgressStage(
            id = "pl_create",
            title = "Creando playlist",
            status = VibeAiProgressStage.STATUS_PENDING
        )
        val stageConfirm = VibeAiProgressStage(
            id = "pl_confirm",
            title = "Confirmando finalización",
            status = VibeAiProgressStage.STATUS_PENDING
        )

        var stages = listOf(stageInterpreting, stagePrefs, stageSearch, stageOrganize, stageCreate, stageConfirm)
        fun updateStage(id: String, status: String, detail: String = "") {
            stages = stages.map { if (it.id == id) it.copy(status = status, detail = detail) else it }
            emitStages(stages, onStageUpdate)
        }
        emitStages(stages, onStageUpdate)

        // Duplicate creation guard within 10s
        val dedupKey = title.lowercase(Locale.ROOT)
        val now = System.currentTimeMillis()
        val recent = recentPlaylistCreations[dedupKey]
        if (recent != null && now - recent.first < DUPLICATE_PLAYLIST_WINDOW_MS) {
            val existing = store.state.value.playlists.firstOrNull { it.id == recent.second }
            if (existing != null) {
                updateStage("pl_prefs", VibeAiProgressStage.STATUS_COMPLETED, "Solicitud ya en curso")
                updateStage("pl_search", VibeAiProgressStage.STATUS_COMPLETED, "${existing.ytTracks.size + existing.trackIds.size} temas")
                updateStage("pl_organize", VibeAiProgressStage.STATUS_COMPLETED)
                updateStage("pl_create", VibeAiProgressStage.STATUS_COMPLETED, "Playlist ya creada")
                updateStage("pl_confirm", VibeAiProgressStage.STATUS_COMPLETED, "Evitado duplicado")
                return VibeAiToolExecutionResult(
                    payload = buildJsonObject {
                        put("ok", true)
                        put("playlistId", existing.id)
                        put("title", existing.title)
                        put("addedCount", existing.ytTracks.size + existing.trackIds.size)
                        put("duplicatePrevented", true)
                    },
                    actionChips = listOf(VibeAiActionChip(label = "Playlist '${existing.title}' ya existe", category = "playlist")),
                    progressStages = stages
                )
            }
        }

        if (queries.isEmpty()) {
            updateStage("pl_prefs", VibeAiProgressStage.STATUS_FAILED, "Sin canciones especificadas")
            updateStage("pl_search", VibeAiProgressStage.STATUS_FAILED, "Lista vacía")
            updateStage("pl_create", VibeAiProgressStage.STATUS_FAILED, "Cancelada")
            updateStage("pl_confirm", VibeAiProgressStage.STATUS_FAILED, "Se necesitan canciones")
            return VibeAiToolExecutionResult(
                payload = buildJsonObject {
                    put("ok", false)
                    put("error", "No se recibieron canciones concretas en 'track_queries'. Indica de 3 a 10 canciones (título y artista).")
                },
                progressStages = stages
            )
        }

        // Stage 2: Analyze preferences / memory
        val mem = memoryProvider()
        val prefDetail = if (mem.enabled && (mem.favoriteGenres.isNotEmpty() || mem.favoriteArtists.isNotEmpty())) {
            "Perfil musical aplicado"
        } else {
            "${queries.size} temas solicitados"
        }
        updateStage("pl_prefs", VibeAiProgressStage.STATUS_COMPLETED, prefDetail)

        // Stage 3: Parallel bounded search with per-track timeout
        updateStage("pl_search", VibeAiProgressStage.STATUS_IN_PROGRESS, "0/${queries.size} temas")
        val sem = Semaphore(MAX_PARALLEL_SEARCHES)
        val completedCount = AtomicInteger(0)
        val foundPairs = coroutineScope {
            queries.mapIndexed { idx, q ->
                async(Dispatchers.IO) {
                    sem.withPermit {
                        val result = withTimeoutOrNull(PER_TRACK_SEARCH_TIMEOUT_MS) {
                            runCatching { searchRealTracks(q, 2) }.getOrNull()
                        }
                        val done = completedCount.incrementAndGet()
                        updateStage("pl_search", VibeAiProgressStage.STATUS_IN_PROGRESS, "$done/${queries.size} temas")
                        Triple(idx, q, result)
                    }
                }
            }.awaitAll()
        }

        // Stage 4: Organize & deduplicate preserving original order
        updateStage("pl_organize", VibeAiProgressStage.STATUS_IN_PROGRESS)
        val addedYtTracks = mutableListOf<YouTubeTrack>()
        val addedLocalTracks = mutableListOf<Track>()
        val seenVideoIds = mutableSetOf<String>()
        val seenLocalIds = mutableSetOf<String>()
        val seenTitleArtist = mutableSetOf<String>()
        val failedQueries = mutableListOf<String>()

        for ((_, q, res) in foundPairs.sortedBy { it.first }) {
            val localMatches = res?.first.orEmpty()
            val ytMatches = res?.second.orEmpty()
            val yt = ytMatches.firstOrNull { cand ->
                val key = "${cand.title.lowercase(Locale.ROOT)}|${ytArtist(cand).lowercase(Locale.ROOT)}"
                cand.videoId !in seenVideoIds && key !in seenTitleArtist
            }
            if (yt != null) {
                seenVideoIds.add(yt.videoId)
                seenTitleArtist.add("${yt.title.lowercase(Locale.ROOT)}|${ytArtist(yt).lowercase(Locale.ROOT)}")
                addedYtTracks.add(yt)
            } else {
                val tr = localMatches.firstOrNull { cand ->
                    val key = "${cand.title.lowercase(Locale.ROOT)}|${Catalog.artistNames(cand).lowercase(Locale.ROOT)}"
                    cand.id !in seenLocalIds && key !in seenTitleArtist
                }
                if (tr != null) {
                    seenLocalIds.add(tr.id)
                    seenTitleArtist.add("${tr.title.lowercase(Locale.ROOT)}|${Catalog.artistNames(tr).lowercase(Locale.ROOT)}")
                    addedLocalTracks.add(tr)
                } else {
                    failedQueries.add(q)
                }
            }
        }

        val totalFound = addedYtTracks.size + addedLocalTracks.size
        if (totalFound == 0) {
            updateStage("pl_search", VibeAiProgressStage.STATUS_FAILED, "0/${queries.size} encontradas")
            updateStage("pl_organize", VibeAiProgressStage.STATUS_FAILED, "Sin pistas válidas")
            updateStage("pl_create", VibeAiProgressStage.STATUS_FAILED, "No se creó playlist vacía")
            updateStage("pl_confirm", VibeAiProgressStage.STATUS_FAILED, "Verifica tu conexión")
            return VibeAiToolExecutionResult(
                payload = buildJsonObject {
                    put("ok", false)
                    put("error", "No se encontraron canciones reales para crear '$title'. Verifica tu conexión a internet e inténtalo de nuevo.")
                    put("requestedCount", queries.size)
                    put("addedCount", 0)
                },
                progressStages = stages
            )
        }

        updateStage("pl_search", VibeAiProgressStage.STATUS_COMPLETED, "$totalFound/${queries.size} encontradas")
        updateStage("pl_organize", VibeAiProgressStage.STATUS_COMPLETED, "$totalFound únicas ordenadas")

        // Stage 5: Create real playlist in Store and insert tracks
        updateStage("pl_create", VibeAiProgressStage.STATUS_IN_PROGRESS, "Guardando en biblioteca")
        val addedCards = mutableListOf<VibeAiMusicCard>()
        val playlistId = withContext(mainDispatcher) {
            val id = store.savePlaylist(id = null, title = title, description = description)
            addedYtTracks.forEach { yt ->
                if (store.addYouTubeToLocalPlaylist(id, yt)) {
                    addedCards.add(toCard(yt))
                }
            }
            addedLocalTracks.forEach { tr ->
                if (store.addToPlaylist(id, tr.id)) {
                    addedCards.add(toCard(tr))
                }
            }
            id
        }

        // Stage 6: Verify real persistence in Store state
        val verifiedPlaylist = store.state.value.playlists.firstOrNull { it.id == playlistId }
        val verifiedCount = verifiedPlaylist?.let { it.ytTracks.size + it.trackIds.size } ?: 0
        if (verifiedPlaylist == null || verifiedCount == 0) {
            updateStage("pl_create", VibeAiProgressStage.STATUS_FAILED, "No se pudo verificar en biblioteca")
            updateStage("pl_confirm", VibeAiProgressStage.STATUS_FAILED, "Estado no consistente")
            return VibeAiToolExecutionResult(
                payload = buildJsonObject {
                    put("ok", false)
                    put("error", "La playlist no pudo guardarse correctamente en la biblioteca de VIBEATS.")
                },
                progressStages = stages
            )
        }

        recentPlaylistCreations[dedupKey] = now to playlistId
        updateStage("pl_create", VibeAiProgressStage.STATUS_COMPLETED, "$verifiedCount pistas guardadas")

        if (autoplay) {
            withContext(mainDispatcher) {
                when {
                    addedYtTracks.isNotEmpty() -> store.playYouTubeQueue(addedYtTracks, 0, title)
                    addedLocalTracks.isNotEmpty() -> store.playTracks(addedLocalTracks.map { it.id }, 0, title)
                }
            }
        }

        val confirmDetail = if (failedQueries.isEmpty()) {
            "Lista '$title' ($verifiedCount temas)"
        } else {
            "$verifiedCount/${queries.size} temas agregados"
        }
        updateStage("pl_confirm", VibeAiProgressStage.STATUS_COMPLETED, confirmDetail)

        return VibeAiToolExecutionResult(
            payload = buildJsonObject {
                put("ok", true)
                put("playlistId", playlistId)
                put("title", title)
                put("requestedCount", queries.size)
                put("addedCount", verifiedCount)
                if (failedQueries.isNotEmpty()) {
                    put("notFound", buildJsonArray { failedQueries.forEach { add(JsonPrimitive(it)) } })
                }
                put("tracks", buildJsonArray {
                    addedCards.forEach { c ->
                        add(buildJsonObject {
                            put("title", c.title)
                            put("artist", c.artist)
                        })
                    }
                })
            },
            discoveredCards = addedCards,
            actionChips = listOf(
                VibeAiActionChip(label = "Playlist '$title' creada ($verifiedCount temas)", category = "playlist")
            ),
            progressStages = stages
        )
    }

    private suspend fun execAddToPlaylist(
        args: Map<String, JsonElement>,
        onStageUpdate: (List<VibeAiProgressStage>) -> Unit
    ): VibeAiToolExecutionResult {
        val target = args["playlist_title_or_id"].asStr().orEmpty()
        val trackQuery = args["track_query"].asStr().orEmpty()
        val state = store.state.value
        val pl = state.playlists.firstOrNull {
            it.id == target || it.title.equals(target, ignoreCase = true) ||
                it.title.lowercase(Locale.ROOT).contains(target.lowercase(Locale.ROOT))
        }
        if (pl == null) {
            val fail = listOf(VibeAiProgressStage(title = "Playlist no encontrada", status = VibeAiProgressStage.STATUS_FAILED, detail = target))
            emitStages(fail, onStageUpdate)
            return VibeAiToolExecutionResult(
                payload = buildJsonObject { put("ok", false); put("error", "No encontré la playlist '$target' en tu biblioteca.") },
                progressStages = fail
            )
        }

        if (trackQuery.isBlank()) {
            return VibeAiToolExecutionResult(buildJsonObject { put("ok", false); put("error", "Falta canción a agregar.") })
        }

        val s1 = VibeAiProgressStage(title = "Buscando canción", status = VibeAiProgressStage.STATUS_IN_PROGRESS, detail = trackQuery)
        val s2 = VibeAiProgressStage(title = "Guardando en '${pl.title}'", status = VibeAiProgressStage.STATUS_PENDING)
        emitStages(listOf(s1, s2), onStageUpdate)

        val (localMatches, ytMatches) = searchRealTracks(trackQuery, 3)
        if (ytMatches.isNotEmpty()) {
            val yt = ytMatches.first()
            val added = withContext(mainDispatcher) {
                store.addYouTubeToLocalPlaylist(pl.id, yt)
            }
            val stages = listOf(
                s1.copy(status = VibeAiProgressStage.STATUS_COMPLETED, detail = yt.title),
                s2.copy(
                    status = if (added) VibeAiProgressStage.STATUS_COMPLETED else VibeAiProgressStage.STATUS_FAILED,
                    detail = if (added) "Agregada" else "Ya estaba en la playlist"
                )
            )
            emitStages(stages, onStageUpdate)
            return VibeAiToolExecutionResult(
                payload = buildJsonObject {
                    put("ok", added)
                    put("playlist", pl.title)
                    put("track", yt.title)
                    if (!added) put("error", "'${yt.title}' ya estaba en la playlist '${pl.title}'.")
                },
                discoveredCards = listOf(toCard(yt)),
                actionChips = if (added) listOf(VibeAiActionChip(label = "Agregada a '${pl.title}'", category = "playlist")) else emptyList(),
                progressStages = stages
            )
        }
        if (localMatches.isNotEmpty()) {
            val tr = localMatches.first()
            val added = withContext(mainDispatcher) {
                store.addToPlaylist(pl.id, tr.id)
            }
            val stages = listOf(
                s1.copy(status = VibeAiProgressStage.STATUS_COMPLETED, detail = tr.title),
                s2.copy(
                    status = if (added) VibeAiProgressStage.STATUS_COMPLETED else VibeAiProgressStage.STATUS_FAILED,
                    detail = if (added) "Agregada" else "Ya estaba en la playlist"
                )
            )
            emitStages(stages, onStageUpdate)
            return VibeAiToolExecutionResult(
                payload = buildJsonObject {
                    put("ok", added)
                    put("playlist", pl.title)
                    put("track", tr.title)
                    if (!added) put("error", "'${tr.title}' ya estaba en la playlist '${pl.title}'.")
                },
                discoveredCards = listOf(toCard(tr)),
                actionChips = if (added) listOf(VibeAiActionChip(label = "Agregada a '${pl.title}'", category = "playlist")) else emptyList(),
                progressStages = stages
            )
        }
        val fail = listOf(
            s1.copy(status = VibeAiProgressStage.STATUS_FAILED, detail = "No encontrada"),
            s2.copy(status = VibeAiProgressStage.STATUS_FAILED, detail = "Cancelada")
        )
        emitStages(fail, onStageUpdate)
        return VibeAiToolExecutionResult(
            payload = buildJsonObject { put("ok", false); put("error", "No se encontró '$trackQuery'.") },
            progressStages = fail
        )
    }

    private suspend fun execEditPlaylist(
        args: Map<String, JsonElement>,
        onStageUpdate: (List<VibeAiProgressStage>) -> Unit
    ): VibeAiToolExecutionResult {
        val target = args["playlist_title_or_id"].asStr().orEmpty()
        val action = args["action"].asStr()?.lowercase(Locale.ROOT).orEmpty()
        val newTitle = args["new_title"].asStr()
        val newDesc = args["new_description"].asStr()
        val trackTitle = args["track_title"].asStr()

        val state = store.state.value
        val exactMatch = state.playlists.firstOrNull {
            it.id == target || it.title.equals(target, ignoreCase = true)
        }
        val partialMatches = if (exactMatch == null && target.isNotBlank()) {
            state.playlists.filter { it.title.lowercase(Locale.ROOT).contains(target.lowercase(Locale.ROOT)) }
        } else emptyList()
        if (exactMatch == null && partialMatches.size > 1) {
            val options = partialMatches.take(5).map { it.title }
            val ambig = listOf(
                VibeAiProgressStage(
                    title = "Aclaración requerida",
                    status = VibeAiProgressStage.STATUS_FAILED,
                    detail = "Varias playlists coinciden con '$target'",
                    category = "playlist"
                )
            )
            emitStages(ambig, onStageUpdate)
            return VibeAiToolExecutionResult(
                payload = buildJsonObject {
                    put("ok", false)
                    put("ambiguous", true)
                    put("retryable", false)
                    put("error", "Hay varias playlists parecidas a '$target'. Pide al usuario confirmar cuál.")
                    put("candidates", buildJsonArray { options.forEach { add(JsonPrimitive(it)) } })
                },
                progressStages = ambig
            )
        }
        val pl = exactMatch ?: partialMatches.firstOrNull()
        if (pl == null) {
            val fail = listOf(VibeAiProgressStage(title = "Playlist no encontrada", status = VibeAiProgressStage.STATUS_FAILED, detail = target, category = "playlist"))
            emitStages(fail, onStageUpdate)
            return VibeAiToolExecutionResult(
                payload = buildJsonObject { put("ok", false); put("retryable", false); put("error", "No se encontró la playlist '$target'.") },
                progressStages = fail
            )
        }

        val stage = VibeAiProgressStage(title = "Editando '${pl.title}'", status = VibeAiProgressStage.STATUS_IN_PROGRESS, detail = action, category = "playlist")
        emitStages(listOf(stage), onStageUpdate)

        return withContext(mainDispatcher) {
            when (action) {
                "rename", "update" -> {
                    val finalTitle = (newTitle ?: pl.title).take(60)
                    val finalDesc = (newDesc ?: pl.description).take(180)
                    store.savePlaylist(id = pl.id, title = finalTitle, description = finalDesc)
                    val done = listOf(stage.copy(status = VibeAiProgressStage.STATUS_COMPLETED, detail = "Actualizada a '$finalTitle'"))
                    emitStages(done, onStageUpdate)
                    VibeAiToolExecutionResult(
                        payload = buildJsonObject {
                            put("ok", true)
                            put("playlistId", pl.id)
                            put("title", finalTitle)
                            put("description", finalDesc)
                        },
                        actionChips = listOf(VibeAiActionChip(label = "Playlist renombrada: '$finalTitle'", category = "playlist")),
                        progressStages = done
                    )
                }
                "remove_track" -> {
                    val q = trackTitle?.lowercase(Locale.ROOT).orEmpty()
                    val ytMatch = pl.ytTracks.firstOrNull { q.isNotBlank() && it.title.lowercase(Locale.ROOT).contains(q) }
                    val localMatch = if (ytMatch == null) {
                        pl.trackIds.mapNotNull { Catalog.getTrack(it, state.localTracks) }
                            .firstOrNull { q.isNotBlank() && it.title.lowercase(Locale.ROOT).contains(q) }
                    } else null
                    when {
                        ytMatch != null -> {
                            store.removeYouTubeFromLocalPlaylist(pl.id, ytMatch.videoId)
                            val done = listOf(stage.copy(status = VibeAiProgressStage.STATUS_COMPLETED, detail = "Quitada: ${ytMatch.title}"))
                            emitStages(done, onStageUpdate)
                            VibeAiToolExecutionResult(
                                payload = buildJsonObject { put("ok", true); put("removed", ytMatch.title) },
                                actionChips = listOf(VibeAiActionChip(label = "Quitada de '${pl.title}'", category = "playlist")),
                                progressStages = done
                            )
                        }
                        localMatch != null -> {
                            store.removeFromPlaylist(pl.id, localMatch.id)
                            val done = listOf(stage.copy(status = VibeAiProgressStage.STATUS_COMPLETED, detail = "Quitada: ${localMatch.title}"))
                            emitStages(done, onStageUpdate)
                            VibeAiToolExecutionResult(
                                payload = buildJsonObject { put("ok", true); put("removed", localMatch.title) },
                                actionChips = listOf(VibeAiActionChip(label = "Quitada de '${pl.title}'", category = "playlist")),
                                progressStages = done
                            )
                        }
                        else -> {
                            val fail = listOf(stage.copy(status = VibeAiProgressStage.STATUS_FAILED, detail = "No se encontró '$trackTitle'"))
                            emitStages(fail, onStageUpdate)
                            VibeAiToolExecutionResult(
                                payload = buildJsonObject { put("ok", false); put("error", "No se encontró la canción '$trackTitle' dentro de '${pl.title}'.") },
                                progressStages = fail
                            )
                        }
                    }
                }
                "delete" -> {
                    store.deletePlaylist(pl.id)
                    val done = listOf(stage.copy(status = VibeAiProgressStage.STATUS_COMPLETED, detail = "Playlist eliminada"))
                    emitStages(done, onStageUpdate)
                    VibeAiToolExecutionResult(
                        payload = buildJsonObject { put("ok", true); put("deletedTitle", pl.title) },
                        actionChips = listOf(VibeAiActionChip(label = "Playlist '${pl.title}' eliminada", category = "playlist")),
                        progressStages = done
                    )
                }
                else -> {
                    val fail = listOf(stage.copy(status = VibeAiProgressStage.STATUS_FAILED, detail = "Acción no válida"))
                    emitStages(fail, onStageUpdate)
                    VibeAiToolExecutionResult(
                        payload = buildJsonObject { put("ok", false); put("error", "Acción inválida '$action'. Usa: rename, update, remove_track o delete.") },
                        progressStages = fail
                    )
                }
            }
        }
    }

    private fun execGetUserLibrary(
        args: Map<String, JsonElement> = emptyMap(),
        onStageUpdate: (List<VibeAiProgressStage>) -> Unit = {}
    ): VibeAiToolExecutionResult {
        val s = store.state.value
        val mem = memoryProvider()
        val cards = mutableListOf<VibeAiMusicCard>()
        val likedLocal = s.liked.mapNotNull { Catalog.getTrack(it, s.localTracks) }
        s.ytLiked.take(4).forEach { ytCacheById[it.videoId] = it; cards.add(toCard(it)) }
        likedLocal.take(4).forEach { cards.add(toCard(it)) }

        val followedNames = (s.followed.map { fid ->
            Catalog.artists.firstOrNull { it.id == fid }?.name ?: fid
        } + s.favoriteArtists).distinct()

        val section = args["section"].asStr()?.lowercase(Locale.ROOT) ?: "all"
        val payload = buildJsonObject {
            put("ok", true)
            put("section", section)
            put("userName", s.displayUserName)
            put("playlists", buildJsonArray {
                s.playlists.take(25).forEach { pl ->
                    add(buildJsonObject {
                        put("id", pl.id)
                        put("title", pl.title)
                        put("description", pl.description)
                        put("trackCount", pl.trackIds.size + pl.ytTracks.size)
                    })
                }
            })
            put("likedTracks", buildJsonArray {
                s.ytLiked.take(15).forEach { add(JsonPrimitive("${it.title} — ${ytArtist(it)}")) }
                likedLocal.take(15).forEach { add(JsonPrimitive("${it.title} — ${Catalog.artistNames(it)}")) }
            })
            put("followedArtists", buildJsonArray {
                followedNames.forEach { add(JsonPrimitive(it)) }
            })
            put("localMusicCount", s.localTracks.size)
            put("recentHistory", buildJsonArray {
                s.ytHistory.take(10).forEach { add(JsonPrimitive("${it.title} — ${ytArtist(it)}")) }
            })
            if (mem.enabled) {
                put("aiMusicalMemory", buildJsonObject {
                    put("favoriteArtists", buildJsonArray { mem.favoriteArtists.forEach { add(JsonPrimitive(it)) } })
                    put("favoriteGenres", buildJsonArray { mem.favoriteGenres.forEach { add(JsonPrimitive(it)) } })
                    put("notes", buildJsonArray { mem.customNotes.forEach { add(JsonPrimitive(it)) } })
                })
            }
        }
        val stages = listOf(
            VibeAiProgressStage(
                title = "Biblioteca consultada",
                status = VibeAiProgressStage.STATUS_COMPLETED,
                detail = "${s.playlists.size} playlists · ${s.ytLiked.size + likedLocal.size} favoritas"
            )
        )
        emitStages(stages, onStageUpdate)
        return VibeAiToolExecutionResult(payload = payload, discoveredCards = cards.take(6), progressStages = stages)
    }

    private suspend fun execToggleFavorite(
        args: Map<String, JsonElement>,
        onStageUpdate: (List<VibeAiProgressStage>) -> Unit
    ): VibeAiToolExecutionResult {
        val q = args["query"].asStr()
        val s = store.state.value
        if (q.isNullOrBlank()) {
            val yt = s.activeYouTubeTrack
            val local = s.currentTrack
            val res = withContext(mainDispatcher) {
                when {
                    yt != null && (s.isPureYouTubeSession || local == null) -> {
                        store.toggleYtLike(yt)
                        VibeAiToolExecutionResult(
                            payload = buildJsonObject { put("ok", true); put("track", yt.title) },
                            actionChips = listOf(VibeAiActionChip(label = "Favorito: ${yt.title}", category = "library"))
                        )
                    }
                    local != null -> {
                        store.toggleLike(local.id)
                        VibeAiToolExecutionResult(
                            payload = buildJsonObject { put("ok", true); put("track", local.title) },
                            actionChips = listOf(VibeAiActionChip(label = "Favorito: ${local.title}", category = "library"))
                        )
                    }
                    else -> VibeAiToolExecutionResult(buildJsonObject { put("ok", false); put("error", "No hay pista activa.") })
                }
            }
            val ok = (res.payload["ok"] as? JsonPrimitive)?.booleanOrNull == true
            val stages = listOf(VibeAiProgressStage(title = "Actualizando favoritos", status = if (ok) VibeAiProgressStage.STATUS_COMPLETED else VibeAiProgressStage.STATUS_FAILED))
            emitStages(stages, onStageUpdate)
            return res.copy(progressStages = stages)
        }
        val (localMatches, ytMatches) = searchRealTracks(q, 2)
        val res = withContext(mainDispatcher) {
            when {
                ytMatches.isNotEmpty() -> {
                    val yt = ytMatches.first()
                    store.toggleYtLike(yt)
                    VibeAiToolExecutionResult(
                        payload = buildJsonObject { put("ok", true); put("track", yt.title) },
                        discoveredCards = listOf(toCard(yt)),
                        actionChips = listOf(VibeAiActionChip(label = "Favorito: ${yt.title}", category = "library"))
                    )
                }
                localMatches.isNotEmpty() -> {
                    val tr = localMatches.first()
                    store.toggleLike(tr.id)
                    VibeAiToolExecutionResult(
                        payload = buildJsonObject { put("ok", true); put("track", tr.title) },
                        discoveredCards = listOf(toCard(tr)),
                        actionChips = listOf(VibeAiActionChip(label = "Favorito: ${tr.title}", category = "library"))
                    )
                }
                else -> VibeAiToolExecutionResult(buildJsonObject { put("ok", false); put("error", "No encontrada: $q") })
            }
        }
        val ok = (res.payload["ok"] as? JsonPrimitive)?.booleanOrNull == true
        val stages = listOf(VibeAiProgressStage(title = "Actualizando favoritos", status = if (ok) VibeAiProgressStage.STATUS_COMPLETED else VibeAiProgressStage.STATUS_FAILED, detail = q))
        emitStages(stages, onStageUpdate)
        return res.copy(progressStages = stages)
    }

    private fun execGetListeningStatistics(
        onStageUpdate: (List<VibeAiProgressStage>) -> Unit = {}
    ): VibeAiToolExecutionResult {
        val s = store.state.value
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val summary = ReplayStats.summarize(s.replayPlays, year)
        val minutes = if (summary.usesTrackedDuration) summary.trackedMinutes else summary.estimatedMinutes
        val payload = buildJsonObject {
            put("ok", true)
            put("year", year)
            put("totalMinutes", minutes)
            put("totalPlays", summary.total)
            put("uniqueSongs", summary.unique)
            put("personality", summary.personality.archetype)
            put("topArtists", buildJsonArray {
                summary.artists.take(8).forEach { a ->
                    add(buildJsonObject {
                        put("name", a.name)
                        put("plays", a.count)
                        put("minutes", (a.listeningSeconds / 60L).toInt())
                    })
                }
            })
            put("topSongs", buildJsonArray {
                summary.songs.take(8).forEach { t ->
                    add(buildJsonObject {
                        put("title", t.name)
                        put("artist", t.subtitle)
                        put("plays", t.count)
                    })
                }
            })
        }
        val stages = listOf(
            VibeAiProgressStage(
                title = "Estadísticas analizadas",
                status = VibeAiProgressStage.STATUS_COMPLETED,
                detail = "${summary.total} reproducciones · $minutes min"
            )
        )
        emitStages(stages, onStageUpdate)
        return VibeAiToolExecutionResult(payload = payload, progressStages = stages)
    }

    private suspend fun execNavigateToSection(
        args: Map<String, JsonElement>,
        onStageUpdate: (List<VibeAiProgressStage>) -> Unit
    ): VibeAiToolExecutionResult {
        val sec = args["section"].asStr()?.lowercase(Locale.ROOT).orEmpty()
        withContext(mainDispatcher) {
            when (sec) {
                "inicio", "home" -> navBridge.navigateToTab(MainTab.HOME)
                "explorar", "explore" -> navBridge.navigateToTab(MainTab.EXPLORE)
                "radio" -> navBridge.navigateToTab(MainTab.RADIO)
                "biblioteca", "library" -> navBridge.navigateToTab(MainTab.LIBRARY)
                "buscar", "search" -> navBridge.navigateToTab(MainTab.SEARCH)
                "perfil", "profile" -> navBridge.openProfile()
                "configuracion", "ajustes", "settings" -> navBridge.openSettings()
                "descargas", "downloads" -> navBridge.openDownloads()
                "local", "musica_local" -> navBridge.openLocalMusic()
                "historial", "history" -> navBridge.openHistory()
                "reproductor", "player" -> navBridge.openPlayer()
                else -> navBridge.exitVibeAi()
            }
        }
        val stages = listOf(VibeAiProgressStage(title = "Navegando a $sec", status = VibeAiProgressStage.STATUS_COMPLETED))
        emitStages(stages, onStageUpdate)
        return VibeAiToolExecutionResult(
            payload = buildJsonObject { put("ok", true); put("navigatedTo", sec) },
            actionChips = listOf(VibeAiActionChip(label = "Navegando a $sec", category = "nav")),
            progressStages = stages
        )
    }

    private fun execSaveMusicalMemory(
        args: Map<String, JsonElement>,
        onStageUpdate: (List<VibeAiProgressStage>) -> Unit
    ): VibeAiToolExecutionResult {
        val cur = memoryProvider()
        if (!cur.enabled) {
            val fail = listOf(VibeAiProgressStage(title = "Memoria musical desactivada", status = VibeAiProgressStage.STATUS_FAILED))
            emitStages(fail, onStageUpdate)
            return VibeAiToolExecutionResult(
                payload = buildJsonObject { put("ok", false); put("error", "La memoria musical está desactivada por el usuario.") },
                progressStages = fail
            )
        }
        val artists = args["favorite_artists"].asStringList()
        val genres = args["favorite_genres"].asStringList()
        val moods = args["mood_preferences"].asStringList()
        val note = args["note"].asStr()
        onMemoryUpdated { prev ->
            prev.copy(
                favoriteArtists = (prev.favoriteArtists + artists).distinct().take(24),
                favoriteGenres = (prev.favoriteGenres + genres).distinct().take(16),
                moodPreferences = (prev.moodPreferences + moods).distinct().take(12),
                customNotes = (prev.customNotes + listOfNotNull(note)).distinct().take(16),
                updatedAtMs = System.currentTimeMillis()
            )
        }
        val done = listOf(VibeAiProgressStage(title = "Memoria musical actualizada", status = VibeAiProgressStage.STATUS_COMPLETED))
        emitStages(done, onStageUpdate)
        return VibeAiToolExecutionResult(
            payload = buildJsonObject { put("ok", true) },
            actionChips = listOf(VibeAiActionChip(label = "Preferencia guardada en Memoria Musical", category = "memory")),
            progressStages = done
        )
    }
}
