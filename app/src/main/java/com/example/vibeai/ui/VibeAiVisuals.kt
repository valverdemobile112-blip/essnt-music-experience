package com.example.vibeai.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalEssntVisuals
import kotlinx.coroutines.delay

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
 * Renders the pearlescent soft wave backdrop matching VIBE AI reference panels with subtle breathing motion.
 */
@Composable
fun VibeAiPearlBackground(
    richWaveMesh: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val c = rememberVibeAiColors()
    val breathingOffset = if (richWaveMesh) {
        val transition = rememberInfiniteTransition(label = "vibe_ai_bg_breath")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "vibe_ai_bg_phase"
        ).value
    } else {
        0.5f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.bgBase)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val shift = (breathingOffset - 0.5f) * 0.06f

            // Soft top-right radial halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        c.bgMistPrimary.copy(alpha = if (richWaveMesh) 0.58f else 0.28f),
                        Color.Transparent
                    ),
                    center = Offset(w * (0.82f + shift), h * (0.14f - shift * 0.5f)),
                    radius = w * 0.88f
                ),
                center = Offset(w * (0.82f + shift), h * (0.14f - shift * 0.5f)),
                radius = w * 0.88f
            )

            // Soft bottom-left radial halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        c.bgMistSecondary.copy(alpha = if (richWaveMesh) 0.65f else 0.30f),
                        Color.Transparent
                    ),
                    center = Offset(w * (0.18f - shift), h * (0.84f + shift * 0.4f)),
                    radius = w * 0.92f
                ),
                center = Offset(w * (0.18f - shift), h * (0.84f + shift * 0.4f)),
                radius = w * 0.92f
            )

            if (richWaveMesh) {
                val fold1 = Path().apply {
                    moveTo(-w * 0.15f, h * (0.55f + shift * 0.5f))
                    cubicTo(
                        w * 0.25f, h * (0.38f - shift * 0.4f),
                        w * 0.68f, h * (0.68f + shift * 0.4f),
                        w * 1.15f, h * (0.42f - shift * 0.3f)
                    )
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
                    moveTo(-w * 0.1f, h * (0.12f - shift * 0.3f))
                    cubicTo(
                        w * 0.32f, h * (0.28f + shift * 0.3f),
                        w * 0.72f, h * (0.04f - shift * 0.3f),
                        w * 1.1f, h * (0.22f + shift * 0.3f)
                    )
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

internal data class VibeAiMarkdownTable(
    val headers: List<String>,
    val rows: List<List<String>>,
    val nextIndex: Int
)

internal fun tryParseMarkdownTable(lines: List<String>, startIndex: Int): VibeAiMarkdownTable? {
    if (startIndex + 1 >= lines.size) return null
    val headerLine = lines[startIndex].trim()
    val sepLine = lines[startIndex + 1].trim()
    if (!headerLine.contains('|') || !sepLine.contains('|')) return null
    val sepCells = sepLine.trim('|').split('|').map { it.trim() }
    if (sepCells.isEmpty() || sepCells.any { cell -> !cell.matches(Regex("^:?-{2,}:?$")) }) {
        return null
    }
    fun splitRow(line: String): List<String> =
        line.trim().trim('|').split('|').map { it.trim() }

    val headers = splitRow(headerLine)
    val rows = mutableListOf<List<String>>()
    var idx = startIndex + 2
    while (idx < lines.size) {
        val candidate = lines[idx].trim()
        if (!candidate.contains('|') || candidate.isBlank()) break
        val cells = splitRow(candidate)
        val padded = List(headers.size) { col -> cells.getOrElse(col) { "" } }
        rows.add(padded)
        idx++
    }
    return VibeAiMarkdownTable(headers = headers, rows = rows, nextIndex = idx)
}

/**
 * Rich Markdown renderer for VIBE AI responses directly over the pearlescent background (NO bubbles).
 * Supports headings, lists, blockquotes, horizontal rules, tables, fenced code blocks with copy,
 * inline code, bold, italic, strikethrough, links, and inline math formatting.
 */
@Composable
fun VibeAiMarkdownText(
    markdown: String,
    modifier: Modifier = Modifier
) {
    val c = rememberVibeAiColors()
    val lines = remember(markdown) { markdown.replace("\r\n", "\n").lines() }

    Column(
        verticalArrangement = Arrangement.spacedBy(7.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        var idx = 0
        while (idx < lines.size) {
            val rawLine = lines[idx]
            val trimmed = rawLine.trim()

            // Fenced code block with language badge & copy button
            if (trimmed.startsWith("```")) {
                val language = trimmed.removePrefix("```").trim()
                val codeLines = mutableListOf<String>()
                idx++
                while (idx < lines.size && !lines[idx].trim().startsWith("```")) {
                    codeLines.add(lines[idx])
                    idx++
                }
                if (idx < lines.size) idx++ // skip closing fence
                VibeAiCodeBlock(
                    language = language,
                    code = codeLines.joinToString("\n")
                )
                continue
            }

            // Markdown table block
            val table = tryParseMarkdownTable(lines, idx)
            if (table != null) {
                VibeAiMarkdownTableView(table = table)
                idx = table.nextIndex
                continue
            }

            if (trimmed.isBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                idx++
                continue
            }

            when {
                trimmed == "---" || trimmed == "***" || trimmed == "___" -> {
                    HorizontalDivider(
                        color = c.glassDivider,
                        thickness = 0.8.dp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
                trimmed.startsWith("### ") -> {
                    Text(
                        text = parseInlineMarkdown(trimmed.removePrefix("### "), c),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp
                        ),
                        color = c.inkPrimary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                trimmed.startsWith("## ") -> {
                    Text(
                        text = parseInlineMarkdown(trimmed.removePrefix("## "), c),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        ),
                        color = c.inkPrimary,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                trimmed.startsWith("# ") -> {
                    Text(
                        text = parseInlineMarkdown(trimmed.removePrefix("# "), c),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp
                        ),
                        color = c.inkPrimary,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                trimmed.startsWith("> ") -> {
                    val quoteBody = trimmed.removePrefix("> ").trimStart()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .padding(vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(2.dp))
                                .background(c.accentViolet.copy(alpha = 0.72f))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = parseInlineMarkdown(quoteBody, c),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontStyle = FontStyle.Italic,
                                lineHeight = 22.sp
                            ),
                            color = c.inkSecondary
                        )
                    }
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") -> {
                    val body = trimmed.drop(2).trimStart()
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = c.accentViolet,
                            modifier = Modifier.padding(end = 9.dp, top = 1.dp)
                        )
                        Text(
                            text = parseInlineMarkdown(body, c),
                            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
                            color = c.inkPrimary,
                            modifier = Modifier.weight(1f)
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
                            modifier = Modifier.width(26.dp)
                        )
                        Text(
                            text = parseInlineMarkdown(body, c),
                            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
                            color = c.inkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                else -> {
                    Text(
                        text = parseInlineMarkdown(trimmed, c),
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
                        color = c.inkPrimary
                    )
                }
            }
            idx++
        }
    }
}

@Composable
private fun VibeAiCodeBlock(
    language: String,
    code: String
) {
    val c = rememberVibeAiColors()
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1600L)
            copied = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(c.glassSurfaceStrong)
            .border(0.8.dp, c.glassBorder, RoundedCornerShape(14.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(c.chipBg)
                .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
        ) {
            Text(
                text = language.ifBlank { "código" }.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                ),
                color = c.inkSecondary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        clipboard.setText(AnnotatedString(code))
                        copied = true
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                    contentDescription = "Copiar código",
                    tint = if (copied) c.accentViolet else c.inkSecondary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (copied) "Copiado" else "Copiar",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (copied) c.accentViolet else c.inkSecondary
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(12.dp)
        ) {
            Text(
                text = code,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 19.sp
                ),
                color = c.inkPrimary
            )
        }
    }
}

@Composable
private fun VibeAiMarkdownTableView(table: VibeAiMarkdownTable) {
    val c = rememberVibeAiColors()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(c.glassSurfaceStrong)
            .border(0.8.dp, c.glassBorder, RoundedCornerShape(14.dp))
            .horizontalScroll(rememberScrollState())
    ) {
        // Header row
        Row(
            modifier = Modifier
                .background(c.chipBg)
                .padding(vertical = 8.dp, horizontal = 10.dp)
        ) {
            table.headers.forEach { h ->
                Text(
                    text = parseInlineMarkdown(h, c),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = c.inkPrimary,
                    modifier = Modifier
                        .widthIn(min = 96.dp, max = 210.dp)
                        .padding(horizontal = 8.dp)
                )
            }
        }
        table.rows.forEachIndexed { rIdx, row ->
            HorizontalDivider(color = c.glassDivider, thickness = 0.6.dp)
            Row(
                modifier = Modifier
                    .background(if (rIdx % 2 == 1) c.bgMistPrimary.copy(alpha = 0.20f) else Color.Transparent)
                    .padding(vertical = 8.dp, horizontal = 10.dp)
            ) {
                row.forEach { cell ->
                    Text(
                        text = parseInlineMarkdown(cell, c),
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = c.inkPrimary,
                        modifier = Modifier
                            .widthIn(min = 96.dp, max = 210.dp)
                            .padding(horizontal = 8.dp)
                    )
                }
            }
        }
    }
}

private fun parseInlineMarkdown(
    input: String,
    c: VibeAiColors
): AnnotatedString {
    val ink = c.inkPrimary
    val codeBg = c.chipBg
    val accent = c.accentViolet
    return buildAnnotatedString {
        var i = 0
        while (i < input.length) {
            when {
                // Bold **text**
                input.startsWith("**", i) -> {
                    val end = input.indexOf("**", i + 2)
                    if (end > i + 2) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = ink)) {
                            append(input.substring(i + 2, end))
                        }
                        i = end + 2
                    } else {
                        append(input[i]); i++
                    }
                }
                // Strikethrough ~~text~~
                input.startsWith("~~", i) -> {
                    val end = input.indexOf("~~", i + 2)
                    if (end > i + 2) {
                        withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = c.inkSecondary)) {
                            append(input.substring(i + 2, end))
                        }
                        i = end + 2
                    } else {
                        append(input[i]); i++
                    }
                }
                // Link [label](url)
                input[i] == '[' -> {
                    val closeBracket = input.indexOf(']', i + 1)
                    if (closeBracket > i + 1 && closeBracket + 1 < input.length && input[closeBracket + 1] == '(') {
                        val closeParen = input.indexOf(')', closeBracket + 2)
                        if (closeParen > closeBracket + 2) {
                            val label = input.substring(i + 1, closeBracket)
                            withStyle(SpanStyle(color = accent, textDecoration = TextDecoration.Underline, fontWeight = FontWeight.Medium)) {
                                append(label)
                            }
                            i = closeParen + 1
                        } else {
                            append(input[i]); i++
                        }
                    } else {
                        append(input[i]); i++
                    }
                }
                // Inline code `code`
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
                        append(input[i]); i++
                    }
                }
                // Inline math $expr$
                input[i] == '$' && (i + 1 < input.length && input[i + 1] != ' ') -> {
                    val end = input.indexOf('$', i + 1)
                    if (end > i + 1 && !input.substring(i + 1, end).contains(' ') || (end > i + 1 && input.substring(i + 1, end).any { it in "+-=^_/*()" })) {
                        withStyle(
                            SpanStyle(
                                fontFamily = FontFamily.Serif,
                                fontStyle = FontStyle.Italic,
                                background = codeBg.copy(alpha = 0.65f),
                                color = ink
                            )
                        ) {
                            append(" ${input.substring(i + 1, end)} ")
                        }
                        i = end + 1
                    } else {
                        append(input[i]); i++
                    }
                }
                // Italic *text*
                input[i] == '*' && (i + 1 < input.length && input[i + 1] != ' ') -> {
                    val end = input.indexOf('*', i + 1)
                    if (end > i + 1) {
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = ink)) {
                            append(input.substring(i + 1, end))
                        }
                        i = end + 1
                    } else {
                        append(input[i]); i++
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
