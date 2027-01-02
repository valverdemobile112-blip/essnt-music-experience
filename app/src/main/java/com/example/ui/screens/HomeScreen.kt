package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Catalog
import com.example.data.EssntUiState
import com.example.data.MusicMetadataApi
import com.example.data.SmartQueueEngine
import com.example.data.YouTubeApi
import com.example.data.YouTubePlaylist
import com.example.data.YouTubeTrack
import com.example.ui.components.CoverImage
import com.example.ui.components.EmptyState
import com.example.ui.components.EssntLogo
import com.example.ui.components.RemoteCoverImage
import com.example.ui.components.SectionTitle
import com.example.ui.components.ShelfRow
import com.example.ui.components.SmartHomeInsightsBar
import com.example.ui.components.SwipeTrackRow
import com.example.ui.components.TrackRow
import com.example.ui.components.UserAvatarView
import com.example.ui.components.YouTubeTrackRow
import com.example.ui.theme.LocalEssntVisuals
import com.example.ui.theme.OnArt

private val HOME_TOPIC_SUFFIX_REGEX = Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE)
private val HOME_VEVO_SUFFIX_REGEX = Regex("""VEVO$""", RegexOption.IGNORE_CASE)

@Composable
fun HomeScreen(
    state: EssntUiState,
    bottomPadding: Dp,
    onOpenHistory: () -> Unit,
    onOpenReplay: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenExplore: () -> Unit,
    onOpenPlayer: () -> Unit,
    onPlayTracks: (List<String>, Int, String) -> Unit,
    onPlayYouTubeQueue: (List<YouTubeTrack>, Int, String) -> Unit,
    onOpenYouTubePlaylist: (YouTubePlaylist) -> Unit,
    onConnectYouTube: () -> Unit,
    onRetryHomeCharts: () -> Unit,
    onOpenTrackMenu: (String) -> Unit,
    onFetchLyricsForYouTube: (String, String) -> Unit,
    onOpenYouTubeTrackMenu: (YouTubeTrack) -> Unit,
    onOpenYouTubePlaylistPicker: (YouTubeTrack) -> Unit = {},
    onPlayYouTubeNext: (YouTubeTrack) -> Unit = {},
    onPlayNextLocal: (String) -> Unit = {},
    onOpenTrackPicker: (String) -> Unit = {},
    onOpenArtistProfile: (String) -> Unit = {},
    onOpenGenre: (String) -> Unit = {}
) {
    val visuals = LocalEssntVisuals.current
    val context = LocalContext.current
    val showReplayChip = state.getSettingBool("apariencia", "mostrarReplay")
    val distinctHomeCharts = remember(state.homeCharts) { state.homeCharts.distinctBy { it.videoId } }
    val heroCharts = distinctHomeCharts.take(6)
    val discoverCharts = distinctHomeCharts.drop(6).take(10).ifEmpty { distinctHomeCharts.take(10) }
    val moreForYouCharts = distinctHomeCharts.drop(16)
    val rankedCharts = distinctHomeCharts.take(10)
    val featuredArtists = remember(distinctHomeCharts, state.ytHistory) {
        (distinctHomeCharts + state.ytHistory)
            .mapNotNull { yt ->
                val (parsedArtist, _) = YouTubeApi.extractArtistAndTitle(yt.title, yt.channelTitle)
                val clean = parsedArtist
                    .replace(HOME_TOPIC_SUFFIX_REGEX, "")
                    .replace(HOME_VEVO_SUFFIX_REGEX, "")
                    .split(",", "&", "/", " x ", " X ")
                    .firstOrNull()?.trim().orEmpty()
                if (clean.length in 2..32) clean to (yt.thumbnailUrl ?: "https://i.ytimg.com/vi/${yt.videoId}/hqdefault.jpg")
                else null
            }
            .distinctBy { it.first.lowercase() }
            .take(12)
    }
    val homeGenres = remember { Catalog.genres.take(8) }
    val recentYt = remember(state.ytHistory) { state.ytHistory.distinctBy { it.videoId }.take(5) }
    val recentLocal = state.history.take(3).mapNotNull { Catalog.getTrack(it.id, state.localTracks) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(visuals.background),
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
        // Editorial Top Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                EssntLogo(size = 30.dp)
                Spacer(modifier = Modifier.width(12.dp))
                if (showReplayChip) {
                    val vmState = remember { com.example.data.VibeMintCalendar.currentState() }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(visuals.foreground)
                            .clickable(onClick = onOpenReplay)
                            .padding(horizontal = 14.dp)
                            .testTag("home_replay_pill")
                    ) {
                        Text(
                            text = if (vmState.isOpen) "VIBEMINT ${vmState.year} · ${vmState.primaryLabel}" else "VIBEMINT ${vmState.year}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            ),
                            color = visuals.background,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Abrir VibeMint",
                            tint = visuals.background,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenProfile)
                        .testTag("home_profile_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.ytProfile?.avatarUrl != null) {
                        RemoteCoverImage(
                            url = state.ytProfile.avatarUrl,
                            size = 40.dp,
                            radius = 20.dp,
                            contentDescription = "Tu perfil"
                        )
                    } else {
                        UserAvatarView(
                            avatar = state.userAvatar,
                            firstName = state.userFirstName,
                            lastName = state.userLastName,
                            fallbackName = state.currentAccount?.name.orEmpty(),
                            isSignedIn = state.isSignedInWithGoogle || state.currentAccount != null,
                            size = 40.dp,
                            contentDescription = "Tu perfil"
                        )
                    }
                }
            }
        }

        // Smart Home real-data contextual strip (continue listening + real tracked minutes/genre)
        item(key = "smart_home_insights") {
            val smartSummary = remember(state.ytHistory, state.replayPlays) {
                SmartQueueEngine.buildSmartHomeSummary(state.ytHistory, state.replayPlays)
            }
            SmartHomeInsightsBar(
                summary = smartSummary,
                onContinueListening = {
                    val resumeList = state.ytHistory.distinctBy { it.videoId }
                    if (resumeList.isNotEmpty()) {
                        onPlayYouTubeQueue(resumeList, 0, "Continuar escuchando")
                    }
                }
            )
        }

        // Top Picks Hero Carousel — 100% Real Licensed Music from YouTube Music Charts
        item {
            val heroTitle = if (state.userFirstName.isNotBlank()) {
                "Para ${state.userFirstName}"
            } else {
                "Top Picks para ti"
            }
            SectionTitle(
                title = heroTitle,
                action = if (state.homeCharts.isNotEmpty()) "Actualizar" else null,
                onAction = onRetryHomeCharts
            )
            when {
                state.homeChartsLoading && heroCharts.isEmpty() -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(color = visuals.foreground, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
                            Text("Cargando éxitos licenciados de YouTube…", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                        }
                    }
                }
                heroCharts.isNotEmpty() -> {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        itemsIndexed(heroCharts, key = { _, t -> t.videoId }) { idx, yt ->
                            Box(
                                modifier = Modifier
                                    .width(248.dp)
                                    .height(324.dp)
                                    .clip(RoundedCornerShape(visuals.cardRadius.dp))
                                    .background(OnArt.deep)
                                    .clickable {
                                        onPlayYouTubeQueue(distinctHomeCharts, idx, "Top Picks · YouTube")
                                    }
                                    .testTag("home_pick_${yt.videoId}")
                            ) {
                                RemoteCoverImage(
                                    url = yt.thumbnailUrl,
                                    highResVideoId = yt.videoId,
                                    radius = 0.dp,
                                    contentDescription = yt.title,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(176.dp)
                                        .align(Alignment.BottomCenter)
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(Color.Transparent, Color(0xEC060607))
                                            )
                                        )
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(14.dp)
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.42f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Reproducir ${yt.title}",
                                        tint = OnArt.fg,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "YOUTUBE · ÉXITO #${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                                        color = OnArt.dim
                                    )
                                    Text(
                                        text = yt.title,
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = OnArt.fg,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = yt.channelTitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnArt.dim,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .clip(RoundedCornerShape(visuals.cardRadius.dp))
                            .background(visuals.surface)
                            .border(0.7.dp, visuals.border, RoundedCornerShape(visuals.cardRadius.dp))
                            .padding(18.dp)
                    ) {
                        Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = visuals.foreground, modifier = Modifier.size(28.dp))
                        Text(
                            text = if (YouTubeApi.isConfigured) "No se pudieron cargar los éxitos" else "Configura YOUTUBE_API_KEY en Secrets",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = visuals.foreground
                        )
                        Text(
                            text = state.homeChartsError ?: "Conecta YouTube Data API v3 para llenar el inicio con música real y licenciada.",
                            style = MaterialTheme.typography.bodySmall,
                            color = visuals.mutedForeground
                        )
                        Button(
                            onClick = onRetryHomeCharts,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = visuals.foreground, contentColor = visuals.background),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reintentar")
                        }
                    }
                }
            }
        }

        // Continuar escuchando (Active YouTube or Local session)
        val activeYt = state.activeYouTubeTrack
        val activeLocal = if (state.isPureYouTubeSession) null else state.currentTrack
        if (activeYt != null && state.isPureYouTubeSession) {
            item {
                SectionTitle(title = "Continuar escuchando")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(visuals.cardRadius.dp))
                        .background(visuals.surface)
                        .clickable(onClick = onOpenPlayer)
                        .padding(14.dp)
                ) {
                    RemoteCoverImage(
                        url = activeYt.thumbnailUrl,
                        highResVideoId = activeYt.videoId,
                        size = 58.dp,
                        radius = 12.dp,
                        contentDescription = activeYt.title
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(activeYt.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = visuals.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${activeYt.channelTitle} · YouTube Oficial", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(44.dp).clip(CircleShape).background(visuals.foreground)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Abrir reproductor", tint = visuals.background, modifier = Modifier.size(22.dp))
                    }
                }
            }
        } else if (activeLocal != null) {
            item {
                SectionTitle(title = "Continuar escuchando")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(visuals.cardRadius.dp))
                        .background(visuals.surface)
                        .clickable(onClick = onOpenPlayer)
                        .padding(14.dp)
                ) {
                    CoverImage(resId = Catalog.coverResOf(activeLocal), size = 58.dp, radius = 12.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(activeLocal.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = visuals.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${Catalog.artistNames(activeLocal)} · ${Catalog.formatTime(state.position)} / ${Catalog.formatTime(activeLocal.duration)}", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(44.dp).clip(CircleShape).background(visuals.foreground)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Continuar", tint = visuals.background, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }

        // User's real YouTube playlists shelf (or Connect YouTube CTA card)
        if (state.isYouTubeConnected && state.ytUserPlaylists.isNotEmpty()) {
            item {
                SectionTitle(title = "Tus playlists de YouTube")
                ShelfRow(items = state.ytUserPlaylists) { pl ->
                    Column(
                        modifier = Modifier
                            .width(154.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenYouTubePlaylist(pl) }
                    ) {
                        RemoteCoverImage(url = pl.thumbnailUrl, size = 154.dp, radius = 16.dp, contentDescription = pl.title)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(pl.title, style = MaterialTheme.typography.titleSmall, color = visuals.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${pl.itemCount} videos", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground, maxLines = 1)
                    }
                }
            }
        } else if (!state.isYouTubeConnected) {
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(visuals.cardRadius.dp))
                        .background(visuals.surface)
                        .border(0.7.dp, visuals.border, RoundedCornerShape(visuals.cardRadius.dp))
                        .clickable(onClick = onConnectYouTube)
                        .padding(16.dp)
                        .testTag("home_connect_youtube_card")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(44.dp).clip(CircleShape).background(visuals.surfaceElevated)
                    ) {
                        Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = visuals.foreground, modifier = Modifier.size(22.dp))
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Conecta tu cuenta de YouTube", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = visuals.foreground)
                        Text("Importa tus playlists y favoritos con Google OAuth.", style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(visuals.foreground)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text("Conectar", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = visuals.background)
                    }
                }
            }
        }

        // Recientes (real YouTube history + local files)
        item {
            SectionTitle(
                title = "Recientes",
                action = if (recentYt.isNotEmpty() || recentLocal.isNotEmpty()) "Historial" else null,
                onAction = onOpenHistory
            )
        }
        if (recentYt.isNotEmpty() || recentLocal.isNotEmpty()) {
            itemsIndexed(recentYt, key = { _, t -> "hist-yt-${t.videoId}" }) { i, yt ->
                SwipeTrackRow(
                    state = state,
                    onSwipePlayNext = { onPlayYouTubeNext(yt) },
                    onSwipeAddToPlaylist = { onOpenYouTubePlaylistPicker(yt) }
                ) {
                    YouTubeTrackRow(
                        track = yt,
                        isCurrent = state.isPureYouTubeSession && state.activeYouTubeTrack?.videoId == yt.videoId,
                        onClick = { onPlayYouTubeQueue(recentYt, i, "Recientes") },
                        onLyrics = {
                            val (artist, title) = YouTubeApi.extractArtistAndTitle(yt.title, yt.channelTitle)
                            onFetchLyricsForYouTube(title, artist)
                        },
                        onMore = { onOpenYouTubeTrackMenu(yt) },
                        onOpenExternal = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(yt.url))) }
                        }
                    )
                }
            }
            itemsIndexed(recentLocal, key = { _, t -> "hist-local-${t.id}" }) { i, track ->
                SwipeTrackRow(
                    state = state,
                    onSwipePlayNext = { onPlayNextLocal(track.id) },
                    onSwipeAddToPlaylist = { onOpenTrackPicker(track.id) }
                ) {
                    TrackRow(
                        track = track,
                        isCurrent = !state.isPureYouTubeSession && state.currentTrackId == track.id,
                        onClick = { onPlayTracks(recentLocal.map { it.id }, i, "Recientes") },
                        onMore = { onOpenTrackMenu(track.id) }
                    )
                }
            }
        } else {
            item {
                EmptyState(
                    icon = Icons.Rounded.AccessTime,
                    title = "Aún no escuchaste nada",
                    body = "Toca cualquier éxito de arriba o busca una canción para reproducirla en vivo.",
                    actionLabel = "Explorar música",
                    onAction = onOpenExplore
                )
            }
        }

        // Artistas destacados (circular avatars with lightweight bounded lookup + instant fallback)
        if (featuredArtists.isNotEmpty()) {
            item {
                SectionTitle(title = "Artistas destacados")
                ShelfRow(items = featuredArtists) { (artistName, fallbackThumb) ->
                    val avatarUrl by produceState<String?>(initialValue = fallbackThumb, key1 = artistName) {
                        val portrait = MusicMetadataApi.resolveArtistPortraitLight(artistName)
                        if (!portrait.isNullOrBlank()) value = portrait
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(92.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenArtistProfile(artistName) }
                            .padding(vertical = 4.dp)
                            .testTag("home_artist_${artistName.lowercase().replace(' ', '_')}")
                    ) {
                        RemoteCoverImage(
                            url = avatarUrl,
                            size = 80.dp,
                            radius = 40.dp,
                            contentDescription = "Perfil de $artistName"
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = artistName,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = visuals.foreground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Tendencias y descubrimientos reales de YouTube
        if (discoverCharts.isNotEmpty()) {
            item {
                SectionTitle(title = "Descubrimiento diario")
                ShelfRow(items = discoverCharts) { yt ->
                    val idx = distinctHomeCharts.indexOfFirst { it.videoId == yt.videoId }.coerceAtLeast(0)
                    Column(
                        modifier = Modifier
                            .width(154.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onPlayYouTubeQueue(distinctHomeCharts, idx, "Descubrimiento diario") }
                    ) {
                        RemoteCoverImage(
                            url = yt.thumbnailUrl,
                            highResVideoId = yt.videoId,
                            size = 154.dp,
                            radius = 16.dp,
                            contentDescription = yt.title
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(yt.title, style = MaterialTheme.typography.titleSmall, color = visuals.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(yt.channelTitle, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Tendencias globales — Ranked Top 10
        if (rankedCharts.isNotEmpty()) {
            item {
                SectionTitle(
                    title = "Tendencias globales",
                    action = "Explorar",
                    onAction = onOpenExplore
                )
            }
            itemsIndexed(rankedCharts, key = { _, t -> "trend-${t.videoId}" }) { i, yt ->
                SwipeTrackRow(
                    state = state,
                    onSwipePlayNext = { onPlayYouTubeNext(yt) },
                    onSwipeAddToPlaylist = { onOpenYouTubePlaylistPicker(yt) }
                ) {
                    YouTubeTrackRow(
                        track = yt,
                        rank = i + 1,
                        isCurrent = state.isPureYouTubeSession && state.activeYouTubeTrack?.videoId == yt.videoId,
                        onClick = { onPlayYouTubeQueue(distinctHomeCharts, i, "Tendencias globales") },
                        onLyrics = {
                            val (artist, title) = YouTubeApi.extractArtistAndTitle(yt.title, yt.channelTitle)
                            onFetchLyricsForYouTube(title, artist)
                        },
                        onMore = { onOpenYouTubeTrackMenu(yt) },
                        onOpenExternal = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(yt.url))) }
                        }
                    )
                }
            }
        }

        // Explora por género — 2-column gradient grid
        if (homeGenres.isNotEmpty()) {
            item {
                SectionTitle(
                    title = "Explora por género",
                    action = "Ver todos",
                    onAction = onOpenExplore
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 20.dp)
                ) {
                    homeGenres.chunked(2).forEach { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            pair.forEach { genre ->
                                val baseColor = remember(genre.tintHex) {
                                    runCatching { Color(android.graphics.Color.parseColor(genre.tintHex)) }
                                        .getOrDefault(visuals.surfaceElevated)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(78.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(baseColor, baseColor.copy(alpha = 0.65f))
                                            )
                                        )
                                        .clickable { onOpenGenre(genre.id) }
                                        .padding(14.dp)
                                        .testTag("home_genre_${genre.id}")
                                ) {
                                    Text(
                                        text = genre.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = OnArt.fg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.align(Alignment.BottomStart)
                                    )
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Más música para ti — deeper shelf from extended YouTube charts
        if (moreForYouCharts.isNotEmpty()) {
            item {
                SectionTitle(title = "Más música para ti")
                ShelfRow(items = moreForYouCharts) { yt ->
                    val idx = distinctHomeCharts.indexOfFirst { it.videoId == yt.videoId }.coerceAtLeast(0)
                    Column(
                        modifier = Modifier
                            .width(154.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onPlayYouTubeQueue(distinctHomeCharts, idx, "Más música para ti") }
                    ) {
                        RemoteCoverImage(
                            url = yt.thumbnailUrl,
                            highResVideoId = yt.videoId,
                            size = 154.dp,
                            radius = 16.dp,
                            contentDescription = yt.title
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(yt.title, style = MaterialTheme.typography.titleSmall, color = visuals.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(yt.channelTitle, style = MaterialTheme.typography.bodySmall, color = visuals.mutedForeground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Rich footer card
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp)
                    .clip(RoundedCornerShape(visuals.cardRadius.dp))
                    .background(visuals.surface)
                    .border(0.7.dp, visuals.border, RoundedCornerShape(visuals.cardRadius.dp))
                    .padding(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EssntLogo(size = 24.dp)
                    Text(
                        text = "VIBEATS",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = visuals.foreground
                    )
                }
                Text(
                    text = "Portadas en alta resolución, EXTREME MODE con procesamiento DSP real, letras sincronizadas con Traducción inteligente y reproducción en segundo plano sin interrupciones.",
                    style = MaterialTheme.typography.bodySmall,
                    color = visuals.mutedForeground
                )
            }
        }
    }
}
