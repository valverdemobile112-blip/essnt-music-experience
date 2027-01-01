package com.example.vibeflame

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders 12 DISTINCT volumetric 3D flame sculptures — each level has its own geometry,
 * silhouette, secondary tongues/wisps, inner glowing core, specular glass reflection,
 * contact shadow, floating embers, and high-tier orbital rings/crown halo.
 */
@Composable
fun VibeFlame3DIcon(
    level: VibeFlameLevel,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    unlocked: Boolean = true,
    animated: Boolean = true,
    contentDescription: String? = "Llama ${level.displayName} nivel ${level.number}"
) {
    val transition = rememberInfiniteTransition(label = "vibe_flame_${level.number}")
    val pulse = if (animated) {
        val v by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900 + level.number * 70, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse"
        )
        v
    } else 0.5f

    val orbit = if (animated && level.number >= 8) {
        val v by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7200 - (level.number - 8) * 600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbit"
        )
        v
    } else 24f

    val sway = (pulse - 0.5f) * 2f // -1..1
    val outerPath = remember { Path() }
    val midPath = remember { Path() }
    val corePath = remember { Path() }
    val glossPath = remember { Path() }
    val wingPath = remember { Path() }

    Canvas(
        modifier = modifier
            .size(size)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else Modifier
            )
    ) {
        val w = this.size.width
        val h = this.size.height
        val alphaMul = if (unlocked) 1f else 0.34f
        val primary = if (unlocked) level.primaryColor else Color(0xFF9E9E9E)
        val secondary = if (unlocked) level.secondaryColor else Color(0xFF424242)
        val accent = if (unlocked) level.accentColor else Color(0xFFE0E0E0)

        // Contact shadow beneath flame base
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (unlocked) secondary else Color.Black).copy(alpha = 0.45f * alphaMul),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.90f),
                radius = w * 0.34f
            ),
            topLeft = Offset(w * 0.16f, h * 0.84f),
            size = Size(w * 0.68f, h * 0.12f)
        )

        // Ambient 3D volumetric glow behind sculpture
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primary.copy(alpha = (0.34f + pulse * 0.16f) * alphaMul),
                    secondary.copy(alpha = (0.14f + pulse * 0.06f) * alphaMul),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.56f),
                radius = w * (0.48f + pulse * 0.05f)
            ),
            radius = w * 0.52f,
            center = Offset(w * 0.5f, h * 0.56f)
        )

        // Back orbital ring for Tier 9+ (FÉNIX, CÓSMICA, SUPREMA, LEGENDARIA)
        if (level.number >= 9) {
            drawBackOrbital(w, h, orbit, primary, accent, secondary, alphaMul, level.number)
        }

        // Level-specific back wings / secondary tongues
        when (level) {
            VibeFlameLevel.CHISPA -> Unit // Pure compact teardrop spark
            VibeFlameLevel.BRASA -> drawSideEmberTongue(wingPath, w, h, -1f, sway, secondary, primary, alphaMul, 0.24f)
            VibeFlameLevel.LLAMA -> {
                drawSideEmberTongue(wingPath, w, h, -1f, sway, secondary, primary, alphaMul, 0.32f)
                drawSideEmberTongue(wingPath, w, h, 1f, -sway, secondary, primary, alphaMul, 0.26f)
            }
            VibeFlameLevel.FOGATA -> {
                drawWideCampfireWings(wingPath, w, h, sway, secondary, primary, alphaMul)
            }
            VibeFlameLevel.INCENDIO -> {
                drawSpireTongues(wingPath, w, h, sway, secondary, primary, alphaMul, 3)
            }
            VibeFlameLevel.INFERNO -> {
                drawSpiralHornWisps(wingPath, w, h, sway, secondary, primary, accent, alphaMul)
            }
            VibeFlameLevel.FUEGO_ETERNO -> {
                drawEternalRibbonWings(wingPath, w, h, sway, secondary, primary, accent, alphaMul)
            }
            VibeFlameLevel.SOLAR -> {
                drawSolarCoronaRays(w, h, orbit, primary, accent, alphaMul)
            }
            VibeFlameLevel.FENIX -> {
                drawPhoenixWings(wingPath, w, h, sway, secondary, primary, accent, alphaMul)
            }
            VibeFlameLevel.COSMICA -> {
                drawCosmicNebulaArcs(w, h, orbit, primary, secondary, accent, alphaMul)
            }
            VibeFlameLevel.SUPREMA -> {
                drawPlatinumHaloWings(wingPath, w, h, sway, primary, secondary, accent, alphaMul)
            }
            VibeFlameLevel.LEGENDARIA -> {
                drawLegendaryAura(w, h, orbit, primary, secondary, accent, alphaMul)
                drawPhoenixWings(wingPath, w, h, sway, secondary, primary, accent, alphaMul)
            }
        }

        // Main outer 3D sculptural body (unique silhouette per level!)
        buildOuterSilhouette(outerPath, level, w, h, sway)
        val bodyBrush = if (level == VibeFlameLevel.LEGENDARIA && unlocked) {
            Brush.linearGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF00E5FF),
                    0.28f to Color(0xFFFF4081),
                    0.62f to Color(0xFFFFD700),
                    1.0f to Color(0xFFFFE57F)
                ),
                start = Offset(w * 0.20f, h * 0.12f),
                end = Offset(w * 0.80f, h * 0.90f)
            )
        } else {
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to accent.copy(alpha = 0.95f * alphaMul),
                    0.26f to primary.copy(alpha = alphaMul),
                    0.78f to secondary.copy(alpha = alphaMul),
                    1.0f to secondary.copy(alpha = 0.92f * alphaMul)
                ),
                startY = h * 0.08f,
                endY = h * 0.90f
            )
        }
        drawPath(path = outerPath, brush = bodyBrush)

        // Subtle rim edge highlight for 3D glass thickness
        drawPath(
            path = outerPath,
            color = accent.copy(alpha = 0.55f * alphaMul),
            style = Stroke(width = w * 0.018f, cap = StrokeCap.Round)
        )

        // Mid volumetric layer (recessed inner flame sculpture)
        buildMidSilhouette(midPath, level, w, h, sway)
        val midBrush = if (level == VibeFlameLevel.LEGENDARIA && unlocked) {
            Brush.verticalGradient(
                colors = listOf(Color(0xFFFFF8E1), Color(0xFFFFD700), Color(0xFFFF4081)),
                startY = h * 0.24f,
                endY = h * 0.86f
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.90f * alphaMul),
                    accent.copy(alpha = 0.90f * alphaMul),
                    primary.copy(alpha = 0.85f * alphaMul)
                ),
                startY = h * 0.28f,
                endY = h * 0.86f
            )
        }
        drawPath(path = midPath, brush = midBrush)

        // Bright glowing 3D inner core
        buildCoreSilhouette(corePath, level, w, h, sway, pulse)
        drawPath(
            path = corePath,
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.98f * alphaMul),
                    accent.copy(alpha = 0.86f * alphaMul),
                    primary.copy(alpha = 0.25f * alphaMul),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.72f),
                radius = w * (0.24f + pulse * 0.03f)
            )
        )

        // Specular curved glass highlight on left flank (creates glossy 3D look from reference)
        buildGlossHighlight(glossPath, w, h, level)
        drawPath(
            path = glossPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.72f * alphaMul),
                    Color.White.copy(alpha = 0.08f * alphaMul)
                ),
                start = Offset(w * 0.30f, h * 0.34f),
                end = Offset(w * 0.44f, h * 0.72f)
            )
        )

        // Floating embers / sparks scaling with progression tier
        if (unlocked) {
            drawFloatingEmbers(w, h, pulse, level, primary, accent)
        }

        // Front orbital ring + crown jewel for high levels
        if (level.number >= 9) {
            drawFrontOrbital(w, h, orbit, primary, accent, secondary, alphaMul, level.number)
        }
        if (level == VibeFlameLevel.LEGENDARIA && unlocked) {
            drawCrownSparkle(w, h, pulse)
        }
    }
}

private fun buildOuterSilhouette(path: Path, level: VibeFlameLevel, w: Float, h: Float, sway: Float) {
    path.reset()
    val sw = sway * w * 0.022f
    when (level) {
        VibeFlameLevel.CHISPA -> {
            // Compact rounded teardrop spark
            path.moveTo(w * 0.50f + sw * 0.6f, h * 0.22f)
            path.cubicTo(w * 0.62f, h * 0.38f, w * 0.74f, h * 0.54f, w * 0.71f, h * 0.71f)
            path.cubicTo(w * 0.68f, h * 0.85f, w * 0.58f, h * 0.89f, w * 0.50f, h * 0.89f)
            path.cubicTo(w * 0.42f, h * 0.89f, w * 0.32f, h * 0.85f, w * 0.29f, h * 0.71f)
            path.cubicTo(w * 0.26f, h * 0.54f, w * 0.38f, h * 0.38f, w * 0.50f + sw * 0.6f, h * 0.22f)
        }
        VibeFlameLevel.BRASA -> {
            // Wider glowing ember bulb curving gently right
            path.moveTo(w * 0.55f + sw, h * 0.17f)
            path.cubicTo(w * 0.60f, h * 0.36f, w * 0.79f, h * 0.50f, w * 0.76f, h * 0.70f)
            path.cubicTo(w * 0.73f, h * 0.85f, w * 0.60f, h * 0.89f, w * 0.50f, h * 0.89f)
            path.cubicTo(w * 0.34f, h * 0.89f, w * 0.22f, h * 0.78f, w * 0.26f, h * 0.62f)
            path.cubicTo(w * 0.29f, h * 0.48f, w * 0.44f, h * 0.38f, w * 0.55f + sw, h * 0.17f)
        }
        VibeFlameLevel.LLAMA -> {
            // Classic S-curve lively flame licking upward
            path.moveTo(w * 0.44f + sw, h * 0.12f)
            path.cubicTo(w * 0.62f, h * 0.28f, w * 0.78f, h * 0.46f, w * 0.77f, h * 0.67f)
            path.cubicTo(w * 0.76f, h * 0.83f, w * 0.63f, h * 0.89f, w * 0.50f, h * 0.89f)
            path.cubicTo(w * 0.36f, h * 0.89f, w * 0.23f, h * 0.82f, w * 0.23f, h * 0.65f)
            path.cubicTo(w * 0.23f, h * 0.48f, w * 0.42f, h * 0.34f, w * 0.44f + sw, h * 0.12f)
        }
        VibeFlameLevel.FOGATA -> {
            // Twin-peak broad campfire body
            path.moveTo(w * 0.50f + sw * 0.8f, h * 0.11f)
            path.cubicTo(w * 0.60f, h * 0.29f, w * 0.70f, h * 0.38f, w * 0.79f, h * 0.56f)
            path.cubicTo(w * 0.85f, h * 0.71f, w * 0.74f, h * 0.89f, w * 0.50f, h * 0.89f)
            path.cubicTo(w * 0.26f, h * 0.89f, w * 0.15f, h * 0.71f, w * 0.22f, h * 0.54f)
            path.cubicTo(w * 0.29f, h * 0.38f, w * 0.42f, h * 0.31f, w * 0.50f + sw * 0.8f, h * 0.11f)
        }
        VibeFlameLevel.INCENDIO -> {
            // Tall razor-edged crimson blaze
            path.moveTo(w * 0.47f + sw * 1.1f, h * 0.08f)
            path.cubicTo(w * 0.55f, h * 0.26f, w * 0.82f, h * 0.44f, w * 0.77f, h * 0.69f)
            path.cubicTo(w * 0.74f, h * 0.84f, w * 0.62f, h * 0.89f, w * 0.50f, h * 0.89f)
            path.cubicTo(w * 0.36f, h * 0.89f, w * 0.24f, h * 0.82f, w * 0.24f, h * 0.64f)
            path.cubicTo(w * 0.24f, h * 0.46f, w * 0.39f, h * 0.32f, w * 0.47f + sw * 1.1f, h * 0.08f)
        }
        VibeFlameLevel.INFERNO -> {
            // Sharp twisting dragon-horn flame
            path.moveTo(w * 0.38f + sw, h * 0.09f)
            path.cubicTo(w * 0.62f, h * 0.21f, w * 0.76f, h * 0.41f, w * 0.80f, h * 0.64f)
            path.cubicTo(w * 0.82f, h * 0.81f, w * 0.68f, h * 0.89f, w * 0.50f, h * 0.89f)
            path.cubicTo(w * 0.32f, h * 0.89f, w * 0.20f, h * 0.79f, w * 0.22f, h * 0.60f)
            path.cubicTo(w * 0.24f, h * 0.42f, w * 0.47f, h * 0.28f, w * 0.38f + sw, h * 0.09f)
        }
        VibeFlameLevel.FUEGO_ETERNO -> {
            // Regal sculpted chalice flame leaning left with sweeping tip
            path.moveTo(w * 0.60f + sw, h * 0.09f)
            path.cubicTo(w * 0.52f, h * 0.29f, w * 0.79f, h * 0.44f, w * 0.77f, h * 0.68f)
            path.cubicTo(w * 0.75f, h * 0.84f, w * 0.62f, h * 0.89f, w * 0.50f, h * 0.89f)
            path.cubicTo(w * 0.34f, h * 0.89f, w * 0.21f, h * 0.80f, w * 0.22f, h * 0.62f)
            path.cubicTo(w * 0.23f, h * 0.43f, w * 0.43f, h * 0.29f, w * 0.60f + sw, h * 0.09f)
        }
        VibeFlameLevel.SOLAR -> {
            // Symmetrical diamond-core solar flame
            path.moveTo(w * 0.50f + sw * 0.6f, h * 0.09f)
            path.cubicTo(w * 0.62f, h * 0.26f, w * 0.80f, h * 0.46f, w * 0.76f, h * 0.68f)
            path.cubicTo(w * 0.73f, h * 0.85f, w * 0.60f, h * 0.89f, w * 0.50f, h * 0.89f)
            path.cubicTo(w * 0.40f, h * 0.89f, w * 0.27f, h * 0.85f, w * 0.24f, h * 0.68f)
            path.cubicTo(w * 0.20f, h * 0.46f, w * 0.38f, h * 0.26f, w * 0.50f + sw * 0.6f, h * 0.09f)
        }
        VibeFlameLevel.FENIX -> {
            // Soaring crested phoenix plume
            path.moveTo(w * 0.48f + sw, h * 0.07f)
            path.cubicTo(w * 0.66f, h * 0.22f, w * 0.76f, h * 0.42f, w * 0.76f, h * 0.66f)
            path.cubicTo(w * 0.76f, h * 0.82f, w * 0.64f, h * 0.89f, w * 0.50f, h * 0.89f)
            path.cubicTo(w * 0.36f, h * 0.89f, w * 0.24f, h * 0.82f, w * 0.24f, h * 0.66f)
            path.cubicTo(w * 0.24f, h * 0.44f, w * 0.37f, h * 0.25f, w * 0.48f + sw, h * 0.07f)
        }
        VibeFlameLevel.COSMICA -> {
            // Sleek planetary swirling comet flame
            path.moveTo(w * 0.56f + sw, h * 0.09f)
            path.cubicTo(w * 0.69f, h * 0.28f, w * 0.80f, h * 0.48f, w * 0.76f, h * 0.69f)
            path.cubicTo(w * 0.72f, h * 0.85f, w * 0.60f, h * 0.89f, w * 0.50f, h * 0.89f)
            path.cubicTo(w * 0.34f, h * 0.89f, w * 0.21f, h * 0.78f, w * 0.24f, h * 0.60f)
            path.cubicTo(w * 0.27f, h * 0.42f, w * 0.48f, h * 0.31f, w * 0.56f + sw, h * 0.09f)
        }
        VibeFlameLevel.SUPREMA -> {
            // Faceted platinum crystalline flame
            path.moveTo(w * 0.50f + sw * 0.4f, h * 0.07f)
            path.lineTo(w * 0.69f, h * 0.39f)
            path.quadraticTo(w * 0.81f, h * 0.62f, w * 0.72f, h * 0.80f)
            path.quadraticTo(w * 0.62f, h * 0.89f, w * 0.50f, h * 0.89f)
            path.quadraticTo(w * 0.38f, h * 0.89f, w * 0.28f, h * 0.80f)
            path.quadraticTo(w * 0.19f, h * 0.62f, w * 0.31f, h * 0.39f)
            path.lineTo(w * 0.50f + sw * 0.4f, h * 0.07f)
        }
        VibeFlameLevel.LEGENDARIA -> {
            // Grand crowned iridescent celestial flame
            path.moveTo(w * 0.50f + sw * 0.7f, h * 0.06f)
            path.cubicTo(w * 0.66f, h * 0.24f, w * 0.78f, h * 0.41f, w * 0.78f, h * 0.65f)
            path.cubicTo(w * 0.78f, h * 0.82f, w * 0.64f, h * 0.89f, w * 0.50f, h * 0.89f)
            path.cubicTo(w * 0.36f, h * 0.89f, w * 0.22f, h * 0.82f, w * 0.22f, h * 0.65f)
            path.cubicTo(w * 0.22f, h * 0.41f, w * 0.34f, h * 0.24f, w * 0.50f + sw * 0.7f, h * 0.06f)
        }
    }
    path.close()
}

private fun buildMidSilhouette(path: Path, level: VibeFlameLevel, w: Float, h: Float, sway: Float) {
    path.reset()
    val sw = sway * w * 0.015f
    val topY = if (level.number >= 7) 0.28f else if (level.number >= 4) 0.33f else 0.40f
    val side = if (level.number >= 6) 0.67f else 0.64f
    path.moveTo(w * 0.50f + sw, h * topY)
    path.cubicTo(w * side, h * (topY + 0.18f), w * (side + 0.04f), h * 0.68f, w * 0.62f, h * 0.80f)
    path.cubicTo(w * 0.57f, h * 0.86f, w * 0.43f, h * 0.86f, w * 0.38f, h * 0.80f)
    path.cubicTo(w * (1f - side - 0.04f), h * 0.68f, w * (1f - side), h * (topY + 0.18f), w * 0.50f + sw, h * topY)
    path.close()
}

private fun buildCoreSilhouette(path: Path, level: VibeFlameLevel, w: Float, h: Float, sway: Float, pulse: Float) {
    path.reset()
    val scale = 0.94f + pulse * 0.10f
    val sw = sway * w * 0.01f
    val topY = (0.58f - (level.number.coerceAtMost(10) * 0.008f)) / scale.coerceAtLeast(0.9f)
    path.moveTo(w * 0.50f + sw, h * topY)
    path.cubicTo(w * 0.60f, h * 0.66f, w * 0.62f, h * 0.78f, w * 0.55f, h * 0.83f)
    path.cubicTo(w * 0.52f, h * 0.86f, w * 0.48f, h * 0.86f, w * 0.45f, h * 0.83f)
    path.cubicTo(w * 0.38f, h * 0.78f, w * 0.40f, h * 0.66f, w * 0.50f + sw, h * topY)
    path.close()
}

private fun buildGlossHighlight(path: Path, w: Float, h: Float, level: VibeFlameLevel) {
    path.reset()
    val startY = if (level == VibeFlameLevel.CHISPA) 0.46f else 0.36f
    path.moveTo(w * 0.37f, h * startY)
    path.cubicTo(w * 0.29f, h * (startY + 0.14f), w * 0.29f, h * 0.66f, w * 0.38f, h * 0.74f)
    path.cubicTo(w * 0.34f, h * 0.65f, w * 0.34f, h * (startY + 0.12f), w * 0.41f, h * (startY + 0.04f))
    path.close()
}

private fun DrawScope.drawSideEmberTongue(
    path: Path, w: Float, h: Float, sideSign: Float, sway: Float,
    secondary: Color, primary: Color, alphaMul: Float, reach: Float
) {
    path.reset()
    val cx = w * 0.5f
    val tipX = cx + sideSign * w * (0.24f + reach * 0.35f) + sway * w * 0.015f
    path.moveTo(tipX, h * (0.42f - reach * 0.20f))
    path.cubicTo(
        cx + sideSign * w * 0.34f, h * 0.54f,
        cx + sideSign * w * 0.32f, h * 0.76f,
        cx + sideSign * w * 0.14f, h * 0.84f
    )
    path.cubicTo(
        cx + sideSign * w * 0.16f, h * 0.66f,
        cx + sideSign * w * 0.20f, h * 0.52f,
        tipX, h * (0.42f - reach * 0.20f)
    )
    path.close()
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colors = listOf(primary.copy(alpha = 0.90f * alphaMul), secondary.copy(alpha = 0.70f * alphaMul)),
            startY = h * 0.30f,
            endY = h * 0.85f
        )
    )
}

private fun DrawScope.drawWideCampfireWings(
    path: Path, w: Float, h: Float, sway: Float, secondary: Color, primary: Color, alphaMul: Float
) {
    drawSideEmberTongue(path, w, h, -1f, sway, secondary, primary, alphaMul, 0.38f)
    drawSideEmberTongue(path, w, h, 1f, -sway, secondary, primary, alphaMul, 0.38f)
}

private fun DrawScope.drawSpireTongues(
    path: Path, w: Float, h: Float, sway: Float, secondary: Color, primary: Color, alphaMul: Float, count: Int
) {
    drawSideEmberTongue(path, w, h, -1f, sway, secondary, primary, alphaMul, 0.44f)
    drawSideEmberTongue(path, w, h, 1f, -sway, secondary, primary, alphaMul, 0.44f)
    if (count >= 3) {
        path.reset()
        path.moveTo(w * 0.68f + sway * w * 0.02f, h * 0.19f)
        path.quadraticTo(w * 0.78f, h * 0.44f, w * 0.64f, h * 0.60f)
        path.quadraticTo(w * 0.68f, h * 0.38f, w * 0.68f + sway * w * 0.02f, h * 0.19f)
        path.close()
        drawPath(path, primary.copy(alpha = 0.78f * alphaMul))
    }
}

private fun DrawScope.drawSpiralHornWisps(
    path: Path, w: Float, h: Float, sway: Float,
    secondary: Color, primary: Color, accent: Color, alphaMul: Float
) {
    drawSideEmberTongue(path, w, h, -1f, sway * 1.2f, secondary, primary, alphaMul, 0.50f)
    drawSideEmberTongue(path, w, h, 1f, -sway * 1.2f, secondary, accent, alphaMul, 0.46f)
}

private fun DrawScope.drawEternalRibbonWings(
    path: Path, w: Float, h: Float, sway: Float,
    secondary: Color, primary: Color, accent: Color, alphaMul: Float
) {
    drawSideEmberTongue(path, w, h, -1f, sway, secondary, accent, alphaMul, 0.52f)
    drawSideEmberTongue(path, w, h, 1f, -sway, secondary, primary, alphaMul, 0.52f)
    drawArc(
        brush = Brush.sweepGradient(listOf(Color.Transparent, accent.copy(alpha = 0.55f * alphaMul), primary.copy(alpha = 0.40f * alphaMul), Color.Transparent)),
        startAngle = 200f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(w * 0.14f, h * 0.22f),
        size = Size(w * 0.72f, h * 0.66f),
        style = Stroke(width = w * 0.032f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawSolarCoronaRays(
    w: Float, h: Float, orbitDeg: Float, primary: Color, accent: Color, alphaMul: Float
) {
    val cx = w * 0.5f
    val cy = h * 0.56f
    rotate(degrees = orbitDeg * 0.25f, pivot = Offset(cx, cy)) {
        for (i in 0 until 8) {
            val angle = i * (PI / 4.0)
            val x1 = cx + cos(angle).toFloat() * w * 0.28f
            val y1 = cy + sin(angle).toFloat() * h * 0.28f
            val x2 = cx + cos(angle).toFloat() * w * 0.44f
            val y2 = cy + sin(angle).toFloat() * h * 0.44f
            drawLine(
                brush = Brush.linearGradient(listOf(accent.copy(alpha = 0.65f * alphaMul), Color.Transparent), Offset(x1, y1), Offset(x2, y2)),
                start = Offset(x1, y1),
                end = Offset(x2, y2),
                strokeWidth = w * 0.032f,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawPhoenixWings(
    path: Path, w: Float, h: Float, sway: Float,
    secondary: Color, primary: Color, accent: Color, alphaMul: Float
) {
    val lift = sway * h * 0.025f
    for (sign in listOf(-1f, 1f)) {
        path.reset()
        val cx = w * 0.5f
        path.moveTo(cx + sign * w * 0.14f, h * 0.72f)
        path.cubicTo(
            cx + sign * w * 0.42f, h * 0.66f,
            cx + sign * w * 0.48f, h * (0.40f + lift * 0.01f),
            cx + sign * w * 0.42f, h * 0.24f - lift
        )
        path.cubicTo(
            cx + sign * w * 0.34f, h * 0.38f,
            cx + sign * w * 0.28f, h * 0.48f,
            cx + sign * w * 0.16f, h * 0.52f
        )
        path.close()
        drawPath(
            path = path,
            brush = Brush.linearGradient(
                colors = listOf(accent.copy(alpha = 0.85f * alphaMul), primary.copy(alpha = 0.82f * alphaMul), secondary.copy(alpha = 0.68f * alphaMul)),
                start = Offset(cx + sign * w * 0.44f, h * 0.24f),
                end = Offset(cx + sign * w * 0.14f, h * 0.72f)
            )
        )
    }
}

private fun DrawScope.drawCosmicNebulaArcs(
    w: Float, h: Float, orbitDeg: Float,
    primary: Color, secondary: Color, accent: Color, alphaMul: Float
) {
    rotate(degrees = -orbitDeg * 0.3f, pivot = Offset(w * 0.5f, h * 0.54f)) {
        drawOval(
            color = primary.copy(alpha = 0.26f * alphaMul),
            topLeft = Offset(w * 0.09f, h * 0.36f),
            size = Size(w * 0.82f, h * 0.36f),
            style = Stroke(width = w * 0.045f)
        )
    }
    drawCircle(
        color = accent.copy(alpha = 0.75f * alphaMul),
        radius = w * 0.028f,
        center = Offset(w * 0.18f, h * 0.28f)
    )
    drawCircle(
        color = secondary.copy(alpha = 0.85f * alphaMul),
        radius = w * 0.022f,
        center = Offset(w * 0.84f, h * 0.26f)
    )
}

private fun DrawScope.drawPlatinumHaloWings(
    path: Path, w: Float, h: Float, sway: Float,
    primary: Color, secondary: Color, accent: Color, alphaMul: Float
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = 0.42f * alphaMul), Color.Transparent),
            center = Offset(w * 0.5f, h * 0.48f),
            radius = w * 0.46f
        ),
        radius = w * 0.46f,
        center = Offset(w * 0.5f, h * 0.48f)
    )
    drawPhoenixWings(path, w, h, sway * 0.5f, secondary, primary, accent, alphaMul)
}

private fun DrawScope.drawLegendaryAura(
    w: Float, h: Float, orbitDeg: Float,
    primary: Color, secondary: Color, accent: Color, alphaMul: Float
) {
    rotate(degrees = orbitDeg * 0.4f, pivot = Offset(w * 0.5f, h * 0.54f)) {
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(
                    Color(0xFFFFD700).copy(alpha = 0.45f * alphaMul),
                    Color(0xFFFF4081).copy(alpha = 0.42f * alphaMul),
                    Color(0xFF00E5FF).copy(alpha = 0.45f * alphaMul),
                    Color(0xFFFFD700).copy(alpha = 0.45f * alphaMul)
                )
            ),
            radius = w * 0.42f,
            center = Offset(w * 0.5f, h * 0.54f),
            style = Stroke(width = w * 0.036f)
        )
    }
}

private fun DrawScope.drawBackOrbital(
    w: Float, h: Float, orbitDeg: Float,
    primary: Color, accent: Color, secondary: Color, alphaMul: Float, levelNumber: Int
) {
    val tilt = if (levelNumber == 12) -22f else -14f
    rotate(degrees = tilt, pivot = Offset(w * 0.5f, h * 0.58f)) {
        drawArc(
            brush = Brush.linearGradient(
                colors = listOf(secondary.copy(alpha = 0.5f * alphaMul), accent.copy(alpha = 0.75f * alphaMul), primary.copy(alpha = 0.5f * alphaMul))
            ),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.06f, h * 0.44f),
            size = Size(w * 0.88f, h * 0.28f),
            style = Stroke(width = w * 0.034f, cap = StrokeCap.Round)
        )
    }
    if (levelNumber == 12) {
        rotate(degrees = 20f, pivot = Offset(w * 0.5f, h * 0.56f)) {
            drawArc(
                color = Color(0xFFFF4081).copy(alpha = 0.42f * alphaMul),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.08f, h * 0.42f),
                size = Size(w * 0.84f, h * 0.28f),
                style = Stroke(width = w * 0.022f, cap = StrokeCap.Round)
            )
        }
    }
}

private fun DrawScope.drawFrontOrbital(
    w: Float, h: Float, orbitDeg: Float,
    primary: Color, accent: Color, secondary: Color, alphaMul: Float, levelNumber: Int
) {
    val tilt = if (levelNumber == 12) -22f else -14f
    rotate(degrees = tilt, pivot = Offset(w * 0.5f, h * 0.58f)) {
        drawArc(
            brush = Brush.linearGradient(
                colors = listOf(primary.copy(alpha = 0.65f * alphaMul), Color.White.copy(alpha = 0.90f * alphaMul), accent.copy(alpha = 0.82f * alphaMul))
            ),
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.06f, h * 0.44f),
            size = Size(w * 0.88f, h * 0.28f),
            style = Stroke(width = w * 0.036f, cap = StrokeCap.Round)
        )
        // Orbiting luminous jewel bead
        val rad = orbitDeg * (PI / 180.0)
        val bx = w * 0.5f + cos(rad).toFloat() * w * 0.44f
        val by = h * 0.58f + sin(rad).toFloat() * h * 0.14f
        if (sin(rad) >= -0.1) {
            drawCircle(color = Color.White.copy(alpha = 0.95f * alphaMul), radius = w * 0.032f, center = Offset(bx, by))
            drawCircle(color = accent.copy(alpha = 0.55f * alphaMul), radius = w * 0.056f, center = Offset(bx, by))
        }
    }
}

private fun DrawScope.drawFloatingEmbers(
    w: Float, h: Float, pulse: Float, level: VibeFlameLevel, primary: Color, accent: Color
) {
    val sparkCount = (2 + level.number / 3).coerceAtMost(6)
    for (i in 0 until sparkCount) {
        val phase = (pulse + i * 0.27f) % 1f
        val angle = (i * 1.35f) + 0.4f
        val x = w * (0.5f + sin(angle) * 0.36f)
        val y = h * (0.48f - phase * 0.34f)
        val r = w * (0.018f + (1f - phase) * 0.012f)
        drawCircle(
            color = (if (i % 2 == 0) accent else primary).copy(alpha = (1f - phase) * 0.88f),
            radius = r,
            center = Offset(x, y)
        )
    }
}

private fun DrawScope.drawCrownSparkle(w: Float, h: Float, pulse: Float) {
    val cx = w * 0.5f
    val cy = h * 0.07f
    val r = w * (0.055f + pulse * 0.025f)
    drawLine(Color.White.copy(alpha = 0.92f), Offset(cx - r, cy), Offset(cx + r, cy), strokeWidth = w * 0.018f, cap = StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.92f), Offset(cx, cy - r), Offset(cx, cy + r), strokeWidth = w * 0.018f, cap = StrokeCap.Round)
    drawCircle(Color(0xFFFFD700), radius = w * 0.022f, center = Offset(cx, cy))
}
