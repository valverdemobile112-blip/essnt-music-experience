package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LocalEssntVisuals
import com.example.ui.theme.PureWhite
import com.example.ui.theme.mixColor

/**
 * Advanced Liquid Glass surface: translucent frosted tint, subtle top specular sheen,
 * delicate refractive border, and soft ambient elevation shadow.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    strong: Boolean = false,
    navTranslucent: Boolean = false,
    elevation: Dp = 14.dp,
    tintOverride: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val visuals = LocalEssntVisuals.current
    val baseFill = tintOverride ?: when {
        navTranslucent -> visuals.navGlassFill
        strong -> visuals.glassFillStrong
        else -> visuals.glassFill
    }
    val shadowAmbient = if (visuals.isDark) Color.Black.copy(alpha = if (navTranslucent) 0.42f else 0.6f) else Color.Black.copy(alpha = 0.14f)
    val shadowSpot = if (visuals.isDark) Color.Black.copy(alpha = if (navTranslucent) 0.50f else 0.72f) else Color.Black.copy(alpha = 0.18f)

    val sheenBrush = Brush.linearGradient(
        colors = if (visuals.isDark || tintOverride != null) {
            listOf(
                Color.White.copy(alpha = (if (navTranslucent) 0.22f else 0.14f) * visuals.blurStrength),
                Color.White.copy(alpha = if (navTranslucent) 0.06f else 0.03f),
                Color.Transparent
            )
        } else {
            listOf(
                Color.White.copy(alpha = if (navTranslucent) 0.76f else 0.85f),
                Color.White.copy(alpha = if (navTranslucent) 0.24f else 0.30f),
                Color.White.copy(alpha = 0.08f)
            )
        },
        start = Offset(0f, 0f),
        end = Offset(0f, 260f)
    )

    val borderBrush = Brush.linearGradient(
        colors = if (visuals.isDark || tintOverride != null) {
            listOf(
                Color.White.copy(alpha = if (navTranslucent) 0.38f else 0.28f),
                Color.White.copy(alpha = if (navTranslucent) 0.14f else 0.10f),
                Color.White.copy(alpha = if (navTranslucent) 0.24f else 0.18f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.95f),
                Color.Black.copy(alpha = if (navTranslucent) 0.12f else 0.08f),
                Color.Black.copy(alpha = if (navTranslucent) 0.14f else 0.10f)
            )
        }
    )

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = shadowAmbient,
                spotColor = shadowSpot
            )
            .clip(shape)
            .background(baseFill)
            .drawWithContent {
                drawRect(brush = sheenBrush)
                drawContent()
            }
            .border(width = if (navTranslucent) 1.dp else 0.9.dp, brush = borderBrush, shape = shape),
        content = content
    )
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    tint: Color? = null
) {
    val visuals = LocalEssntVisuals.current
    LiquidGlassSurface(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = label }
            .clickable(onClick = onClick),
        shape = CircleShape,
        elevation = 8.dp
    ) {
        Box(modifier = Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint ?: visuals.foreground,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun ShimmerSkeleton(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp)
) {
    val visuals = LocalEssntVisuals.current
    val transition = rememberInfiniteTransition(label = "shimmer")
    val x by transition.animateFloat(
        initialValue = -240f,
        targetValue = 700f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerX"
    )
    val base = if (visuals.isDark) Color(0xFF1A1A1E) else Color(0xFFECECEF)
    val highlight = if (visuals.isDark) Color(0xFF2B2B31) else Color(0xFFF7F7F9)
    Spacer(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(base, highlight, base),
                    start = Offset(x, 0f),
                    end = Offset(x + 220f, 160f)
                )
            )
    )
}

@Composable
fun GlassPillBadge(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null
) {
    val visuals = LocalEssntVisuals.current
    val clickableMod = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    LiquidGlassSurface(
        modifier = clickableMod.height(48.dp),
        shape = RoundedCornerShape(24.dp),
        elevation = 6.dp
    ) {
        androidx.compose.foundation.layout.Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
            modifier = Modifier.height(48.dp).padding(horizontal = 16.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = visuals.foreground, modifier = Modifier.size(16.dp))
            }
            androidx.compose.material3.Text(
                text = text,
                style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                color = visuals.foreground
            )
        }
    }
}

/**
 * Floating Liquid Glass "bubble" dialog used for all push/pop-up menus
 * (3-dot track menus, profile menu, integrations, playlist picker, account switcher,
 * audio output, speed/sleep timer) instead of bottom sheets.
 */
@Composable
fun GlassBubbleDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    tintOverride: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val visuals = LocalEssntVisuals.current
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }

    val scale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.86f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "bubbleScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = 170),
        label = "bubbleAlpha"
    )

    val scrimColor = Color.Black.copy(alpha = (if (visuals.isDark || tintOverride != null) 0.56f else 0.34f) * alpha)

    val adaptedTint = tintOverride?.let { coverColor ->
        mixColor(coverColor, Color(0xFF0A0A0F), 0.36f).copy(alpha = 0.88f)
    }
    val bubbleVisuals = if (tintOverride != null) {
        val elevated = mixColor(tintOverride, Color.White, 0.16f).copy(alpha = 0.24f)
        visuals.copy(
            isDark = true,
            background = mixColor(tintOverride, Color(0xFF09090D), 0.55f),
            surface = mixColor(tintOverride, Color(0xFF0E0E13), 0.45f),
            surfaceElevated = elevated,
            foreground = PureWhite,
            mutedForeground = Color.White.copy(alpha = 0.74f),
            border = Color.White.copy(alpha = 0.18f),
            accent = PureWhite,
            accentForeground = Color(0xFF0D0D12),
            glassFill = adaptedTint ?: visuals.glassFill,
            glassFillStrong = adaptedTint ?: visuals.glassFillStrong
        )
    } else {
        visuals
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        CompositionLocalProvider(LocalEssntVisuals provides bubbleVisuals) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(scrimColor)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismissRequest
                    )
                    .padding(horizontal = 20.dp, vertical = 24.dp)
            ) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(32.dp),
                    strong = true,
                    elevation = 24.dp,
                    tintOverride = adaptedTint,
                    modifier = modifier
                        .fillMaxWidth()
                        .widthIn(max = 390.dp)
                        .scale(scale)
                        .alpha(alpha)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        content = content
                    )
                }
            }
        }
    }
}
