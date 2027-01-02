package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SmartHomeContextSummary
import com.example.data.VibeHelloTransitionState
import com.example.ui.theme.LocalEssntVisuals

/**
 * Coherent motion design tokens for VIBEATS Deep Evolution surfaces.
 * Natural, immediate, zero excessive bounce or jank.
 */
object DeepMotionSpecs {
    val PressSpring = spring<Float>(dampingRatio = 0.78f, stiffness = 520f)
    val PanelEnterFade = fadeIn(tween(durationMillis = 190, easing = FastOutSlowInEasing))
    val PanelExitFade = fadeOut(tween(durationMillis = 140, easing = FastOutSlowInEasing))
    val PopoverEnter = PanelEnterFade + scaleIn(
        initialScale = 0.92f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMedium)
    ) + slideInVertically(tween(200, easing = FastOutSlowInEasing)) { -it / 10 }
    val PopoverExit = PanelExitFade + scaleOut(
        targetScale = 0.94f,
        animationSpec = tween(durationMillis = 130)
    ) + slideOutVertically(tween(130)) { -it / 12 }
}

/**
 * Isolated Deep Evolution optical glass container (white/black/pearl + soft rose accent).
 * Intentionally separate from LiquidGlass.kt so the 3 protected components
 * (Main Navigation Bar, Music Experience Cards, and VIBE FLAME) remain 100% untouched.
 */
@Composable
fun DeepGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    darkOverlay: Boolean = false,
    borderWidth: Dp = 0.85.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val visuals = LocalEssntVisuals.current
    val isDark = darkOverlay || visuals.isDark
    val fillColor = if (isDark) {
        Color(0xFF14151A).copy(alpha = 0.74f)
    } else {
        Color(0xFFFAFAFC).copy(alpha = 0.86f)
    }
    val edgeBrush = Brush.linearGradient(
        colors = if (isDark) {
            listOf(
                Color.White.copy(alpha = 0.34f),
                Color.White.copy(alpha = 0.10f),
                Color(0xFFF3B5C8).copy(alpha = 0.18f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.96f),
                Color.Black.copy(alpha = 0.08f),
                Color(0xFFD88CA6).copy(alpha = 0.18f)
            )
        }
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(fillColor)
            .drawWithContent {
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.White.copy(alpha = if (isDark) 0.14f else 0.65f),
                            0.45f to Color.Transparent,
                            1f to if (isDark) Color.White.copy(alpha = 0.03f) else Color.Black.copy(alpha = 0.025f)
                        )
                    )
                )
                drawContent()
                val strokePx = 0.85.dp.toPx()
                val inset = (size.width * 0.12f).coerceAtMost(22.dp.toPx())
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = if (isDark) 0.36f else 0.88f), Color.Transparent)
                    ),
                    start = Offset(inset, strokePx),
                    end = Offset((size.width - inset).coerceAtLeast(inset), strokePx),
                    strokeWidth = strokePx
                )
            }
            .border(width = borderWidth, brush = edgeBrush, shape = shape),
        content = content
    )
}

/**
 * Reusable floating popover / contextual menu surface with optical glass depth & motion.
 */
@Composable
fun DeepGlassPopoverMenu(
    visible: Boolean,
    modifier: Modifier = Modifier,
    darkOverlay: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = DeepMotionSpecs.PopoverEnter,
        exit = DeepMotionSpecs.PopoverExit,
        modifier = modifier
    ) {
        DeepGlassSurface(
            shape = RoundedCornerShape(24.dp),
            darkOverlay = darkOverlay
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                content = content
            )
        }
    }
}

/**
 * Reusable contextual panel container for Deep Evolution modules.
 */
@Composable
fun DeepGlassPanel(
    modifier: Modifier = Modifier,
    darkOverlay: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    DeepGlassSurface(
        shape = RoundedCornerShape(24.dp),
        darkOverlay = darkOverlay,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

/**
 * Tactile 48dp accessible Liquid Glass action chip with smooth press spring microinteraction.
 */
@Composable
fun DeepGlassActionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null
) {
    val visuals = LocalEssntVisuals.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = DeepMotionSpecs.PressSpring,
        label = "deepChipScale"
    )
    val bg = when {
        selected -> visuals.foreground
        visuals.isDark -> Color(0xFF1A1B22).copy(alpha = 0.78f)
        else -> Color(0xFFF6F6FA).copy(alpha = 0.90f)
    }
    val fg = if (selected) visuals.background else visuals.foreground
    val borderColor = if (selected) visuals.foreground else visuals.border.copy(alpha = 0.75f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(bg)
            .border(0.9.dp, borderColor, CircleShape)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            icon?.invoke()
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = fg,
                maxLines = 1
            )
        }
    }
}

/**
 * Real-data 16-band FFT spectrum visualizer.
 * Strictly renders ONLY when [isRealDataActive] is true (genuine Android Visualizer FFT
 * capture from local MediaPlayer audio). Never animates fake/random bars.
 */
@Composable
fun RealSpectrumVisualizer(
    bands: FloatArray,
    isRealDataActive: Boolean,
    modifier: Modifier = Modifier,
    barColor: Color = Color(0xFFF3B5C8),
    secondaryColor: Color = Color.White.copy(alpha = 0.9f)
) {
    if (!isRealDataActive || bands.isEmpty()) return
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp)
            .testTag("real_spectrum_visualizer")
    ) {
        val count = bands.size
        val gap = 3.dp.toPx()
        val totalGap = gap * (count - 1).coerceAtLeast(0)
        val barWidth = ((size.width - totalGap) / count).coerceAtLeast(2.dp.toPx())
        val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
        val brush = Brush.verticalGradient(listOf(secondaryColor, barColor))

        for (i in 0 until count) {
            val amp = bands[i].coerceIn(0f, 1f)
            val h = (size.height * amp).coerceAtLeast(2.5.dp.toPx())
            val x = i * (barWidth + gap)
            val y = size.height - h
            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, y),
                size = Size(barWidth, h),
                cornerRadius = radius
            )
        }
    }
}

/**
 * Subtle floating indicator shown ONLY during a real active VIBE HELLO audio crossfade.
 * Never animates artificially outside genuine dual-deck transitions.
 */
@Composable
fun VibeHelloTransitionBanner(
    transition: VibeHelloTransitionState?,
    modifier: Modifier = Modifier
) {
    val active = transition != null && transition.active
    AnimatedVisibility(
        visible = active,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
        modifier = modifier
    ) {
        if (transition != null) {
            DeepGlassSurface(
                shape = CircleShape,
                darkOverlay = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vibe_hello_transition_banner")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Transición VIBE HELLO",
                            tint = Color(0xFFF3B5C8),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "VIBE HELLO · ${transition.strategy.shortBadge}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            ),
                            color = Color.White,
                            maxLines = 1
                        )
                        Text(
                            text = transition.incomingTitle.ifBlank { transition.label },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(transition.progress.coerceIn(0f, 1f))
                                .height(2.5.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFFF3B5C8), Color.White)
                                    )
                                )
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact Smart Home contextual bar presenting strictly real recorded data:
 * continue-listening button when history exists, plus real top genre/artist/tracked minutes.
 */
@Composable
fun SmartHomeInsightsBar(
    summary: SmartHomeContextSummary,
    onContinueListening: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (summary.continueTrack == null && summary.trackedMinutes <= 0 && summary.topArtist == null) return
    val visuals = LocalEssntVisuals.current

    DeepGlassSurface(
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .testTag("smart_home_insights_bar")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                visuals.foreground.copy(alpha = 0.12f),
                                Color(0xFFF3B5C8).copy(alpha = 0.22f)
                            )
                        )
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = visuals.foreground,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.continueTrack?.let { "Seguir escuchando" } ?: "Tu ritmo real",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = visuals.foreground,
                    maxLines = 1
                )
                val subtitle = buildList {
                    summary.continueTrack?.title?.takeIf { it.isNotBlank() }?.let { add(it) }
                    summary.topGenre?.takeIf { it.isNotBlank() }?.let { add(it) }
                    if (summary.trackedMinutes > 0) add("${summary.trackedMinutes} min reales")
                }.joinToString(" · ")
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = visuals.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (summary.continueTrack != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(visuals.foreground)
                        .clickable(onClick = onContinueListening)
                        .testTag("smart_home_continue_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Continuar reproduciendo",
                        tint = visuals.background,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

/**
 * Compact instant suggestion chips inside SearchScreen backed by real history, artists, and genres.
 */
@Composable
fun SearchSmartSuggestionsRow(
    suggestions: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (suggestions.isEmpty()) return
    val visuals = LocalEssntVisuals.current
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.testTag("search_smart_suggestions_row")
    ) {
        items(suggestions, key = { "smart-sug-$it" }) { label ->
            DeepGlassActionChip(
                label = label,
                selected = false,
                onClick = { onSelect(label) },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = visuals.mutedForeground,
                        modifier = Modifier.size(15.dp)
                    )
                }
            )
        }
    }
}
