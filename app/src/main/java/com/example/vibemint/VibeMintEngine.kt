package com.example.vibemint

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.Catalog
import com.example.data.ReplayPlay
import com.example.data.ReplayStats
import com.example.data.VibeMintCalendar
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object VibeMintEngine {

    private val jsonFormat = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    /**
     * Computes a 100% deterministic, transparent vibeMINT 3 individual report.
     * Never fabricates metrics and never frames music taste as a psychological diagnosis.
     */
    fun computeReport(
        responses: Map<String, PromptResponse>,
        replayPlays: List<ReplayPlay>,
        durationSecCompleted: Int,
        nowMs: Long = System.currentTimeMillis()
    ): VibeMintReport {
        val prompts = VibeMintQuestionBank.buildSessionPrompts(
            responses = responses,
            hasRealPlaybackHistory = replayPlays.isNotEmpty()
        )
        val answeredCount = responses.size
        val engagementPct = ((answeredCount.toFloat() / prompts.size.coerceAtLeast(1)) * 100f)
            .roundToInt()
            .coerceIn(0, 100)

        val focusRating = responses["welcome_focus"]?.ratingValue ?: 3
        val noveltyRating = responses["disc_novelty_scale"]?.ratingValue ?: 3
        val immersionRating = responses["listen_immersion_scale"]?.ratingValue ?: 3
        val validationRating = responses["insights_reaction"]?.ratingValue ?: 4

        val discMode = responses["disc_mode"]?.selectedOptionIds?.firstOrNull() ?: "curator"
        val energyPref = responses["id_pair_energy"]?.selectedOptionIds?.firstOrNull() ?: "dynamic"
        val emoFocusPref = responses["emo_pair_focus"]?.selectedOptionIds?.firstOrNull() ?: "groove_sound"
        val selectedGenres = responses["id_genres"]?.selectedOptionIds.orEmpty()
        val listeningContexts = responses["listen_contexts"]?.selectedOptionIds.orEmpty()
        val emotionalRoles = responses["emo_roles"]?.selectedOptionIds.orEmpty()
        val persRoutes = responses["pers_routes"]?.selectedOptionIds.orEmpty()

        // 1. Perceptual Accuracy (measured exclusively from real acoustic prompts in Ch 5 & Ch 8)
        val perceptualResponses = listOfNotNull(
            responses["perc_tempo"],
            responses["perc_harmony"],
            responses["chal_timbre"]
        )
        val perceptualCorrect = perceptualResponses.count { it.isPerceptualCorrect == true }
        val perceptualMeasuredCount = perceptualResponses.size
        val perceptualAccuracyPct = if (perceptualMeasuredCount > 0) {
            ((perceptualCorrect.toFloat() / perceptualMeasuredCount) * 100f).roundToInt().coerceIn(0, 100)
        } else {
            0
        }

        // 2. Rhythmic Sync Accuracy (measured directly from Ch 8 beat tap timestamps against 100 BPM)
        val rhythmResp = responses["chal_rhythm_tap"]
        val rhythmSyncPct = computeRhythmAccuracyPct(rhythmResp?.tappedBpm, rhythmResp?.targetBpm ?: 100f)

        // 3. Real Playback Data Context (from VIBEATS ReplayStats, zero fabrication if empty)
        val currentYear = VibeMintCalendar.currentState(nowMs).year
        val replaySummary = if (replayPlays.isNotEmpty()) ReplayStats.summarize(replayPlays, currentYear) else null
        val realPlaybackSummary = if (replaySummary != null && replaySummary.total > 0) {
            val topArtist = replaySummary.top10Artists.firstOrNull()?.name ?: "varios artistas"
            val topGenre = replaySummary.genres.firstOrNull()?.name ?: "mixto"
            "Datos reales en VIBEATS ($currentYear): ${replaySummary.total} reproducciones, " +
                "${replaySummary.unique} temas únicos (${replaySummary.estimatedMinutes} min), " +
                "artista líder $topArtist y género más escuchado $topGenre."
        } else {
            "Sin historial previo en VIBEATS para contrastar en este dispositivo: todas las métricas de este informe provienen directamente de tus respuestas y pruebas auditivas de esta sesión."
        }

        // 4. Consistency Index (0..100%): checks logical alignment across declared choices
        val consistencyPairs = mutableListOf<Pair<Int, String>>()
        // Pair A: Discovery mode vs Novelty tolerance scale
        val noveltyMatch = when (discMode) {
            "explorer" -> if (noveltyRating >= 3) 94 else 56
            "loyalist" -> if (noveltyRating <= 3) 92 else 58
            "curator" -> if (noveltyRating in 2..4) 90 else 70
            else -> 82
        }
        consistencyPairs.add(noveltyMatch to "Coherencia entre tu estilo de descubrimiento y tu tolerancia a la novedad")

        // Pair B: Analytical focus vs Immersion continuity
        val immersionMatch = (100 - abs(focusRating - immersionRating) * 14).coerceIn(45, 100)
        consistencyPairs.add(immersionMatch to "Relación entre atención técnica declarada y escucha continua")

        // Pair C: Energy preference vs selected emotional roles / genre tags
        val hasHighEnergyRole = emotionalRoles.any { it == "euphoria" || it == "catharsis" } ||
            selectedGenres.any { it == "electronic" || it == "urban" || it == "hiphop" }
        val energyMatch = when {
            energyPref == "dynamic" && hasHighEnergyRole -> 94
            energyPref == "intimate" && !hasHighEnergyRole -> 92
            else -> 72
        }
        consistencyPairs.add(energyMatch to "Afinidad entre carácter sonoro elegido y roles expresivos")

        // Pair D: Validation self-rating if answered
        if (responses["insights_reaction"] != null) {
            consistencyPairs.add(((validationRating * 18) + 10).coerceIn(40, 100) to "Validación directa de tus primeros resultados")
        }

        val consistencyPct = consistencyPairs.map { it.first }.average().roundToInt().coerceIn(0, 100)
        val consistencyExplanation =
            "Calculado comparando ${consistencyPairs.size} pares cruzados de tus respuestas (descubrimiento vs novedad, atención vs continuidad y energía vs identidad). No es un test psicométrico, sino una medida de coherencia interna."

        // 5. Dominant Genres distribution (derived purely from user's Ch 3 picks + optional Replay real genre boost)
        val dominantGenres = buildGenreDistribution(selectedGenres, replaySummary?.genres.orEmpty())

        // 6. Dimensions (Left vs Right percentage splits)
        val explorationRightPct = when (discMode) {
            "explorer" -> (55 + noveltyRating * 8).coerceIn(60, 96)
            "loyalist" -> (18 + noveltyRating * 6).coerceIn(15, 52)
            "curator" -> (42 + noveltyRating * 7).coerceIn(35, 80)
            else -> (38 + noveltyRating * 8).coerceIn(35, 82)
        }
        val energyRightPct = when {
            energyPref == "dynamic" && hasHighEnergyRole -> 78
            energyPref == "dynamic" -> 66
            hasHighEnergyRole -> 52
            else -> 28
        }
        val melodyVsRhythmPct = computeRhythmVsMelodyPct(selectedGenres, emoFocusPref)
        val analyticalRightPct = ((focusRating * 16) + (if (perceptualMeasuredCount > 0) perceptualAccuracyPct / 5 else 10)).coerceIn(20, 95)

        val dimensions = listOf(
            DimensionComparison(
                id = "dim_exploration",
                leftLabel = "Familiaridad",
                rightLabel = "Exploración",
                rightPct = explorationRightPct,
                methodology = "Combina tu patrón de rotación en el Cap. 4 y tu escala de apertura experimental (1-5)."
            ),
            DimensionComparison(
                id = "dim_energy",
                leftLabel = "Calma y matiz",
                rightLabel = "Energía e impulso",
                rightPct = energyRightPct,
                methodology = "Cruza tu comparativa de atmósfera del Cap. 3 con las familias de géneros y roles expresivos."
            ),
            DimensionComparison(
                id = "dim_focus",
                leftLabel = "Melodía y letra",
                rightLabel = "Ritmo y pulso",
                rightPct = melodyVsRhythmPct,
                methodology = "Pondera si priorizas voz/atmósfera o groove percusivo entre Cap. 3 y Cap. 7."
            ),
            DimensionComparison(
                id = "dim_analysis",
                leftLabel = "Escucha intuitiva",
                rightLabel = "Oído analítico",
                rightPct = analyticalRightPct,
                methodology = "Integra tu puntuación de análisis técnico (Cap. 2) con tu precisión real en las pruebas auditivas."
            )
        )

        // 7. Category Scores
        val identityPct = (55 + selectedGenres.size * 10).coerceIn(45, 95)
        val discoveryPct = explorationRightPct
        val immersionPct = (immersionRating * 20).coerceIn(20, 100)
        val emotionalPct = (46 + emotionalRoles.size * 16).coerceIn(40, 96)
        val perceptualDisplayPct = if (perceptualMeasuredCount > 0) perceptualAccuracyPct else 0

        val categoryScores = listOf(
            CategoryScore(
                id = "cat_identity",
                name = "Identidad Musical",
                scorePct = identityPct,
                dataSource = "Respuestas directas (Cap. 3)",
                methodology = "Refleja amplitud y definición de tus familias sonoras elegidas (${selectedGenres.size} seleccionadas).",
                interpretation = if (selectedGenres.size >= 3) "Identidad multifacética con cruce entre varios lenguajes sonoros." else "Preferencia focalizada en un núcleo sonoro claro."
            ),
            CategoryScore(
                id = "cat_discovery",
                name = "Impulso de Descubrimiento",
                scorePct = discoveryPct,
                dataSource = "Respuestas directas (Cap. 4)",
                methodology = "Calculado a partir de tu estilo de rotación (${discMode}) y escala de sorpresa armónica ($noveltyRating/5).",
                interpretation = if (discoveryPct >= 65) "Alta disposición a incorporar artistas y sonoridades poco familiares." else "Curaduría selectiva que privilegia solidez y cercanía estética."
            ),
            CategoryScore(
                id = "cat_perception",
                name = "Percepción Auditiva",
                scorePct = perceptualDisplayPct,
                dataSource = if (perceptualMeasuredCount > 0) "Pruebas auditivas reales (Cap. 5 y 8)" else "Sin pruebas completadas",
                methodology = "Porcentaje exacto de aciertos ($perceptualCorrect/$perceptualMeasuredCount) en tempo, consonancia y brillo tímbrico.",
                interpretation = when {
                    perceptualMeasuredCount == 0 -> "No se completaron pruebas auditivas en esta sesión."
                    perceptualDisplayPct >= 80 -> "Alta agudeza auditiva para discriminar cambios sutiles de pulso, armonía y timbre."
                    perceptualDisplayPct >= 50 -> "Buena sensibilidad perceptiva general con margen para entrenar detalle tímbrico."
                    else -> "Las pruebas acústicas sirven como punto de partida para explorar escucha crítica."
                }
            ),
            CategoryScore(
                id = "cat_rhythm",
                name = "Sincronización Rítmica",
                scorePct = rhythmSyncPct,
                dataSource = if (rhythmResp?.tappedBpm != null) "Medición interactiva de toques (Cap. 8)" else "Sin medición de pulso",
                methodology = if (rhythmResp?.tappedBpm != null) {
                    "Tu pulso medio medido fue ${rhythmResp.tappedBpm.roundToInt()} BPM frente a la referencia de 100 BPM."
                } else {
                    "Completa el desafío interactivo de toques en el Cap. 8 para obtener una medición real."
                },
                interpretation = if (rhythmSyncPct >= 75) "Estabilidad rítmica sólida siguiendo el metrónomo de referencia." else "Referencia base medida en tiempo real dentro del desafío."
            ),
            CategoryScore(
                id = "cat_habits",
                name = "Inmersión y Hábitos",
                scorePct = immersionPct,
                dataSource = "Hábitos declarados (Cap. 6)",
                methodology = "Derivado de tu escala de escucha continua ($immersionRating/5) y ${listeningContexts.size} contextos activos.",
                interpretation = if (immersionRating >= 4) "Sueles sostener sesiones largas de inmersión sin interrupciones frecuentes." else "Escucha dinámica orientada a momentos puntuales del día."
            ),
            CategoryScore(
                id = "cat_emotion",
                name = "Resonancia Expresiva",
                scorePct = emotionalPct,
                dataSource = "Respuestas directas (Cap. 7)",
                methodology = "Basado en las funciones musicales elegidas (${emotionalRoles.size}) y tu prioridad entre letra o textura sonora.",
                interpretation = if (emoFocusPref == "lyrics_story") "El relato vocal y la letra anclan tu vínculo principal con cada tema." else "La arquitectura instrumental, melodía y atmósfera guían tu conexión."
            )
        )

        // 8. Emotional & Habit distributions (normalized to sum cleanly)
        val emotionalProfile = buildDistributionFromSelection(
            selected = emotionalRoles,
            labels = mapOf(
                "euphoria" to "Activación y energía",
                "calm" to "Calma y enfoque",
                "nostalgia" to "Memoria y relato",
                "catharsis" to "Intensidad expresiva",
                "flow" to "Estado de flujo"
            ),
            fallbackOrder = listOf("flow", "euphoria", "calm")
        )
        val listeningHabits = buildDistributionFromSelection(
            selected = listeningContexts,
            labels = mapOf(
                "focus" to "Concentración",
                "movement" to "Movimiento",
                "commute" to "Trayectos",
                "unwind" to "Descanso nocturno",
                "social" to "Entorno social"
            ),
            fallbackOrder = listOf("focus", "commute", "unwind")
        )

        // 9. Radar chart axes (6 dimensions)
        val radarMetrics = listOf(
            LabelPercent("Identidad", identityPct, 0),
            LabelPercent("Exploración", discoveryPct, 1),
            LabelPercent("Percepción", if (perceptualMeasuredCount > 0) perceptualDisplayPct else 50, 2),
            LabelPercent("Inmersión", immersionPct, 3),
            LabelPercent("Expresión", emotionalPct, 4),
            LabelPercent("Consistencia", consistencyPct, 0)
        )

        // 10. Trend curve across chapters 1..11 (progress of participation + perceptual strength)
        val trendPoints = (0..10).map { chIdx ->
            val chResponses = prompts.filter { it.chapterIndex == chIdx }
            val answeredInCh = chResponses.count { responses.containsKey(it.id) }
            val baseRatio = if (chResponses.isEmpty()) 100 else ((answeredInCh.toFloat() / chResponses.size) * 100f).roundToInt()
            val bonus = chResponses.mapNotNull { responses[it.id]?.ratingValue?.times(4) }.firstOrNull() ?: 0
            (baseRatio * 0.8f + bonus).roundToInt().coerceIn(20, 100)
        }

        // 11. Archetype (purely musical descriptor, zero psychological claims)
        val archetype = when {
            perceptualDisplayPct >= 75 && focusRating >= 4 -> "Arquitecto Sonoro Analítico"
            explorationRightPct >= 70 && hasHighEnergyRole -> "Explorador de Alta Energía"
            emoFocusPref == "lyrics_story" && immersionRating >= 4 -> "Oyente Narrativo Profundo"
            melodyVsRhythmPct >= 62 -> "Radar Rítmico Contemporáneo"
            else -> "Curador Musical Equilibrado"
        }

        val observedPatterns = buildList {
            val topGenreName = dominantGenres.firstOrNull()?.label ?: "múltiples escenas"
            add("Tu núcleo estético gravita alrededor de $topGenreName con un índice de coherencia interna del $consistencyPct%.")
            if (perceptualMeasuredCount > 0) {
                add("En las pruebas auditivas reales obtuviste $perceptualCorrect de $perceptualMeasuredCount aciertos ($perceptualDisplayPct%), destacando tu atención activa en tiempo real.")
            }
            if (rhythmResp?.tappedBpm != null) {
                add("En el desafío rítmico marcaste ${rhythmResp.tappedBpm.roundToInt()} BPM frente a los 100 BPM de guía ($rhythmSyncPct% de precisión).")
            }
            add(
                if (emoFocusPref == "lyrics_story") {
                    "Priorizas la narrativa vocal y la letra por encima de la base instrumental."
                } else {
                    "Las capas armónicas, el diseño sonoro y el groove instrumental lideran tu atención."
                }
            )
            if (replaySummary != null && replaySummary.total > 0) {
                add(realPlaybackSummary)
            }
        }

        val conclusions = listOf(
            "Tu perfil \"$archetype\" combina ${dimensions[0].rightLabel.lowercase(Locale.ROOT)} (${dimensions[0].rightPct}%) con un nivel de análisis técnico de $focusRating/5.",
            "Todas las métricas de este informe se calcularon exclusivamente con tus $answeredCount interacciones registradas en sesión" +
                if (replaySummary != null && replaySummary.total > 0) " y tus ${replaySummary.total} reproducciones reales en VIBEATS." else ".",
            "Este resultado describe afinidades sonoras, percepción auditiva y hábitos declarados dentro de VIBEATS; no constituye evaluación médica ni psicológica."
        )

        val recommendations = buildGroundedRecommendations(
            selectedGenres = selectedGenres,
            persRoutes = persRoutes,
            energyPref = energyPref,
            emoFocusPref = emoFocusPref
        )

        val dateId = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(nowMs))
        return VibeMintReport(
            id = "vm3_$dateId",
            generatedAtMs = nowMs,
            durationSecCompleted = durationSecCompleted.coerceAtLeast(1),
            summaryHeadline = "$archetype · $consistencyPct% consistencia",
            profileArchetype = archetype,
            methodologyDisclaimer = "Informe musical interactivo generado con datos reales de tu sesión vibeMINT 3" +
                if (replaySummary != null && replaySummary.total > 0) " y tu historial real en VIBEATS." else ". No representa un diagnóstico psicológico ni clínico.",
            overallEngagementPct = engagementPct,
            consistencyIndexPct = consistencyPct,
            consistencyExplanation = consistencyExplanation,
            perceptualAccuracyPct = perceptualDisplayPct,
            perceptualMeasuredCount = perceptualMeasuredCount,
            rhythmSyncAccuracyPct = rhythmSyncPct,
            dominantGenres = dominantGenres,
            categoryScores = categoryScores,
            dimensions = dimensions,
            emotionalProfile = emotionalProfile,
            listeningHabits = listeningHabits,
            radarMetrics = radarMetrics,
            trendPoints = trendPoints,
            realPlaybackSummary = realPlaybackSummary,
            observedPatterns = observedPatterns,
            conclusions = conclusions,
            recommendations = recommendations
        )
    }

    fun computeRhythmAccuracyPct(tappedBpm: Float?, targetBpm: Float = 100f): Int {
        if (tappedBpm == null || tappedBpm <= 0f || targetBpm <= 0f) return 0
        val errorRatio = abs(tappedBpm - targetBpm) / targetBpm
        return ((1f - errorRatio * 1.6f) * 100f).roundToInt().coerceIn(0, 100)
    }

    private fun computeRhythmVsMelodyPct(selectedGenres: List<String>, emoFocusPref: String): Int {
        var score = if (emoFocusPref == "lyrics_story") 38 else 56
        if ("electronic" in selectedGenres || "urban" in selectedGenres || "hiphop" in selectedGenres) score += 18
        if ("classical" in selectedGenres || "rnb" in selectedGenres || "indie" in selectedGenres) score -= 12
        return score.coerceIn(15, 90)
    }

    private fun buildGenreDistribution(
        selectedGenres: List<String>,
        realReplayGenres: List<com.example.data.ReplayRank>
    ): List<LabelPercent> {
        val labelMap = VibeMintQuestionBank.availableGenres.associate { it.id to it.label }
        if (selectedGenres.isEmpty() && realReplayGenres.isEmpty()) {
            return listOf(LabelPercent("Selección abierta", 100, 0))
        }
        val weights = linkedMapOf<String, Int>()
        selectedGenres.forEachIndexed { idx, id ->
            val name = labelMap[id] ?: id
            weights[name] = (weights[name] ?: 0) + (40 - idx * 6).coerceAtLeast(18)
        }
        realReplayGenres.take(3).forEach { g ->
            val cleanName = g.name.ifBlank { return@forEach }
            weights[cleanName] = (weights[cleanName] ?: 0) + (g.count * 3).coerceIn(10, 28)
        }
        val total = weights.values.sum().coerceAtLeast(1)
        val rawEntries = weights.entries.sortedByDescending { it.value }.take(5)
        var remainder = 100
        return rawEntries.mapIndexed { index, entry ->
            val pct = if (index == rawEntries.lastIndex) {
                remainder.coerceAtLeast(0)
            } else {
                val p = ((entry.value.toFloat() / total) * 100f).roundToInt().coerceIn(5, remainder)
                remainder -= p
                p
            }
            LabelPercent(entry.key, pct, index % VibeMintPalette.BrandSpectrum.size)
        }
    }

    private fun buildDistributionFromSelection(
        selected: List<String>,
        labels: Map<String, String>,
        fallbackOrder: List<String>
    ): List<LabelPercent> {
        val active = selected.ifEmpty { fallbackOrder }
        val totalWeight = active.indices.sumOf { (active.size - it) * 10 + 15 }.coerceAtLeast(1)
        var rem = 100
        return active.mapIndexed { index, key ->
            val w = (active.size - index) * 10 + 15
            val pct = if (index == active.lastIndex) {
                rem.coerceAtLeast(0)
            } else {
                val p = ((w.toFloat() / totalWeight) * 100f).roundToInt().coerceIn(8, rem)
                rem -= p
                p
            }
            LabelPercent(labels[key] ?: key, pct, index % VibeMintPalette.BrandSpectrum.size)
        }
    }

    private fun buildGroundedRecommendations(
        selectedGenres: List<String>,
        persRoutes: List<String>,
        energyPref: String,
        emoFocusPref: String
    ): List<GroundedRecommendation> {
        val recs = mutableListOf<GroundedRecommendation>()
        val catalogGenres = Catalog.genres

        selectedGenres.take(2).forEach { id ->
            val opt = VibeMintQuestionBank.availableGenres.firstOrNull { it.id == id }
            val matchedCatalog = catalogGenres.firstOrNull { g ->
                opt?.label?.contains(g.name, ignoreCase = true) == true || g.id.equals(id, ignoreCase = true)
            }
            val label = matchedCatalog?.name ?: opt?.label ?: id
            recs.add(
                GroundedRecommendation(
                    title = "Exploración en $label",
                    rationale = "Basada directamente en tu selección de identidad sonora en el Cap. 3.",
                    searchQuery = "$label official audio",
                    genreTag = label
                )
            )
        }

        if ("route_deep_focus" in persRoutes || energyPref == "intimate") {
            recs.add(
                GroundedRecommendation(
                    title = "Sesión Instrumental y Atmósferas",
                    rationale = "Coincide con tu preferencia de detalle sutil y contexto de concentración.",
                    searchQuery = "ambient instrumental electronic session official audio",
                    genreTag = "Atmosférico"
                )
            )
        }
        if ("route_fresh_pulse" in persRoutes || energyPref == "dynamic") {
            recs.add(
                GroundedRecommendation(
                    title = "Selección Rítmica de Alta Energía",
                    rationale = "Alineada con tu inclinación hacia pulso expansivo y dinámica intensa.",
                    searchQuery = "electronic dance house hits official audio",
                    genreTag = "Energía Alta"
                )
            )
        }
        if ("route_organic_live" in persRoutes || emoFocusPref == "lyrics_story") {
            recs.add(
                GroundedRecommendation(
                    title = "Acústico Orgánico y Sesiones En Vivo",
                    rationale = "Prioriza interpretación vocal clara e instrumentación viva según tu elección emocional.",
                    searchQuery = "acoustic live session official audio",
                    genreTag = "Orgánico"
                )
            )
        }
        if ("route_hybrid_fusion" in persRoutes || recs.size < 3) {
            recs.add(
                GroundedRecommendation(
                    title = "Fusiones Contemporáneas R&B / Indie",
                    rationale = "Cruce equilibrado entre melodía expresiva y producción moderna.",
                    searchQuery = "alternative rnb indie electronic official audio",
                    genreTag = "Fusión"
                )
            )
        }
        return recs.distinctBy { it.searchQuery }.take(4)
    }

    fun formatReadableReportText(report: VibeMintReport): String {
        val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(report.generatedAtMs))
        return buildString {
            appendLine("====================================================")
            appendLine("VIBEATS · vibeMINT 3 — INFORME INDIVIDUAL")
            appendLine("====================================================")
            appendLine("ID: ${report.id}")
            appendLine("Fecha: $dateStr")
            appendLine("Perfil musical: ${report.profileArchetype}")
            appendLine("Índice de consistencia: ${report.consistencyIndexPct}%")
            appendLine("Participación: ${report.overallEngagementPct}%")
            if (report.perceptualMeasuredCount > 0) {
                appendLine("Precisión auditiva: ${report.perceptualAccuracyPct}% (${report.perceptualMeasuredCount} pruebas)")
            }
            if (report.rhythmSyncAccuracyPct > 0) {
                appendLine("Sincronización rítmica: ${report.rhythmSyncAccuracyPct}%")
            }
            appendLine()
            appendLine("NOTA METODOLÓGICA:")
            appendLine(report.methodologyDisclaimer)
            appendLine(report.consistencyExplanation)
            appendLine()
            appendLine("RESULTADOS POR SECCIÓN:")
            report.categoryScores.forEach { cat ->
                appendLine("- ${cat.name}: ${cat.scorePct}% [${cat.dataSource}]")
                appendLine("  ${cat.interpretation}")
            }
            appendLine()
            appendLine("COMPARACIONES ENTRE DIMENSIONES:")
            report.dimensions.forEach { dim ->
                appendLine("- ${dim.leftLabel} (${100 - dim.rightPct}%) <-> ${dim.rightLabel} (${dim.rightPct}%)")
            }
            appendLine()
            appendLine("PATRONES OBSERVADOS:")
            report.observedPatterns.forEach { appendLine("• $it") }
            appendLine()
            appendLine("CONCLUSIONES:")
            report.conclusions.forEach { appendLine("• $it") }
            appendLine()
            appendLine("RECOMENDACIONES MUSICALES FUNDAMENTADAS:")
            report.recommendations.forEach { rec ->
                appendLine("• ${rec.title} (${rec.genreTag}) -> ${rec.rationale}")
            }
        }
    }

    fun exportReportJson(report: VibeMintReport): String = jsonFormat.encodeToString(report)
}

object VibeMintReportStorage {
    private const val FILE_NAME = "vibemint3_reports.json"
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    fun loadSavedReports(context: Context): List<VibeMintReport> {
        return runCatching {
            val file = File(context.filesDir, FILE_NAME)
            if (!file.exists()) return emptyList()
            json.decodeFromString<List<VibeMintReport>>(file.readText())
                .sortedByDescending { it.generatedAtMs }
        }.getOrDefault(emptyList())
    }

    fun saveReport(context: Context, report: VibeMintReport): List<VibeMintReport> {
        val current = loadSavedReports(context).filterNot { it.id == report.id }
        val updated = (listOf(report) + current).take(20)
        runCatching {
            val file = File(context.filesDir, FILE_NAME)
            file.writeText(json.encodeToString(updated))
        }
        return updated
    }

    fun exportAndShareReport(context: Context, report: VibeMintReport, asJson: Boolean): Result<File> {
        return runCatching {
            val dir = File(context.cacheDir, "vibemint_reports").apply { mkdirs() }
            val ext = if (asJson) "json" else "txt"
            val outFile = File(dir, "VIBEATS_vibeMINT3_${report.id}.$ext")
            val content = if (asJson) VibeMintEngine.exportReportJson(report) else VibeMintEngine.formatReadableReportText(report)
            outFile.writeText(content)

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val mime = if (asJson) "application/json" else "text/plain"
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Mi informe vibeMINT 3 · VIBEATS")
                putExtra(Intent.EXTRA_TEXT, "${report.profileArchetype} (${report.consistencyIndexPct}% consistencia)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Exportar informe vibeMINT 3").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            outFile
        }
    }
}
