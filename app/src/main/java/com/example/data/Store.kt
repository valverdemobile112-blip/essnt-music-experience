package com.example.data

import android.app.Application
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.OpenableColumns
import com.example.core.EssntBackupManager
import com.example.core.EssntModuleId
import com.example.core.EssntModuleRegistry
import com.example.core.SmartLibraryAnalyzer
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.audio.RealAudioVisualizerEngine
import com.example.audio.RealSpectrumState
import com.example.service.EssntPlaybackService
import com.example.service.PlaybackServiceBridge
import com.example.ui.components.YouTubeDeckController
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import android.accounts.Account
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.coroutines.resume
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
    val volume: Float = 1.0f,
    val source: String = "YouTube",
    val sleepAt: Long? = null,
    val liked: List<String> = emptyList(),
    val savedAlbums: List<String> = emptyList(),
    val followed: List<String> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val downloadedPlaylists: List<DownloadedPlaylist> = emptyList(),
    val downloadingPlaylistIds: Set<String> = emptySet(),
    val storageStats: AppStorageStats = AppStorageStats(),
    val storageBreakdown: AppStorageBreakdown = AppStorageBreakdown(),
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
    val menuYouTubeTrack: YouTubeTrack? = null,
    val menuYouTubeContextPlaylistId: String? = null,
    val menuPlaylistTarget: PlaylistMenuTarget? = null,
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
    val translatedLyricsMap: Map<String, List<String>> = emptyMap(),
    val translatingLyricsKey: String? = null,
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
    // Play counts per YouTube song, kept for the Replay rankings (not capped like ytHistory)
    val replayPlays: List<ReplayPlay> = emptyList(),
    // Google OAuth (youtube.force-ssl) & connected YouTube account playlists
    val ytOAuthClientId: String = "",
    val ytTokens: YouTubeTokenBundle? = null,
    val ytProfile: YouTubeAccountProfile? = null,
    val ytAccountLoading: Boolean = false,
    val ytAccountError: String? = null,
    val ytNeedsReconnect: Boolean = false,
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
    val ytPosition: Int = 0,
    val ytPositionSec: Float = 0f,
    val ytDuration: Int = 0,
    val ytDurationSec: Float = 0f,
    val ytCrossfadeFactor: Float = 1f,
    val activeYtDeck: Int = 0,
    val outgoingYouTubeTrack: YouTubeTrack? = null,
    val outgoingYtDeck: Int = 1,
    val outgoingYtVolumeFactor: Float = 0f,
    val preCuedYouTubeTrack: YouTubeTrack? = null,
    val vibeHelloState: VibeHelloTransitionState? = null,
    val extremePowerDb: Float = 0f,
    val positionMs: Long = 0L,
    val ytSeekSerial: Long = 0L,
    val ytSeekTargetSec: Int = 0,
    // Real dynamic Artist Profiles (YouTube channel + iTunes albums)
    val followedArtists: List<String> = emptyList(),
    val artistProfile: DynamicArtistProfile? = null,
    val artistProfileLoading: Boolean = false,
    val artistProfileError: String? = null,
    val artistAlbumLoadingId: String? = null,
    // Official ESSNT Updater state (100% real HTTPS check + APK download + FileProvider installer)
    val updaterChecking: Boolean = false,
    val updaterStatusMessage: String = "Sin comprobar aún",
    val updaterUpToDate: Boolean = true,
    val updaterError: String? = null,
    val updateManifestUrl: String = UpdaterApi.DEFAULT_MANIFEST_URL,
    val githubUpdateToken: String = "",
    val updateChannel: UpdateChannel = UpdateChannel.STABLE,
    val availableUpdate: UpdateManifest? = null,
    val dismissedUpdateVersion: String? = null,
    val showUpdateDialog: Boolean = false,
    val updateDownloading: Boolean = false,
    val updateProgress: DownloadProgress = DownloadProgress(),
    val updateDownloadError: String? = null,
    val lastVerifiedSha256: String? = null,
    val lastUpdateCheck: String = "Sin comprobar",
    val lastUpdatedDate: String = "28 dic 2026",
    // Modular architecture, Flow sessions, My Dashboard APIs & Insights
    val flowSessions: List<FlowSession> = emptyList(),
    val disabledModules: Set<String> = emptySet(),
    val dashboardApis: List<DashboardApiConnection> = emptyList(),
    val ytAlbumLoading: Boolean = false,
    // First-launch onboarding, custom avatar, and Firebase Cloud sync state
    val onboardingCompleted: Boolean = false,
    val userFirstName: String = "",
    val userLastName: String = "",
    val favoriteGenres: List<String> = emptyList(),
    val favoriteArtists: List<String> = emptyList(),
    val userAvatar: AvatarConfig = AvatarConfig(),
    val googleAuthUid: String? = null,
    val googleAuthEmail: String? = null,
    val cloudSyncing: Boolean = false,
    val cloudRecoveredExistingProfile: Boolean = false,
    val cloudRecoverySummary: String? = null,
    val cloudError: String? = null
) {
    val currentTrackId: String? get() = if (hasSession) queue.getOrNull(index) else null
    val currentTrack: Track? get() = Catalog.getTrack(currentTrackId, localTracks)
    val isPureYouTubeSession: Boolean get() = activeYouTubeTrack != null && activeYtForTrackId == null
    val isYouTubeConnected: Boolean get() = (ytTokens != null && ytTokens.accessToken.isNotBlank()) || (ytProfile != null)
    val currentAccount: UserAccount? get() = accounts.firstOrNull { it.id == currentAccountId }
    val isSignedInWithGoogle: Boolean get() = !googleAuthUid.isNullOrBlank()
    val displayUserName: String
        get() = listOf(userFirstName, userLastName)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { currentAccount?.name ?: "Tu perfil" }

    fun getSettingBool(section: String, key: String): Boolean {
        val raw = settings[SettingsSchema.settingKey(section, key)]
        if (raw != null) return raw.toBooleanStrictOrNull() ?: true
        val item = SettingsSchema.getItem(section, key)
        return (item as? SettingItem.Toggle)?.default ?: false
    }

    val isUltraAudioActive: Boolean
        get() = getSettingBool("calidad", "ultraDsp") ||
            getSettingString("calidad", "wifi") == "ultra" ||
            getSettingString("calidad", "datos") == "ultra" ||
            getSettingString("calidad", "refuerzoVolumen") == "ultra"

    val isExtremeModeActive: Boolean
        get() = getSettingBool("calidad", "extremeMode")

    val extremeIntensity: Int
        get() = getSettingString("calidad", "extremeIntensity").toIntOrNull()?.coerceIn(0, 100) ?: 70

    val smartTranslationEnabled: Boolean
        get() = getSettingBool("idioma", "traduccionInteligente")

    val appLanguageCode: String
        get() = getSettingString("idioma", "appIdioma").ifBlank { "es" }

    val equalizerConfig: EqualizerStateConfig
        get() = EqPresetsCatalog.decode(
            rawJson = settings[EqPresetsCatalog.SETTINGS_KEY_EQ_CONFIG],
            legacyPresetKey = getSettingString("calidad", "ecualizador"),
            normalizeDefault = getSettingBool("calidad", "normalizar")
        )

    val gesturesConfig: GesturesManagerConfig
        get() = GesturesDefaults.decode(
            rawJson = settings[GesturesDefaults.SETTINGS_KEY_GESTURES_CONFIG],
            legacySwipeRight = getSettingBool("gestos", "deslizarSiguiente"),
            legacySwipeLeft = getSettingBool("gestos", "deslizarEliminar"),
            legacyCoverSwipe = getSettingBool("gestos", "deslizarReproductor"),
            legacyHaptics = getSettingBool("gestos", "hapticaGestos")
        )

    val registeredDevices: List<RegisteredDeviceRecord>
        get() = DevicesRegistryCodec.decode(settings[DevicesRegistryCodec.SETTINGS_KEY_DEVICES_JSON])

    val animationSpeedScale: Float
        get() = getSettingString("apariencia", "animSpeed").toFloatOrNull()?.coerceIn(0.5f, 1.8f) ?: 1.0f

    fun getSettingString(section: String, key: String): String {
        val raw = settings[SettingsSchema.settingKey(section, key)]
        if (raw != null) return raw
        val item = SettingsSchema.getItem(section, key)
        return (item as? SettingItem.Choice)?.default ?: ""
    }
}

class EssntStore(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("essnt_music_v2", Context.MODE_PRIVATE)
    private val migrationPrefs = application.getSharedPreferences("vibeats_v28_migrations", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val defaultOAuthClientId = application.getString(R.string.google_oauth_client_id)
    private val cloudRepo by lazy { CloudProfileRepository(application) }
    private val offlineDownloads by lazy { OfflineDownloadManager(application) }
    val vibeFlameManager by lazy { com.example.vibeflame.VibeFlameManager(application) }
    val vibeFlame: StateFlow<com.example.vibeflame.VibeFlameState> get() = vibeFlameManager.state

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<EssntUiState> = _state.asStateFlow()

    private var tickerJob: Job? = null
    private var saveJob: Job? = null
    private var toastJob: Job? = null
    private var updateCheckJob: Job? = null
    private var updateDownloadJob: Job? = null
    private var youtubeSearchJob: Job? = null
    private var profileObserverJob: Job? = null
    private var fadeJob: Job? = null
    private var fadeOutJob: Job? = null
    private var ytFadeInJob: Job? = null
    private var ytFadeOutJob: Job? = null
    private var unifiedCrossfadeJob: Job? = null
    private var preCueJob: Job? = null
    private var artistProfileJob: Job? = null
    private var lastStorageRefreshElapsedMs: Long = 0L
    private var mediaPlayer: MediaPlayer? = null
    private val realVisualizer = RealAudioVisualizerEngine(getApplication())
    val visualizerState: StateFlow<RealSpectrumState> = realVisualizer.state
    private var outgoingPlayer: MediaPlayer? = null
    private val extremeAudioEngine = com.example.audio.ExtremeAudioEngine()
    private val onlineAudioBooster = com.example.audio.OnlineAudioBooster()
    private val hardwareAudioMonitor by lazy {
        com.example.audio.HardwareAudioRouteMonitor(
            context = application,
            onAudioBecomingNoisy = {
                val cur = _state.value
                if (cur.getSettingBool("dispositivos", "pausarAlDesconectar") && cur.playing) {
                    setPlaybackPlaying(false)
                    showToast("Pausado al desconectar auriculares")
                }
            },
            onExternalOutputConnected = { deviceName ->
                val cur = _state.value
                if (cur.getSettingBool("dispositivos", "reanudarAlConectar") && cur.hasSession && !cur.playing) {
                    setPlaybackPlaying(true)
                    showToast("Reanudando en $deviceName")
                }
            }
        )
    }
    private var equalizer: Equalizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var bassBoost: BassBoost? = null
    private var loadedLocalUri: String? = null
    private var crossfadeTriggeredForTrackId: String? = null
    private var ytCrossfadeTriggeredVideoId: String? = null
    private var lastPreCuedVideoId: String? = null
    private var lastAutoEndedVideoId: String? = null
    private var lastAutoAdvanceAtMs: Long = 0L
    @Volatile
    private var ytTrackStartedAtMs: Long = 0L
    @Volatile
    private var ytActiveVideoHasStarted: Boolean = false
    @Volatile
    private var explicitUserPaused: Boolean = false
    @Volatile
    private var pausedByTransientFocusLoss: Boolean = false
    @Volatile
    private var transientPauseNudgeAtMs: Long = 0L
    @Volatile
    private var lastYtProgressAtMs: Long = 0L
    @Volatile
    private var lastYtSeekAtMs: Long = 0L
    @Volatile
    private var lastUnifiedTickElapsedMs: Long = 0L
    private var unifiedSubTick: Int = 0
    private var listeningAccumSec: Float = 0f
    private var vibeFlameAccumSec: Float = 0f
    private var activeListeningVideoId: String? = null
    private var completedCurrentYtVideoId: String? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private val audioManager by lazy {
        getApplication<Application>().getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { change ->
        val cur = _state.value
        // Chromium WebView manages its own Android AudioFocus for YouTube embeds.
        // Acting on focus callbacks here during YouTube playback caused Store and Chromium
        // to steal focus from each other and fire AUDIOFOCUS_LOSS ~0.5-1s after Play/skip.
        if (!shouldStoreManageAudioFocus(cur.activeYouTubeTrack != null)) {
            return@OnAudioFocusChangeListener
        }
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                explicitUserPaused = true
                pausedByTransientFocusLoss = false
                pauseMediaPlayer()
                _state.update { it.copy(playing = false) }
                syncPlaybackService()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                pausedByTransientFocusLoss = cur.playing
                pauseMediaPlayer()
                _state.update { it.copy(playing = false) }
                syncPlaybackService()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                val duck = (cur.volume * 0.35f).coerceIn(0f, 1f)
                runCatching { mediaPlayer?.setVolume(duck, duck) }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                val vol = cur.volume
                runCatching { mediaPlayer?.setVolume(vol, vol) }
                if (pausedByTransientFocusLoss && !explicitUserPaused && !cur.playing) {
                    pausedByTransientFocusLoss = false
                    togglePlay()
                }
            }
        }
    }

    init {
        PlaybackServiceBridge.onPlay = { setPlaybackPlaying(true) }
        PlaybackServiceBridge.onPause = { setPlaybackPlaying(false) }
        PlaybackServiceBridge.onTogglePlay = { togglePlay() }
        PlaybackServiceBridge.onNext = { next() }
        PlaybackServiceBridge.onPrevious = { previous() }
        PlaybackServiceBridge.onStop = { stopPlaybackAndService() }
        PlaybackServiceBridge.onBackgroundTick = {
            val s = _state.value
            if (s.playing && s.activeYouTubeTrack != null) {
                YouTubeDeckController.resumeTimers(s.activeYtDeck)
                if (s.outgoingYouTubeTrack != null) {
                    YouTubeDeckController.resumeTimers(s.outgoingYtDeck)
                }
            }
            val nowElapsed = SystemClock.elapsedRealtime()
            if (nowElapsed - lastUnifiedTickElapsedMs >= 180L) {
                viewModelScope.launch { processPlaybackTick(nowElapsed) }
            }
        }
        startTicker()
        refreshStorageStats()
        ensureCurrentDeviceRegistered()
        hardwareAudioMonitor.start()
        loadHomeCharts(force = false)
        backfillMissingReplayAlbums()
        if (migrationPrefs.getBoolean("v28_stats_reset_just_applied", false)) {
            migrationPrefs.edit().remove("v28_stats_reset_just_applied").apply()
            persistLater()
        }
        vibeFlameManager.refreshToday()
        if (_state.value.ytTokens != null) {
            syncYouTubeAccount()
        }
        val activeFirebaseUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (activeFirebaseUser != null) {
            _state.update {
                it.copy(
                    googleAuthUid = activeFirebaseUser.uid,
                    googleAuthEmail = activeFirebaseUser.email
                )
            }
            observeCloudProfile(activeFirebaseUser.uid)
        }
        checkForUpdates(manual = false)
    }

    private fun loadInitialState(): EssntUiState {
        val raw = prefs.getString("state_json", null)
            ?: return EssntUiState(
                ytOAuthClientId = defaultOAuthClientId,
                onboardingCompleted = false
            )
        return runCatching {
            val p = json.decodeFromString<PersistedState>(raw)
            // Strip any legacy fake sample IDs or hardcoded pre-seeded personal profile
            val localIds = p.localTracks.map { it.id }.toSet()
            val cleanQueue = p.queue.filter { it in localIds }
            val cleanLiked = p.liked.filter { it in localIds }
            val cleanHistory = p.history.filter { it.id in localIds }
            val cleanPlaylists = p.playlists.filter { !it.id.startsWith("pl-gustos") && !it.id.startsWith("pl-ruta") }
                .map { pl -> pl.copy(trackIds = pl.trackIds.filter { it in localIds }) }
            val cleanSearchHistory = p.searchHistory.filterNot {
                it.equals("KAIRO", true) || it.equals("Marea Baja", true) || it.equals("Neón Sur", true)
            }
            val needsV28Reset = !migrationPrefs.getBoolean("v28_stats_reset_done", false)
            if (needsV28Reset) {
                migrationPrefs.edit()
                    .putBoolean("v28_stats_reset_done", true)
                    .putBoolean("v28_stats_reset_just_applied", true)
                    .apply()
            }
            val cleanSeconds = if (p.sample || needsV28Reset) 0L else p.seconds
            val cleanReplayPlays = if (needsV28Reset) emptyList() else p.replayPlays.filter { it.track.videoId !in YouTubeApi.LEGACY_BROKEN_VIDEO_IDS }

            val cleanAccounts = p.accounts.filterNot {
                it.id == "acc-umberto" || it.email.equals("umbertonicolas4@gmail.com", true)
            }
            val initialCurrentAccountId = p.currentAccountId
                ?.takeIf { cid -> cleanAccounts.any { it.id == cid } }
                ?: cleanAccounts.firstOrNull()?.id
            val normalizedAccounts = cleanAccounts.map { it.copy(isCurrent = it.id == initialCurrentAccountId) }

            val cleanYtProfile = p.ytProfile?.takeUnless {
                it.channelId == "UC_umbertonicolas4" || it.handle.equals("@umbertonicolas4", true)
            }
            val brokenIds = YouTubeApi.LEGACY_BROKEN_VIDEO_IDS
            val cleanYtHistory = p.ytHistory.filter { it.videoId !in brokenIds }.distinctBy { it.videoId }
            val cleanYtLiked = p.ytLiked.filter { it.videoId !in brokenIds }.distinctBy { it.videoId }
            val cleanYtPlaylists = p.ytUserPlaylists.filterNot { it.id.startsWith("PL_umberto_") }

            val connectedYtOverride = p.dashboardApis
                .firstOrNull { it.provider == ApiProviderType.YOUTUBE && it.connected && it.apiKeyOrToken.isNotBlank() }
                ?.apiKeyOrToken
            YouTubeApi.setDashboardApiKeyOverride(connectedYtOverride)

            EssntUiState(
                onboardingCompleted = p.onboardingCompleted,
                userFirstName = p.firstName,
                userLastName = p.lastName,
                favoriteGenres = p.favoriteGenres,
                favoriteArtists = p.favoriteArtists,
                userAvatar = p.avatar,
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
                followedArtists = p.followedArtists.distinct(),
                playlists = cleanPlaylists,
                downloadedPlaylists = p.downloadedPlaylists,
                history = cleanHistory,
                searchHistory = cleanSearchHistory,
                stationHistory = emptyList(),
                localTracks = p.localTracks,
                ytHistory = cleanYtHistory,
                ytLiked = cleanYtLiked,
                replayPlays = cleanReplayPlays,
                ytOAuthClientId = defaultOAuthClientId,
                ytTokens = p.ytTokens,
                ytProfile = cleanYtProfile,
                ytUserPlaylists = cleanYtPlaylists,
                ytAccountLiked = p.ytAccountLiked.filter { it.videoId !in brokenIds }.distinctBy { it.videoId },
                sample = false,
                seconds = cleanSeconds,
                settings = p.settings,
                accounts = normalizedAccounts,
                currentAccountId = initialCurrentAccountId,
                dismissedUpdateVersion = p.dismissedUpdateVersion,
                updateManifestUrl = p.customUpdateUrl?.takeIf { it.isNotBlank() } ?: UpdaterApi.DEFAULT_MANIFEST_URL,
                githubUpdateToken = p.githubUpdateToken.orEmpty(),
                updateChannel = UpdateChannel.fromKey(p.updateChannel),
                lastUpdateCheck = p.lastUpdateCheck,
                lastUpdatedDate = p.lastUpdatedDate,
                flowSessions = p.flowSessions,
                disabledModules = p.disabledModules.toSet(),
                dashboardApis = p.dashboardApis.map { it.copy(verifying = false) }
            )
        }.getOrDefault(
            EssntUiState(
                ytOAuthClientId = defaultOAuthClientId,
                onboardingCompleted = false
            )
        )
    }

    private fun persistLater() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(350)
            val s = _state.value
            val payload = PersistedState(
                onboardingCompleted = s.onboardingCompleted,
                firstName = s.userFirstName,
                lastName = s.userLastName,
                favoriteGenres = s.favoriteGenres,
                favoriteArtists = s.favoriteArtists,
                avatar = s.userAvatar,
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
                followedArtists = s.followedArtists.distinct(),
                playlists = s.playlists,
                downloadedPlaylists = s.downloadedPlaylists,
                history = s.history,
                searchHistory = s.searchHistory,
                stationHistory = emptyList(),
                localTracks = s.localTracks,
                ytHistory = s.ytHistory.take(100),
                ytLiked = s.ytLiked.take(300),
                replayPlays = s.replayPlays.take(ReplayStats.MAX_ENTRIES),
                ytTokens = s.ytTokens,
                ytProfile = s.ytProfile,
                ytUserPlaylists = s.ytUserPlaylists,
                ytAccountLiked = s.ytAccountLiked.take(200),
                sample = false,
                seconds = s.seconds,
                settings = s.settings,
                accounts = s.accounts,
                currentAccountId = s.currentAccountId,
                dismissedUpdateVersion = s.dismissedUpdateVersion,
                customUpdateUrl = s.updateManifestUrl.takeIf { it != UpdaterApi.DEFAULT_MANIFEST_URL },
                githubUpdateToken = s.githubUpdateToken.takeIf { it.isNotBlank() },
                updateChannel = s.updateChannel.key,
                lastUpdateCheck = s.lastUpdateCheck,
                lastUpdatedDate = s.lastUpdatedDate,
                flowSessions = s.flowSessions,
                disabledModules = s.disabledModules.toList(),
                dashboardApis = s.dashboardApis.map { it.copy(verifying = false) }
            )
            withContext(Dispatchers.IO) {
                runCatching {
                    val encoded = json.encodeToString(payload)
                    prefs.edit().putString("state_json", encoded).apply()
                }
            }
            val nowMs = SystemClock.elapsedRealtime()
            if (nowMs - lastStorageRefreshElapsedMs >= 12_000L) {
                lastStorageRefreshElapsedMs = nowMs
                refreshStorageStats()
            }
        }
    }

    private fun flushListeningTime(videoId: String?, markCompleted: Boolean = false) {
        if (videoId.isNullOrBlank()) return
        val s = _state.value
        val recordHistory = !s.getSettingBool("privacidad", "privada") &&
            s.getSettingBool("reproduccion", "guardarHistorial")
        if (!recordHistory) {
            listeningAccumSec = 0f
            return
        }
        val wholeSec = listeningAccumSec.toLong()
        val durSec = if (s.activeYouTubeTrack?.videoId == videoId) s.ytDuration else 0
        if (wholeSec <= 0L && !markCompleted && durSec <= 0) return
        if (wholeSec > 0L) listeningAccumSec -= wholeSec.toFloat()
        val year = ReplayStats.yearAt(System.currentTimeMillis())
        _state.update { cur ->
            cur.copy(
                replayPlays = ReplayStats.addListeningProgress(
                    current = cur.replayPlays,
                    videoId = videoId,
                    year = year,
                    deltaSec = wholeSec,
                    durationSec = durSec,
                    markCompleted = markCompleted,
                    enabled = true
                )
            )
        }
    }

    private fun processPlaybackTick(nowElapsedMs: Long) {
        val prevElapsed = lastUnifiedTickElapsedMs
        if (prevElapsed > 0L && nowElapsedMs - prevElapsed < 95L) return
        val deltaMs = if (prevElapsed > 0L) (nowElapsedMs - prevElapsed).coerceIn(40L, 1500L) else 120L
        lastUnifiedTickElapsedMs = nowElapsedMs
        val nowMs = System.currentTimeMillis()
        unifiedSubTick = (unifiedSubTick + 1) % 5
        val isFullSecond = unifiedSubTick == 0
        val s = _state.value
        if (!s.playing) return
        if (isFullSecond && s.sleepAt != null && nowMs >= s.sleepAt) {
            pauseMediaPlayer()
            onlineAudioBooster.disableAndRelease()
            _state.update { it.copy(playing = false, sleepAt = null) }
            showToast("Temporizador finalizado")
            return
        }
        if (s.activeYouTubeTrack != null) {
            val activeYtId = s.activeYouTubeTrack.videoId
            val dur = s.ytDurationSec
            val crossfadeSec = s.getSettingString("reproduccion", "crossfade").toIntOrNull() ?: 0
            val canTriggerCrossfade = crossfadeSec > 0 && dur > crossfadeSec + 5f && s.repeat != RepeatMode.ONE
            val elapsedSinceStartMs = nowMs - ytTrackStartedAtMs
            val canAutoSkipNow = ytActiveVideoHasStarted &&
                elapsedSinceStartMs >= 2500L &&
                lastAutoEndedVideoId != activeYtId &&
                (nowMs - lastAutoAdvanceAtMs >= 2200L)

            // Only advance ticker once the active video has actually started playing
            // AND we recently received real progress from the WebView (prevents phantom progress
            // or premature auto-skips when buffering or paused inside YouTube).
            if (!ytActiveVideoHasStarted) {
                return
            }
            if (lastYtProgressAtMs > 0L && (nowMs - lastYtProgressAtMs) > 1800L) {
                return
            }

            if (activeListeningVideoId != activeYtId) {
                flushListeningTime(activeListeningVideoId)
                activeListeningVideoId = activeYtId
                completedCurrentYtVideoId = null
                listeningAccumSec = 0f
            }
            val stepSec = (deltaMs / 1000f) * s.playbackSpeed.coerceIn(0.5f, 2f)
            val realElapsedSec = (deltaMs / 1000f)
            listeningAccumSec += realElapsedSec
            vibeFlameAccumSec += realElapsedSec
            if (vibeFlameAccumSec >= 1f) {
                val wholeFlameSec = vibeFlameAccumSec.toLong().coerceIn(1L, 5L)
                vibeFlameAccumSec -= wholeFlameSec.toFloat()
                vibeFlameManager.recordEffectiveSeconds(wholeFlameSec)
            }
            val nextFloat = if (dur > 0f) (s.ytPositionSec + stepSec).coerceAtMost(dur) else s.ytPositionSec + stepSec
            val justCompleted = completedCurrentYtVideoId != activeYtId && (
                (dur > 0f && nextFloat >= dur * 0.50f && nextFloat >= 20f) || nextFloat >= 35f
            )
            if (justCompleted) {
                completedCurrentYtVideoId = activeYtId
                flushListeningTime(activeYtId, markCompleted = true)
            } else if (listeningAccumSec >= 10f) {
                flushListeningTime(activeYtId, markCompleted = false)
            }
            _state.update {
                it.copy(
                    ytPositionSec = nextFloat,
                    ytPosition = nextFloat.toInt(),
                    seconds = if (isFullSecond) it.seconds + 1 else it.seconds
                )
            }

            // Autonomously advance to next song when duration is reached or inside crossfade window
            if (dur > 3f && s.playing && canAutoSkipNow) {
                val rem = dur - nextFloat
                if (canTriggerCrossfade && rem in 0.05f..crossfadeSec.toFloat() &&
                    ytCrossfadeTriggeredVideoId != activeYtId &&
                    canAdvanceYouTubeQueue(s)
                ) {
                    ytCrossfadeTriggeredVideoId = activeYtId
                    next(auto = true, fromVideoId = activeYtId)
                } else if (rem <= 0.35f && ytCrossfadeTriggeredVideoId != activeYtId) {
                    next(auto = true, fromVideoId = activeYtId)
                }
            }
            return
        }
        val track = s.currentTrack ?: return
        val mp = mediaPlayer
        val currentPosMs: Long = if (mp != null && loadedLocalUri == track.localUri && track.localUri != null) {
            runCatching { if (mp.isPlaying) mp.currentPosition.toLong() else s.positionMs }
                .getOrDefault(s.positionMs)
        } else {
            s.positionMs + deltaMs
        }
        val realMpDurMs = if (mp != null && loadedLocalUri == track.localUri && track.localUri != null) {
            runCatching { mp.duration.toLong() }.getOrDefault(0L)
        } else 0L
        val durMs = if (realMpDurMs > 1000L) realMpDurMs else track.duration.toLong().coerceAtLeast(0L) * 1000L
        val clampedMs = if (durMs > 0L) currentPosMs.coerceAtMost(durMs) else currentPosMs
        val nextPosSec = (clampedMs / 1000L).toInt()

        // Local track real dual-player overlapping crossfade trigger
        val crossfadeSec = s.getSettingString("reproduccion", "crossfade").toIntOrNull() ?: 0
        val remainingMs = durMs - clampedMs
        if (track.localUri != null &&
            crossfadeSec > 0 &&
            durMs > (crossfadeSec * 1000L + 3000L) &&
            remainingMs in 1L..(crossfadeSec * 1000L) &&
            crossfadeTriggeredForTrackId != track.id &&
            s.repeat != RepeatMode.ONE
        ) {
            crossfadeTriggeredForTrackId = track.id
            next(auto = true)
            return
        }

        if (durMs > 0L && clampedMs >= durMs && crossfadeTriggeredForTrackId != track.id) {
            crossfadeTriggeredForTrackId = track.id
            next(auto = true)
        } else {
            val isLocalEffectivelyPlaying = if (mp != null && loadedLocalUri == track.localUri && track.localUri != null) {
                runCatching { mp.isPlaying }.getOrDefault(false)
            } else true
            if (isLocalEffectivelyPlaying) {
                vibeFlameAccumSec += (deltaMs / 1000f)
                if (vibeFlameAccumSec >= 1f) {
                    val wholeFlameSec = vibeFlameAccumSec.toLong().coerceIn(1L, 5L)
                    vibeFlameAccumSec -= wholeFlameSec.toFloat()
                    vibeFlameManager.recordEffectiveSeconds(wholeFlameSec)
                }
            }
            _state.update {
                it.copy(
                    position = nextPosSec,
                    positionMs = clampedMs,
                    seconds = if (isFullSecond && isLocalEffectivelyPlaying) it.seconds + 1 else it.seconds
                )
            }
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        lastUnifiedTickElapsedMs = SystemClock.elapsedRealtime()
        tickerJob = viewModelScope.launch {
            while (isActive) {
                delay(120)
                processPlaybackTick(SystemClock.elapsedRealtime())
            }
        }
    }

    private fun requestAudioFocus(): Boolean {
        val am = audioManager ?: return true
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = audioFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(audioFocusListener)
                    .build()
                    .also { audioFocusRequest = it }
                am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(audioFocusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN) ==
                    AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }
        } catch (_: Exception) {
            true
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(audioFocusListener)
            }
        }
    }

    private fun isUltraQualitySelected(): Boolean = _state.value.isUltraAudioActive

    private fun computeLoudnessGainMb(): Int {
        val s = _state.value
        val normalizeBonus = if (s.getSettingBool("calidad", "normalizar")) 300 else 0
        val ultraClarityBonus = if (isUltraQualitySelected()) 250 else 0
        val boostBonus = when (s.getSettingString("calidad", "refuerzoVolumen")) {
            "destroza_timpanos" -> 200000 // 200 dB real amplification
            "rompe_oido" -> 120000 // 120 dB
            "agresivo" -> 60000 // 60 dB
            "alto" -> 24000
            "medio" -> 12000
            "bajo" -> 4000
            "aburrido" -> 1000
            "indigencia" -> 0
            else -> 60000
        }
        return (normalizeBonus + ultraClarityBonus + boostBonus).coerceIn(0, 250000)
    }

    private fun computeBassStrength(): Short {
        val ultraExtra = if (isUltraQualitySelected()) 80 else 0
        val base = when (_state.value.getSettingString("calidad", "refuerzoVolumen")) {
            "destroza_timpanos" -> 1000
            "rompe_oido" -> 1000
            "agresivo" -> 1000
            "alto" -> 600
            "medio" -> 400
            "bajo" -> 200
            "aburrido" -> 50
            "indigencia" -> 0
            else -> 600
        }
        return (base + ultraExtra).coerceIn(0, 1000).toShort()
    }

    private fun stereoLRVolumes(baseVolume: Float, balance: Float): Pair<Float, Float> {
        val v = baseVolume.coerceIn(0f, 1f)
        val b = balance.coerceIn(-1f, 1f)
        val left = (v * (1f - b.coerceAtLeast(0f))).coerceIn(0f, 1f)
        val right = (v * (1f + b.coerceAtMost(0f))).coerceIn(0f, 1f)
        return left to right
    }

    private fun applyMediaPlayerStereoVolume(baseVolume: Float) {
        val balance = _state.value.equalizerConfig.stereoBalance
        val (l, r) = stereoLRVolumes(baseVolume, balance)
        runCatching { mediaPlayer?.setVolume(l, r) }
    }

    private fun applyAudioEffects(sessionId: Int) {
        val s = _state.value
        val eqCfg = s.equalizerConfig
        val profile = extremeAudioEngine.apply(
            sessionId = sessionId,
            eqPreset = s.getSettingString("calidad", "ecualizador"),
            boostLevelKey = s.getSettingString("calidad", "refuerzoVolumen"),
            normalize = s.getSettingBool("calidad", "normalizar"),
            ultraDsp = s.isUltraAudioActive,
            extremeEnabled = s.isExtremeModeActive,
            extremeIntensity = s.extremeIntensity,
            eqEnabled = eqCfg.enabled,
            eqBandsDb = eqCfg.bandsDb,
            preampDb = eqCfg.preampDb,
            antiClipping = eqCfg.antiClipping
        )
        applyMediaPlayerStereoVolume(s.volume)
        _state.update { it.copy(extremePowerDb = profile.estimatedGainDb) }
    }

    private fun syncOnlineAudioBoost() {
        val s = _state.value
        if (s.activeYouTubeTrack == null || !s.playing) {
            onlineAudioBooster.disableAndRelease()
            return
        }
        val eqCfg = s.equalizerConfig
        onlineAudioBooster.apply(
            volume = s.volume * s.ytCrossfadeFactor.coerceIn(0f, 1f),
            boostLevelKey = s.getSettingString("calidad", "refuerzoVolumen"),
            normalize = s.getSettingBool("calidad", "normalizar"),
            ultraDsp = s.isUltraAudioActive,
            extremeEnabled = s.isExtremeModeActive,
            extremeIntensity = s.extremeIntensity,
            eqEnabled = eqCfg.enabled,
            eqBandsDb = eqCfg.bandsDb,
            preampDb = eqCfg.preampDb,
            antiClipping = eqCfg.antiClipping
        )
    }

    private fun syncPlaybackService() {
        syncOnlineAudioBoost()
        val s = _state.value
        val allowBg = s.getSettingBool("reproduccion", "segundoPlano")
        if (!allowBg) {
            EssntPlaybackService.stop(getApplication())
            return
        }
        val yt = s.activeYouTubeTrack
        val local = s.currentTrack
        val title: String
        val artist: String
        val album: String
        var videoId: String? = null
        var artUrl: String? = null
        var localUri: String? = null
        var coverResId = 0
        var durationMs = 0L
        var positionMs = 0L
        when {
            yt != null -> {
                val (a, t) = YouTubeApi.extractArtistAndTitle(yt.title, yt.channelTitle)
                title = t.ifBlank { yt.title }
                artist = a.ifBlank { yt.channelTitle }
                album = if (!s.isPureYouTubeSession && local != null) Catalog.albumOf(local)?.title.orEmpty() else "YouTube"
                videoId = yt.videoId
                artUrl = yt.thumbnailUrl
                durationMs = s.ytDuration.toLong() * 1000L
                positionMs = s.ytPosition.toLong() * 1000L
            }
            local != null && s.hasSession -> {
                title = local.title
                artist = Catalog.artistNames(local)
                album = Catalog.albumOf(local)?.title.orEmpty()
                localUri = local.localUri
                coverResId = Catalog.coverResOf(local)
                durationMs = local.duration.toLong() * 1000L
                positionMs = s.position.toLong() * 1000L
            }
            else -> {
                EssntPlaybackService.stop(getApplication())
                return
            }
        }
        if (s.playing || s.hasSession) {
            EssntPlaybackService.update(
                context = getApplication(),
                title = title,
                artist = artist,
                playing = s.playing,
                album = album,
                videoId = videoId,
                artUrl = artUrl,
                localUri = localUri,
                coverResId = coverResId,
                durationMs = durationMs,
                positionMs = positionMs
            )
        }
    }

    fun stopPlaybackAndService() {
        explicitUserPaused = true
        pausedByTransientFocusLoss = false
        pauseMediaPlayer()
        unifiedCrossfadeJob?.cancel()
        ytFadeOutJob?.cancel()
        YouTubeDeckController.setPlaying(0, false)
        YouTubeDeckController.setPlaying(1, false)
        _state.update { it.copy(playing = false, outgoingYouTubeTrack = null, outgoingYtVolumeFactor = 0f, ytCrossfadeFactor = 1f, vibeHelloState = null) }
        EssntPlaybackService.stop(getApplication())
    }

    private fun applyEqualizerPreset(eq: Equalizer, preset: String) {
        val bands = eq.numberOfBands.toInt()
        if (bands <= 0) return
        val range = eq.bandLevelRange
        val min = range[0].toInt()
        val max = range[1].toInt()
        val ultraDsp = isUltraQualitySelected()
        val ratios = when (preset) {
            "bass" -> listOf(0.85f, 0.55f, 0.0f, 0.1f, 0.15f)
            "vocal" -> listOf(-0.15f, 0.15f, 0.65f, 0.55f, 0.15f)
            "acoustic" -> listOf(0.35f, 0.25f, 0.1f, 0.35f, 0.4f)
            "club" -> listOf(0.8f, 0.45f, -0.1f, 0.35f, 0.65f)
            else -> if (ultraDsp) listOf(0.22f, 0.10f, 0.0f, 0.14f, 0.28f) else listOf(0f, 0f, 0f, 0f, 0f)
        }
        for (i in 0 until bands) {
            val ratio = ratios.getOrElse(i) { 0f }
            val level = (if (ratio >= 0f) max * ratio else -min * ratio).toInt().coerceIn(min, max).toShort()
            runCatching { eq.setBandLevel(i.toShort(), level) }
        }
    }

    private fun releaseAudioEffects() {
        extremeAudioEngine.release()
        runCatching { equalizer?.release() }
        equalizer = null
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
        runCatching { bassBoost?.release() }
        bassBoost = null
    }

    private fun startOutgoingCrossfade(player: MediaPlayer?, crossfadeSec: Int, plan: VibeHelloPlan? = null) {
        if (player == null) return
        fadeOutJob?.cancel()
        releaseOutgoingPlayer()
        outgoingPlayer = player
        val strategy = plan?.strategy ?: VibeHelloStrategy.OUTRO_SAFE_FADE
        val durationMs = (plan?.durationMs?.takeIf { it > 0L } ?: (crossfadeSec.coerceIn(1, 12) * 1000L))
        val startElapsed = SystemClock.elapsedRealtime()
        fadeOutJob = viewModelScope.launch {
            while (isActive && outgoingPlayer === player) {
                val elapsed = SystemClock.elapsedRealtime() - startElapsed
                val t = (elapsed.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                val targetVol = _state.value.volume
                val gain = VibeHelloEngine.outgoingGain(t, strategy)
                val v = (targetVol * gain).coerceIn(0f, 1f)
                runCatching { if (outgoingPlayer === player) player.setVolume(v, v) }
                if (t >= 1f) break
                delay(32L)
            }
            if (outgoingPlayer === player) {
                releaseOutgoingPlayer()
            }
        }
    }

    private fun startOutgoingGentleFade(player: MediaPlayer?, durationMs: Long = 340L) {
        if (player == null) return
        fadeOutJob?.cancel()
        releaseOutgoingPlayer()
        outgoingPlayer = player
        val safeDuration = durationMs.coerceIn(160L, 900L)
        val startElapsed = SystemClock.elapsedRealtime()
        fadeOutJob = viewModelScope.launch {
            while (isActive && outgoingPlayer === player) {
                val elapsed = SystemClock.elapsedRealtime() - startElapsed
                val t = (elapsed.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                val targetVol = _state.value.volume
                val gain = CrossfadeMath.smoothExitGain(t)
                val v = (targetVol * gain).coerceIn(0f, 1f)
                runCatching { if (outgoingPlayer === player) player.setVolume(v, v) }
                if (t >= 1f) break
                delay(24L)
            }
            if (outgoingPlayer === player) {
                releaseOutgoingPlayer()
            }
        }
    }

    private fun releaseOutgoingPlayer() {
        val toRelease = outgoingPlayer
        outgoingPlayer = null
        if (toRelease != null) {
            runCatching { if (toRelease.isPlaying) toRelease.stop() }
            runCatching { toRelease.release() }
        }
    }

    private fun syncAudioEngine(track: Track?, play: Boolean, seekToSec: Int? = null) {
        val uriStr = track?.localUri
        if (uriStr == null) {
            releaseMediaPlayer()
            return
        }
        try {
            val crossfadeSec = _state.value.getSettingString("reproduccion", "crossfade").toIntOrNull() ?: 0
            var isFreshLoad = false
            if (loadedLocalUri != uriStr || mediaPlayer == null) {
                val previous = mediaPlayer
                val previousPlaying = previous != null && runCatching { previous.isPlaying }.getOrDefault(false)
                val localPlan = if (previous != null && crossfadeSec > 0 && play) {
                    VibeHelloEngine.planForLocalTransition(
                        outgoing = _state.value.queue.getOrNull(_state.value.index - 1)?.let { Catalog.getTrack(it, _state.value.localTracks) },
                        incoming = track,
                        configuredCrossfadeSec = crossfadeSec
                    )
                } else null
                val canOverlapCrossfade = previous != null && crossfadeSec > 0 && play && previousPlaying
                val canOverlapGentle = previous != null && crossfadeSec == 0 && play && previousPlaying
                when {
                    canOverlapCrossfade -> {
                        // Move previous player to outgoing slot so it smoothly fades OUT while new track fades IN!
                        mediaPlayer = null
                        loadedLocalUri = null
                        releaseAudioEffects()
                        startOutgoingCrossfade(previous, crossfadeSec, localPlan)
                    }
                    canOverlapGentle -> {
                        // Gentle 340ms overlap taper so song jumps never click or stop dead mid-waveform
                        mediaPlayer = null
                        loadedLocalUri = null
                        releaseAudioEffects()
                        startOutgoingGentleFade(previous, 340L)
                    }
                    else -> {
                        releaseMediaPlayer()
                    }
                }
                val ctx = getApplication<Application>()
                val initLocalVol = when {
                    crossfadeSec > 0 && play -> 0f
                    play -> (_state.value.volume * CrossfadeMath.smoothEntryGain(0f)).coerceIn(0f, 1f)
                    else -> _state.value.volume
                }
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    setDataSource(ctx, Uri.parse(uriStr))
                    prepare()
                    setVolume(initLocalVol, initLocalVol)
                    setOnCompletionListener {
                        if (crossfadeTriggeredForTrackId != track.id) {
                            next(auto = true)
                        }
                    }
                }
                mediaPlayer = mp
                loadedLocalUri = uriStr
                crossfadeTriggeredForTrackId = null
                applyAudioEffects(mp.audioSessionId)
                isFreshLoad = true
            }
            mediaPlayer?.let { mp ->
                val targetVol = _state.value.volume
                if (seekToSec != null) mp.seekTo((seekToSec * 1000).coerceAtLeast(0))
                if (play) {
                    requestAudioFocus()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        runCatching {
                            mp.playbackParams = mp.playbackParams.setSpeed(_state.value.playbackSpeed)
                        }
                    }
                    if (isFreshLoad && crossfadeSec > 0) {
                        fadeJob?.cancel()
                        mp.setVolume(0f, 0f)
                        if (!mp.isPlaying) mp.start()
                        realVisualizer.attach(mp.audioSessionId)
                        val inPlan = VibeHelloEngine.planForLocalTransition(
                            outgoing = _state.value.queue.getOrNull(_state.value.index - 1)?.let { Catalog.getTrack(it, _state.value.localTracks) },
                            incoming = track,
                            configuredCrossfadeSec = crossfadeSec
                        )
                        val durationMs = inPlan.durationMs.takeIf { it > 0L } ?: (crossfadeSec.coerceIn(1, 12) * 1000L)
                        val startElapsed = SystemClock.elapsedRealtime()
                        fadeJob = viewModelScope.launch {
                            while (isActive && mediaPlayer === mp) {
                                val elapsed = SystemClock.elapsedRealtime() - startElapsed
                                val t = (elapsed.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                                val currentTarget = _state.value.volume
                                val gain = VibeHelloEngine.incomingGain(t, inPlan.strategy)
                                val v = (currentTarget * gain).coerceIn(0f, 1f)
                                runCatching { if (mediaPlayer === mp) mp.setVolume(v, v) }
                                if (t >= 1f) break
                                delay(28L)
                            }
                            if (mediaPlayer === mp) {
                                val finalVol = _state.value.volume
                                runCatching { mp.setVolume(finalVol, finalVol) }
                            }
                        }
                    } else if (isFreshLoad) {
                        // Gentle 520ms curved entry even with crossfade off
                        fadeJob?.cancel()
                        val startVol = (targetVol * CrossfadeMath.smoothEntryGain(0f)).coerceIn(0f, 1f)
                        mp.setVolume(startVol, startVol)
                        if (!mp.isPlaying) mp.start()
                        realVisualizer.attach(mp.audioSessionId)
                        val durationMs = 520L
                        val startElapsed = SystemClock.elapsedRealtime()
                        fadeJob = viewModelScope.launch {
                            while (isActive && mediaPlayer === mp) {
                                val elapsed = SystemClock.elapsedRealtime() - startElapsed
                                val t = (elapsed.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                                val currentTarget = _state.value.volume
                                val v = (currentTarget * CrossfadeMath.smoothEntryGain(t)).coerceIn(0f, 1f)
                                runCatching { if (mediaPlayer === mp) mp.setVolume(v, v) }
                                if (t >= 1f) break
                                delay(24L)
                            }
                            if (mediaPlayer === mp) {
                                val finalVol = _state.value.volume
                                runCatching { mp.setVolume(finalVol, finalVol) }
                            }
                        }
                    } else {
                        fadeJob?.cancel()
                        mp.setVolume(targetVol, targetVol)
                        if (!mp.isPlaying) mp.start()
                        realVisualizer.attach(mp.audioSessionId)
                    }
                } else {
                    fadeJob?.cancel()
                    realVisualizer.setPaused()
                    if (mp.isPlaying) mp.pause()
                    abandonAudioFocus()
                }
            }
        } catch (_: Exception) {
            releaseMediaPlayer()
            showToast("No se pudo reproducir este archivo local")
        }
    }

    private fun pauseMediaPlayer() {
        fadeJob?.cancel()
        fadeOutJob?.cancel()
        releaseOutgoingPlayer()
        realVisualizer.setPaused()
        runCatching { if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause() }
        abandonAudioFocus()
    }

    private fun releaseMediaPlayer() {
        fadeJob?.cancel()
        fadeJob = null
        fadeOutJob?.cancel()
        fadeOutJob = null
        releaseOutgoingPlayer()
        releaseAudioEffects()
        realVisualizer.release()
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        loadedLocalUri = null
        crossfadeTriggeredForTrackId = null
        abandonAudioFocus()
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
        val preferredArtists = cur.favoriteArtists
        val preferredGenres = cur.favoriteGenres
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
            val result = if (preferredArtists.isNotEmpty()) {
                val query = preferredArtists.take(2).joinToString(" ") + " official music"
                YouTubeApi.searchOfficialAudio(query, maxResults = 48)
            } else if (preferredGenres.isNotEmpty()) {
                YouTubeApi.fetchGenreMusic(preferredGenres.first(), maxResults = 48)
            } else {
                YouTubeApi.fetchPopularMusic(maxResults = 50)
            }
            result
                .onSuccess { list ->
                    val filtered = MusicContentFilter.filterTracks(list)
                    val finalCharts = if (filtered.isNotEmpty()) filtered.distinctBy { t -> t.videoId } else YouTubeApi.DEFAULT_LICENSED_TRACKS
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
            YouTubeApi.fetchGenreMusic(genreName, maxResults = 36)
                .onSuccess { list ->
                    val filtered = MusicContentFilter.filterTracks(list)
                    val tracks = if (filtered.isNotEmpty()) filtered.distinctBy { t -> t.videoId } else YouTubeApi.DEFAULT_LICENSED_TRACKS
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

    private fun inferSingleGenreId(s: EssntUiState, target: YouTubeTrack): String {
        s.genreTracksMap.entries.firstOrNull { entry ->
            entry.value.any { it.videoId == target.videoId }
        }?.key?.let { return it }
        val text = "${target.title} ${target.channelTitle}".lowercase()
        return when {
            listOf("reggaeton", "reggaetón", "bad bunny", "karol g", "feid", "rauw", "j balvin", "daddy yankee", "ozuna", "myke towers", "quevedo", "anuel", "blessd", "ryan castro").any { it in text } -> "reggaeton"
            listOf("trap", "duki", "ysy a", "eladio", "arcangel", "bad gyal", "travis scott", "playboi").any { it in text } -> "trap"
            listOf("corridos", "peso pluma", "natanael", "junior h", "fuerza regida", "carin leon", "salsa", "bachata", "cumbia", "banda", "latina", "shakira", "juanes").any { it in text } -> "latina"
            listOf("hip hop", "hip-hop", "rap", "kendrick", "drake", "eminem", "residente", "canserbero", "trueno").any { it in text } -> "hiphop"
            listOf("r&b", "the weeknd", "sza", "frank ocean", "bruno mars", "daniel caesar").any { it in text } -> "rnb"
            listOf("remix", "dj", "edm", "electro", "techno", "house", "bizarrap", "tiesto", "david guetta", "calvin harris").any { it in text } -> "electronica"
            listOf("rock", "metal", "punk", "soda stereo", "queen", "nirvana", "foo fighters", "arctic monkeys", "maneskin").any { it in text } -> "rock"
            listOf("indie", "cuarteto", "babasonicos", "natalia lafourcade", "mon laferte", "kevin kaarl", "mac demarco").any { it in text } -> "indie"
            listOf("folk", "acustico", "acústico", "unplugged", "guitarra", "silvio").any { it in text } -> "folk"
            listOf("instrumental", "lofi", "lo-fi", "piano", "beats", "bso", "soundtrack").any { it in text } -> "instrumental"
            listOf("urbano", "mora", "young miko", "emilia", "tini", "maria becerra", "nicki nicole").any { it in text } -> "urbano"
            else -> "pop"
        }
    }

    private fun canAdvanceYouTubeQueue(s: EssntUiState): Boolean {
        if (s.repeat == RepeatMode.ONE) return false
        if (s.ytQueue.size <= 1) return s.autoplay
        if (s.shuffle || s.repeat == RepeatMode.ALL || s.autoplay) return true
        return s.ytQueueIndex + 1 < s.ytQueue.size
    }

    // Real YouTube Playback Queue actions
    fun playYouTubeQueue(
        tracks: List<YouTubeTrack>,
        startIndex: Int = 0,
        source: String = "YouTube",
        crossfadeFromCurrent: Boolean = false
    ) {
        val distinct = tracks.distinctBy { it.videoId }
        val target = distinct.getOrNull(startIndex) ?: return
        pauseMediaPlayer()
        val before = _state.value
        val crossfadeSec = before.getSettingString("reproduccion", "crossfade").toIntOrNull() ?: 0
        val previousActive = before.activeYouTubeTrack
        val alternateDeck = 1 - before.activeYtDeck
        // Only perform dual-deck crossfade when the alternate WebView deck is already attached & warm;
        // otherwise load straight into the active deck so the next song ALWAYS loads reliably!
        val shouldCrossfadeDecks = crossfadeFromCurrent &&
            crossfadeSec > 0 &&
            before.playing &&
            previousActive != null &&
            previousActive.videoId != target.videoId &&
            YouTubeDeckController.hasDeck(alternateDeck)
        val shouldGentleTransition = !shouldCrossfadeDecks &&
            before.playing &&
            previousActive != null &&
            previousActive.videoId != target.videoId &&
            YouTubeDeckController.hasDeck(alternateDeck)

        val recordHistory = !before.getSettingBool("privacidad", "privada") &&
            before.getSettingBool("reproduccion", "guardarHistorial")
        val nextDeck = if (shouldCrossfadeDecks || shouldGentleTransition) alternateDeck else before.activeYtDeck
        val nextUpcoming = peekNextYouTubeTrack(distinct, startIndex, before)
        explicitUserPaused = false
        pausedByTransientFocusLoss = false
        // Let Chromium WebView own Android AudioFocus for YouTube playback.
        // pauseMediaPlayer() above already abandoned any local MediaPlayer focus request.
        flushListeningTime(previousActive?.videoId)
        activeListeningVideoId = target.videoId
        completedCurrentYtVideoId = null
        listeningAccumSec = 0f
        preCueJob?.cancel()
        ytTrackStartedAtMs = System.currentTimeMillis()
        ytActiveVideoHasStarted = false
        // Preserve lastAutoEndedVideoId during automatic transitions so stale end events can't double-skip!
        if (!crossfadeFromCurrent) {
            lastAutoEndedVideoId = null
            lastAutoAdvanceAtMs = 0L
        }
        ytCrossfadeTriggeredVideoId = null
        lastYtProgressAtMs = 0L
        val gentleInitialFactor = CrossfadeMath.smoothEntryGain(0f)

        _state.update { s ->
            val updatedHist = if (!recordHistory) {
                s.ytHistory
            } else {
                (listOf(target) + s.ytHistory.filter { it.videoId != target.videoId }).take(100)
            }
            val genreId = inferSingleGenreId(s, target)
            val updatedPlays = ReplayStats.record(
                s.replayPlays, target, System.currentTimeMillis(), genreId, recordHistory
            )
            s.copy(
                replayPlays = updatedPlays,
                activeYouTubeTrack = target,
                activeYtDeck = nextDeck,
                outgoingYouTubeTrack = if (shouldCrossfadeDecks || shouldGentleTransition) previousActive else null,
                outgoingYtDeck = if (shouldCrossfadeDecks || shouldGentleTransition) s.activeYtDeck else 1 - nextDeck,
                outgoingYtVolumeFactor = if (shouldCrossfadeDecks || shouldGentleTransition) 1f else 0f,
                preCuedYouTubeTrack = if (shouldCrossfadeDecks || shouldGentleTransition) null else nextUpcoming,
                activeYtForTrackId = null,
                activeYtLoading = false,
                activeYtError = null,
                ytPosition = 0,
                ytPositionSec = 0f,
                ytDuration = 0,
                ytDurationSec = 0f,
                ytCrossfadeFactor = if (shouldCrossfadeDecks) 0.0f else gentleInitialFactor,
                ytQueue = distinct,
                ytQueueIndex = startIndex,
                ytHistory = updatedHist,
                playing = true,
                hasSession = true,
                source = source,
                vibeHelloState = if (shouldCrossfadeDecks) s.vibeHelloState else null
            )
        }

        // Directly command the WebView deck on main Looper so background skips never wait for Compose!
        val initVolPct = ((before.volume * (if (shouldCrossfadeDecks) 0.0f else gentleInitialFactor)) * 100f)
            .toInt()
            .coerceIn(0, 100)
        if (!shouldCrossfadeDecks && !shouldGentleTransition) {
            unifiedCrossfadeJob?.cancel()
            ytFadeOutJob?.cancel()
            ytFadeInJob?.cancel()
            val idleDeck = 1 - nextDeck
            if (YouTubeDeckController.hasDeck(idleDeck)) {
                YouTubeDeckController.setVolume(idleDeck, 0, computeYtBoostFactor(), before.isUltraAudioActive, before.isExtremeModeActive, before.extremeIntensity)
                YouTubeDeckController.setPlaying(idleDeck, false)
            }
        }
        YouTubeDeckController.loadVideo(
            deck = nextDeck,
            videoId = target.videoId,
            shouldPlay = true,
            volPct = initVolPct,
            speed = before.playbackSpeed,
            boost = computeYtBoostFactor(),
            ultraMode = before.isUltraAudioActive,
            extremeMode = before.isExtremeModeActive,
            extremeIntensity = before.extremeIntensity
        )

        if (shouldCrossfadeDecks) {
            runUnifiedYouTubeCrossfade(
                outgoingDeck = before.activeYtDeck,
                incomingDeck = nextDeck,
                crossfadeSec = crossfadeSec
            )
        } else {
            runSmoothYouTubeEntry(
                outgoingDeck = if (shouldGentleTransition) before.activeYtDeck else null,
                incomingDeck = nextDeck,
                targetVideoId = target.videoId,
                nextCue = nextUpcoming
            )
        }
        syncPlaybackService()
        persistLater()
        if (recordHistory) {
            viewModelScope.launch {
                val (artist, title) = YouTubeApi.extractArtistAndTitle(target.title, target.channelTitle)
                val album = MusicMetadataApi.resolveAlbumInfo(target.title, target.channelTitle)?.first
                    ?: LyricsApi.fetchAlbumName(title, artist)
                    ?: return@launch
                _state.update { current ->
                    current.copy(replayPlays = current.replayPlays.map { entry ->
                        if (entry.track.videoId == target.videoId) entry.copy(albumName = album) else entry
                    })
                }
                persistLater()
            }
        }
        if (recordHistory && runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)) {
            viewModelScope.launch {
                cloudRepo.upsertSavedTrack(target, bucket = "history")
            }
        }
    }

    private fun computeYtBoostFactor(): Float = when (_state.value.getSettingString("calidad", "refuerzoVolumen")) {
        "destroza_timpanos" -> 12.0f
        "rompe_oido" -> 9.0f
        "agresivo" -> 6.0f
        "alto" -> 3.0f
        "medio" -> 1.8f
        "bajo" -> 1.0f
        "aburrido" -> 0.5f
        "indigencia" -> 0.2f
        else -> 4.0f
    }

    private fun peekNextYouTubeTrack(queue: List<YouTubeTrack>, curIdx: Int, s: EssntUiState): YouTubeTrack? {
        if (queue.size <= 1) return null
        if (s.shuffle) return null
        val raw = curIdx + 1
        return if (raw < queue.size) queue[raw]
        else if (s.repeat == RepeatMode.ALL || s.autoplay) queue.firstOrNull()
        else null
    }

    fun getSmartQueueSuggestions(limit: Int = 6): List<YouTubeTrack> {
        val s = _state.value
        return SmartQueueEngine.buildSmartQueueSuggestions(
            activeTrack = s.activeYouTubeTrack,
            activeQueue = s.ytQueue,
            history = s.ytHistory,
            homeCharts = s.homeCharts,
            liked = s.ytLiked + s.ytAccountLiked,
            limit = limit
        )
    }

    /**
     * VIBE HELLO synchronized single-clock equal-power crossfade driving BOTH outgoing and incoming
     * YouTube decks simultaneously via main-Looper JS commands (never pauses in background!).
     */
    private fun runUnifiedYouTubeCrossfade(outgoingDeck: Int, incomingDeck: Int, crossfadeSec: Int) {
        unifiedCrossfadeJob?.cancel()
        ytFadeOutJob?.cancel()
        ytFadeInJob?.cancel()
        if (crossfadeSec <= 0) {
            YouTubeDeckController.setVolume(outgoingDeck, 0, computeYtBoostFactor(), _state.value.isUltraAudioActive, _state.value.isExtremeModeActive, _state.value.extremeIntensity)
            YouTubeDeckController.setPlaying(outgoingDeck, false)
            _state.update { it.copy(outgoingYouTubeTrack = null, outgoingYtVolumeFactor = 0f, ytCrossfadeFactor = 1f, vibeHelloState = null) }
            return
        }
        val initialSnap = _state.value
        val plan = VibeHelloEngine.planForYouTubeTransition(
            outgoing = initialSnap.outgoingYouTubeTrack,
            incoming = initialSnap.activeYouTubeTrack,
            outgoingDurationSec = initialSnap.ytDuration,
            configuredCrossfadeSec = crossfadeSec
        )
        val durationMs = plan.durationMs.takeIf { it > 0L } ?: (crossfadeSec.coerceIn(1, 12) * 1000L)
        val incomingLabel = initialSnap.activeYouTubeTrack?.let {
            YouTubeApi.extractArtistAndTitle(it.title, it.channelTitle).second.ifBlank { it.title }
        }.orEmpty()
        val outgoingLabel = initialSnap.outgoingYouTubeTrack?.let {
            YouTubeApi.extractArtistAndTitle(it.title, it.channelTitle).second.ifBlank { it.title }
        }.orEmpty()

        unifiedCrossfadeJob = viewModelScope.launch {
            // Keep outgoing track playing smoothly at 100% until incoming deck genuinely starts playing
            // (up to 5.5s) so slow connections never fade into silence.
            val waitStart = SystemClock.elapsedRealtime()
            var retriedPlayCount = 0
            while (SystemClock.elapsedRealtime() - waitStart < 5500L) {
                val cur = _state.value
                if (!cur.playing || cur.activeYtDeck != incomingDeck) {
                    YouTubeDeckController.setVolume(outgoingDeck, 0, computeYtBoostFactor(), cur.isUltraAudioActive, cur.isExtremeModeActive, cur.extremeIntensity)
                    YouTubeDeckController.setPlaying(outgoingDeck, false)
                    _state.update {
                        if (it.activeYtDeck == incomingDeck) {
                            it.copy(outgoingYouTubeTrack = null, outgoingYtVolumeFactor = 0f, ytCrossfadeFactor = 1f, vibeHelloState = null)
                        } else it
                    }
                    return@launch
                }
                if (ytActiveVideoHasStarted || cur.ytPositionSec > 0.20f) break
                val waited = SystemClock.elapsedRealtime() - waitStart
                if ((retriedPlayCount == 0 && waited >= 900L) ||
                    (retriedPlayCount == 1 && waited >= 1900L) ||
                    (retriedPlayCount == 2 && waited >= 3200L)
                ) {
                    retriedPlayCount++
                    YouTubeDeckController.setPlaying(incomingDeck, true)
                }
                delay(55L)
            }
            val fadeStart = SystemClock.elapsedRealtime()
            while (isActive) {
                val s = _state.value
                if (!s.playing || s.activeYouTubeTrack == null || s.activeYtDeck != incomingDeck) {
                    YouTubeDeckController.setVolume(outgoingDeck, 0, computeYtBoostFactor(), s.isUltraAudioActive, s.isExtremeModeActive, s.extremeIntensity)
                    YouTubeDeckController.setPlaying(outgoingDeck, false)
                    _state.update {
                        if (it.activeYtDeck == incomingDeck) {
                            it.copy(outgoingYouTubeTrack = null, outgoingYtVolumeFactor = 0f, ytCrossfadeFactor = 1f, vibeHelloState = null)
                        } else it
                    }
                    return@launch
                }
                val elapsed = SystemClock.elapsedRealtime() - fadeStart
                val t = (elapsed.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                val outGain = VibeHelloEngine.outgoingGain(t, plan.strategy)
                val inGain = VibeHelloEngine.incomingGain(t, plan.strategy)
                val boost = computeYtBoostFactor()
                val ultra = s.isUltraAudioActive
                val ext = s.isExtremeModeActive
                val extInt = s.extremeIntensity

                if (s.outgoingYouTubeTrack != null) {
                    val outPct = (s.volume * outGain * 100f).toInt().coerceIn(0, 100)
                    YouTubeDeckController.setVolume(outgoingDeck, outPct, boost, ultra, ext, extInt)
                }
                val inPct = (s.volume * inGain * 100f).toInt().coerceIn(0, 100)
                YouTubeDeckController.setVolume(incomingDeck, inPct, boost, ultra, ext, extInt)
                _state.update { cur ->
                    cur.copy(
                        outgoingYtVolumeFactor = if (cur.outgoingYouTubeTrack != null) outGain else 0f,
                        ytCrossfadeFactor = inGain,
                        vibeHelloState = if (cur.outgoingYouTubeTrack != null && t < 1f) {
                            VibeHelloTransitionState(
                                active = true,
                                strategy = plan.strategy,
                                label = plan.label,
                                reason = plan.reason,
                                outgoingTitle = outgoingLabel,
                                incomingTitle = incomingLabel,
                                progress = t,
                                durationMs = durationMs
                            )
                        } else null
                    )
                }
                if (t >= 1f) break
                delay(32L)
            }
            val done = _state.value
            if (done.activeYtDeck != incomingDeck) return@launch
            YouTubeDeckController.setVolume(outgoingDeck, 0, computeYtBoostFactor(), done.isUltraAudioActive, done.isExtremeModeActive, done.extremeIntensity)
            YouTubeDeckController.setPlaying(outgoingDeck, false)
            YouTubeDeckController.setVolume(incomingDeck, (done.volume * 100f).toInt().coerceIn(0, 100), computeYtBoostFactor(), done.isUltraAudioActive, done.isExtremeModeActive, done.extremeIntensity)
            if (done.playing) {
                YouTubeDeckController.setPlaying(incomingDeck, true)
            }
            val nextCue = peekNextYouTubeTrack(done.ytQueue, done.ytQueueIndex, done)
            _state.update {
                it.copy(
                    outgoingYouTubeTrack = null,
                    outgoingYtVolumeFactor = 0f,
                    ytCrossfadeFactor = 1f,
                    preCuedYouTubeTrack = nextCue,
                    vibeHelloState = null
                )
            }
            if (nextCue != null && nextCue.videoId != done.activeYouTubeTrack?.videoId && nextCue.videoId != lastPreCuedVideoId) {
                lastPreCuedVideoId = nextCue.videoId
                YouTubeDeckController.cueVideo(outgoingDeck, nextCue.videoId)
            }
        }
    }

    /**
     * Gentle curved song-to-song entry for YouTube playback when dual-deck crossfade is off:
     * tapers out any outgoing deck smoothly (~360ms) instead of cutting mid-beat, waits for
     * incoming audio frames to begin, and swells incoming volume softly over ~600ms.
     */
    private fun runSmoothYouTubeEntry(
        outgoingDeck: Int?,
        incomingDeck: Int,
        targetVideoId: String,
        nextCue: YouTubeTrack?
    ) {
        unifiedCrossfadeJob?.cancel()
        ytFadeOutJob?.cancel()
        ytFadeInJob?.cancel()

        if (outgoingDeck != null) {
            ytFadeOutJob = viewModelScope.launch {
                val fadeOutMs = 360L
                val startElapsed = SystemClock.elapsedRealtime()
                while (isActive) {
                    val cur = _state.value
                    if (cur.activeYtDeck != incomingDeck || cur.outgoingYouTubeTrack == null) return@launch
                    val t = ((SystemClock.elapsedRealtime() - startElapsed).toFloat() / fadeOutMs.toFloat()).coerceIn(0f, 1f)
                    val gain = CrossfadeMath.smoothExitGain(t)
                    val outPct = (cur.volume * gain * 100f).toInt().coerceIn(0, 100)
                    YouTubeDeckController.setVolume(
                        outgoingDeck,
                        outPct,
                        computeYtBoostFactor(),
                        cur.isUltraAudioActive,
                        cur.isExtremeModeActive,
                        cur.extremeIntensity
                    )
                    _state.update { s ->
                        if (s.activeYtDeck == incomingDeck) s.copy(outgoingYtVolumeFactor = gain) else s
                    }
                    if (t >= 1f) break
                    delay(24L)
                }
                val afterOut = _state.value
                YouTubeDeckController.setVolume(
                    outgoingDeck,
                    0,
                    computeYtBoostFactor(),
                    afterOut.isUltraAudioActive,
                    afterOut.isExtremeModeActive,
                    afterOut.extremeIntensity
                )
                YouTubeDeckController.setPlaying(outgoingDeck, false)
                _state.update { s ->
                    if (s.activeYtDeck == incomingDeck) {
                        s.copy(outgoingYouTubeTrack = null, outgoingYtVolumeFactor = 0f)
                    } else s
                }
            }
        }

        ytFadeInJob = viewModelScope.launch {
            val waitStart = SystemClock.elapsedRealtime()
            while (SystemClock.elapsedRealtime() - waitStart < 4500L) {
                val cur = _state.value
                if (!cur.playing || cur.activeYtDeck != incomingDeck || cur.activeYouTubeTrack?.videoId != targetVideoId) {
                    return@launch
                }
                if (ytActiveVideoHasStarted || cur.ytPositionSec > 0.08f) break
                delay(40L)
            }
            val fadeInMs = 600L
            val fadeStart = SystemClock.elapsedRealtime()
            while (isActive) {
                val s = _state.value
                if (!s.playing || s.activeYtDeck != incomingDeck || s.activeYouTubeTrack?.videoId != targetVideoId) {
                    return@launch
                }
                val t = ((SystemClock.elapsedRealtime() - fadeStart).toFloat() / fadeInMs.toFloat()).coerceIn(0f, 1f)
                val inGain = CrossfadeMath.smoothEntryGain(t)
                val inPct = (s.volume * inGain * 100f).toInt().coerceIn(0, 100)
                YouTubeDeckController.setVolume(
                    incomingDeck,
                    inPct,
                    computeYtBoostFactor(),
                    s.isUltraAudioActive,
                    s.isExtremeModeActive,
                    s.extremeIntensity
                )
                _state.update { cur ->
                    if (cur.activeYtDeck == incomingDeck) cur.copy(ytCrossfadeFactor = inGain) else cur
                }
                if (t >= 1f) break
                delay(24L)
            }
            val done = _state.value
            if (done.activeYtDeck == incomingDeck && done.activeYouTubeTrack?.videoId == targetVideoId) {
                YouTubeDeckController.setVolume(
                    incomingDeck,
                    (done.volume * 100f).toInt().coerceIn(0, 100),
                    computeYtBoostFactor(),
                    done.isUltraAudioActive,
                    done.isExtremeModeActive,
                    done.extremeIntensity
                )
                _state.update { cur ->
                    if (cur.activeYtDeck == incomingDeck) {
                        cur.copy(ytCrossfadeFactor = 1f, preCuedYouTubeTrack = nextCue)
                    } else cur
                }
                if (nextCue != null && nextCue.videoId != targetVideoId && nextCue.videoId != lastPreCuedVideoId) {
                    delay(1200L)
                    val cur = _state.value
                    val idleDeck = 1 - incomingDeck
                    if (cur.outgoingYouTubeTrack == null &&
                        cur.activeYtDeck == incomingDeck &&
                        cur.activeYouTubeTrack?.videoId == targetVideoId &&
                        YouTubeDeckController.hasDeck(idleDeck)
                    ) {
                        lastPreCuedVideoId = nextCue.videoId
                        YouTubeDeckController.cueVideo(idleDeck, nextCue.videoId)
                    }
                }
            }
        }
    }

    private fun startYouTubeDeckFadeOut(crossfadeSec: Int) {
        val s = _state.value
        runUnifiedYouTubeCrossfade(s.outgoingYtDeck, s.activeYtDeck, crossfadeSec)
    }

    private fun startYouTubeFadeIn(waitForPlaybackStart: Boolean = false) {
        // Handled by runUnifiedYouTubeCrossfade / runSmoothYouTubeEntry
    }

    fun selectYouTubeTrack(yt: YouTubeTrack, source: String = "YouTube · ${yt.channelTitle}") {
        playYouTubeQueue(listOf(yt), 0, source)
    }

    fun syncYouTubePlaying(isPlaying: Boolean, fromPlayerControl: Boolean = false) {
        val nowMs = System.currentTimeMillis()
        val s = _state.value
        if (s.activeYouTubeTrack == null) return
        if (isPlaying) {
            ytActiveVideoHasStarted = true
            explicitUserPaused = false
            lastYtProgressAtMs = nowMs
            lastAutoEndedVideoId = null
            lastAutoAdvanceAtMs = 0L
            if (!s.playing) {
                _state.update { it.copy(playing = true) }
                syncPlaybackService()
            }
            return
        }
        // When the user explicitly paused using YouTube's own controls inside the visible player,
        // honor it immediately so both controls stay bidirectionally synchronized.
        if (fromPlayerControl) {
            explicitUserPaused = true
            unifiedCrossfadeJob?.cancel()
            ytFadeOutJob?.cancel()
            ytFadeInJob?.cancel()
            if (s.outgoingYouTubeTrack != null) {
                YouTubeDeckController.setVolume(s.outgoingYtDeck, 0, computeYtBoostFactor(), s.isUltraAudioActive, s.isExtremeModeActive, s.extremeIntensity)
                YouTubeDeckController.setPlaying(s.outgoingYtDeck, false)
            }
            if (s.playing) {
                _state.update {
                    it.copy(
                        playing = false,
                        outgoingYouTubeTrack = null,
                        outgoingYtVolumeFactor = 0f,
                        ytCrossfadeFactor = 1f
                    )
                }
                syncPlaybackService()
            }
            return
        }
        // Protect against unsolicited Chromium WebView pause(2) events caused by View relayout,
        // screen lock, or buffer hiccups when the user never paused playback!
        if (!explicitUserPaused && !pausedByTransientFocusLoss && s.playing) {
            if (nowMs - transientPauseNudgeAtMs >= 1400L) {
                transientPauseNudgeAtMs = nowMs
                YouTubeDeckController.setPlaying(s.activeYtDeck, true)
                YouTubeDeckController.setVolume(
                    s.activeYtDeck,
                    (s.volume * s.ytCrossfadeFactor * 100f).toInt().coerceIn(0, 100),
                    computeYtBoostFactor(),
                    s.isUltraAudioActive,
                    s.isExtremeModeActive,
                    s.extremeIntensity
                )
            }
            return
        }
        if (s.playing) {
            _state.update { it.copy(playing = false) }
            syncPlaybackService()
        }
    }

    fun onYouTubeTrackEnded(videoId: String) {
        val activeId = _state.value.activeYouTubeTrack?.videoId ?: return
        if (videoId.isNotBlank() && videoId != activeId) return
        if (!ytActiveVideoHasStarted && _state.value.ytPositionSec < 1f) return
        next(auto = true, fromVideoId = activeId)
    }

    fun updateYouTubeProgress(currentSec: Int, durationSec: Int) {
        updateYouTubeProgressFloat(currentSec.toFloat(), durationSec.toFloat())
    }

    fun updateYouTubeProgressForVideo(videoId: String, currentSec: Float, durationSec: Float) {
        val activeId = _state.value.activeYouTubeTrack?.videoId ?: return
        if (videoId.isNotBlank() && videoId != activeId) return
        updateYouTubeProgressFloat(currentSec, durationSec)
    }

    fun updateYouTubeProgressFloat(currentSec: Float, durationSec: Float) {
        val before = _state.value
        val activeYt = before.activeYouTubeTrack ?: return
        val nowMs = System.currentTimeMillis()
        lastYtProgressAtMs = nowMs
        val justSought = nowMs - lastYtSeekAtMs < 800L
        val rawCur = currentSec.coerceAtLeast(0f)
        val cleanCur = if (justSought && kotlin.math.abs(rawCur - before.ytSeekTargetSec.toFloat()) > 2.5f) {
            before.ytSeekTargetSec.toFloat()
        } else {
            rawCur
        }
        val cleanDur = durationSec.coerceAtLeast(0f)
        // Reject stale end-of-previous-song progress ticks during the first 2.5s of a new track!
        if (!ytActiveVideoHasStarted && cleanDur > 3f && (cleanDur - cleanCur) < 2.0f && (nowMs - ytTrackStartedAtMs < 2500L)) {
            return
        }
        if (before.playing && cleanCur >= 0.4f && cleanDur > 0f && (!justSought || cleanCur < cleanDur - 1.5f)) {
            ytActiveVideoHasStarted = true
        }
        val cleanCurInt = cleanCur.toInt()
        val cleanDurInt = cleanDur.toInt()
        val durationJustArrived = before.ytDuration == 0 && cleanDurInt > 0

        val crossfadeSec = before.getSettingString("reproduccion", "crossfade").toIntOrNull() ?: 0
        val remaining = cleanDur - cleanCur
        val canAutoSkipNow = !justSought &&
            before.playing &&
            ytActiveVideoHasStarted &&
            (nowMs - ytTrackStartedAtMs >= 2500L) &&
            lastAutoEndedVideoId != activeYt.videoId &&
            (nowMs - lastAutoAdvanceAtMs >= 2200L)
        val canCrossfade = canAutoSkipNow &&
            crossfadeSec > 0 &&
            cleanDur > crossfadeSec + 6f &&
            remaining in 0.05f..crossfadeSec.toFloat() &&
            before.repeat != RepeatMode.ONE &&
            canAdvanceYouTubeQueue(before)

        val nextFadeFactor = if (crossfadeSec > 0 && cleanDur > crossfadeSec + 5f && remaining in 0f..crossfadeSec.toFloat() && !canCrossfade) {
            ytFadeInJob?.cancel()
            (remaining / crossfadeSec.toFloat()).coerceIn(0.06f, 1f)
        } else if (cleanCur >= crossfadeSec.toFloat() + 1f && before.ytCrossfadeFactor < 1f && ytFadeInJob?.isActive != true) {
            1f
        } else {
            before.ytCrossfadeFactor
        }

        _state.update {
            if (it.ytPositionSec == cleanCur && it.ytDurationSec == cleanDur && it.ytCrossfadeFactor == nextFadeFactor) it
            else it.copy(
                ytPosition = cleanCurInt,
                ytPositionSec = cleanCur,
                ytDuration = cleanDurInt,
                ytDurationSec = cleanDur,
                ytCrossfadeFactor = nextFadeFactor
            )
        }
        if (durationJustArrived) {
            syncPlaybackService()
            val ytKey = "yt:${activeYt.videoId}"
            val existing = _state.value.lyricsMap[ytKey]
            if (existing != null && existing.synced.isNullOrEmpty() && existing.plain.isNullOrBlank()) {
                loadLyricsForYouTube(activeYt, force = true)
            }
        }

        // Trigger overlapping dual-deck crossfade BEFORE the track finishes
        if (canCrossfade && ytCrossfadeTriggeredVideoId != activeYt.videoId) {
            ytCrossfadeTriggeredVideoId = activeYt.videoId
            next(auto = true, fromVideoId = activeYt.videoId)
            return
        }

        // End-of-track auto-advance watchdog when crossfade is off or track couldn't crossfade earlier
        if (canAutoSkipNow &&
            cleanDur > 3f &&
            (remaining <= 0.30f || cleanCur >= cleanDur - 0.20f) &&
            ytCrossfadeTriggeredVideoId != activeYt.videoId
        ) {
            next(auto = true, fromVideoId = activeYt.videoId)
        }
    }

    fun toggleYtLike(yt: YouTubeTrack) {
        val wasLiked = _state.value.ytLiked.any { it.videoId == yt.videoId }
        _state.update { s ->
            val next = if (wasLiked) s.ytLiked.filter { it.videoId != yt.videoId } else listOf(yt) + s.ytLiked
            s.copy(ytLiked = next)
        }
        persistLater()
        if (runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)) {
            viewModelScope.launch {
                if (wasLiked) {
                    cloudRepo.removeSavedTrack(yt.videoId, bucket = "liked")
                } else {
                    cloudRepo.upsertSavedTrack(yt, bucket = "liked")
                }
            }
        }
    }

    // Local audio playback actions
    fun playTracks(ids: List<String>, startIndex: Int = 0, source: String = "Música local") {
        val trackId = ids.getOrNull(startIndex) ?: return
        val track = Catalog.getTrack(trackId, _state.value.localTracks) ?: return
        unifiedCrossfadeJob?.cancel()
        preCueJob?.cancel()
        ytFadeOutJob?.cancel()
        ytFadeInJob?.cancel()
        ytActiveVideoHasStarted = false
        YouTubeDeckController.setPlaying(0, false)
        YouTubeDeckController.setPlaying(1, false)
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
                outgoingYouTubeTrack = null,
                outgoingYtVolumeFactor = 0f,
                preCuedYouTubeTrack = null,
                activeYtForTrackId = null,
                activeYtLoading = false,
                activeYtError = null,
                ytPosition = 0,
                ytDuration = 0
            )
        }
        syncAudioEngine(track, play = true, seekToSec = 0)
        syncPlaybackService()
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

    fun setPlaybackPlaying(shouldPlay: Boolean) {
        val s = _state.value
        if (shouldPlay && !s.playing) {
            togglePlay()
        } else if (!shouldPlay && s.playing) {
            togglePlay()
        }
    }

    fun togglePlay() {
        val s = _state.value
        if (s.activeYouTubeTrack != null) {
            val nextPlay = !s.playing
            explicitUserPaused = !nextPlay
            pausedByTransientFocusLoss = false
            if (!nextPlay) {
                unifiedCrossfadeJob?.cancel()
                ytFadeOutJob?.cancel()
                ytFadeInJob?.cancel()
                YouTubeDeckController.setPlaying(s.outgoingYtDeck, false)
            } else {
                // Ensure any stale local MediaPlayer focus is released before Chromium plays.
                abandonAudioFocus()
                if (s.ytCrossfadeFactor < 0.99f && unifiedCrossfadeJob?.isActive != true && ytFadeInJob?.isActive != true) {
                    // Restore full volume when resuming after a pause mid-crossfade
                    YouTubeDeckController.setVolume(
                        s.activeYtDeck,
                        (s.volume * 100f).toInt().coerceIn(0, 100),
                        computeYtBoostFactor(),
                        s.isUltraAudioActive,
                        s.isExtremeModeActive,
                        s.extremeIntensity
                    )
                }
            }
            YouTubeDeckController.setPlaying(s.activeYtDeck, nextPlay)
            _state.update {
                it.copy(
                    playing = nextPlay,
                    outgoingYouTubeTrack = if (!nextPlay) null else it.outgoingYouTubeTrack,
                    outgoingYtVolumeFactor = if (!nextPlay) 0f else it.outgoingYtVolumeFactor,
                    ytCrossfadeFactor = if (nextPlay && unifiedCrossfadeJob?.isActive != true && ytFadeInJob?.isActive != true) 1f else it.ytCrossfadeFactor
                )
            }
            syncPlaybackService()
            return
        }
        if (!s.hasSession && s.queue.isNotEmpty()) {
            explicitUserPaused = false
            pausedByTransientFocusLoss = false
            _state.update { it.copy(hasSession = true, playing = true) }
            syncAudioEngine(s.currentTrack, play = true)
            syncPlaybackService()
            return
        }
        val nextPlaying = !s.playing
        explicitUserPaused = !nextPlaying
        pausedByTransientFocusLoss = false
        _state.update { it.copy(playing = nextPlaying) }
        syncAudioEngine(s.currentTrack, play = nextPlaying)
        syncPlaybackService()
    }

    fun seek(seconds: Int) {
        val s = _state.value
        if (s.activeYouTubeTrack != null) {
            val maxYt = if (s.ytDuration > 0) s.ytDuration else maxOf(seconds, 600)
            val clampedYt = seconds.coerceIn(0, maxYt)
            lastAutoEndedVideoId = null
            ytCrossfadeTriggeredVideoId = null
            lastYtSeekAtMs = System.currentTimeMillis()
            ytFadeInJob?.cancel()
            YouTubeDeckController.seekTo(s.activeYtDeck, clampedYt)
            _state.update {
                it.copy(
                    ytPosition = clampedYt,
                    ytPositionSec = clampedYt.toFloat(),
                    ytCrossfadeFactor = 1f,
                    ytSeekTargetSec = clampedYt,
                    ytSeekSerial = it.ytSeekSerial + 1L
                )
            }
            return
        }
        val max = s.currentTrack?.duration ?: 300
        val clamped = seconds.coerceIn(0, max)
        crossfadeTriggeredForTrackId = null
        _state.update { it.copy(position = clamped, positionMs = clamped * 1000L) }
        runCatching {
            if (s.currentTrack?.localUri != null && mediaPlayer != null) {
                mediaPlayer?.seekTo(clamped * 1000)
            }
        }
    }

    fun setVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        val s = _state.value
        _state.update { it.copy(volume = v) }
        applyMediaPlayerStereoVolume(v)
        val (outL, outR) = stereoLRVolumes(v * s.outgoingYtVolumeFactor, s.equalizerConfig.stereoBalance)
        runCatching { outgoingPlayer?.setVolume(outL, outR) }
        if (s.activeYouTubeTrack != null) {
            val boost = computeYtBoostFactor()
            val pct = (v * s.ytCrossfadeFactor * 100f).toInt().coerceIn(0, 100)
            YouTubeDeckController.setVolume(
                s.activeYtDeck,
                pct,
                boost,
                s.isUltraAudioActive,
                s.isExtremeModeActive,
                s.extremeIntensity
            )
            if (s.outgoingYouTubeTrack != null) {
                val outPct = (v * s.outgoingYtVolumeFactor * 100f).toInt().coerceIn(0, 100)
                YouTubeDeckController.setVolume(
                    s.outgoingYtDeck,
                    outPct,
                    boost,
                    s.isUltraAudioActive,
                    s.isExtremeModeActive,
                    s.extremeIntensity
                )
            }
            syncOnlineAudioBoost()
        }
        persistLater()
    }

    fun setPlaybackSpeed(speed: Float) {
        val s = _state.value
        _state.update { it.copy(playbackSpeed = speed) }
        if (s.activeYouTubeTrack != null) {
            YouTubeDeckController.setSpeed(s.activeYtDeck, speed)
        }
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
        YouTubeDeckController.setPlaying(0, false)
        YouTubeDeckController.setPlaying(1, false)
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
        syncPlaybackService()
        persistLater()
    }

    fun next(auto: Boolean = false, fromVideoId: String? = null) {
        val s = _state.value
        if (auto) {
            val now = System.currentTimeMillis()
            if (s.isPureYouTubeSession) {
                val activeId = s.activeYouTubeTrack?.videoId ?: return
                if (fromVideoId != null && fromVideoId != activeId) return
                if (now - ytTrackStartedAtMs < 1200L) return
                if (lastAutoEndedVideoId == activeId) return
                if (now - lastAutoAdvanceAtMs < 1200L) return
                lastAutoEndedVideoId = activeId
                lastAutoAdvanceAtMs = now
            }
        } else if (s.isPureYouTubeSession) {
            lastAutoEndedVideoId = null
            lastAutoAdvanceAtMs = 0L
        }
        if (s.isPureYouTubeSession) {
            val activeId = s.activeYouTubeTrack?.videoId
            if (auto && s.repeat == RepeatMode.ONE && activeId != null) {
                explicitUserPaused = false
                pausedByTransientFocusLoss = false
                ytTrackStartedAtMs = System.currentTimeMillis()
                lastYtProgressAtMs = ytTrackStartedAtMs
                lastAutoEndedVideoId = null
                seek(0)
                YouTubeDeckController.setPlaying(s.activeYtDeck, true)
                _state.update { it.copy(playing = true, ytCrossfadeFactor = 1f) }
                syncPlaybackService()
                return
            }
            val max = s.ytQueue.size
            if (s.ytQueue.size <= 1) {
                if (s.autoplay) {
                    val pool = (s.homeCharts + s.genreTracksMap.values.flatten() + s.ytHistory + YouTubeApi.DEFAULT_LICENSED_TRACKS)
                        .distinctBy { it.videoId }
                        .filter { it.videoId != activeId }
                    if (pool.isNotEmpty()) {
                        val combined = listOfNotNull(s.activeYouTubeTrack) + pool
                        playYouTubeQueue(combined, 1, "Autoplay · VIBEATS", crossfadeFromCurrent = auto)
                        return
                    }
                }
                if (s.repeat == RepeatMode.ALL && s.ytQueue.isNotEmpty()) {
                    explicitUserPaused = false
                    pausedByTransientFocusLoss = false
                    ytTrackStartedAtMs = System.currentTimeMillis()
                    lastYtProgressAtMs = ytTrackStartedAtMs
                    lastAutoEndedVideoId = null
                    seek(0)
                    YouTubeDeckController.setPlaying(s.activeYtDeck, true)
                    _state.update { it.copy(playing = true, ytCrossfadeFactor = 1f) }
                    syncPlaybackService()
                } else if (auto) {
                    explicitUserPaused = true
                    _state.update { it.copy(playing = false, ytCrossfadeFactor = 1f) }
                    syncPlaybackService()
                }
                return
            }
            val nextIdx = if (s.shuffle && max > 1) {
                s.ytQueue.indices.filter { it != s.ytQueueIndex }.random()
            } else {
                val raw = s.ytQueueIndex + 1
                if (raw >= s.ytQueue.size) {
                    if (auto && s.repeat == RepeatMode.OFF && !s.autoplay) {
                        explicitUserPaused = true
                        _state.update { it.copy(playing = false, ytCrossfadeFactor = 1f) }
                        syncOnlineAudioBoost()
                        return
                    }
                    0
                } else raw
            }
            playYouTubeQueue(s.ytQueue, nextIdx, s.source, crossfadeFromCurrent = auto)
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
                _state.update { it.copy(playing = false, position = 0, positionMs = 0L) }
                return
            }
        }
        jumpTo(target)
    }

    // Dynamic Artist Profile (real YouTube banner, avatar, subscribers + iTunes discography)
    fun loadArtistProfile(artistName: String, force: Boolean = false) {
        val clean = artistName.trim()
        if (clean.isBlank()) return
        if (!force && _state.value.artistProfile?.name.equals(clean, ignoreCase = true) && !_state.value.artistProfileLoading) {
            return
        }
        artistProfileJob?.cancel()
        artistProfileJob = viewModelScope.launch {
            _state.update {
                it.copy(
                    artistProfile = if (it.artistProfile?.name.equals(clean, ignoreCase = true)) it.artistProfile else null,
                    artistProfileLoading = true,
                    artistProfileError = null
                )
            }
            MusicMetadataApi.fetchArtistProfile(clean)
                .onSuccess { profile ->
                    _state.update {
                        it.copy(artistProfile = profile, artistProfileLoading = false, artistProfileError = null)
                    }
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            artistProfileLoading = false,
                            artistProfileError = err.message ?: "No se pudo cargar el perfil de $clean."
                        )
                    }
                }
        }
    }

    fun toggleFollowArtistName(artistName: String) {
        val clean = artistName.trim()
        if (clean.isBlank()) return
        var followedNow = false
        _state.update { s ->
            val exists = s.followedArtists.any { it.equals(clean, ignoreCase = true) }
            val next = if (exists) {
                s.followedArtists.filterNot { it.equals(clean, ignoreCase = true) }
            } else {
                followedNow = true
                listOf(clean) + s.followedArtists
            }
            s.copy(followedArtists = next)
        }
        showToast(if (followedNow) "Siguiendo a $clean" else "Dejaste de seguir a $clean")
        persistLater()
    }

    fun playArtistAlbum(album: ArtistAlbumItem, onReady: () -> Unit = {}) {
        viewModelScope.launch {
            _state.update { it.copy(artistAlbumLoadingId = album.id) }
            val query = "${album.artistName} ${album.title}"
            YouTubeApi.searchOfficialAudio(query, maxResults = 20)
                .onSuccess { tracks ->
                    _state.update { it.copy(artistAlbumLoadingId = null) }
                    if (tracks.isNotEmpty()) {
                        playYouTubeQueue(tracks, 0, album.title)
                        onReady()
                    } else {
                        showToast("No se encontraron pistas para ${album.title}")
                    }
                }
                .onFailure {
                    _state.update { it.copy(artistAlbumLoadingId = null) }
                    showToast("No se pudo cargar el álbum ${album.title}")
                }
        }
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

    fun switchToAlternateYouTubeVersion(
        failedTrack: YouTubeTrack,
        excludeVideoIds: Set<String>,
        onComplete: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val alt = YouTubeApi.findAlternateEmbeddable(failedTrack, excludeVideoIds)
            if (alt == null) {
                showToast("No encontramos otra versión reproducible de esta canción")
                onComplete(false)
                return@launch
            }
            val current = _state.value
            if (current.activeYouTubeTrack?.videoId != failedTrack.videoId) {
                onComplete(false)
                return@launch
            }
            ytTrackStartedAtMs = System.currentTimeMillis()
            ytActiveVideoHasStarted = false
            lastAutoEndedVideoId = null
            ytCrossfadeTriggeredVideoId = null
            lastYtProgressAtMs = 0L
            explicitUserPaused = false
            pausedByTransientFocusLoss = false
            _state.update { s ->
                if (s.activeYouTubeTrack?.videoId != failedTrack.videoId) return@update s
                val updatedQueue = s.ytQueue.map { if (it.videoId == failedTrack.videoId) alt else it }
                s.copy(
                    activeYouTubeTrack = alt,
                    ytQueue = updatedQueue,
                    ytPosition = 0,
                    ytPositionSec = 0f,
                    ytDuration = 0,
                    ytDurationSec = 0f,
                    activeYtError = null,
                    playing = true
                )
            }
            val latest = _state.value
            YouTubeDeckController.loadVideo(
                deck = latest.activeYtDeck,
                videoId = alt.videoId,
                shouldPlay = true,
                volPct = (latest.volume * 100f).toInt().coerceIn(0, 100),
                speed = latest.playbackSpeed,
                boost = computeYtBoostFactor(),
                ultraMode = latest.isUltraAudioActive,
                extremeMode = latest.isExtremeModeActive,
                extremeIntensity = latest.extremeIntensity
            )
            syncPlaybackService()
            onComplete(true)
        }
    }

    // Real LRCLIB Lyrics loader (local/catalog tracks, duration-aware + smart translation)
    fun loadLyricsFor(track: Track) {
        if (_state.value.lyricsMap.containsKey(track.id)) {
            _state.value.lyricsMap[track.id]?.synced?.let { lines ->
                translateLyricsIfNeeded(track.id, lines.map { it.text })
            }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(lyricsLoading = true, lyricsError = null) }
            val res = LyricsProviderRegistry.lookup(
                title = track.title,
                artist = Catalog.artistNames(track),
                trackId = track.id,
                durationSec = track.duration
            )
            res.onSuccess { lyrics ->
                _state.update { it.copy(lyricsLoading = false, lyricsMap = it.lyricsMap + (track.id to lyrics)) }
                lyrics.synced?.let { lines -> translateLyricsIfNeeded(track.id, lines.map { it.text }) }
            }.onFailure {
                _state.update { it.copy(lyricsLoading = false, lyricsError = "No se pudo conectar con los proveedores de letras en este momento.") }
            }
        }
    }

    // Real multi-provider Live Synced Lyrics loader for YouTube tracks (LRCLIB -> LYRICS.OVH fallback)
    fun loadLyricsForYouTube(yt: YouTubeTrack, force: Boolean = false) {
        val key = "yt:${yt.videoId}"
        val existing = _state.value.lyricsMap[key]
        if (!force && existing != null && (!existing.synced.isNullOrEmpty() || !existing.plain.isNullOrBlank())) {
            existing.synced?.let { lines -> translateLyricsIfNeeded(key, lines.map { it.text }) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(lyricsLoading = true, lyricsError = null) }
            val (artist, title) = YouTubeApi.extractArtistAndTitle(yt.title, yt.channelTitle)
            val durSec = if (_state.value.activeYouTubeTrack?.videoId == yt.videoId) _state.value.ytDuration else 0
            LyricsProviderRegistry.lookup(
                title = title,
                artist = artist,
                trackId = null,
                durationSec = durSec,
                rawTitle = yt.title
            )
                .onSuccess { lyrics ->
                    _state.update { it.copy(lyricsLoading = false, lyricsMap = it.lyricsMap + (key to lyrics)) }
                    lyrics.synced?.let { lines -> translateLyricsIfNeeded(key, lines.map { it.text }) }
                }
                .onFailure {
                    _state.update { it.copy(lyricsLoading = false, lyricsError = "No se pudo conectar con LRCLIB en este momento.") }
                }
        }
    }

    fun translateLyricsIfNeeded(lyricsKey: String, lineTexts: List<String>, force: Boolean = false) {
        val s = _state.value
        if (!s.smartTranslationEnabled && !force) return
        if (lineTexts.isEmpty()) return
        val lang = s.appLanguageCode
        val existingKey = "$lyricsKey::$lang"
        if (!force && s.translatedLyricsMap.containsKey(existingKey)) return
        viewModelScope.launch {
            _state.update { it.copy(translatingLyricsKey = lyricsKey) }
            val translated = LyricsTranslator.translateLines(lyricsKey, lineTexts, lang)
            _state.update { cur ->
                cur.copy(
                    translatingLyricsKey = if (cur.translatingLyricsKey == lyricsKey) null else cur.translatingLyricsKey,
                    translatedLyricsMap = if (translated != null) cur.translatedLyricsMap + (existingKey to translated) else cur.translatedLyricsMap
                )
            }
        }
    }

    private fun backfillMissingReplayAlbums() {
        val missing = _state.value.replayPlays.filter { it.albumName.isNullOrBlank() }.take(15)
        if (missing.isEmpty()) return
        viewModelScope.launch {
            val resolved = mutableMapOf<String, String>()
            for (play in missing) {
                val info = MusicMetadataApi.resolveAlbumInfo(play.track.title, play.track.channelTitle)
                val albumName = info?.first ?: run {
                    val (artist, title) = YouTubeApi.extractArtistAndTitle(play.track.title, play.track.channelTitle)
                    LyricsApi.fetchAlbumName(title, artist)
                }
                if (!albumName.isNullOrBlank()) {
                    resolved[play.track.videoId] = albumName
                }
            }
            if (resolved.isNotEmpty()) {
                _state.update { cur ->
                    cur.copy(
                        replayPlays = cur.replayPlays.map { entry ->
                            val found = resolved[entry.track.videoId]
                            if (found != null && entry.albumName.isNullOrBlank()) entry.copy(albumName = found) else entry
                        }
                    )
                }
                persistLater()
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
        YouTubeApi.searchOfficialAudio(clean, maxResults = 35)
            .onSuccess { tracks ->
                if (_state.value.searchQuery.trim() != clean) return@onSuccess
                val filtered = MusicContentFilter.filterTracks(tracks)
                val finalTracks = if (filtered.isNotEmpty()) filtered.distinctBy { t -> t.videoId } else {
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

    private suspend fun clearCachedGoogleToken(token: String) {
        if (token.isBlank()) return
        withContext(Dispatchers.IO) {
            runCatching {
                GoogleAuthUtil.clearToken(getApplication<Application>(), token.trim())
            }
        }
    }

    private suspend fun trySilentGoogleYouTubeToken(staleTokenToClear: String? = null): YouTubeTokenBundle? {
        if (!staleTokenToClear.isNullOrBlank()) {
            clearCachedGoogleToken(staleTokenToClear)
        }
        val preferredEmail = _state.value.googleAuthEmail?.takeIf { it.contains("@") }
        suspend fun queryClient(accountEmail: String?): YouTubeTokenBundle? = suspendCancellableCoroutine { cont ->
            val started = runCatching {
                val builder = AuthorizationRequest.builder()
                    .setRequestedScopes(listOf(Scope(YouTubeAccountApi.SCOPE_YOUTUBE_SSL)))
                if (!accountEmail.isNullOrBlank()) {
                    builder.setAccount(Account(accountEmail, "com.google"))
                }
                Identity.getAuthorizationClient(getApplication<Application>())
                    .authorize(builder.build())
                    .addOnSuccessListener { authResult ->
                        if (!cont.isActive) return@addOnSuccessListener
                        val token = authResult.accessToken?.takeIf { !authResult.hasResolution() && it.isNotBlank() }
                        if (token != null) {
                            cont.resume(
                                YouTubeTokenBundle(
                                    accessToken = token,
                                    refreshToken = _state.value.ytTokens?.refreshToken,
                                    expiresAtMs = System.currentTimeMillis() + 3500_000L
                                )
                            )
                        } else {
                            cont.resume(null)
                        }
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            }.isSuccess
            if (!started && cont.isActive) cont.resume(null)
        }
        // Try default (unspecified account) or preferred account so a secondary Google account isn't blocked
        return (if (preferredEmail != null) queryClient(preferredEmail) ?: queryClient(null) else queryClient(null))
    }

    private suspend fun refreshYouTubeTokenIfNeeded(current: YouTubeTokenBundle, force: Boolean): YouTubeTokenBundle? {
        val expired = System.currentTimeMillis() >= current.expiresAtMs
        if (!force && !expired) return current

        if (!current.refreshToken.isNullOrBlank()) {
            val clientId = _state.value.ytOAuthClientId.ifBlank { defaultOAuthClientId }
            val refreshed = YouTubeAccountApi.refreshAccessToken(clientId, current.refreshToken).getOrNull()
            if (refreshed != null) {
                _state.update { it.copy(ytTokens = refreshed, ytNeedsReconnect = false) }
                persistLater()
                return refreshed
            }
        }

        val silent = trySilentGoogleYouTubeToken(staleTokenToClear = if (force) current.accessToken else null)
        if (silent != null) {
            _state.update { it.copy(ytTokens = silent, ytNeedsReconnect = false) }
            persistLater()
            return silent
        }
        return if (force) null else current
    }

    private fun isAuthError(err: Throwable?): Boolean {
        return err is YouTubeApiException &&
            (err.httpCode == 401 ||
                err.reason.equals("authError", true) ||
                err.reason.equals("insufficientPermissions", true) ||
                err.reason.equals("ACCESS_TOKEN_SCOPE_INSUFFICIENT", true))
    }

    fun connectYouTubeWithAccessToken(accessToken: String) {
        val clean = accessToken.trim()
        if (clean.isEmpty()) {
            _state.update { it.copy(ytAccountError = "Google no devolvió un token de acceso válido.") }
            return
        }
        val tok = YouTubeTokenBundle(
            accessToken = clean,
            refreshToken = null,
            expiresAtMs = System.currentTimeMillis() + 3500_000L
        )
        _state.update {
            it.copy(
                ytTokens = tok,
                showYouTubeAuthBubble = false,
                ytNeedsReconnect = false,
                ytAccountError = null
            )
        }
        persistLater()
        syncYouTubeAccount(showFeedback = true)
    }

    fun syncYouTubePublicHandle(handleOrUrl: String) {
        val clean = handleOrUrl.trim()
        if (clean.isEmpty()) {
            _state.update { it.copy(ytAccountError = "Escribe tu @usuario de YouTube (ejemplo: @miusuario).") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(ytAccountLoading = true, ytAccountError = null) }
            YouTubeAccountApi.fetchPublicChannelAndPlaylists(clean)
                .onSuccess { (profile, playlists) ->
                    _state.update {
                        it.copy(
                            ytAccountLoading = false,
                            ytProfile = profile,
                            ytUserPlaylists = playlists,
                            ytAccountError = null,
                            ytNeedsReconnect = false,
                            showYouTubeAuthBubble = false
                        )
                    }
                    persistLater()
                    showToast("${profile.title}: ${playlists.size} playlists públicas importadas")
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            ytAccountLoading = false,
                            ytAccountError = err.message ?: "No se pudo importar ese canal público de YouTube."
                        )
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
            _state.update { it.copy(ytAccountLoading = true, ytAccountError = null, ytNeedsReconnect = false) }
            val bundle = if (clean.startsWith("ya29.") || (clean.length > 100 && !clean.startsWith("4/"))) {
                Result.success(
                    YouTubeTokenBundle(
                        accessToken = clean,
                        refreshToken = null,
                        expiresAtMs = System.currentTimeMillis() + 3500_000L
                    )
                )
            } else {
                val clientId = _state.value.ytOAuthClientId.ifBlank { defaultOAuthClientId }
                YouTubeAccountApi.exchangeCodeForToken(clientId, clean)
            }
            bundle.onSuccess { tok ->
                _state.update { it.copy(ytTokens = tok, showYouTubeAuthBubble = false, ytNeedsReconnect = false) }
                persistLater()
                syncYouTubeAccount(showFeedback = true)
            }.onFailure { err ->
                _state.update {
                    it.copy(ytAccountLoading = false, ytAccountError = err.message ?: "Token o código inválido.")
                }
            }
        }
    }

    fun syncYouTubeAccount(showFeedback: Boolean = false) {
        val currentTokens = _state.value.ytTokens
        if (currentTokens == null || currentTokens.accessToken.isBlank()) {
            val handle = _state.value.ytProfile?.handle?.takeIf { it.startsWith("@") }
            if (!handle.isNullOrBlank()) syncYouTubePublicHandle(handle)
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(ytAccountLoading = true, ytAccountError = null) }
            var activeToken = refreshYouTubeTokenIfNeeded(currentTokens, force = false) ?: currentTokens
            var access = activeToken.accessToken

            var profileRes = YouTubeAccountApi.fetchMyChannel(access)
            var playlistsRes = YouTubeAccountApi.fetchMyPlaylists(access)
            var likedRes = YouTubeAccountApi.fetchMyLikedVideos(access)

            val initialErr = profileRes.exceptionOrNull() ?: playlistsRes.exceptionOrNull() ?: likedRes.exceptionOrNull()
            if (isAuthError(initialErr)) {
                val renewed = refreshYouTubeTokenIfNeeded(activeToken, force = true)
                if (renewed != null) {
                    activeToken = renewed
                    access = renewed.accessToken
                    profileRes = YouTubeAccountApi.fetchMyChannel(access)
                    playlistsRes = YouTubeAccountApi.fetchMyPlaylists(access)
                    likedRes = YouTubeAccountApi.fetchMyLikedVideos(access)
                }
            }

            // If Data API still failed with 401/403, verify if the granted token actually includes YouTube scope
            val remainingErr = profileRes.exceptionOrNull() ?: playlistsRes.exceptionOrNull()
            val scopeMissing = isAuthError(remainingErr) && !YouTubeAccountApi.verifyHasYouTubeScope(access)

            val likesPlaylistId = profileRes.getOrNull()?.likesPlaylistId
                ?: _state.value.ytProfile?.likesPlaylistId
                ?: "LL"
            if (likedRes.getOrNull().isNullOrEmpty() && !isAuthError(profileRes.exceptionOrNull())) {
                val fallbackLikes = YouTubeAccountApi.fetchPlaylistItems(access, likesPlaylistId)
                if (fallbackLikes.isSuccess && !fallbackLikes.getOrNull().isNullOrEmpty()) {
                    likedRes = fallbackLikes
                }
            }

            val profile = profileRes.getOrNull() ?: _state.value.ytProfile
            val playlists = playlistsRes.getOrNull() ?: _state.value.ytUserPlaylists
            val liked = likedRes.getOrNull() ?: _state.value.ytAccountLiked

            val playlistsErr = playlistsRes.exceptionOrNull()
            val profileErr = profileRes.exceptionOrNull()
            val likedErr = likedRes.exceptionOrNull()
            val fatalErr = when {
                scopeMissing -> YouTubeApiException(403, "ACCESS_TOKEN_SCOPE_INSUFFICIENT", "El token actual no tiene permiso de YouTube. Toca Reconectar con Google y acepta el permiso de YouTube.")
                playlistsErr != null -> playlistsErr
                profileErr != null && playlists.isEmpty() -> profileErr
                likedErr != null && playlists.isEmpty() && liked.isEmpty() -> likedErr
                else -> null
            }
            val needsReconnect = scopeMissing || isAuthError(fatalErr)

            _state.update {
                it.copy(
                    ytAccountLoading = false,
                    ytProfile = profile,
                    ytUserPlaylists = playlists,
                    ytAccountLiked = liked,
                    ytAccountError = fatalErr?.message,
                    ytNeedsReconnect = needsReconnect
                )
            }
            persistLater()

            if (showFeedback) {
                if (fatalErr != null) {
                    showToast(fatalErr.message ?: "Error al sincronizar con YouTube")
                } else {
                    showToast("YouTube sincronizado: ${playlists.size} playlists · ${liked.size} favoritas")
                }
            }
        }
    }

    fun openYouTubePlaylist(playlist: YouTubePlaylist, cachedFallbackTracks: List<YouTubeTrack> = emptyList()) {
        val offlineFallback = cachedFallbackTracks.ifEmpty {
            _state.value.downloadedPlaylists
                .firstOrNull { it.id == "yt_${playlist.id}" || it.id == playlist.id }
                ?.ytTracks
                .orEmpty()
        }
        val currentTokens = _state.value.ytTokens
        _state.update {
            it.copy(
                selectedYtPlaylist = playlist,
                selectedYtPlaylistItems = offlineFallback,
                selectedYtPlaylistLoading = offlineFallback.isEmpty()
            )
        }
        viewModelScope.launch {
            var res: Result<List<YouTubeTrack>> = if (currentTokens != null && currentTokens.accessToken.isNotBlank()) {
                var activeToken = refreshYouTubeTokenIfNeeded(currentTokens, force = false) ?: currentTokens
                var apiRes = YouTubeAccountApi.fetchPlaylistItems(activeToken.accessToken, playlist.id)
                if (isAuthError(apiRes.exceptionOrNull())) {
                    val renewed = refreshYouTubeTokenIfNeeded(activeToken, force = true)
                    if (renewed != null) {
                        apiRes = YouTubeAccountApi.fetchPlaylistItems(renewed.accessToken, playlist.id)
                    }
                }
                apiRes
            } else {
                YouTubeAccountApi.fetchPublicPlaylistItems(playlist.id)
            }

            var usedPublicSource = currentTokens == null || currentTokens.accessToken.isBlank()
            // If Data API failed (e.g. accessNotConfigured) or returned error, try keyless public playlist fetch
            if (res.isFailure) {
                val publicRes = YouTubeAccountApi.fetchPublicPlaylistItems(playlist.id)
                if (publicRes.isSuccess && !publicRes.getOrNull().isNullOrEmpty()) {
                    res = publicRes
                    usedPublicSource = true
                }
            }

            res.onSuccess { rawTracks ->
                val tracks = if (usedPublicSource) MusicContentFilter.filterTracks(rawTracks) else rawTracks
                _state.update { it.copy(selectedYtPlaylistItems = tracks, selectedYtPlaylistLoading = false, ytAccountError = null) }
            }.onFailure { err ->
                if (offlineFallback.isNotEmpty()) {
                    _state.update { it.copy(selectedYtPlaylistLoading = false) }
                } else {
                    val needRec = isAuthError(err)
                    _state.update {
                        it.copy(
                            selectedYtPlaylistItems = emptyList(),
                            selectedYtPlaylistLoading = false,
                            ytAccountError = err.message,
                            ytNeedsReconnect = needRec
                        )
                    }
                    showToast(err.message ?: "No se pudo cargar esta playlist")
                }
            }
        }
    }

    fun clearSelectedYouTubePlaylist() {
        _state.update { it.copy(selectedYtPlaylist = null, selectedYtPlaylistItems = emptyList(), selectedYtPlaylistLoading = false) }
    }

    fun openYouTubePlaylistPicker(yt: YouTubeTrack?) {
        _state.update { it.copy(pickerYouTubeTrack = yt) }
    }

    fun addVideoToYouTubePlaylist(playlist: YouTubePlaylist, video: YouTubeTrack) {
        val currentTokens = _state.value.ytTokens
        if (currentTokens == null || currentTokens.accessToken.isBlank()) {
            showToast("Conecta tu cuenta de YouTube primero")
            _state.update { it.copy(pickerYouTubeTrack = null) }
            return
        }
        viewModelScope.launch {
            var activeToken = refreshYouTubeTokenIfNeeded(currentTokens, force = false) ?: currentTokens
            var res = YouTubeAccountApi.addVideoToPlaylist(activeToken.accessToken, playlist.id, video.videoId)
            if (isAuthError(res.exceptionOrNull())) {
                val renewed = refreshYouTubeTokenIfNeeded(activeToken, force = true)
                if (renewed != null) {
                    activeToken = renewed
                    res = YouTubeAccountApi.addVideoToPlaylist(renewed.accessToken, playlist.id, video.videoId)
                }
            }
            res.onSuccess {
                showToast("Añadida a “${playlist.title}” en YouTube")
                _state.update { s ->
                    val updatedItems = if (s.selectedYtPlaylist?.id == playlist.id &&
                        s.selectedYtPlaylistItems.none { it.videoId == video.videoId }
                    ) {
                        s.selectedYtPlaylistItems + video
                    } else s.selectedYtPlaylistItems
                    s.copy(
                        pickerYouTubeTrack = null,
                        selectedYtPlaylistItems = updatedItems,
                        ytUserPlaylists = s.ytUserPlaylists.map { pl ->
                            if (pl.id == playlist.id) pl.copy(itemCount = pl.itemCount + 1) else pl
                        }
                    )
                }
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo añadir el video a la playlist")
                _state.update { it.copy(pickerYouTubeTrack = null, ytAccountError = err.message, ytNeedsReconnect = isAuthError(err)) }
            }
        }
    }

    // Onboarding, Custom Avatar & Firebase Cloud Recovery / Sync
    private fun observeCloudProfile(uid: String) {
        profileObserverJob?.cancel()
        profileObserverJob = viewModelScope.launch {
            runCatching {
                cloudRepo.observeUserProfile(uid).collect { remote ->
                    if (remote != null) {
                        val avatar = AvatarConfig(
                            style = remote.avatarStyle,
                            gradientIndex = remote.avatarGradientIndex.toInt(),
                            iconKey = remote.avatarIconKey,
                            photoUri = remote.avatarPhotoUrl
                        )
                        _state.update { s ->
                            val updatedAccounts = s.accounts.map { acc ->
                                if (acc.id == s.currentAccountId) {
                                    acc.copy(
                                        name = remote.displayName.ifBlank { acc.name },
                                        firstName = remote.firstName.ifBlank { acc.firstName },
                                        lastName = remote.lastName.ifBlank { acc.lastName },
                                        avatar = avatar
                                    )
                                } else acc
                            }
                            s.copy(
                                userFirstName = remote.firstName.ifBlank { s.userFirstName },
                                userLastName = remote.lastName.ifBlank { s.userLastName },
                                favoriteGenres = remote.favoriteGenres.ifEmpty { s.favoriteGenres },
                                favoriteArtists = remote.favoriteArtists.ifEmpty { s.favoriteArtists },
                                userAvatar = avatar,
                                accounts = updatedAccounts
                            )
                        }
                    }
                }
            }
        }
    }

    fun setDraftProfileDetails(firstName: String, lastName: String) {
        _state.update {
            it.copy(
                userFirstName = firstName.trim(),
                userLastName = lastName.trim()
            )
        }
        persistLater()
    }

    fun setDraftTastes(genres: List<String>, artists: List<String>) {
        _state.update {
            it.copy(
                favoriteGenres = genres.distinct(),
                favoriteArtists = artists.distinct()
            )
        }
        persistLater()
    }

    fun updateUserAvatar(avatar: AvatarConfig) {
        _state.update { s ->
            val updatedAccounts = s.accounts.map { acc ->
                if (acc.id == s.currentAccountId) acc.copy(avatar = avatar) else acc
            }
            s.copy(userAvatar = avatar, accounts = updatedAccounts)
        }
        persistLater()
        val s = _state.value
        val activeUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (activeUser != null) {
            viewModelScope.launch {
                val displayName = s.displayUserName
                cloudRepo.saveOrUpdateProfile(
                    firstName = s.userFirstName,
                    lastName = s.userLastName,
                    displayName = displayName,
                    email = activeUser.email ?: s.googleAuthEmail.orEmpty(),
                    favoriteGenres = s.favoriteGenres,
                    favoriteArtists = s.favoriteArtists,
                    avatar = avatar,
                    onboardingCompleted = s.onboardingCompleted
                )
            }
        }
    }

    fun clearCloudError() {
        _state.update { it.copy(cloudError = null) }
    }

    fun recoverOrInitializeFromGoogle(
        firebaseUser: FirebaseUser,
        draftFirstName: String,
        draftLastName: String,
        draftGenres: List<String>,
        draftArtists: List<String>,
        draftAvatar: AvatarConfig,
        onFinished: (recoveredExisting: Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    cloudSyncing = true,
                    cloudError = null,
                    googleAuthUid = firebaseUser.uid,
                    googleAuthEmail = firebaseUser.email
                )
            }

            val bundleResult = cloudRepo.fetchCurrentUserBundle()
            val email = firebaseUser.email.orEmpty().trim().lowercase()
            val rawNameParts = (firebaseUser.displayName ?: "").trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            val fallbackFirst = draftFirstName.trim().ifBlank { rawNameParts.firstOrNull() ?: email.substringBefore('@').ifBlank { "Usuario" } }
            val fallbackLast = draftLastName.trim().ifBlank { rawNameParts.drop(1).joinToString(" ") }

            bundleResult.onSuccess { recovered ->
                if (recovered != null) {
                    val p = recovered.profile
                    val finalFirst = p.firstName.ifBlank { fallbackFirst }
                    val finalLast = p.lastName.ifBlank { fallbackLast }
                    val finalDisplay = listOf(finalFirst, finalLast).filter { it.isNotBlank() }.joinToString(" ")
                        .ifBlank { p.displayName.ifBlank { fallbackFirst } }
                    val finalGenres = p.favoriteGenres.ifEmpty { draftGenres }
                    val finalArtists = p.favoriteArtists.ifEmpty { draftArtists }
                    val finalAvatar = AvatarConfig(
                        style = p.avatarStyle,
                        gradientIndex = p.avatarGradientIndex.toInt(),
                        iconKey = p.avatarIconKey,
                        photoUri = p.avatarPhotoUrl ?: draftAvatar.photoUri
                    )
                    val accountId = "acc-${firebaseUser.uid}"
                    val handle = "@" + (email.substringBefore('@').replace(Regex("[^a-zA-Z0-9._]"), "").ifBlank { "essnt" })
                    val userAccount = UserAccount(
                        id = accountId,
                        name = finalDisplay,
                        firstName = finalFirst,
                        lastName = finalLast,
                        handle = handle,
                        email = email,
                        avatar = finalAvatar,
                        isCurrent = true
                    )
                    val summary = buildString {
                        append("Recuperamos tu perfil de la nube")
                        val counts = mutableListOf<String>()
                        if (recovered.likedTracks.isNotEmpty()) counts.add("${recovered.likedTracks.size} favoritas")
                        if (recovered.historyTracks.isNotEmpty()) counts.add("${recovered.historyTracks.size} recientes")
                        if (recovered.playlists.isNotEmpty()) counts.add("${recovered.playlists.size} playlists")
                        if (counts.isNotEmpty()) append(" (${counts.joinToString(" · ")})")
                    }

                    _state.update { s ->
                        val others = s.accounts.filter { it.id != accountId && !it.email.equals(email, true) }.map { it.copy(isCurrent = false) }
                        s.copy(
                            cloudSyncing = false,
                            cloudRecoveredExistingProfile = true,
                            cloudRecoverySummary = summary,
                            cloudError = null,
                            userFirstName = finalFirst,
                            userLastName = finalLast,
                            favoriteGenres = finalGenres,
                            favoriteArtists = finalArtists,
                            userAvatar = finalAvatar,
                            accounts = listOf(userAccount) + others,
                            currentAccountId = accountId,
                            ytLiked = recovered.likedTracks,
                            ytHistory = recovered.historyTracks,
                            playlists = recovered.playlists
                        )
                    }
                    persistLater()
                    observeCloudProfile(firebaseUser.uid)
                    showToast("Perfil y música recuperados desde tu cuenta")
                    onFinished(true)
                } else {
                    // Brand new user: start completely from 0 (no liked, history, or playlists)
                    val finalDisplay = listOf(fallbackFirst, fallbackLast).filter { it.isNotBlank() }.joinToString(" ")
                    val accountId = "acc-${firebaseUser.uid}"
                    val handle = "@" + (email.substringBefore('@').replace(Regex("[^a-zA-Z0-9._]"), "").ifBlank { "essnt" })
                    val userAccount = UserAccount(
                        id = accountId,
                        name = finalDisplay,
                        firstName = fallbackFirst,
                        lastName = fallbackLast,
                        handle = handle,
                        email = email,
                        avatar = draftAvatar,
                        isCurrent = true
                    )

                    _state.update { s ->
                        val others = s.accounts.filter { it.id != accountId && !it.email.equals(email, true) }.map { it.copy(isCurrent = false) }
                        s.copy(
                            cloudSyncing = false,
                            cloudRecoveredExistingProfile = false,
                            cloudRecoverySummary = "Cuenta nueva creada · Empiezas desde 0",
                            cloudError = null,
                            userFirstName = fallbackFirst,
                            userLastName = fallbackLast,
                            favoriteGenres = draftGenres,
                            favoriteArtists = draftArtists,
                            userAvatar = draftAvatar,
                            accounts = listOf(userAccount) + others,
                            currentAccountId = accountId,
                            liked = emptyList(),
                            savedAlbums = emptyList(),
                            followed = emptyList(),
                            playlists = emptyList(),
                            history = emptyList(),
                            ytLiked = emptyList(),
                            ytHistory = emptyList(),
                            replayPlays = emptyList(),
                            ytUserPlaylists = emptyList(),
                            seconds = 0L
                        )
                    }
                    cloudRepo.saveOrUpdateProfile(
                        firstName = fallbackFirst,
                        lastName = fallbackLast,
                        displayName = finalDisplay,
                        email = email,
                        favoriteGenres = draftGenres,
                        favoriteArtists = draftArtists,
                        avatar = draftAvatar,
                        onboardingCompleted = false
                    )
                    persistLater()
                    observeCloudProfile(firebaseUser.uid)
                    showToast("Cuenta nueva conectada con Google")
                    onFinished(false)
                }
            }.onFailure { err ->
                val finalDisplay = listOf(fallbackFirst, fallbackLast).filter { it.isNotBlank() }.joinToString(" ")
                val accountId = "acc-${firebaseUser.uid}"
                val handle = "@" + (email.substringBefore('@').replace(Regex("[^a-zA-Z0-9._]"), "").ifBlank { "essnt" })
                val userAccount = UserAccount(
                    id = accountId,
                    name = finalDisplay,
                    firstName = fallbackFirst,
                    lastName = fallbackLast,
                    handle = handle,
                    email = email,
                    avatar = draftAvatar,
                    isCurrent = true
                )
                _state.update { s ->
                    val others = s.accounts.filter { it.id != accountId }.map { it.copy(isCurrent = false) }
                    s.copy(
                        cloudSyncing = false,
                        cloudRecoveredExistingProfile = false,
                        cloudError = err.message ?: "No se pudo consultar tu perfil en la nube.",
                        userFirstName = fallbackFirst,
                        userLastName = fallbackLast,
                        accounts = listOf(userAccount) + others,
                        currentAccountId = accountId
                    )
                }
                persistLater()
                onFinished(false)
            }
        }
    }

    fun completeOnboarding(
        firstName: String,
        lastName: String,
        genres: List<String>,
        artists: List<String>,
        avatar: AvatarConfig
    ) {
        val cleanFirst = firstName.trim()
        val cleanLast = lastName.trim()
        val displayName = listOf(cleanFirst, cleanLast).filter { it.isNotBlank() }.joinToString(" ")
        _state.update { s ->
            val updatedAccounts = s.accounts.map { acc ->
                if (acc.id == s.currentAccountId) {
                    acc.copy(
                        name = displayName.ifBlank { acc.name },
                        firstName = cleanFirst.ifBlank { acc.firstName },
                        lastName = cleanLast.ifBlank { acc.lastName },
                        avatar = avatar
                    )
                } else acc
            }
            s.copy(
                onboardingCompleted = true,
                userFirstName = cleanFirst,
                userLastName = cleanLast,
                favoriteGenres = genres.distinct(),
                favoriteArtists = artists.distinct(),
                userAvatar = avatar,
                accounts = updatedAccounts
            )
        }
        persistLater()
        val activeUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (activeUser != null) {
            viewModelScope.launch {
                cloudRepo.saveOrUpdateProfile(
                    firstName = cleanFirst,
                    lastName = cleanLast,
                    displayName = displayName.ifBlank { activeUser.displayName ?: "Usuario" },
                    email = activeUser.email.orEmpty(),
                    favoriteGenres = genres.distinct(),
                    favoriteArtists = artists.distinct(),
                    avatar = avatar,
                    onboardingCompleted = true
                )
            }
        }
        loadHomeCharts(force = true)
    }

    fun reopenOnboarding() {
        _state.update { it.copy(onboardingCompleted = false, showProfileSheet = false) }
        persistLater()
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
        val owner = _state.value.ytProfile?.title ?: _state.value.currentAccount?.name ?: _state.value.displayUserName
        if (id != null) {
            var updatedPlaylist: Playlist? = null
            _state.update { s ->
                s.copy(playlists = s.playlists.map {
                    if (it.id == id) it.copy(title = title, description = description).also { pl -> updatedPlaylist = pl } else it
                })
            }
            persistLater()
            val pl = updatedPlaylist
            if (pl != null && runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)) {
                viewModelScope.launch { cloudRepo.upsertPlaylist(pl) }
            }
            return id
        }
        val created = Playlist("pl-${System.currentTimeMillis()}", title, description, owner, emptyList())
        _state.update { it.copy(playlists = listOf(created) + it.playlists) }
        persistLater()
        if (runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)) {
            viewModelScope.launch { cloudRepo.upsertPlaylist(created) }
        }
        return created.id
    }

    fun createColabPlaylist(rawTitle: String, description: String = "Playlist colaborativa con amigos"): String {
        val cleanTitle = rawTitle.trim().ifBlank { "COLAB · ESSNT" }
        val code = (1000..9999).random()
        val id = savePlaylist(
            id = null,
            title = cleanTitle,
            description = "$description · Código: ESSNT-$code"
        )
        showToast("Playlist Colab creada · Código ESSNT-$code")
        return id
    }

    fun importPlaylistFromUrl(rawUrl: String) {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) {
            showToast("Pega un enlace válido de YouTube Music o Spotify")
            return
        }
        viewModelScope.launch {
            val ytListMatch = Regex("""[?&]list=([A-Za-z0-9_-]+)""").find(trimmed)
            val spotifyMatch = Regex("""spotify\.com/playlist/([A-Za-z0-9]+)""").find(trimmed)
            when {
                ytListMatch != null -> {
                    val playlistId = ytListMatch.groupValues[1]
                    showToast("Importando playlist de YouTube…")
                    val access = _state.value.ytTokens?.accessToken
                    val itemsResult = if (!access.isNullOrBlank()) {
                        YouTubeAccountApi.fetchPlaylistItems(access, playlistId)
                    } else {
                        Result.failure(Exception("Conecta tu cuenta de YouTube para importar listas completas."))
                    }
                    itemsResult.onSuccess { rawTracks ->
                        val ytTracks = MusicContentFilter.filterTracks(rawTracks)
                        if (ytTracks.isEmpty()) {
                            showToast("La playlist no contiene música verificable o es privada")
                            return@onSuccess
                        }
                        val owner = _state.value.ytProfile?.title ?: _state.value.displayUserName
                        val pl = Playlist(
                            id = "pl-yt-${System.currentTimeMillis()}",
                            title = "Importada de YouTube (${ytTracks.size})",
                            description = "Importada desde $trimmed",
                            owner = owner,
                            trackIds = emptyList(),
                            ytTracks = ytTracks
                        )
                        _state.update { it.copy(playlists = listOf(pl) + it.playlists) }
                        persistLater()
                        if (runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)) {
                            cloudRepo.upsertPlaylist(pl)
                        }
                        showToast("Playlist musical importada (${ytTracks.size} canciones)")
                    }.onFailure { err ->
                        showToast(err.message ?: "No se pudo importar la playlist de YouTube")
                    }
                }
                spotifyMatch != null -> {
                    showToast("Analizando enlace de Spotify…")
                    val playlistId = spotifyMatch.groupValues[1]
                    val spotifyToken = _state.value.dashboardApis
                        .firstOrNull { it.provider == ApiProviderType.SPOTIFY && it.connected }?.apiKeyOrToken
                    val fetchedTitleAndTracks: Result<Pair<String, List<String>>> = kotlinx.coroutines.withContext(Dispatchers.IO) {
                        runCatching {
                            // Use Spotify oEmbed to read real playlist name cleanly without requiring private keys
                            val oEmbedUrl = java.net.URL("https://open.spotify.com/oembed?url=${Uri.encode(trimmed)}")
                            val oConn = (oEmbedUrl.openConnection() as java.net.HttpURLConnection).apply {
                                connectTimeout = 6000
                                readTimeout = 6000
                            }
                            val oTitle = try {
                                if (oConn.responseCode in 200..299) {
                                    val body = oConn.inputStream.bufferedReader().readText()
                                    org.json.JSONObject(body).optString("title", "Playlist de Spotify")
                                } else "Playlist de Spotify"
                            } finally {
                                oConn.disconnect()
                            }
                            val queries = mutableListOf<String>()
                            if (!spotifyToken.isNullOrBlank()) {
                                val apiConn = (java.net.URL("https://api.spotify.com/v1/playlists/$playlistId/tracks?limit=40").openConnection() as java.net.HttpURLConnection).apply {
                                    setRequestProperty("Authorization", "Bearer $spotifyToken")
                                    connectTimeout = 7000
                                    readTimeout = 7000
                                }
                                try {
                                    if (apiConn.responseCode in 200..299) {
                                        val json = org.json.JSONObject(apiConn.inputStream.bufferedReader().readText())
                                        val items = json.optJSONArray("items")
                                        if (items != null) {
                                            for (i in 0 until items.length()) {
                                                val trackObj = items.optJSONObject(i)?.optJSONObject("track") ?: continue
                                                val tName = trackObj.optString("name", "")
                                                val artists = trackObj.optJSONArray("artists")
                                                val aName = artists?.optJSONObject(0)?.optString("name", "") ?: ""
                                                if (tName.isNotBlank()) queries.add("$tName $aName".trim())
                                            }
                                        }
                                    }
                                } finally {
                                    apiConn.disconnect()
                                }
                            }
                            oTitle to queries
                        }
                    }
                    fetchedTitleAndTracks.onSuccess { (title, queries) ->
                        val matched = mutableListOf<YouTubeTrack>()
                        for (q in queries.take(25)) {
                            YouTubeApi.searchOfficialAudio(q, maxResults = 1).getOrNull()?.firstOrNull()?.let { matched.add(it) }
                        }
                        val owner = _state.value.ytProfile?.title ?: _state.value.displayUserName
                        val pl = Playlist(
                            id = "pl-sp-${System.currentTimeMillis()}",
                            title = title,
                            description = if (matched.isNotEmpty()) {
                                "Importada de Spotify · ${matched.size} canciones enlazadas"
                            } else {
                                "Importada de Spotify ($trimmed). Conecta tu token de Spotify en My Dashboard para importar cada pista."
                            },
                            owner = owner,
                            trackIds = emptyList(),
                            ytTracks = matched
                        )
                        _state.update { it.copy(playlists = listOf(pl) + it.playlists) }
                        persistLater()
                        if (runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)) {
                            cloudRepo.upsertPlaylist(pl)
                        }
                        showToast(
                            if (matched.isNotEmpty()) "“$title” importada (${matched.size} pistas)"
                            else "“$title” creada (conecta Spotify en My Dashboard para traer las pistas)"
                        )
                    }.onFailure {
                        showToast("No se pudo leer el enlace de Spotify")
                    }
                }
                else -> showToast("Enlace no reconocido. Usa una playlist de YouTube Music o Spotify.")
            }
        }
    }

    fun deletePlaylist(id: String) {
        val before = _state.value.playlists
        val target = before.firstOrNull { it.id == id } ?: return
        _state.update { it.copy(playlists = it.playlists.filter { p -> p.id != id }) }
        persistLater()
        if (runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)) {
            viewModelScope.launch { cloudRepo.deletePlaylist(id) }
        }
        showToast("“${target.title}” eliminada", "Deshacer") {
            _state.update { it.copy(playlists = before) }
            persistLater()
            if (runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)) {
                viewModelScope.launch { cloudRepo.upsertPlaylist(target) }
            }
        }
    }

    fun addToPlaylist(playlistId: String, trackId: String): Boolean {
        val target = _state.value.playlists.firstOrNull { it.id == playlistId } ?: return false
        if (trackId in target.trackIds) return false
        var updated: Playlist? = null
        _state.update { s ->
            s.copy(playlists = s.playlists.map {
                if (it.id == playlistId) it.copy(trackIds = it.trackIds + trackId).also { pl -> updated = pl } else it
            })
        }
        persistLater()
        val pl = updated
        if (pl != null && runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)) {
            viewModelScope.launch { cloudRepo.upsertPlaylist(pl) }
        }
        return true
    }

    fun removeFromPlaylist(playlistId: String, trackId: String) {
        var updated: Playlist? = null
        _state.update { s ->
            s.copy(playlists = s.playlists.map {
                if (it.id == playlistId) it.copy(trackIds = it.trackIds - trackId).also { pl -> updated = pl } else it
            })
        }
        persistLater()
        val pl = updated
        if (pl != null && runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)) {
            viewModelScope.launch { cloudRepo.upsertPlaylist(pl) }
        }
    }

    fun removeBatchFromPlaylist(
        playlistId: String,
        localTrackIds: Set<String>,
        ytVideoIds: Set<String>
    ) {
        if (localTrackIds.isEmpty() && ytVideoIds.isEmpty()) return
        val before = _state.value.playlists
        var removedCount = 0
        var updated: Playlist? = null
        _state.update { s ->
            s.copy(playlists = s.playlists.map { pl ->
                if (pl.id == playlistId) {
                    val newLocal = pl.trackIds.filterNot { it in localTrackIds }
                    val newYt = pl.ytTracks.filterNot { it.videoId in ytVideoIds }
                    removedCount = (pl.trackIds.size - newLocal.size) + (pl.ytTracks.size - newYt.size)
                    pl.copy(trackIds = newLocal, ytTracks = newYt).also { updated = it }
                } else pl
            })
        }
        persistLater()
        val pl = updated
        if (pl != null && runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)) {
            viewModelScope.launch { cloudRepo.upsertPlaylist(pl) }
        }
        if (removedCount > 0) {
            val label = if (removedCount == 1) "1 canción quitada" else "$removedCount canciones quitadas"
            showToast(label, "Deshacer") {
                _state.update { it.copy(playlists = before) }
                persistLater()
                val restored = before.firstOrNull { it.id == playlistId }
                if (restored != null && runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)) {
                    viewModelScope.launch { cloudRepo.upsertPlaylist(restored) }
                }
            }
        }
    }

    fun addYouTubeToLocalPlaylist(playlistId: String, yt: YouTubeTrack): Boolean {
        val target = _state.value.playlists.firstOrNull { it.id == playlistId } ?: return false
        if (target.ytTracks.any { it.videoId == yt.videoId }) return false
        var updated: Playlist? = null
        _state.update { s ->
            s.copy(playlists = s.playlists.map {
                if (it.id == playlistId) it.copy(ytTracks = it.ytTracks + yt).also { pl -> updated = pl } else it
            })
        }
        persistLater()
        val pl = updated
        if (pl != null && runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)) {
            viewModelScope.launch { cloudRepo.upsertPlaylist(pl) }
        }
        return true
    }

    fun removeYouTubeFromLocalPlaylist(playlistId: String, videoId: String) {
        val before = _state.value.playlists
        var removedTitle: String? = null
        var restoredTrack: YouTubeTrack? = null
        var updated: Playlist? = null
        _state.update { s ->
            s.copy(playlists = s.playlists.map {
                if (it.id == playlistId) {
                    val found = it.ytTracks.firstOrNull { t -> t.videoId == videoId }
                    restoredTrack = found
                    removedTitle = found?.title
                    it.copy(ytTracks = it.ytTracks.filterNot { t -> t.videoId == videoId }).also { pl -> updated = pl }
                } else it
            })
        }
        persistLater()
        val pl = updated
        if (pl != null && runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)) {
            viewModelScope.launch { cloudRepo.upsertPlaylist(pl) }
        }
        if (restoredTrack != null) {
            showToast("Quitada “${removedTitle ?: "canción"}”", "Deshacer") {
                _state.update { it.copy(playlists = before) }
                persistLater()
            }
        }
    }

    /**
     * Removes a single video from the currently opened YouTube playlist (ONLY from that playlist).
     * Calls real YouTube Data API v3 DELETE when OAuth token is active; restores on Undo.
     */
    fun removeFromYouTubePlaylist(playlistId: String, videoId: String) {
        val beforeItems = _state.value.selectedYtPlaylistItems
        val beforePlaylists = _state.value.ytUserPlaylists
        val targetTrack = beforeItems.firstOrNull { it.videoId == videoId } ?: return
        val newItems = beforeItems.filterNot { it.videoId == videoId }
        _state.update { s ->
            s.copy(
                selectedYtPlaylistItems = if (s.selectedYtPlaylist?.id == playlistId) newItems else s.selectedYtPlaylistItems,
                ytUserPlaylists = s.ytUserPlaylists.map { pl ->
                    if (pl.id == playlistId) pl.copy(itemCount = (pl.itemCount - 1).coerceAtLeast(0)) else pl
                }
            )
        }
        persistLater()

        var undone = false
        showToast("Eliminada “${targetTrack.title}” de esta playlist", "Deshacer") {
            undone = true
            _state.update { s ->
                s.copy(
                    selectedYtPlaylistItems = if (s.selectedYtPlaylist?.id == playlistId) beforeItems else s.selectedYtPlaylistItems,
                    ytUserPlaylists = beforePlaylists
                )
            }
            persistLater()
        }

        val token = _state.value.ytTokens?.accessToken?.takeIf { it.isNotBlank() }
        if (token != null) {
            viewModelScope.launch {
                delay(2600L) // give Undo window before issuing destructive remote DELETE
                if (undone) return@launch
                val res = YouTubeAccountApi.removeVideoFromPlaylist(token, playlistId, videoId)
                res.onFailure {
                    // Revert cleanly only on hard permission error? Keep honest message without breaking local state.
                    showToast("Quitada en VIBEATS; no se pudo sincronizar con YouTube")
                }
            }
        }
    }

    fun createLocalPlaylistWithYouTubeTrack(title: String, description: String = "", yt: YouTubeTrack): String {
        val newId = savePlaylist(null, title.trim(), description.trim())
        addYouTubeToLocalPlaylist(newId, yt)
        showToast("Lista “${title.trim()}” creada con la canción")
        return newId
    }

    fun playYouTubeNext(yt: YouTubeTrack) {
        val cur = _state.value
        if (cur.activeYouTubeTrack == null || cur.ytQueue.isEmpty()) {
            playYouTubeQueue(listOf(yt), 0, "A continuación")
            showToast("Reproduciendo “${yt.title}”")
            return
        }
        _state.update { s ->
            val currentVid = s.activeYouTubeTrack?.videoId ?: s.ytQueue.getOrNull(s.ytQueueIndex)?.videoId
            val cleaned = s.ytQueue.filterIndexed { i, t -> t.videoId != yt.videoId || i == s.ytQueueIndex }.toMutableList()
            val curPos = cleaned.indexOfFirst { it.videoId == currentVid }.let { if (it >= 0) it else s.ytQueueIndex.coerceIn(0, cleaned.lastIndex) }
            val insertAt = (curPos + 1).coerceIn(0, cleaned.size)
            cleaned.add(insertAt, yt)
            s.copy(ytQueue = cleaned, ytQueueIndex = curPos.coerceAtLeast(0))
        }
        persistLater()
        showToast("Sonará a continuación: ${yt.title}")
    }

    fun addYouTubeToQueue(yt: YouTubeTrack) {
        val cur = _state.value
        if (cur.activeYouTubeTrack == null || cur.ytQueue.isEmpty()) {
            playYouTubeQueue(listOf(yt), 0, "Cola de reproducción")
            showToast("Reproduciendo “${yt.title}”")
            return
        }
        _state.update { s ->
            val cleaned = s.ytQueue.filterIndexed { i, t -> t.videoId != yt.videoId || i == s.ytQueueIndex }
            s.copy(ytQueue = cleaned + yt)
        }
        persistLater()
        showToast("Agregada a la cola")
    }

    fun removeFromYtQueue(queueIndex: Int) {
        val before = _state.value.ytQueue
        val beforeIdx = _state.value.ytQueueIndex
        val activeId = _state.value.activeYouTubeTrack?.videoId
        val target = before.getOrNull(queueIndex) ?: return
        if (target.videoId == activeId && queueIndex == beforeIdx) {
            showToast("No puedes quitar la canción que suena ahora")
            return
        }
        _state.update { s ->
            val updated = s.ytQueue.filterIndexed { i, _ -> i != queueIndex }
            val newIdx = if (queueIndex < s.ytQueueIndex) (s.ytQueueIndex - 1).coerceAtLeast(0) else s.ytQueueIndex
            s.copy(ytQueue = updated, ytQueueIndex = newIdx.coerceAtMost((updated.size - 1).coerceAtLeast(0)))
        }
        persistLater()
        showToast("Quitada de la cola", "Deshacer") {
            _state.update { it.copy(ytQueue = before, ytQueueIndex = beforeIdx) }
            persistLater()
        }
    }

    fun openYouTubeTrackAlbum(yt: YouTubeTrack, onPlayed: () -> Unit = {}) {
        val (artist, songTitle) = MusicMetadataApi.cleanTrackQuery(yt.title, yt.channelTitle)
        viewModelScope.launch {
            _state.update { it.copy(ytAlbumLoading = true) }
            val albums = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { MusicMetadataApi.fetchItunesAlbums(artist.ifBlank { yt.channelTitle }) }.getOrDefault(emptyList())
            }
            val matchingAlbum = albums.firstOrNull { a ->
                a.title.contains(songTitle, ignoreCase = true) || songTitle.contains(a.title, ignoreCase = true)
            } ?: albums.firstOrNull()
            if (matchingAlbum != null) {
                val tracks = YouTubeApi.searchOfficialAudio("${matchingAlbum.artistName} ${matchingAlbum.title}", maxResults = 20)
                    .getOrDefault(emptyList())
                _state.update { it.copy(ytAlbumLoading = false) }
                if (tracks.isNotEmpty()) {
                    playYouTubeQueue(tracks, 0, "Álbum · ${matchingAlbum.title}")
                    onPlayed()
                    return@launch
                }
            }
            val fallback = YouTubeApi.searchOfficialAudio("$artist $songTitle album", maxResults = 16).getOrDefault(emptyList())
            _state.update { it.copy(ytAlbumLoading = false) }
            if (fallback.isNotEmpty()) {
                playYouTubeQueue(fallback, 0, "Álbum de ${artist.ifBlank { yt.channelTitle }}")
                onPlayed()
            } else {
                showToast("No se encontraron pistas del álbum")
            }
        }
    }

    // History & search history
    fun clearHistory() {
        val before = _state.value.history
        val beforeYt = _state.value.ytHistory
        val beforePlays = _state.value.replayPlays
        _state.update { it.copy(history = emptyList(), ytHistory = emptyList(), replayPlays = emptyList()) }
        persistLater()
        if (runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)) {
            viewModelScope.launch {
                beforeYt.forEach { cloudRepo.removeSavedTrack(it.videoId, bucket = "history") }
            }
        }
        showToast("Historial borrado", "Deshacer") {
            _state.update { it.copy(history = before, ytHistory = beforeYt, replayPlays = beforePlays) }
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

    // Local audio import (Zero-permission Android Document Picker, processed off the main thread)
    fun importLocalAudio(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val imported = withContext(Dispatchers.IO) {
                val out = mutableListOf<Track>()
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
                    out.add(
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
                out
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

    fun signOut(context: Context = getApplication()) {
        profileObserverJob?.cancel()
        profileObserverJob = null
        disconnectYouTubeAccount()
        _state.update { s ->
            val remaining = s.accounts.filter { it.id != s.currentAccountId }
            val nextCurrent = remaining.firstOrNull()?.id
            s.copy(
                accounts = remaining.map { it.copy(isCurrent = it.id == nextCurrent) },
                currentAccountId = nextCurrent,
                googleAuthUid = null,
                googleAuthEmail = null,
                cloudRecoveredExistingProfile = false,
                cloudRecoverySummary = null,
                showAccountSwitcher = false
            )
        }
        persistLater()
        viewModelScope.launch {
            GoogleAuthHelper.signOut(context)
        }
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
                replayPlays = emptyList(),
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
        viewModelScope.launch {
            val stats = offlineDownloads.clearAppCache()
            _state.update {
                it.copy(
                    lyricsMap = emptyMap(),
                    youtubeResults = emptyList(),
                    homeCharts = emptyList(),
                    genreTracksMap = emptyMap(),
                    storageStats = stats
                )
            }
            loadHomeCharts(force = true)
            showToast("Caché limpiada · Almacenamiento actualizado")
        }
    }

    // Settings & Ultimate Settings System Controls (VIBEATS 13.5.0)
    fun setSetting(section: String, key: String, value: String) {
        _state.update { s ->
            var nextSettings = s.settings + (SettingsSchema.settingKey(section, key) to value)
            if (section == "calidad" && key == "ecualizador") {
                val preset = EqPresetsCatalog.resolveBandsForPreset(value, s.equalizerConfig.customPresets)
                if (preset != null) {
                    val updatedEq = s.equalizerConfig.copy(
                        enabled = true,
                        activePresetId = preset.id,
                        bandsDb = EqPresetsCatalog.clampBands(preset.bandsDb),
                        preampDb = preset.preampDb
                    )
                    nextSettings = nextSettings + (EqPresetsCatalog.SETTINGS_KEY_EQ_CONFIG to EqPresetsCatalog.encode(updatedEq))
                }
            } else if (section == "calidad" && key == "normalizar") {
                val norm = value.toBooleanStrictOrNull() ?: true
                val updatedEq = s.equalizerConfig.copy(normalizeLoudness = norm)
                nextSettings = nextSettings + (EqPresetsCatalog.SETTINGS_KEY_EQ_CONFIG to EqPresetsCatalog.encode(updatedEq))
            }
            s.copy(settings = nextSettings)
        }
        if (section == "calidad") {
            reapplyAudioEffectsNow()
        } else if (section == "idioma" && (key == "appIdioma" || key == "traduccionInteligente")) {
            val s = _state.value
            if (s.smartTranslationEnabled) {
                s.activeYouTubeTrack?.let { yt ->
                    val k = "yt:${yt.videoId}"
                    s.lyricsMap[k]?.synced?.let { lines -> translateLyricsIfNeeded(k, lines.map { it.text }, force = true) }
                }
                s.currentTrack?.let { tr ->
                    s.lyricsMap[tr.id]?.synced?.let { lines -> translateLyricsIfNeeded(tr.id, lines.map { it.text }, force = true) }
                }
            }
        } else if (section == "reproduccion" && key == "segundoPlano") {
            syncPlaybackService()
        } else if (section == "reproduccion" && key == "crossfade") {
            val sec = value.toIntOrNull() ?: 0
            if (sec <= 0) {
                unifiedCrossfadeJob?.cancel()
                fadeOutJob?.cancel()
                releaseOutgoingPlayer()
                val cur = _state.value
                if (cur.outgoingYouTubeTrack != null) {
                    YouTubeDeckController.setVolume(cur.outgoingYtDeck, 0, computeYtBoostFactor(), cur.isUltraAudioActive, cur.isExtremeModeActive, cur.extremeIntensity)
                    YouTubeDeckController.setPlaying(cur.outgoingYtDeck, false)
                    YouTubeDeckController.setVolume(cur.activeYtDeck, (cur.volume * 100f).toInt().coerceIn(0, 100), computeYtBoostFactor(), cur.isUltraAudioActive, cur.isExtremeModeActive, cur.extremeIntensity)
                    _state.update { it.copy(outgoingYouTubeTrack = null, outgoingYtVolumeFactor = 0f, ytCrossfadeFactor = 1f) }
                }
                ytCrossfadeTriggeredVideoId = null
            }
        }
        persistLater()
    }

    fun setSetting(section: String, key: String, value: Boolean) {
        setSetting(section, key, value.toString())
    }

    private fun reapplyAudioEffectsNow() {
        val s = _state.value
        val eqCfg = s.equalizerConfig
        val mpSession = runCatching { mediaPlayer?.audioSessionId ?: -1 }.getOrDefault(-1)
        val profile = if (mpSession > 0) {
            extremeAudioEngine.apply(
                sessionId = mpSession,
                eqPreset = s.getSettingString("calidad", "ecualizador"),
                boostLevelKey = s.getSettingString("calidad", "refuerzoVolumen"),
                normalize = s.getSettingBool("calidad", "normalizar"),
                ultraDsp = s.isUltraAudioActive,
                extremeEnabled = s.isExtremeModeActive,
                extremeIntensity = s.extremeIntensity,
                eqEnabled = eqCfg.enabled,
                eqBandsDb = eqCfg.bandsDb,
                preampDb = eqCfg.preampDb,
                antiClipping = eqCfg.antiClipping
            )
        } else {
            extremeAudioEngine.computeProfile(
                extremeEnabled = s.isExtremeModeActive,
                intensityRaw = s.extremeIntensity,
                normalize = s.getSettingBool("calidad", "normalizar"),
                ultraDsp = s.isUltraAudioActive,
                boostLevelKey = s.getSettingString("calidad", "refuerzoVolumen")
            )
        }
        applyMediaPlayerStereoVolume(s.volume)
        _state.update { it.copy(extremePowerDb = profile.estimatedGainDb) }
        if (s.activeYouTubeTrack != null) {
            val pct = (s.volume * s.ytCrossfadeFactor * 100f).toInt().coerceIn(0, 100)
            YouTubeDeckController.setVolume(
                s.activeYtDeck,
                pct,
                computeYtBoostFactor(),
                s.isUltraAudioActive,
                s.isExtremeModeActive,
                s.extremeIntensity
            )
            syncOnlineAudioBoost()
        }
    }

    fun updateEqualizerConfig(transform: (EqualizerStateConfig) -> EqualizerStateConfig) {
        _state.update { s ->
            val updated = transform(s.equalizerConfig)
            val safe = updated.copy(
                bandsDb = EqPresetsCatalog.clampBands(updated.bandsDb),
                preampDb = updated.preampDb.coerceIn(EqPresetsCatalog.MIN_GAIN_DB, EqPresetsCatalog.MAX_GAIN_DB),
                stereoBalance = updated.stereoBalance.coerceIn(-1f, 1f)
            )
            val nextSettings = s.settings +
                (EqPresetsCatalog.SETTINGS_KEY_EQ_CONFIG to EqPresetsCatalog.encode(safe)) +
                (SettingsSchema.settingKey("calidad", "ecualizador") to safe.activePresetId) +
                (SettingsSchema.settingKey("calidad", "normalizar") to safe.normalizeLoudness.toString())
            s.copy(settings = nextSettings)
        }
        reapplyAudioEffectsNow()
        persistLater()
    }

    fun selectEqPreset(presetId: String) {
        val current = _state.value.equalizerConfig
        val found = EqPresetsCatalog.resolveBandsForPreset(presetId, current.customPresets) ?: return
        updateEqualizerConfig { cfg ->
            cfg.copy(
                enabled = true,
                activePresetId = found.id,
                bandsDb = EqPresetsCatalog.clampBands(found.bandsDb),
                preampDb = found.preampDb
            )
        }
    }

    fun createCustomEqPreset(name: String, fromCurrent: Boolean = true): Boolean {
        val clean = name.trim().take(36)
        if (clean.isEmpty()) return false
        val id = "custom_${System.currentTimeMillis()}"
        updateEqualizerConfig { cfg ->
            val bands = if (fromCurrent) cfg.bandsDb else List(7) { 0f }
            val preamp = if (fromCurrent) cfg.preampDb else 0f
            val newPreset = EqPresetDefinition(
                id = id,
                name = clean,
                category = "Personalizado",
                isCustom = true,
                bandsDb = EqPresetsCatalog.clampBands(bands),
                preampDb = preamp
            )
            cfg.copy(
                enabled = true,
                activePresetId = id,
                bandsDb = newPreset.bandsDb,
                preampDb = newPreset.preampDb,
                customPresets = (listOf(newPreset) + cfg.customPresets).take(24)
            )
        }
        showToast("Preset \"$clean\" guardado")
        return true
    }

    fun saveCurrentToCustomPreset(presetId: String) {
        updateEqualizerConfig { cfg ->
            val updatedList = cfg.customPresets.map {
                if (it.id == presetId) it.copy(bandsDb = cfg.bandsDb, preampDb = cfg.preampDb) else it
            }
            cfg.copy(customPresets = updatedList)
        }
        showToast("Cambios guardados en el preset")
    }

    fun renameCustomEqPreset(presetId: String, newName: String) {
        val clean = newName.trim().take(36)
        if (clean.isEmpty()) return
        updateEqualizerConfig { cfg ->
            cfg.copy(
                customPresets = cfg.customPresets.map {
                    if (it.id == presetId) it.copy(name = clean) else it
                }
            )
        }
        showToast("Preset renombrado")
    }

    fun deleteCustomEqPreset(presetId: String) {
        updateEqualizerConfig { cfg ->
            val remaining = cfg.customPresets.filterNot { it.id == presetId }
            val nextId = if (cfg.activePresetId == presetId) "flat" else cfg.activePresetId
            val nextBands = if (cfg.activePresetId == presetId) List(7) { 0f } else cfg.bandsDb
            cfg.copy(
                activePresetId = nextId,
                bandsDb = nextBands,
                customPresets = remaining
            )
        }
        showToast("Preset eliminado")
    }

    fun resetEqualizer() {
        updateEqualizerConfig { cfg ->
            EqualizerStateConfig(
                enabled = true,
                activePresetId = "flat",
                bandsDb = List(7) { 0f },
                preampDb = 0f,
                stereoBalance = 0f,
                antiClipping = true,
                normalizeLoudness = true,
                customPresets = cfg.customPresets
            )
        }
        showToast("Ecualizador restablecido a Flat")
    }

    fun updateGesturesConfig(transform: (GesturesManagerConfig) -> GesturesManagerConfig) {
        _state.update { s ->
            val next = transform(s.gesturesConfig)
            val rRight = next.rules.firstOrNull { it.id == GestureDirection.SWIPE_RIGHT.id }
            val rLeft = next.rules.firstOrNull { it.id == GestureDirection.SWIPE_LEFT.id }
            val rCover = next.rules.firstOrNull { it.id == GestureDirection.COVER_HORIZONTAL.id }
            val anyHaptics = next.masterEnabled && next.rules.any { it.enabled && it.hapticFeedback }
            val nextSettings = s.settings +
                (GesturesDefaults.SETTINGS_KEY_GESTURES_CONFIG to GesturesDefaults.encode(next)) +
                (SettingsSchema.settingKey("gestos", "deslizarSiguiente") to (next.masterEnabled && (rRight?.enabled == true && rRight.action != "none")).toString()) +
                (SettingsSchema.settingKey("gestos", "deslizarEliminar") to (next.masterEnabled && (rLeft?.enabled == true && rLeft.action != "none")).toString()) +
                (SettingsSchema.settingKey("gestos", "deslizarReproductor") to (next.masterEnabled && (rCover?.enabled == true && rCover.action != "none")).toString()) +
                (SettingsSchema.settingKey("gestos", "hapticaGestos") to anyHaptics.toString())
            s.copy(settings = nextSettings)
        }
        persistLater()
    }

    fun resetGestureRule(gestureId: String) {
        updateGesturesConfig { cfg ->
            val def = GesturesDefaults.defaultRule(gestureId)
            cfg.copy(rules = cfg.rules.map { if (it.id == gestureId) def else it })
        }
        showToast("Gesto restablecido")
    }

    fun resetAllGestures() {
        updateGesturesConfig {
            GesturesManagerConfig(masterEnabled = true, rules = GesturesDefaults.defaultRules())
        }
        showToast("Todos los gestos restablecidos")
    }

    private fun ensureCurrentDeviceRegistered() {
        _state.update { s ->
            val existingId = s.settings[DevicesRegistryCodec.SETTINGS_KEY_CURRENT_DEVICE_ID]
            val currentList = DevicesRegistryCodec.decode(s.settings[DevicesRegistryCodec.SETTINGS_KEY_DEVICES_JSON])
            val prevSelf = currentList.firstOrNull { it.isCurrentDevice || it.id == existingId }
            val updatedSelf = com.example.audio.SystemDeviceHelper.buildCurrentDeviceRecord(
                existingId = existingId ?: prevSelf?.id,
                existingCustomName = prevSelf?.customName,
                existingRegisteredAt = prevSelf?.registeredAtMs
            )
            val others = currentList
                .filterNot { it.id == updatedSelf.id || it.isCurrentDevice }
                .map { it.copy(isCurrentDevice = false) }
            val combined = listOf(updatedSelf) + others
            s.copy(
                settings = s.settings +
                    (DevicesRegistryCodec.SETTINGS_KEY_CURRENT_DEVICE_ID to updatedSelf.id) +
                    (DevicesRegistryCodec.SETTINGS_KEY_DEVICES_JSON to DevicesRegistryCodec.encode(combined))
            )
        }
    }

    fun renameCurrentDevice(newName: String) {
        val clean = newName.trim().take(48)
        if (clean.isEmpty()) return
        _state.update { s ->
            val updated = s.registeredDevices.map { dev ->
                if (dev.isCurrentDevice) dev.copy(customName = clean, lastActiveAtMs = System.currentTimeMillis())
                else dev
            }
            s.copy(
                settings = s.settings + (DevicesRegistryCodec.SETTINGS_KEY_DEVICES_JSON to DevicesRegistryCodec.encode(updated))
            )
        }
        persistLater()
        showToast("Nombre del dispositivo actualizado")
    }

    fun removeRegisteredDevice(deviceId: String) {
        val target = _state.value.registeredDevices.firstOrNull { it.id == deviceId } ?: return
        if (target.isCurrentDevice) {
            showToast("No puedes revocar el dispositivo activo actual desde aquí")
            return
        }
        _state.update { s ->
            val updated = s.registeredDevices.filterNot { it.id == deviceId }
            s.copy(
                settings = s.settings + (DevicesRegistryCodec.SETTINGS_KEY_DEVICES_JSON to DevicesRegistryCodec.encode(updated))
            )
        }
        persistLater()
        showToast("Sesión de dispositivo revocada")
    }

    fun resetSingleSetting(section: String, key: String) {
        _state.update { s ->
            s.copy(settings = s.settings - SettingsSchema.settingKey(section, key))
        }
        if (section == "calidad") reapplyAudioEffectsNow()
        if (section == "reproduccion" && key == "segundoPlano") syncPlaybackService()
        persistLater()
        showToast("Ajuste restablecido a su valor predeterminado")
    }

    fun resetSettingsSection(sectionId: String) {
        val keys = SettingsSchema.allResettableKeysInSection(sectionId)
        _state.update { s ->
            s.copy(settings = s.settings - keys.toSet())
        }
        if (sectionId == "calidad") reapplyAudioEffectsNow()
        if (sectionId == "reproduccion") syncPlaybackService()
        persistLater()
        val label = SettingsSchema.getSection(sectionId)?.title ?: sectionId
        showToast("Sección \"$label\" restablecida")
    }

    fun resetSettingsBubble(bubbleId: String) {
        val bubble = SettingsArchitecture.getBubble(bubbleId) ?: return
        val keys = bubble.schemaSectionIdsForReset.flatMap { SettingsSchema.allResettableKeysInSection(it) }.toSet()
        _state.update { s ->
            s.copy(settings = s.settings - keys)
        }
        reapplyAudioEffectsNow()
        syncPlaybackService()
        persistLater()
        showToast("Categoría \"${bubble.title}\" restablecida")
    }

    // My Dashboard — User External APIs (Spotify, Apple Music, YouTube, Custom)
    private fun syncYouTubeOverrideFromDashboard(apis: List<DashboardApiConnection>) {
        val activeYtKey = apis.firstOrNull {
            it.provider == ApiProviderType.YOUTUBE && it.connected && it.apiKeyOrToken.isNotBlank()
        }?.apiKeyOrToken
        YouTubeApi.setDashboardApiKeyOverride(activeYtKey)
    }

    fun addAndConnectDashboardApi(
        provider: ApiProviderType,
        customName: String,
        apiKeyOrToken: String,
        secondarySecret: String = "",
        baseUrl: String = ""
    ) {
        val cleanKey = apiKeyOrToken.trim()
        if (cleanKey.isEmpty()) {
            showToast("Ingresa una API Key o Token para conectar")
            return
        }
        val entry = DashboardApiConnection(
            id = "api-${System.currentTimeMillis()}",
            provider = provider,
            name = customName.trim().ifBlank { provider.label },
            apiKeyOrToken = cleanKey,
            secondarySecret = secondarySecret.trim(),
            baseUrl = baseUrl.trim(),
            connected = false,
            verifying = true,
            statusDetail = "Conectando automáticamente…"
        )
        _state.update { s ->
            s.copy(dashboardApis = listOf(entry) + s.dashboardApis)
        }
        persistLater()
        viewModelScope.launch {
            val verified = DashboardApiClient.connectAndVerify(entry)
            _state.update { s ->
                val updated = s.dashboardApis.map { if (it.id == entry.id) verified else it }
                syncYouTubeOverrideFromDashboard(updated)
                s.copy(dashboardApis = updated)
            }
            persistLater()
            showToast(if (verified.connected) "${verified.name} conectada automáticamente" else verified.statusDetail)
        }
    }

    fun testDashboardApi(id: String) {
        val existing = _state.value.dashboardApis.firstOrNull { it.id == id } ?: return
        _state.update { s ->
            s.copy(
                dashboardApis = s.dashboardApis.map {
                    if (it.id == id) it.copy(verifying = true, statusDetail = "Verificando conexión…") else it
                }
            )
        }
        viewModelScope.launch {
            val verified = DashboardApiClient.connectAndVerify(existing)
            _state.update { s ->
                val updated = s.dashboardApis.map { if (it.id == id) verified else it }
                syncYouTubeOverrideFromDashboard(updated)
                s.copy(dashboardApis = updated)
            }
            persistLater()
            showToast(if (verified.connected) "${verified.name} conectada" else verified.statusDetail)
        }
    }

    fun removeDashboardApi(id: String) {
        _state.update { s ->
            val updated = s.dashboardApis.filterNot { it.id == id }
            syncYouTubeOverrideFromDashboard(updated)
            s.copy(dashboardApis = updated)
        }
        persistLater()
        showToast("API eliminada de My Dashboard")
    }

    // Internal Modules (ESSNT 4.0)
    fun toggleModule(moduleId: String, enabled: Boolean) {
        _state.update { s ->
            val next = if (enabled) s.disabledModules - moduleId else s.disabledModules + moduleId
            s.copy(disabledModules = next)
        }
        persistLater()
    }

    // ESSNT Flow Sessions
    fun saveCurrentQueueAsFlowSession(name: String, mood: String): Boolean {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return false
        val s = _state.value
        val hasYt = s.ytQueue.isNotEmpty() || s.activeYouTubeTrack != null
        val ytList = if (s.ytQueue.isNotEmpty()) s.ytQueue else listOfNotNull(s.activeYouTubeTrack)
        val localList = if (!hasYt) s.queue else emptyList()
        if (ytList.isEmpty() && localList.isEmpty()) {
            showToast("Reproduce o arma una cola primero para guardarla en Flow")
            return false
        }
        val session = FlowSession(
            id = "flow-${System.currentTimeMillis()}",
            name = cleanName.take(60),
            mood = mood.trim().ifBlank { "Libre" }.take(24),
            createdAtMs = System.currentTimeMillis(),
            localTrackIds = localList,
            ytTracks = ytList.take(50)
        )
        _state.update { it.copy(flowSessions = listOf(session) + it.flowSessions.take(49)) }
        persistLater()
        showToast("Sesión Flow guardada")
        return true
    }

    fun deleteFlowSession(sessionId: String) {
        _state.update { s -> s.copy(flowSessions = s.flowSessions.filterNot { it.id == sessionId }) }
        persistLater()
        showToast("Sesión eliminada")
    }

    fun playFlowSession(session: FlowSession) {
        if (session.ytTracks.isNotEmpty()) {
            playYouTubeQueue(session.ytTracks, 0, "Flow · ${session.name}")
        } else if (session.localTrackIds.isNotEmpty()) {
            playTracks(session.localTrackIds, 0, "Flow · ${session.name}")
        }
    }

    // ESSNT Smart Library cleanup
    fun cleanDuplicateLocalTracks() {
        val (kept, removed) = SmartLibraryAnalyzer.removeDuplicateLocalTracks(_state.value.localTracks)
        if (removed == 0) {
            showToast("No se encontraron duplicados locales")
            return
        }
        _state.update { it.copy(localTracks = kept) }
        persistLater()
        showToast("$removed pista(s) duplicada(s) eliminada(s)")
    }

    // ESSNT Safe Backup & Restore (excludes credentials/tokens)
    fun exportBackupJson(): String = EssntBackupManager.exportJson(_state.value)

    fun restoreBackupJson(rawJson: String): Result<String> {
        val parsed = EssntBackupManager.parseBackup(rawJson)
        return parsed.map { backup ->
            _state.update { s ->
                s.copy(
                    userFirstName = backup.firstName.ifBlank { s.userFirstName },
                    userLastName = backup.lastName.ifBlank { s.userLastName },
                    favoriteGenres = backup.favoriteGenres.ifEmpty { s.favoriteGenres },
                    favoriteArtists = backup.favoriteArtists.ifEmpty { s.favoriteArtists },
                    userAvatar = backup.avatar,
                    settings = s.settings + backup.settings,
                    playlists = (backup.playlists + s.playlists).distinctBy { it.id },
                    flowSessions = (backup.flowSessions + s.flowSessions).distinctBy { it.id },
                    liked = (backup.likedIds + s.liked).distinct(),
                    ytLiked = (backup.ytLiked + s.ytLiked).distinctBy { it.videoId },
                    disabledModules = backup.disabledModules.toSet()
                )
            }
            persistLater()
            val summary = "Copia restaurada (${backup.playlists.size} listas, ${backup.flowSessions.size} sesiones Flow)"
            showToast(summary)
            summary
        }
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

    fun setUpdateChannel(channel: UpdateChannel) {
        _state.update {
            it.copy(
                updateChannel = channel,
                availableUpdate = null,
                updaterError = null,
                updaterStatusMessage = "Canal ${channel.label} seleccionado"
            )
        }
        persistLater()
    }

    fun checkForUpdates(manual: Boolean = false) {
        if (_state.value.updaterChecking && !manual) return
        updateCheckJob?.cancel()
        updateCheckJob = viewModelScope.launch {
            val channel = _state.value.updateChannel
            _state.update {
                it.copy(
                    updaterChecking = true,
                    updaterError = null,
                    updaterStatusMessage = "Comprobando canal ${channel.label} en GitHub Releases…"
                )
            }
            val url = _state.value.updateManifestUrl
            val token = _state.value.githubUpdateToken
            val outcome = UpdaterApi.checkForUpdates(endpointUrl = url, githubToken = token, channel = channel)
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
                expectedSha256 = manifest.sha256,
                onProgress = { progress -> _state.update { it.copy(updateProgress = progress) } }
            )
            result.onSuccess { file ->
                val computedSha = runCatching { UpdaterApi.computeSha256(file) }.getOrNull()
                _state.update { it.copy(updateDownloading = false, lastVerifiedSha256 = computedSha) }
                when (val launch = UpdaterApi.launchApkInstaller(getApplication(), file)) {
                    InstallLaunchResult.Launched -> {
                        _state.update { it.copy(showUpdateDialog = false) }
                        showToast(
                            if (!manifest.sha256.isNullOrBlank()) "SHA-256 verificado · Abriendo instalador…"
                            else "Abriendo instalador oficial de Android…"
                        )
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
    fun openYouTubeTrackMenu(yt: YouTubeTrack?, contextPlaylistId: String? = null) =
        _state.update { it.copy(menuYouTubeTrack = yt, menuYouTubeContextPlaylistId = contextPlaylistId) }
    fun openPlaylistMenu(target: PlaylistMenuTarget?) = _state.update { it.copy(menuPlaylistTarget = target) }
    fun openPlaylistPicker(trackId: String?) = _state.update { it.copy(pickerTrackId = trackId) }

    fun refreshStorageStats() {
        viewModelScope.launch {
            val breakdown = offlineDownloads.measureStorageBreakdown(_state.value.lyricsMap.size)
            val stats = AppStorageStats(
                downloadsBytes = breakdown.downloadsBytes,
                cacheBytes = breakdown.lyricsCacheBytes + breakdown.imageCacheBytes + breakdown.tempFilesBytes,
                appDataBytes = breakdown.appDataBytes,
                totalBytes = breakdown.totalBytes
            )
            _state.update { it.copy(storageStats = stats, storageBreakdown = breakdown) }
        }
    }

    fun clearTempFilesOnly() {
        viewModelScope.launch {
            val breakdown = offlineDownloads.clearTempFilesOnly()
            val stats = AppStorageStats(
                downloadsBytes = breakdown.downloadsBytes,
                cacheBytes = breakdown.lyricsCacheBytes + breakdown.imageCacheBytes + breakdown.tempFilesBytes,
                appDataBytes = breakdown.appDataBytes,
                totalBytes = breakdown.totalBytes
            )
            _state.update { it.copy(storageStats = stats, storageBreakdown = breakdown) }
            showToast("Archivos temporales eliminados sin tocar tus listas")
        }
    }

    fun clearImageCacheOnly() {
        viewModelScope.launch {
            val breakdown = offlineDownloads.clearImageCacheOnly()
            val stats = AppStorageStats(
                downloadsBytes = breakdown.downloadsBytes,
                cacheBytes = breakdown.lyricsCacheBytes + breakdown.imageCacheBytes + breakdown.tempFilesBytes,
                appDataBytes = breakdown.appDataBytes,
                totalBytes = breakdown.totalBytes
            )
            _state.update { it.copy(storageStats = stats, storageBreakdown = breakdown) }
            showToast("Caché de portadas limpiada")
        }
    }

    fun isPlaylistDownloaded(playlistId: String): Boolean {
        val ytKey = "yt_$playlistId"
        return _state.value.downloadedPlaylists.any { it.id == playlistId || it.id == ytKey }
    }

    fun downloadPlaylistById(playlistId: String) {
        val s = _state.value
        val pl = s.playlists.firstOrNull { it.id == playlistId }
            ?: Catalog.editorial.firstOrNull { it.id == playlistId }
            ?: run {
                showToast("No se encontró la playlist")
                return
            }
        if (pl.trackIds.isEmpty() && pl.ytTracks.isEmpty()) {
            showToast("Añade canciones antes de descargar la playlist")
            return
        }
        if (playlistId in s.downloadingPlaylistIds) return
        viewModelScope.launch {
            _state.update { it.copy(downloadingPlaylistIds = it.downloadingPlaylistIds + playlistId) }
            showToast("Descargando “${pl.title}” en Descargas…")
            offlineDownloads.downloadLocalOrHybridPlaylist(pl, _state.value.localTracks)
                .onSuccess { entry ->
                    val stats = offlineDownloads.measureStorageStats()
                    _state.update { cur ->
                        val updated = listOf(entry) + cur.downloadedPlaylists.filterNot { it.id == entry.id }
                        cur.copy(
                            downloadedPlaylists = updated,
                            downloadingPlaylistIds = cur.downloadingPlaylistIds - playlistId,
                            storageStats = stats
                        )
                    }
                    persistLater()
                    showToast("“${pl.title}” descargada (${formatStorageBytes(entry.sizeBytes)})")
                }
                .onFailure {
                    _state.update { it.copy(downloadingPlaylistIds = it.downloadingPlaylistIds - playlistId) }
                    showToast("No se pudo completar la descarga de “${pl.title}”")
                }
        }
    }

    fun downloadYouTubePlaylist(playlist: YouTubePlaylist, tracks: List<YouTubeTrack>) {
        val distinct = tracks.distinctBy { it.videoId }
        if (distinct.isEmpty()) {
            showToast("Abre la playlist primero o espera a que carguen sus pistas")
            return
        }
        val key = "yt_${playlist.id}"
        if (key in _state.value.downloadingPlaylistIds) return
        viewModelScope.launch {
            _state.update { it.copy(downloadingPlaylistIds = it.downloadingPlaylistIds + key) }
            showToast("Descargando “${playlist.title}” en Descargas…")
            offlineDownloads.downloadYouTubePlaylist(playlist, distinct)
                .onSuccess { entry ->
                    val stats = offlineDownloads.measureStorageStats()
                    _state.update { cur ->
                        val updated = listOf(entry) + cur.downloadedPlaylists.filterNot { it.id == entry.id }
                        cur.copy(
                            downloadedPlaylists = updated,
                            downloadingPlaylistIds = cur.downloadingPlaylistIds - key,
                            storageStats = stats
                        )
                    }
                    persistLater()
                    showToast("“${playlist.title}” descargada (${formatStorageBytes(entry.sizeBytes)})")
                }
                .onFailure {
                    _state.update { it.copy(downloadingPlaylistIds = it.downloadingPlaylistIds - key) }
                    showToast("No se pudo descargar “${playlist.title}”")
                }
        }
    }

    fun removeDownloadedPlaylist(playlistId: String) {
        val ytKey = "yt_$playlistId"
        viewModelScope.launch {
            val stats = offlineDownloads.removeDownloadedPlaylist(playlistId)
            _state.update { cur ->
                cur.copy(
                    downloadedPlaylists = cur.downloadedPlaylists.filterNot { it.id == playlistId || it.id == ytKey },
                    storageStats = stats
                )
            }
            persistLater()
            showToast("Descarga eliminada · Espacio liberado")
        }
    }

    fun playLocalPlaylist(playlistId: String, shuffle: Boolean = false) {
        val s = _state.value
        val pl = s.playlists.firstOrNull { it.id == playlistId }
            ?: Catalog.editorial.firstOrNull { it.id == playlistId }
            ?: return
        val localIds = pl.trackIds.filter { Catalog.getTrack(it, s.localTracks) != null }
        when {
            localIds.isNotEmpty() -> {
                if (shuffle) shufflePlay(localIds, pl.title) else playTracks(localIds, 0, pl.title)
            }
            pl.ytTracks.isNotEmpty() -> {
                val list = if (shuffle) pl.ytTracks.shuffled() else pl.ytTracks
                playYouTubeQueue(list, 0, pl.title)
                if (shuffle) _state.update { it.copy(shuffle = true) }
            }
            else -> showToast("Esta playlist está vacía")
        }
    }

    fun playDownloadedPlaylist(entry: DownloadedPlaylist, shuffle: Boolean = false) {
        val s = _state.value
        val offlineTracks = entry.localTrackIds.mapNotNull { tid ->
            val copiedUri = entry.localAudioPaths[tid]
            val base = Catalog.getTrack(tid, s.localTracks)
            when {
                base != null && !copiedUri.isNullOrBlank() -> base.copy(localUri = copiedUri)
                base != null -> base
                !copiedUri.isNullOrBlank() -> Track(
                    id = tid,
                    title = entry.title,
                    artistIds = emptyList(),
                    albumId = "local",
                    duration = 180,
                    localUri = copiedUri,
                    localArtist = entry.owner,
                    localAlbum = "Descargas"
                )
                else -> null
            }
        }
        when {
            offlineTracks.isNotEmpty() -> {
                _state.update { cur ->
                    val existing = cur.localTracks.associateBy { it.id }.toMutableMap()
                    offlineTracks.forEach { t ->
                        if (t.id !in existing) existing[t.id] = t
                    }
                    cur.copy(localTracks = existing.values.toList())
                }
                val ids = offlineTracks.map { it.id }
                if (shuffle) shufflePlay(ids, "${entry.title} (Offline)")
                else playTracks(ids, 0, "${entry.title} (Offline)")
            }
            entry.ytTracks.isNotEmpty() -> {
                val list = if (shuffle) entry.ytTracks.shuffled() else entry.ytTracks
                playYouTubeQueue(list, 0, "${entry.title} (Descargas)")
                if (shuffle) _state.update { it.copy(shuffle = true) }
            }
            else -> showToast("No hay pistas disponibles en esta descarga")
        }
    }

    fun playPlaylistNext(target: PlaylistMenuTarget) {
        val s = _state.value
        when (target) {
            is PlaylistMenuTarget.Local -> {
                val pl = s.playlists.firstOrNull { it.id == target.playlistId }
                    ?: Catalog.editorial.firstOrNull { it.id == target.playlistId }
                    ?: return
                val validLocal = pl.trackIds.filter { Catalog.getTrack(it, s.localTracks) != null }
                if (validLocal.isNotEmpty()) {
                    validLocal.asReversed().forEach { playNext(it) }
                    showToast("“${pl.title}” sonará a continuación")
                } else if (pl.ytTracks.isNotEmpty()) {
                    pl.ytTracks.asReversed().forEach { playYouTubeNext(it) }
                    showToast("“${pl.title}” sonará a continuación")
                } else {
                    showToast("Esta playlist está vacía")
                }
            }
            is PlaylistMenuTarget.YouTube -> {
                if (target.tracks.isEmpty()) {
                    showToast("Abre la playlist primero para cargar sus pistas")
                    return
                }
                target.tracks.asReversed().forEach { playYouTubeNext(it) }
                showToast("“${target.playlist.title}” sonará a continuación")
            }
        }
    }

    fun addPlaylistToQueue(target: PlaylistMenuTarget) {
        val s = _state.value
        when (target) {
            is PlaylistMenuTarget.Local -> {
                val pl = s.playlists.firstOrNull { it.id == target.playlistId }
                    ?: Catalog.editorial.firstOrNull { it.id == target.playlistId }
                    ?: return
                val validLocal = pl.trackIds.filter { Catalog.getTrack(it, s.localTracks) != null }
                if (validLocal.isNotEmpty()) {
                    validLocal.forEach { addToQueue(it) }
                    showToast("“${pl.title}” añadida a la cola")
                } else if (pl.ytTracks.isNotEmpty()) {
                    pl.ytTracks.forEach { addYouTubeToQueue(it) }
                    showToast("“${pl.title}” añadida a la cola")
                } else {
                    showToast("Esta playlist está vacía")
                }
            }
            is PlaylistMenuTarget.YouTube -> {
                if (target.tracks.isEmpty()) {
                    showToast("Abre la playlist primero para cargar sus pistas")
                    return
                }
                target.tracks.forEach { addYouTubeToQueue(it) }
                showToast("“${target.playlist.title}” añadida a la cola")
            }
        }
    }

    fun savePlaylistCopyFromMenu(target: PlaylistMenuTarget) {
        val s = _state.value
        when (target) {
            is PlaylistMenuTarget.Local -> {
                val pl = s.playlists.firstOrNull { it.id == target.playlistId }
                    ?: Catalog.editorial.firstOrNull { it.id == target.playlistId }
                    ?: return
                val copyTitle = if (pl.editorial) pl.title else "${pl.title} (Copia)"
                val newId = savePlaylist(null, copyTitle, pl.description)
                pl.trackIds.forEach { addToPlaylist(newId, it) }
                pl.ytTracks.forEach { addYouTubeToLocalPlaylist(newId, it) }
                showToast("Copia guardada en tu biblioteca")
            }
            is PlaylistMenuTarget.YouTube -> {
                if (target.tracks.isEmpty()) {
                    showToast("Abre la playlist primero para importar sus pistas")
                    return
                }
                val newId = savePlaylist(null, target.playlist.title, target.playlist.description)
                target.tracks.forEach { addYouTubeToLocalPlaylist(newId, it) }
                showToast("“${target.playlist.title}” guardada en tu biblioteca")
            }
        }
    }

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
        profileObserverJob?.cancel()
        ytFadeInJob?.cancel()
        artistProfileJob?.cancel()
        flushListeningTime(activeListeningVideoId)
        PlaybackServiceBridge.onPlay = null
        PlaybackServiceBridge.onPause = null
        PlaybackServiceBridge.onTogglePlay = null
        PlaybackServiceBridge.onNext = null
        PlaybackServiceBridge.onPrevious = null
        PlaybackServiceBridge.onStop = null
        PlaybackServiceBridge.onBackgroundTick = null
        hardwareAudioMonitor.stop()
        EssntPlaybackService.stop(getApplication())
        onlineAudioBooster.disableAndRelease()
        realVisualizer.release()
        releaseMediaPlayer()
    }
}

/**
 * Only local MediaPlayer playback should acquire/react to app-level Android AudioFocus.
 * YouTube embeds run inside Chromium WebView, which manages its own AudioFocusDelegate;
 * holding competing AUDIOFOCUS_GAIN in Store causes self-induced AUDIOFOCUS_LOSS pauses.
 */
internal fun shouldStoreManageAudioFocus(hasActiveYouTubeTrack: Boolean): Boolean = !hasActiveYouTubeTrack
