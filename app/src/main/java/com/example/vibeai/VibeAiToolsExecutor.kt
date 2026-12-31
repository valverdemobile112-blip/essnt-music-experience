package com.example.vibeai

import com.example.data.Catalog
import com.example.data.EssntStore
import com.example.data.ReplayStats
import com.example.data.Track
import com.example.data.YouTubeApi
import com.example.data.YouTubeTrack
import com.example.ui.navigation.MainTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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

data class VibeAiToolExecutionResult(
    val payload: JsonObject,
    val discoveredCards: List<VibeAiMusicCard> = emptyList(),
    val actionChips: List<VibeAiActionChip> = emptyList()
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

/**
 * Real execution engine that connects Gemini tool calls directly to VIBEATS' public Store/Catalog/YouTubeApi APIs
 * without touching or altering protected playback/library internals.
 */
class VibeAiToolsExecutor(
    private val store: EssntStore,
    private val navBridge: VibeAiNavigationBridge,
    private val memoryProvider: () -> VibeAiMemoryProfile,
    private val onMemoryUpdated: ((VibeAiMemoryProfile) -> VibeAiMemoryProfile) -> Unit
) {
    private val ytCacheById = mutableMapOf<String, YouTubeTrack>()

    private fun JsonElement?.asStr(): String? =
        (this as? JsonPrimitive)?.takeIf { it.isString }?.content?.takeIf { it.isNotBlank() }

    private fun JsonElement?.asInt(): Int? =
        (this as? JsonPrimitive)?.intOrNull

    private fun JsonElement?.asDouble(): Double? =
        (this as? JsonPrimitive)?.doubleOrNull ?: (this as? JsonPrimitive)?.floatOrNull?.toDouble()

    private fun JsonElement?.asBool(): Boolean? =
        (this as? JsonPrimitive)?.booleanOrNull

    private fun JsonElement?.asStringList(): List<String> = when (this) {
        is JsonArray -> mapNotNull { (it as? JsonPrimitive)?.content?.takeIf { s -> s.isNotBlank() } }
        is JsonPrimitive -> listOfNotNull(content.takeIf { it.isNotBlank() })
        else -> emptyList()
    }

    private fun ytArtist(yt: YouTubeTrack): String =
        YouTubeApi.extractArtistAndTitle(yt.title, yt.channelTitle).first.ifBlank { yt.channelTitle }

    private fun findLocalTrack(query: String? = null, trackId: String? = null): Track? {
        val state = store.state.value
        val allLocal = (Catalog.tracks + state.localTracks).distinctBy { it.id }
        if (!trackId.isNullOrBlank()) {
            allLocal.firstOrNull { it.id == trackId }?.let { return it }
        }
        val q = query?.trim()?.lowercase().orEmpty()
        if (q.isBlank()) return null
        return allLocal.firstOrNull {
            it.title.lowercase().contains(q) || Catalog.artistNames(it).lowercase().contains(q)
        }
    }

    private suspend fun searchRealTracks(query: String, limit: Int): Pair<List<Track>, List<YouTubeTrack>> {
        val state = store.state.value
        val q = query.trim().lowercase()
        val allLocal = (Catalog.tracks + state.localTracks).distinctBy { it.id }
        val localMatches = allLocal.filter { tr ->
            tr.title.lowercase().contains(q) ||
                Catalog.artistNames(tr).lowercase().contains(q) ||
                (Catalog.albumOf(tr)?.title?.lowercase()?.contains(q) == true)
        }.take(limit)

        val ytMatches = withContext(Dispatchers.IO) {
            runCatching { YouTubeApi.searchOfficialAudio(query, limit).getOrDefault(emptyList()) }
                .getOrDefault(emptyList())
        }.take(limit)
        ytMatches.forEach { ytCacheById[it.videoId] = it }
        return localMatches to ytMatches
    }

    private fun toCard(track: Track): VibeAiMusicCard = VibeAiMusicCard(
        title = track.title,
        artist = Catalog.artistNames(track),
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

    suspend fun execute(name: String, args: Map<String, JsonElement>): VibeAiToolExecutionResult {
        return when (name) {
            "search_music" -> execSearchMusic(args)
            "get_current_track" -> execGetCurrentTrack()
            "play_track" -> execPlayTrack(args)
            "control_playback" -> execControlPlayback(args)
            "get_queue" -> execGetQueue()
            "add_to_queue" -> execAddToQueue(args)
            "remove_from_queue" -> execRemoveFromQueue(args)
            "clear_or_reorder_queue" -> execClearOrReorderQueue(args)
            "create_smart_playlist" -> execCreateSmartPlaylist(args)
            "add_to_playlist" -> execAddToPlaylist(args)
            "get_user_library" -> execGetUserLibrary()
            "toggle_favorite" -> execToggleFavorite(args)
            "get_listening_statistics" -> execGetListeningStatistics()
            "navigate_to_section" -> execNavigateToSection(args)
            "save_musical_memory" -> execSaveMusicalMemory(args)
            else -> VibeAiToolExecutionResult(
                payload = buildJsonObject {
                    put("ok", false)
                    put("error", "Herramienta no reconocida: $name")
                }
            )
        }
    }

    private suspend fun execSearchMusic(args: Map<String, JsonElement>): VibeAiToolExecutionResult {
        val query = args["query"].asStr().orEmpty()
        val limit = (args["limit"].asInt() ?: 6).coerceIn(1, 12)
        if (query.isBlank()) {
            return VibeAiToolExecutionResult(
                payload = buildJsonObject { put("ok", false); put("error", "Consulta vacía") }
            )
        }

        val (localMatches, ytMatches) = searchRealTracks(query, limit)
        val cards = buildList {
            ytMatches.forEach { add(toCard(it)) }
            localMatches.forEach { add(toCard(it)) }
        }.take(limit)

        val payload = buildJsonObject {
            put("ok", true)
            put("query", query)
            put("count", cards.size)
            put("results", buildJsonArray {
                cards.forEach { c ->
                    add(buildJsonObject {
                        put("title", c.title)
                        put("artist", c.artist)
                        put("album", c.album)
                        c.youtubeVideoId?.let { put("youtubeVideoId", it) }
                        c.localTrackId?.let { put("localTrackId", it) }
                        put("durationSec", c.durationSec)
                    })
                }
            })
        }
        return VibeAiToolExecutionResult(payload = payload, discoveredCards = cards)
    }

    private fun execGetCurrentTrack(): VibeAiToolExecutionResult {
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
            } else if (local != null) {
                cards.add(toCard(local))
                put("source", if (!local.localUri.isNullOrBlank()) "local_device" else "catalog")
                put("title", local.title)
                put("artist", Catalog.artistNames(local))
                put("album", Catalog.albumOf(local)?.title ?: "Sencillo")
                put("localTrackId", local.id)
                put("positionSec", s.position)
                put("durationSec", local.duration)
            } else {
                put("source", "none")
                put("title", "Sin reproducción activa")
            }
        }
        return VibeAiToolExecutionResult(payload = payload, discoveredCards = cards)
    }

    private suspend fun execPlayTrack(args: Map<String, JsonElement>): VibeAiToolExecutionResult {
        val query = args["query"].asStr()
        val trackId = args["track_id"].asStr()
        val ytId = args["youtube_video_id"].asStr()

        if (!ytId.isNullOrBlank()) {
            val cached = ytCacheById[ytId]
                ?: store.state.value.ytQueue.firstOrNull { it.videoId == ytId }
                ?: store.state.value.youtubeResults.firstOrNull { it.videoId == ytId }
            if (cached != null) {
                withContext(Dispatchers.Main) {
                    store.playYouTubeQueue(listOf(cached), 0, "VIBE AI")
                }
                return VibeAiToolExecutionResult(
                    payload = buildJsonObject {
                        put("ok", true)
                        put("playing", "${cached.title} — ${ytArtist(cached)}")
                    },
                    discoveredCards = listOf(toCard(cached)),
                    actionChips = listOf(VibeAiActionChip(label = "Reproduciendo: ${cached.title}", category = "playback"))
                )
            }
        }

        if (!trackId.isNullOrBlank()) {
            val tr = findLocalTrack(trackId = trackId)
            if (tr != null) {
                withContext(Dispatchers.Main) {
                    store.playTracks(listOf(tr.id), 0, "VIBE AI")
                }
                return VibeAiToolExecutionResult(
                    payload = buildJsonObject {
                        put("ok", true)
                        put("playing", "${tr.title} — ${Catalog.artistNames(tr)}")
                    },
                    discoveredCards = listOf(toCard(tr)),
                    actionChips = listOf(VibeAiActionChip(label = "Reproduciendo: ${tr.title}", category = "playback"))
                )
            }
        }

        val q = query ?: return VibeAiToolExecutionResult(
            payload = buildJsonObject { put("ok", false); put("error", "Falta consulta o ID") }
        )

        val (localMatches, ytMatches) = searchRealTracks(q, 5)
        if (ytMatches.isNotEmpty()) {
            val chosen = ytMatches.first()
            withContext(Dispatchers.Main) {
                store.playYouTubeQueue(ytMatches, 0, "VIBE AI")
            }
            return VibeAiToolExecutionResult(
                payload = buildJsonObject {
                    put("ok", true)
                    put("playing", "${chosen.title} — ${ytArtist(chosen)}")
                    put("youtubeVideoId", chosen.videoId)
                },
                discoveredCards = listOf(toCard(chosen)),
                actionChips = listOf(VibeAiActionChip(label = "Reproduciendo: ${chosen.title}", category = "playback"))
            )
        }
        if (localMatches.isNotEmpty()) {
            val chosen = localMatches.first()
            withContext(Dispatchers.Main) {
                store.playTracks(localMatches.map { it.id }, 0, "VIBE AI")
            }
            return VibeAiToolExecutionResult(
                payload = buildJsonObject {
                    put("ok", true)
                    put("playing", "${chosen.title} — ${Catalog.artistNames(chosen)}")
                    put("localTrackId", chosen.id)
                },
                discoveredCards = listOf(toCard(chosen)),
                actionChips = listOf(VibeAiActionChip(label = "Reproduciendo: ${chosen.title}", category = "playback"))
            )
        }
        return VibeAiToolExecutionResult(
            payload = buildJsonObject {
                put("ok", false)
                put("error", "No se encontraron resultados reales para '$q'")
            }
        )
    }

    private suspend fun execControlPlayback(args: Map<String, JsonElement>): VibeAiToolExecutionResult {
        val action = args["action"].asStr()?.lowercase(Locale.ROOT).orEmpty()
        val posSec = args["position_seconds"].asInt()
        val volPct = args["volume_percent"].asDouble()
        var label = ""
        withContext(Dispatchers.Main) {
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
                    label = "Acción desconocida: $action"
                }
            }
        }
        return VibeAiToolExecutionResult(
            payload = buildJsonObject {
                put("ok", !label.startsWith("Acción desconocida"))
                put("detail", label)
            },
            actionChips = if (!label.startsWith("Acción desconocida")) {
                listOf(VibeAiActionChip(label = label, category = "playback"))
            } else emptyList()
        )
    }

    private fun execGetQueue(): VibeAiToolExecutionResult {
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
        return VibeAiToolExecutionResult(
            payload = buildJsonObject {
                put("ok", true)
                put("total", items.size)
                put("queue", items)
            },
            discoveredCards = cards.take(5)
        )
    }

    private suspend fun execAddToQueue(args: Map<String, JsonElement>): VibeAiToolExecutionResult {
        val query = args["query"].asStr().orEmpty()
        val playNext = args["play_next"].asBool() ?: false
        if (query.isBlank()) {
            return VibeAiToolExecutionResult(buildJsonObject { put("ok", false); put("error", "Falta canción a buscar") })
        }
        val (localMatches, ytMatches) = searchRealTracks(query, 3)
        if (ytMatches.isNotEmpty()) {
            val yt = ytMatches.first()
            withContext(Dispatchers.Main) {
                if (playNext) store.playYouTubeNext(yt) else store.addYouTubeToQueue(yt)
            }
            val label = if (playNext) "A continuación: ${yt.title}" else "En cola: ${yt.title}"
            return VibeAiToolExecutionResult(
                payload = buildJsonObject { put("ok", true); put("added", "${yt.title} — ${ytArtist(yt)}") },
                discoveredCards = listOf(toCard(yt)),
                actionChips = listOf(VibeAiActionChip(label = label, category = "queue"))
            )
        }
        if (localMatches.isNotEmpty()) {
            val tr = localMatches.first()
            withContext(Dispatchers.Main) {
                if (playNext) store.playNext(tr.id) else store.addToQueue(tr.id)
            }
            val label = if (playNext) "A continuación: ${tr.title}" else "En cola: ${tr.title}"
            return VibeAiToolExecutionResult(
                payload = buildJsonObject { put("ok", true); put("added", "${tr.title} — ${Catalog.artistNames(tr)}") },
                discoveredCards = listOf(toCard(tr)),
                actionChips = listOf(VibeAiActionChip(label = label, category = "queue"))
            )
        }
        return VibeAiToolExecutionResult(buildJsonObject { put("ok", false); put("error", "No encontrada: $query") })
    }

    private suspend fun execRemoveFromQueue(args: Map<String, JsonElement>): VibeAiToolExecutionResult {
        val idx = args["index"].asInt() ?: -1
        val s = store.state.value
        val ok = withContext(Dispatchers.Main) {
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
        return VibeAiToolExecutionResult(
            payload = buildJsonObject {
                put("ok", ok)
                put("removedIndex", idx)
            },
            actionChips = if (ok) listOf(VibeAiActionChip(label = "Quitada de la cola (#${idx + 1})", category = "queue")) else emptyList()
        )
    }

    private suspend fun execClearOrReorderQueue(args: Map<String, JsonElement>): VibeAiToolExecutionResult {
        val action = args["action"].asStr()?.lowercase(Locale.ROOT).orEmpty()
        val fromIdx = args["from_index"].asInt() ?: -1
        val toIdx = args["to_index"].asInt() ?: -1
        return withContext(Dispatchers.Main) {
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
                else -> VibeAiToolExecutionResult(buildJsonObject { put("ok", false); put("error", "Acción de cola inválida") })
            }
        }
    }

    private suspend fun execCreateSmartPlaylist(args: Map<String, JsonElement>): VibeAiToolExecutionResult {
        val title = args["title"].asStr()?.trim()?.take(60) ?: "Playlist VIBE AI"
        val description = args["description"].asStr()?.trim()?.take(180) ?: "Creada por VIBE AI"
        val queries = args["track_queries"].asStringList().take(12)
        val autoplay = args["autoplay"].asBool() ?: false

        val playlistId = withContext(Dispatchers.Main) {
            store.savePlaylist(id = null, title = title, description = description)
        }

        val addedCards = mutableListOf<VibeAiMusicCard>()
        val addedYtTracks = mutableListOf<YouTubeTrack>()
        val addedLocalIds = mutableListOf<String>()

        for (q in queries) {
            val (localMatches, ytMatches) = searchRealTracks(q, 2)
            val yt = ytMatches.firstOrNull { cand -> addedYtTracks.none { it.videoId == cand.videoId } }
            if (yt != null) {
                val ok = withContext(Dispatchers.Main) {
                    store.addYouTubeToLocalPlaylist(playlistId, yt)
                }
                if (ok) {
                    addedYtTracks.add(yt)
                    addedCards.add(toCard(yt))
                }
            } else {
                val tr = localMatches.firstOrNull { cand -> cand.id !in addedLocalIds }
                if (tr != null) {
                    val ok = withContext(Dispatchers.Main) {
                        store.addToPlaylist(playlistId, tr.id)
                    }
                    if (ok) {
                        addedLocalIds.add(tr.id)
                        addedCards.add(toCard(tr))
                    }
                }
            }
        }

        if (autoplay) {
            withContext(Dispatchers.Main) {
                when {
                    addedYtTracks.isNotEmpty() -> store.playYouTubeQueue(addedYtTracks, 0, title)
                    addedLocalIds.isNotEmpty() -> store.playTracks(addedLocalIds, 0, title)
                }
            }
        }

        return VibeAiToolExecutionResult(
            payload = buildJsonObject {
                put("ok", true)
                put("playlistId", playlistId)
                put("title", title)
                put("addedCount", addedCards.size)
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
                VibeAiActionChip(label = "Playlist '$title' creada (${addedCards.size} temas)", category = "playlist")
            )
        )
    }

    private suspend fun execAddToPlaylist(args: Map<String, JsonElement>): VibeAiToolExecutionResult {
        val target = args["playlist_title_or_id"].asStr().orEmpty().trim()
        val trackQuery = args["track_query"].asStr().orEmpty().trim()
        val state = store.state.value
        val pl = state.playlists.firstOrNull {
            it.id == target || it.title.equals(target, ignoreCase = true) || it.title.lowercase().contains(target.lowercase())
        } ?: return VibeAiToolExecutionResult(
            buildJsonObject { put("ok", false); put("error", "No encontré la playlist '$target'") }
        )

        if (trackQuery.isBlank()) {
            return VibeAiToolExecutionResult(buildJsonObject { put("ok", false); put("error", "Falta canción a agregar") })
        }

        val (localMatches, ytMatches) = searchRealTracks(trackQuery, 3)
        if (ytMatches.isNotEmpty()) {
            val yt = ytMatches.first()
            val added = withContext(Dispatchers.Main) {
                store.addYouTubeToLocalPlaylist(pl.id, yt)
            }
            return VibeAiToolExecutionResult(
                payload = buildJsonObject { put("ok", added); put("playlist", pl.title); put("track", yt.title) },
                discoveredCards = listOf(toCard(yt)),
                actionChips = listOf(VibeAiActionChip(label = "Agregada a '${pl.title}'", category = "playlist"))
            )
        }
        if (localMatches.isNotEmpty()) {
            val tr = localMatches.first()
            val added = withContext(Dispatchers.Main) {
                store.addToPlaylist(pl.id, tr.id)
            }
            return VibeAiToolExecutionResult(
                payload = buildJsonObject { put("ok", added); put("playlist", pl.title); put("track", tr.title) },
                discoveredCards = listOf(toCard(tr)),
                actionChips = listOf(VibeAiActionChip(label = "Agregada a '${pl.title}'", category = "playlist"))
            )
        }
        return VibeAiToolExecutionResult(buildJsonObject { put("ok", false); put("error", "No se encontró '$trackQuery'") })
    }

    private fun execGetUserLibrary(): VibeAiToolExecutionResult {
        val s = store.state.value
        val mem = memoryProvider()
        val cards = mutableListOf<VibeAiMusicCard>()
        val likedLocal = s.liked.mapNotNull { Catalog.getTrack(it, s.localTracks) }
        s.ytLiked.take(4).forEach { ytCacheById[it.videoId] = it; cards.add(toCard(it)) }
        likedLocal.take(4).forEach { cards.add(toCard(it)) }

        val followedNames = (s.followed.map { fid ->
            Catalog.artists.firstOrNull { it.id == fid }?.name ?: fid
        } + s.favoriteArtists).distinct()

        val payload = buildJsonObject {
            put("ok", true)
            put("userName", s.displayUserName)
            put("playlists", buildJsonArray {
                s.playlists.take(20).forEach { pl ->
                    add(buildJsonObject {
                        put("id", pl.id)
                        put("title", pl.title)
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
        return VibeAiToolExecutionResult(payload = payload, discoveredCards = cards.take(6))
    }

    private suspend fun execToggleFavorite(args: Map<String, JsonElement>): VibeAiToolExecutionResult {
        val q = args["query"].asStr()
        val s = store.state.value
        if (q.isNullOrBlank()) {
            val yt = s.activeYouTubeTrack
            val local = s.currentTrack
            return withContext(Dispatchers.Main) {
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
                    else -> VibeAiToolExecutionResult(buildJsonObject { put("ok", false); put("error", "No hay pista activa") })
                }
            }
        }
        val (localMatches, ytMatches) = searchRealTracks(q, 2)
        return withContext(Dispatchers.Main) {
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
    }

    private fun execGetListeningStatistics(): VibeAiToolExecutionResult {
        val s = store.state.value
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val summary = ReplayStats.summarize(s.replayPlays, year)
        val payload = buildJsonObject {
            put("ok", true)
            put("year", year)
            put("totalMinutes", if (summary.usesTrackedDuration) summary.trackedMinutes else summary.estimatedMinutes)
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
        return VibeAiToolExecutionResult(payload = payload)
    }

    private suspend fun execNavigateToSection(args: Map<String, JsonElement>): VibeAiToolExecutionResult {
        val sec = args["section"].asStr()?.lowercase(Locale.ROOT).orEmpty()
        withContext(Dispatchers.Main) {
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
        return VibeAiToolExecutionResult(
            payload = buildJsonObject { put("ok", true); put("navigatedTo", sec) },
            actionChips = listOf(VibeAiActionChip(label = "Navegando a $sec", category = "nav"))
        )
    }

    private fun execSaveMusicalMemory(args: Map<String, JsonElement>): VibeAiToolExecutionResult {
        val cur = memoryProvider()
        if (!cur.enabled) {
            return VibeAiToolExecutionResult(
                buildJsonObject { put("ok", false); put("error", "La memoria musical está desactivada por el usuario.") }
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
        return VibeAiToolExecutionResult(
            payload = buildJsonObject { put("ok", true) },
            actionChips = listOf(VibeAiActionChip(label = "Preferencia guardada en Memoria Musical", category = "memory"))
        )
    }
}
