package com.example.vibemint

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.data.YouTubeTrack
import kotlinx.serialization.Serializable

/**
 * Official VIBEATS visual tokens scoped exclusively to vibeMIT 4.
 * Preserves the exact chromatic identity of the official VIBEATS v2 emblem
 * expanded with vibrant Spotify Wrapped-inspired gradient backdrops.
 */
object VibeMintPalette {
    val DeepBlack = Color(0xFF000000)
    val Obsidian = Color(0xFF06040D)
    val GlassDark = Color(0xFF120C22)
    val GlassElevated = Color(0xFF1D1336)
    val ElectricBlue = Color(0xFF2979FF)
    val CyanGlow = Color(0xFF00E5FF)
    val IntenseViolet = Color(0xFF6D28D9)
    val VibrantPurple = Color(0xFF9333EA)
    val Magenta = Color(0xFFD946EF)
    val NeonPink = Color(0xFFFF1EB8)
    val CoralPulse = Color(0xFFFF4D79)
    val CrispWhite = Color(0xFFFFFFFF)
    val MutedIce = Color(0xFFE2E8F0)
    val SubtleBorder = Color(0x38FFFFFF)

    val BrandSpectrum: List<Color> = listOf(
        ElectricBlue,
        IntenseViolet,
        VibrantPurple,
        Magenta,
        NeonPink
    )

    val BrandGradient: Brush = Brush.linearGradient(BrandSpectrum)
}

enum class AmbientPreset(
    val label: String,
    val styleSubtitle: String,
    val baseFreqHz: Float,
    val harmonicRatios: List<Float>,
    val tempoBpm: Float,
    val warmth: Float
) {
    CINEMATIC_OPENING(
        label = "Pulso de Apertura",
        styleSubtitle = "Transición armónica inicial",
        baseFreqHz = 110.0f,
        harmonicRatios = listOf(1.0f, 1.5f, 2.0f, 2.25f),
        tempoBpm = 104f,
        warmth = 0.72f
    ),
    YEAR_PULSE(
        label = "Ritmo Anual",
        styleSubtitle = "Pulso visual de cifras reales",
        baseFreqHz = 130.81f,
        harmonicRatios = listOf(1.0f, 1.25f, 1.5f, 2.0f),
        tempoBpm = 112f,
        warmth = 0.65f
    ),
    ARTIST_SPOTLIGHT(
        label = "Podio de Artistas",
        styleSubtitle = "Escenario sincronizado con tus artistas",
        baseFreqHz = 146.83f,
        harmonicRatios = listOf(1.0f, 1.5f, 2.0f, 3.0f),
        tempoBpm = 116f,
        warmth = 0.60f
    ),
    ANTHEM_DRIVE(
        label = "Clímax de Himnos",
        styleSubtitle = "Energía de tus canciones #1",
        baseFreqHz = 164.81f,
        harmonicRatios = listOf(1.0f, 1.2f, 1.5f, 2.4f),
        tempoBpm = 122f,
        warmth = 0.54f
    ),
    ALBUM_GALLERY(
        label = "Galería de Portadas",
        styleSubtitle = "Flujo de discos verificados",
        baseFreqHz = 123.47f,
        harmonicRatios = listOf(1.0f, 1.25f, 1.5f, 2.25f),
        tempoBpm = 98f,
        warmth = 0.80f
    ),
    TASTE_MOSAIC(
        label = "Mosaico Cromático",
        styleSubtitle = "Capas de tus géneros favoritos",
        baseFreqHz = 138.59f,
        harmonicRatios = listOf(1.0f, 1.5f, 2.0f, 2.5f),
        tempoBpm = 110f,
        warmth = 0.62f
    ),
    MONTHLY_TIMELINE(
        label = "Travesía de 12 Meses",
        styleSubtitle = "Cadencia evolutiva mensual",
        baseFreqHz = 116.54f,
        harmonicRatios = listOf(1.0f, 1.25f, 1.5f, 1.875f),
        tempoBpm = 102f,
        warmth = 0.76f
    ),
    DISCOVERY_SPARK(
        label = "Horizonte de Hallazgos",
        styleSubtitle = "Brillo de nuevos descubrimientos",
        baseFreqHz = 174.61f,
        harmonicRatios = listOf(1.0f, 1.25f, 1.5f, 2.25f, 3.0f),
        tempoBpm = 118f,
        warmth = 0.52f
    ),
    DEEP_METRICS(
        label = "Analítica Rítmica",
        styleSubtitle = "Visualización estadística continua",
        baseFreqHz = 146.83f,
        harmonicRatios = listOf(1.0f, 1.5f, 2.0f, 2.667f),
        tempoBpm = 114f,
        warmth = 0.52f
    ),
    IDENTITY_AURORA(
        label = "Aura de Identidad",
        styleSubtitle = "Resonancia de tu perfil musical",
        baseFreqHz = 130.81f,
        harmonicRatios = listOf(1.0f, 1.2f, 1.5f, 1.875f),
        tempoBpm = 96f,
        warmth = 0.84f
    ),
    GRAND_FINALE(
        label = "Cierre Musical",
        styleSubtitle = "Desfile final de portadas e himnos",
        baseFreqHz = 164.81f,
        harmonicRatios = listOf(1.0f, 1.25f, 1.5f, 2.0f, 3.0f),
        tempoBpm = 120f,
        warmth = 0.74f
    )
}

/**
 * Exact 11 chapters summing to 1200 seconds (20:00 minutes exact).
 * Pure music + visuals: ZERO AI voice, ZERO TTS, ZERO questionnaires.
 */
enum class VibeMintChapter(
    val number: Int,
    val codeTitle: String,
    val displayTitle: String,
    val subtitle: String,
    val startSec: Int,
    val endSec: Int,
    val ambientPreset: AmbientPreset,
    val accentStart: Color,
    val accentEnd: Color,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val beatCount: Int
) {
    INTRODUCTION(
        number = 1,
        codeTitle = "01 · INTRODUCTION",
        displayTitle = "Presentación de vibeMIT 4",
        subtitle = "Tu año musical en 20 minutos continuos · pura música y visual",
        startSec = 0,
        endSec = 60,
        ambientPreset = AmbientPreset.CINEMATIC_OPENING,
        accentStart = VibeMintPalette.ElectricBlue,
        accentEnd = VibeMintPalette.NeonPink,
        bgTop = Color(0xFF0A2472),
        bgMid = Color(0xFF4C1D95),
        bgBottom = Color(0xFF070412),
        beatCount = 3
    ),
    YOUR_YEAR_IN_MUSIC(
        number = 2,
        codeTitle = "02 · YOUR YEAR IN MUSIC",
        displayTitle = "Tu año en cifras reales",
        subtitle = "Tiempo real, canciones únicas y constancia musical",
        startSec = 60,
        endSec = 150,
        ambientPreset = AmbientPreset.YEAR_PULSE,
        accentStart = VibeMintPalette.CyanGlow,
        accentEnd = VibeMintPalette.VibrantPurple,
        bgTop = Color(0xFF0B3B78),
        bgMid = Color(0xFF2E1065),
        bgBottom = Color(0xFF050816),
        beatCount = 3
    ),
    YOUR_TOP_ARTISTS(
        number = 3,
        codeTitle = "03 · YOUR TOP ARTISTS",
        displayTitle = "Tus artistas más escuchados",
        subtitle = "Cada posición del podio suena con su música real",
        startSec = 150,
        endSec = 270,
        ambientPreset = AmbientPreset.ARTIST_SPOTLIGHT,
        accentStart = VibeMintPalette.ElectricBlue,
        accentEnd = VibeMintPalette.Magenta,
        bgTop = Color(0xFF3B0764),
        bgMid = Color(0xFF9D174D),
        bgBottom = Color(0xFF090414),
        beatCount = 4
    ),
    YOUR_TOP_SONGS(
        number = 4,
        codeTitle = "04 · YOUR TOP SONGS",
        displayTitle = "Tus canciones más reproducidas",
        subtitle = "Tu himno principal, el ranking y tus favoritas sonando en vivo",
        startSec = 270,
        endSec = 390,
        ambientPreset = AmbientPreset.ANTHEM_DRIVE,
        accentStart = VibeMintPalette.NeonPink,
        accentEnd = VibeMintPalette.ElectricBlue,
        bgTop = Color(0xFF831843),
        bgMid = Color(0xFF581C87),
        bgBottom = Color(0xFF0B0412),
        beatCount = 4
    ),
    YOUR_ALBUMS(
        number = 5,
        codeTitle = "05 · YOUR ALBUMS",
        displayTitle = "Tus álbumes predominantes",
        subtitle = "Portadas originales y música de tus discos verificados",
        startSec = 390,
        endSec = 480,
        ambientPreset = AmbientPreset.ALBUM_GALLERY,
        accentStart = VibeMintPalette.ElectricBlue,
        accentEnd = VibeMintPalette.CyanGlow,
        bgTop = Color(0xFF1E1B4B),
        bgMid = Color(0xFF1D4ED8),
        bgBottom = Color(0xFF050714),
        beatCount = 3
    ),
    YOUR_MUSICAL_TASTE(
        number = 6,
        codeTitle = "06 · YOUR MUSICAL TASTE",
        displayTitle = "Tu gusto y distribución musical",
        subtitle = "Géneros que dominaron tu año con sus temas en rotación",
        startSec = 480,
        endSec = 600,
        ambientPreset = AmbientPreset.TASTE_MOSAIC,
        accentStart = VibeMintPalette.VibrantPurple,
        accentEnd = VibeMintPalette.NeonPink,
        bgTop = Color(0xFF701A75),
        bgMid = Color(0xFFBE185D),
        bgBottom = Color(0xFF0B0514),
        beatCount = 4
    ),
    YOUR_MUSIC_THROUGH_THE_MONTHS(
        number = 7,
        codeTitle = "07 · YOUR MUSIC THROUGH THE MONTHS",
        displayTitle = "Tu música mes a mes",
        subtitle = "Cambios de ritmo, meses pico y calendario visual",
        startSec = 600,
        endSec = 720,
        ambientPreset = AmbientPreset.MONTHLY_TIMELINE,
        accentStart = VibeMintPalette.ElectricBlue,
        accentEnd = VibeMintPalette.NeonPink,
        bgTop = Color(0xFF0F2C6B),
        bgMid = Color(0xFF6D28D9),
        bgBottom = Color(0xFF070514),
        beatCount = 4
    ),
    YOUR_DISCOVERIES(
        number = 8,
        codeTitle = "08 · YOUR DISCOVERIES",
        displayTitle = "Tus descubrimientos del año",
        subtitle = "Tu primer tema del año y nuevos sonidos con su propia banda sonora",
        startSec = 720,
        endSec = 810,
        ambientPreset = AmbientPreset.DISCOVERY_SPARK,
        accentStart = VibeMintPalette.Magenta,
        accentEnd = VibeMintPalette.CyanGlow,
        bgTop = Color(0xFF31105E),
        bgMid = Color(0xFF0284C7),
        bgBottom = Color(0xFF050814),
        beatCount = 3
    ),
    ADVANCED_MUSIC_STATISTICS(
        number = 9,
        codeTitle = "09 · ADVANCED MUSIC STATISTICS",
        displayTitle = "Estadísticas profundas y pulso horario",
        subtitle = "Radar de 6 ejes, ritmo circadiano y comparativas reales",
        startSec = 810,
        endSec = 960,
        ambientPreset = AmbientPreset.DEEP_METRICS,
        accentStart = VibeMintPalette.ElectricBlue,
        accentEnd = VibeMintPalette.VibrantPurple,
        bgTop = Color(0xFF132266),
        bgMid = Color(0xFF4F46E5),
        bgBottom = Color(0xFF060512),
        beatCount = 5
    ),
    YOUR_MUSIC_IDENTITY(
        number = 10,
        codeTitle = "10 · YOUR MUSIC IDENTITY",
        displayTitle = "Tu identidad musical anual",
        subtitle = "Arquetipo sonoro construido con tus escuchas reales",
        startSec = 960,
        endSec = 1080,
        ambientPreset = AmbientPreset.IDENTITY_AURORA,
        accentStart = VibeMintPalette.VibrantPurple,
        accentEnd = VibeMintPalette.NeonPink,
        bgTop = Color(0xFF581C87),
        bgMid = Color(0xFFDB2777),
        bgBottom = Color(0xFF080412),
        beatCount = 4
    ),
    THE_FINAL_RECAP(
        number = 11,
        codeTitle = "11 · THE FINAL RECAP",
        displayTitle = "Momentos clave y cierre musical",
        subtitle = "Gran desfile de portadas, hitos e informe anual completo",
        startSec = 1080,
        endSec = 1200,
        ambientPreset = AmbientPreset.GRAND_FINALE,
        accentStart = VibeMintPalette.ElectricBlue,
        accentEnd = VibeMintPalette.NeonPink,
        bgTop = Color(0xFF1D4ED8),
        bgMid = Color(0xFF9333EA),
        bgBottom = Color(0xFF090314),
        beatCount = 4
    );

    val durationSec: Int get() = endSec - startSec

    val timeRangeLabel: String
        get() = "${formatClock(startSec)}–${formatClock(endSec)}"

    fun beatIndexFor(chapterProgress: Float): Int {
        val safe = chapterProgress.coerceIn(0f, 0.9999f)
        return (safe * beatCount).toInt().coerceIn(0, beatCount - 1)
    }

    companion object {
        const val TOTAL_DURATION_SEC = 1200 // Exactly 20:00 minutes

        fun forSecond(sec: Float): VibeMintChapter {
            val clamped = sec.toInt().coerceIn(0, TOTAL_DURATION_SEC - 1)
            return entries.firstOrNull { clamped in it.startSec until it.endSec } ?: THE_FINAL_RECAP
        }

        fun formatClock(totalSec: Int): String {
            val safe = totalSec.coerceIn(0, TOTAL_DURATION_SEC)
            val m = safe / 60
            val s = safe % 60
            return String.format(java.util.Locale.US, "%02d:%02d", m, s)
        }
    }
}

/**
 * Pure visual graphic headline card for a chapter beat (no spoken narrator text).
 */
@Serializable
data class StageVisualCue(
    val startFraction: Float,
    val badge: String,
    val headline: String
)

/**
 * Real song mapped automatically to a specific (chapter, beat) of vibeMIT 4.
 */
@Serializable
data class SoundtrackCue(
    val chapterOrdinal: Int,
    val beatIndex: Int,
    val track: YouTubeTrack,
    val roleLabel: String,
    val displayTitle: String,
    val displayArtist: String,
    val artworkUrl: String? = null
)

@Serializable
data class DataAvailabilityStatus(
    val hasYearPlays: Boolean,
    val hasDetailedTimestamps: Boolean,
    val hasTrackedDurationSec: Boolean,
    val hasVerifiedAlbums: Boolean,
    val hasGenreTags: Boolean,
    val hasPriorYearBaseline: Boolean,
    val hasLikedSongs: Boolean,
    val recordedMonthsCount: Int,
    val unrecordedMonthsLabel: String
)

@Serializable
data class ArtistStatEntry(
    val rank: Int,
    val name: String,
    val plays: Int,
    val sharePct: Int,
    val trackedMinutes: Int,
    val coverUrl: String? = null,
    val sampleTrack: YouTubeTrack? = null
)

@Serializable
data class SongStatEntry(
    val rank: Int,
    val title: String,
    val artist: String,
    val plays: Int,
    val sharePct: Int,
    val trackedMinutes: Int,
    val isFavorite: Boolean = false,
    val track: YouTubeTrack
)

@Serializable
data class AlbumStatEntry(
    val rank: Int,
    val title: String,
    val artist: String,
    val plays: Int,
    val sharePct: Int,
    val coverUrl: String? = null,
    val sampleTrack: YouTubeTrack? = null
)

@Serializable
data class GenreShareEntry(
    val name: String,
    val plays: Int,
    val sharePct: Int,
    val colorIndex: Int,
    val sampleTrack: YouTubeTrack? = null
)

@Serializable
data class MonthlyRecapEntry(
    val monthIndex: Int,
    val shortLabel: String,
    val fullLabel: String,
    val plays: Int,
    val minutes: Int,
    val topArtist: String? = null,
    val topSong: String? = null,
    val topGenre: String? = null,
    val hasRecords: Boolean = plays > 0,
    val sampleTrack: YouTubeTrack? = null
)

@Serializable
data class HabitComparisonMetric(
    val id: String,
    val leftLabel: String,
    val rightLabel: String,
    val rightPct: Int,
    val methodology: String
)

@Serializable
data class LabelPercent(
    val label: String,
    val percent: Int,
    val colorIndex: Int = 0
)

@Serializable
data class HighlightMoment(
    val chapterTitle: String,
    val badge: String,
    val title: String,
    val detail: String,
    val sampleTrack: YouTubeTrack? = null,
    val artistToOpen: String? = null
)

@Serializable
data class VibeMintAnnualReport(
    val id: String,
    val year: Int,
    val generatedAtMs: Long,
    val totalPlays: Int,
    val uniqueSongs: Int,
    val uniqueArtists: Int,
    val completedPlays: Int,
    val completionRatePct: Int,
    val totalPlaybackMinutes: Int,
    val usesMeasuredSeconds: Boolean,
    val activeDays: Int,
    val longestStreakDays: Int,
    val topArtists: List<ArtistStatEntry>,
    val topSongs: List<SongStatEntry>,
    val favoriteMatchedSongs: List<SongStatEntry>,
    val topAlbums: List<AlbumStatEntry>,
    val topGenres: List<GenreShareEntry>,
    val monthlyBreakdown: List<MonthlyRecapEntry>,
    val discoveredArtists: List<ArtistStatEntry>,
    val newSongsSample: List<SongStatEntry>,
    val discoveredGenres: List<String>,
    val firstSongOfYear: SongStatEntry? = null,
    val peakMonthLabel: String? = null,
    val peakMonthPlays: Int = 0,
    val peakDayLabel: String? = null,
    val peakDayPlays: Int = 0,
    val peakDayPart: String? = null,
    val hourBuckets: List<Int>,
    val dayPartDistribution: List<LabelPercent>,
    val comparativeMetrics: List<HabitComparisonMetric>,
    val radarProfile: List<LabelPercent>,
    val evolutionNarrative: String,
    val habitChangeSummary: String,
    val identityArchetype: String,
    val identityHeadline: String,
    val identityDescription: String,
    val identityTraits: List<String>,
    val declaredFavoritesSummary: String,
    val dataAvailability: DataAvailabilityStatus,
    val highlightMoments: List<HighlightMoment>,
    val dataIntegrityNotice: String
)
