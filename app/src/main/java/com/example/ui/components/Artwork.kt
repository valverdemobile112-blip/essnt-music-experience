package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Album
import com.example.data.Artist
import com.example.data.Catalog
import com.example.data.Playlist
import com.example.data.Track
import com.example.ui.theme.LocalEssntVisuals
import com.example.ui.theme.OnArt
import kotlinx.coroutines.delay

@Composable
fun CoverImage(
    resId: Int,
    size: Dp,
    radius: Dp = 12.dp,
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = resId),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
    )
}

@Composable
fun MosaicCover(
    tracks: List<Track>,
    modifier: Modifier = Modifier,
    size: Dp? = null,
    radius: Dp = 14.dp
) {
    val visuals = LocalEssntVisuals.current
    val baseMod = if (size != null) modifier.size(size) else modifier
    val distinctCovers = tracks.map { Catalog.coverResOf(it) }.distinct().take(4)

    Box(
        modifier = baseMod
            .clip(RoundedCornerShape(radius))
            .background(visuals.surfaceElevated)
    ) {
        when {
            distinctCovers.isEmpty() -> {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = visuals.mutedForeground,
                    modifier = Modifier.size(32.dp).align(Alignment.Center)
                )
            }
            distinctCovers.size < 4 -> {
                Image(
                    painter = painterResource(id = distinctCovers.first()),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.weight(1f)) {
                        Image(
                            painter = painterResource(id = distinctCovers[0]),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.weight(1f).fillMaxSize()
                        )
                        Image(
                            painter = painterResource(id = distinctCovers[1]),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.weight(1f).fillMaxSize()
                        )
                    }
                    Row(modifier = Modifier.weight(1f)) {
                        Image(
                            painter = painterResource(id = distinctCovers[2]),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.weight(1f).fillMaxSize()
                        )
                        Image(
                            painter = painterResource(id = distinctCovers[3]),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.weight(1f).fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExplicitBadge(onArt: Boolean = false) {
    val visuals = LocalEssntVisuals.current
    val bg = if (onArt) OnArt.faint else visuals.mutedForeground.copy(alpha = 0.85f)
    val fg = if (onArt) OnArt.deep else visuals.background
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(16.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
    ) {
        Text(
            text = "E",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            lineHeight = 12.sp
        )
    }
}

@Composable
fun StarBounceButton(
    liked: Boolean,
    onClick: () -> Unit,
    onArt: Boolean = true
) {
    var popped by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (popped) 1.24f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "starScale"
    )
    LaunchedEffect(popped) {
        if (popped) {
            delay(160)
            popped = false
        }
    }
    IconButton(
        onClick = {
            popped = true
            onClick()
        },
        modifier = Modifier
            .scale(scale)
            .clip(CircleShape)
            .background(if (onArt && liked) OnArt.faint else if (onArt) OnArt.fill else Color.Transparent)
            .testTag("favorite_toggle_button")
    ) {
        Icon(
            imageVector = if (liked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
            contentDescription = if (liked) "Quitar de favoritas" else "Guardar en favoritas",
            tint = if (onArt) OnArt.fg else LocalEssntVisuals.current.foreground,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun SectionTitle(
    title: String,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val visuals = LocalEssntVisuals.current
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 28.dp, bottom = 12.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = visuals.foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (action != null && onAction != null) {
            Box(
                contentAlignment = Alignment.CenterEnd,
                modifier = Modifier
                    .height(48.dp)
                    .clickable(onClick = onAction)
                    .padding(start = 12.dp)
            ) {
                Text(
                    text = action,
                    style = MaterialTheme.typography.labelLarge,
                    color = visuals.mutedForeground
                )
            }
        }
    }
}

@Composable
fun TrackRow(
    track: Track,
    isCurrent: Boolean = false,
    showDuration: Boolean = false,
    rank: Int? = null,
    trailingText: String? = null,
    onClick: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visuals = LocalEssntVisuals.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .testTag("track_row_${track.id}")
    ) {
        if (rank != null) {
            Text(
                text = rank.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = visuals.mutedForeground,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(26.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Box {
            CoverImage(resId = Catalog.coverResOf(track), size = 52.dp, radius = 10.dp)
            if (isCurrent) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Reproduciendo",
                        tint = OnArt.fg,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (track.explicit) ExplicitBadge()
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (isCurrent) visuals.accent else visuals.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = Catalog.artistNames(track),
                style = MaterialTheme.typography.bodyMedium,
                color = visuals.mutedForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showDuration) {
            Text(
                text = Catalog.formatTime(track.duration),
                style = MaterialTheme.typography.bodySmall,
                color = visuals.mutedForeground,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
        if (trailingText != null) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.bodySmall,
                color = visuals.mutedForeground,
                modifier = Modifier.padding(start = 8.dp)
            )
        } else {
            IconButton(
                onClick = onMore,
                modifier = Modifier.testTag("track_more_${track.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = "Más opciones de ${track.title}",
                    tint = visuals.mutedForeground,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun AlbumTile(
    album: Album,
    onClick: () -> Unit,
    width: Dp = 154.dp
) {
    val visuals = LocalEssntVisuals.current
    Column(
        modifier = Modifier
            .width(width)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(bottom = 4.dp)
    ) {
        CoverImage(resId = album.coverRes, size = width, radius = 16.dp)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = album.title,
            style = MaterialTheme.typography.titleSmall,
            color = visuals.foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${Catalog.getArtist(album.artistId)?.name ?: ""} · ${album.year}",
            style = MaterialTheme.typography.bodySmall,
            color = visuals.mutedForeground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PlaylistTile(
    playlist: Playlist,
    localTracks: List<Track>,
    onClick: () -> Unit,
    width: Dp = 154.dp,
    isDownloaded: Boolean = false,
    onMore: (() -> Unit)? = null
) {
    val visuals = LocalEssntVisuals.current
    val tracks = playlist.trackIds.mapNotNull { Catalog.getTrack(it, localTracks) }
    val totalCount = tracks.size + playlist.ytTracks.size
    Column(
        modifier = Modifier
            .width(width)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(bottom = 4.dp)
    ) {
        Box(modifier = Modifier.size(width)) {
            if (tracks.isEmpty() && playlist.ytTracks.isNotEmpty()) {
                RemoteCoverImage(
                    url = playlist.ytTracks.first().thumbnailUrl,
                    highResVideoId = playlist.ytTracks.first().videoId,
                    size = width,
                    radius = 16.dp,
                    contentDescription = playlist.title
                )
            } else {
                MosaicCover(tracks = tracks, size = width, radius = 16.dp)
            }
            if (isDownloaded) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.72f))
                ) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Rounded.DownloadDone,
                        contentDescription = "Descargada",
                        tint = OnArt.fg,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = visuals.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${playlist.owner} · $totalCount ${if (totalCount == 1) "pista" else "pistas"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = visuals.mutedForeground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onMore != null) {
                androidx.compose.material3.IconButton(
                    onClick = onMore,
                    modifier = Modifier.testTag("playlist_tile_more_${playlist.id}")
                ) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Rounded.MoreVert,
                        contentDescription = "Opciones de ${playlist.title}",
                        tint = visuals.mutedForeground,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ArtistTile(
    artist: Artist,
    onClick: () -> Unit,
    width: Dp = 112.dp
) {
    val visuals = LocalEssntVisuals.current
    val coverRes = Catalog.getAlbum(artist.albumId)?.coverRes ?: com.example.R.drawable.cover_grafito
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(width)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        CoverImage(resId = coverRes, size = width, radius = width / 2)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = artist.name,
            style = MaterialTheme.typography.titleSmall,
            color = visuals.foreground,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun NavRow(
    label: String,
    icon: ImageVector? = null,
    value: String? = null,
    last: Boolean = false,
    onClick: () -> Unit
) {
    val visuals = LocalEssntVisuals.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(horizontal = 20.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = visuals.foreground,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = visuals.foreground,
                modifier = Modifier.weight(1f)
            )
            if (value != null) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = visuals.mutedForeground,
                    modifier = Modifier.padding(end = 6.dp)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = visuals.mutedForeground,
                modifier = Modifier.size(20.dp)
            )
        }
        if (!last) {
            HorizontalDivider(
                thickness = 0.6.dp,
                color = visuals.border,
                modifier = Modifier.padding(start = if (icon != null) 58.dp else 20.dp, end = 20.dp)
            )
        }
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val visuals = LocalEssntVisuals.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(visuals.surfaceElevated)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = visuals.mutedForeground,
                modifier = Modifier.size(32.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = visuals.foreground,
            textAlign = TextAlign.Center
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = visuals.mutedForeground,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onAction,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = visuals.accent,
                    contentColor = visuals.accentForeground
                ),
                modifier = Modifier.height(48.dp)
            ) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun <T> ShelfRow(
    items: List<T>,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp),
    spacing: Dp = 14.dp,
    itemContent: @Composable (T) -> Unit
) {
    LazyRow(
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(spacing)
    ) {
        items(items) { item ->
            itemContent(item)
        }
    }
}
