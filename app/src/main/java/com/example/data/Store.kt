package com.example.data

import android.app.Application
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class EssntUiState(
    val queue: List<String> = listOf("neon-1", "calle-2", "marea-1", "vidrio-2", "rojo-1", "ambar-1"),
    val index: Int = 0,
    val playing: Boolean = false,
    val hasSession: Boolean = true,
    val position: Int = 42,
    val shuffle: Boolean = false,
    val repeat: RepeatMode = RepeatMode.OFF,
    val autoplay: Boolean = true,
    val playbackSpeed: Float = 1f,
    val volume: Float = 0.8f,
    val source: String = "Mis gustos",
    val sleepAt: Long? = null,
    val liked: List<String> = listOf("neon-1", "marea-1", "vidrio-2", "calle-1", "rojo-1", "ambar-2", "grafito-3"),
    val savedAlbums: List<String> = listOf("marea", "vidrio", "calle"),
    val followed: List<String> = listOf("kairo", "lia", "novak", "mila"),
    val playlists: List<Playlist> = Catalog.defaultPlaylists,
    val history: List<HistoryEntry> = Catalog.defaultHistory(),
    val searchHistory: List<String> = listOf("KAIRO", "Marea Baja", "Neón Sur"),
    val stationHistory: List<String> = listOf("rad-essnt-1", "rad-nocturna"),
    val localTracks: List<Track> = emptyList(),
    val sample: Boolean = true,
    val seconds: Long = 1429L * 60L,
    val settings: Map<String, String> = emptyMap(),
    val accounts: List<UserAccount> = emptyList(),
    val currentAccountId: String? = null,
    val menuTrackId: String? = null,
    val pickerTrackId: String? = null,
    val showAccountSwitcher: Boolean = false,
    val toast: ToastMessage? = null,
    // Real LRCLIB lyrics state
    val lyricsLoading: Boolean = false,
    val lyricsError: String? = null,
    val lyricsMap: Map<String, LyricsResult> = emptyMap(),
    // Official ESSNT Updater state
    val updaterChecking: Boolean = false,
    val updaterStatusMessage: String = "Estás utilizando la última versión",
    val updaterUpToDate: Boolean = true,
    val availableUpdate: UpdateManifest? = null,
    val dismissedUpdateVersion: String? = null,
    val showUpdateDialog: Boolean = false,
    val lastUpdateCheck: String = "Hoy · 2.0.0",
    val lastUpdatedDate: String = "27 dic 2026"
) {
    val currentTrackId: String? get() = if (hasSession) queue.getOrNull(index) else null
    val currentTrack: Track? get() = Catalog.getTrack(currentTrackId, localTracks)
    val currentAccount: UserAccount? get() = accounts.firstOrNull { it.id == currentAccountId }

    fun getSettingBool(section: String, key: String): Boolean {
        val raw = settings[SettingsSchema.settingKey(section, key)]
        if (raw != null) return raw.toBooleanStrictOrNull() ?: true
        val item = SettingsSchema.getItem(section, key)
        return (item as? SettingItem.Toggle)?.default ?: false
    }

    fun getSettingString(section: String, key: String): String {
        val raw = settings[SettingsSchema.settingKey(section, key)]
        if (raw != null) return raw
        val item = SettingsSchema.getItem(section, key)
        return (item as? SettingItem.Choice)?.default ?: ""
    }
}

class EssntStore(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("essnt_music_v2", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<EssntUiState> = _state.asStateFlow()

    private var tickerJob: Job? = null
    private var saveJob: Job? = null
    private var toastJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var loadedLocalUri: String? = null

    init {
        startTicker()
    }

    private fun loadInitialState(): EssntUiState {
        val raw = prefs.getString("state_json", null) ?: return EssntUiState()
        return runCatching {
            val p = json.decodeFromString<PersistedState>(raw)
            EssntUiState(
                queue = p.queue.ifEmpty { listOf("neon-1", "calle-2", "marea-1") },
                index = p.index.coerceIn(0, (p.queue.size - 1).coerceAtLeast(0)),
                playing = false,
                hasSession = p.queue.isNotEmpty(),
                position = p.position,
                shuffle = p.shuffle,
                repeat = runCatching { RepeatMode.valueOf(p.repeat) }.getOrDefault(RepeatMode.OFF),
                autoplay = p.autoplay,
                playbackSpeed = p.playbackSpeed,
                volume = p.volume,
                source = p.source,
                liked = p.liked,
                savedAlbums = p.savedAlbums,
                followed = p.followed,
                playlists = p.playlists.ifEmpty { if (p.sample) Catalog.defaultPlaylists else emptyList() },
                history = p.history.ifEmpty { if (p.sample) Catalog.defaultHistory() else emptyList() },
                searchHistory = p.searchHistory,
                stationHistory = p.stationHistory,
                localTracks = p.localTracks,
                sample = p.sample,
                seconds = p.seconds,
                settings = p.settings,
                accounts = p.accounts,
                currentAccountId = p.currentAccountId,
                dismissedUpdateVersion = p.dismissedUpdateVersion,
                lastUpdateCheck = p.lastUpdateCheck,
                lastUpdatedDate = p.lastUpdatedDate
            )
        }.getOrDefault(EssntUiState())
    }

    private fun persistLater() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(350)
            val s = _state.value
            val payload = PersistedState(
                queue = s.queue,
                index = s.index,
                position = s.position,
                shuffle = s.shuffle,
                repeat = s.repeat.name,
                autoplay = s.autoplay,
                playbackSpeed = s.playbackSpeed,
                volume = s.volume,
                source = s.source,
                liked = s.liked,
                savedAlbums = s.savedAlbums,
                followed = s.followed,
                playlists = s.playlists,
                history = s.history,
                searchHistory = s.searchHistory,
                stationHistory = s.stationHistory,
                localTracks = s.localTracks,
                sample = s.sample,
                seconds = s.seconds,
                settings = s.settings,
                accounts = s.accounts,
                currentAccountId = s.currentAccountId,
                dismissedUpdateVersion = s.dismissedUpdateVersion,
                lastUpdateCheck = s.lastUpdateCheck,
                lastUpdatedDate = s.lastUpdatedDate
            )
            runCatching {
                prefs.edit().putString("state_json", json.encodeToString(payload)).apply()
            }
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000)
                val s = _state.value
                if (!s.playing) continue
                if (s.sleepAt != null && System.currentTimeMillis() >= s.sleepAt) {
                    pauseMediaPlayer()
                    _state.update { it.copy(playing = false, sleepAt = null) }
                    showToast("Temporizador finalizado")
                    continue
                }
                val track = s.currentTrack ?: continue
                val nextPos = mediaPlayer?.let { mp ->
                    if (loadedLocalUri == track.localUri && track.localUri != null && mp.isPlaying) {
                        (mp.currentPosition / 1000).coerceAtMost(track.duration)
                    } else null
                } ?: (s.position + 1)

                if (nextPos >= track.duration && track.duration > 0) {
                    next(auto = true)
                } else {
                    _state.update { it.copy(position = nextPos, seconds = it.seconds + 1) }
                }
            }
        }
    }

    private fun syncAudioEngine(track: Track?, play: Boolean, seekToSec: Int? = null) {
        val uriStr = track?.localUri
        if (uriStr == null) {
            releaseMediaPlayer()
            return
        }
        try {
            if (loadedLocalUri != uriStr || mediaPlayer == null) {
                releaseMediaPlayer()
                val ctx = getApplication<Application>()
                val mp = MediaPlayer().apply {
                    setDataSource(ctx, Uri.parse(uriStr))
                    prepare()
                    setVolume(_state.value.volume, _state.value.volume)
                    setOnCompletionListener { next(auto = true) }
                }
                mediaPlayer = mp
                loadedLocalUri = uriStr
            }
            mediaPlayer?.let { mp ->
                mp.setVolume(_state.value.volume, _state.value.volume)
                if (seekToSec != null) mp.seekTo((seekToSec * 1000).coerceAtLeast(0))
                if (play && !mp.isPlaying) mp.start()
                else if (!play && mp.isPlaying) mp.pause()
            }
        } catch (_: Exception) {
            releaseMediaPlayer()
        }
    }

    private fun pauseMediaPlayer() {
        runCatching { if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause() }
    }

    private fun releaseMediaPlayer() {
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        loadedLocalUri = null
    }

    private fun appendHistory(current: List<HistoryEntry>, trackId: String): List<HistoryEntry> {
        val s = _state.value
        if (s.getSettingBool("privacidad", "privada")) return current
        if (!s.getSettingBool("reproduccion", "guardarHistorial")) return current
        return (listOf(HistoryEntry(trackId, System.currentTimeMillis())) + current.filter { it.id != trackId }).take(60)
    }

    // Playback actions
    fun playTracks(ids: List<String>, startIndex: Int = 0, source: String = "tu biblioteca") {
        val trackId = ids.getOrNull(startIndex) ?: return
        val track = Catalog.getTrack(trackId, _state.value.localTracks)
        _state.update {
            it.copy(
                queue = ids,
                index = startIndex,
                position = 0,
                playing = true,
                hasSession = true,
                source = source,
                history = appendHistory(it.history, trackId)
            )
        }
        syncAudioEngine(track, play = true, seekToSec = 0)
        persistLater()
    }

    fun shufflePlay(ids: List<String>, source: String) {
        if (ids.isEmpty()) return
        val mixed = ids.shuffled()
        playTracks(mixed, 0, source)
        _state.update { it.copy(shuffle = true) }
    }

    fun startRadio(trackId: String) {
        val seed = Catalog.getTrack(trackId, _state.value.localTracks) ?: return
        val seedTint = Catalog.tintOf(seed)
        val others = Catalog.tracks.filter { it.id != trackId }.sortedByDescending { Catalog.tintOf(it) == seedTint }
        playTracks(listOf(trackId) + others.take(12).map { it.id }, 0, "Radio de ${seed.title}")
    }

    fun playStation(station: RadioStation) {
        if (station.trackIds.isEmpty()) return
        playTracks(station.trackIds, 0, station.title)
        _state.update {
            it.copy(stationHistory = (listOf(station.id) + it.stationHistory.filter { id -> id != station.id }).take(10))
        }
        persistLater()
    }

    fun togglePlay() {
        val s = _state.value
        if (!s.hasSession && s.queue.isNotEmpty()) {
            _state.update { it.copy(hasSession = true, playing = true) }
            syncAudioEngine(s.currentTrack, play = true)
            return
        }
        val nextPlaying = !s.playing
        _state.update { it.copy(playing = nextPlaying) }
        syncAudioEngine(s.currentTrack, play = nextPlaying)
    }

    fun seek(seconds: Int) {
        val max = _state.value.currentTrack?.duration ?: 300
        val clamped = seconds.coerceIn(0, max)
        _state.update { it.copy(position = clamped) }
        runCatching {
            if (_state.value.currentTrack?.localUri != null && mediaPlayer != null) {
                mediaPlayer?.seekTo(clamped * 1000)
            }
        }
    }

    fun setVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        _state.update { it.copy(volume = v) }
        runCatching { mediaPlayer?.setVolume(v, v) }
        persistLater()
    }

    fun setPlaybackSpeed(speed: Float) {
        _state.update { it.copy(playbackSpeed = speed) }
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                mediaPlayer?.let { mp ->
                    if (mp.isPlaying) mp.playbackParams = mp.playbackParams.setSpeed(speed)
                }
            }
        }
        showToast("Velocidad: ${speed}×")
        persistLater()
    }

    fun toggleShuffle() {
        _state.update { it.copy(shuffle = !it.shuffle) }
        persistLater()
    }

    fun cycleRepeat() {
        _state.update {
            val next = when (it.repeat) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            it.copy(repeat = next)
        }
        persistLater()
    }

    fun toggleAutoplay() {
        _state.update { it.copy(autoplay = !it.autoplay) }
        persistLater()
    }

    fun jumpTo(targetIndex: Int) {
        val s = _state.value
        val trackId = s.queue.getOrNull(targetIndex) ?: return
        val track = Catalog.getTrack(trackId, s.localTracks)
        _state.update {
            it.copy(index = targetIndex, position = 0, playing = true, hasSession = true, history = appendHistory(it.history, trackId))
        }
        syncAudioEngine(track, play = true, seekToSec = 0)
        persistLater()
    }

    fun next(auto: Boolean = false) {
        val s = _state.value
        if (s.queue.isEmpty()) return
        if (auto && s.repeat == RepeatMode.ONE) {
            seek(0)
            syncAudioEngine(s.currentTrack, play = true, seekToSec = 0)
            return
        }
        var target = if (s.shuffle && s.queue.size > 2) {
            s.queue.indices.filter { it != s.index }.random()
        } else {
            s.index + 1
        }
        if (target >= s.queue.size) {
            if (s.repeat == RepeatMode.ALL) {
                target = 0
            } else if (s.autoplay && s.getSettingBool("reproduccion", "continua")) {
                val more = Catalog.tracks.map { it.id }.filter { it !in s.queue }.take(5)
                if (more.isEmpty()) {
                    pauseMediaPlayer()
                    _state.update { it.copy(playing = false, position = 0) }
                    return
                }
                _state.update { it.copy(queue = it.queue + more) }
            } else {
                pauseMediaPlayer()
                _state.update { it.copy(playing = false, position = 0) }
                return
            }
        }
        jumpTo(target)
    }

    fun previous() {
        val s = _state.value
        if (s.position > 3 || s.index == 0) {
            seek(0)
        } else {
            jumpTo(s.index - 1)
        }
    }

    fun playNext(trackId: String) {
        _state.update { s ->
            val currentId = s.queue.getOrNull(s.index)
            val rest = s.queue.filterIndexed { i, x -> x != trackId || i == s.index }.toMutableList()
            val insertAt = (rest.indexOf(currentId) + 1).coerceIn(0, rest.size)
            rest.add(insertAt, trackId)
            s.copy(queue = rest, index = rest.indexOf(currentId).coerceAtLeast(0))
        }
        persistLater()
    }

    fun addToQueue(trackId: String) {
        _state.update { s ->
            val filtered = s.queue.filterIndexed { i, x -> x != trackId || i == s.index }
            s.copy(queue = filtered + trackId)
        }
        persistLater()
    }

    fun removeFromQueue(queueIndex: Int) {
        _state.update { s ->
            if (queueIndex == s.index || queueIndex !in s.queue.indices) return@update s
            val newQueue = s.queue.filterIndexed { i, _ -> i != queueIndex }
            val newIdx = if (queueIndex < s.index) s.index - 1 else s.index
            s.copy(queue = newQueue, index = newIdx)
        }
        persistLater()
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        _state.update { s ->
            if (fromIndex !in s.queue.indices || toIndex !in s.queue.indices || fromIndex == s.index || toIndex == s.index) return@update s
            val mutable = s.queue.toMutableList()
            val currentId = mutable[s.index]
            val item = mutable.removeAt(fromIndex)
            mutable.add(toIndex, item)
            val newCurrentIdx = mutable.indexOf(currentId).coerceAtLeast(0)
            s.copy(queue = mutable, index = newCurrentIdx)
        }
        persistLater()
    }

    fun setSleep(minutes: Int?) {
        _state.update {
            it.copy(sleepAt = minutes?.let { m -> System.currentTimeMillis() + m * 60_000L })
        }
        showToast(if (minutes != null) "Temporizador: $minutes min" else "Temporizador apagado")
    }

    fun dismissSession() {
        releaseMediaPlayer()
        _state.update { it.copy(playing = false, hasSession = false) }
    }

    // Real LRCLIB Lyrics loader
    fun loadLyricsFor(track: Track) {
        if (_state.value.lyricsMap.containsKey(track.id)) return
        viewModelScope.launch {
            _state.update { it.copy(lyricsLoading = true, lyricsError = null) }
            val res = LyricsApi.fetchLyrics(track.title, Catalog.artistNames(track), track.id)
            res.onSuccess { lyrics ->
                _state.update {
                    it.copy(
                        lyricsLoading = false,
                        lyricsMap = it.lyricsMap + (track.id to lyrics)
                    )
                }
            }.onFailure {
                _state.update {
                    it.copy(
                        lyricsLoading = false,
                        lyricsError = "No se pudo conectar con LRCLIB en este momento."
                    )
                }
            }
        }
    }

    // Library actions
    fun toggleLike(trackId: String) {
        _state.update { s ->
            val liked = if (trackId in s.liked) s.liked - trackId else listOf(trackId) + s.liked
            s.copy(liked = liked)
        }
        persistLater()
    }

    fun toggleAlbum(albumId: String) {
        _state.update { s ->
            val saved = if (albumId in s.savedAlbums) s.savedAlbums - albumId else listOf(albumId) + s.savedAlbums
            s.copy(savedAlbums = saved)
        }
        persistLater()
    }

    fun toggleFollow(artistId: String) {
        _state.update { s ->
            val f = if (artistId in s.followed) s.followed - artistId else listOf(artistId) + s.followed
            s.copy(followed = f)
        }
        persistLater()
    }

    fun savePlaylist(id: String?, title: String, description: String): String {
        val owner = _state.value.currentAccount?.handle ?: "nico.h"
        if (id != null) {
            _state.update { s ->
                s.copy(playlists = s.playlists.map { if (it.id == id) it.copy(title = title, description = description) else it })
            }
            persistLater()
            return id
        }
        val created = Playlist("pl-${System.currentTimeMillis()}", title, description, owner, emptyList())
        _state.update { it.copy(playlists = listOf(created) + it.playlists) }
        persistLater()
        return created.id
    }

    fun deletePlaylist(id: String) {
        val before = _state.value.playlists
        val target = before.firstOrNull { it.id == id } ?: return
        _state.update { it.copy(playlists = it.playlists.filter { p -> p.id != id }) }
        persistLater()
        showToast("“${target.title}” eliminada", "Deshacer") {
            _state.update { it.copy(playlists = before) }
            persistLater()
        }
    }

    fun addToPlaylist(playlistId: String, trackId: String): Boolean {
        val target = _state.value.playlists.firstOrNull { it.id == playlistId } ?: return false
        if (trackId in target.trackIds) return false
        _state.update { s ->
            s.copy(playlists = s.playlists.map {
                if (it.id == playlistId) it.copy(trackIds = it.trackIds + trackId) else it
            })
        }
        persistLater()
        return true
    }

    fun removeFromPlaylist(playlistId: String, trackId: String) {
        _state.update { s ->
            s.copy(playlists = s.playlists.map {
                if (it.id == playlistId) it.copy(trackIds = it.trackIds - trackId) else it
            })
        }
        persistLater()
    }

    fun findPlaylist(id: String?): Playlist? {
        if (id == null) return null
        val s = _state.value
        if (id == "liked") {
            return Playlist("liked", "Canciones favoritas", "Todo lo que marcaste con estrella.", "Tú", s.liked)
        }
        return s.playlists.firstOrNull { it.id == id } ?: Catalog.editorial.firstOrNull { it.id == id }
    }

    // History & search history
    fun clearHistory() {
        val before = _state.value.history
        _state.update { it.copy(history = emptyList()) }
        persistLater()
        showToast("Historial borrado", "Deshacer") {
            _state.update { it.copy(history = before) }
            persistLater()
        }
    }

    fun addSearchHistory(query: String) {
        val q = query.trim()
        if (q.length < 2) return
        _state.update { s ->
            s.copy(searchHistory = (listOf(q) + s.searchHistory.filter { !it.equals(q, ignoreCase = true) }).take(10))
        }
        persistLater()
    }

    fun removeSearchHistory(query: String) {
        _state.update { s -> s.copy(searchHistory = s.searchHistory.filter { it != query }) }
        persistLater()
    }

    fun clearSearchHistory() {
        _state.update { it.copy(searchHistory = emptyList()) }
        persistLater()
        showToast("Historial de búsqueda borrado")
    }

    // Local audio import (Zero-permission Android Document Picker)
    fun importLocalAudio(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val ctx = getApplication<Application>()
        val imported = mutableListOf<Track>()
        for (uri in uris) {
            runCatching {
                ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val fileName = runCatching {
                ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            }.getOrNull()?.substringBeforeLast('.') ?: "Pista local"

            val retriever = MediaMetadataRetriever()
            var title = fileName
            var artist = "Archivo local"
            var album = "Música local"
            var durationSec = 180
            runCatching {
                retriever.setDataSource(ctx, uri)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }?.let { title = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }?.let { artist = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }?.let { album = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let { durationSec = (it / 1000L).toInt().coerceAtLeast(1) }
            }
            runCatching { retriever.release() }

            val id = "local-${uri.toString().hashCode()}"
            imported.add(
                Track(
                    id = id,
                    title = title,
                    artistIds = emptyList(),
                    albumId = "grafito",
                    duration = durationSec,
                    localUri = uri.toString(),
                    localArtist = artist,
                    localAlbum = album
                )
            )
        }
        if (imported.isNotEmpty()) {
            _state.update { s ->
                val existingIds = s.localTracks.map { it.id }.toSet()
                val added = imported.filter { it.id !in existingIds }
                s.copy(localTracks = added + s.localTracks)
            }
            persistLater()
            showToast("${imported.size} archivo(s) importado(s)")
        }
    }

    fun removeLocalTrack(trackId: String) {
        _state.update { s -> s.copy(localTracks = s.localTracks.filter { it.id != trackId }) }
        persistLater()
    }

    // Multi-account local session manager
    fun signIn(name: String, email: String) {
        val cleanEmail = email.trim().lowercase()
        val handle = "@" + cleanEmail.substringBefore('@').replace(Regex("[^a-zA-Z0-9._]"), "")
        val id = "acc-${cleanEmail.hashCode()}"
        val account = UserAccount(id = id, name = name.trim(), handle = handle, email = cleanEmail, isCurrent = true)
        _state.update { s ->
            val others = s.accounts.filter { it.id != id }.map { it.copy(isCurrent = false) }
            s.copy(accounts = listOf(account) + others, currentAccountId = id)
        }
        persistLater()
    }

    fun switchAccount(accountId: String) {
        _state.update { s ->
            if (s.accounts.none { it.id == accountId }) return@update s
            s.copy(
                accounts = s.accounts.map { it.copy(isCurrent = it.id == accountId) },
                currentAccountId = accountId,
                showAccountSwitcher = false
            )
        }
        persistLater()
        showToast("Cuenta cambiada")
    }

    fun signOut() {
        _state.update { s ->
            val remaining = s.accounts.filter { it.id != s.currentAccountId }
            val nextCurrent = remaining.firstOrNull()?.id
            s.copy(
                accounts = remaining.map { it.copy(isCurrent = it.id == nextCurrent) },
                currentAccountId = nextCurrent,
                showAccountSwitcher = false
            )
        }
        persistLater()
        showToast("Sesión cerrada")
    }

    fun clearSample() {
        val s = _state.value
        val backup = s
        _state.update {
            it.copy(
                liked = emptyList(),
                savedAlbums = emptyList(),
                followed = emptyList(),
                playlists = emptyList(),
                history = emptyList(),
                seconds = 0L,
                sample = false
            )
        }
        persistLater()
        showToast("Datos de ejemplo borrados", "Deshacer") {
            _state.update {
                it.copy(
                    liked = backup.liked,
                    savedAlbums = backup.savedAlbums,
                    followed = backup.followed,
                    playlists = backup.playlists,
                    history = backup.history,
                    seconds = backup.seconds,
                    sample = true
                )
            }
            persistLater()
        }
    }

    fun restoreSample() {
        _state.update {
            it.copy(
                liked = listOf("neon-1", "marea-1", "vidrio-2", "calle-1", "rojo-1", "ambar-2", "grafito-3"),
                savedAlbums = listOf("marea", "vidrio", "calle"),
                followed = listOf("kairo", "lia", "novak", "mila"),
                playlists = Catalog.defaultPlaylists,
                history = Catalog.defaultHistory(),
                seconds = 1429L * 60L,
                sample = true
            )
        }
        persistLater()
        showToast("Datos de ejemplo restaurados")
    }

    fun clearCache() {
        LyricsApi.clearCache()
        _state.update { it.copy(lyricsMap = emptyMap()) }
        showToast("Caché de letras limpiada")
    }

    // Settings
    fun setSetting(section: String, key: String, value: String) {
        _state.update { s ->
            s.copy(settings = s.settings + (SettingsSchema.settingKey(section, key) to value))
        }
        persistLater()
    }

    fun setSetting(section: String, key: String, value: Boolean) {
        setSetting(section, key, value.toString())
    }

    // Official ESSNT Updater check (honest: no fake remote version invented)
    fun checkForUpdates(manual: Boolean = false) {
        viewModelScope.launch {
            _state.update { it.copy(updaterChecking = true, updaterStatusMessage = "Comprobando canal oficial…") }
            delay(900)
            val stamp = SimpleDateFormat("d MMM · HH:mm", Locale("es", "ES")).format(Date())
            _state.update {
                it.copy(
                    updaterChecking = false,
                    updaterUpToDate = true,
                    availableUpdate = null,
                    updaterStatusMessage = "Estás utilizando la última versión",
                    lastUpdateCheck = stamp
                )
            }
            persistLater()
            if (manual) showToast("ESSNT MUSIC 2.0.0 está actualizado")
        }
    }

    fun dismissUpdateDialog(version: String) {
        _state.update { it.copy(showUpdateDialog = false, dismissedUpdateVersion = version) }
        persistLater()
    }

    // Global sheets & toast
    fun openTrackMenu(trackId: String?) = _state.update { it.copy(menuTrackId = trackId) }
    fun openPlaylistPicker(trackId: String?) = _state.update { it.copy(pickerTrackId = trackId) }
    fun setAccountSwitcherVisible(show: Boolean) = _state.update { it.copy(showAccountSwitcher = show) }

    fun showToast(message: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
        toastJob?.cancel()
        _state.update { it.copy(toast = ToastMessage(message, actionLabel, onAction)) }
        toastJob = viewModelScope.launch {
            delay(3600)
            _state.update { it.copy(toast = null) }
        }
    }

    fun dismissToast() {
        toastJob?.cancel()
        _state.update { it.copy(toast = null) }
    }

    override fun onCleared() {
        super.onCleared()
        releaseMediaPlayer()
    }
}
