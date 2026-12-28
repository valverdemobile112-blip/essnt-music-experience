package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.EssntUiState
import com.example.ui.theme.LocalEssntVisuals

/**
 * Wraps any track row with configurable Material 3 swipe gestures controlled from
 * Ajustes -> Gestos:
 * - Swipe right (StartToEnd): Play next ("Reproducir a continuación").
 * - Swipe left (EndToStart): Remove from playlist/queue when deletable, or add to playlist.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeTrackRow(
    state: EssntUiState,
    onSwipePlayNext: (() -> Unit)? = null,
    onSwipeRemove: (() -> Unit)? = null,
    onSwipeAddToPlaylist: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val visuals = LocalEssntVisuals.current
    val haptic = LocalHapticFeedback.current
    val enableRight = onSwipePlayNext != null && state.getSettingBool("gestos", "deslizarSiguiente")
    val leftActionRemove = onSwipeRemove != null && state.getSettingBool("gestos", "deslizarEliminar")
    val leftActionAdd = !leftActionRemove && onSwipeAddToPlaylist != null && state.getSettingBool("gestos", "deslizarEliminar")
    val enableLeft = leftActionRemove || leftActionAdd
    val useHaptics = state.getSettingBool("gestos", "hapticaGestos")

    if (!enableRight && !enableLeft) {
        Box(modifier = modifier) { content() }
        return
    }

    val currentRight by rememberUpdatedState(onSwipePlayNext)
    val currentRemove by rememberUpdatedState(onSwipeRemove)
    val currentAdd by rememberUpdatedState(onSwipeAddToPlaylist)
    val currentEnableRight by rememberUpdatedState(enableRight)
    val currentLeftRemove by rememberUpdatedState(leftActionRemove)
    val currentLeftAdd by rememberUpdatedState(leftActionAdd)
    val currentHaptic by rememberUpdatedState(useHaptics)

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { target ->
            when (target) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    if (currentEnableRight) {
                        if (currentHaptic) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        currentRight?.invoke()
                    }
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    when {
                        currentLeftRemove -> {
                            if (currentHaptic) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            currentRemove?.invoke()
                        }
                        currentLeftAdd -> {
                            if (currentHaptic) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            currentAdd?.invoke()
                        }
                    }
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = enableRight,
        enableDismissFromEndToStart = enableLeft,
        modifier = modifier,
        backgroundContent = {
            val dir = dismissState.dismissDirection
            val bgColor = when (dir) {
                SwipeToDismissBoxValue.StartToEnd -> visuals.accent.copy(alpha = 0.22f)
                SwipeToDismissBoxValue.EndToStart -> if (leftActionRemove) {
                    visuals.destructive.copy(alpha = 0.24f)
                } else {
                    visuals.foreground.copy(alpha = 0.14f)
                }
                else -> Color.Transparent
            }
            val fgColor = when (dir) {
                SwipeToDismissBoxValue.StartToEnd -> visuals.accent
                SwipeToDismissBoxValue.EndToStart -> if (leftActionRemove) visuals.destructive else visuals.foreground
                else -> visuals.foreground
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = when (dir) {
                    SwipeToDismissBoxValue.StartToEnd -> Arrangement.Start
                    SwipeToDismissBoxValue.EndToStart -> Arrangement.End
                    else -> Arrangement.SpaceBetween
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 3.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(bgColor)
                    .padding(horizontal = 18.dp)
            ) {
                if (dir == SwipeToDismissBoxValue.StartToEnd) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                        contentDescription = null,
                        tint = fgColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "A continuación",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = fgColor
                    )
                } else if (dir == SwipeToDismissBoxValue.EndToStart) {
                    Text(
                        text = if (leftActionRemove) "Eliminar" else "Añadir a lista",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = fgColor
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = if (leftActionRemove) Icons.Rounded.DeleteOutline else Icons.AutoMirrored.Rounded.PlaylistAdd,
                        contentDescription = null,
                        tint = fgColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    ) {
        content()
    }
}
