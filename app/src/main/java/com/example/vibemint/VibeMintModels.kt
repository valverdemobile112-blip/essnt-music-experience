package com.example.vibemint

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.data.YouTubeTrack
import kotlinx.serialization.Serializable

/**
 * Official VIBEATS visual tokens scoped exclusively to vibeMINT 3.
 * Preserves the exact chromatic identity of the official VIBEATS v2 emblem.
 */
object VibeMintPalette {
    val DeepBlack = Color(0xFF000000)
    val Obsidian = Color(0xFF05040A)
    val GlassDark = Color(0xFF100B1D)
    val GlassElevated = Color(0xFF18112B)
    val ElectricBlue = Color(0xFF2979FF)
    val IntenseViolet = Color(0xFF6D28D9)
    val VibrantPurple = Color(0xFF9333EA)
    val Magenta = Color(0xFFD946EF)
    val NeonPink = Color(0xFFFF1EB8)
    val CrispWhite = Color(0xFFFFFFFF)
    val MutedIce = Color(0xFFCBD5E1)
    val SubtleBorder = Color(0x2EFFFFFF)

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
        label = "Obertura Cinematográfica",
        styleSubtitle = "Síntesis expansiva de apertura anual",
        baseFreqHz = 110.0f,
        harmonicRatios = listOf(1.0f, 1.5f, 2.0f, 2.25f),
        tempoBpm = 72f,
        warmth = 0.78f
    ),
    YEAR_PULSE(
        label = "Pulso del Año",
        styleSubtitle = "Electrónica luminosa de ritmo constante",
        baseFreqHz = 130.81f,
        harmonicRatios = listOf(1.0f, 1.25f, 1.5f, 2.0f),
        tempoBpm = 94f,
        warmth = 0.68f
    ),
    ARTIST_SPOTLIGHT(
        label = "Escenario de Artistas",
        styleSubtitle = "Acordes amplios con presencia armónica",
        baseFreqHz = 146.83f,
        harmonicRatios = listOf(1.0f, 1.5f, 2.0f, 3.0f),
        tempoBpm = 98f,
        warmth = 0.62f
    ),
    ANTHEM_DRIVE(
        label = "Impulso de Himnos",
        styleSubtitle = "Cadencia dinámica para tus temas líderes",
        baseFreqHz = 164.81f,
        harmonicRatios = listOf(1.0f, 1.2f, 1.5f, 2.4f),
        tempoBpm = 108f,
        warmth = 0.56f
    ),
    ALBUM_GALLERY(
        label = "Galería de Álbumes",
        styleSubtitle = "Texturas ambientales cálidas y continuas",
        baseFreqHz = 123.47f,
        harmonicRatios = listOf(1.0f, 1.25f, 1.5f, 2.25f),
        tempoBpm = 78f,
        warmth = 0.86f
    ),
    TASTE_MOSAIC(
        label = "Mosaico de Géneros",
        styleSubtitle = "Capas modulares cromáticas y fluidas",
        baseFreqHz = 138.59f,
        harmonicRatios = listOf(1.0f, 1.5f, 2.0f, 2.5f),
        tempoBpm = 92f,
        warmth = 0.65f
    ),
    MONTHLY_TIMELINE(
        label = "Travesía Mensual",
        styleSubtitle = "Progresión evolutiva en doce compases",
        baseFreqHz = 116.54f,
        harmonicRatios = listOf(1.0f, 1.25f, 1.5f, 1.875f),
        tempoBpm = 84f,
        warmth = 0.80f
    ),
    DISCOVERY_SPARK(
        label = "Horizonte de Descubrimientos",
        styleSubtitle = "Armónicos cristalinos de exploración",
        baseFreqHz = 174.61f,
        harmonicRatios = listOf(1.0f, 1.25f, 1.5f, 2.25f, 3.0f),
        tempoBpm = 102f,
        warmth = 0.54f
    ),
    DEEP_METRICS(
        label = "Síntesis Estadística",
        styleSubtitle = "Electrónica precisa de analítica avanzada",
        baseFreqHz = 146.83f,
        harmonicRatios = listOf(1.0f, 1.5f, 2.0f, 2.667f),
        tempoBpm = 96f,
        warmth = 0.52f
    ),
    IDENTITY_AURORA(
        label = "Aurora de Identidad",
        styleSubtitle = "Resonancia profunda para tu sello musical",
        baseFreqHz = 130.81f,
        harmonicRatios = listOf(1.0f, 1.2f, 1.5f, 1.875f),
        tempoBpm = 76f,
        warmth = 0.88f
    ),
    GRAND_FINALE(
        label = "Cierre Cinematográfico",
        styleSubtitle = "Clímax sinfónico de vibeMINT 3",
        baseFreqHz = 164.81f,
        harmonicRatios = listOf(1.0f, 1.25f, 1.5f, 2.0f, 3.0f),
        tempoBpm = 88f,
        warmth = 0.82f
    )
}

/**
 * Exact 11 chapters summing to 1200 seconds (20:00 minutes exact).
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
    val accentEnd: Color
) {
    INTRODUCTION(
        number = 1,
        codeTitle = "01 · INTRODUCTION",
        displayTitle = "Presentación de vibeMINT 3",
        subtitle = "Tu año musical contado en una experiencia audiovisual de 20 minutos",
        startSec = 0,
        endSec = 60,
        ambientPreset = AmbientPreset.CINEMATIC_OPENING,
        accentStart = VibeMintPalette.ElectricBlue,
        accentEnd = VibeMintPalette.IntenseViolet
    ),
    YOUR_YEAR_IN_MUSIC(
        number = 2,
        codeTitle = "02 · YOUR YEAR IN MUSIC",
        displayTitle = "Tu año en números reales",
        subtitle = "Resumen general de actividad, tiempo y canciones únicas",
        startSec = 60,
        endSec = 150,
        ambientPreset = AmbientPreset.YEAR_PULSE,
        accentStart = VibeMintPalette.IntenseViolet,
        accentEnd = VibeMintPalette.VibrantPurple
    ),
    YOUR_TOP_ARTISTS(
        number = 3,
        codeTitle = "03 · YOUR TOP ARTISTS",
        displayTitle = "Tus artistas más escuchados",
        subtitle = "El podio anual y las cifras reales de cada artista",
        startSec = 150,
        endSec = 270,
        ambientPreset = AmbientPreset.ARTIST_SPOTLIGHT,
        accentStart = VibeMintPalette.ElectricBlue,
        accentEnd = VibeMintPalette.VibrantPurple
    ),
    YOUR_TOP_SONGS(
        number = 4,
        codeTitle = "04 · YOUR TOP SONGS",
        displayTitle = "Tus canciones más reproducidas",
        subtitle = "Tu himno principal, el ranking anual y tus favoritas",
        startSec = 270,
        endSec = 390,
        ambientPreset = AmbientPreset.ANTHEM_DRIVE,
        accentStart = VibeMintPalette.VibrantPurple,
        accentEnd = VibeMintPalette.NeonPink
    ),
    YOUR_ALBUMS(
        number = 5,
        codeTitle = "05 · YOUR ALBUMS",
        displayTitle = "Tus álbumes predominantes",
        subtitle = "Obras verificadas y discos clave de tu año musical",
        startSec = 390,
        endSec = 480,
        ambientPreset = AmbientPreset.ALBUM_GALLERY,
        accentStart = VibeMintPalette.ElectricBlue,
        accentEnd = VibeMintPalette.Magenta
    ),
    YOUR_MUSICAL_TASTE(
        number = 6,
        codeTitle = "06 · YOUR MUSICAL TASTE",
        displayTitle = "Tu gusto y distribución musical",
        subtitle = "Géneros predominantes, variedad sonora y preferencias reales",
        startSec = 480,
        endSec = 600,
        ambientPreset = AmbientPreset.TASTE_MOSAIC,
        accentStart = VibeMintPalette.IntenseViolet,
        accentEnd = VibeMintPalette.NeonPink
    ),
    YOUR_MUSIC_THROUGH_THE_MONTHS(
        number = 7,
        codeTitle = "07 · YOUR MUSIC THROUGH THE MONTHS",
        displayTitle = "Tu música mes a mes",
        subtitle = "Actividad mensual, cambios de hábito y artista dominante por período",
        startSec = 600,
        endSec = 720,
        ambientPreset = AmbientPreset.MONTHLY_TIMELINE,
        accentStart = VibeMintPalette.ElectricBlue,
        accentEnd = VibeMintPalette.NeonPink
    ),
    YOUR_DISCOVERIES(
        number = 8,
        codeTitle = "08 · YOUR DISCOVERIES",
        displayTitle = "Tus descubrimientos del año",
        subtitle = "Nuevos artistas, nuevas canciones y géneros explorados",
        startSec = 720,
        endSec = 810,
        ambientPreset = AmbientPreset.DISCOVERY_SPARK,
        accentStart = VibeMintPalette.Magenta,
        accentEnd = VibeMintPalette.ElectricBlue
    ),
    ADVANCED_MUSIC_STATISTICS(
        number = 9,
        codeTitle = "09 · ADVANCED MUSIC STATISTICS",
        displayTitle = "Estadísticas profundas y comparativas",
        subtitle = "Horarios de escucha, rachas, concentración y récords personales",
        startSec = 810,
        endSec = 960,
        ambientPreset = AmbientPreset.DEEP_METRICS,
        accentStart = VibeMintPalette.ElectricBlue,
        accentEnd = VibeMintPalette.VibrantPurple
    ),
    YOUR_MUSIC_IDENTITY(
        number = 10,
        codeTitle = "10 · YOUR MUSIC IDENTITY",
        displayTitle = "Tu identidad musical anual",
        subtitle = "Perfil construido íntegramente con tus datos confirmados en VIBEATS",
        startSec = 960,
        endSec = 1080,
        ambientPreset = AmbientPreset.IDENTITY_AURORA,
        accentStart = VibeMintPalette.VibrantPurple,
        accentEnd = VibeMintPalette.NeonPink
    ),
    THE_FINAL_RECAP(
        number = 11,
        codeTitle = "11 · THE FINAL RECAP",
        displayTitle = "Momentos clave y cierre",
        subtitle = "Síntesis final de tu historia musical y acceso al informe completo",
        startSec = 1080,
        endSec = 1200,
        ambientPreset = AmbientPreset.GRAND_FINALE,
        accentStart = VibeMintPalette.ElectricBlue,
        accentEnd = VibeMintPalette.NeonPink
    );

    val durationSec: Int get() = endSec - startSec

    val timeRangeLabel: String
        get() = "${formatClock(startSec)}–${formatClock(endSec)}"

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

@Serializable
data class NarrativeSegment(
    val startFraction: Float,
    val tag: String,
    val text: String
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
    val colorIndex: Int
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
    val hasRecords: Boolean = plays > 0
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
