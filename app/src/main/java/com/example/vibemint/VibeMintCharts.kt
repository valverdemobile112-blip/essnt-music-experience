package com.example.vibemint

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
import androidx.compose.foundation.layout.width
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
    spectrumBands: List<Float>,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "stageWave")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isPlaying) 3200 else 6400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h * 0.46f

        // 1. Deep black ambient depth radial glows using official VIBEATS spectrum
        drawRect(color = VibeMintPalette.Obsidian)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(chapter.accentStart.copy(alpha = 0.30f), Color.Transparent),
                center = Offset(cx - w * 0.18f, cy - h * 0.08f),
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = Offset(cx - w * 0.18f, cy - h * 0.08f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(chapter.accentEnd.copy(alpha = 0.26f), Color.Transparent),
                center = Offset(cx + w * 0.20f, cy + h * 0.10f),
                radius = w * 0.65f
            ),
            radius = w * 0.65f,
            center = Offset(cx + w * 0.20f, cy + h * 0.10f)
        )

        // 2. Concentric geometric depth rings
        val avgEnergy = spectrumBands.takeIf { it.isNotEmpty() }?.average()?.toFloat() ?: 0.25f
        val baseRadius = min(w, h) * 0.26f
        for (ring in 1..3) {
            val r = baseRadius * (0.75f + ring * 0.42f + avgEnergy * 0.18f * sin(phase + ring))
            drawCircle(
                color = VibeMintPalette.BrandSpectrum[(chapter.number + ring) % VibeMintPalette.BrandSpectrum.size]
                    .copy(alpha = (0.22f / ring).coerceIn(0.05f, 0.25f)),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = (2.4f / ring).dp.toPx())
            )
        }

        // 3. Dual synchronized harmonic audio waveforms
        val wavePathA = Path()
        val wavePathB = Path()
        val steps = 72
        for (s in 0..steps) {
            val frac = s / steps.toFloat()
            val x = frac * w
            val bandIdx = (frac * (spectrumBands.size - 1)).toInt().coerceIn(0, (spectrumBands.size - 1).coerceAtLeast(0))
            val energy = spectrumBands.getOrElse(bandIdx) { 0.2f }
            val env = sin(frac * PI).toFloat()
            val ampA = (16f + energy * 44f) * env * if (isPlaying) 1f else 0.45f
            val ampB = (12f + energy * 32f) * env * if (isPlaying) 1f else 0.4f
            val yA = cy + sin(frac * 10f + phase) * ampA
            val yB = cy + cos(frac * 8f - phase * 1.3f) * ampB
            if (s == 0) {
                wavePathA.moveTo(x, yA)
                wavePathB.moveTo(x, yB)
            } else {
                wavePathA.lineTo(x, yA)
                wavePathB.lineTo(x, yB)
            }
        }
        drawPath(
            path = wavePathA,
            brush = Brush.horizontalGradient(listOf(VibeMintPalette.ElectricBlue, VibeMintPalette.Magenta, VibeMintPalette.NeonPink)),
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = wavePathB,
            brush = Brush.horizontalGradient(listOf(VibeMintPalette.VibrantPurple.copy(alpha = 0.7f), VibeMintPalette.ElectricBlue.copy(alpha = 0.7f))),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )

        // 4. Bottom 24-band reactive frequency spectrum analyzer
        val count = spectrumBands.size.coerceAtLeast(1)
        val slotW = (w * 0.86f) / count
        val barW = (slotW * 0.56f).coerceAtLeast(4f)
        val startX = (w - slotW * count) / 2f
        val baselineY = h - 10.dp.toPx()
        val maxBarH = h * 0.26f

        spectrumBands.forEachIndexed { idx, value ->
            val clamped = value.coerceIn(0.06f, 1f)
            val bh = maxBarH * clamped
            val x = startX + idx * slotW + (slotW - barW) / 2f
            val y = baselineY - bh
            val c = VibeMintPalette.BrandSpectrum[idx % VibeMintPalette.BrandSpectrum.size]
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(c, c.copy(alpha = 0.35f))),
                topLeft = Offset(x, y),
                size = Size(barW, bh),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

@Composable
fun VibeConsistencyRing(
    percent: Int,
    label: String,
    accentStart: Color = VibeMintPalette.ElectricBlue,
    accentEnd: Color = VibeMintPalette.NeonPink,
    size: Dp = 96.dp,
    modifier: Modifier = Modifier
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(percent) {
        anim.animateTo(
            targetValue = (percent.coerceIn(0, 100) / 100f),
            animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(size)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeW = 9.dp.toPx()
                val pad = strokeW / 2f
                val arcSize = Size(this.size.width - strokeW, this.size.height - strokeW)
                drawArc(
                    color = Color.White.copy(alpha = 0.12f),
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
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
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
    val progress = remember { Animatable(0f) }
    LaunchedEffect(items) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(136.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 20.dp.toPx()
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
                            sweepAngle = (sweep - 2.2f).coerceAtLeast(0.5f),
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
                Text(
                    text = centerValue,
                    color = VibeMintPalette.CrispWhite,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
                Text(
                    text = centerSubtitle,
                    color = VibeMintPalette.MutedIce,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items.forEachIndexed { idx, entry ->
                val color = VibeMintPalette.BrandSpectrum[(entry.colorIndex + idx) % VibeMintPalette.BrandSpectrum.size]
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Text(
                        text = entry.label,
                        color = VibeMintPalette.CrispWhite,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${entry.percent}%",
                        color = color,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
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
        anim.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(224.dp)
        ) {
            Canvas(modifier = Modifier.size(196.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val maxR = min(cx, cy) * 0.88f
                val count = metrics.size

                // Concentric grid polygons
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
                    drawPath(
                        path = gridPath,
                        color = Color.White.copy(alpha = 0.13f),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                // Spokes
                for (i in 0 until count) {
                    val angle = -PI / 2.0 + (2.0 * PI * i / count)
                    drawLine(
                        color = Color.White.copy(alpha = 0.14f),
                        start = Offset(cx, cy),
                        end = Offset(cx + (maxR * cos(angle)).toFloat(), cy + (maxR * sin(angle)).toFloat()),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Data polygon
                val polyPath = Path()
                val pts = mutableListOf<Offset>()
                metrics.forEachIndexed { idx, m ->
                    val ratio = (m.percent.coerceIn(10, 100) / 100f) * anim.value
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
                            VibeMintPalette.ElectricBlue.copy(alpha = 0.42f),
                            VibeMintPalette.VibrantPurple.copy(alpha = 0.42f),
                            VibeMintPalette.NeonPink.copy(alpha = 0.42f)
                        )
                    )
                )
                drawPath(
                    path = polyPath,
                    brush = VibeMintPalette.BrandGradient,
                    style = Stroke(width = 2.4.dp.toPx())
                )
                pts.forEachIndexed { idx, pt ->
                    drawCircle(
                        color = VibeMintPalette.BrandSpectrum[idx % VibeMintPalette.BrandSpectrum.size],
                        radius = 4.5.dp.toPx(),
                        center = pt
                    )
                }
            }
        }

        // Axis value chips cleanly displayed without overlapping geometry
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            metrics.take(3).forEachIndexed { idx, m ->
                RadarLegendBadge(m, idx, Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            metrics.drop(3).take(3).forEachIndexed { idx, m ->
                RadarLegendBadge(m, idx + 3, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun RadarLegendBadge(
    item: LabelPercent,
    idx: Int,
    modifier: Modifier = Modifier
) {
    val accent = VibeMintPalette.BrandSpectrum[idx % VibeMintPalette.BrandSpectrum.size]
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(0.7.dp, accent.copy(alpha = 0.40f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(
            text = item.label,
            color = VibeMintPalette.MutedIce,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${item.percent}%",
            color = accent,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
fun VibeHorizontalBarChart(
    items: List<LabelPercent>,
    modifier: Modifier = Modifier
) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(items) {
        anim.snapTo(0f)
        anim.animateTo(1f, tween(800, easing = FastOutSlowInEasing))
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        items.forEachIndexed { idx, item ->
            val startColor = VibeMintPalette.BrandSpectrum[idx % VibeMintPalette.BrandSpectrum.size]
            val endColor = VibeMintPalette.BrandSpectrum[(idx + 1) % VibeMintPalette.BrandSpectrum.size]
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.label,
                        color = VibeMintPalette.CrispWhite,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.percent}%",
                        color = endColor,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.09f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((item.percent.coerceIn(0, 100) / 100f) * anim.value)
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(startColor, endColor)))
                    )
                }
            }
        }
    }
}

@Composable
fun VibeComparativeBalanceBar(
    dimension: DimensionComparison,
    modifier: Modifier = Modifier
) {
    val anim = remember { Animatable(0.5f) }
    LaunchedEffect(dimension.rightPct) {
        anim.animateTo(dimension.rightPct.coerceIn(5, 95) / 100f, tween(780, easing = FastOutSlowInEasing))
    }
    val leftPct = 100 - dimension.rightPct

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(VibeMintPalette.GlassDark.copy(alpha = 0.85f))
            .border(0.8.dp, VibeMintPalette.SubtleBorder, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "${dimension.leftLabel} · $leftPct%",
                color = VibeMintPalette.ElectricBlue,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = "${dimension.rightPct}% · ${dimension.rightLabel}",
                color = VibeMintPalette.NeonPink,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
        ) {
            val w = size.width
            val h = size.height
            val splitX = w * anim.value
            drawRoundRect(
                color = Color.White.copy(alpha = 0.10f),
                cornerRadius = CornerRadius(h / 2f, h / 2f),
                size = Size(w, h)
            )
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(VibeMintPalette.ElectricBlue, VibeMintPalette.VibrantPurple, VibeMintPalette.NeonPink)
                ),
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
            text = dimension.methodology,
            color = VibeMintPalette.MutedIce.copy(alpha = 0.82f),
            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 16.sp)
        )
    }
}

@Composable
fun VibeTrendSparkline(
    points: List<Int>,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return
    val anim = remember { Animatable(0f) }
    LaunchedEffect(points) {
        anim.snapTo(0f)
        anim.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
        ) {
            val w = size.width
            val h = size.height
            val padY = 12.dp.toPx()
            val usableH = (h - padY * 2f).coerceAtLeast(10f)
            val linePath = Path()
            val fillPath = Path()

            points.forEachIndexed { idx, value ->
                val x = (idx.toFloat() / (points.size - 1)) * w
                val norm = (value.coerceIn(0, 100) / 100f) * anim.value
                val y = padY + usableH * (1f - norm)
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
                if (idx == points.lastIndex) {
                    fillPath.lineTo(x, h)
                    fillPath.close()
                }
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    listOf(VibeMintPalette.Magenta.copy(alpha = 0.35f), Color.Transparent)
                )
            )
            drawPath(
                path = linePath,
                brush = VibeMintPalette.BrandGradient,
                style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
            )
            points.forEachIndexed { idx, value ->
                val x = (idx.toFloat() / (points.size - 1)) * w
                val norm = (value.coerceIn(0, 100) / 100f) * anim.value
                val y = padY + usableH * (1f - norm)
                drawCircle(
                    color = VibeMintPalette.BrandSpectrum[idx % VibeMintPalette.BrandSpectrum.size],
                    radius = 3.5.dp.toPx(),
                    center = Offset(x, y)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Cap. 1", color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.labelSmall)
            Text("Evolución por capítulo", color = VibeMintPalette.CrispWhite, style = MaterialTheme.typography.labelSmall)
            Text("Cap. 11", color = VibeMintPalette.MutedIce, style = MaterialTheme.typography.labelSmall)
        }
    }
}
