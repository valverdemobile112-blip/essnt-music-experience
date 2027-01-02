package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Catalog
import com.example.data.EssntUiState
import com.example.ui.theme.LocalEssntVisuals

@Composable
fun MiniPlayerBar(
    state: EssntUiState,
    onOpenPlayer: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val visuals = LocalEssntVisuals.current
    val ytTrack = state.activeYouTubeTrack
    val localTrack = if (state.isPureYouTubeSession) null else state.currentTrack
    if (ytTrack == null && localTrack == null) return

    val targetProgress = when {
        ytTrack != null && state.ytDuration > 0 -> (state.ytPosition.toFloat() / state.ytDuration).coerceIn(0f, 1f)
        localTrack != null && localTrack.duration > 0 -> (state.position.toFloat() / localTrack.duration).coerceIn(0f, 1f)
        else -> 0f
    }
    val progress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 450),
        label = "miniProgress"
    )
    val barHeight by animateDpAsState(
        targetValue = if (compact) 56.dp else 62.dp,
        animationSpec = tween(durationMillis = 220),
        label = "miniBarHeight"
    )
    val artSize = if (compact) 40.dp else 44.dp

    val title = if (localTrack != null) localTrack.title else ytTrack!!.title
    val subtitle = if (localTrack != null) Catalog.artistNames(localTrack) else ytTrack!!.channelTitle
    val isExplicit = localTrack?.explicit == true

    LiquidGlassSurface(
        shape = CircleShape,
        navTranslucent = true,
        elevation = if (compact) 14.dp else 18.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
            .clickable(onClick = onOpenPlayer)
            .testTag("mini_player_bar")
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(barHeight)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight)
                    .padding(start = if (compact) 8.dp else 10.dp, end = if (compact) 4.dp else 8.dp)
            ) {
                if (state.isPureYouTubeSession && ytTrack != null) {
                    RemoteCoverImage(
                        url = ytTrack.thumbnailUrl,
                        highResVideoId = ytTrack.videoId,
                        size = artSize,
                        radius = if (compact) 10.dp else 12.dp,
                        contentDescription = title
                    )
                } else if (localTrack != null) {
                    CoverImage(
                        resId = Catalog.coverResOf(localTrack),
                        size = artSize,
                        radius = if (compact) 10.dp else 12.dp,
                        contentDescription = title
                    )
                }
                Spacer(modifier = Modifier.width(if (compact) 10.dp else 12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (isExplicit && !compact) ExplicitBadge()
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = if (compact) 13.5.sp else 14.5.sp
                            ),
                            color = visuals.foreground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = if (compact) 11.5.sp else 12.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = visuals.foreground.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.testTag("mini_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (state.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (state.playing) "Pausar" else "Reproducir",
                        tint = visuals.foreground,
                        modifier = Modifier.size(if (compact) 28.dp else 30.dp)
                    )
                }
                if (!compact) {
                    IconButton(
                        onClick = onNext,
                        modifier = Modifier.testTag("mini_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Siguiente",
                            tint = visuals.foreground,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
            if (localTrack != null || state.ytDuration > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = if (compact) 22.dp else 26.dp)
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(visuals.foreground.copy(alpha = 0.14f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(2.dp)
                            .clip(CircleShape)
                            .background(visuals.accent.copy(alpha = 0.85f))
                    )
                }
            }
        }
    }
}
