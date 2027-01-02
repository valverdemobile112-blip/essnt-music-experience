package com.example.ui.navigation

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BubbleSubSection
import com.example.data.Catalog
import com.example.data.EssntStore
import com.example.data.EssntUiState
import com.example.data.PlaylistMenuTarget
import com.example.data.SettingsArchitecture
import com.example.data.SettingsDestinationKind
import com.example.data.YouTubePlaylist
import com.example.ui.components.AvatarStudioEditor
import com.example.ui.components.GlassBubbleDialog
import com.example.ui.components.GlobalSheetsHost
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.PersistentYouTubePlayerCard
import com.example.ui.components.VibeNavIcon
import com.example.ui.components.rememberRemoteBitmap
import com.example.ui.screens.AlbumScreen
import com.example.ui.screens.ArtistProfileScreen
import com.example.ui.screens.ArtistScreen
import com.example.ui.screens.BackupScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FlowSessionsScreen
import com.example.ui.screens.GenreScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryExperienceScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.LocalMusicScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ModulesScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.PlaylistEditScreen
import com.example.ui.screens.PlaylistScreen
import com.example.ui.screens.RadioScreen
import com.example.ui.screens.ReplayScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsChoiceScreen
import com.example.ui.screens.SettingsSectionScreen
import com.example.ui.screens.SmartLibraryScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.UpdaterScreen
import com.example.ui.screens.WelcomeOnboardingScreen
import com.example.ui.screens.YouTubePlaylistScreen
import com.example.ui.screens.settings.AccountProfileHubScreen
import com.example.ui.screens.settings.AppearanceStudioScreen
import com.example.ui.screens.settings.DeviceDetailScreen
import com.example.ui.screens.settings.DeviceManagementHubScreen
import com.example.ui.screens.settings.EqualizerAndAudioScreen
import com.example.ui.screens.settings.GestureManagerScreen
import com.example.ui.screens.settings.LibraryContentHubScreen
import com.example.ui.screens.settings.NotificationsAccessibilityHubScreen
import com.example.ui.screens.settings.PrivacyDataHubScreen
import com.example.ui.screens.settings.SettingsBubbleScreen
import com.example.ui.screens.settings.SettingsHomeScreen
import com.example.ui.screens.settings.StorageDiagnosticsScreen
import com.example.ui.screens.settings.SupportInfoHubScreen
import com.example.ui.theme.LocalEssntVisuals
import com.example.ui.theme.extractAmbientCoverColors
import com.example.ui.theme.parseHexColor
import com.example.vibeai.VibeAiNavigationBridge
import com.example.vibeai.ui.VibeAiHostScreen
import com.example.data.YouTubeTrack
import com.example.auriculars.MyAuricularsScreen
import com.example.vibemint.VibeMintClosingScreen
import com.example.vibemint.VibeMintStageScreen
import com.example.vibemint.VibeMintWebViewScreen
import com.example.vibemint.VibeSingScreen
import com.example.vibeflame.VibeFlameScreen
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class MainTab(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
) {
    HOME("Inicio", Icons.Outlined.Home, Icons.Rounded.Home),
    EXPLORE("Explorar", Icons.Outlined.GridView, Icons.Rounded.GridView),
    RADIO("Radio", Icons.Outlined.Radio, Icons.Rounded.Radio),
    LIBRARY("Biblioteca", Icons.Outlined.LibraryMusic, Icons.Rounded.LibraryMusic),
    SEARCH("Buscar", Icons.Outlined.Search, Icons.Rounded.Search)
}

sealed class Route {
    data object Tabs : Route()
    data object Player : Route()
    data object Replay : Route()
    data object Login : Route()
    data object History : Route()
    data object Downloads : Route()
    data object LocalMusic : Route()
    data object SettingsIndex : Route()
    data object Updater : Route()
    data object Modules : Route()
    data object Flow : Route()
    data object SmartLibrary : Route()
    data object Stats : Route()
    data object Backup : Route()
    data object MyDashboard : Route()
    data class Album(val id: String) : Route()
    data class Playlist(val id: String) : Route()
    data class Artist(val id: String) : Route()
    data class ArtistProfile(val name: String) : Route()
    data class Genre(val id: String) : Route()
    data class YouTubePlaylist(val id: String) : Route()
    data class LibraryExperience(val section: String = "todo") : Route()
    data class PlaylistEdit(val id: String? = null, val addTrackId: String? = null) : Route()
    data class SettingsBubble(val bubbleId: String) : Route()
    data class SettingsSection(val sectionId: String) : Route()
    data class SettingsChoice(val sectionId: String, val itemKey: String) : Route()
    data object SettingsEqualizer : Route()
    data object SettingsDevices : Route()
    data object MyAuriculars : Route()
    data class SettingsDeviceDetail(val deviceId: String) : Route()
    data object SettingsGestures : Route()
    data object SettingsStorageDiagnostics : Route()
    data object SettingsNotificationsAccess : Route()
    data object SettingsAppearanceStudio : Route()
    data object SettingsSupport : Route()
    data object SettingsPrivacyHub : Route()
    data object SettingsLibraryHub : Route()
    data object SettingsAccountHub : Route()
    data object VibeAi : Route()
    data object VibeMint3 : Route()
    data object VibeSing : Route()
    data object VibeMintClosing : Route()
    data object VibeFlame : Route()
}

@Composable
fun EssntApp(
    state: EssntUiState,
    store: EssntStore
) {
    val visuals = LocalEssntVisuals.current
    if (!state.onboardingCompleted) {
        WelcomeOnboardingScreen(state = state, store = store)
        return
    }

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    val backStack = remember { mutableStateListOf<Route>(Route.Tabs) }
    val vibeFlameState by store.vibeFlame.collectAsState()
    val context = LocalContext.current
    val density = LocalDensity.current
    val currentRoute = backStack.lastOrNull() ?: Route.Tabs
    var showPlayer by remember { mutableStateOf(false) }
    var playerCollapseProgress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(showPlayer) {
        if (!showPlayer) playerCollapseProgress = 0f
    }
    var showAvatarEditor by remember { mutableStateOf(false) }
    var requestedStartupPermissions by remember { mutableStateOf(false) }

    val startupPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { /* Graceful regardless of grant/deny */ }

    LaunchedEffect(state.onboardingCompleted) {
        if (state.onboardingCompleted && !requestedStartupPermissions) {
            val missing = buildList {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                        add(Manifest.permission.BLUETOOTH_CONNECT)
                    }
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
                        add(Manifest.permission.BLUETOOTH_SCAN)
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                        add(Manifest.permission.READ_MEDIA_AUDIO)
                    }
                } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                    add(Manifest.permission.READ_EXTERNAL_STORAGE)
                }
            }
            if (missing.isNotEmpty()) {
                requestedStartupPermissions = true
                startupPermissionsLauncher.launch(missing.toTypedArray())
            }
        }
    }

    val activeYt = state.activeYouTubeTrack
    var ytPlaybackError by remember(activeYt?.videoId) { mutableStateOf<String?>(null) }
    var ytReloadSignal by remember(activeYt?.videoId) { mutableIntStateOf(0) }
    var triedYtIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var consecutiveYtErrorSkips by remember { mutableIntStateOf(0) }
    var searchingAltYt by remember(activeYt?.videoId) { mutableStateOf(false) }
    var videoSlotBounds by remember { mutableStateOf<Rect?>(null) }

    val boostFactor = when (state.getSettingString("calidad", "refuerzoVolumen")) {
        "destroza_timpanos" -> 12.0f
        "rompe_oido" -> 9.0f
        "agresivo" -> 6.0f
        "alto" -> 3.0f
        "medio" -> 1.8f
        "bajo" -> 1.0f
        "aburrido" -> 0.5f
        "indigencia" -> 0.2f
        else -> 3.0f
    }
    val keepBgAlive = state.getSettingBool("reproduccion", "segundoPlano")
    val ultraAudioEnabled = state.isUltraAudioActive
    val extremeModeEnabled = state.isExtremeModeActive
    val extremeIntensity = state.extremeIntensity

    var lastNavWasBack by remember { mutableStateOf(false) }

    fun push(route: Route) {
        if (route is Route.Player) {
            showPlayer = true
        } else if (backStack.lastOrNull() != route) {
            lastNavWasBack = false
            backStack.add(route)
        }
    }

    fun pop() {
        if (showPlayer) {
            showPlayer = false
        } else if (backStack.size > 1) {
            lastNavWasBack = true
            backStack.removeAt(backStack.lastIndex)
        }
    }

    fun navigateToSubSection(sub: BubbleSubSection) {
        when (sub.kind) {
            SettingsDestinationKind.SCHEMA_SECTION -> push(Route.SettingsSection(sub.sectionId ?: "reproduccion"))
            SettingsDestinationKind.SCHEMA_CHOICE -> push(Route.SettingsChoice(sub.sectionId ?: "reproduccion", sub.itemKey ?: "velocidad"))
            SettingsDestinationKind.EQUALIZER_SCREEN -> push(Route.SettingsEqualizer)
            SettingsDestinationKind.DEVICES_HUB -> push(Route.SettingsDevices)
            SettingsDestinationKind.MY_AURICULARS -> push(Route.MyAuriculars)
            SettingsDestinationKind.GESTURES_HUB -> push(Route.SettingsGestures)
            SettingsDestinationKind.STORAGE_DIAGNOSTICS -> push(Route.SettingsStorageDiagnostics)
            SettingsDestinationKind.NOTIFICATIONS_ACCESS -> push(Route.SettingsNotificationsAccess)
            SettingsDestinationKind.APPEARANCE_STUDIO -> push(Route.SettingsAppearanceStudio)
            SettingsDestinationKind.SUPPORT_HUB -> push(Route.SettingsSupport)
            SettingsDestinationKind.PRIVACY_DATA_HUB -> push(Route.SettingsPrivacyHub)
            SettingsDestinationKind.LIBRARY_CONTENT_HUB -> push(Route.SettingsLibraryHub)
            SettingsDestinationKind.ACCOUNT_PROFILE_HUB -> push(Route.SettingsAccountHub)
            SettingsDestinationKind.MODULES -> push(Route.Modules)
            SettingsDestinationKind.BACKUP -> push(Route.Backup)
            SettingsDestinationKind.UPDATER -> push(Route.Updater)
            SettingsDestinationKind.DASHBOARD -> push(Route.MyDashboard)
            SettingsDestinationKind.FLOW -> push(Route.Flow)
            SettingsDestinationKind.STATS -> push(Route.Stats)
            SettingsDestinationKind.SMART_LIBRARY -> push(Route.SmartLibrary)
            SettingsDestinationKind.LOCAL_MUSIC -> push(Route.LocalMusic)
            SettingsDestinationKind.DOWNLOADS -> push(Route.Downloads)
            SettingsDestinationKind.HISTORY -> push(Route.History)
            SettingsDestinationKind.LOGIN -> push(Route.Login)
        }
    }

    val isSettingsOrAdminRoute = currentRoute is Route.SettingsIndex ||
        currentRoute is Route.SettingsBubble ||
        currentRoute is Route.SettingsSection ||
        currentRoute is Route.SettingsChoice ||
        currentRoute is Route.SettingsEqualizer ||
        currentRoute is Route.SettingsDevices ||
        currentRoute is Route.MyAuriculars ||
        currentRoute is Route.SettingsDeviceDetail ||
        currentRoute is Route.SettingsGestures ||
        currentRoute is Route.SettingsStorageDiagnostics ||
        currentRoute is Route.SettingsNotificationsAccess ||
        currentRoute is Route.SettingsAppearanceStudio ||
        currentRoute is Route.SettingsSupport ||
        currentRoute is Route.SettingsPrivacyHub ||
        currentRoute is Route.SettingsLibraryHub ||
        currentRoute is Route.SettingsAccountHub ||
        currentRoute is Route.Updater ||
        currentRoute is Route.Modules ||
        currentRoute is Route.Backup ||
        currentRoute is Route.MyDashboard ||
        currentRoute is Route.VibeAi

    val showBottomBar = currentRoute is Route.Tabs
    val canShowMiniPlayer = (state.currentTrack != null || state.activeYouTubeTrack != null) &&
        currentRoute !is Route.Replay &&
        currentRoute !is Route.VibeMint3 &&
        currentRoute !is Route.VibeFlame &&
        currentRoute !is Route.Login &&
        currentRoute !is Route.PlaylistEdit &&
        !isSettingsOrAdminRoute
    val showMiniPlayer = canShowMiniPlayer && (!showPlayer || playerCollapseProgress > 0.18f)

    var navCollapsed by remember { mutableStateOf(false) }
    LaunchedEffect(currentRoute, currentTab) {
        navCollapsed = false
        if (currentRoute is Route.Downloads ||
            currentRoute is Route.SettingsIndex ||
            currentRoute is Route.SettingsStorageDiagnostics ||
            (currentRoute is Route.SettingsBubble && currentRoute.bubbleId == SettingsArchitecture.BUBBLE_SYSTEM_STORAGE) ||
            (currentRoute is Route.SettingsSection && currentRoute.sectionId == "almacenamiento")
        ) {
            store.refreshStorageStats()
        }
    }

    val chromeScrollConnection = remember(showBottomBar, showPlayer) {
        object : NestedScrollConnection {
            private var accum = 0f
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!showBottomBar || showPlayer) return Offset.Zero
                val dy = available.y
                if ((dy < 0f && accum > 0f) || (dy > 0f && accum < 0f)) accum = 0f
                accum += dy
                if (accum < -28f && !navCollapsed) {
                    navCollapsed = true
                    accum = 0f
                } else if (accum > 24f && navCollapsed) {
                    navCollapsed = false
                    accum = 0f
                }
                return Offset.Zero
            }
        }
    }

    // Generous content clearance so scrolling items never hide under floating bars
    val listBottomPadding = when {
        showBottomBar && navCollapsed -> 96.dp
        showBottomBar && canShowMiniPlayer -> 182.dp
        showBottomBar -> 112.dp
        canShowMiniPlayer -> 108.dp
        else -> 36.dp
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(visuals.background)
    ) {
        val isLandscape = maxWidth > maxHeight && maxWidth >= 560.dp
        val useSideRail = isLandscape && showBottomBar
        var miniPlayerBounds by remember(isLandscape, showBottomBar, navCollapsed) { mutableStateOf<Rect?>(null) }
        val effectiveBottomPadding = if (useSideRail) {
            if (canShowMiniPlayer) 96.dp else 28.dp
        } else {
            listBottomPadding
        }
        // Dual persistent root-level YouTube decks (Deck 0 & Deck 1):
        // Keep hidden decks physically offscreen (-8000, -8000) with NO alpha SaveLayer so
        // Chromium's hardware surface never punches through or flashes black over the UI when
        // pressing Play. Stagger mounting the idle pre-cue deck to avoid a dual GPU surface stall.
        val outgoingYt = state.outgoingYouTubeTrack
        val preCuedYt = state.preCuedYouTubeTrack
        val hasYtSession = activeYt != null || outgoingYt != null || preCuedYt != null
        var warmIdleDeck by remember { mutableStateOf(false) }
        LaunchedEffect(hasYtSession) {
            if (!hasYtSession) {
                warmIdleDeck = false
            } else if (!warmIdleDeck) {
                kotlinx.coroutines.delay(1600L)
                warmIdleDeck = true
            }
        }
        listOf(0, 1).forEach { deck ->
            key(deck) {
                val isActiveDeck = activeYt != null && state.activeYtDeck == deck
                val isOutgoing = outgoingYt != null && state.outgoingYtDeck == deck && !isActiveDeck
                val isIdleCue = !isActiveDeck && !isOutgoing && hasYtSession && warmIdleDeck
                val deckTrack = when {
                    isActiveDeck -> activeYt
                    isOutgoing -> outgoingYt
                    isIdleCue -> preCuedYt?.takeIf { it.videoId != activeYt?.videoId }
                    else -> null
                }
                if (deckTrack != null) {
                    val showOverlayVideo = isActiveDeck && showPlayer && videoSlotBounds != null
                    val bounds = videoSlotBounds
                    val hostModifier = if (showOverlayVideo && bounds != null) {
                        val widthDp = with(density) { bounds.width.toDp() }
                        val heightDp = with(density) { bounds.height.toDp() }
                        Modifier
                            .zIndex(5f)
                            .offset { IntOffset(bounds.left.toInt(), bounds.top.toInt()) }
                            .size(widthDp, heightDp)
                    } else {
                        Modifier
                            .zIndex(-10f)
                            .align(Alignment.TopStart)
                            .size(240.dp, 160.dp)
                    }
                    val deckVolume = when {
                        isActiveDeck -> (state.volume * state.ytCrossfadeFactor).coerceIn(0f, 1f)
                        isOutgoing -> (state.volume * state.outgoingYtVolumeFactor).coerceIn(0f, 1f)
                        else -> 0f
                    }
                    PersistentYouTubePlayerCard(
                        deckIndex = deck,
                        video = deckTrack,
                        playing = if (isIdleCue) false else state.playing,
                        volume = deckVolume,
                        volumeBoostFactor = boostFactor,
                        playbackSpeed = state.playbackSpeed,
                        keepAliveInBackground = keepBgAlive,
                        ultraAudioMode = ultraAudioEnabled,
                        extremeMode = extremeModeEnabled,
                        extremeIntensity = extremeIntensity,
                        isOutgoingDeck = isOutgoing,
                        isIdleCueDeck = isIdleCue,
                        seekSerial = if (isActiveDeck) state.ytSeekSerial else 0L,
                        seekTargetSec = if (isActiveDeck) state.ytSeekTargetSec else 0,
                        externalReloadSignal = if (isActiveDeck) ytReloadSignal else 0,
                        interactive = showOverlayVideo,
                        onPlayingSynced = { syncedPlaying ->
                            if (isActiveDeck && deckTrack.videoId == activeYt?.videoId) {
                                if (syncedPlaying) {
                                    consecutiveYtErrorSkips = 0
                                }
                                store.syncYouTubePlaying(syncedPlaying)
                            }
                        },
                        onPlayingSyncedFromPlayer = { if (isActiveDeck && deckTrack.videoId == activeYt?.videoId) store.syncYouTubePlaying(it, fromPlayerControl = true) },
                        onProgress = { cur, dur -> if (isActiveDeck && deckTrack.videoId == activeYt?.videoId) store.updateYouTubeProgress(cur, dur) },
                        onProgressFloat = { cur, dur -> if (isActiveDeck && deckTrack.videoId == activeYt?.videoId) store.updateYouTubeProgressFloat(cur, dur) },
                        onProgressFloatForVideo = { vid, cur, dur -> if (isActiveDeck) store.updateYouTubeProgressForVideo(vid, cur, dur) },
                        onPlaybackError = { errMsg ->
                            if (isActiveDeck && deckTrack.videoId == activeYt?.videoId) {
                                val alreadyTried = deckTrack.videoId in triedYtIds
                                if (errMsg == null) {
                                    ytPlaybackError = null
                                } else if (consecutiveYtErrorSkips >= 1 || alreadyTried) {
                                    // Circuit breaker: stop cascading skips when YouTube blocks embeds
                                    // across the emulator, network, or alternate version.
                                    if (!searchingAltYt) {
                                        ytPlaybackError = errMsg
                                        store.syncYouTubePlaying(false, fromPlayerControl = true)
                                    }
                                } else if (!searchingAltYt) {
                                    triedYtIds = (triedYtIds + deckTrack.videoId).toList().takeLast(40).toSet()
                                    searchingAltYt = true
                                    store.switchToAlternateYouTubeVersion(deckTrack, triedYtIds) { found ->
                                        searchingAltYt = false
                                        val live = store.state.value
                                        if (found) {
                                            live.activeYouTubeTrack?.videoId?.let { altId ->
                                                triedYtIds = (triedYtIds + altId).toList().takeLast(40).toSet()
                                            }
                                            ytPlaybackError = null
                                        } else if (
                                            consecutiveYtErrorSkips < 1 &&
                                            live.playing &&
                                            live.activeYouTubeTrack?.videoId == deckTrack.videoId &&
                                            live.ytQueue.size > 1
                                        ) {
                                            consecutiveYtErrorSkips += 1
                                            ytPlaybackError = null
                                            store.next(auto = true, fromVideoId = deckTrack.videoId)
                                        } else {
                                            ytPlaybackError = errMsg
                                            store.syncYouTubePlaying(false, fromPlayerControl = true)
                                        }
                                    }
                                }
                            }
                        },
                        searchingAlt = searchingAltYt,
                        onFindAlternate = {
                            if (isActiveDeck && !searchingAltYt) {
                                consecutiveYtErrorSkips = 0
                                searchingAltYt = true
                                val excluded = (triedYtIds + deckTrack.videoId).toList().takeLast(40).toSet()
                                store.switchToAlternateYouTubeVersion(deckTrack, excluded) { found ->
                                    searchingAltYt = false
                                    if (found) ytPlaybackError = null
                                }
                            }
                        },
                        onEnded = { if (isActiveDeck && deckTrack.videoId == activeYt?.videoId) store.onYouTubeTrackEnded(deckTrack.videoId) },
                        onEndedForVideo = { vid -> if (isActiveDeck) store.onYouTubeTrackEnded(vid) },
                        onOpenExternal = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(deckTrack.url)))
                            }
                        },
                        cornerRadius = 22.dp,
                        modifier = hostModifier
                    )
                }
            }
        }

        // Active Screen Content with fluid directional transitions across screens and menus
        AnimatedContent(
            targetState = currentRoute,
            transitionSpec = {
                if (visuals.reduceMotion) {
                    fadeIn(tween(150)) togetherWith fadeOut(tween(120))
                } else {
                    val isBackward = lastNavWasBack || targetState is Route.Tabs
                    if (isBackward) {
                        (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 6 } +
                            fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            scaleIn(initialScale = 0.985f, animationSpec = tween(240))) togetherWith
                            (slideOutHorizontally(tween(230, easing = FastOutSlowInEasing)) { it / 4 } +
                                fadeOut(tween(170)))
                    } else {
                        (slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { it / 4 } +
                            fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                            scaleIn(initialScale = 0.97f, animationSpec = tween(260))) togetherWith
                            (slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 8 } +
                                fadeOut(tween(170)) +
                                scaleOut(targetScale = 0.985f, animationSpec = tween(220)))
                    }
                }
            },
            label = "routeTransition",
            modifier = Modifier
                .zIndex(0f)
                .fillMaxSize()
                .background(visuals.background)
                .padding(start = if (useSideRail) 88.dp else 0.dp)
                .nestedScroll(chromeScrollConnection)
        ) { r ->
            when (r) {
                is Route.Tabs -> {
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = {
                            if (visuals.reduceMotion) {
                                fadeIn(tween(140)) togetherWith fadeOut(tween(110))
                            } else {
                                val fromIdx = MainTab.entries.indexOf(initialState)
                                val toIdx = MainTab.entries.indexOf(targetState)
                                val forward = toIdx >= fromIdx
                                val inOffset = if (forward) { w: Int -> (w * 0.10f).toInt() } else { w: Int -> -(w * 0.10f).toInt() }
                                val outOffset = if (forward) { w: Int -> -(w * 0.08f).toInt() } else { w: Int -> (w * 0.08f).toInt() }
                                (slideInHorizontally(tween(240, easing = FastOutSlowInEasing), inOffset) +
                                    fadeIn(tween(210, easing = FastOutSlowInEasing)) +
                                    scaleIn(initialScale = 0.985f, animationSpec = tween(220))) togetherWith
                                    (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing), outOffset) +
                                        fadeOut(tween(150)))
                            }
                        },
                        label = "tabTransition"
                    ) { tab ->
                        when (tab) {
                            MainTab.HOME -> HomeScreen(
                                state = state,
                                bottomPadding = effectiveBottomPadding,
                                onOpenHistory = { push(Route.History) },
                                onOpenReplay = { push(Route.Replay) },
                                onOpenProfile = { store.setProfileSheetVisible(true) },
                                onOpenExplore = { currentTab = MainTab.EXPLORE },
                                onOpenPlayer = { push(Route.Player) },
                                onPlayTracks = { ids, i, src -> store.playTracks(ids, i, src) },
                                onPlayYouTubeQueue = { list, i, src ->
                                    store.playYouTubeQueue(list, i, src)
                                },
                                onOpenYouTubePlaylist = { pl ->
                                    store.openYouTubePlaylist(pl)
                                    push(Route.YouTubePlaylist(pl.id))
                                },
                                onConnectYouTube = { store.setYouTubeAuthBubbleVisible(true) },
                                onRetryHomeCharts = { store.loadHomeCharts(force = true) },
                                onOpenTrackMenu = { store.openTrackMenu(it) },
                                onFetchLyricsForYouTube = { title, artist -> store.fetchAndShowLiveLyrics(title, artist) },
                                onOpenYouTubeTrackMenu = { yt -> store.openYouTubeTrackMenu(yt) },
                                onOpenYouTubePlaylistPicker = { yt -> store.openYouTubePlaylistPicker(yt) },
                                onPlayYouTubeNext = { yt -> store.playYouTubeNext(yt) },
                                onPlayNextLocal = { tid -> store.playNext(tid) },
                                onOpenTrackPicker = { tid -> store.openPlaylistPicker(tid) },
                                onOpenArtistProfile = { name ->
                                    store.loadArtistProfile(name)
                                    push(Route.ArtistProfile(name))
                                },
                                onOpenGenre = { push(Route.Genre(it)) }
                            )
                            MainTab.EXPLORE -> ExploreScreen(
                                state = state,
                                bottomPadding = effectiveBottomPadding,
                                onOpenGenre = { push(Route.Genre(it)) },
                                onOpenSearch = { currentTab = MainTab.SEARCH },
                                onOpenVibeSing = { push(Route.VibeSing) },
                                onOpenVibeMintClosing = { push(Route.VibeMintClosing) },
                                onPlayYouTubeQueue = { list, i, src ->
                                    store.playYouTubeQueue(list, i, src)
                                },
                                onFetchLyricsForYouTube = { title, artist -> store.fetchAndShowLiveLyrics(title, artist) },
                                onOpenYouTubeTrackMenu = { yt -> store.openYouTubeTrackMenu(yt) },
                                onOpenYouTubePlaylistPicker = { yt -> store.openYouTubePlaylistPicker(yt) },
                                onPlayYouTubeNext = { yt -> store.playYouTubeNext(yt) },
                                onRetryHomeCharts = { store.loadHomeCharts(force = true) }
                            )
                            MainTab.RADIO -> RadioScreen(
                                state = state,
                                bottomPadding = effectiveBottomPadding,
                                onPlayYouTubeQueue = { list, i, src ->
                                    store.playYouTubeQueue(list, i, src)
                                },
                                onOpenGenre = { push(Route.Genre(it)) },
                                onOpenYouTubePlaylist = { pl ->
                                    store.openYouTubePlaylist(pl)
                                    push(Route.YouTubePlaylist(pl.id))
                                },
                                onRetryHomeCharts = { store.loadHomeCharts(force = true) }
                            )
                            MainTab.LIBRARY -> LibraryScreen(
                                state = state,
                                bottomPadding = effectiveBottomPadding,
                                onOpenHistory = { push(Route.History) },
                                onOpenProfile = { store.setProfileSheetVisible(true) },
                                onOpenReplay = { push(Route.Replay) },
                                onOpenPlaylist = { push(Route.Playlist(it)) },
                                onOpenLocalPlaylistMenu = { pid -> store.openPlaylistMenu(PlaylistMenuTarget.Local(pid)) },
                                onOpenYouTubePlaylistMenu = { pl, tracks -> store.openPlaylistMenu(PlaylistMenuTarget.YouTube(pl, tracks)) },
                                onOpenYouTubePlaylist = { pl ->
                                    store.openYouTubePlaylist(pl)
                                    push(Route.YouTubePlaylist(pl.id))
                                },
                                onConnectYouTube = { store.setYouTubeAuthBubbleVisible(true) },
                                onReconnectYouTube = { store.setYouTubeAuthBubbleVisible(true) },
                                onSyncYouTube = { store.syncYouTubeAccount(showFeedback = true) },
                                onDisconnectYouTube = { store.disconnectYouTubeAccount() },
                                onPlayYouTubeQueue = { list, i, src ->
                                    store.playYouTubeQueue(list, i, src)
                                },
                                onFetchLyricsForYouTube = { title, artist -> store.fetchAndShowLiveLyrics(title, artist) },
                                onOpenYouTubeTrackMenu = { yt -> store.openYouTubeTrackMenu(yt) },
                                onOpenYouTubePlaylistPicker = { yt -> store.openYouTubePlaylistPicker(yt) },
                                onPlayYouTubeNext = { yt -> store.playYouTubeNext(yt) },
                                onOpenDownloads = { push(Route.Downloads) },
                                onOpenLocalMusic = { push(Route.LocalMusic) },
                                onCreatePlaylist = { push(Route.PlaylistEdit()) },
                                onOpenFlow = { push(Route.Flow) },
                                onOpenSmartLibrary = { push(Route.SmartLibrary) },
                                onOpenStats = { push(Route.Stats) },
                                onOpenDashboard = { push(Route.MyDashboard) },
                                onOpenExperience = { push(Route.LibraryExperience(it)) },
                                onImportPlaylistUrl = { store.importPlaylistFromUrl(it) },
                                onCreateColabPlaylist = { store.createColabPlaylist(it) },
                                vibeFlameState = vibeFlameState,
                                onOpenVibeFlame = {
                                    store.vibeFlameManager.refreshToday()
                                    push(Route.VibeFlame)
                                }
                            )
                            MainTab.SEARCH -> SearchScreen(
                                state = state,
                                bottomPadding = effectiveBottomPadding,
                                onQueryChange = { store.updateSearchQuery(it) },
                                onClearResults = { store.clearYouTubeResults() },
                                onAddHistory = { store.addSearchHistory(it) },
                                onRemoveHistory = { store.removeSearchHistory(it) },
                                onClearHistory = { store.clearSearchHistory() },
                                onOpenPlaylist = { push(Route.Playlist(it)) },
                                onOpenLocalPlaylistMenu = { pid -> store.openPlaylistMenu(PlaylistMenuTarget.Local(pid)) },
                                onOpenGenre = { push(Route.Genre(it)) },
                                onPlayTracks = { ids, i, src -> store.playTracks(ids, i, src) },
                                onOpenTrackMenu = { store.openTrackMenu(it) },
                                onSearchYouTube = { store.searchYouTube(it) },
                                onPlayYouTubeQueue = { list, i, src ->
                                    store.playYouTubeQueue(list, i, src)
                                },
                                onOpenYouTubeTrackMenu = { yt -> store.openYouTubeTrackMenu(yt) },
                                onOpenYouTubePlaylistPicker = { yt -> store.openYouTubePlaylistPicker(yt) },
                                onPlayYouTubeNext = { yt -> store.playYouTubeNext(yt) },
                                onPlayNextLocal = { tid -> store.playNext(tid) },
                                onOpenTrackPicker = { tid -> store.openPlaylistPicker(tid) },
                                onFetchLyricsByQuery = { store.fetchAndShowLiveLyricsByQuery(it) },
                                onFetchLyricsForYouTube = { title, artist -> store.fetchAndShowLiveLyrics(title, artist) },
                                onToggleYtLike = { store.toggleYtLike(it) },
                                onToggleLocalLike = { store.toggleLike(it) },
                                onOpenArtistProfile = { name ->
                                    store.loadArtistProfile(name)
                                    push(Route.ArtistProfile(name))
                                },
                                onOpenArtist = { push(Route.Artist(it)) }
                            )
                        }
                    }
                }
            is Route.Player -> Unit
            is Route.Replay -> ReplayScreen(
                state = state,
                onClose = { pop() },
                onPlayYouTube = { list, i ->
                    store.playYouTubeQueue(list, i, "VibeMint ${com.example.data.VibeMintCalendar.currentState().year}")
                },
                onOpenArtistProfile = { name ->
                    store.loadArtistProfile(name)
                    push(Route.ArtistProfile(name))
                },
                onOpenVibeMint3 = { push(Route.VibeMint3) }
            )
            is Route.VibeMint3 -> VibeMintWebViewScreen(
                state = state,
                onClose = { pop() }
            )
            is Route.VibeSing -> VibeSingScreen(
                state = state,
                onClose = { pop() },
                onPlayYouTubeQueue = { list: List<YouTubeTrack>, i: Int, src: String -> store.playYouTubeQueue(list, i, src) },
                onTogglePlay = { store.togglePlay() },
                onNext = { store.next() }
            )
            is Route.VibeMintClosing -> VibeMintClosingScreen(
                state = state,
                onClose = { pop() }
            )
            is Route.Login -> LoginScreen(
                state = state,
                onClose = { pop() },
                onGoogleSignIn = { user ->
                    store.recoverOrInitializeFromGoogle(
                        firebaseUser = user,
                        draftFirstName = state.userFirstName,
                        draftLastName = state.userLastName,
                        draftGenres = state.favoriteGenres,
                        draftArtists = state.favoriteArtists,
                        draftAvatar = state.userAvatar
                    )
                }
            )
            is Route.Album -> AlbumScreen(
                albumId = r.id,
                state = state,
                bottomPadding = listBottomPadding,
                onBack = { pop() },
                onOpenArtist = { push(Route.Artist(it)) },
                onToggleSave = {
                    val wasSaved = it in state.savedAlbums
                    store.toggleAlbum(it)
                    store.showToast(if (wasSaved) "Álbum quitado de tu biblioteca" else "Álbum guardado")
                },
                onPlayTracks = { ids, i, src -> store.playTracks(ids, i, src) },
                onShufflePlay = { ids, src -> store.shufflePlay(ids, src) },
                onOpenTrackMenu = { store.openTrackMenu(it) },
                onPlayNextLocal = { tid -> store.playNext(tid) },
                onOpenTrackPicker = { tid -> store.openPlaylistPicker(tid) },
                onOpenPlayer = { showPlayer = true }
            )
            is Route.Playlist -> PlaylistScreen(
                playlistId = r.id,
                state = state,
                bottomPadding = listBottomPadding,
                onBack = { pop() },
                onEditPlaylist = { push(Route.PlaylistEdit(id = it)) },
                onSaveEditorialCopy = { title, desc, trackIds ->
                    val newId = store.savePlaylist(null, title, desc)
                    trackIds.forEach { store.addToPlaylist(newId, it) }
                    store.showToast("Copia guardada en tu biblioteca")
                },
                onExplore = {
                    backStack.clear()
                    backStack.add(Route.Tabs)
                    currentTab = MainTab.SEARCH
                },
                onPlayTracks = { ids, i, src -> store.playTracks(ids, i, src) },
                onShufflePlay = { ids, src -> store.shufflePlay(ids, src) },
                onOpenTrackMenu = { store.openTrackMenu(it) },
                onPlayYouTubeQueue = { list, i, src ->
                    store.playYouTubeQueue(list, i, src)
                },
                onFetchLyricsForYouTube = { title, artist -> store.fetchAndShowLiveLyrics(title, artist) },
                onOpenYouTubeTrackMenu = { yt, ctxPid -> store.openYouTubeTrackMenu(yt, ctxPid) },
                onPlayNextLocal = { tid -> store.playNext(tid) },
                onPlayYouTubeNext = { yt -> store.playYouTubeNext(yt) },
                onOpenTrackPicker = { tid -> store.openPlaylistPicker(tid) },
                onRemoveLocalFromPlaylist = { pid, tid -> store.removeFromPlaylist(pid, tid) },
                onRemoveYouTubeFromPlaylist = { pid, vid -> store.removeYouTubeFromLocalPlaylist(pid, vid) },
                onRemoveBatchFromPlaylist = { pid, localIds, ytIds -> store.removeBatchFromPlaylist(pid, localIds, ytIds) },
                onAddYouTubeToPlaylist = { pid, yt ->
                    when {
                        pid == "liked" -> {
                            val alreadyLiked = state.ytLiked.any { it.videoId == yt.videoId }
                            if (alreadyLiked) {
                                store.showToast("Ya está en Canciones favoritas")
                            } else {
                                store.toggleYtLike(yt)
                                store.showToast("Añadida a Canciones favoritas")
                            }
                        }
                        state.playlists.any { it.id == pid } -> {
                            if (store.addYouTubeToLocalPlaylist(pid, yt)) {
                                store.showToast("Añadida a la playlist")
                            } else {
                                store.showToast("Ya está en esta playlist")
                            }
                        }
                        else -> store.openYouTubePlaylistPicker(yt)
                    }
                },
                onAddLocalToPlaylist = { pid, tid ->
                    when {
                        pid == "liked" -> {
                            if (tid in state.liked) {
                                store.showToast("Ya está en Canciones favoritas")
                            } else {
                                store.toggleLike(tid)
                                store.showToast("Añadida a Canciones favoritas")
                            }
                        }
                        state.playlists.any { it.id == pid } -> {
                            if (store.addToPlaylist(pid, tid)) {
                                store.showToast("Añadida a la playlist")
                            } else {
                                store.showToast("Ya está en esta playlist")
                            }
                        }
                        else -> store.openPlaylistPicker(tid)
                    }
                },
                onOpenPlaylistMenu = { pid -> store.openPlaylistMenu(PlaylistMenuTarget.Local(pid)) },
                onOpenPlayer = { showPlayer = true }
            )
            is Route.Artist -> ArtistScreen(
                artistId = r.id,
                state = state,
                bottomPadding = listBottomPadding,
                onBack = { pop() },
                onToggleFollow = { store.toggleFollow(it) },
                onOpenAlbum = { push(Route.Album(it)) },
                onPlayTracks = { ids, i, src -> store.playTracks(ids, i, src) },
                onOpenTrackMenu = { store.openTrackMenu(it) }
            )
            is Route.ArtistProfile -> ArtistProfileScreen(
                artistName = r.name,
                state = state,
                bottomPadding = listBottomPadding,
                onBack = { pop() },
                onLoadProfile = { name, force -> store.loadArtistProfile(name, force) },
                onToggleFollow = { store.toggleFollowArtistName(it) },
                onPlayYouTubeQueue = { list, i, src ->
                    store.playYouTubeQueue(list, i, src)
                },
                onPlayAlbum = { album ->
                    store.playArtistAlbum(album) {}
                },
                onFetchLyricsForYouTube = { title, artist -> store.fetchAndShowLiveLyrics(title, artist) },
                onOpenYouTubeTrackMenu = { yt -> store.openYouTubeTrackMenu(yt) },
                onOpenYouTubePlaylistPicker = { yt -> store.openYouTubePlaylistPicker(yt) },
                onPlayYouTubeNext = { yt -> store.playYouTubeNext(yt) }
            )
            is Route.Genre -> GenreScreen(
                genreId = r.id,
                state = state,
                bottomPadding = listBottomPadding,
                onBack = { pop() },
                onLoadGenre = { id, name -> store.loadGenreTracks(id, name) },
                onPlayYouTubeQueue = { list, i, src ->
                    store.playYouTubeQueue(list, i, src)
                },
                onFetchLyricsForYouTube = { title, artist -> store.fetchAndShowLiveLyrics(title, artist) },
                onOpenYouTubeTrackMenu = { yt -> store.openYouTubeTrackMenu(yt) },
                onPlayYouTubeNext = { yt -> store.playYouTubeNext(yt) },
                onOpenYouTubePlaylistPicker = { yt -> store.openYouTubePlaylistPicker(yt) }
            )
            is Route.YouTubePlaylist -> YouTubePlaylistScreen(
                state = state,
                bottomPadding = listBottomPadding,
                onBack = {
                    store.clearSelectedYouTubePlaylist()
                    pop()
                },
                onPlayYouTubeQueue = { list, i, src ->
                    store.playYouTubeQueue(list, i, src)
                },
                onFetchLyricsForYouTube = { title, artist -> store.fetchAndShowLiveLyrics(title, artist) },
                onOpenYouTubeTrackMenu = { yt -> store.openYouTubeTrackMenu(yt) },
                onOpenYouTubeTrackMenuWithPlaylist = { yt, ctxPid -> store.openYouTubeTrackMenu(yt, ctxPid) },
                onRemoveTrack = { vid ->
                    state.selectedYtPlaylist?.let { pl ->
                        store.removeFromYouTubePlaylist(pl.id, vid)
                    }
                },
                onPlayYouTubeNext = { yt -> store.playYouTubeNext(yt) },
                onOpenYouTubePlaylistPicker = { yt -> store.openYouTubePlaylistPicker(yt) },
                onAddSuggestionToPlaylist = { pl, yt ->
                    if (state.ytTokens?.accessToken?.isNotBlank() == true) {
                        store.addVideoToYouTubePlaylist(pl, yt)
                    } else {
                        store.openYouTubePlaylistPicker(yt)
                    }
                },
                onOpenYouTubePlaylistMenu = { pl, tracks -> store.openPlaylistMenu(PlaylistMenuTarget.YouTube(pl, tracks)) },
                onOpenPlayer = { showPlayer = true }
            )
            is Route.LibraryExperience -> LibraryExperienceScreen(
                state = state,
                initialSection = r.section,
                bottomPadding = effectiveBottomPadding,
                onBack = { pop() },
                onPlayYouTubeQueue = { list, i, src ->
                    store.playYouTubeQueue(list, i, src)
                },
                onOpenArtistProfile = { name ->
                    store.loadArtistProfile(name)
                    push(Route.ArtistProfile(name))
                },
                onOpenPlaylist = { push(Route.Playlist(it)) }
            )
            is Route.VibeFlame -> VibeFlameScreen(
                flameState = vibeFlameState,
                bottomPadding = effectiveBottomPadding,
                onBack = { pop() },
                onRecoverStreak = {
                    val ok = store.vibeFlameManager.recoverStreak()
                    store.showToast(if (ok) "¡Racha recuperada!" else "No hay recuperaciones disponibles")
                },
                onAcknowledgeEvolution = { store.vibeFlameManager.acknowledgeEvolution() }
            )
            is Route.PlaylistEdit -> PlaylistEditScreen(
                playlistId = r.id,
                addTrackId = r.addTrackId,
                state = state,
                onClose = { pop() },
                onSave = { id, title, desc, addTid ->
                    val saved = store.savePlaylist(id, title, desc)
                    if (addTid != null) store.addToPlaylist(saved, addTid)
                    store.showToast(if (id != null) "Lista actualizada" else "Lista creada")
                },
                onRemoveTrack = { pid, tid -> store.removeFromPlaylist(pid, tid) },
                onRemoveYtTrack = { pid, vid -> store.removeYouTubeFromLocalPlaylist(pid, vid) },
                onDelete = { store.deletePlaylist(it) }
            )
            is Route.History -> HistoryScreen(
                state = state,
                bottomPadding = listBottomPadding,
                onBack = { pop() },
                onClearHistory = { store.clearHistory() },
                onExplore = {
                    backStack.clear()
                    backStack.add(Route.Tabs)
                    currentTab = MainTab.EXPLORE
                },
                onPlayTracks = { ids, i, src -> store.playTracks(ids, i, src) },
                onPlayYouTubeQueue = { list, i, src ->
                    store.playYouTubeQueue(list, i, src)
                },
                onFetchLyricsForYouTube = { title, artist -> store.fetchAndShowLiveLyrics(title, artist) },
                onOpenYouTubeTrackMenu = { yt -> store.openYouTubeTrackMenu(yt) },
                onOpenYouTubePlaylistPicker = { yt -> store.openYouTubePlaylistPicker(yt) },
                onPlayYouTubeNext = { yt -> store.playYouTubeNext(yt) },
                onPlayNextLocal = { tid -> store.playNext(tid) },
                onOpenTrackPicker = { tid -> store.openPlaylistPicker(tid) },
                onOpenTrackMenu = { store.openTrackMenu(it) }
            )
            is Route.Downloads -> DownloadsScreen(
                state = state,
                bottomPadding = listBottomPadding,
                onBack = { pop() },
                onPlayDownloaded = { entry, shuffle -> store.playDownloadedPlaylist(entry, shuffle) },
                onOpenDownloadedPlaylist = { entry ->
                    if (entry.isYouTubePlaylist) {
                        val ytId = entry.id.removePrefix("yt_")
                        val ytPl = state.ytUserPlaylists.firstOrNull { it.id == ytId }
                            ?: YouTubePlaylist(
                                id = ytId,
                                title = entry.title,
                                description = entry.description,
                                itemCount = entry.ytTracks.size,
                                thumbnailUrl = entry.ytTracks.firstOrNull()?.thumbnailUrl
                            )
                        store.openYouTubePlaylist(ytPl, entry.ytTracks)
                        push(Route.YouTubePlaylist(ytPl.id))
                    } else {
                        push(Route.Playlist(entry.id))
                    }
                },
                onDeleteDownload = { store.removeDownloadedPlaylist(it) },
                onOpenDownloadSettings = { push(Route.SettingsSection("descargas")) },
                onOpenStorageSettings = { push(Route.SettingsSection("almacenamiento")) }
            )
            is Route.LocalMusic -> LocalMusicScreen(
                state = state,
                bottomPadding = listBottomPadding,
                onBack = { pop() },
                onImportAudio = { store.importLocalAudio(it) },
                onRemoveLocalTrack = { store.removeLocalTrack(it) },
                onPlayTracks = { ids, i, src -> store.playTracks(ids, i, src) },
                onOpenTrackMenu = { store.openTrackMenu(it) }
            )
            is Route.SettingsIndex -> SettingsHomeScreen(
                state = state,
                onBack = { pop() },
                onOpenBubble = { push(Route.SettingsBubble(it)) },
                onOpenSubSection = { _, sub -> navigateToSubSection(sub) },
                onOpenUpdater = { push(Route.Updater) },
                onOpenMyAuriculars = { push(Route.MyAuriculars) }
            )
            is Route.SettingsBubble -> SettingsBubbleScreen(
                bubbleId = r.bubbleId,
                state = state,
                onBack = { pop() },
                onOpenSubSection = { navigateToSubSection(it) },
                onResetBubble = { store.resetSettingsBubble(it) }
            )
            is Route.SettingsSection -> SettingsSectionScreen(
                sectionId = r.sectionId,
                state = state,
                onBack = { pop() },
                onToggle = { sec, key, v -> store.setSetting(sec, key, v) },
                onOpenChoice = { sec, key -> push(Route.SettingsChoice(sec, key)) },
                onOpenLink = { routeKey ->
                    when (routeKey) {
                        "login" -> push(Route.Login)
                        "downloads" -> push(Route.Downloads)
                        "local_music" -> push(Route.LocalMusic)
                        "avatar" -> showAvatarEditor = true
                        "onboarding" -> store.reopenOnboarding()
                        "dashboard" -> push(Route.MyDashboard)
                        "devices" -> push(Route.SettingsDevices)
                        "equalizer" -> push(Route.SettingsEqualizer)
                        "gestures" -> push(Route.SettingsGestures)
                        "storage_diag" -> push(Route.SettingsStorageDiagnostics)
                    }
                },
                onAction = { actionId ->
                    when (actionId) {
                        "clearHistory" -> store.clearHistory()
                        "clearSearchHistory" -> store.clearSearchHistory()
                        "clearSample" -> store.clearSample()
                        "restoreSample" -> store.restoreSample()
                        "clearCache" -> store.clearCache()
                        "signOut" -> store.signOut()
                        "deleteAccount" -> {
                            store.signOut()
                            store.clearSample()
                        }
                    }
                },
                onResetSection = { store.resetSettingsSection(it) },
                onOpenEqualizer = { push(Route.SettingsEqualizer) }
            )
            is Route.SettingsChoice -> SettingsChoiceScreen(
                sectionId = r.sectionId,
                itemKey = r.itemKey,
                state = state,
                onBack = { pop() },
                onSelect = { sec, key, v -> store.setSetting(sec, key, v) }
            )
            is Route.SettingsEqualizer -> EqualizerAndAudioScreen(
                state = state,
                onBack = { pop() },
                onUpdateConfig = { transform -> store.updateEqualizerConfig(transform) },
                onSelectPreset = { store.selectEqPreset(it) },
                onCreateCustomPreset = { name, copyCurrent -> store.createCustomEqPreset(name, copyCurrent) },
                onSaveToCustomPreset = { store.saveCurrentToCustomPreset(it) },
                onRenameCustomPreset = { id, newName -> store.renameCustomEqPreset(id, newName) },
                onDeleteCustomPreset = { store.deleteCustomEqPreset(it) },
                onResetEq = { store.resetEqualizer() }
            )
            is Route.SettingsDevices -> DeviceManagementHubScreen(
                state = state,
                onBack = { pop() },
                onOpenDeviceDetail = { push(Route.SettingsDeviceDetail(it)) },
                onRenameCurrentDevice = { store.renameCurrentDevice(it) },
                onToggleSetting = { sec, key, v -> store.setSetting(sec, key, v) }
            )
            is Route.MyAuriculars -> MyAuricularsScreen(
                state = state,
                onBack = { pop() },
                onOpenEqualizer = { push(Route.SettingsEqualizer) },
                onOpenGesturesManager = { push(Route.SettingsGestures) },
                onUpdateEqConfig = { transform -> store.updateEqualizerConfig(transform) },
                onSelectEqPreset = { store.selectEqPreset(it) }
            )
            is Route.SettingsDeviceDetail -> DeviceDetailScreen(
                deviceId = r.deviceId,
                state = state,
                onBack = { pop() },
                onRenameCurrentDevice = { store.renameCurrentDevice(it) },
                onRemoveDevice = { store.removeRegisteredDevice(it) }
            )
            is Route.SettingsGestures -> GestureManagerScreen(
                state = state,
                onBack = { pop() },
                onUpdateGestures = { transform -> store.updateGesturesConfig(transform) },
                onResetGestureRule = { store.resetGestureRule(it) },
                onResetAllGestures = { store.resetAllGestures() }
            )
            is Route.SettingsStorageDiagnostics -> StorageDiagnosticsScreen(
                state = state,
                onBack = { pop() },
                onRefreshStorage = { store.refreshStorageStats() },
                onClearAllCache = { store.clearCache() },
                onClearTempFiles = { store.clearTempFilesOnly() },
                onClearImageCache = { store.clearImageCacheOnly() },
                onToast = { store.showToast(it) }
            )
            is Route.SettingsNotificationsAccess -> NotificationsAccessibilityHubScreen(
                state = state,
                onBack = { pop() },
                onToggleSetting = { sec, key, v -> store.setSetting(sec, key, v) },
                onOpenChoice = { sec, key -> push(Route.SettingsChoice(sec, key)) }
            )
            is Route.SettingsAppearanceStudio -> AppearanceStudioScreen(
                state = state,
                onBack = { pop() },
                onSetSetting = { sec, key, v -> store.setSetting(sec, key, v) },
                onSetBool = { sec, key, v -> store.setSetting(sec, key, v) },
                onOpenGestures = { push(Route.SettingsGestures) },
                onResetAppearance = { store.resetSettingsSection("apariencia") }
            )
            is Route.SettingsSupport -> SupportInfoHubScreen(
                state = state,
                onBack = { pop() },
                onOpenDiagnostics = { push(Route.SettingsStorageDiagnostics) },
                onOpenUpdater = { push(Route.Updater) },
                onToast = { store.showToast(it) }
            )
            is Route.SettingsPrivacyHub -> PrivacyDataHubScreen(
                state = state,
                onBack = { pop() },
                onToggleSetting = { sec, key, v -> store.setSetting(sec, key, v) },
                onOpenChoice = { sec, key -> push(Route.SettingsChoice(sec, key)) },
                onOpenDevices = { push(Route.SettingsDevices) },
                onClearHistory = { store.clearHistory() },
                onClearSearchHistory = { store.clearSearchHistory() },
                onResetPrivacy = { store.resetSettingsSection("privacidad") }
            )
            is Route.SettingsLibraryHub -> LibraryContentHubScreen(
                state = state,
                onBack = { pop() },
                onOpenOnboarding = { store.reopenOnboarding() },
                onOpenLocalMusic = { push(Route.LocalMusic) },
                onOpenDownloads = { push(Route.Downloads) },
                onOpenSmartLibrary = { push(Route.SmartLibrary) },
                onOpenSection = { push(Route.SettingsSection(it)) }
            )
            is Route.SettingsAccountHub -> AccountProfileHubScreen(
                state = state,
                onBack = { pop() },
                onOpenLogin = { push(Route.Login) },
                onOpenAvatarEditor = { showAvatarEditor = true },
                onOpenOnboarding = { store.reopenOnboarding() },
                onOpenDashboard = { push(Route.MyDashboard) },
                onOpenDevices = { push(Route.SettingsDevices) }
            )
            is Route.Updater -> UpdaterScreen(
                state = state,
                onBack = { pop() },
                onCheckUpdates = { store.checkForUpdates(manual = true) },
                onOpenUpdateBubble = { store.openUpdateDialog() },
                onSetManifestUrl = { store.setUpdateManifestUrl(it) },
                onSetGithubToken = { store.setGithubUpdateToken(it) },
                onSetChannel = { store.setUpdateChannel(it) }
            )
            is Route.Modules -> ModulesScreen(
                state = state,
                onBack = { pop() },
                onToggleModule = { id, enabled -> store.toggleModule(id, enabled) }
            )
            is Route.Flow -> FlowSessionsScreen(
                state = state,
                bottomPadding = listBottomPadding,
                onBack = { pop() },
                onSaveSession = { name, mood -> store.saveCurrentQueueAsFlowSession(name, mood) },
                onPlaySession = { session ->
                    store.playFlowSession(session)
                },
                onDeleteSession = { store.deleteFlowSession(it) }
            )
            is Route.SmartLibrary -> SmartLibraryScreen(
                state = state,
                bottomPadding = listBottomPadding,
                onBack = { pop() },
                onCleanLocalDuplicates = { store.cleanDuplicateLocalTracks() }
            )
            is Route.Stats -> StatsScreen(
                state = state,
                bottomPadding = listBottomPadding,
                onBack = { pop() }
            )
            is Route.Backup -> BackupScreen(
                state = state,
                onBack = { pop() },
                onExportJson = { store.exportBackupJson() },
                onRestoreJson = { store.restoreBackupJson(it) }
            )
            is Route.MyDashboard -> DashboardScreen(
                state = state,
                bottomPadding = listBottomPadding,
                onBack = { pop() },
                onAddAndConnectApi = { provider, name, key, secret, url ->
                    store.addAndConnectDashboardApi(provider, name, key, secret, url)
                },
                onTestApi = { store.testDashboardApi(it) },
                onRemoveApi = { store.removeDashboardApi(it) }
            )
            is Route.VibeAi -> {
                val bridge = remember(store) {
                    object : VibeAiNavigationBridge {
                        override fun navigateToTab(tab: MainTab) {
                            backStack.clear()
                            backStack.add(Route.Tabs)
                            currentTab = tab
                        }
                        override fun openPlayer() {
                            pop()
                            showPlayer = true
                        }
                        override fun openProfile() {
                            pop()
                            store.setProfileSheetVisible(true)
                        }
                        override fun openSettings() {
                            pop()
                            push(Route.SettingsIndex)
                        }
                        override fun openDownloads() {
                            pop()
                            push(Route.Downloads)
                        }
                        override fun openLocalMusic() {
                            pop()
                            push(Route.LocalMusic)
                        }
                        override fun openHistory() {
                            pop()
                            push(Route.History)
                        }
                        override fun exitVibeAi() {
                            pop()
                        }
                    }
                }
                VibeAiHostScreen(
                    store = store,
                    appState = state,
                    navBridge = bridge,
                    onOpenProfileDrawerLink = {
                        pop()
                        store.setProfileSheetVisible(true)
                    },
                    onExit = { pop() }
                )
            }
            }
        }

        // Bottom Floating Chrome: expands stacked MiniPlayer + 5-Tab Bar, or morphs on scroll-down to compact inline MiniPlayer + circular (+) button
        // Responsive Navigation Chrome: Side Rail in landscape, floating bottom bar in portrait
        if (useSideRail) {
            FloatingLiquidGlassSideRail(
                selected = currentTab,
                onSelect = { currentTab = it },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(start = 10.dp, top = 10.dp, bottom = 10.dp)
            )
            if (showMiniPlayer) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(start = 94.dp, end = 16.dp, bottom = 10.dp)
                ) {
                    MiniPlayerBar(
                        state = state,
                        onOpenPlayer = { push(Route.Player) },
                        onTogglePlay = { store.togglePlay() },
                        onNext = { store.next() },
                        compact = true,
                        modifier = Modifier.onGloballyPositioned { coords ->
                            miniPlayerBounds = coords.boundsInRoot()
                        }
                    )
                }
            }
        } else if (showBottomBar || showMiniPlayer) {
            AnimatedContent(
                targetState = showBottomBar && navCollapsed,
                transitionSpec = {
                    (fadeIn(tween(220, easing = FastOutSlowInEasing)) + scaleIn(
                        initialScale = 0.94f,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
                    )) togetherWith fadeOut(tween(160))
                },
                label = "bottomChromeMorph",
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) { collapsed ->
                if (collapsed) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CollapsedHomeNavButton(
                            isSelected = currentTab == MainTab.HOME,
                            onHome = { currentTab = MainTab.HOME }
                        )
                        if (showMiniPlayer) {
                            MiniPlayerBar(
                                state = state,
                                onOpenPlayer = { push(Route.Player) },
                                onTogglePlay = { store.togglePlay() },
                                onNext = { store.next() },
                                compact = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .onGloballyPositioned { coords ->
                                        miniPlayerBounds = coords.boundsInRoot()
                                    }
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                        CollapsedSearchNavButton(
                            isSelected = currentTab == MainTab.SEARCH,
                            onSearch = { currentTab = MainTab.SEARCH }
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnimatedVisibility(
                            visible = showMiniPlayer,
                            enter = if (showPlayer || playerCollapseProgress > 0.1f) {
                                fadeIn(tween(110))
                            } else {
                                fadeIn() + slideInVertically { it / 2 }
                            },
                            exit = fadeOut(tween(120))
                        ) {
                            MiniPlayerBar(
                                state = state,
                                onOpenPlayer = { push(Route.Player) },
                                onTogglePlay = { store.togglePlay() },
                                onNext = { store.next() },
                                compact = false,
                                modifier = Modifier.onGloballyPositioned { coords ->
                                    miniPlayerBounds = coords.boundsInRoot()
                                }
                            )
                        }

                        if (showBottomBar) {
                            FloatingLiquidGlassNavBar(
                                selected = currentTab,
                                onSelect = { currentTab = it }
                            )
                        }
                    }
                }
            }
        }

        // Player Overlay (renders above the active tab & chrome so swipe-down morphs right into the MiniPlayer)
        AnimatedVisibility(
            visible = showPlayer,
            enter = slideInVertically(tween(340, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(220)),
            exit = fadeOut(tween(55)),
            modifier = Modifier.zIndex(2f)
        ) {
            val visualizerState by store.visualizerState.collectAsStateWithLifecycle()
            PlayerScreen(
                state = state,
                visualizerState = visualizerState,
                onClose = { showPlayer = false },
                onTogglePlay = { store.togglePlay() },
                onNext = { store.next() },
                onPrevious = { store.previous() },
                onSeek = { store.seek(it) },
                onVolumeChange = { store.setVolume(it) },
                onToggleShuffle = { store.toggleShuffle() },
                onCycleRepeat = { store.cycleRepeat() },
                onToggleAutoplay = { store.toggleAutoplay() },
                onToggleLike = { store.toggleLike(it) },
                onToggleYtLike = { store.toggleYtLike(it) },
                onAddYouTubeToPlaylist = { store.openYouTubePlaylistPicker(it) },
                onJumpTo = { store.jumpTo(it) },
                onPlayYouTubeQueue = { list, i, src -> store.playYouTubeQueue(list, i, src) },
                onRemoveFromQueue = { store.removeFromQueue(it) },
                onMoveQueueItem = { f, t -> store.moveQueueItem(f, t) },
                onSetSpeed = { store.setPlaybackSpeed(it) },
                onSetSleep = { store.setSleep(it) },
                onOpenMenu = { store.openTrackMenu(it) },
                onOpenYouTubeTrackMenu = { yt -> store.openYouTubeTrackMenu(yt) },
                onOpenArtist = { showPlayer = false; push(Route.Artist(it)) },
                onOpenArtistProfile = { name ->
                    showPlayer = false
                    store.loadArtistProfile(name)
                    push(Route.ArtistProfile(name))
                },
                onSetBoostLevel = { store.setSetting("calidad", "refuerzoVolumen", it) },
                onSetQualityTier = { tier ->
                    store.setSetting("calidad", "wifi", tier)
                    store.showToast(if (tier == "ultra") "Calidad ULTRA Hi-Res activada" else "Calidad cambiada")
                },
                onToggleUltraDsp = { enabled ->
                    store.setSetting("calidad", "ultraDsp", enabled)
                    store.showToast(if (enabled) "Motor ULTRA Hi-Res activado" else "Motor ULTRA desactivado")
                },
                onToggleExtremeMode = { enabled ->
                    store.setSetting("calidad", "extremeMode", enabled)
                    store.showToast(if (enabled) "EXTREME MODE activado" else "EXTREME MODE desactivado")
                },
                onSetExtremeIntensity = { pct ->
                    store.setSetting("calidad", "extremeIntensity", pct.coerceIn(0, 100).toString())
                },
                onToggleSmartTranslation = { enabled ->
                    store.setSetting("idioma", "traduccionInteligente", enabled)
                    store.showToast(if (enabled) "Traducción inteligente activada" else "Traducción inteligente desactivada")
                },
                onPlayYouTubeNext = { yt -> store.playYouTubeNext(yt) },
                onRemoveFromYtQueue = { idx -> store.removeFromYtQueue(idx) },
                onOpenAlbum = { showPlayer = false; push(Route.Album(it)) },
                onOpenQualitySettings = { showPlayer = false; push(Route.SettingsSection("calidad")) },
                onLoadLyrics = { store.loadLyricsFor(it) },
                onLoadYouTubeTrackLyrics = { yt, force -> store.loadLyricsForYouTube(yt, force) },
                onLoadYouTubeLyrics = { title, artist -> store.fetchAndShowLiveLyrics(title, artist) },
                onFindYouTubeVideo = { store.findYouTubeVideoForTrack(it) },
                ytPlaybackError = ytPlaybackError,
                searchingAltYt = searchingAltYt,
                onRetryYouTube = {
                    ytPlaybackError = null
                    ytReloadSignal++
                    store.syncYouTubePlaying(true)
                },
                onFindAlternateYouTube = {
                    val yt = state.activeYouTubeTrack
                    if (yt != null && !searchingAltYt) {
                        searchingAltYt = true
                        val excluded = triedYtIds + yt.videoId
                        store.switchToAlternateYouTubeVersion(yt, excluded) { found ->
                            searchingAltYt = false
                            if (found) ytPlaybackError = null
                        }
                    }
                },
                onVideoSlotBoundsChanged = { videoSlotBounds = it },
                onOpenSearch = {
                    showPlayer = false
                    backStack.clear()
                    backStack.add(Route.Tabs)
                    currentTab = MainTab.SEARCH
                },
                miniPlayerBounds = miniPlayerBounds,
                hasBottomBar = showBottomBar,
                navCollapsed = navCollapsed,
                onCollapseProgress = { playerCollapseProgress = it }
            )
        }

        // Floating Toast / Undo Snackbar
        state.toast?.let { toast ->
            val toastBottomPad = when {
                showBottomBar && navCollapsed -> 82.dp
                showBottomBar && showMiniPlayer -> 168.dp
                showBottomBar || showMiniPlayer -> 96.dp
                else -> 28.dp
            }
            Box(
                modifier = Modifier
                    .zIndex(10f)
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = toastBottomPad)
                    .padding(horizontal = 20.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = visuals.surfaceElevated.copy(alpha = 0.97f),
                    border = BorderStroke(1.dp, visuals.border),
                    shadowElevation = 18.dp
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = toast.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = visuals.foreground,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (toast.actionLabel != null && toast.onAction != null) {
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = toast.actionLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = visuals.accent,
                                modifier = Modifier.clickable {
                                    toast.onAction.invoke()
                                    store.dismissToast()
                                }
                            )
                        }
                    }
                }
            }
        }

        val activeTintYt = if (showPlayer) activeYt else null
        val activeTintLocal = if (showPlayer && !state.isPureYouTubeSession) state.currentTrack else null
        val activeTintYtBmp = rememberRemoteBitmap(
            url = activeTintYt?.thumbnailUrl,
            highResVideoId = activeTintYt?.videoId
        )
        val activeTintLocalBmp by produceState<android.graphics.Bitmap?>(initialValue = null, activeTintLocal?.id) {
            value = activeTintLocal?.let {
                withContext(Dispatchers.IO) {
                    runCatching {
                        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                        BitmapFactory.decodeResource(context.resources, Catalog.coverResOf(it), opts)
                    }.getOrNull()
                }
            }
        }
        val coverBmpForTint = if (activeTintYt != null && (state.isPureYouTubeSession || activeTintLocal == null)) activeTintYtBmp else activeTintLocalBmp
        val dynamicBgTint = state.getSettingBool("apariencia", "fondo")
        val fallbackHexTint = activeTintLocal?.let { Catalog.tintOf(it) } ?: "#3A1A22"
        val playerBubbleTint by produceState<Color?>(
            initialValue = if (showPlayer && dynamicBgTint) parseHexColor(fallbackHexTint) else null,
            showPlayer,
            dynamicBgTint,
            coverBmpForTint,
            fallbackHexTint
        ) {
            value = if (showPlayer && dynamicBgTint) {
                withContext(Dispatchers.Default) {
                    extractAmbientCoverColors(coverBmpForTint, parseHexColor(fallbackHexTint)).second
                }
            } else {
                null
            }
        }

        // Global Sheets (Track menu, Playlist picker, Account switcher)
        GlobalSheetsHost(
            state = state,
            onCloseMenu = { store.openTrackMenu(null) },
            onCloseYouTubeTrackMenu = { store.openYouTubeTrackMenu(null) },
            onClosePicker = { store.openPlaylistPicker(null) },
            onCloseAccountSwitcher = { store.setAccountSwitcherVisible(false) },
            onCloseProfileSheet = { store.setProfileSheetVisible(false) },
            onCloseIntegrationsSheet = { store.setIntegrationsSheetVisible(false) },
            onOpenAccountSwitcher = { store.setAccountSwitcherVisible(true) },
            onOpenIntegrationsSheet = { store.setIntegrationsSheetVisible(true) },
            onOpenVibeAi = { showPlayer = false; push(Route.VibeAi) },
            onOpenLocalMusic = { showPlayer = false; push(Route.LocalMusic) },
            onOpenDashboard = { showPlayer = false; push(Route.MyDashboard) },
            onToggleLike = { store.toggleLike(it) },
            onToggleYtLike = { store.toggleYtLike(it) },
            onDislike = { if (state.currentTrackId == it) store.next() },
            onOpenPicker = { store.openPlaylistPicker(it) },
            onStartRadio = { store.startRadio(it) },
            onPlayNext = { store.playNext(it) },
            onAddToQueue = { store.addToQueue(it) },
            onPlayYouTubeNext = { yt -> store.playYouTubeNext(yt) },
            onAddYouTubeToQueue = { yt -> store.addYouTubeToQueue(yt) },
            onOpenAlbum = { showPlayer = false; push(Route.Album(it)) },
            onOpenArtist = { showPlayer = false; push(Route.Artist(it)) },
            onOpenYouTubeAlbum = { yt ->
                store.openYouTubeTrackAlbum(yt) {}
            },
            onOpenArtistProfile = { name ->
                showPlayer = false
                store.loadArtistProfile(name)
                push(Route.ArtistProfile(name))
            },
            onFetchLyricsForLocal = { tr -> store.fetchAndShowLiveLyrics(tr.title, Catalog.artistNames(tr)) },
            onFetchLyricsForYouTube = { title, artist -> store.fetchAndShowLiveLyrics(title, artist) },
            onSetSleep = { store.setSleep(it) },
            onAddToPlaylist = { pid, tid -> store.addToPlaylist(pid, tid) },
            onCreatePlaylistWithTrack = { tid -> showPlayer = false; push(Route.PlaylistEdit(addTrackId = tid)) },
            onOpenYouTubePlaylistPicker = { yt -> store.openYouTubePlaylistPicker(yt) },
            onAddYouTubeToLocalPlaylist = { pid, yt -> store.addYouTubeToLocalPlaylist(pid, yt) },
            onRemoveYouTubeFromLocalPlaylist = { pid, vid -> store.removeYouTubeFromLocalPlaylist(pid, vid) },
            onRemoveFromYouTubePlaylist = { pid, vid -> store.removeFromYouTubePlaylist(pid, vid) },
            onCreatePlaylistWithYouTubeTrack = { title, yt ->
                store.createLocalPlaylistWithYouTubeTrack(title, yt = yt)
            },
            onSwitchAccount = { store.switchAccount(it) },
            onAddAccount = { showPlayer = false; push(Route.Login) },
            onOpenAvatarEditor = { showAvatarEditor = true },
            onOpenSettings = { showPlayer = false; push(Route.SettingsIndex) },
            onOpenAccountSettings = { showPlayer = false; push(Route.SettingsSection("cuenta")) },
            onCloseLiveLyricsBubble = { store.dismissLiveLyricsBubble() },
            onInstallUpdate = { store.startUpdateDownload() },
            onCancelUpdateDownload = { store.cancelUpdateDownload() },
            onDismissUpdateLater = { store.dismissUpdateDialog(it) },
            onCloseYouTubeAuthBubble = { store.setYouTubeAuthBubbleVisible(false) },
            onOpenYouTubeAuthBubble = { store.setYouTubeAuthBubbleVisible(true) },
            onGetYouTubeOAuthUrl = { store.startYouTubeOAuthUrl() },
            onConnectYouTubeWithInput = { store.connectYouTubeWithTokenOrCode(it) },
            onConnectYouTubeWithAccessToken = { store.connectYouTubeWithAccessToken(it) },
            onSyncYouTubeHandle = { store.syncYouTubePublicHandle(it) },
            onSyncYouTube = { store.syncYouTubeAccount(showFeedback = true) },
            onDisconnectYouTube = { store.disconnectYouTubeAccount() },
            onCloseYouTubePlaylistPicker = { store.openYouTubePlaylistPicker(null) },
            onAddVideoToYouTubePlaylist = { pl, yt -> store.addVideoToYouTubePlaylist(pl, yt) },
            onClosePlaylistMenu = { store.openPlaylistMenu(null) },
            onDownloadLocalPlaylist = { store.downloadPlaylistById(it) },
            onDownloadYouTubePlaylist = { pl, tracks -> store.downloadYouTubePlaylist(pl, tracks) },
            onRemoveDownloadedPlaylist = { store.removeDownloadedPlaylist(it) },
            onPlayLocalPlaylist = { pid, shuffle -> store.playLocalPlaylist(pid, shuffle) },
            onPlayYouTubePlaylistQueue = { list, idx, src -> store.playYouTubeQueue(list, idx, src) },
            onPlayPlaylistNext = { store.playPlaylistNext(it) },
            onAddPlaylistToQueue = { store.addPlaylistToQueue(it) },
            onEditPlaylist = { showPlayer = false; push(Route.PlaylistEdit(id = it)) },
            onOpenExploreToAdd = {
                showPlayer = false
                backStack.clear()
                backStack.add(Route.Tabs)
                currentTab = MainTab.SEARCH
            },
            onSavePlaylistCopy = { store.savePlaylistCopyFromMenu(it) },
            onDeletePlaylist = { store.deletePlaylist(it) },
            onToast = { store.showToast(it) },
            bubbleTintOverride = playerBubbleTint
        )

        if (showAvatarEditor) {
            GlassBubbleDialog(onDismissRequest = { showAvatarEditor = false }) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Text(
                        text = "Editar tu avatar",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = visuals.foreground
                    )
                    AvatarStudioEditor(
                        avatar = state.userAvatar,
                        firstName = state.userFirstName,
                        lastName = state.userLastName,
                        fallbackName = state.currentAccount?.name.orEmpty(),
                        onAvatarChange = { store.updateUserAvatar(it) }
                    )
                    Button(
                        onClick = { showAvatarEditor = false },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = visuals.foreground,
                            contentColor = visuals.background
                        ),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("Listo", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                    }
                }
            }
        }
    }
}

@Composable
private fun CollapsedSearchNavButton(
    isSelected: Boolean = false,
    onSearch: () -> Unit
) {
    val visuals = LocalEssntVisuals.current
    val pillColor by animateColorAsState(
        targetValue = if (isSelected) {
            if (visuals.isDark) Color.White.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.60f)
        } else Color.Transparent,
        animationSpec = tween(220),
        label = "collapsedSearchPill"
    )
    val itemTint by animateColorAsState(
        targetValue = if (isSelected) visuals.foreground else visuals.foreground.copy(alpha = 0.80f),
        animationSpec = tween(200),
        label = "collapsedSearchTint"
    )

    LiquidGlassSurface(
        shape = CircleShape,
        navTranslucent = true,
        elevation = 18.dp,
        modifier = Modifier
            .size(56.dp)
            .semantics { contentDescription = "Buscar o explorar" }
            .clickable(onClick = onSearch)
            .testTag("collapsed_nav_search_button")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(pillColor)
        ) {
            VibeNavIcon(
                tab = MainTab.SEARCH,
                selected = isSelected,
                tint = itemTint,
                contentDescription = "Buscar",
                size = 27.dp
            )
        }
    }
}

@Composable
private fun CollapsedHomeNavButton(
    isSelected: Boolean = false,
    onHome: () -> Unit
) {
    val visuals = LocalEssntVisuals.current
    val pillColor by animateColorAsState(
        targetValue = if (isSelected) {
            if (visuals.isDark) Color.White.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.60f)
        } else Color.Transparent,
        animationSpec = tween(220),
        label = "collapsedHomePill"
    )
    val itemTint by animateColorAsState(
        targetValue = if (isSelected) visuals.foreground else visuals.foreground.copy(alpha = 0.80f),
        animationSpec = tween(200),
        label = "collapsedHomeTint"
    )

    LiquidGlassSurface(
        shape = CircleShape,
        navTranslucent = true,
        elevation = 18.dp,
        modifier = Modifier
            .size(56.dp)
            .semantics { contentDescription = "Ir a Inicio" }
            .clickable(onClick = onHome)
            .testTag("collapsed_nav_home_button")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(pillColor)
        ) {
            VibeNavIcon(
                tab = MainTab.HOME,
                selected = isSelected,
                tint = itemTint,
                contentDescription = "Inicio",
                size = 27.dp
            )
        }
    }
}

@Composable
private fun FloatingLiquidGlassNavBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val visuals = LocalEssntVisuals.current
    val primaryTabs = remember {
        listOf(MainTab.HOME, MainTab.EXPLORE, MainTab.RADIO, MainTab.LIBRARY)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // Main 4-tab capsule (Home, Explore, Radio, Library)
        LiquidGlassSurface(
            shape = RoundedCornerShape(35.dp),
            navTranslucent = true,
            elevation = 20.dp,
            modifier = Modifier
                .weight(1f)
                .height(70.dp)
                .testTag("floating_bottom_nav")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                primaryTabs.forEach { tab ->
                    val isSelected = tab == selected
                    val pillColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            if (visuals.isDark) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.56f)
                        } else Color.Transparent,
                        animationSpec = tween(220),
                        label = "navPill"
                    )
                    val itemTint by animateColorAsState(
                        targetValue = if (isSelected) visuals.foreground else visuals.foreground.copy(alpha = 0.78f),
                        animationSpec = tween(200),
                        label = "navTint"
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .clip(RoundedCornerShape(29.dp))
                            .background(pillColor)
                            .clickable { onSelect(tab) }
                            .testTag("nav_tab_${tab.name.lowercase()}")
                    ) {
                        VibeNavIcon(
                            tab = tab,
                            selected = isSelected,
                            tint = itemTint,
                            contentDescription = tab.label,
                            size = 26.dp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = itemTint,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Search Button OUTSIDE the main capsule (as shown in reference image)
        val isSearchSelected = selected == MainTab.SEARCH
        val searchPillColor by animateColorAsState(
            targetValue = if (isSearchSelected) {
                if (visuals.isDark) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.56f)
            } else Color.Transparent,
            animationSpec = tween(220),
            label = "navSearchPill"
        )
        val searchTint by animateColorAsState(
            targetValue = if (isSearchSelected) visuals.foreground else visuals.foreground.copy(alpha = 0.78f),
            animationSpec = tween(200),
            label = "navSearchTint"
        )

        LiquidGlassSurface(
            shape = CircleShape,
            navTranslucent = true,
            elevation = 20.dp,
            modifier = Modifier
                .size(70.dp)
                .semantics { contentDescription = "Buscar" }
                .clickable { onSelect(MainTab.SEARCH) }
                .testTag("floating_search_button")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(searchPillColor)
            ) {
                VibeNavIcon(
                    tab = MainTab.SEARCH,
                    selected = isSearchSelected,
                    tint = searchTint,
                    contentDescription = "Buscar",
                    size = 30.dp
                )
            }
        }
    }
}

@Composable
private fun FloatingLiquidGlassSideRail(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val visuals = LocalEssntVisuals.current
    LiquidGlassSurface(
        shape = RoundedCornerShape(30.dp),
        navTranslucent = true,
        elevation = 20.dp,
        modifier = modifier
            .width(72.dp)
            .fillMaxHeight()
            .testTag("floating_side_rail")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 8.dp, horizontal = 6.dp)
        ) {
            MainTab.entries.forEach { tab ->
                val isSelected = tab == selected
                val pillColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        if (visuals.isDark) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.56f)
                    } else Color.Transparent,
                    animationSpec = tween(220),
                    label = "sideRailPill"
                )
                val itemTint by animateColorAsState(
                    targetValue = if (isSelected) visuals.foreground else visuals.foreground.copy(alpha = 0.78f),
                    animationSpec = tween(200),
                    label = "sideRailTint"
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(pillColor)
                        .clickable { onSelect(tab) }
                        .testTag("rail_tab_${tab.name.lowercase()}")
                ) {
                    VibeNavIcon(
                        tab = tab,
                        selected = isSelected,
                        tint = itemTint,
                        contentDescription = tab.label,
                        size = 24.dp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = itemTint,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
