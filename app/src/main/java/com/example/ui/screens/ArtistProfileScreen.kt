package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PeopleOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ArtistAlbumItem
import com.example.data.EssntUiState
import com.example.data.YouTubeApi
import com.example.data.YouTubeTrack
import com.example.ui.components.GlassIconButton
import com.example.ui.components.RemoteCoverImage
import com.example.ui.components.SectionTitle
import com.example.ui.components.SwipeTrackRow
import com.example.ui.components.YouTubeTrackRow
import com.example.ui.components.rememberRemoteBitmap
import com.example.ui.theme.LocalEssntVisuals
import com.example.ui.theme.OnArt

@Composable
fun ArtistProfileScreen(
    artistName: String,
    state: EssntUiState,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onLoadProfile: (String, Boolean) -> Unit,
    onToggleFollow: (String) -> Unit,
    onPlayYouTubeQueue: (List<YouTubeTrack>, Int, String) -> Unit,
    onPlayAlbum: (ArtistAlbumItem) -> Unit,
    onFetchLyricsForYouTube: (String, String) -> Unit,
    onOpenYouTubeTrackMenu: (YouTubeTrack) -> Unit,
    onOpenYouTubePlaylistPicker: (YouTubeTrack) -> Unit = {},
    onPlayYouTubeNext: (YouTubeTrack) -> Unit = {}
) {
    BackHandler { onBack() }
    val visuals = LocalEssntVisuals.current
    val context = LocalContext.current

    LaunchedEffect(artistName) {
        onLoadProfile(artistName, false)
    }

    val profile = state.artistProfile?.takeIf {
        it.name.equals(artistName, ignoreCase = true) ||
            it.name.contains(artistName, ignoreCase = true) ||
            artistName.contains(it.name, ignoreCase = true)
    } ?: state.artistProfile?.takeIf { !state.artistProfileLoading }

    val displayName = profile?.name ?: artistName
    val isFollowing = state.followedArtists.any {
        it.equals(displayName, ignoreCase = true) || it.equals(artistName, ignoreCase = true)
    }

    val bannerBmp = rememberRemoteBitmap(url = profile?.bannerUrl)
    val avatarBmp = rememberRemoteBitmap(url = profile?.avatarUrl)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(visuals.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding)
        ) {
            // Full-bleed top banner spanning the entire width with overlapping circular profile photo
            item {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(visuals.surfaceElevated, visuals.background)
                                )
                            )
                    ) {
                        if (bannerBmp != null) {
                            Image(
                                bitmap = bannerBmp.asImageBitmap(),
                                contentDescription = "Banner de $displayName",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (profile?.avatarUrl != null && avatarBmp != null) {
                            Image(
                                bitmap = avatarBmp.asImageBitmap(),
                                contentDescription = "Fondo de $displayName",
                                contentScale = ContentScale.Crop,
                                alpha = 0.5f,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Subtle top scrim for floating back button readability
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                                .align(Alignment.TopCenter)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Black.copy(alpha = 0.52f), Color.Transparent)
                                    )
                                )
                        )

                        // Bottom gradient merging banner smoothly into background
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            visuals.background.copy(alpha = 0.72f),
                                            visuals.background
                                        )
                                    )
                                )
                        )
                    }

                    // Overlapping circular avatar + artist header anchored at bottom edge of banner
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 200.dp, start = 20.dp, end = 20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(CircleShape)
                                    .background(visuals.surfaceElevated)
                                    .border(3.dp, visuals.background, CircleShape)
                            ) {
                                if (avatarBmp != null) {
                                    Image(
                                        bitmap = avatarBmp.asImageBitmap(),
                                        contentDescription = "Foto de perfil de $displayName",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = displayName,
                                        tint = visuals.mutedForeground,
                                        modifier = Modifier.size(44.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(bottom = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (!profile?.genre.isNullOrBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(visuals.surfaceElevated)
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = profile!!.genre!!.uppercase(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.8.sp
                                            ),
                                            color = visuals.foreground,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 32.sp
                                    ),
                                    color = visuals.foreground,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Real stats row (YouTube subscribers, albums count, top songs count)
                        if (profile != null) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (!profile.subscribersLabel.isNullOrBlank()) {
                                    ArtistStatChip(
                                        icon = Icons.Rounded.PeopleOutline,
                                        label = profile.subscribersLabel,
                                        modifier = Modifier.weight(1.35f, fill = false)
                                    )
                                }
                                if (profile.albums.isNotEmpty()) {
                                    ArtistStatChip(
                                        icon = Icons.Rounded.Album,
                                        label = "${profile.albums.size} álbumes"
                                    )
                                }
                                if (profile.topTracks.isNotEmpty()) {
                                    ArtistStatChip(
                                        icon = Icons.Rounded.MusicNote,
                                        label = "${profile.topTracks.size} pistas"
                                    )
                                }
                            }
                        }

                        // Action row: Follow / Shuffle / Play
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(CircleShape)
                                    .background(if (isFollowing) visuals.surfaceElevated else Color.Transparent)
                                    .border(
                                        1.dp,
                                        if (isFollowing) visuals.border else visuals.foreground,
                                        CircleShape
                                    )
                                    .clickable { onToggleFollow(displayName) }
                                    .padding(horizontal = 22.dp)
                                    .testTag("artist_follow_button")
                            ) {
                                Icon(
                                    imageVector = if (isFollowing) Icons.Rounded.Check else Icons.Rounded.PersonAdd,
                                    contentDescription = if (isFollowing) "Siguiendo a $displayName" else "Seguir a $displayName",
                                    tint = visuals.foreground,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isFollowing) "Siguiendo" else "Seguir",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = visuals.foreground
                                )
                            }

                            Spacer(modifier = Modifier.weight(1f))

                            if (profile != null && profile.topTracks.isNotEmpty()) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(visuals.surfaceElevated)
                                        .border(0.7.dp, visuals.border, CircleShape)
                                        .clickable {
                                            val shuffled = profile.topTracks.shuffled()
                                            onPlayYouTubeQueue(shuffled, 0, displayName)
                                        }
                                        .testTag("artist_shuffle_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shuffle,
                                        contentDescription = "Reproducir en aleatorio",
                                        tint = visuals.foreground,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(visuals.foreground)
                                        .clickable {
                                            onPlayYouTubeQueue(profile.topTracks, 0, displayName)
                                        }
                                        .testTag("artist_play_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Reproducir $displayName",
                                        tint = visuals.background,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Loading / error feedback
            if (state.artistProfileLoading && profile == null) {
                item {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 64.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = visuals.foreground,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                text = "Cargando perfil real de $artistName…",
                                style = MaterialTheme.typography.bodySmall,
                                color = visuals.mutedForeground
                            )
                        }
                    }
                }
            } else if (state.artistProfileError != null && profile == null) {
                item {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 36.dp)
                            .clip(RoundedCornerShape(visuals.cardRadius.dp))
                            .background(visuals.surface)
                            .border(0.7.dp, visuals.border, RoundedCornerShape(visuals.cardRadius.dp))
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "No se pudo cargar el perfil",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = visuals.foreground
                        )
                        Text(
                            text = state.artistProfileError,
                            style = MaterialTheme.typography.bodySmall,
                            color = visuals.mutedForeground
                        )
                        Button(
                            onClick = { onLoadProfile(artistName, true) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = visuals.foreground,
                                contentColor = visuals.background
                            ),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reintentar")
                        }
                    }
                }
            }

            if (profile != null) {
                // Ranked popular songs
                if (profile.topTracks.isNotEmpty()) {
                    item {
                        SectionTitle(title = "Populares")
                    }
                    itemsIndexed(
                        items = profile.topTracks.take(12),
                        key = { _, t -> "artist-top-${t.videoId}" }
                    ) { i, yt ->
                        SwipeTrackRow(
                            state = state,
                            onSwipePlayNext = { onPlayYouTubeNext(yt) },
                            onSwipeAddToPlaylist = { onOpenYouTubePlaylistPicker(yt) }
                        ) {
                            YouTubeTrackRow(
                                track = yt,
                                rank = i + 1,
                                isCurrent = state.isPureYouTubeSession && state.activeYouTubeTrack?.videoId == yt.videoId,
                                onClick = { onPlayYouTubeQueue(profile.topTracks, i, displayName) },
                                onLyrics = {
                                    val (a, t) = YouTubeApi.extractArtistAndTitle(yt.title, yt.channelTitle)
                                    onFetchLyricsForYouTube(t, a)
                                },
                                onMore = { onOpenYouTubeTrackMenu(yt) },
                                onOpenExternal = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(yt.url)))
                                    }
                                }
                            )
                        }
                    }
                }

                // Official discography from iTunes Search API
                if (profile.albums.isNotEmpty()) {
                    item {
                        SectionTitle(title = "Álbumes y sencillos")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(profile.albums, key = { it.id }) { album ->
                                val isLoadingAlbum = state.artistAlbumLoadingId == album.id
                                Column(
                                    modifier = Modifier
                                        .width(156.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(enabled = !isLoadingAlbum) { onPlayAlbum(album) }
                                        .testTag("artist_album_${album.id}")
                                ) {
                                    Box(modifier = Modifier.size(156.dp)) {
                                        RemoteCoverImage(
                                            url = album.coverUrl,
                                            size = 156.dp,
                                            radius = 16.dp,
                                            contentDescription = album.title
                                        )
                                        if (isLoadingAlbum) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(Color.Black.copy(alpha = 0.56f))
                                            ) {
                                                CircularProgressIndicator(
                                                    color = OnArt.fg,
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = album.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = visuals.foreground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val metaText = buildList {
                                        if (album.year.isNotBlank()) add(album.year)
                                        if (album.trackCount > 0) add("${album.trackCount} pistas")
                                    }.joinToString(" · ")
                                    if (metaText.isNotBlank()) {
                                        Text(
                                            text = metaText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = visuals.mutedForeground,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Channel bio
                if (!profile.bio.isNullOrBlank()) {
                    item {
                        SectionTitle(title = "Acerca de $displayName")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .clip(RoundedCornerShape(visuals.cardRadius.dp))
                                .background(visuals.surface)
                                .border(0.7.dp, visuals.border, RoundedCornerShape(visuals.cardRadius.dp))
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = profile.bio,
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                color = visuals.mutedForeground,
                                maxLines = 10,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Datos obtenidos en vivo de YouTube y catálogo oficial de álbumes.",
                                style = MaterialTheme.typography.labelSmall,
                                color = visuals.mutedForeground.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }

        // Floating back button over banner
        Box(
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            GlassIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                label = "Atrás",
                onClick = onBack,
                modifier = Modifier.testTag("artist_back_button")
            )
        }
    }
}

@Composable
private fun ArtistStatChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    val visuals = LocalEssntVisuals.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .clip(CircleShape)
            .background(visuals.surface)
            .border(0.7.dp, visuals.border, CircleShape)
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = visuals.mutedForeground,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = visuals.foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
