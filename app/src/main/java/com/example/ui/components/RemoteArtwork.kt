package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.YouTubeTrack
import com.example.ui.theme.LocalEssntVisuals
import com.example.ui.theme.OnArt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

private val sharedImageCache = object : LinkedHashMap<String, Bitmap>(48, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>?): Boolean = size > 96
}

private fun decodeSampledStream(input: InputStream, maxDimPx: Int): Bitmap? {
    val buffer = ByteArrayOutputStream(16 * 1024)
    val chunk = ByteArray(8192)
    var total = 0
    val maxBytes = 5 * 1024 * 1024
    while (true) {
        val read = input.read(chunk)
        if (read <= 0) break
        total += read
        if (total > maxBytes) return null
        buffer.write(chunk, 0, read)
    }
    val bytes = buffer.toByteArray()
    if (bytes.isEmpty()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    var inSample = 1
    val largest = maxOf(bounds.outWidth, bounds.outHeight)
    if (largest > maxDimPx && maxDimPx > 0) {
        var half = largest / 2
        while (half / inSample >= maxDimPx) {
            inSample *= 2
        }
    }
    val opts = BitmapFactory.Options().apply {
        inSampleSize = inSample.coerceAtLeast(1)
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
}

@Composable
fun rememberRemoteBitmap(
    url: String?,
    highResVideoId: String? = null,
    @Suppress("UNUSED_PARAMETER") trackTitle: String? = null,
    @Suppress("UNUSED_PARAMETER") artistName: String? = null
): Bitmap? {
    val key = highResVideoId ?: url
    val cachedInitial = remember(key) {
        if (key == null) null else synchronized(sharedImageCache) { sharedImageCache[key] }
    }
    val bitmap by produceState<Bitmap?>(
        initialValue = cachedInitial,
        key1 = key,
        key2 = url
    ) {
        if (key == null) {
            value = null
            return@produceState
        }
        synchronized(sharedImageCache) { sharedImageCache[key] }?.let {
            value = it
            return@produceState
        }

        val candidates = buildList {
            if (!highResVideoId.isNullOrBlank()) {
                add("https://i.ytimg.com/vi/$highResVideoId/maxresdefault.jpg")
                add("https://i.ytimg.com/vi/$highResVideoId/sddefault.jpg")
                add("https://i.ytimg.com/vi/$highResVideoId/hqdefault.jpg")
                add("https://i.ytimg.com/vi/$highResVideoId/mqdefault.jpg")
            }
            if (!url.isNullOrBlank()) add(url)
        }.distinct()

        val loaded = withContext(Dispatchers.IO) {
            for ((index, candidate) in candidates.withIndex()) {
                val bmp = runCatching {
                    val conn = (URL(candidate).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 5500
                        readTimeout = 5500
                        instanceFollowRedirects = true
                        setRequestProperty(
                            "User-Agent",
                            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Mobile Safari/537.36"
                        )
                    }
                    try {
                        if (conn.responseCode in 200..299) {
                            conn.inputStream.use { decodeSampledStream(it, maxDimPx = 960) }
                        } else null
                    } finally {
                        conn.disconnect()
                    }
                }.getOrNull()
                val isYtThumb = candidate.contains("ytimg.com")
                val isPlaceholderThumb = isYtThumb && index < candidates.lastIndex && bmp != null && bmp.width < 200
                if (bmp != null && !isPlaceholderThumb) {
                    return@withContext bmp
                }
            }
            null
        }
        if (loaded != null) {
            synchronized(sharedImageCache) { sharedImageCache[key] = loaded }
            value = loaded
        }
    }
    return bitmap
}

@Composable
fun RemoteCoverImage(
    url: String?,
    size: Dp? = null,
    radius: Dp = 12.dp,
    highResVideoId: String? = null,
    trackTitle: String? = null,
    artistName: String? = null,
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    val visuals = LocalEssntVisuals.current
    val bmp = rememberRemoteBitmap(
        url = url,
        highResVideoId = highResVideoId,
        trackTitle = trackTitle,
        artistName = artistName
    )
    val sizedMod = if (size != null) modifier.size(size) else modifier

    Box(
        contentAlignment = Alignment.Center,
        modifier = sizedMod
            .clip(RoundedCornerShape(radius))
            .background(visuals.surfaceElevated)
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = contentDescription,
                tint = visuals.mutedForeground.copy(alpha = 0.6f),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun YouTubeTrackRow(
    track: YouTubeTrack,
    isCurrent: Boolean = false,
    rank: Int? = null,
    trailingText: String? = null,
    onClick: () -> Unit,
    onLyrics: (() -> Unit)? = null,
    onOpenExternal: (() -> Unit)? = null,
    onMore: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val visuals = LocalEssntVisuals.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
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
            RemoteCoverImage(
                url = track.thumbnailUrl,
                highResVideoId = track.videoId,
                size = 54.dp,
                radius = 12.dp,
                contentDescription = track.title
            )
            if (isCurrent) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.48f))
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
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = if (isCurrent) visuals.accent else visuals.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.channelTitle,
                style = MaterialTheme.typography.bodySmall,
                color = visuals.mutedForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingText != null) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelSmall,
                color = visuals.mutedForeground,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
        if (onLyrics != null) {
            IconButton(onClick = onLyrics) {
                Icon(
                    imageVector = Icons.Rounded.Lyrics,
                    contentDescription = "Ver letra en LRCLIB",
                    tint = visuals.foreground,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (onMore != null) {
            IconButton(onClick = onMore) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = "Más opciones de ${track.title}",
                    tint = visuals.mutedForeground,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else if (onOpenExternal != null) {
            IconButton(onClick = onOpenExternal) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Abrir en YouTube",
                    tint = visuals.mutedForeground,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
