package com.example.vibemint

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
    CINEMATIC_INTRO(
        label = "Instrumental Cinematográfico",
        styleSubtitle = "Apertura armónica envolvente en capas",
        baseFreqHz = 110.0f, // A2
        harmonicRatios = listOf(1.0f, 1.5f, 2.0f, 2.25f),
        tempoBpm = 68f,
        warmth = 0.72f
    ),
    WARM_WELCOME(
        label = "Electrónica Ambiental Cálida",
        styleSubtitle = "Pulso suave de bienvenida y claridad",
        baseFreqHz = 130.81f, // C3
        harmonicRatios = listOf(1.0f, 1.25f, 1.5f, 1.875f),
        tempoBpm = 76f,
        warmth = 0.80f
    ),
    IDENTITY_SYNTH(
        label = "Música Tecnológica Modular",
        styleSubtitle = "Texturas analógicas y arpegio sutil",
        baseFreqHz = 146.83f, // D3
        harmonicRatios = listOf(1.0f, 1.5f, 2.0f, 3.0f),
        tempoBpm = 88f,
        warmth = 0.62f
    ),
    DISCOVERY_PULSE(
        label = "Pulso de Exploración",
        styleSubtitle = "Dinámica abierta en progresión brillante",
        baseFreqHz = 164.81f, // E3
        harmonicRatios = listOf(1.0f, 1.2f, 1.5f, 2.4f),
        tempoBpm = 96f,
        warmth = 0.58f
    ),
    PERCEPTUAL_LAB(
        label = "Laboratorio Acústico Neutro",
        styleSubtitle = "Fondo mínimo para precisión auditiva",
        baseFreqHz = 123.47f, // B2
        harmonicRatios = listOf(1.0f, 1.5f, 2.0f),
        tempoBpm = 72f,
        warmth = 0.85f
    ),
    LISTENING_LOUNGE(
        label = "Sonidos Envolventes Nocturnos",
        styleSubtitle = "Atmósfera profunda de escucha continua",
        baseFreqHz = 116.54f, // Bb2
        harmonicRatios = listOf(1.0f, 1.25f, 1.5f, 2.25f),
        tempoBpm = 80f,
        warmth = 0.88f
    ),
    EMOTIONAL_STRINGS(
        label = "Instrumental Emocional",
        styleSubtitle = "Cuerdas sintetizadas y resonancia lenta",
        baseFreqHz = 138.59f, // C#3
        harmonicRatios = listOf(1.0f, 1.2f, 1.5f, 1.8f),
        tempoBpm = 64f,
        warmth = 0.90f
    ),
    CHALLENGE_DRIVE(
        label = "Expectativa Rítmica",
        styleSubtitle = "Base rítmica limpia de concentración",
        baseFreqHz = 146.83f, // D3
        harmonicRatios = listOf(1.0f, 1.5f, 2.0f, 2.667f),
        tempoBpm = 104f,
        warmth = 0.54f
    ),
    ANALYSIS_TECH(
        label = "Síntesis Analítica",
        styleSubtitle = "Frecuencias cristalinas de procesamiento",
        baseFreqHz = 174.61f, // F3
        harmonicRatios = listOf(1.0f, 1.5f, 2.0f, 2.5f),
        tempoBpm = 90f,
        warmth = 0.50f
    ),
    INSIGHTS_AMBIENT(
        label = "Panorama de Resultados",
        styleSubtitle = "Acorde suspendido de claridad visual",
        baseFreqHz = 196.0f, // G3
        harmonicRatios = listOf(1.0f, 1.25f, 1.5f, 2.25f),
        tempoBpm = 82f,
        warmth = 0.74f
    ),
    PERSONAL_AURORA(
        label = "Aurora Personalizada",
        styleSubtitle = "Armonía adaptada a tu perfil musical",
        baseFreqHz = 164.81f, // E3
        harmonicRatios = listOf(1.0f, 1.25f, 1.5f, 1.875f),
        tempoBpm = 86f,
        warmth = 0.78f
    ),
    FINALE_RESOLUTION(
        label = "Cierre Cinematográfico",
        styleSubtitle = "Resolución armónica final de vibeMINT 3",
        baseFreqHz = 130.81f, // C3
        harmonicRatios = listOf(1.0f, 1.5f, 2.0f, 2.5f, 3.0f),
        tempoBpm = 70f,
        warmth = 0.84f
    )
}

@Serializable
data class NarrationCue(
    val startFraction: Float,
    val text: String,
    val highlightTag: String = ""
)

enum class VibeMintChapter(
    val number: Int,
    val codeTitle: String,
    val displayTitle: String,
    val subtitle: String,
    val durationSec: Int,
    val ambientPreset: AmbientPreset,
    val accentStart: Color,
    val accentEnd: Color,
    val narrationCues: List<NarrationCue>
) {
    INTRODUCTION(
        number = 1,
        codeTitle = "01 · INTRODUCTION",
        displayTitle = "Presentación de vibeMINT 3",
        subtitle = "La evolución del Music Intelligence Test de VIBEATS",
        durationSec = 60,
        ambientPreset = AmbientPreset.CINEMATIC_INTRO,
        accentStart = VibeMintPalette.ElectricBlue,
        accentEnd = VibeMintPalette.IntenseViolet,
        narrationCues = listOf(
            NarrationCue(0.00f, "Bienvenido a vibeMINT 3, la nueva generación del Music Intelligence Experience de VIBEATS.", "APERTURA"),
            NarrationCue(0.35f, "Durante los próximos minutos combinaremos audio adaptativo, pruebas perceptivas y análisis transparente de tus elecciones musicales.", "EXPERIENCIA"),
            NarrationCue(0.72f, "Cada pausa interactiva detendrá la escena automáticamente para escuchar tu criterio antes de continuar.", "INICIO")
        )
    ),
    WELCOME_EXPERIENCE(
        number = 2,
        codeTitle = "02 · WELCOME EXPERIENCE",
        displayTitle = "Introducción al MIT",
        subtitle = "Metodología transparente y participación activa",
        durationSec = 65,
        ambientPreset = AmbientPreset.WARM_WELCOME,
        accentStart = VibeMintPalette.IntenseViolet,
        accentEnd = VibeMintPalette.VibrantPurple,
        narrationCues = listOf(
            NarrationCue(0.00f, "vibeMINT 3 no mide un diagnóstico clínico: traza un mapa fiel de cómo escuchas, percibes y eliges la música.", "METODOLOGÍA"),
            NarrationCue(0.45f, "Combinaremos tus respuestas declaradas, desafíos sonoros reales y, si existen en este dispositivo, tus reproducciones reales en VIBEATS.", "TRANSPARENCIA")
        )
    ),
    MUSIC_IDENTITY(
        number = 3,
        codeTitle = "03 · MUSIC IDENTITY",
        displayTitle = "Identidad musical",
        subtitle = "Tus raíces sonoras y carácter estético",
        durationSec = 80,
        ambientPreset = AmbientPreset.IDENTITY_SYNTH,
        accentStart = VibeMintPalette.ElectricBlue,
        accentEnd = VibeMintPalette.VibrantPurple,
        narrationCues = listOf(
            NarrationCue(0.00f, "Toda huella musical comienza en las texturas que te representan de forma natural.", "IDENTIDAD"),
            NarrationCue(0.45f, "Identifica tus géneros base y contrasta cómo prefieres que respire una producción sonora.", "AFINIDAD")
        )
    ),
    MUSIC_DISCOVERY(
        number = 4,
        codeTitle = "04 · MUSIC DISCOVERY",
        displayTitle = "Preferencias y descubrimiento",
        subtitle = "Cómo encuentras nueva música y qué te atrae primero",
        durationSec = 80,
        ambientPreset = AmbientPreset.DISCOVERY_PULSE,
        accentStart = VibeMintPalette.VibrantPurple,
        accentEnd = VibeMintPalette.Magenta,
        narrationCues = listOf(
            NarrationCue(0.00f, "Algunos oyentes exploran sonidos desconocidos cada semana; otros profundizan en catálogos que ya aman.", "EXPLORACIÓN"),
            NarrationCue(0.48f, "Tus decisiones aquí ajustan directamente el enfoque del resto del recorrido y de tus recomendaciones finales.", "ADAPTACIÓN")
        )
    ),
    MUSIC_PERCEPTION(
        number = 5,
        codeTitle = "05 · MUSIC PERCEPTION",
        displayTitle = "Percepción musical",
        subtitle = "Pruebas auditivas reales de pulso y armonía",
        durationSec = 90,
        ambientPreset = AmbientPreset.PERCEPTUAL_LAB,
        accentStart = VibeMintPalette.ElectricBlue,
        accentEnd = VibeMintPalette.Magenta,
        narrationCues = listOf(
            NarrationCue(0.00f, "Entramos en el laboratorio perceptivo. La música ambiental se atenuará automáticamente durante cada estímulo.", "PERCEPCIÓN"),
            NarrationCue(0.45f, "Escucha con atención cada pasaje sonoro y distingue diferencias reales de pulso e intervalo armónico.", "ESCUCHA ACTIVA")
        )
    ),
    LISTENING_EXPERIENCE(
        number = 6,
        codeTitle = "06 · LISTENING EXPERIENCE",
        displayTitle = "Experiencia y hábitos",
        subtitle = "Contextos cotidianos y nivel de inmersión al escuchar",
        durationSec = 80,
        ambientPreset = AmbientPreset.LISTENING_LOUNGE,
        accentStart = VibeMintPalette.IntenseViolet,
        accentEnd = VibeMintPalette.NeonPink,
        narrationCues = listOf(
            NarrationCue(0.00f, "La misma canción cambia por completo según el momento del día, tu foco de atención y el entorno.", "HÁBITOS"),
            NarrationCue(0.50f, "Registramos en qué escenarios te acompaña la música y cuánta atención dedicas a los detalles de mezcla.", "CONTEXTO")
        )
    ),
    EMOTIONAL_CONNECTION(
        number = 7,
        codeTitle = "07 · EMOTIONAL CONNECTION",
        displayTitle = "Conexión emocional",
        subtitle = "Relación expresiva y narrativa con las canciones",
        durationSec = 80,
        ambientPreset = AmbientPreset.EMOTIONAL_STRINGS,
        accentStart = VibeMintPalette.Magenta,
        accentEnd = VibeMintPalette.NeonPink,
        narrationCues = listOf(
            NarrationCue(0.00f, "Más allá del ritmo y los géneros, la música funciona como ancla de memoria, energía y expresión cotidiana.", "RESONANCIA"),
            NarrationCue(0.48f, "Observamos si conectas primero con la letra, con la atmósfera instrumental o con el impulso físico del beat.", "EXPRESIÓN")
        )
    ),
    INTERACTIVE_CHALLENGES(
        number = 8,
        codeTitle = "08 · INTERACTIVE CHALLENGES",
        displayTitle = "Pruebas y desafíos",
        subtitle = "Timbre acústico y sincronización rítmica interactiva",
        durationSec = 95,
        ambientPreset = AmbientPreset.CHALLENGE_DRIVE,
        accentStart = VibeMintPalette.ElectricBlue,
        accentEnd = VibeMintPalette.NeonPink,
        narrationCues = listOf(
            NarrationCue(0.00f, "Pon a prueba tu oído tímbrico y tu pulso rítmico en tiempo real directamente sobre el escenario.", "DESAFÍO"),
            NarrationCue(0.50f, "Podrás escuchar el patrón de pulso y marcar tu propio ritmo con toques medidos en pantalla.", "SINCRONIZACIÓN")
        )
    ),
    ADVANCED_ANALYSIS(
        number = 9,
        codeTitle = "09 · ADVANCED ANALYSIS",
        displayTitle = "Análisis avanzado",
        subtitle = "Síntesis matemática de consistencia y dimensiones",
        durationSec = 60,
        ambientPreset = AmbientPreset.ANALYSIS_TECH,
        accentStart = VibeMintPalette.ElectricBlue,
        accentEnd = VibeMintPalette.VibrantPurple,
        narrationCues = listOf(
            NarrationCue(0.00f, "Procesando tus elecciones, comparaciones pareadas y resultados auditivos con total trazabilidad.", "CÁLCULO"),
            NarrationCue(0.50f, "Calculamos tu índice de consistencia y tus ejes musicales sin inventar métricas ni atribuir rasgos clínicos.", "PRECISIÓN")
        )
    ),
    INTELLIGENCE_INSIGHTS(
        number = 10,
        codeTitle = "10 · INTELLIGENCE INSIGHTS",
        displayTitle = "Resultados y estadísticas",
        subtitle = "Visualización multidimensional de tu perfil musical",
        durationSec = 70,
        ambientPreset = AmbientPreset.INSIGHTS_AMBIENT,
        accentStart = VibeMintPalette.VibrantPurple,
        accentEnd = VibeMintPalette.NeonPink,
        narrationCues = listOf(
            NarrationCue(0.00f, "Aquí cobran forma tus gráficos circulares, radiales, comparativos y barras de tendencia.", "INSIGHTS"),
            NarrationCue(0.50f, "Cada número incluye la explicación exacta de qué respuestas o pruebas lo generaron.", "VISUALIZACIÓN")
        )
    ),
    PERSONALIZATION(
        number = 11,
        codeTitle = "11 · PERSONALIZATION",
        displayTitle = "Experiencia personalizada",
        subtitle = "Ajuste fino de recomendaciones y dirección sonora",
        durationSec = 70,
        ambientPreset = AmbientPreset.PERSONAL_AURORA,
        accentStart = VibeMintPalette.IntenseViolet,
        accentEnd = VibeMintPalette.Magenta,
        narrationCues = listOf(
            NarrationCue(0.00f, "Con tu perfil casi completo, definimos qué rutas musicales priorizar en tu informe final.", "CURADURÍA"),
            NarrationCue(0.50f, "Selecciona las direcciones sonoras que quieres explorar a continuación dentro de VIBEATS.", "RUTAS")
        )
    ),
    FINAL_REPORT(
        number = 12,
        codeTitle = "12 · FINAL REPORT",
        displayTitle = "Informe individual",
        subtitle = "Conclusiones, gráficos completos y exportación",
        durationSec = 70,
        ambientPreset = AmbientPreset.FINALE_RESOLUTION,
        accentStart = VibeMintPalette.ElectricBlue,
        accentEnd = VibeMintPalette.NeonPink,
        narrationCues = listOf(
            NarrationCue(0.00f, "Tu informe personalizado vibeMINT 3 está listo. Explora cada categoría, guarda tu historial o compártelo.", "CIERRE")
        )
    );

    companion object {
        val totalDurationSec: Int = entries.sumOf { it.durationSec }
    }
}

enum class VibeMintPromptType {
    SINGLE_CHOICE,
    MULTI_SELECT,
    RATING_SCALE,
    GENRE_SELECTION,
    PAIRWISE_COMPARISON,
    PERCEPTUAL_AUDIO_TEST,
    RHYTHMIC_CHALLENGE
}

enum class PerceptualStimulusId(val label: String, val durationMs: Int) {
    TEMPO_A_VS_B("Comparativa de pulso A vs B", 3400),
    CONSONANCE_PAIR("Estabilidad armónica A vs B", 3600),
    TIMBRE_BRIGHT_PAIR("Contraste tímbrico A vs B", 3400),
    RHYTHM_PULSE_GUIDE("Patrón rítmico de referencia (100 BPM)", 3800)
}

@Serializable
data class PromptOption(
    val id: String,
    val label: String,
    val detail: String = "",
    val tag: String = ""
)

@Serializable
data class PromptSpec(
    val id: String,
    val chapterIndex: Int,
    val triggerFraction: Float,
    val type: VibeMintPromptType,
    val categoryTag: String,
    val title: String,
    val subtitle: String,
    val options: List<PromptOption> = emptyList(),
    val minSelections: Int = 1,
    val maxSelections: Int = 3,
    val ratingLowLabel: String = "Bajo",
    val ratingHighLabel: String = "Alto",
    val stimulusId: PerceptualStimulusId? = null,
    val correctOptionId: String? = null,
    val adaptiveReason: String? = null
)

@Serializable
data class PromptResponse(
    val promptId: String,
    val chapterIndex: Int,
    val type: VibeMintPromptType,
    val selectedOptionIds: List<String> = emptyList(),
    val ratingValue: Int? = null,
    val tappedBpm: Float? = null,
    val targetBpm: Float? = null,
    val isPerceptualCorrect: Boolean? = null,
    val answeredAtMs: Long = 0L
)

@Serializable
data class CategoryScore(
    val id: String,
    val name: String,
    val scorePct: Int,
    val dataSource: String,
    val methodology: String,
    val interpretation: String
)

@Serializable
data class DimensionComparison(
    val id: String,
    val leftLabel: String,
    val rightLabel: String,
    val rightPct: Int, // 0 = 100% left, 100 = 100% right
    val methodology: String
)

@Serializable
data class LabelPercent(
    val label: String,
    val percent: Int,
    val colorIndex: Int = 0
)

@Serializable
data class GroundedRecommendation(
    val title: String,
    val rationale: String,
    val searchQuery: String,
    val genreTag: String
)

@Serializable
data class VibeMintReport(
    val id: String,
    val generatedAtMs: Long,
    val durationSecCompleted: Int,
    val summaryHeadline: String,
    val profileArchetype: String,
    val methodologyDisclaimer: String,
    val overallEngagementPct: Int,
    val consistencyIndexPct: Int,
    val consistencyExplanation: String,
    val perceptualAccuracyPct: Int,
    val perceptualMeasuredCount: Int,
    val rhythmSyncAccuracyPct: Int,
    val dominantGenres: List<LabelPercent>,
    val categoryScores: List<CategoryScore>,
    val dimensions: List<DimensionComparison>,
    val emotionalProfile: List<LabelPercent>,
    val listeningHabits: List<LabelPercent>,
    val radarMetrics: List<LabelPercent>,
    val trendPoints: List<Int>,
    val realPlaybackSummary: String,
    val observedPatterns: List<String>,
    val conclusions: List<String>,
    val recommendations: List<GroundedRecommendation>
)

object VibeMintQuestionBank {

    val availableGenres: List<PromptOption> = listOf(
        PromptOption("pop", "Pop & Synth-Pop", "Melodías directas y ganchos vocales", "Melódico"),
        PromptOption("urban", "Urbano / Reggaetón", "Groove percusivo y cadencia rítmica", "Rítmico"),
        PromptOption("electronic", "Electrónica / House", "Síntesis, drops y diseño espacial", "Energético"),
        PromptOption("hiphop", "Hip-Hop / Trap", "Flow vocal, subgraves y beats secos", "Rítmico"),
        PromptOption("rock", "Rock / Alternativo", "Guitarras, dinámica orgánica y banda", "Orgánico"),
        PromptOption("indie", "Indie / Dream", "Texturas íntimas y atmósferas lo-fi", "Atmosférico"),
        PromptOption("rnb", "R&B / Soul", "Armonías cálidas y groove vocal", "Emocional"),
        PromptOption("latin", "Latina / Salsa / Regional", "Instrumentación viva y síncopa", "Orgánico"),
        PromptOption("classical", "Instrumental / Bandas Sonoras", "Orquestación cinematográfica y silencio", "Cinematográfico"),
        PromptOption("ambient", "Ambient / Chill / Lo-Fi", "Continuidad suave para foco y descanso", "Atmosférico")
    )

    fun buildSessionPrompts(
        responses: Map<String, PromptResponse>,
        hasRealPlaybackHistory: Boolean
    ): List<PromptSpec> {
        val selectedGenres = responses["id_genres"]?.selectedOptionIds.orEmpty()
        val prefersDiscovery = responses["disc_mode"]?.selectedOptionIds?.firstOrNull() == "explorer"
        val focusRating = responses["welcome_focus"]?.ratingValue ?: 3
        val energyPref = responses["id_pair_energy"]?.selectedOptionIds?.firstOrNull() ?: "dynamic"

        return buildList {
            // Chapter 1: INTRODUCTION (1 concise anchor checkpoint)
            add(
                PromptSpec(
                    id = "intro_goal",
                    chapterIndex = 0,
                    triggerFraction = 0.78f,
                    type = VibeMintPromptType.SINGLE_CHOICE,
                    categoryTag = "Intención Inicial",
                    title = "¿Qué buscas obtener hoy de vibeMINT 3?",
                    subtitle = "Tu objetivo define el ritmo y enfoque del recorrido.",
                    options = listOf(
                        PromptOption("self_map", "Conocer mis patrones de escucha", "Descubrir tendencias en mis gustos"),
                        PromptOption("ear_test", "Poner a prueba mi oído musical", "Enfocarme en percepción y desafíos"),
                        PromptOption("fresh_recs", "Renovar mis recomendaciones", "Encontrar nuevas rutas en VIBEATS"),
                        PromptOption("full_exp", "Vivir la experiencia completa", "Recorrido audiovisual equilibrado")
                    )
                )
            )

            // Chapter 2: WELCOME EXPERIENCE
            add(
                PromptSpec(
                    id = "welcome_focus",
                    chapterIndex = 1,
                    triggerFraction = 0.72f,
                    type = VibeMintPromptType.RATING_SCALE,
                    categoryTag = "Atención Sonora",
                    title = "Cuando escuchas una canción nueva, ¿qué tanto analizas su producción?",
                    subtitle = "Escala de 1 (escucha puramente intuitiva) a 5 (detalle técnico de mezcla e instrumentos).",
                    ratingLowLabel = "1 · Intuitiva",
                    ratingHighLabel = "5 · Analítica"
                )
            )

            // Chapter 3: MUSIC IDENTITY
            add(
                PromptSpec(
                    id = "id_genres",
                    chapterIndex = 2,
                    triggerFraction = 0.44f,
                    type = VibeMintPromptType.GENRE_SELECTION,
                    categoryTag = "Identidad Musical",
                    title = "Elige entre 2 y 4 familias musicales que definen tu identidad",
                    subtitle = "Estas selecciones alimentan tus gráficos de distribución y afinidad.",
                    options = availableGenres,
                    minSelections = 2,
                    maxSelections = 4
                )
            )
            add(
                PromptSpec(
                    id = "id_pair_energy",
                    chapterIndex = 2,
                    triggerFraction = 0.84f,
                    type = VibeMintPromptType.PAIRWISE_COMPARISON,
                    categoryTag = "Identidad Musical",
                    title = "Comparación sonora: ¿qué atmósfera te representa más?",
                    subtitle = "Elige un polo dominante para calibrar el siguiente capítulo.",
                    options = listOf(
                        PromptOption("dynamic", "Pulso expansivo y alta energía", "Drops, percusión marcada e intensidad"),
                        PromptOption("intimate", "Textura íntima y detalle cálido", "Dinámica suave, espacio y matices")
                    )
                )
            )

            // Chapter 4: MUSIC DISCOVERY (adapts to Ch 3 energy + Ch 2 focus!)
            val discoveryAdaptiveNote = when {
                selectedGenres.contains("electronic") || energyPref == "dynamic" ->
                    "Adaptado a tu perfil energético: exploramos cómo descubres nuevos beats."
                focusRating >= 4 ->
                    "Adaptado a tu oído analítico: revisamos tu criterio al curar artistas."
                else -> null
            }
            add(
                PromptSpec(
                    id = "disc_mode",
                    chapterIndex = 3,
                    triggerFraction = 0.45f,
                    type = VibeMintPromptType.SINGLE_CHOICE,
                    categoryTag = "Descubrimiento",
                    title = "¿Cómo suele renovarse tu rotación musical?",
                    subtitle = "Elige el patrón que mejor refleja tu comportamiento real.",
                    adaptiveReason = discoveryAdaptiveNote,
                    options = listOf(
                        PromptOption("explorer", "Explorador constante", "Busco sonidos o artistas nuevos casi cada semana"),
                        PromptOption("curator", "Curador selectivo", "Pruebo novedades, pero solo conservo joyas puntuales"),
                        PromptOption("loyalist", "Fiel a mis clásicos", "Profundizo en discografías que ya me acompañan"),
                        PromptOption("mood_driven", "Guiado por el momento", "Cambio de rumbo según mi estado o actividad")
                    )
                )
            )
            add(
                PromptSpec(
                    id = "disc_novelty_scale",
                    chapterIndex = 3,
                    triggerFraction = 0.84f,
                    type = VibeMintPromptType.RATING_SCALE,
                    categoryTag = "Descubrimiento",
                    title = "¿Cuánta sorpresa armónica o experimental toleras fuera de tu zona cómoda?",
                    subtitle = "De 1 (prefiero estructuras familiares) a 5 (disfruto giros inesperados).",
                    ratingLowLabel = "1 · Familiar",
                    ratingHighLabel = "5 · Experimental"
                )
            )

            // Chapter 5: MUSIC PERCEPTION (Real Perceptual Audio Tests!)
            add(
                PromptSpec(
                    id = "perc_tempo",
                    chapterIndex = 4,
                    triggerFraction = 0.44f,
                    type = VibeMintPromptType.PERCEPTUAL_AUDIO_TEST,
                    categoryTag = "Percepción Rítmica",
                    title = "Prueba 1 · Discriminación de Tempo (A vs B)",
                    subtitle = "Presiona 'Escuchar estímulo' y distingue qué pasaje tiene el pulso más rápido.",
                    stimulusId = PerceptualStimulusId.TEMPO_A_VS_B,
                    correctOptionId = "b_faster",
                    options = listOf(
                        PromptOption("a_faster", "Pasaje A fue más rápido", "Primer patrón de pulso"),
                        PromptOption("b_faster", "Pasaje B fue más rápido", "Segundo patrón de pulso"),
                        PromptOption("equal_tempo", "Tuvieron el mismo pulso", "Sin cambio perceptible")
                    )
                )
            )
            add(
                PromptSpec(
                    id = "perc_harmony",
                    chapterIndex = 4,
                    triggerFraction = 0.85f,
                    type = VibeMintPromptType.PERCEPTUAL_AUDIO_TEST,
                    categoryTag = "Percepción Armónica",
                    title = "Prueba 2 · Consonancia y Tensión Armónica",
                    subtitle = "Escucha los dos acordes sintetizados e identifica cuál resulta más estable y consonante.",
                    stimulusId = PerceptualStimulusId.CONSONANCE_PAIR,
                    correctOptionId = "a_consonant",
                    options = listOf(
                        PromptOption("a_consonant", "Acorde A sonó más consonante", "Resolución estable abierta"),
                        PromptOption("b_consonant", "Acorde B sonó más consonante", "Segunda sonoridad"),
                        PromptOption("both_neutral", "Ambos sonaron igual de estables", "Sin tensión notoria")
                    )
                )
            )

            // Chapter 6: LISTENING EXPERIENCE
            add(
                PromptSpec(
                    id = "listen_contexts",
                    chapterIndex = 5,
                    triggerFraction = 0.45f,
                    type = VibeMintPromptType.MULTI_SELECT,
                    categoryTag = "Hábitos de Escucha",
                    title = "¿En qué situaciones es indispensable la música para ti?",
                    subtitle = "Selecciona hasta 3 escenarios principales.",
                    minSelections = 1,
                    maxSelections = 3,
                    options = listOf(
                        PromptOption("focus", "Concentración y estudio", "Acompañar tareas mentales"),
                        PromptOption("movement", "Entrenamiento o caminata", "Impulso físico y energía"),
                        PromptOption("commute", "Viajes y trayectos", "Desconexión en movimiento"),
                        PromptOption("unwind", "Noche y relajación", "Bajar revoluciones al cerrar el día"),
                        PromptOption("social", "Reuniones y entorno social", "Compartir atmósfera con otros")
                    )
                )
            )
            add(
                PromptSpec(
                    id = "listen_immersion_scale",
                    chapterIndex = 5,
                    triggerFraction = 0.85f,
                    type = VibeMintPromptType.RATING_SCALE,
                    categoryTag = "Hábitos de Escucha",
                    title = "¿Con qué frecuencia escuchas álbumes completos o sesiones sin saltar canciones?",
                    subtitle = if (hasRealPlaybackHistory) {
                        "Contrastaremos tu respuesta con los hábitos reales detectados en tu historial de VIBEATS."
                    } else {
                        "Valoramos tu continuidad de escucha habitual del 1 al 5."
                    },
                    ratingLowLabel = "1 · Zapping rápido",
                    ratingHighLabel = "5 · Sesión continua"
                )
            )

            // Chapter 7: EMOTIONAL CONNECTION
            add(
                PromptSpec(
                    id = "emo_roles",
                    chapterIndex = 6,
                    triggerFraction = 0.45f,
                    type = VibeMintPromptType.MULTI_SELECT,
                    categoryTag = "Conexión Emocional",
                    title = "¿Qué efecto valoras más cuando una canción conecta contigo?",
                    subtitle = "Elige hasta 3 dimensiones expresivas (sin interpretación clínica).",
                    minSelections = 1,
                    maxSelections = 3,
                    options = listOf(
                        PromptOption("euphoria", "Activación y euforia", "Elevar energía y vitalidad"),
                        PromptOption("calm", "Calma y refugio", "Ordenar el ambiente y respirar"),
                        PromptOption("nostalgia", "Memoria y narrativa", "Evocar recuerdos o escenas personales"),
                        PromptOption("catharsis", "Intensidad y desahogo", "Soltar tensión mediante sonido fuerte"),
                        PromptOption("flow", "Inmersión y estado de flujo", "Perder noción del tiempo creando o trabajando")
                    )
                )
            )
            add(
                PromptSpec(
                    id = "emo_pair_focus",
                    chapterIndex = 6,
                    triggerFraction = 0.85f,
                    type = VibeMintPromptType.PAIRWISE_COMPARISON,
                    categoryTag = "Conexión Emocional",
                    title = "En tu conexión principal con un tema, ¿qué pesa más?",
                    subtitle = "Elige qué elemento ancla antes tu atención.",
                    options = listOf(
                        PromptOption("lyrics_story", "La letra, fraseo y voz", "El mensaje e interpretación vocal"),
                        PromptOption("groove_sound", "La melodía, ritmo y textura", "El clima sonoro e instrumental")
                    )
                )
            )

            // Chapter 8: INTERACTIVE CHALLENGES (Timbre + Live Rhythmic Tap Challenge!)
            add(
                PromptSpec(
                    id = "chal_timbre",
                    chapterIndex = 7,
                    triggerFraction = 0.42f,
                    type = VibeMintPromptType.PERCEPTUAL_AUDIO_TEST,
                    categoryTag = "Desafío Tímbrico",
                    title = "Desafío 1 · Brillo Armónico (Timbre A vs B)",
                    subtitle = "Reproduce el estímulo y señala qué sonido contiene mayor brillo y armónicos agudos.",
                    stimulusId = PerceptualStimulusId.TIMBRE_BRIGHT_PAIR,
                    correctOptionId = "a_bright",
                    options = listOf(
                        PromptOption("a_bright", "Sonido A es más brillante", "Rico en armónicos altos"),
                        PromptOption("b_bright", "Sonido B es más brillante", "Sonido cálido filtrado"),
                        PromptOption("same_timbre", "Tienen el mismo brillo", "Sin contraste tímbrico")
                    )
                )
            )
            add(
                PromptSpec(
                    id = "chal_rhythm_tap",
                    chapterIndex = 7,
                    triggerFraction = 0.84f,
                    type = VibeMintPromptType.RHYTHMIC_CHALLENGE,
                    categoryTag = "Desafío de Pulso",
                    title = "Desafío 2 · Sincronización Rítmica (100 BPM)",
                    subtitle = "Escucha el patrón de referencia y realiza al menos 4 toques constantes siguiendo el pulso.",
                    stimulusId = PerceptualStimulusId.RHYTHM_PULSE_GUIDE
                )
            )

            // Chapter 9: ADVANCED ANALYSIS
            add(
                PromptSpec(
                    id = "adv_lens",
                    chapterIndex = 8,
                    triggerFraction = 0.72f,
                    type = VibeMintPromptType.SINGLE_CHOICE,
                    categoryTag = "Enfoque del Análisis",
                    title = "Tus datos ya están procesados. ¿Qué dimensión quieres priorizar primero?",
                    subtitle = "Configuramos la vista inicial del panel de Inteligencia Musical.",
                    options = listOf(
                        PromptOption("balance", "Equilibrio entre ejes musicales", "Comparar ritmo, energía y exploración"),
                        PromptOption("perception", "Desempeño en pruebas auditivas", "Revisar precisión rítmica y armónica"),
                        PromptOption("habits", "Patrones de escucha y contextos", "Entender cómo y cuándo escuchas")
                    )
                )
            )

            // Chapter 10: INTELLIGENCE INSIGHTS
            add(
                PromptSpec(
                    id = "insights_reaction",
                    chapterIndex = 9,
                    triggerFraction = 0.78f,
                    type = VibeMintPromptType.RATING_SCALE,
                    categoryTag = "Validación del Perfil",
                    title = "Al ver tus primeros gráficos comparativos, ¿qué tan fiel sientes el reflejo?",
                    subtitle = "Tu valoración queda registrada en la metodología del informe final.",
                    ratingLowLabel = "1 · Sorprendente / Distinto",
                    ratingHighLabel = "5 · Totalmente fiel"
                )
            )

            // Chapter 11: PERSONALIZATION (adapts directly to Ch 4 discovery mode!)
            val persAdaptiveReason = if (prefersDiscovery) {
                "Ajustado a tu perfil Explorador: priorizamos rutas de descubrimiento fresco."
            } else {
                "Ajustado a tu estilo selectivo: equilibramos afinidad segura con matices nuevos."
            }
            add(
                PromptSpec(
                    id = "pers_routes",
                    chapterIndex = 10,
                    triggerFraction = 0.75f,
                    type = VibeMintPromptType.MULTI_SELECT,
                    categoryTag = "Personalización",
                    title = "Elige hasta 2 rutas recomendadas para incluir en tu informe final",
                    subtitle = "Las convertiremos en búsquedas directas listas para explorar en VIBEATS.",
                    adaptiveReason = persAdaptiveReason,
                    minSelections = 1,
                    maxSelections = 2,
                    options = listOf(
                        PromptOption("route_deep_focus", "Sesiones instrumentales / foco", "Capas atmosféricas sin saturación"),
                        PromptOption("route_fresh_pulse", "Novedades de ritmo alto", "Estrenos y mezclas de alta energía"),
                        PromptOption("route_organic_live", "Grabaciones orgánicas y en vivo", "Dinámica instrumental y voz real"),
                        PromptOption("route_hybrid_fusion", "Fusiones de género contemporáneas", "Cruce de electrónica, R&B y escena urbana")
                    )
                )
            )
        }
    }
}
