package com.example.vibeai.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalEssntVisuals

@Immutable
data class VibeAiColors(
    val isDark: Boolean,
    val bgBase: Color,
    val bgMistPrimary: Color,
    val bgMistSecondary: Color,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val glassBorder: Color,
    val glassDivider: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val userBubbleBg: Color,
    val userBubbleBorder: Color,
    val sendActiveBg: Color,
    val sendActiveIcon: Color,
    val sendInactiveBg: Color,
    val chipBg: Color,
    val chipBorder: Color,
    val toolCircleBg: Color,
    val accentViolet: Color,
    val accentPink: Color,
    val drawerScrim: Color,
    val drawerSurface: Color,
    val indicatorBar: Color
)

@Composable
fun rememberVibeAiColors(): VibeAiColors {
    val isDark = LocalEssntVisuals.current.isDark
    return remember(isDark) {
        if (!isDark) {
            VibeAiColors(
                isDark = false,
                bgBase = Color(0xFFFCFCFF),
                bgMistPrimary = Color(0xFFE7E2F7),
                bgMistSecondary = Color(0xFFF3ECFC),
                glassSurface = Color(0xEBFDFDFF),
                glassSurfaceStrong = Color(0xF7FFFFFF),
                glassBorder = Color(0xFFE4E4EE),
                glassDivider = Color(0xFFE3E3EC),
                inkPrimary = Color(0xFF17171D),
                inkSecondary = Color(0xFF6B6B78),
                userBubbleBg = Color(0xFFF1EFF7),
                userBubbleBorder = Color(0xFFE6E3F0),
                sendActiveBg = Color(0xFF111116),
                sendActiveIcon = Color(0xFFFFFFFF),
                sendInactiveBg = Color(0xFF9E9EAC),
                chipBg = Color(0xFFF3F1FA),
                chipBorder = Color(0xFFE3DFF2),
                toolCircleBg = Color(0xFFF3F3F8),
                accentViolet = Color(0xFF7B5CFF),
                accentPink = Color(0xFFFF4DA6),
                drawerScrim = Color(0x470B0B12),
                drawerSurface = Color(0xF5F6F5FA),
                indicatorBar = Color(0xFF141418)
            )
        } else {
            VibeAiColors(
                isDark = true,
                bgBase = Color(0xFF0A0A0F),
                bgMistPrimary = Color(0xFF1B1730),
                bgMistSecondary = Color(0xFF171226),
                glassSurface = Color(0xE016161E),
                glassSurfaceStrong = Color(0xF01C1C26),
                glassBorder = Color(0x2EFFFFFF),
                glassDivider = Color(0x24FFFFFF),
                inkPrimary = Color(0xFFF5F4FA),
                inkSecondary = Color(0xFFA0A0B2),
                userBubbleBg = Color(0xFF1E1D2B),
                userBubbleBorder = Color(0x38FFFFFF),
                sendActiveBg = Color(0xFFF5F4FA),
                sendActiveIcon = Color(0xFF0E0E13),
                sendInactiveBg = Color(0xFF47475A),
                chipBg = Color(0xFF1C1A29),
                chipBorder = Color(0x33FFFFFF),
                toolCircleBg = Color(0xFF232332),
                accentViolet = Color(0xFF9E85FF),
                accentPink = Color(0xFFFF6EBB),
                drawerScrim = Color(0x88000000),
                drawerSurface = Color(0xF515151E),
                indicatorBar = Color(0xFFF5F4FA)
            )
        }
    }
}

/**
 * Renders the pearlescent soft wave backdrop matching VIBE AI reference panels 1, 4, and 5.
 */
@Composable
fun VibeAiPearlBackground(
    richWaveMesh: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val c = rememberVibeAiColors()
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.bgBase)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft top-right radial halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        c.bgMistPrimary.copy(alpha = if (richWaveMesh) 0.58f else 0.28f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.82f, h * 0.14f),
                    radius = w * 0.85f
                ),
                center = Offset(w * 0.82f, h * 0.14f),
                radius = w * 0.85f
            )

            // Soft bottom-left radial halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        c.bgMistSecondary.copy(alpha = if (richWaveMesh) 0.65f else 0.30f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.18f, h * 0.84f),
                    radius = w * 0.90f
                ),
                center = Offset(w * 0.18f, h * 0.84f),
                radius = w * 0.90f
            )

            if (richWaveMesh) {
                // Silky diagonal satin wave folds seen in Panel 4 & Panel 5
                val fold1 = Path().apply {
                    moveTo(-w * 0.15f, h * 0.55f)
                    cubicTo(w * 0.25f, h * 0.38f, w * 0.68f, h * 0.68f, w * 1.15f, h * 0.42f)
                    lineTo(w * 1.15f, h * 0.78f)
                    cubicTo(w * 0.68f, h * 0.95f, w * 0.28f, h * 0.66f, -w * 0.15f, h * 0.86f)
                    close()
                }
                drawPath(
                    path = fold1,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            c.bgMistPrimary.copy(alpha = 0.44f),
                            c.bgMistSecondary.copy(alpha = 0.34f),
                            Color.Transparent
                        ),
                        start = Offset(0f, h * 0.42f),
                        end = Offset(w, h * 0.86f)
                    )
                )

                val fold2 = Path().apply {
                    moveTo(-w * 0.1f, h * 0.12f)
                    cubicTo(w * 0.32f, h * 0.28f, w * 0.72f, h * 0.04f, w * 1.1f, h * 0.22f)
                    lineTo(w * 1.1f, h * 0.40f)
                    cubicTo(w * 0.7f, h * 0.22f, w * 0.3f, h * 0.44f, -w * 0.1f, h * 0.28f)
                    close()
                }
                drawPath(
                    path = fold2,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            c.bgMistSecondary.copy(alpha = 0.36f),
                            Color.Transparent
                        ),
                        start = Offset(0f, h * 0.12f),
                        end = Offset(w, h * 0.40f)
                    )
                )
            }
        }
        content()
    }
}

/**
 * Clean lightweight Markdown renderer for VIBE AI responses directly over the pearlescent background.
 */
@Composable
fun VibeAiMarkdownText(
    markdown: String,
    modifier: Modifier = Modifier
) {
    val c = rememberVibeAiColors()
    val lines = remember(markdown) { markdown.replace("\r\n", "\n").lines() }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
    ) {
        var idx = 0
        while (idx < lines.size) {
            val rawLine = lines[idx]
            val trimmed = rawLine.trim()

            // Fenced code blocks
            if (trimmed.startsWith("```")) {
                val codeLines = mutableListOf<String>()
                idx++
                while (idx < lines.size && !lines[idx].trim().startsWith("```")) {
                    codeLines.add(lines[idx])
                    idx++
                }
                idx++ // skip closing fence
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.glassSurface)
                        .border(0.7.dp, c.glassBorder, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = codeLines.joinToString("\n"),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 18.sp
                        ),
                        color = c.inkPrimary
                    )
                }
                continue
            }

            if (trimmed.isBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                idx++
                continue
            }

            when {
                trimmed.startsWith("### ") -> {
                    Text(
                        text = parseInlineMarkdown(trimmed.removePrefix("### "), c.inkPrimary, c.chipBg),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = c.inkPrimary
                    )
                }
                trimmed.startsWith("## ") -> {
                    Text(
                        text = parseInlineMarkdown(trimmed.removePrefix("## "), c.inkPrimary, c.chipBg),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = c.inkPrimary
                    )
                }
                trimmed.startsWith("# ") -> {
                    Text(
                        text = parseInlineMarkdown(trimmed.removePrefix("# "), c.inkPrimary, c.chipBg),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = c.inkPrimary
                    )
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") -> {
                    val body = trimmed.drop(2).trimStart()
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = c.accentViolet,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = parseInlineMarkdown(body, c.inkPrimary, c.chipBg),
                            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
                            color = c.inkPrimary
                        )
                    }
                }
                trimmed.matches(Regex("^\\d+\\.\\s+.*")) -> {
                    val dot = trimmed.indexOf('.')
                    val prefix = trimmed.substring(0, dot + 1)
                    val body = trimmed.substring(dot + 1).trimStart()
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = prefix,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = c.accentViolet,
                            modifier = Modifier.width(24.dp)
                        )
                        Text(
                            text = parseInlineMarkdown(body, c.inkPrimary, c.chipBg),
                            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
                            color = c.inkPrimary
                        )
                    }
                }
                else -> {
                    Text(
                        text = parseInlineMarkdown(trimmed, c.inkPrimary, c.chipBg),
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
                        color = c.inkPrimary
                    )
                }
            }
            idx++
        }
    }
}

private fun parseInlineMarkdown(
    input: String,
    ink: Color,
    codeBg: Color
): AnnotatedString {
    return buildAnnotatedString {
        var i = 0
        while (i < input.length) {
            when {
                input.startsWith("**", i) -> {
                    val end = input.indexOf("**", i + 2)
                    if (end > i + 2) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = ink)) {
                            append(input.substring(i + 2, end))
                        }
                        i = end + 2
                    } else {
                        append(input[i])
                        i++
                    }
                }
                input[i] == '`' -> {
                    val end = input.indexOf('`', i + 1)
                    if (end > i + 1) {
                        withStyle(
                            SpanStyle(
                                fontFamily = FontFamily.Monospace,
                                background = codeBg,
                                color = ink
                            )
                        ) {
                            append(" ${input.substring(i + 1, end)} ")
                        }
                        i = end + 1
                    } else {
                        append(input[i])
                        i++
                    }
                }
                input[i] == '*' && (i + 1 < input.length && input[i + 1] != ' ') -> {
                    val end = input.indexOf('*', i + 1)
                    if (end > i + 1) {
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = ink)) {
                            append(input.substring(i + 1, end))
                        }
                        i = end + 1
                    } else {
                        append(input[i])
                        i++
                    }
                }
                else -> {
                    append(input[i])
                    i++
                }
            }
        }
    }
}
