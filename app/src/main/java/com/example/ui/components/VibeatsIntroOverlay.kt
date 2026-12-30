package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class RibbonSpec(
    @param:DrawableRes val resId: Int,
    val fromX: Float,
    val fromY: Float,
    val fromRotation: Float,
    val delayMs: Long
)

private data class IntroParticle(
    val angleRad: Float,
    val maxDistFrac: Float,
    val radiusDp: Float,
    val color: Color,
    val speedScale: Float
)

private val NeonViolet = Color(0xFF8338FF)
private val NeonMagenta = Color(0xFFFF1EE6)
private val NeonCyan = Color(0xFF4CC9FF)
private val NeonWhiteGlow = Color(0xFFF9F4FF)

/**
 * Epic full-screen launch intro for VIBEATS:
 * 1) Ignition glow & plasma pulse
 * 2) All 6 real VIBEATS ribbons fly in with staggered spring physics & assemble the mark
 * 3) Impact shockwave + particle burst lights up the neon emblem
 * 4) Emblem glides left while the exact VIBEATS wordmark writes itself left-to-right with a light-pen sweep
 * 5) Metallic shimmer & smooth cinematic dissolve into the live app
 */
@Composable
fun VibeatsIntroOverlay(
    reduceMotion: Boolean = false,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val ribbons = remember {
        listOf(
            RibbonSpec(R.drawable.vibeats_ribbon_l1, fromX = -220f, fromY = -120f, fromRotation = -24f, delayMs = 120L),
            RibbonSpec(R.drawable.vibeats_ribbon_r1, fromX = 220f, fromY = -110f, fromRotation = 24f, delayMs = 190L),
            RibbonSpec(R.drawable.vibeats_ribbon_l2, fromX = -250f, fromY = 8f, fromRotation = -14f, delayMs = 270L),
            RibbonSpec(R.drawable.vibeats_ribbon_r2, fromX = 250f, fromY = 6f, fromRotation = 14f, delayMs = 340L),
            RibbonSpec(R.drawable.vibeats_ribbon_l3, fromX = -190f, fromY = 135f, fromRotation = -26f, delayMs = 420L),
            RibbonSpec(R.drawable.vibeats_ribbon_r3, fromX = 190f, fromY = 125f, fromRotation = 26f, delayMs = 480L)
        )
    }

    val particles = remember {
        val palette = listOf(NeonViolet, NeonMagenta, NeonCyan, NeonWhiteGlow)
        List(28) { i ->
            val angle = (i.toFloat() / 28f) * (2f * PI.toFloat()) + (i % 3) * 0.14f
            IntroParticle(
                angleRad = angle,
                maxDistFrac = 0.24f + ((i * 37) % 100) / 310f,
                radiusDp = 1.6f + ((i * 19) % 10) * 0.28f,
                color = palette[i % palette.size],
                speedScale = 0.8f + ((i * 13) % 10) * 0.045f
            )
        }
    }

    val ribbonProgress = remember { List(6) { Animatable(0f) } }
    val auraAlpha = remember { Animatable(0f) }
    val impactWave = remember { Animatable(0f) }
    val ignitionWave = remember { Animatable(0f) }
    val emblemPop = remember { Animatable(1f) }
    val lockupShift = remember { Animatable(0f) }
    val wordmarkReveal = remember { Animatable(0f) }
    val wordmarkShimmer = remember { Animatable(0f) }
    val fullOverlayAlpha = remember { Animatable(1f) }
    val exitScale = remember { Animatable(1f) }
    val canSkipRef = remember { object { var value = false; var exiting = false } }

    fun finishNow() {
        if (canSkipRef.exiting) return
        canSkipRef.exiting = true
        scope.launch {
            launch {
                exitScale.animateTo(1.06f, tween(260, easing = FastOutSlowInEasing))
            }
            fullOverlayAlpha.animateTo(0f, tween(280, easing = FastOutSlowInEasing))
            onFinished()
        }
    }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            ribbonProgress.forEach { it.snapTo(1f) }
            lockupShift.snapTo(1f)
            wordmarkReveal.snapTo(1f)
            auraAlpha.animateTo(0.85f, tween(320, easing = FastOutSlowInEasing))
            canSkipRef.value = true
            delay(650L)
            finishNow()
            return@LaunchedEffect
        }

        // Phase 1: Plasma ignition ring + breathing obsidian aura
        launch {
            auraAlpha.animateTo(0.75f, tween(520, easing = FastOutSlowInEasing))
        }
        launch {
            ignitionWave.animateTo(1f, tween(680, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)))
        }

        // Allow tap-to-skip once the user sees the brand mark start forming
        launch {
            delay(420L)
            canSkipRef.value = true
        }

        // Phase 2: All 6 real VIBEATS ribbons fly in & lock into place
        ribbons.forEachIndexed { idx, spec ->
            launch {
                delay(spec.delayMs)
                ribbonProgress[idx].animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.68f,
                        stiffness = Spring.StiffnessLow * 1.15f
                    )
                )
            }
        }

        // Impact shockwave + micro pop + particle burst right as the final ribbon locks
        delay(860L)
        launch {
            impactWave.animateTo(1f, tween(780, easing = CubicBezierEasing(0.12f, 0.9f, 0.25f, 1f)))
        }
        launch {
            auraAlpha.animateTo(1f, tween(200, easing = FastOutSlowInEasing))
            auraAlpha.animateTo(0.68f, tween(700, easing = FastOutSlowInEasing))
        }
        launch {
            emblemPop.animateTo(1.09f, tween(130, easing = FastOutSlowInEasing))
            emblemPop.animateTo(1f, spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMedium))
        }

        // Phase 3: Emblem glides left into lockup while VIBEATS wordmark writes itself out
        delay(240L)
        launch {
            lockupShift.animateTo(1f, tween(480, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)))
        }
        delay(210L)
        wordmarkReveal.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 680, easing = CubicBezierEasing(0.20f, 0.92f, 0.30f, 1f))
        )

        // Metallic light sweep across the completed wordmark
        launch {
            wordmarkShimmer.animateTo(1f, tween(520, easing = LinearEasing))
        }

        // Brief hero hold so the user admires the full glowing lockup
        delay(560L)

        // Phase 4: Silky zoom-dissolve into the live app
        if (!canSkipRef.exiting) {
            canSkipRef.exiting = true
            launch {
                exitScale.animateTo(1.07f, tween(420, easing = FastOutSlowInEasing))
            }
            fullOverlayAlpha.animateTo(0f, tween(440, easing = FastOutSlowInEasing))
            onFinished()
        }
    }

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = fullOverlayAlpha.value }
            .background(Color.Black)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                if (canSkipRef.value) finishNow()
            }
            .testTag("vibeats_intro_overlay")
    ) {
        val isCompactWidth = maxWidth < 500.dp
        // Compute responsive lockup sizing so logo + wordmark match the official horizontal proportions
        val targetLockupWidth = if (isCompactWidth) maxWidth * 0.88f else (maxWidth * 0.54f).coerceAtMost(520.dp)
        val logoWidth = targetLockupWidth * 0.44f
        val gapWidth = targetLockupWidth * 0.055f
        val wordmarkWidth = targetLockupWidth * 0.505f
        val shiftCenterPx = with(density) { ((wordmarkWidth + gapWidth) / 2f).toPx() }
        val driftScale = with(density) { 1.dp.toPx() }

        // Ambient living neon aura, shockwave rings, and particle burst
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val minDim = size.minDimension

            val aura = auraAlpha.value
            if (aura > 0.01f) {
                val shiftOffset = (1f - lockupShift.value) * 0f - lockupShift.value * (shiftCenterPx * 0.65f)
                // Soft deep magenta/violet nebula bloom behind the emblem
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonMagenta.copy(alpha = 0.28f * aura),
                            NeonViolet.copy(alpha = 0.16f * aura),
                            Color.Transparent
                        ),
                        center = Offset(center.x + shiftOffset, center.y),
                        radius = minDim * 0.52f
                    ),
                    radius = minDim * 0.52f,
                    center = Offset(center.x + shiftOffset, center.y)
                )
                // Subtle cyan counter-glow slightly right/down for depth
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonCyan.copy(alpha = 0.18f * aura),
                            Color.Transparent
                        ),
                        center = Offset(center.x + shiftOffset + minDim * 0.11f, center.y + minDim * 0.06f),
                        radius = minDim * 0.34f
                    ),
                    radius = minDim * 0.34f,
                    center = Offset(center.x + shiftOffset + minDim * 0.11f, center.y + minDim * 0.06f)
                )
            }

            // Phase 1 plasma ignition ring
            val ig = ignitionWave.value
            if (ig in 0.01f..0.99f) {
                val ringRadius = minDim * (0.04f + ig * 0.42f)
                val ringAlpha = (1f - ig) * 0.55f
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(NeonViolet, NeonMagenta, NeonCyan, NeonViolet),
                        center = center
                    ),
                    radius = ringRadius,
                    center = center,
                    alpha = ringAlpha,
                    style = Stroke(width = (1f - ig) * 3.5f.dp.toPx() + 0.8f.dp.toPx())
                )
            }

            // Phase 2 impact shockwave ring + radial spark burst when all 6 ribbons snap home
            val imp = impactWave.value
            if (imp in 0.01f..0.99f) {
                val fade = (1f - imp) * (1f - imp)
                val ringOrigin = Offset(center.x - lockupShift.value * (shiftCenterPx * 0.65f), center.y)
                val r1 = minDim * (0.08f + imp * 0.58f)
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(NeonWhiteGlow, NeonMagenta, NeonCyan),
                        start = Offset(ringOrigin.x - r1, ringOrigin.y),
                        end = Offset(ringOrigin.x + r1, ringOrigin.y)
                    ),
                    radius = r1,
                    center = ringOrigin,
                    alpha = fade * 0.62f,
                    style = Stroke(width = (1f - imp) * 4.dp.toPx() + 1.dp.toPx())
                )
                // Bright brief core flash behind the emblem
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonWhiteGlow.copy(alpha = fade * 0.36f),
                            NeonMagenta.copy(alpha = fade * 0.20f),
                            Color.Transparent
                        ),
                        center = ringOrigin,
                        radius = minDim * 0.26f
                    ),
                    radius = minDim * 0.26f,
                    center = ringOrigin
                )
                // Radial spark particles bursting outward from assembled mark
                particles.forEach { p ->
                    val dist = minDim * (0.09f + imp * p.maxDistFrac * p.speedScale)
                    val px = ringOrigin.x + cos(p.angleRad) * dist
                    val py = ringOrigin.y + sin(p.angleRad) * dist
                    drawCircle(
                        color = p.color.copy(alpha = fade * 0.9f),
                        radius = p.radiusDp.dp.toPx() * (0.55f + (1f - imp) * 0.6f),
                        center = Offset(px, py)
                    )
                }
            }
        }

        // Main horizontal lockup container (starts centered on the emblem, then glides cleanly into lockup)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .width(targetLockupWidth)
                .graphicsLayer {
                    scaleX = exitScale.value
                    scaleY = exitScale.value
                }
        ) {
            // Assembling 6-Ribbon VIBEATS Emblem
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(logoWidth)
                    .aspectRatio(560f / 300f)
                    .graphicsLayer {
                        translationX = (1f - lockupShift.value) * shiftCenterPx
                        val s = emblemPop.value
                        scaleX = s
                        scaleY = s
                    }
            ) {
                // Soft glow backing of the assembled mark once ribbons converge
                val glowFactor = ((ribbonProgress[5].value * 0.85f) * (0.65f + (impactWave.value * (1f - impactWave.value)) * 1.4f)).coerceIn(0f, 1f)
                if (glowFactor > 0.02f) {
                    Image(
                        painter = painterResource(R.drawable.vibeats_logo_clean),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = 1.12f
                                scaleY = 1.12f
                                alpha = glowFactor * 0.28f
                            }
                    )
                }

                // All 6 real individual ribbons flying into exact pixel alignment
                ribbons.forEachIndexed { idx, spec ->
                    val p = ribbonProgress[idx].value
                    val clampedAlpha = (p * 1.5f).coerceIn(0f, 1f)
                    val inv = 1f - p
                    Image(
                        painter = painterResource(spec.resId),
                        contentDescription = if (idx == 0) "VIBEATS" else null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                translationX = spec.fromX * inv * driftScale
                                translationY = spec.fromY * inv * driftScale
                                rotationZ = spec.fromRotation * inv
                                val sc = 0.56f + p * 0.44f
                                scaleX = sc
                                scaleY = sc
                                alpha = clampedAlpha
                            }
                    )
                }
            }

            Spacer(modifier = Modifier.width(gapWidth))

            // Exact official white VIBEATS wordmark writing itself out left-to-right with neon cursor sweep
            val reveal = wordmarkReveal.value
            val shimmer = wordmarkShimmer.value
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .width(wordmarkWidth)
                    .aspectRatio(527f / 73f)
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                        alpha = if (reveal > 0.001f) 1f else 0f
                    }
                    .drawWithContent {
                        val revealWidth = size.width * reveal.coerceIn(0f, 1f)
                        clipRect(left = 0f, top = 0f, right = revealWidth, bottom = size.height) {
                            this@drawWithContent.drawContent()
                            // Metallic neon shimmer sweep gliding across written letters
                            if (shimmer in 0.01f..0.99f) {
                                val sweepX = size.width * (-0.35f + shimmer * 1.7f)
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            NeonCyan.copy(alpha = 0.55f),
                                            NeonWhiteGlow.copy(alpha = 0.78f),
                                            NeonMagenta.copy(alpha = 0.55f),
                                            Color.Transparent
                                        ),
                                        start = Offset(sweepX - size.width * 0.16f, 0f),
                                        end = Offset(sweepX + size.width * 0.16f, size.height)
                                    ),
                                    size = size,
                                    blendMode = BlendMode.SrcAtop
                                )
                            }
                        }
                        // Glowing neon light-pen cursor leading the typewriter reveal
                        if (reveal in 0.015f..0.985f) {
                            val edgeFade = when {
                                reveal < 0.08f -> reveal / 0.08f
                                reveal > 0.90f -> (1f - reveal) / 0.10f
                                else -> 1f
                            }.coerceIn(0f, 1f)
                            val cursorX = revealWidth
                            // Wide soft bloom
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        NeonMagenta.copy(alpha = 0.0f),
                                        NeonMagenta.copy(alpha = 0.52f * edgeFade),
                                        NeonCyan.copy(alpha = 0.48f * edgeFade),
                                        Color.Transparent
                                    ),
                                    startX = cursorX - 18.dp.toPx(),
                                    endX = cursorX + 10.dp.toPx()
                                ),
                                topLeft = Offset(cursorX - 18.dp.toPx(), -size.height * 0.25f),
                                size = Size(28.dp.toPx(), size.height * 1.5f)
                            )
                            // Crisp white laser edge
                            drawLine(
                                color = NeonWhiteGlow.copy(alpha = 0.95f * edgeFade),
                                start = Offset(cursorX, -size.height * 0.12f),
                                end = Offset(cursorX, size.height * 1.12f),
                                strokeWidth = 2.dp.toPx()
                            )
                        }
                    }
            ) {
                Image(
                    painter = painterResource(R.drawable.vibeats_wordmark),
                    contentDescription = "VIBEATS",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 1.dp)
                )
            }
        }
    }
}
