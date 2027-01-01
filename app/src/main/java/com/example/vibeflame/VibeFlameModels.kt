package com.example.vibeflame

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

/**
 * Exact 12 official VIBE FLAME progression levels.
 * Names, day intervals, and color identities must remain exact.
 */
@Serializable
enum class VibeFlameLevel(
    val number: Int,
    val displayName: String,
    val minDays: Int,
    val maxDays: Int?, // null = open-ended (250+)
    val primaryHex: Long,
    val secondaryHex: Long,
    val accentHex: Long,
    val rangeLabel: String,
    val tagline: String
) {
    CHISPA(
        number = 1,
        displayName = "CHISPA",
        minDays = 1,
        maxDays = 3,
        primaryHex = 0xFFFFD54F,
        secondaryHex = 0xFFFFA000,
        accentHex = 0xFFFFF8E1,
        rangeLabel = "Días 1–3",
        tagline = "El primer destello de tu hábito musical"
    ),
    BRASA(
        number = 2,
        displayName = "BRASA",
        minDays = 4,
        maxDays = 6,
        primaryHex = 0xFFFFB300,
        secondaryHex = 0xFFFF6F00,
        accentHex = 0xFFFFE082,
        rangeLabel = "Días 4–6",
        tagline = "Calor constante que nunca se apaga"
    ),
    LLAMA(
        number = 3,
        displayName = "LLAMA",
        minDays = 7,
        maxDays = 13,
        primaryHex = 0xFFFF8F00,
        secondaryHex = 0xFFFF3D00,
        accentHex = 0xFFFFCC80,
        rangeLabel = "Días 7–13",
        tagline = "Tu primera semana arde con fuerza"
    ),
    FOGATA(
        number = 4,
        displayName = "FOGATA",
        minDays = 14,
        maxDays = 20,
        primaryHex = 0xFFFF5722,
        secondaryHex = 0xFFBF360C,
        accentHex = 0xFFFFAB91,
        rangeLabel = "Días 14–20",
        tagline = "Dos semanas reuniendo tu mejor música"
    ),
    INCENDIO(
        number = 5,
        displayName = "INCENDIO",
        minDays = 21,
        maxDays = 29,
        primaryHex = 0xFFFF1744,
        secondaryHex = 0xFFB71C1C,
        accentHex = 0xFFFF8A80,
        rangeLabel = "Días 21–29",
        tagline = "Intensidad imparable en cada canción"
    ),
    INFERNO(
        number = 6,
        displayName = "INFERNO",
        minDays = 30,
        maxDays = 44,
        primaryHex = 0xFFE91E63,
        secondaryHex = 0xFF880E4F,
        accentHex = 0xFFF48FB1,
        rangeLabel = "Días 30–44",
        tagline = "Un mes entero de fuego carmesí"
    ),
    FUEGO_ETERNO(
        number = 7,
        displayName = "FUEGO ETERNO",
        minDays = 45,
        maxDays = 59,
        primaryHex = 0xFFD500F9,
        secondaryHex = 0xFF6A1B9A,
        accentHex = 0xFFEA80FC,
        rangeLabel = "Días 45–59",
        tagline = "Tu ritmo ya trasciende el tiempo"
    ),
    SOLAR(
        number = 8,
        displayName = "SOLAR",
        minDays = 60,
        maxDays = 89,
        primaryHex = 0xFF7C4DFF,
        secondaryHex = 0xFF311B92,
        accentHex = 0xFFB388FF,
        rangeLabel = "Días 60–89",
        tagline = "Energía violeta de órbita mayor"
    ),
    FENIX(
        number = 9,
        displayName = "FÉNIX",
        minDays = 90,
        maxDays = 119,
        primaryHex = 0xFF2979FF,
        secondaryHex = 0xFF0D47A1,
        accentHex = 0xFF82B1FF,
        rangeLabel = "Días 90–119",
        tagline = "Tres meses renaciendo con cada beat"
    ),
    COSMICA(
        number = 10,
        displayName = "CÓSMICA",
        minDays = 120,
        maxDays = 179,
        primaryHex = 0xFF00E5FF,
        secondaryHex = 0xFF006064,
        accentHex = 0xFF84FFFF,
        rangeLabel = "Días 120–179",
        tagline = "Tu racha brilla en toda la galaxia"
    ),
    SUPREMA(
        number = 11,
        displayName = "SUPREMA",
        minDays = 180,
        maxDays = 249,
        primaryHex = 0xFFECEFF1,
        secondaryHex = 0xFF90A4AE,
        accentHex = 0xFFFFFFFF,
        rangeLabel = "Días 180–249",
        tagline = "Pureza platino de constancia absoluta"
    ),
    LEGENDARIA(
        number = 12,
        displayName = "LEGENDARIA",
        minDays = 250,
        maxDays = null,
        primaryHex = 0xFFFFE57F,
        secondaryHex = 0xFFFF4081,
        accentHex = 0xFF00E5FF,
        rangeLabel = "Días 250+",
        tagline = "La corona iridiscente del universo VIBEATS"
    );

    val primaryColor: Color get() = Color(primaryHex)
    val secondaryColor: Color get() = Color(secondaryHex)
    val accentColor: Color get() = Color(accentHex)

    companion object {
        fun forDays(days: Int): VibeFlameLevel {
            val safe = days.coerceAtLeast(1)
            return entries.firstOrNull { level ->
                safe >= level.minDays && (level.maxDays == null || safe <= level.maxDays)
            } ?: CHISPA
        }

        fun byNumber(num: Int): VibeFlameLevel =
            entries.firstOrNull { it.number == num } ?: CHISPA

        fun nextAfter(level: VibeFlameLevel): VibeFlameLevel? =
            entries.getOrNull(level.ordinal + 1)
    }
}

@Serializable
enum class DayStatus {
    COMPLETED,
    PENDING,
    MISSED,
    RECOVERED,
    FUTURE
}

@Serializable
data class FlameEvolutionEvent(
    val levelNumber: Int,
    val levelName: String,
    val dateKey: String,
    val streakDays: Int,
    val type: String = "LEVEL_UP" // "START", "LEVEL_UP", "RECOVERY"
)

@Serializable
data class VibeFlameState(
    val initializedFirstDay: Boolean = false,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val highestLevelReached: Int = 1,
    val lastSeenLevel: Int = 1,
    val lastActiveDate: String = "",
    val lastCompletedDate: String = "",
    val streakStartDate: String = "",
    val dailySeconds: Map<String, Long> = emptyMap(),
    val dayStatuses: Map<String, DayStatus> = emptyMap(),
    val recoveriesAvailable: Int = VibeFlameEngine.MAX_RECOVERIES,
    val recoveriesUsed: Int = 0,
    val recoveredDates: List<String> = emptyList(),
    val lastRewardedMilestoneDay: Int = 0,
    val lostStreakSnapshot: Int = 0,
    val pendingRecoveryDates: List<String> = emptyList(),
    val evolutionHistory: List<FlameEvolutionEvent> = emptyList()
) {
    val currentLevel: VibeFlameLevel
        get() = VibeFlameLevel.forDays(currentStreak.coerceAtLeast(1))

    val nextLevel: VibeFlameLevel?
        get() = VibeFlameLevel.nextAfter(currentLevel)

    val daysToNextLevel: Int
        get() = nextLevel?.let { (it.minDays - currentStreak.coerceAtLeast(1)).coerceAtLeast(0) } ?: 0

    val levelProgress: Float
        get() {
            val next = nextLevel ?: return 1f
            val cur = currentLevel
            val span = (next.minDays - cur.minDays).coerceAtLeast(1)
            val done = (currentStreak - cur.minDays).coerceAtLeast(0)
            return (done.toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }

    val hasPendingEvolution: Boolean
        get() = initializedFirstDay && currentLevel.number > lastSeenLevel

    val canRecoverStreak: Boolean
        get() = lostStreakSnapshot > 0 && pendingRecoveryDates.isNotEmpty() && recoveriesAvailable > 0

    fun secondsFor(dateKey: String): Long = dailySeconds[dateKey] ?: 0L

    fun isTodayCompleted(todayKey: String): Boolean =
        dayStatuses[todayKey] == DayStatus.COMPLETED || dayStatuses[todayKey] == DayStatus.RECOVERED
}
