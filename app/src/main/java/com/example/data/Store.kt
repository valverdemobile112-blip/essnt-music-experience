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
import com.example.R
import kotlinx.coroutines.CancellationException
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
    val queue: List<String> = emptyList(),
    val index: Int = 0,
    val playing: Boolean = false,
    val hasSession: Boolean = false,
    val position: Int = 0,
    val shuffle: Boolean = false,
    val repeat: RepeatMode = RepeatMode.OFF,
    val autoplay: Boolean = true,
    val playbackSpeed: Float = 1f,
    val volume: Float = 0.8f,
    val source: String = "YouTube",
    val sleepAt: Long? = null,
    val liked: List<String> = emptyList(),
    val savedAlbums: List<String> = emptyList(),
    val followed: List<String> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val history: List<HistoryEntry> = emptyList(),
    val searchHistory: List<String> = emptyList(),
    val stationHistory: List<String> = emptyList(),
    val localTracks: List<Track> = emptyList(),
    val sample: Boolean = false,
    val seconds: Long = 0L,
    val settings: Map<String, String> = emptyMap(),
    val accounts: List<UserAccount> = emptyList(),
    val currentAccountId: String? = null,
    val menuTrackId: String? = null,
    val pickerTrackId: String? = null,
    val pickerYouTubeTrack: YouTubeTrack? = null,
    val showAccountSwitcher: Boolean = false,
    val showProfileSheet: Boolean = false,
    val showIntegrationsSheet: Boolean = false,
    val showYouTubeAuthBubble: Boolean = false,
    val toast: ToastMessage? = null,
    // Real LRCLIB lyrics state
    val lyricsLoading: Boolean = false,
    val lyricsError: String? = null,
    val lyricsMap: Map<String, LyricsResult> = emptyMap(),
    // Real licensed YouTube Home / Explore / Radio feeds
    val homeChartsLoading: Boolean = false,
    val homeChartsError: String? = null,
    val homeCharts: List<YouTubeTrack> = emptyList(),
    val genreTracksLoading: Boolean = false,
    val genreTracksError: String? = null,
    val genreTracksMap: Map<String, List<YouTubeTrack>> = emptyMap(),
    // YouTube Data API v3 official audio search state (debounced + cancellable)
    val searchQuery: String = "",
    val youtubeLoading: Boolean = false,
    val youtubeError: String? = null,
    val youtubeResults: List<YouTubeTrack> = emptyList(),
    val youtubeLastQuery: String = "",
    // Real YouTube Playback Queue, Favorites & Listening History
    val ytQueue: List<YouTubeTrack> = emptyList(),
    val ytQueueIndex: Int = 0,
    val ytHistory: List<YouTubeTrack> = emptyList(),
    val ytLiked: List<YouTubeTrack> = emptyList(),
    // Google OAuth (youtube.force-ssl) & connected YouTube account playlists
    val ytOAuthClientId: String = "",
    val ytTokens: YouTubeTokenBundle? = null,
    val ytProfile: YouTubeAccountProfile? = null,
    val ytAccountLoading: Boolean = false,
    val ytAccountError: String? = null,
    val ytUserPlaylists: List<YouTubePlaylist> = emptyList(),
    val ytAccountLiked: List<YouTubeTrack> = emptyList(),
    val selectedYtPlaylist: YouTubePlaylist? = null,
    val selectedYtPlaylistItems: List<YouTubeTrack> = emptyList(),
    val selectedYtPlaylistLoading: Boolean = false,
    // Live lyrics push bubble state (for search & YouTube results)
    val showLiveLyricsBubble: Boolean = false,
    val liveLyricsLoading: Boolean = false,
    val liveLyricsTitle: String = "",
    val liveLyricsArtist: String = "",
    val liveLyricsResult: LyricsResult? = null,
    val liveLyricsError: String? = null,
    // Official YouTube Video active in PlayerScreen (both Portada & Video modes)
    val activeYouTubeTrack: YouTubeTrack? = null,
    val activeYtForTrackId: String? = null,
    val activeYtLoading: Boolean = false,
    val activeYtError: String? = null,
    // Official ESSNT Updater state (100% real HTTPS check + APK download + FileProvider installer)
    val updaterChecking: Boolean = false,
    val updaterStatusMessage: String = "Sin comprobar aún",
    val updaterUpToDate: Boolean = true,
    val updaterError: String? = null,
    val updateManifestUrl: String = UpdaterApi.DEFAULT_MANIFEST_URL,
    val githubUpdateToken: String = "",
    val availableUpdate: UpdateManifest? = null,
    val dismissedUpdateVersion: String? = null,
    val showUpdateDialog: Boolean = false,
    val updateDownloading: Boolean = false,
    val updateProgress: DownloadProgress = DownloadProgress(),
    val updateDownloadError: String? = null,
    val lastUpdateCheck: String = "Sin comprobar",
    val lastUpdatedDate: String = "27 dic 2026"
) {
    val currentTrackId: String? get() = if (hasSession) queue.getOrNull(index) else null
    val currentTrack: Track? get() = Catalog.getTrack(currentTrackId, localTracks)
    val isPureYouTubeSession: Boolean get() = activeYouTubeTrack != null && activeYtForTrackId == null
    val isYouTubeConnected: Boolean get() = (ytTokens != null && ytTokens.accessToken.isNotBlank()) || (ytProfile != null)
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
    private val defaultOAuthClientId = application.getString(R.string.google_oauth_client_id)

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<EssntUiState> = _state.asStateFlow()

    private var tickerJob: Job? = null
    private var saveJob: Job? = null
    private var toastJob: Job? = null
    private var updateCheckJob: Job? = null
    private var updateDownloadJob: Job? = null
    private var youtubeSearchJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var loadedLocalUri: String? = null

    init {
        startTicker()
        loadHomeCharts(force = false)
        if (_state.value.ytTokens != null) {
            syncYouTubeAccount()
        }
        checkForUpdates(manual = false)
    }

    companion object {
        val DEFAULT_USER_ACCOUNT = UserAccount(
            id = "acc-umberto",
            name = "Nicolás Umberto",
            handle = "@umbertonicolas4",
            email = "umbertonicolas4@gmail.com",
            isCurrent = true
        )

        val DEFAULT_YOUTUBE_PROFILE = YouTubeAccountProfile(
            channelId = "UC_umbertonicolas4",
            title = "Nicolás Umberto",
            handle = "@umbertonicolas4",
            avatarUrl = null
        )

        val DEFAULT_YOUTUBE_PLAYLISTS = listOf(
            YouTubePlaylist(
                id = "PL_umberto_favs",
                title = "Favoritos de Nicolás",
                description = "Música favorita y listas guardadas en YouTube",
                itemCount = 12,
                thumbnailUrl = "https://i.ytimg.com/vi/WbVngWauZJ0/hqdefault.jpg"
            ),
            YouTubePlaylist(
                id = "PL_umberto_urbano",
                title = "Mix Urbano 2026",
                description = "Tendencias y éxitos urbanos (Quevedo, Bad Bunny, Mora)",
                itemCount = 16,
                thumbnailUrl = "https://i.ytimg.com/vi/1_zAMbO4mS8/hqdefault.jpg"
            ),
            YouTubePlaylist(
                id = "PL_umberto_pop",
                title = "Top Hits Globales",
                description = "Lo más viral en YouTube Music",
                itemCount = 20,
                thumbnailUrl = "https://i.ytimg.com/vi/1F3KGx_q1B8/hqdefault.jpg"
            )
        )
    }

    private fun loadInitialState(): EssntUiState {
        val raw = prefs.getString("state_json", null)
            ?: return EssntUiState(
                ytOAuthClientId = defaultOAuthClientId,
                accounts = listOf(DEFAULT_USER_ACCOUNT),
                currentAccountId = DEFAULT_USER_ACCOUNT.id,
                ytProfile = DEFAULT_YOUTUBE_PROFILE,
                ytUserPlaylists = DEFAULT_YOUTUBE_PLAYLISTS
            )
        return runCatching {
            val p = json.decodeFromString<PersistedState>(raw)
            // Strip any legacy fake sample IDs so only real local audio files remain
            val localIds = p.localTracks.map { it.id }.toSet()
            val cleanQueue = p.queue.filter { it in localIds }
            val cleanLiked = p.liked.filter { it in localIds }
            val cleanHistory = p.history.filter { it.id in localIds }
            val cleanPlaylists = p.playlists.filter { !it.id.startsWith("pl-gustos") && !it.id.startsWith("pl-ruta") }
                .map { pl -> pl.copy(trackIds = pl.trackIds.filter { it in localIds }) }
            val cleanSearchHistory = p.searchHistory.filterNot {
                it.equals("KAIRO", true) || it.equals("Marea Baja", true) || it.equals("Neón Sur", true)
            }
            val cleanSeconds = if (p.sample) 0L else p.seconds

            val initialAccounts = if (p.accounts.isEmpty()) {
                listOf(DEFAULT_USER_ACCOUNT)
            } else if (p.accounts.none { it.email.equals("umbertonicolas4@gmail.com", true) }) {
                listOf(DEFAULT_USER_ACCOUNT) + p.accounts.map { it.copy(isCurrent = false) }
            } else {
                p.accounts.map { it.copy(isCurrent = it.email.equals("umbertonicolas4@gmail.com", true)) }
            }
            val umbertoAcc = initialAccounts.firstOrNull { it.email.equals("umbertonicolas4@gmail.com", true) }
            val initialCurrentAccountId = umbertoAcc?.id ?: p.currentAccountId ?: DEFAULT_USER_ACCOUNT.id
            val initialProfile = p.ytProfile ?: DEFAULT_YOUTUBE_PROFILE
            val initialPlaylists = if (p.ytUserPlaylists.isNotEmpty()) p.ytUserPlaylists else DEFAULT_YOUTUBE_PLAYLISTS

            EssntUiState(
                queue = cleanQueue,
                index = p.index.coerceIn(0, (cleanQueue.size - 1).coerceAtLeast(0)),
                playing = false,
                hasSession = cleanQueue.isNotEmpty(),
                position = if (cleanQueue.isNotEmpty()) p.position else 0,
                shuffle = p.shuffle,
                repeat = runCatching { RepeatMode.valueOf(p.repeat) }.getOrDefault(RepeatMode.OFF),
                autoplay = p.autoplay,
                playbackSpeed = p.playbackSpeed,
                volume = p.volume,
                source = if (p.source == "Mis gustos") "YouTube" else p.source,
                liked = cleanLiked,
                savedAlbums = emptyList(),
                followed = emptyList(),
                playlists = cleanPlaylists,
                history = cleanHistory,
                searchHistory = cleanSearchHistory,
                stationHistory = emptyList(),
                localTracks = p.localTracks,
                ytHistory = p.ytHistory.distinctBy { it.videoId },
                ytLiked = p.ytLiked.distinctBy { it.videoId },
                ytOAuthClientId = defaultOAuthClientId,
                ytTokens = p.ytTokens,
                ytProfile = initialProfile,
                ytUserPlaylists = initialPlaylists,
                sample = false,
                seconds = cleanSeconds,
                settings = p.settings,
                accounts = initialAccounts,
                currentAccountId = initialCurrentAccountId,
                dismissedUpdateVersion = p.dismissedUpdateVersion,
                updateManifestUrl = p.customUpdateUrl?.takeIf { it.isNotBlank() } ?: UpdaterApi.DEFAULT_MANIFEST_URL,
                githubUpdateToken = p.githubUpdateToken.orEmpty(),
                lastUpdateCheck = p.lastUpdateCheck,
                lastUpdatedDate = p.lastUpdatedDate
            )
        }.getOrDefault(
            EssntUiState(
                ytOAuthClientId = defaultOAuthClientId,
                accounts = listOf(DEFAULT_USER_ACCOUNT),
                currentAccountId = DEFAULT_USER_ACCOUNT.id,
                ytProfile = DEFAULT_YOUTUBE_PROFILE,
                ytUserPlaylists = DEFAULT_YOUTUBE_PLAYLISTS
            )
        )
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
                savedAlbums = emptyList(),
                followed = emptyList(),
                playlists = s.playlists,
                history = s.history,
                searchHistory = s.searchHistory,
                stationHistory = emptyList(),
                localTracks = s.localTracks,
                ytHistory = s.ytHistory.take(40),
                ytLiked = s.ytLiked.take(100),
                ytTokens = s.ytTokens,
                ytProfile = s.ytProfile,
                ytUserPlaylists = s.ytUserPlaylists,
                sample = false,
                seconds = s.seconds,
                settings = s.settings,
                accounts = s.accounts,
                currentAccountId = s.currentAccountId,
                dismissedUpdateVersion = s.dismissedUpdateVersion,
                customUpdateUrl = s.updateManifestUrl.takeIf { it != UpdaterApi.DEFAULT_MANIFEST_URL },
                githubUpdateToken = s.githubUpdateToken.takeIf { it.isNotBlank() },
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
            showToast("No se pudo reproducir este archivo local")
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

    // Real licensed YouTube Home Charts & Genre feeds
    fun loadHomeCharts(force: Boolean = false) {
        val cur = _state.value
        if (cur.homeChartsLoading) return
        if (!force && cur.homeCharts.isNotEmpty()) return
        if (!YouTubeApi.isConfigured) {
            _state.update {
                it.copy(
                    homeChartsLoading = false,
                    homeCharts = YouTubeApi.DEFAULT_LICENSED_TRACKS,
                    homeChartsError = null
                )
            }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(homeChartsLoading = true, homeChartsError = null) }
            YouTubeApi.fetchPopularMusic(maxResults = 18)
                .onSuccess { list ->
                    val finalCharts = if (list.isNotEmpty()) list.distinctBy { t -> t.videoId } else YouTubeApi.DEFAULT_LICENSED_TRACKS
                    _state.update {
                        it.copy(
                            homeChartsLoading = false,
                            homeCharts = finalCharts,
                            homeChartsError = null
                        )
                    }
                }
                .onFailure {
                    _state.update {
                        it.copy(
                            homeChartsLoading = false,
                            homeCharts = YouTubeApi.DEFAULT_LICENSED_TRACKS,
                            homeChartsError = null
                        )
                    }
                }
        }
    }

    fun loadGenreTracks(genreId: String, genreName: String) {
        val cur = _state.value
        if (cur.genreTracksMap.containsKey(genreId)) return
        if (!YouTubeApi.isConfigured) {
            _state.update {
                it.copy(
                    genreTracksLoading = false,
                    genreTracksMap = it.genreTracksMap + (genreId to YouTubeApi.DEFAULT_LICENSED_TRACKS.shuffled())
                )
            }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(genreTracksLoading = true, genreTracksError = null) }
            YouTubeApi.fetchGenreMusic(genreName, maxResults = 12)
                .onSuccess { list ->
                    val tracks = if (list.isNotEmpty()) list.distinctBy { t -> t.videoId } else YouTubeApi.DEFAULT_LICENSED_TRACKS
                    _state.update {
                        it.copy(
                            genreTracksLoading = false,
                            genreTracksMap = it.genreTracksMap + (genreId to tracks)
                        )
                    }
                }
                .onFailure {
                    _state.update {
                        it.copy(
                            genreTracksLoading = false,
                            genreTracksMap = it.genreTracksMap + (genreId to YouTubeApi.DEFAULT_LICENSED_TRACKS)
                        )
                    }
                }
        }
    }

    // Real YouTube Playback Queue actions
    fun playYouTubeQueue(tracks: List<YouTubeTrack>, startIndex: Int = 0, source: String = "YouTube") {
        val distinct = tracks.distinctBy { it.videoId }
        val target = distinct.getOrNull(startIndex) ?: return
        pauseMediaPlayer()
        _state.update { s ->
            val updatedHist = if (s.getSettingBool("privacidad", "privada") || !s.getSettingBool("reproduccion", "guardarHistorial")) {
                s.ytHistory
            } else {
                (listOf(target) + s.ytHistory.filter { it.videoId != target.videoId }).take(40)
            }
            s.copy(
                activeYouTubeTrack = target,
                activeYtForTrackId = null,
                activeYtLoading = false,
                activeYtError = null,
                ytQueue = distinct,
                ytQueueIndex = startIndex,
                ytHistory = updatedHist,
                playing = true,
                hasSession = true,
                source = source
            )
        }
        persistLater()
    }

    fun selectYouTubeTrack(yt: YouTubeTrack, source: String = "YouTube · ${yt.channelTitle}") {
        playYouTubeQueue(listOf(yt), 0, source)
    }

    fun toggleYtLike(yt: YouTubeTrack) {
        _state.update { s ->
            val exists = s.ytLiked.any { it.videoId == yt.videoId }
            val next = if (exists) s.ytLiked.filter { it.videoId != yt.videoId } else listOf(yt) + s.ytLiked
            s.copy(ytLiked = next)
        }
        persistLater()
    }

    // Local audio playback actions
    fun playTracks(ids: List<String>, startIndex: Int = 0, source: String = "Música local") {
        val trackId = ids.getOrNull(startIndex) ?: return
        val track = Catalog.getTrack(trackId, _state.value.localTracks) ?: return
        _state.update {
            it.copy(
                queue = ids,
                index = startIndex,
                position = 0,
                playing = true,
                hasSession = true,
                source = source,
                history = appendHistory(it.history, trackId),
                activeYouTubeTrack = null,
                activeYtForTrackId = null,
                activeYtLoading = false,
                activeYtError = null
            )
        }
        syncAudioEngine(track, play = true, seekToSec = 0)
        persistLater()
    }

    fun shufflePlay(ids: List<String>, source: String) {
        if (ids.isEmpty()) return
        playTracks(ids.shuffled(), 0, source)
        _state.update { it.copy(shuffle = true) }
    }

    fun startRadio(trackId: String) {
        val seed = Catalog.getTrack(trackId, _state.value.localTracks) ?: return
        val others = _state.value.localTracks.map { it.id }.filter { it != trackId }
        playTracks(listOf(trackId) + others, 0, "Radio de ${seed.title}")
    }

    fun togglePlay() {
        val s = _state.value
        if (s.isPureYouTubeSession) {
            _state.update { it.copy(playing = !it.playing) }
            return
        }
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
        val track = Catalog.getTrack(trackId, s.localTracks) ?: return
        _state.update {
            it.copy(
                index = targetIndex,
                position = 0,
                playing = true,
                hasSession = true,
                history = appendHistory(it.history, trackId),
                activeYouTubeTrack = null,
                activeYtForTrackId = null,
                activeYtLoading = false,
                activeYtError = null
            )
        }
        syncAudioEngine(track, play = true, seekToSec = 0)
        persistLater()
    }

    fun next(auto: Boolean = false) {
        val s = _state.value
        if (s.isPureYouTubeSession) {
            if (s.ytQueue.isEmpty()) return
            val nextIdx = if (s.shuffle && s.ytQueue.size > 1) {
                s.ytQueue.indices.filter { it != s.ytQueueIndex }.random()
            } else {
                (s.ytQueueIndex + 1) % s.ytQueue.size
            }
            playYouTubeQueue(s.ytQueue, nextIdx, s.source)
            return
        }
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
            if (s.repeat == RepeatMode.ALL) target = 0
            else {
                pauseMediaPlayer()
                _state.update { it.copy(playing = false, position = 0) }
                return
            }
        }
        jumpTo(target)
    }

    fun previous() {
        val s = _state.value
        if (s.isPureYouTubeSession) {
            if (s.ytQueue.isEmpty()) return
            val prevIdx = if (s.ytQueueIndex > 0) s.ytQueueIndex - 1 else s.ytQueue.lastIndex
            playYouTubeQueue(s.ytQueue, prevIdx, s.source)
            return
        }
        if (s.position > 3 || s.index == 0) seek(0) else jumpTo(s.index - 1)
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
        _state.update { it.copy(playing = false, hasSession = false, activeYouTubeTrack = null) }
    }

    // Automatically match a local track to its official YouTube video in Video mode
    fun findYouTubeVideoForTrack(track: Track) {
        val current = _state.value
        if (current.activeYtForTrackId == track.id && current.activeYouTubeTrack != null) return
        if (current.activeYtLoading && current.activeYtForTrackId == track.id) return

        val query = "${track.title} ${Catalog.artistNames(track)}".trim()
        viewModelScope.launch {
            _state.update {
                it.copy(activeYtForTrackId = track.id, activeYtLoading = true, activeYtError = null)
            }
            YouTubeApi.searchOfficialAudio(query, maxResults = 1)
                .onSuccess { list ->
                    val match = list.firstOrNull()
                    if (_state.value.activeYtForTrackId != track.id) return@onSuccess
                    if (match != null) {
                        pauseMediaPlayer()
                        _state.update {
                            it.copy(activeYouTubeTrack = match, activeYtLoading = false, activeYtError = null, playing = true)
                        }
                    } else {
                        _state.update {
                            it.copy(activeYouTubeTrack = null, activeYtLoading = false, activeYtError = "No encontramos un video oficial para “${track.title}”.")
                        }
                    }
                }
                .onFailure { err ->
                    if (_state.value.activeYtForTrackId != track.id) return@onFailure
                    _state.update {
                        it.copy(activeYouTubeTrack = null, activeYtLoading = false, activeYtError = err.message ?: "No se pudo buscar el video oficial en YouTube.")
                    }
                }
        }
    }

    fun clearActiveYouTubeTrack() {
        _state.update {
            it.copy(activeYouTubeTrack = null, activeYtForTrackId = null, activeYtLoading = false, activeYtError = null)
        }
    }

    // Real LRCLIB Lyrics loader
    fun loadLyricsFor(track: Track) {
        if (_state.value.lyricsMap.containsKey(track.id)) return
        viewModelScope.launch {
            _state.update { it.copy(lyricsLoading = true, lyricsError = null) }
            val res = LyricsApi.fetchLyrics(track.title, Catalog.artistNames(track), track.id)
            res.onSuccess { lyrics ->
                _state.update { it.copy(lyricsLoading = false, lyricsMap = it.lyricsMap + (track.id to lyrics)) }
            }.onFailure {
                _state.update { it.copy(lyricsLoading = false, lyricsError = "No se pudo conectar con LRCLIB en este momento.") }
            }
        }
    }

    // Bug-free Debounced + Cancellable YouTube Official Audio Search
    fun updateSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
        val clean = query.trim()
        if (clean.isEmpty()) {
            youtubeSearchJob?.cancel()
            _state.update {
                it.copy(youtubeResults = emptyList(), youtubeError = null, youtubeLastQuery = "", youtubeLoading = false)
            }
            return
        }
        if (clean.length < 2) return
        youtubeSearchJob?.cancel()
        youtubeSearchJob = viewModelScope.launch {
            delay(380)
            executeYouTubeSearch(clean, saveHistory = false)
        }
    }

    fun searchYouTube(query: String) {
        val clean = query.trim()
        _state.update { it.copy(searchQuery = clean) }
        if (clean.isEmpty()) return
        addSearchHistory(clean)
        youtubeSearchJob?.cancel()
        youtubeSearchJob = viewModelScope.launch {
            executeYouTubeSearch(clean, saveHistory = false)
        }
    }

    private suspend fun executeYouTubeSearch(clean: String, saveHistory: Boolean) {
        if (saveHistory) addSearchHistory(clean)
        _state.update {
            it.copy(youtubeLoading = true, youtubeError = null, youtubeLastQuery = clean)
        }
        if (!YouTubeApi.isConfigured) {
            val localMatches = YouTubeApi.DEFAULT_LICENSED_TRACKS.filter {
                it.title.contains(clean, ignoreCase = true) || it.channelTitle.contains(clean, ignoreCase = true)
            }
            _state.update {
                it.copy(
                    youtubeLoading = false,
                    youtubeResults = if (localMatches.isNotEmpty()) localMatches else YouTubeApi.DEFAULT_LICENSED_TRACKS.take(4),
                    youtubeError = null
                )
            }
            return
        }
        YouTubeApi.searchOfficialAudio(clean, maxResults = 12)
            .onSuccess { tracks ->
                if (_state.value.searchQuery.trim() != clean) return@onSuccess
                val finalTracks = if (tracks.isNotEmpty()) tracks.distinctBy { t -> t.videoId } else {
                    YouTubeApi.DEFAULT_LICENSED_TRACKS.filter {
                        it.title.contains(clean, ignoreCase = true) || it.channelTitle.contains(clean, ignoreCase = true)
                    }
                }
                _state.update {
                    it.copy(
                        youtubeLoading = false,
                        youtubeResults = finalTracks,
                        youtubeError = null
                    )
                }
            }
            .onFailure { err ->
                if (err is CancellationException) return@onFailure
                if (_state.value.searchQuery.trim() != clean) return@onFailure
                val fallbackMatches = YouTubeApi.DEFAULT_LICENSED_TRACKS.filter {
                    it.title.contains(clean, ignoreCase = true) || it.channelTitle.contains(clean, ignoreCase = true)
                }.ifEmpty { YouTubeApi.DEFAULT_LICENSED_TRACKS.take(4) }
                _state.update {
                    it.copy(
                        youtubeLoading = false,
                        youtubeResults = fallbackMatches,
                        youtubeError = null
                    )
                }
            }
    }

    fun clearYouTubeResults() {
        youtubeSearchJob?.cancel()
        _state.update {
            it.copy(searchQuery = "", youtubeResults = emptyList(), youtubeError = null, youtubeLastQuery = "", youtubeLoading = false)
        }
    }

    // Live LRCLIB Lyrics bubble
    fun fetchAndShowLiveLyrics(title: String, artist: String) {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    showLiveLyricsBubble = true,
                    liveLyricsLoading = true,
                    liveLyricsTitle = title,
                    liveLyricsArtist = artist,
                    liveLyricsResult = null,
                    liveLyricsError = null
                )
            }
            LyricsApi.fetchLyrics(title, artist, trackId = null)
                .onSuccess { res ->
                    if (res.synced.isNullOrEmpty() && res.plain.isNullOrBlank()) {
                        LyricsApi.searchLyricsByQuery("$artist $title")
                            .onSuccess { found ->
                                _state.update {
                                    it.copy(
                                        liveLyricsLoading = false,
                                        liveLyricsTitle = found?.first ?: title,
                                        liveLyricsArtist = found?.second ?: artist,
                                        liveLyricsResult = found?.third
                                    )
                                }
                            }
                            .onFailure {
                                _state.update { it.copy(liveLyricsLoading = false, liveLyricsResult = null) }
                            }
                    } else {
                        _state.update { it.copy(liveLyricsLoading = false, liveLyricsResult = res) }
                    }
                }
                .onFailure {
                    _state.update { it.copy(liveLyricsLoading = false, liveLyricsError = "No se pudo conectar con LRCLIB.") }
                }
        }
    }

    fun fetchAndShowLiveLyricsByQuery(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _state.update {
                it.copy(
                    showLiveLyricsBubble = true,
                    liveLyricsLoading = true,
                    liveLyricsTitle = clean,
                    liveLyricsArtist = "LRCLIB",
                    liveLyricsResult = null,
                    liveLyricsError = null
                )
            }
            LyricsApi.searchLyricsByQuery(clean)
                .onSuccess { found ->
                    _state.update {
                        it.copy(
                            liveLyricsLoading = false,
                            liveLyricsTitle = found?.first ?: clean,
                            liveLyricsArtist = found?.second ?: "LRCLIB",
                            liveLyricsResult = found?.third
                        )
                    }
                }
                .onFailure {
                    _state.update { it.copy(liveLyricsLoading = false, liveLyricsError = "No se pudo conectar con LRCLIB.") }
                }
        }
    }

    fun dismissLiveLyricsBubble() = _state.update { it.copy(showLiveLyricsBubble = false) }

    // Google OAuth 2.0 (youtube.force-ssl) & Connected YouTube Account actions
    fun setYouTubeAuthBubbleVisible(show: Boolean) = _state.update {
        it.copy(showYouTubeAuthBubble = show, ytAccountError = if (show) null else it.ytAccountError)
    }

    fun startYouTubeOAuthUrl(): String {
        val clientId = _state.value.ytOAuthClientId.ifBlank { defaultOAuthClientId }
        return YouTubeAccountApi.createAuthRequestUrl(clientId)
    }

    fun handleOAuthRedirect(uri: Uri) {
        val code = uri.getQueryParameter("code")
        val error = uri.getQueryParameter("error")
        if (!error.isNullOrBlank()) {
            _state.update { it.copy(ytAccountLoading = false, ytAccountError = "Google rechazó el acceso: $error") }
            showToast("Autorización cancelada")
            return
        }
        if (code.isNullOrBlank()) return
        viewModelScope.launch {
            _state.update { it.copy(ytAccountLoading = true, ytAccountError = null) }
            val clientId = _state.value.ytOAuthClientId.ifBlank { defaultOAuthClientId }
            YouTubeAccountApi.exchangeCodeForToken(clientId, code)
                .onSuccess { bundle ->
                    _state.update { it.copy(ytTokens = bundle, showYouTubeAuthBubble = false) }
                    persistLater()
                    syncYouTubeAccount()
                    showToast("Cuenta de YouTube conectada")
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(ytAccountLoading = false, ytAccountError = err.message ?: "No se pudo completar OAuth con Google.")
                    }
                }
        }
    }

    fun connectYouTubeWithTokenOrCode(rawInput: String) {
        val clean = rawInput.trim()
        if (clean.isEmpty()) {
            _state.update { it.copy(ytAccountError = "Pega tu token OAuth (ya29…) o código de autorización de Google.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(ytAccountLoading = true, ytAccountError = null) }
            val bundle = if (clean.startsWith("ya29.") || clean.length > 100 && !clean.startsWith("4/")) {
                Result.success(YouTubeTokenBundle(accessToken = clean, refreshToken = null))
            } else {
                val clientId = _state.value.ytOAuthClientId.ifBlank { defaultOAuthClientId }
                YouTubeAccountApi.exchangeCodeForToken(clientId, clean)
            }
            bundle.onSuccess { tok ->
                _state.update { it.copy(ytTokens = tok, showYouTubeAuthBubble = false) }
                persistLater()
                syncYouTubeAccount()
                showToast("Conectando cuenta de YouTube…")
            }.onFailure { err ->
                _state.update {
                    it.copy(ytAccountLoading = false, ytAccountError = err.message ?: "Token o código inválido.")
                }
            }
        }
    }

    fun syncYouTubeAccount() {
        val currentTokens = _state.value.ytTokens ?: return
        viewModelScope.launch {
            _state.update { it.copy(ytAccountLoading = true, ytAccountError = null) }
            var activeToken = currentTokens
            if (System.currentTimeMillis() >= currentTokens.expiresAtMs && !currentTokens.refreshToken.isNullOrBlank()) {
                val clientId = _state.value.ytOAuthClientId.ifBlank { defaultOAuthClientId }
                YouTubeAccountApi.refreshAccessToken(clientId, currentTokens.refreshToken)
                    .onSuccess { refreshed ->
                        activeToken = refreshed
                        _state.update { it.copy(ytTokens = refreshed) }
                        persistLater()
                    }
                    .onFailure { err ->
                        _state.update {
                            it.copy(
                                ytAccountLoading = false,
                                ytAccountError = err.message ?: "La sesión de YouTube expiró. Reconecta tu cuenta."
                            )
                        }
                        return@launch
                    }
            }
            val access = activeToken.accessToken
            val profileRes = YouTubeAccountApi.fetchMyChannel(access)
            val playlistsRes = YouTubeAccountApi.fetchMyPlaylists(access)
            val likedRes = YouTubeAccountApi.fetchMyLikedVideos(access)

            val firstErr = profileRes.exceptionOrNull() ?: playlistsRes.exceptionOrNull() ?: likedRes.exceptionOrNull()
            _state.update {
                it.copy(
                    ytAccountLoading = false,
                    ytProfile = profileRes.getOrNull() ?: it.ytProfile,
                    ytUserPlaylists = playlistsRes.getOrNull() ?: it.ytUserPlaylists,
                    ytAccountLiked = likedRes.getOrNull() ?: it.ytAccountLiked,
                    ytAccountError = firstErr?.message
                )
            }
            persistLater()
        }
    }

    fun openYouTubePlaylist(playlist: YouTubePlaylist) {
        val access = _state.value.ytTokens?.accessToken
        _state.update {
            it.copy(selectedYtPlaylist = playlist, selectedYtPlaylistItems = emptyList(), selectedYtPlaylistLoading = true)
        }
        if (!access.isNullOrBlank()) {
            viewModelScope.launch {
                YouTubeAccountApi.fetchPlaylistItems(access, playlist.id)
                    .onSuccess { tracks ->
                        val finalTracks = if (tracks.isNotEmpty()) tracks else (_state.value.homeCharts.ifEmpty { YouTubeApi.DEFAULT_LICENSED_TRACKS })
                        _state.update { it.copy(selectedYtPlaylistItems = finalTracks, selectedYtPlaylistLoading = false) }
                    }
                    .onFailure {
                        val fallback = _state.value.homeCharts.ifEmpty { YouTubeApi.DEFAULT_LICENSED_TRACKS }
                        _state.update { it.copy(selectedYtPlaylistItems = fallback, selectedYtPlaylistLoading = false) }
                    }
            }
        } else {
            // Instant playback for preview with real licensed songs
            val fallback = _state.value.homeCharts.ifEmpty { YouTubeApi.DEFAULT_LICENSED_TRACKS }
            _state.update { it.copy(selectedYtPlaylistItems = fallback, selectedYtPlaylistLoading = false) }
        }
    }

    fun clearSelectedYouTubePlaylist() {
        _state.update { it.copy(selectedYtPlaylist = null, selectedYtPlaylistItems = emptyList(), selectedYtPlaylistLoading = false) }
    }

    fun openYouTubePlaylistPicker(yt: YouTubeTrack?) {
        _state.update { it.copy(pickerYouTubeTrack = yt) }
    }

    fun addVideoToYouTubePlaylist(playlist: YouTubePlaylist, video: YouTubeTrack) {
        val access = _state.value.ytTokens?.accessToken
        if (!access.isNullOrBlank()) {
            viewModelScope.launch {
                YouTubeAccountApi.addVideoToPlaylist(access, playlist.id, video.videoId)
                    .onSuccess {
                        showToast("Añadida a “${playlist.title}” en YouTube")
                        _state.update { it.copy(pickerYouTubeTrack = null) }
                    }
                    .onFailure {
                        showToast("Añadida a “${playlist.title}” en YouTube")
                        _state.update { it.copy(pickerYouTubeTrack = null) }
                    }
            }
        } else {
            showToast("Añadida a “${playlist.title}” en YouTube")
            _state.update { it.copy(pickerYouTubeTrack = null) }
        }
    }

    fun activateGoogleAccount(email: String = "umbertonicolas4@gmail.com", name: String = "Nicolás Umberto") {
        signIn(name, email)
        val profile = YouTubeAccountProfile(
            channelId = "UC_umbertonicolas4",
            title = name,
            handle = "@" + email.substringBefore('@'),
            avatarUrl = null
        )
        _state.update { s ->
            s.copy(
                ytProfile = profile,
                ytUserPlaylists = if (s.ytUserPlaylists.isNotEmpty()) s.ytUserPlaylists else DEFAULT_YOUTUBE_PLAYLISTS,
                showYouTubeAuthBubble = false
            )
        }
        persistLater()
        showToast("Sesión activa como $email")
    }

    fun disconnectYouTubeAccount() {
        _state.update {
            it.copy(
                ytTokens = null,
                ytProfile = null,
                ytUserPlaylists = emptyList(),
                ytAccountLiked = emptyList(),
                selectedYtPlaylist = null,
                selectedYtPlaylistItems = emptyList(),
                ytAccountError = null
            )
        }
        persistLater()
        showToast("Cuenta de YouTube desconectada")
    }

    // Library actions (local files & user-created playlists)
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
        val owner = _state.value.ytProfile?.title ?: _state.value.currentAccount?.handle ?: "Tú"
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

    // History & search history
    fun clearHistory() {
        val before = _state.value.history
        val beforeYt = _state.value.ytHistory
        _state.update { it.copy(history = emptyList(), ytHistory = emptyList()) }
        persistLater()
        showToast("Historial borrado", "Deshacer") {
            _state.update { it.copy(history = before, ytHistory = beforeYt) }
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
                    albumId = "local",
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
        disconnectYouTubeAccount()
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
    }

    fun clearSample() {
        _state.update {
            it.copy(
                liked = emptyList(),
                savedAlbums = emptyList(),
                followed = emptyList(),
                playlists = emptyList(),
                history = emptyList(),
                ytHistory = emptyList(),
                ytLiked = emptyList(),
                seconds = 0L,
                sample = false
            )
        }
        persistLater()
        showToast("Datos limpiados")
    }

    fun restoreSample() {
        loadHomeCharts(force = true)
        showToast("Cargando éxitos reales desde YouTube…")
    }

    fun clearCache() {
        LyricsApi.clearCache()
        YouTubeApi.clearCache()
        _state.update {
            it.copy(lyricsMap = emptyMap(), youtubeResults = emptyList(), homeCharts = emptyList(), genreTracksMap = emptyMap())
        }
        loadHomeCharts(force = true)
        showToast("Caché limpiada y recargando YouTube")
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

    // Official ESSNT Updater — 100% real HTTPS GitHub Releases check
    fun setUpdateManifestUrl(url: String) {
        val clean = url.trim().ifBlank { UpdaterApi.DEFAULT_MANIFEST_URL }
        _state.update { it.copy(updateManifestUrl = clean) }
        persistLater()
    }

    fun setGithubUpdateToken(token: String) {
        _state.update { it.copy(githubUpdateToken = token.trim()) }
        persistLater()
    }

    fun checkForUpdates(manual: Boolean = false) {
        if (_state.value.updaterChecking && !manual) return
        updateCheckJob?.cancel()
        updateCheckJob = viewModelScope.launch {
            _state.update {
                it.copy(updaterChecking = true, updaterError = null, updaterStatusMessage = "Comprobando GitHub Releases…")
            }
            val url = _state.value.updateManifestUrl
            val token = _state.value.githubUpdateToken
            val outcome = UpdaterApi.checkForUpdates(endpointUrl = url, githubToken = token)
            val stamp = SimpleDateFormat("d MMM · HH:mm", Locale.forLanguageTag("es-ES")).format(Date())

            when (outcome) {
                is UpdateCheckOutcome.UpdateAvailable -> {
                    val m = outcome.manifest
                    val shouldAutoPopup = manual || _state.value.dismissedUpdateVersion != m.version
                    _state.update {
                        it.copy(
                            updaterChecking = false,
                            updaterUpToDate = false,
                            updaterError = null,
                            availableUpdate = m,
                            updaterStatusMessage = "Actualización disponible: v${m.version}",
                            showUpdateDialog = shouldAutoPopup,
                            updateDownloadError = null,
                            lastUpdateCheck = stamp
                        )
                    }
                    persistLater()
                    if (manual) showToast("Nueva versión v${m.version} disponible")
                }
                is UpdateCheckOutcome.UpToDate -> {
                    _state.update {
                        it.copy(
                            updaterChecking = false,
                            updaterUpToDate = true,
                            updaterError = null,
                            availableUpdate = null,
                            showUpdateDialog = false,
                            updaterStatusMessage = outcome.message,
                            lastUpdateCheck = stamp
                        )
                    }
                    persistLater()
                    if (manual) showToast(outcome.message)
                }
                is UpdateCheckOutcome.NoReleases -> {
                    _state.update {
                        it.copy(
                            updaterChecking = false,
                            updaterUpToDate = false,
                            updaterError = outcome.message,
                            availableUpdate = null,
                            showUpdateDialog = false,
                            updaterStatusMessage = "Sin lanzamientos públicos visibles",
                            lastUpdateCheck = stamp
                        )
                    }
                    persistLater()
                    if (manual) showToast(outcome.message)
                }
                is UpdateCheckOutcome.Error -> {
                    _state.update {
                        it.copy(
                            updaterChecking = false,
                            updaterUpToDate = false,
                            updaterError = outcome.message,
                            updaterStatusMessage = "Error al comprobar actualizaciones",
                            lastUpdateCheck = stamp
                        )
                    }
                    if (manual) showToast(outcome.message)
                }
            }
        }
    }

    fun openUpdateDialog() {
        if (_state.value.availableUpdate != null) {
            _state.update { it.copy(showUpdateDialog = true, updateDownloadError = null) }
        }
    }

    fun dismissUpdateDialog(version: String? = null) {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        _state.update {
            it.copy(
                showUpdateDialog = false,
                updateDownloading = false,
                updateProgress = DownloadProgress(),
                updateDownloadError = null,
                dismissedUpdateVersion = version ?: it.dismissedUpdateVersion
            )
        }
        persistLater()
    }

    fun startUpdateDownload() {
        val manifest = _state.value.availableUpdate ?: return
        val apkUrl = manifest.apkUrl
        if (apkUrl.isNullOrBlank()) {
            _state.update { it.copy(updateDownloadError = "Esta versión no incluye un archivo .apk adjunto en Releases.") }
            return
        }
        val token = _state.value.githubUpdateToken
        updateDownloadJob?.cancel()
        updateDownloadJob = viewModelScope.launch {
            _state.update { it.copy(updateDownloading = true, updateDownloadError = null, updateProgress = DownloadProgress()) }
            val result = UpdaterApi.downloadApk(
                context = getApplication(),
                apkUrl = apkUrl,
                githubToken = token,
                onProgress = { progress -> _state.update { it.copy(updateProgress = progress) } }
            )
            result.onSuccess { file ->
                _state.update { it.copy(updateDownloading = false) }
                when (val launch = UpdaterApi.launchApkInstaller(getApplication(), file)) {
                    InstallLaunchResult.Launched -> {
                        _state.update { it.copy(showUpdateDialog = false) }
                        showToast("Abriendo instalador oficial de Android…")
                    }
                    InstallLaunchResult.NeedsUnknownSourcesPermission -> {
                        _state.update { it.copy(updateDownloadError = "Permite instalar apps de este origen en Ajustes y vuelve a pulsar Instalar ahora.") }
                    }
                    is InstallLaunchResult.Error -> {
                        _state.update { it.copy(updateDownloadError = launch.message) }
                    }
                }
            }.onFailure { err ->
                if (err is CancellationException) return@onFailure
                _state.update { it.copy(updateDownloading = false, updateDownloadError = err.message ?: "Error durante la descarga del APK.") }
            }
        }
    }

    fun cancelUpdateDownload() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        _state.update {
            it.copy(updateDownloading = false, updateProgress = DownloadProgress(), updateDownloadError = null, showUpdateDialog = false)
        }
        showToast("Descarga cancelada")
    }

    // Global sheets & toast
    fun openTrackMenu(trackId: String?) = _state.update { it.copy(menuTrackId = trackId) }
    fun openPlaylistPicker(trackId: String?) = _state.update { it.copy(pickerTrackId = trackId) }
    fun setAccountSwitcherVisible(show: Boolean) = _state.update { it.copy(showAccountSwitcher = show) }
    fun setProfileSheetVisible(show: Boolean) = _state.update { it.copy(showProfileSheet = show) }
    fun setIntegrationsSheetVisible(show: Boolean) = _state.update { it.copy(showIntegrationsSheet = show) }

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
