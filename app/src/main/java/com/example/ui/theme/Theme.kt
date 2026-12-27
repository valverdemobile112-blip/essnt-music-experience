package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

// Pure White Light & Deep Black Dark tokens for ESSNT MUSIC 2.0
val PearlWhite = Color(0xFFF4F2EE)
val PureWhite = Color(0xFFFFFFFF)
val DeepBlack = Color(0xFF000000)
val CharcoalSurface = Color(0xFF121214)
val CharcoalElevated = Color(0xFF1C1C1F)
val CharcoalBorder = Color(0xFF2B2B2F)
val PearlBorder = Color(0xFFE6E6E8)
val PearlSurface = Color(0xFFF5F5F7)
val PearlMuted = Color(0xFFECECEF)
val LightMutedText = Color(0xFF636368)
val DarkMutedText = Color(0xFF9A9AA0)
val DestructiveLight = Color(0xFFC81E28)
val DestructiveDark = Color(0xFFFF5A50)

// Accent options selectable in Settings -> Apariencia
enum class AccentPreset(val key: String, val label: String, val light: Color, val dark: Color) {
    MONO("mono", "Monocromo ESSNT", Color(0xFF0A0A0B), Color(0xFFF4F2EE)),
    CRIMSON("crimson", "Carmesí", Color(0xFFD92647), Color(0xFFFF4F6D)),
    COBALT("cobalt", "Cobalto", Color(0xFF1E4EE0), Color(0xFF5D8BFF)),
    AMBER("amber", "Ámbar", Color(0xFFB55D0F), Color(0xFFF5A142)),
    EMERALD("emerald", "Esmeralda", Color(0xFF127A5A), Color(0xFF42D6A4));

    companion object {
        fun fromKey(key: String?): AccentPreset = entries.firstOrNull { it.key == key } ?: MONO
    }
}

@Immutable
data class EssntVisuals(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val foreground: Color,
    val mutedForeground: Color,
    val border: Color,
    val accent: Color,
    val accentForeground: Color,
    val glassFill: Color,
    val glassFillStrong: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    val glassAlphaScale: Float,
    val blurStrength: Float,
    val reduceMotion: Boolean,
    val highContrastPlayer: Boolean,
    val cardRadius: Int,
    val fontScale: Float,
    val destructive: Color
)

val LocalEssntVisuals = staticCompositionLocalOf {
    EssntVisuals(
        isDark = true,
        background = DeepBlack,
        surface = CharcoalSurface,
        surfaceElevated = CharcoalElevated,
        foreground = PearlWhite,
        mutedForeground = DarkMutedText,
        border = CharcoalBorder,
        accent = PearlWhite,
        accentForeground = DeepBlack,
        glassFill = Color(0xB8161618),
        glassFillStrong = Color(0xD91A1A1D),
        glassBorder = Color(0x2EFFFFFF),
        glassHighlight = Color(0x24FFFFFF),
        glassAlphaScale = 1f,
        blurStrength = 1f,
        reduceMotion = false,
        highContrastPlayer = false,
        cardRadius = 22,
        fontScale = 1f,
        destructive = DestructiveDark
    )
}

object OnArt {
    val fg = Color(0xFFF4F2EE)
    val dim = Color(0xB8F4F2EE)
    val faint = Color(0x61F4F2EE)
    val fill = Color(0x2BF4F2EE)
    val line = Color(0x26F4F2EE)
    val deep = Color(0xFF050506)
    val scrim = Color(0x70000000)
}

val GeistFontFamily = FontFamily(
    Font(R.font.geist, FontWeight.Normal),
    Font(R.font.geist, FontWeight.Medium),
    Font(R.font.geist, FontWeight.SemiBold),
    Font(R.font.geist, FontWeight.Bold)
)

fun essntTypography(scale: Float = 1f): Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = GeistFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (42f * scale).sp,
        lineHeight = (48f * scale).sp,
        letterSpacing = (-1.0).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = GeistFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (34f * scale).sp,
        lineHeight = (40f * scale).sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = GeistFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (24f * scale).sp,
        lineHeight = (30f * scale).sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = GeistFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (20f * scale).sp,
        lineHeight = (26f * scale).sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = GeistFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (16f * scale).sp,
        lineHeight = (22f * scale).sp
    ),
    titleSmall = TextStyle(
        fontFamily = GeistFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (14f * scale).sp,
        lineHeight = (19f * scale).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = GeistFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (16f * scale).sp,
        lineHeight = (22f * scale).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = GeistFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (14f * scale).sp,
        lineHeight = (20f * scale).sp
    ),
    bodySmall = TextStyle(
        fontFamily = GeistFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (12f * scale).sp,
        lineHeight = (17f * scale).sp
    ),
    labelLarge = TextStyle(
        fontFamily = GeistFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (14f * scale).sp,
        lineHeight = (18f * scale).sp
    ),
    labelMedium = TextStyle(
        fontFamily = GeistFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (12f * scale).sp,
        lineHeight = (16f * scale).sp
    ),
    labelSmall = TextStyle(
        fontFamily = GeistFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (11f * scale).sp,
        lineHeight = (14f * scale).sp,
        letterSpacing = 0.4.sp
    )
)

fun essntShapes(cardRadius: Int = 22) = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(cardRadius.dp),
    large = RoundedCornerShape((cardRadius + 6).dp)
)

@Composable
fun EssntTheme(
    themeMode: String = "system",
    accentKey: String = "mono",
    glassLevel: String = "balanced",
    blurLevel: String = "high",
    cardStyle: String = "rounded",
    reduceMotion: Boolean = false,
    highContrastPlayer: Boolean = false,
    largeText: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    val accentPreset = AccentPreset.fromKey(accentKey)
    val accentColor = if (isDark) accentPreset.dark else accentPreset.light
    val accentFg = if (isDark) {
        if (accentPreset == AccentPreset.MONO) DeepBlack else DeepBlack
    } else {
        PureWhite
    }

    val glassAlphaScale = when (glassLevel) {
        "subtle" -> 0.92f
        "ultra" -> 0.68f
        else -> 0.80f
    }
    val blurStrength = when (blurLevel) {
        "low" -> 0.5f
        "medium" -> 0.8f
        else -> 1f
    }
    val cardRadius = when (cardStyle) {
        "sharp" -> 12
        "pill" -> 28
        else -> 22
    }
    val fontScale = if (largeText) 1.12f else 1f

    val visuals = if (isDark) {
        EssntVisuals(
            isDark = true,
            background = DeepBlack,
            surface = CharcoalSurface,
            surfaceElevated = CharcoalElevated,
            foreground = PureWhite,
            mutedForeground = DarkMutedText,
            border = CharcoalBorder,
            accent = accentColor,
            accentForeground = accentFg,
            glassFill = Color(0xFF161619).copy(alpha = (0.78f * glassAlphaScale).coerceIn(0.55f, 0.92f)),
            glassFillStrong = Color(0xFF1B1B1F).copy(alpha = (0.90f * glassAlphaScale).coerceIn(0.68f, 0.95f)),
            glassBorder = Color.White.copy(alpha = 0.16f),
            glassHighlight = Color.White.copy(alpha = 0.14f),
            glassAlphaScale = glassAlphaScale,
            blurStrength = blurStrength,
            reduceMotion = reduceMotion,
            highContrastPlayer = highContrastPlayer,
            cardRadius = cardRadius,
            fontScale = fontScale,
            destructive = DestructiveDark
        )
    } else {
        EssntVisuals(
            isDark = false,
            background = PureWhite,
            surface = PearlSurface,
            surfaceElevated = PearlMuted,
            foreground = Color(0xFF0A0A0B),
            mutedForeground = LightMutedText,
            border = PearlBorder,
            accent = accentColor,
            accentForeground = accentFg,
            glassFill = Color.White.copy(alpha = (0.82f * glassAlphaScale).coerceIn(0.62f, 0.94f)),
            glassFillStrong = Color.White.copy(alpha = (0.92f * glassAlphaScale).coerceIn(0.75f, 0.96f)),
            glassBorder = Color.Black.copy(alpha = 0.08f),
            glassHighlight = Color.White.copy(alpha = 0.72f),
            glassAlphaScale = glassAlphaScale,
            blurStrength = blurStrength,
            reduceMotion = reduceMotion,
            highContrastPlayer = highContrastPlayer,
            cardRadius = cardRadius,
            fontScale = fontScale,
            destructive = DestructiveLight
        )
    }

    val colorScheme: ColorScheme = if (isDark) {
        darkColorScheme(
            primary = visuals.accent,
            onPrimary = visuals.accentForeground,
            secondary = CharcoalElevated,
            onSecondary = PureWhite,
            background = DeepBlack,
            onBackground = PureWhite,
            surface = CharcoalSurface,
            onSurface = PureWhite,
            surfaceVariant = CharcoalElevated,
            onSurfaceVariant = DarkMutedText,
            outline = CharcoalBorder,
            error = DestructiveDark,
            onError = DeepBlack
        )
    } else {
        lightColorScheme(
            primary = visuals.accent,
            onPrimary = visuals.accentForeground,
            secondary = PearlMuted,
            onSecondary = Color(0xFF0A0A0B),
            background = PureWhite,
            onBackground = Color(0xFF0A0A0B),
            surface = PearlSurface,
            onSurface = Color(0xFF0A0A0B),
            surfaceVariant = PearlMuted,
            onSurfaceVariant = LightMutedText,
            outline = PearlBorder,
            error = DestructiveLight,
            onError = PureWhite
        )
    }

    CompositionLocalProvider(LocalEssntVisuals provides visuals) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = essntTypography(fontScale),
            shapes = essntShapes(cardRadius),
            content = content
        )
    }
}

fun mixColor(a: Color, b: Color, amount: Float): Color {
    val t = amount.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * t,
        green = a.green + (b.green - a.green) * t,
        blue = a.blue + (b.blue - a.blue) * t,
        alpha = a.alpha + (b.alpha - a.alpha) * t
    )
}

fun parseHexColor(hex: String, fallback: Color = Color(0xFF2B2B30)): Color {
    return runCatching {
        val cleaned = hex.removePrefix("#")
        val value = cleaned.toLong(16)
        when (cleaned.length) {
            6 -> Color(value or 0xFF000000L)
            8 -> Color(value)
            else -> fallback
        }
    }.getOrDefault(fallback)
}
