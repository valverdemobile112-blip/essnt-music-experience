package com.example.vibemint

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun VibeStageVisualCanvas(
    chapter: VibeMintChapter,
    beatIndex: Int,
    chapterProgress: Float,
    spectrumBands: List<Float>,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    // Rotate vibrant accent palette dynamically on every beatIndex inside every chapter
    val targetTop = remember(chapter, beatIndex) {
        val alt = VibeMintPalette.BrandSpectrum[(chapter.number + beatIndex) % VibeMintPalette.BrandSpectrum.size]
        lerp(chapter.bgTop, alt, 0.28f)
    }
    val targetMid = remember(chapter, beatIndex) {
        val alt = VibeMintPalette.BrandSpectrum[(chapter.number + beatIndex + 2) % VibeMintPalette.BrandSpectrum.size]
        lerp(chapter.bgMid, alt, 0.34f)
    }
    val targetBottom = remember(chapter, beatIndex) {
        chapter.bgBottom
    }
    val targetGlowA = remember(chapter, beatIndex) {
        VibeMintPalette.BrandSpectrum[(chapter.number + beatIndex) % VibeMintPalette.BrandSpectrum.size]
    }
    val targetGlowB = remember(chapter, beatIndex) {
        VibeMintPalette.BrandSpectrum[(chapter.number + beatIndex + 3) % VibeMintPalette.BrandSpectrum.size]
    }

    val topCol by animateColorAsState(targetTop, tween(850, easing = FastOutSlowInEasing), label = "vmBgTop")
    val midCol by animateColorAsState(targetMid, tween(850, easing = FastOutSlowInEasing), label = "vmBgMid")
    val botCol by animateColorAsState(targetBottom, tween(850, easing = FastOutSlowInEasing), label = "vmBgBot")
    val glowA by animateColorAsState(targetGlowA, tween(850, easing = FastOutSlowInEasing), label = "vmGlowA")
    val glowB by animateColorAsState(targetGlowB, tween(850, easing = FastOutSlowInEasing), label = "vmGlowB")

    val infinite = rememberInfiniteTransition(label = "vibeStageMotion")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isPlaying) 3200 else 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vibeWavePhase"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val avgEnergy = spectrumBands.takeIf { it.isNotEmpty() }?.average()?.toFloat() ?: 0.25f

        // Rich multi-stop vibrant vertical + diagonal Wrapped backdrop
        drawRect(
            brush = Brush.verticalGradient(listOf(topCol, midCol, botCol))
        )

        // Sweeping luminous aurora blobs that orbit gently with the music
        val orb1X = w * (0.24f + 0.16f * cos(phase * 0.7f + beatIndex).toFloat())
        val orb1Y = h * (0.22f + 0.10f * sin(phase * 0.5f).toFloat())
        val orb1R = w * (0.68f + avgEnergy * 0.18f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowA.copy(alpha = 0.56f), glowA.copy(alpha = 0.14f), Color.Transparent),
                center = Offset(orb1X, orb1Y),
                radius = orb1R
            ),
            radius = orb1R,
            center = Offset(orb1X, orb1Y)
        )

        val orb2X = w * (0.78f - 0.15f * sin(phase * 0.6f + chapterProgress * 3f).toFloat())
        val orb2Y = h * (0.66f + 0.08f * cos(phase * 0.8f).toFloat())
        val orb2R = w * (0.72f + avgEnergy * 0.16f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowB.copy(alpha = 0.50f), glowB.copy(alpha = 0.12f), Color.Transparent),
                center = Offset(orb2X, orb2Y),
                radius = orb2R
            ),
            radius = orb2R,
            center = Offset(orb2X, orb2Y)
        )

        // Kinetic diagonal Wrapped ribbon arcs across the canvas
        val cy = h * 0.43f
        val baseR = min(w, h) * 0.26f
        for (ring in 1..4) {
            val pulseR = baseR * (0.66f + ring * 0.34f + avgEnergy * 0.20f * sin(phase + ring * 0.9f))
            drawCircle(
                color = VibeMintPalette.BrandSpectrum[(chapter.number + beatIndex + ring) % VibeMintPalette.BrandSpectrum.size]
                    .copy(alpha = (0.26f / ring).coerceIn(0.05f, 0.26f)),
                radius = pulseR,
                center = Offset(w * 0.5f, cy),
                style = Stroke(width = (2.6f / ring).dp.toPx())
            )
        }

        // Dual aurora ribbon wave lines synced to live spectrum
        val ribbonA = Path()
        val ribbonB = Path()
        val samples = 76
        for (i in 0..samples) {
            val frac = i / samples.toFloat()
            val x = frac * w
            val bandIdx = (frac * (spectrumBands.size - 1)).toInt().coerceIn(0, (spectrumBands.size - 1).coerceAtLeast(0))
            val e = spectrumBands.getOrElse(bandIdx) { 0.22f }
            val env = sin(frac * PI).toFloat()
            val ampA = (20f + e * 56f) * env * if (isPlaying) 1f else 0.45f
            val ampB = (14f + e * 38f) * env * if (isPlaying) 1f else 0.40f
            val yA = cy + sin(frac * 9f + phase + chapterProgress * 4f) * ampA
            val yB = cy + cos(frac * 7f - phase * 1.25f) * ampB
            if (i == 0) {
                ribbonA.moveTo(x, yA)
                ribbonB.moveTo(x, yB)
            } else {
                ribbonA.lineTo(x, yA)
                ribbonB.lineTo(x, yB)
            }
        }
        drawPath(
            path = ribbonA,
            brush = Brush.horizontalGradient(listOf(VibeMintPalette.CyanGlow, glowA, glowB)),
            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = ribbonB,
            brush = Brush.horizontalGradient(listOf(glowB.copy(alpha = 0.78f), VibeMintPalette.CrispWhite.copy(alpha = 0.45f))),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )

        // Dark readability scrim near top/bottom while keeping luminous color core
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to Color.Black.copy(alpha = 0.28f),
                0.45f to Color.Transparent,
                1.0f to Color.Black.copy(alpha = 0.48f)
            )
        )

        // Bottom 24-band live music spectrum bars
        val count = spectrumBands.size.coerceAtLeast(1)
        val slotW = (w * 0.90f) / count
        val barW = (slotW * 0.56f).coerceAtLeast(4f)
        val startX = (w - slotW * count) / 2f
        val baselineY = h - 6.dp.toPx()
        val maxH = h * 0.18f

        spectrumBands.forEachIndexed { idx, v ->
            val bh = maxH * v.coerceIn(0.06f, 1f)
            val x = startX + idx * slotW + (slotW - barW) / 2f
            val c = VibeMintPalette.BrandSpectrum[(idx + beatIndex) % VibeMintPalette.BrandSpectrum.size]
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(VibeMintPalette.CrispWhite.copy(alpha = 0.90f), c, c.copy(alpha = 0.28f))),
                topLeft = Offset(x, baselineY - bh),
                size = Size(barW, bh),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

@Composable
fun VibeLiveEqBars(
    isPlaying: Boolean,
    accent: Color = VibeMintPalette.CrispWhite,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "eqBars")
    val p1 by inf.animateFloat(0.25f, 1f, infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "eq1")
    val p2 by inf.animateFloat(0.95f, 0.2f, infiniteRepeatable(tween(340), RepeatMode.Reverse), label = "eq2")
    val p3 by inf.animateFloat(0.35f, 0.9f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "eq3")
    val p4 by inf.animateFloat(0.85f, 0.3f, infiniteRepeatable(tween(380), RepeatMode.Reverse), label = "eq4")
    val vals = if (isPlaying) listOf(p1, p2, p3, p4) else listOf(0.28f, 0.45f, 0.32f, 0.22f)

    Row(
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = modifier.height(14.dp)
    ) {
        vals.forEach { v ->
            Box(
                modifier = Modifier
                    .size(width = 3.dp, height = (14f * v).dp.coerceAtLeast(3.dp))
                    .clip(CircleShape)
                    .background(accent)
            )
        }
    }
}

@Composable
fun VibeMetricRing(
    percent: Int,
    label: String,
    accentStart: Color = VibeMintPalette.ElectricBlue,
    accentEnd: Color = VibeMintPalette.NeonPink,
    size: Dp = 92.dp,
    modifier: Modifier = Modifier
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(percent) {
        anim.animateTo(percent.coerceIn(0, 100) / 100f, tween(850, easing = FastOutSlowInEasing))
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeW = 8.5.dp.toPx()
                val pad = strokeW / 2f
                val arcSize = Size(this.size.width - strokeW, this.size.height - strokeW)
                drawArc(
                    color = Color.White.copy(alpha = 0.16f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.sweepGradient(listOf(accentStart, VibeMintPalette.VibrantPurple, accentEnd, accentStart)),
                    startAngle = -90f,
                    sweepAngle = 360f * anim.value,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }
            Text(
                text = "${(anim.value * 100).toInt()}%",
                color = VibeMintPalette.CrispWhite,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = VibeMintPalette.MutedIce,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun VibeAnimatedDonutChart(
    items: List<LabelPercent>,
    centerValue: String,
    centerSubtitle: String,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val progress = remember { Animatable(0f) }
    LaunchedEffect(items) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.Black.copy(alpha = 0.32f))
            .border(0.9.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(130.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 19.dp.toPx()
                val pad = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                val total = items.sumOf { it.percent }.coerceAtLeast(1).toFloat()
                var startAngle = -90f
                items.forEachIndexed { idx, entry ->
                    val sweep = (entry.percent / total) * 360f * progress.value
                    val color = VibeMintPalette.BrandSpectrum[(entry.colorIndex + idx) % VibeMintPalette.BrandSpectrum.size]
                    if (sweep > 0.5f) {
                        drawArc(
                            color = color,
                            startAngle = startAngle,
                            sweepAngle = (sweep - 2f).coerceAtLeast(0.5f),
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Butt)
                        )
                    }
                    startAngle += (entry.percent / total) * 360f
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(centerValue, color = VibeMintPalette.CrispWhite, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                Text(centerSubtitle, color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.labelSmall)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.weight(1f)) {
            items.forEachIndexed { idx, entry ->
                val color = VibeMintPalette.BrandSpectrum[(entry.colorIndex + idx) % VibeMintPalette.BrandSpectrum.size]
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
                    Text(
                        text = entry.label,
                        color = VibeMintPalette.CrispWhite,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text("${entry.percent}%", color = color, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
fun VibeMonthlyBarChart(
    months: List<MonthlyRecapEntry>,
    modifier: Modifier = Modifier
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(months) {
        anim.snapTo(0f)
        anim.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }
    val maxPlays = (months.maxOfOrNull { it.plays } ?: 1).coerceAtLeast(1)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.Black.copy(alpha = 0.34f))
                .border(0.9.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
                .padding(horizontal = 10.dp, vertical = 12.dp)
        ) {
            months.forEachIndexed { idx, m ->
                val frac = if (m.plays == 0) 0.04f else ((m.plays.toFloat() / maxPlays) * anim.value).coerceIn(0.10f, 1f)
                val barColor = VibeMintPalette.BrandSpectrum[idx % VibeMintPalette.BrandSpectrum.size]
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier.weight(1f)
                ) {
                    if (m.plays > 0) {
                        Text(
                            text = "${m.plays}",
                            color = VibeMintPalette.CrispWhite,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.74f)
                            .height((80f * frac).dp)
                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                            .background(
                                if (m.hasRecords) Brush.verticalGradient(listOf(VibeMintPalette.CrispWhite.copy(alpha = 0.9f), barColor))
                                else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.06f)))
                            )
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = m.shortLabel.take(1),
                        color = if (m.hasRecords) VibeMintPalette.CrispWhite else VibeMintPalette.MutedIce.copy(alpha = 0.48f),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                    )
                }
            }
        }
    }
}

@Composable
fun VibeHourlyPulseChart(
    hourBuckets: List<Int>,
    modifier: Modifier = Modifier
) {
    if (hourBuckets.size < 24) return
    val anim = remember { Animatable(0f) }
    LaunchedEffect(hourBuckets) {
        anim.snapTo(0f)
        anim.animateTo(1f, tween(850, easing = FastOutSlowInEasing))
    }
    val maxVal = (hourBuckets.maxOrNull() ?: 1).coerceAtLeast(1)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black.copy(alpha = 0.34f))
                .border(0.8.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            val slotW = size.width / 24f
            val barW = (slotW * 0.62f).coerceAtLeast(3f)
            hourBuckets.forEachIndexed { hr, cnt ->
                val norm = if (cnt <= 0) 0.05f else ((cnt.toFloat() / maxVal) * anim.value).coerceIn(0.10f, 1f)
                val bh = size.height * norm
                val x = hr * slotW + (slotW - barW) / 2f
                val c = VibeMintPalette.BrandSpectrum[(hr / 5) % VibeMintPalette.BrandSpectrum.size]
                drawRoundRect(
                    color = if (cnt > 0) c else Color.White.copy(alpha = 0.16f),
                    topLeft = Offset(x, size.height - bh),
                    size = Size(barW, bh),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
            }
        }
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("00h", color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.labelSmall)
            Text("06h", color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.labelSmall)
            Text("12h", color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.labelSmall)
            Text("18h", color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.labelSmall)
            Text("23h", color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun VibeRadarChart(
    metrics: List<LabelPercent>,
    modifier: Modifier = Modifier
) {
    if (metrics.size < 3) return
    val anim = remember { Animatable(0f) }
    LaunchedEffect(metrics) {
        anim.snapTo(0f)
        anim.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxWidth()) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().height(206.dp)) {
            Canvas(modifier = Modifier.size(184.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val maxR = min(cx, cy) * 0.88f
                val count = metrics.size

                for (level in 1..4) {
                    val r = maxR * (level / 4f)
                    val gridPath = Path()
                    for (i in 0 until count) {
                        val angle = -PI / 2.0 + (2.0 * PI * i / count)
                        val x = cx + (r * cos(angle)).toFloat()
                        val y = cy + (r * sin(angle)).toFloat()
                        if (i == 0) gridPath.moveTo(x, y) else gridPath.lineTo(x, y)
                    }
                    gridPath.close()
                    drawPath(gridPath, color = Color.White.copy(alpha = 0.18f), style = Stroke(width = 1.dp.toPx()))
                }
                for (i in 0 until count) {
                    val angle = -PI / 2.0 + (2.0 * PI * i / count)
                    drawLine(
                        color = Color.White.copy(alpha = 0.18f),
                        start = Offset(cx, cy),
                        end = Offset(cx + (maxR * cos(angle)).toFloat(), cy + (maxR * sin(angle)).toFloat()),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val polyPath = Path()
                val pts = mutableListOf<Offset>()
                metrics.forEachIndexed { idx, m ->
                    val ratio = (m.percent.coerceIn(6, 100) / 100f) * anim.value
                    val angle = -PI / 2.0 + (2.0 * PI * idx / count)
                    val pt = Offset(cx + (maxR * ratio * cos(angle)).toFloat(), cy + (maxR * ratio * sin(angle)).toFloat())
                    pts.add(pt)
                    if (idx == 0) polyPath.moveTo(pt.x, pt.y) else polyPath.lineTo(pt.x, pt.y)
                }
                polyPath.close()
                drawPath(
                    path = polyPath,
                    brush = Brush.linearGradient(
                        listOf(
                            VibeMintPalette.CyanGlow.copy(alpha = 0.45f),
                            VibeMintPalette.VibrantPurple.copy(alpha = 0.45f),
                            VibeMintPalette.NeonPink.copy(alpha = 0.45f)
                        )
                    )
                )
                drawPath(polyPath, brush = VibeMintPalette.BrandGradient, style = Stroke(width = 2.6.dp.toPx()))
                pts.forEachIndexed { idx, pt ->
                    drawCircle(
                        color = VibeMintPalette.BrandSpectrum[idx % VibeMintPalette.BrandSpectrum.size],
                        radius = 4.2.dp.toPx(),
                        center = pt
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            metrics.take(3).forEachIndexed { idx, m -> RadarBadgeChip(m, idx, Modifier.weight(1f)) }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            metrics.drop(3).take(3).forEachIndexed { idx, m -> RadarBadgeChip(m, idx + 3, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun RadarBadgeChip(item: LabelPercent, idx: Int, modifier: Modifier = Modifier) {
    val accent = VibeMintPalette.BrandSpectrum[idx % VibeMintPalette.BrandSpectrum.size]
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.34f))
            .border(0.7.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(
            text = item.label,
            color = VibeMintPalette.CrispWhite,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text("${item.percent}%", color = accent, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
    }
}

@Composable
fun VibeComparativeBalanceBar(
    metric: HabitComparisonMetric,
    modifier: Modifier = Modifier
) {
    val anim = remember { Animatable(0.5f) }
    LaunchedEffect(metric.rightPct) {
        anim.animateTo(metric.rightPct.coerceIn(5, 95) / 100f, tween(800, easing = FastOutSlowInEasing))
    }
    val leftPct = 100 - metric.rightPct

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black.copy(alpha = 0.36f))
            .border(0.8.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "${metric.leftLabel} · $leftPct%",
                color = VibeMintPalette.CyanGlow,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = "${metric.rightPct}% · ${metric.rightLabel}",
                color = VibeMintPalette.NeonPink,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(12.dp)) {
            val w = size.width
            val h = size.height
            val splitX = w * anim.value
            drawRoundRect(color = Color.White.copy(alpha = 0.14f), cornerRadius = CornerRadius(h / 2f, h / 2f), size = Size(w, h))
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(VibeMintPalette.CyanGlow, VibeMintPalette.VibrantPurple, VibeMintPalette.NeonPink)),
                topLeft = Offset(0f, 0f),
                size = Size(splitX.coerceAtLeast(h), h),
                cornerRadius = CornerRadius(h / 2f, h / 2f)
            )
            drawCircle(
                color = VibeMintPalette.CrispWhite,
                radius = h * 0.48f,
                center = Offset(splitX.coerceIn(h / 2f, w - h / 2f), h / 2f)
            )
        }
        Text(
            text = metric.methodology,
            color = VibeMintPalette.MutedIce.copy(alpha = 0.90f),
            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 16.sp)
        )
    }
}
