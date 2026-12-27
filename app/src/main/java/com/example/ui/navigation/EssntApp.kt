package com.example.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Catalog
import com.example.data.EssntStore
import com.example.data.EssntUiState
import com.example.ui.components.GlobalSheetsHost
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.MiniPlayerBar
import com.example.ui.screens.AlbumScreen
import com.example.ui.screens.ArtistScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.GenreScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.LocalMusicScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.PlaylistEditScreen
import com.example.ui.screens.PlaylistScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RadioScreen
import com.example.ui.screens.ReplayScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsChoiceScreen
import com.example.ui.screens.SettingsIndexScreen
import com.example.ui.screens.SettingsSectionScreen
import com.example.ui.screens.UpdaterScreen
import com.example.ui.theme.LocalEssntVisuals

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
    data object Profile : Route()
    data object History : Route()
    data object Downloads : Route()
    data object LocalMusic : Route()
    data object SettingsIndex : Route()
    data object Updater : Route()
    data class Album(val id: String) : Route()
    data class Playlist(val id: String) : Route()
    data class Artist(val id: String) : Route()
    data class Genre(val id: String) : Route()
    data class PlaylistEdit(val id: String? = null, val addTrackId: String? = null) : Route()
    data class SettingsSection(val sectionId: String) : Route()
    data class SettingsChoice(val sectionId: String, val itemKey: String) : Route()
}

@Composable
fun EssntApp(
    state: EssntUiState,
    store: EssntStore
) {
    val visuals = LocalEssntVisuals.current
    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    val backStack = remember { mutableStateListOf<Route>(Route.Tabs) }
    val currentRoute = backStack.lastOrNull() ?: Route.Tabs

    fun push(route: Route) {
        if (backStack.lastOrNull() != route) backStack.add(route)
    }

    fun pop() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    val showBottomBar = currentRoute is Route.Tabs
    val showMiniPlayer = state.currentTrack != null && currentRoute !is Route.Player &&
        currentRoute !is Route.Replay && currentRoute !is Route.Login &&
        currentRoute !is Route.PlaylistEdit && currentRoute !is Route.SettingsIndex &&
        currentRoute !is Route.SettingsSection && currentRoute !is Route.SettingsChoice &&
        currentRoute !is Route.Updater

    // Generous content clearance so scrolling items never hide under floating bars
    val listBottomPadding = when {
        showBottomBar && showMiniPlayer -> 182.dp
        showBottomBar -> 112.dp
        showMiniPlayer -> 108.dp
        else -> 36.dp
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(visuals.background)
    ) {
        // Active Screen Content
        when (val r = currentRoute) {
            is Route.Tabs -> {
                when (currentTab) {
                    MainTab.HOME -> HomeScreen(
                        state = state,
                        bottomPadding = listBottomPadding,
                        onOpenAlbum = { push(Route.Album(it)) },
                        onOpenPlaylist = { push(Route.Playlist(it)) },
                        onOpenArtist = { push(Route.Artist(it)) },
                        onOpenHistory = { push(Route.History) },
                        onOpenReplay = { push(Route.Replay) },
                        onOpenProfile = { push(Route.Profile) },
                        onOpenExplore = { currentTab = MainTab.EXPLORE },
                        onOpenPlayer = { push(Route.Player) },
                        onPlayTracks = { ids, i, src -> store.playTracks(ids, i, src) },
                        onStartRadio = { store.startRadio(it) },
                        onOpenTrackMenu = { store.openTrackMenu(it) }
                    )
                    MainTab.EXPLORE -> ExploreScreen(
                        state = state,
                        bottomPadding = listBottomPadding,
                        onOpenGenre = { push(Route.Genre(it)) },
                        onOpenAlbum = { push(Route.Album(it)) },
                        onOpenArtist = { push(Route.Artist(it)) },
                        onOpenPlaylist = { push(Route.Playlist(it)) },
                        onOpenSearch = { currentTab = MainTab.SEARCH },
                        onPlayTracks = { ids, i, src -> store.playTracks(ids, i, src) },
                        onOpenTrackMenu = { store.openTrackMenu(it) }
                    )
                    MainTab.RADIO -> RadioScreen(
                        state = state,
                        bottomPadding = listBottomPadding,
                        onPlayStation = { store.playStation(it) },
                        onOpenArtist = { push(Route.Artist(it)) }
                    )
                    MainTab.LIBRARY -> LibraryScreen(
                        state = state,
                        bottomPadding = listBottomPadding,
                        onOpenHistory = { push(Route.History) },
                        onOpenProfile = { push(Route.Profile) },
                        onOpenReplay = { push(Route.Replay) },
                        onOpenPlaylist = { push(Route.Playlist(it)) },
                        onOpenAlbum = { push(Route.Album(it)) },
                        onOpenArtist = { push(Route.Artist(it)) },
                        onOpenDownloads = { push(Route.Downloads) },
                        onOpenLocalMusic = { push(Route.LocalMusic) },
                        onCreatePlaylist = { push(Route.PlaylistEdit()) }
                    )
                    MainTab.SEARCH -> SearchScreen(
                        state = state,
                        bottomPadding = listBottomPadding,
                        onAddHistory = { store.addSearchHistory(it) },
                        onRemoveHistory = { store.removeSearchHistory(it) },
                        onClearHistory = { store.clearSearchHistory() },
                        onOpenAlbum = { push(Route.Album(it)) },
                        onOpenArtist = { push(Route.Artist(it)) },
                        onOpenPlaylist = { push(Route.Playlist(it)) },
                        onOpenGenre = { push(Route.Genre(it)) },
                        onPlayTracks = { ids, i, src -> store.playTracks(ids, i, src) },
                        onOpenTrackMenu = { store.openTrackMenu(it) }
                    )
                }
            }
            is Route.Player -> PlayerScreen(
                state = state,
                onClose = { pop() },
                onTogglePlay = { store.togglePlay() },
                onNext = { store.next() },
                onPrevious = { store.previous() },
                onSeek = { store.seek(it) },
                onVolumeChange = { store.setVolume(it) },
                onToggleShuffle = { store.toggleShuffle() },
                onCycleRepeat = { store.cycleRepeat() },
                onToggleAutoplay = { store.toggleAutoplay() },
                onToggleLike = { store.toggleLike(it) },
                onJumpTo = { store.jumpTo(it) },
                onRemoveFromQueue = { store.removeFromQueue(it) },
                onMoveQueueItem = { f, t -> store.moveQueueItem(f, t) },
                onSetSpeed = { store.setPlaybackSpeed(it) },
                onSetSleep = { store.setSleep(it) },
                onOpenMenu = { store.openTrackMenu(it) },
                onOpenArtist = { pop(); push(Route.Artist(it)) },
                onOpenAlbum = { pop(); push(Route.Album(it)) },
                onOpenQualitySettings = { pop(); push(Route.SettingsSection("calidad")) },
                onLoadLyrics = { store.loadLyricsFor(it) }
            )
            is Route.Replay -> ReplayScreen(state = state, onClose = { pop() })
            is Route.Login -> LoginScreen(
                onClose = { pop() },
                onSignIn = { name, email ->
                    store.signIn(name, email)
                    store.showToast("Sesión iniciada como $name")
                }
            )
            is Route.Profile -> ProfileScreen(
                state = state,
                bottomPadding = listBottomPadding,
                onBack = { pop() },
                onOpenSettings = { push(Route.SettingsIndex) },
                onOpenLogin = { push(Route.Login) },
                onOpenAccountSwitcher = { store.setAccountSwitcherVisible(true) },
                onOpenReplay = { push(Route.Replay) },
                onOpenHistory = { push(Route.History) },
                onOpenPlaylist = { push(Route.Playlist(it)) },
                onOpenArtist = { push(Route.Artist(it)) },
                onCreatePlaylist = { push(Route.PlaylistEdit()) },
                onPlayTracks = { ids, i, src -> store.playTracks(ids, i, src) },
                onOpenTrackMenu = { store.openTrackMenu(it) },
                onSignOut = { store.signOut() },
                onClearSample = { store.clearSample() }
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
                onOpenTrackMenu = { store.openTrackMenu(it) }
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
                onOpenTrackMenu = { store.openTrackMenu(it) }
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
            is Route.Genre -> GenreScreen(
                genreId = r.id,
                state = state,
                bottomPadding = listBottomPadding,
                onBack = { pop() },
                onOpenArtist = { push(Route.Artist(it)) },
                onPlayTracks = { ids, i, src -> store.playTracks(ids, i, src) },
                onOpenTrackMenu = { store.openTrackMenu(it) }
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
                onOpenTrackMenu = { store.openTrackMenu(it) }
            )
            is Route.Downloads -> DownloadsScreen(
                bottomPadding = listBottomPadding,
                onBack = { pop() },
                onOpenDownloadSettings = { push(Route.SettingsSection("descargas")) }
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
            is Route.SettingsIndex -> SettingsIndexScreen(
                state = state,
                onBack = { pop() },
                onOpenSection = { push(Route.SettingsSection(it)) },
                onOpenUpdater = { push(Route.Updater) }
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
                }
            )
            is Route.SettingsChoice -> SettingsChoiceScreen(
                sectionId = r.sectionId,
                itemKey = r.itemKey,
                state = state,
                onBack = { pop() },
                onSelect = { sec, key, v -> store.setSetting(sec, key, v) }
            )
            is Route.Updater -> UpdaterScreen(
                state = state,
                onBack = { pop() },
                onCheckUpdates = { store.checkForUpdates(manual = true) }
            )
        }

        // Bottom Floating Chrome (MiniPlayer + 5-Tab Liquid Glass Bar)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnimatedVisibility(
                visible = showMiniPlayer,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 }
            ) {
                MiniPlayerBar(
                    state = state,
                    onOpenPlayer = { push(Route.Player) },
                    onTogglePlay = { store.togglePlay() },
                    onNext = { store.next() }
                )
            }

            if (showBottomBar) {
                FloatingLiquidGlassNavBar(
                    selected = currentTab,
                    onSelect = { currentTab = it }
                )
            }
        }

        // Floating Toast / Undo Snackbar
        state.toast?.let { toast ->
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (showBottomBar && showMiniPlayer) 168.dp else if (showBottomBar || showMiniPlayer) 96.dp else 28.dp)
                    .padding(horizontal = 20.dp)
            ) {
                LiquidGlassSurface(shape = CircleShape, strong = true, elevation = 18.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                    ) {
                        Text(toast.message, style = MaterialTheme.typography.bodyMedium, color = visuals.foreground)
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

        // Global Sheets (Track menu, Playlist picker, Account switcher)
        GlobalSheetsHost(
            state = state,
            onCloseMenu = { store.openTrackMenu(null) },
            onClosePicker = { store.openPlaylistPicker(null) },
            onCloseAccountSwitcher = { store.setAccountSwitcherVisible(false) },
            onToggleLike = { store.toggleLike(it) },
            onDislike = { if (state.currentTrackId == it) store.next() },
            onOpenPicker = { store.openPlaylistPicker(it) },
            onStartRadio = { store.startRadio(it) },
            onPlayNext = { store.playNext(it) },
            onAddToQueue = { store.addToQueue(it) },
            onOpenAlbum = { push(Route.Album(it)) },
            onOpenArtist = { push(Route.Artist(it)) },
            onSetSleep = { store.setSleep(it) },
            onAddToPlaylist = { pid, tid -> store.addToPlaylist(pid, tid) },
            onCreatePlaylistWithTrack = { tid -> push(Route.PlaylistEdit(addTrackId = tid)) },
            onSwitchAccount = { store.switchAccount(it) },
            onAddAccount = { push(Route.Login) },
            onOpenSettings = { push(Route.SettingsIndex) },
            onToast = { store.showToast(it) }
        )
    }
}

@Composable
private fun FloatingLiquidGlassNavBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit
) {
    val visuals = LocalEssntVisuals.current
    LiquidGlassSurface(
        shape = RoundedCornerShape(34.dp),
        strong = true,
        elevation = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .testTag("floating_bottom_nav")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            MainTab.entries.forEach { tab ->
                val isSelected = tab == selected
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            if (isSelected) {
                                if (visuals.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
                            } else Color.Transparent
                        )
                        .clickable { onSelect(tab) }
                        .testTag("nav_tab_${tab.name.lowercase()}")
                ) {
                    Icon(
                        imageVector = if (isSelected) tab.selectedIcon else tab.icon,
                        contentDescription = tab.label,
                        tint = if (isSelected) visuals.foreground else visuals.mutedForeground,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (isSelected) visuals.foreground else visuals.mutedForeground,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
