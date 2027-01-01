package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.navigation.MainTab

/**
 * Custom geometric navigation icons for VIBEATS 28.1.0 matching the exact silhouettes
 * and optical balance of the redesigned navigation set while honoring VIBEATS' own
 * dynamic Liquid Glass tint, active/inactive states, and accessibility labels.
 */
@Composable
fun VibeNavIcon(
    tab: MainTab,
    selected: Boolean,
    tint: Color,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { this.contentDescription = contentDescription }
    ) {
        when (tab) {
            MainTab.HOME -> drawHomeIcon(tint, selected)
            MainTab.EXPLORE -> drawExploreIcon(tint, selected)
            MainTab.RADIO -> drawRadioIcon(tint, selected)
            MainTab.LIBRARY -> drawLibraryIcon(tint, selected)
            MainTab.SEARCH -> drawSearchIcon(tint, selected)
        }
    }
}

/**
 * Inicio: solid peaked-roof house silhouette with softly rounded corners and centered
 * bottom rectangular doorway cutout (EvenOdd fill avoids saveLayer cost over glass).
 */
private fun DrawScope.drawHomeIcon(tint: Color, selected: Boolean) {
    val s = size.minDimension
    val ox = (size.width - s) / 2f
    val oy = (size.height - s) / 2f
    fun x(v: Float) = ox + s * v
    fun y(v: Float) = oy + s * v

    val houseOuter = Path().apply {
        // Peak with subtle curve
        moveTo(x(0.455f), y(0.118f))
        quadraticTo(x(0.50f), y(0.080f), x(0.545f), y(0.118f))
        // Right roof slope
        lineTo(x(0.870f), y(0.400f))
        quadraticTo(x(0.905f), y(0.432f), x(0.905f), y(0.482f))
        // Right wall to bottom-right rounded corner
        lineTo(x(0.905f), y(0.815f))
        quadraticTo(x(0.905f), y(0.895f), x(0.825f), y(0.895f))
        // Bottom edge
        lineTo(x(0.175f), y(0.895f))
        // Bottom-left rounded corner
        quadraticTo(x(0.095f), y(0.895f), x(0.095f), y(0.815f))
        // Left wall
        lineTo(x(0.095f), y(0.482f))
        quadraticTo(x(0.095f), y(0.432f), x(0.130f), y(0.400f))
        close()
    }

    if (selected) {
        val combined = Path().apply {
            fillType = PathFillType.EvenOdd
            addPath(houseOuter)
            // Centered rectangular doorway cutout with softly rounded top corners
            addRoundRect(
                RoundRect(
                    left = x(0.395f),
                    top = y(0.595f),
                    right = x(0.605f),
                    bottom = y(0.902f),
                    topLeftCornerRadius = CornerRadius(s * 0.040f, s * 0.040f),
                    topRightCornerRadius = CornerRadius(s * 0.040f, s * 0.040f),
                    bottomRightCornerRadius = CornerRadius(0f, 0f),
                    bottomLeftCornerRadius = CornerRadius(0f, 0f)
                )
            )
        }
        drawPath(path = combined, color = tint)
    } else {
        val strokeW = s * 0.074f
        drawPath(
            path = houseOuter,
            color = tint,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        val door = Path().apply {
            moveTo(x(0.405f), y(0.890f))
            lineTo(x(0.405f), y(0.625f))
            quadraticTo(x(0.405f), y(0.585f), x(0.445f), y(0.585f))
            lineTo(x(0.555f), y(0.585f))
            quadraticTo(x(0.595f), y(0.585f), x(0.595f), y(0.625f))
            lineTo(x(0.595f), y(0.890f))
        }
        drawPath(
            path = door,
            color = tint,
            style = Stroke(width = strokeW * 0.92f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Explorar: clean 2x2 grid of four evenly spaced rounded squares.
 */
private fun DrawScope.drawExploreIcon(tint: Color, selected: Boolean) {
    val s = size.minDimension
    val ox = (size.width - s) / 2f
    val oy = (size.height - s) / 2f
    val pad = s * 0.115f
    val gap = s * 0.088f
    val cell = (s - pad * 2f - gap) / 2f
    val corner = CornerRadius(s * 0.082f, s * 0.082f)
    val strokeW = s * 0.070f

    val positions = listOf(
        Offset(ox + pad, oy + pad),
        Offset(ox + pad + cell + gap, oy + pad),
        Offset(ox + pad, oy + pad + cell + gap),
        Offset(ox + pad + cell + gap, oy + pad + cell + gap)
    )

    positions.forEach { topLeft ->
        if (selected) {
            drawRoundRect(
                color = tint,
                topLeft = topLeft,
                size = Size(cell, cell),
                cornerRadius = corner
            )
        } else {
            drawRoundRect(
                color = tint,
                topLeft = Offset(topLeft.x + strokeW * 0.4f, topLeft.y + strokeW * 0.4f),
                size = Size(cell - strokeW * 0.8f, cell - strokeW * 0.8f),
                cornerRadius = CornerRadius(s * 0.072f, s * 0.072f),
                style = Stroke(width = strokeW)
            )
        }
    }
}

/**
 * Radio: centered solid dot flanked symmetrically by two curved broadcast arcs on the
 * left and two on the right (( • )).
 */
private fun DrawScope.drawRadioIcon(tint: Color, selected: Boolean) {
    val s = size.minDimension
    val cx = size.width / 2f
    val cy = size.height / 2f
    val dotRadius = s * if (selected) 0.082f else 0.072f
    val strokeW = s * if (selected) 0.076f else 0.064f

    // Center broadcast dot
    drawCircle(
        color = tint,
        radius = dotRadius,
        center = Offset(cx, cy)
    )

    // Inner arcs
    val innerR = s * 0.245f
    val innerSize = Size(innerR * 2f, innerR * 2f)
    val innerTopLeft = Offset(cx - innerR, cy - innerR)
    val arcStyle = Stroke(width = strokeW, cap = StrokeCap.Round)
    drawArc(color = tint, startAngle = 142f, sweepAngle = 76f, useCenter = false, topLeft = innerTopLeft, size = innerSize, style = arcStyle)
    drawArc(color = tint, startAngle = -38f, sweepAngle = 76f, useCenter = false, topLeft = innerTopLeft, size = innerSize, style = arcStyle)

    // Outer arcs
    val outerR = s * 0.415f
    val outerSize = Size(outerR * 2f, outerR * 2f)
    val outerTopLeft = Offset(cx - outerR, cy - outerR)
    drawArc(color = tint, startAngle = 146f, sweepAngle = 68f, useCenter = false, topLeft = outerTopLeft, size = outerSize, style = arcStyle)
    drawArc(color = tint, startAngle = -34f, sweepAngle = 68f, useCenter = false, topLeft = outerTopLeft, size = outerSize, style = arcStyle)
}

/**
 * Biblioteca: solid rounded-rectangle front card with two progressively shorter
 * centered horizontal tab bars resting cleanly above it.
 */
private fun DrawScope.drawLibraryIcon(tint: Color, selected: Boolean) {
    val s = size.minDimension
    val ox = (size.width - s) / 2f
    val oy = (size.height - s) / 2f
    fun x(v: Float) = ox + s * v
    fun y(v: Float) = oy + s * v

    val barStroke = s * if (selected) 0.062f else 0.056f

    // Top-most shortest tab bar
    drawLine(
        color = tint,
        start = Offset(x(0.32f), y(0.115f)),
        end = Offset(x(0.68f), y(0.115f)),
        strokeWidth = barStroke,
        cap = StrokeCap.Round
    )
    // Middle tab bar (wider than top, narrower than main card)
    drawLine(
        color = tint,
        start = Offset(x(0.24f), y(0.228f)),
        end = Offset(x(0.76f), y(0.228f)),
        strokeWidth = barStroke,
        cap = StrokeCap.Round
    )

    // Main front card
    val cardLeft = x(0.165f)
    val cardTop = y(0.335f)
    val cardW = s * 0.670f
    val cardH = s * 0.560f
    val corner = CornerRadius(s * 0.105f, s * 0.105f)

    if (selected) {
        drawRoundRect(
            color = tint,
            topLeft = Offset(cardLeft, cardTop),
            size = Size(cardW, cardH),
            cornerRadius = corner
        )
    } else {
        val strokeW = s * 0.068f
        drawRoundRect(
            color = tint,
            topLeft = Offset(cardLeft + strokeW * 0.5f, cardTop + strokeW * 0.5f),
            size = Size(cardW - strokeW, cardH - strokeW),
            cornerRadius = CornerRadius(s * 0.095f, s * 0.095f),
            style = Stroke(width = strokeW)
        )
    }
}

/**
 * Buscar: clean geometric magnifying glass with balanced ring stroke and angled
 * rounded-cap handle.
 */
private fun DrawScope.drawSearchIcon(tint: Color, selected: Boolean) {
    val s = size.minDimension
    val ox = (size.width - s) / 2f
    val oy = (size.height - s) / 2f
    val strokeW = s * if (selected) 0.092f else 0.074f
    val center = Offset(ox + s * 0.435f, oy + s * 0.435f)
    val radius = s * 0.305f

    drawCircle(
        color = tint,
        radius = radius,
        center = center,
        style = Stroke(width = strokeW)
    )

    // Angled handle extending at 45 degrees from lower-right edge of the ring
    val diag = 0.70710678f
    val startOffset = radius + strokeW * 0.08f
    val handleStart = Offset(center.x + startOffset * diag, center.y + startOffset * diag)
    val handleEnd = Offset(ox + s * 0.865f, oy + s * 0.865f)
    drawLine(
        color = tint,
        start = handleStart,
        end = handleEnd,
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )
}
