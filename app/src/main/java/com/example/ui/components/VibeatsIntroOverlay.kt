package com.example.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

private const val INTRO_TOTAL_DURATION_MS = 2800f
private const val LOGO_ASPECT_RATIO = 1024f / 637f

private val IntroViolet = Color(0xFF8338FF)
private val IntroMagenta = Color(0xFFFF1EE6)
private val IntroLavender = Color(0xFFC8A0FF)
private val IntroCoreWhite = Color(0xFFFFFFFF)

private val WORDMARK_LETTERS = listOf("V", "I", "B", "E", "A", "T", "S")
private const val TAGLINE_TEXT = "Sentí la música"

// Measured normalized spine coordinates from the real vibeats_logo_v2.png (1024x637)
private val SPINE_POINTS = listOf(
    0.000f to 0.759f, // Tail tip
    0.125f to 0.630f, // First small rise
    0.250f to 0.730f, // Descent toward bounce 1
    0.360f to 0.830f, // Bounce 1 trough
    0.500f to 0.630f, // Rising surge
    0.630f to 0.390f, // Accelerating ascent
    0.760f to 0.220f, // Bounce 2 upper inflection
    0.875f to 0.240f, // Rounded head impact center
    1.000f to 0.259f  // Far right edge of head
)

private fun sampleSpineY(normalizedX: Float): Float {
    val x = normalizedX.coerceIn(0f, 1f)
    for (i in 0 until SPINE_POINTS.lastIndex) {
        val (x0, y0) = SPINE_POINTS[i]
        val (x1, y1) = SPINE_POINTS[i + 1]
        if (x in x0..x1) {
            val t = if (x1 > x0) (x - x0) / (x1 - x0) else 0f
            return y0 + (y1 - y0) * t
        }
    }
    return SPINE_POINTS.last().second
}

private fun clamp01(value: Float): Float = value.coerceIn(0f, 1f)

private fun easeOutCubic(t: Float): Float {
    val inv = 1f - clamp01(t)
    return 1f - inv * inv * inv
}

private fun easeInOutCubic(t: Float): Float {
    val x = clamp01(t)
    return if (x < 0.5f) 4f * x * x * x else 1f - (-2f * x + 2f).let { it * it * it } / 2f
}

/**
 * Accelerating reveal curve so velocity visibly increases as the logo travels from tail to head.
 */
private fun acceleratingReveal(t: Float): Float {
    val x = clamp01(t)
    return 0.28f * x + 0.72f * (x * x)
}

private fun isSystemReduceMotionEnabled(context: Context): Boolean = runCatching {
    val scale = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f
    )
    scale <= 0.01f
}.getOrDefault(false)

/**
 * VIBEATS v17 launch intro — 2.8s exact frame-synchronized sequence on pure black (#000000):
 *  - 0.0–0.3s: Light point appears on the logo tail tip.
 *  - 0.3–1.2s: Progressive accelerating reveal from tail to head, with bounce 1 pulse & stronger bounce 2 pulse.
 *  - 1.2–1.6s: Head impact (scale 1 -> 1.12 -> 1) + violet/magenta flash.
 *  - 1.6–2.2s: Smooth slide left + "VIBEATS" letter by letter.
 *  - 2.2–2.5s: "Sentí la música" appears.
 *  - 2.5–2.8s: Smooth fade transition into the initial screen.
 *
 * Uses the exact untouched vibeats_logo_v2.png resource, no audio, tap-to-skip, and full reduced-motion support.
 */
@Composable
fun VibeatsIntroOverlay(
    reduceMotion: Boolean = false,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val effectiveReduceMotion = remember(reduceMotion) {
        reduceMotion || isSystemReduceMotionEnabled(context)
    }

    val timelineMs = remember { Animatable(0f) }
    val skipFadeAlpha = remember { Animatable(1f) }
    val reducedFadeAlpha = remember { Animatable(0f) }
    var isExiting by remember { mutableStateOf(false) }

    fun finishImmediatelyWithFade() {
        if (isExiting) return
        isExiting = true
        scope.launch {
            skipFadeAlpha.animateTo(0f, tween(durationMillis = 180, easing = FastOutSlowInEasing))
            onFinished()
        }
    }

    LaunchedEffect(effectiveReduceMotion) {
        if (effectiveReduceMotion) {
            reducedFadeAlpha.animateTo(1f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
            delay(520L)
            if (!isExiting) {
                isExiting = true
                reducedFadeAlpha.animateTo(0f, tween(durationMillis = 320, easing = FastOutSlowInEasing))
                onFinished()
            }
            return@LaunchedEffect
        }

        timelineMs.animateTo(
            targetValue = INTRO_TOTAL_DURATION_MS,
            animationSpec = tween(durationMillis = INTRO_TOTAL_DURATION_MS.toInt(), easing = LinearEasing)
        )
        if (!isExiting) {
            isExiting = true
            onFinished()
        }
    }

    val tMs = if (effectiveReduceMotion) 2500f else timelineMs.value

    // Phase progress values derived deterministically from the single 0..2800ms clock
    val tailSparkIn = clamp01(tMs / 240f)
    val traceRaw = clamp01((tMs - 300f) / 900f)
    val revealFraction = if (effectiveReduceMotion) 1f else acceleratingReveal(traceRaw)

    // Bounce 1 (~560ms, lower trough) and Bounce 2 (~960ms, stronger upper curve)
    val bounce1T = clamp01((tMs - 560f) / 360f)
    val bounce1Active = !effectiveReduceMotion && tMs in 560f..920f
    val bounce1Pulse = if (bounce1Active) sin(bounce1T * PI.toFloat()) else 0f

    val bounce2T = clamp01((tMs - 950f) / 400f)
    val bounce2Active = !effectiveReduceMotion && tMs in 950f..1350f
    val bounce2Pulse = if (bounce2Active) sin(bounce2T * PI.toFloat()) else 0f

    // Head impact (1200–1600ms): scale 1 -> 1.12 -> 1 + violet & magenta flash
    val impactT = clamp01((tMs - 1200f) / 400f)
    val impactScale = if (!effectiveReduceMotion && tMs in 1200f..1600f) {
        1f + 0.12f * sin(impactT * PI.toFloat())
    } else {
        1f
    }
    val bounceMicroScale = 1f + bounce1Pulse * 0.025f + bounce2Pulse * 0.045f
    val logoScale = impactScale * bounceMicroScale
    val impactFlash = if (!effectiveReduceMotion && tMs in 1200f..1600f) {
        sin(impactT * PI.toFloat())
    } else {
        0f
    }

    // Lockup slide left (1600–2200ms)
    val slideT = if (effectiveReduceMotion) 1f else easeInOutCubic((tMs - 1600f) / 480f)

    // "Sentí la música" (2200–2500ms)
    val taglineAlpha = if (effectiveReduceMotion) 1f else easeOutCubic((tMs - 2200f) / 280f)

    // Final exit transition (2500–2800ms)
    val endExitAlpha = if (effectiveReduceMotion) {
        reducedFadeAlpha.value
    } else if (tMs > 2500f) {
        1f - easeInOutCubic((tMs - 2500f) / 300f)
    } else {
        1f
    }

    val overlayAlpha = (endExitAlpha * skipFadeAlpha.value).coerceIn(0f, 1f)

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .graphicsLayer { alpha = overlayAlpha }
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { finishImmediatelyWithFade() }
            .testTag("vibeats_intro_overlay")
            .semantics { contentDescription = "VIBEATS intro, toca para saltar" }
    ) {
        val isCompact = maxWidth < 500.dp
        val lockupWidth = if (isCompact) maxWidth * 0.86f else (maxWidth * 0.56f).coerceAtMost(540.dp)
        val logoWidth = lockupWidth * 0.42f
        val gapWidth = lockupWidth * 0.06f
        val textWidth = lockupWidth * 0.52f
        val centerOffsetPx = with(density) { ((textWidth + gapWidth) / 2f).toPx() }
        val wordmarkFontSize = (textWidth.value * 0.142f).sp
        val letterSpacing = (textWidth.value * 0.022f).sp
        val taglineFontSize = (textWidth.value * 0.062f).sp
        val taglineSpacing = (textWidth.value * 0.011f).sp

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.width(lockupWidth)
        ) {
            // Logo box (exact untouched vibeats_logo_v2.png proportions)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(logoWidth)
                    .aspectRatio(LOGO_ASPECT_RATIO)
                    .graphicsLayer {
                        translationX = (1f - slideT) * centerOffsetPx
                        scaleX = logoScale
                        scaleY = logoScale
                        transformOrigin = TransformOrigin(
                            pivotFractionX = if (impactFlash > 0.01f) 0.875f else 0.5f,
                            pivotFractionY = if (impactFlash > 0.01f) 0.240f else 0.5f
                        )
                    }
            ) {
                // Soft persistent violet/magenta halo behind revealed mark
                if (revealFraction > 0.08f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val haloAlpha = (revealFraction * 0.22f + impactFlash * 0.35f + bounce2Pulse * 0.16f)
                            .coerceIn(0f, 0.72f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    IntroMagenta.copy(alpha = haloAlpha),
                                    IntroViolet.copy(alpha = haloAlpha * 0.65f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.56f, size.height * 0.48f),
                                radius = size.width * 0.68f
                            ),
                            radius = size.width * 0.68f,
                            center = Offset(size.width * 0.56f, size.height * 0.48f)
                        )
                    }
                }

                // Real untouched PNG logo revealed progressively left-to-right from tail to head
                Image(
                    painter = painterResource(R.drawable.vibeats_logo_v2),
                    contentDescription = "VIBEATS",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            compositingStrategy = CompositingStrategy.Offscreen
                            alpha = if (revealFraction > 0.002f) 1f else 0f
                        }
                        .drawWithContent {
                            val clipW = size.width * revealFraction
                            clipRect(left = 0f, top = 0f, right = clipW, bottom = size.height) {
                                this@drawWithContent.drawContent()
                            }
                        }
                )

                // Light spark (0.0–0.3s), moving trace head (0.3–1.2s), bounce pulses, and head impact flash (1.2–1.6s)
                if (!effectiveReduceMotion) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val minDim = size.minDimension

                        // 0.0–1.2s: Glowing point riding the tail tip and accelerating to the head
                        if (tMs <= 1260f) {
                            val tipX = if (tMs < 300f) 0.015f else revealFraction.coerceIn(0.015f, 0.90f)
                            val tipY = sampleSpineY(tipX)
                            val tipFade = if (tMs > 1120f) clamp01(1f - (tMs - 1120f) / 140f) else tailSparkIn
                            val tipPos = Offset(tipX * w, tipY * h)
                            val tipRadius = minDim * (0.06f + 0.045f * revealFraction)

                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        IntroCoreWhite.copy(alpha = 0.95f * tipFade),
                                        IntroMagenta.copy(alpha = 0.65f * tipFade),
                                        IntroViolet.copy(alpha = 0.35f * tipFade),
                                        Color.Transparent
                                    ),
                                    center = tipPos,
                                    radius = tipRadius * 2.2f
                                ),
                                radius = tipRadius * 2.2f,
                                center = tipPos
                            )
                            drawCircle(
                                color = IntroCoreWhite.copy(alpha = tipFade),
                                radius = (3.dp.toPx() + 2.dp.toPx() * revealFraction).coerceAtMost(minDim * 0.055f),
                                center = tipPos
                            )
                        }

                        // Bounce 1 pulse at measured trough (0.36, 0.83)
                        if (bounce1Active) {
                            val b1Pos = Offset(0.360f * w, 0.830f * h)
                            val r1 = minDim * (0.08f + bounce1T * 0.42f)
                            val a1 = (1f - bounce1T) * 0.62f
                            drawCircle(
                                color = IntroViolet.copy(alpha = a1),
                                radius = r1,
                                center = b1Pos,
                                style = Stroke(width = (2.5f * (1f - bounce1T) + 0.8f).dp.toPx())
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(IntroViolet.copy(alpha = bounce1Pulse * 0.35f), Color.Transparent),
                                    center = b1Pos,
                                    radius = minDim * 0.28f
                                ),
                                radius = minDim * 0.28f,
                                center = b1Pos
                            )
                        }

                        // Bounce 2 stronger pulse at measured upper inflection (0.76, 0.22)
                        if (bounce2Active) {
                            val b2Pos = Offset(0.760f * w, 0.220f * h)
                            val r2 = minDim * (0.10f + bounce2T * 0.62f)
                            val a2 = (1f - bounce2T) * 0.82f
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    colors = listOf(IntroViolet, IntroMagenta, IntroCoreWhite, IntroViolet),
                                    center = b2Pos
                                ),
                                radius = r2,
                                center = b2Pos,
                                alpha = a2,
                                style = Stroke(width = (3.6f * (1f - bounce2T) + 1.0f).dp.toPx())
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        IntroMagenta.copy(alpha = bounce2Pulse * 0.48f),
                                        IntroViolet.copy(alpha = bounce2Pulse * 0.28f),
                                        Color.Transparent
                                    ),
                                    center = b2Pos,
                                    radius = minDim * 0.38f
                                ),
                                radius = minDim * 0.38f,
                                center = b2Pos
                            )
                        }

                        // 1.2–1.6s: Head impact violet + magenta flash at (0.875, 0.240)
                        if (impactFlash > 0.01f) {
                            val headPos = Offset(0.875f * w, 0.240f * h)
                            val ringR = minDim * (0.14f + impactT * 0.72f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        IntroCoreWhite.copy(alpha = impactFlash * 0.65f),
                                        IntroMagenta.copy(alpha = impactFlash * 0.58f),
                                        IntroViolet.copy(alpha = impactFlash * 0.38f),
                                        Color.Transparent
                                    ),
                                    center = headPos,
                                    radius = minDim * 0.62f
                                ),
                                radius = minDim * 0.62f,
                                center = headPos
                            )
                            drawCircle(
                                brush = Brush.linearGradient(
                                    colors = listOf(IntroViolet, IntroMagenta, IntroCoreWhite),
                                    start = Offset(headPos.x - ringR, headPos.y),
                                    end = Offset(headPos.x + ringR, headPos.y)
                                ),
                                radius = ringR,
                                center = headPos,
                                alpha = (1f - impactT) * 0.78f,
                                style = Stroke(width = (3.5f * (1f - impactT) + 0.8f).dp.toPx())
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(gapWidth))

            // Right block: "VIBEATS" letter by letter (1.6–2.2s) + "Sentí la música" (2.2–2.5s)
            Column(
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.width(textWidth)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start
                ) {
                    WORDMARK_LETTERS.forEachIndexed { idx, letter ->
                        val letterAlpha = if (effectiveReduceMotion) {
                            1f
                        } else {
                            val startMs = 1660f + idx * 62f
                            easeOutCubic((tMs - startMs) / 150f)
                        }
                        val liftPx = (1f - letterAlpha) * 14f
                        Text(
                            text = letter,
                            color = Color.White,
                            fontSize = wordmarkFontSize,
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = letterSpacing,
                            maxLines = 1,
                            modifier = Modifier.graphicsLayer {
                                alpha = letterAlpha
                                translationY = liftPx
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = TAGLINE_TEXT,
                    color = IntroLavender,
                    fontSize = taglineFontSize,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = taglineSpacing,
                    maxLines = 1,
                    modifier = Modifier.graphicsLayer {
                        alpha = taglineAlpha
                        translationY = (1f - taglineAlpha) * 8f
                    }
                )
            }
        }
    }
}
