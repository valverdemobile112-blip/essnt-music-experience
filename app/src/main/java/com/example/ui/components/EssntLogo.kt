package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalEssntVisuals

/**
 * The official ESSNT MUSIC isotipo: three parallel slanted fluid waves
 * derived verbatim from the original Logo.tsx Bézier geometry.
 */
@Composable
fun EssntLogo(
    size: Dp = 36.dp,
    color: Color? = null,
    pearlescent: Boolean = false,
    modifier: Modifier = Modifier
) {
    val visuals = LocalEssntVisuals.current
    val fill = color ?: visuals.foreground
    Canvas(
        modifier = modifier
            .size(width = size * 1.52f, height = size)
            .semantics { contentDescription = "ESSNT MUSIC" }
    ) {
        val viewMinX = -222f
        val viewMinY = -4f
        val viewWidth = 660f
        val viewHeight = 358f
        val scaleX = this.size.width / viewWidth
        val scaleY = this.size.height / viewHeight

        val wave = Path().apply {
            moveTo(0f, 97f)
            cubicTo(60f, 40f, 150f, -5f, 230f, 5f)
            cubicTo(300f, 14f, 360f, 50f, 435f, 28f)
            cubicTo(395f, 85f, 350f, 115f, 300f, 110f)
            cubicTo(230f, 103f, 190f, 65f, 110f, 72f)
            cubicTo(70f, 75f, 30f, 85f, 0f, 97f)
            close()
        }

        val brush = if (pearlescent) {
            Brush.linearGradient(
                colors = listOf(Color(0xFFFFFFFF), Color(0xFFE7E5E0), Color(0xFFD6D4CE))
            )
        } else null

        withTransform({
            scale(scaleX, scaleY, pivot = androidx.compose.ui.geometry.Offset.Zero)
            translate(-viewMinX, -viewMinY)
        }) {
            repeat(3) { i ->
                withTransform({
                    translate(left = -110f * i, top = 118f * i)
                }) {
                    if (brush != null) {
                        drawPath(wave, brush = brush)
                    } else {
                        drawPath(wave, color = fill)
                    }
                }
            }
        }
    }
}
