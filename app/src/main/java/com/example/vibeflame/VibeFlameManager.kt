package com.example.vibeflame

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

/**
 * Pure, testable streak engine for VIBE FLAME.
 * - First entry initializes Day 1 of the streak.
 * - Ongoing days require strictly > 5 minutes (> 300 seconds) of real effective playback.
 * - Validates dates cleanly to avoid duplicates or backwards-clock corruption.
 * - Manages up to 5 accumulated recoveries with zero duplication.
 */
object VibeFlameEngine {
    const val MAX_RECOVERIES = 5
    const val REQUIRED_DAILY_SECONDS = 300L // strictly > 300s (i.e. >= 301s) completes a day
    const val MILESTONE_RECOVERY_INTERVAL_DAYS = 14
    const val MAX_DAYS_RECOVERABLE = 3

    fun formatDateKey(timeMs: Long, tz: TimeZone = TimeZone.getDefault()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = tz
        return sdf.format(Date(timeMs))
    }

    fun parseDateKey(dateKey: String, tz: TimeZone = TimeZone.getDefault()): Calendar? {
        if (!Regex("""^\d{4}-\d{2}-\d{2}$""").matches(dateKey)) return null
        return runCatching {
            val parts = dateKey.split("-")
            val year = parts[0].toInt()
            val month = parts[1].toInt() - 1
            val day = parts[2].toInt()
            Calendar.getInstance(tz).apply {
                isLenient = false
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, day)
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                // Force validation
                timeInMillis
            }
        }.getOrNull()
    }

    fun daysBetween(fromKey: String, toKey: String): Int? {
        val from = parseDateKey(fromKey) ?: return null
        val to = parseDateKey(toKey) ?: return null
        val diffMs = to.timeInMillis - from.timeInMillis
        return (diffMs / 86_400_000L).toInt()
    }

    fun enumerateDateKeysBetween(startExclusive: String, endExclusive: String): List<String> {
        val start = parseDateKey(startExclusive) ?: return emptyList()
        val end = parseDateKey(endExclusive) ?: return emptyList()
        val out = mutableListOf<String>()
        val cur = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
        var guard = 0
        while (cur.timeInMillis < end.timeInMillis && guard < 400) {
            out.add(formatDateKey(cur.timeInMillis))
            cur.add(Calendar.DAY_OF_MONTH, 1)
            guard++
        }
        return out
    }

    fun formatMmSs(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0L).coerceAtMost(REQUIRED_DAILY_SECONDS)
        val m = safe / 60L
        val s = safe % 60L
        return String.format(Locale.US, "%d:%02d", m, s)
    }

    /**
     * Ensures first entry initializes Day 1 and checks for missed days when the date rolls over.
     */
    fun ensureSyncedForDate(current: VibeFlameState, todayKey: String): VibeFlameState {
        if (parseDateKey(todayKey) == null) return current

        // First-ever entry -> Day 1 of streak!
        if (!current.initializedFirstDay) {
            val statuses = current.dayStatuses.toMutableMap().apply {
                put(todayKey, DayStatus.COMPLETED)
            }
            val startEvent = FlameEvolutionEvent(
                levelNumber = 1,
                levelName = VibeFlameLevel.CHISPA.displayName,
                dateKey = todayKey,
                streakDays = 1,
                type = "START"
            )
            return current.copy(
                initializedFirstDay = true,
                currentStreak = 1,
                bestStreak = maxOf(current.bestStreak, 1),
                highestLevelReached = maxOf(current.highestLevelReached, 1),
                lastSeenLevel = 1,
                lastActiveDate = todayKey,
                lastCompletedDate = todayKey,
                streakStartDate = todayKey,
                dayStatuses = statuses,
                recoveriesAvailable = MAX_RECOVERIES,
                evolutionHistory = listOf(startEvent) + current.evolutionHistory
            )
        }

        // Guard against clock going backwards
        val lastKnown = current.lastCompletedDate.ifBlank { current.lastActiveDate }
        val diff = if (lastKnown.isNotBlank()) daysBetween(lastKnown, todayKey) ?: 0 else 0
        if (diff < 0) return current

        val statuses = current.dayStatuses.toMutableMap()
        if (!statuses.containsKey(todayKey)) {
            statuses[todayKey] = DayStatus.PENDING
        }

        // Same day or consecutive next day -> streak still intact!
        if (diff <= 1) {
            return current.copy(
                lastActiveDate = todayKey,
                dayStatuses = statuses
            )
        }

        // Missed 1 or more full days between lastCompletedDate and todayKey
        val missed = enumerateDateKeysBetween(lastKnown, todayKey)
        for (mk in missed) {
            if (statuses[mk] != DayStatus.COMPLETED && statuses[mk] != DayStatus.RECOVERED) {
                statuses[mk] = DayStatus.MISSED
            }
        }
        val recoverable = missed.size <= MAX_DAYS_RECOVERABLE && current.currentStreak > 0
        val alreadyBroken = current.currentStreak == 0 && current.lostStreakSnapshot > 0

        return if (alreadyBroken) {
            current.copy(
                lastActiveDate = todayKey,
                dayStatuses = statuses
            )
        } else {
            current.copy(
                lastActiveDate = todayKey,
                dayStatuses = statuses,
                lostStreakSnapshot = if (recoverable) current.currentStreak else current.lostStreakSnapshot,
                pendingRecoveryDates = if (recoverable) missed else emptyList(),
                currentStreak = 0
            )
        }
    }

    /**
     * Records verified effective playback seconds (must be active play, excluding pauses, buffering & seeks).
     * Ongoing daily rule: strictly > 300 seconds (> 5 minutes) completes the day.
     */
    fun recordEffectiveSeconds(
        current: VibeFlameState,
        deltaSec: Long,
        todayKey: String
    ): VibeFlameState {
        if (deltaSec <= 0L || parseDateKey(todayKey) == null) return current
        val safeDelta = deltaSec.coerceIn(1L, 10L)
        val synced = ensureSyncedForDate(current, todayKey)

        val prevSec = synced.dailySeconds[todayKey] ?: 0L
        val nextSec = (prevSec + safeDelta).coerceAtMost(86_400L)
        val nextDaily = synced.dailySeconds.toMutableMap().apply { put(todayKey, nextSec) }

        val prevStatus = synced.dayStatuses[todayKey]
        val qualifiesToday = nextSec > REQUIRED_DAILY_SECONDS
        val alreadyDoneToday = prevStatus == DayStatus.COMPLETED || prevStatus == DayStatus.RECOVERED

        if (!qualifiesToday || alreadyDoneToday) {
            return synced.copy(dailySeconds = nextDaily)
        }

        // Day just crossed > 5 minutes of real effective playback!
        val statuses = synced.dayStatuses.toMutableMap().apply { put(todayKey, DayStatus.COMPLETED) }
        val lastDone = synced.lastCompletedDate
        val gap = if (lastDone.isNotBlank()) daysBetween(lastDone, todayKey) ?: 2 else 1

        val nextStreak = when {
            synced.currentStreak <= 0 -> 1
            gap == 1 -> synced.currentStreak + 1
            gap == 0 -> synced.currentStreak
            else -> 1
        }
        val prevLevel = VibeFlameLevel.forDays(synced.currentStreak.coerceAtLeast(1))
        val nextLevel = VibeFlameLevel.forDays(nextStreak)
        val nextBest = maxOf(synced.bestStreak, nextStreak)
        val nextHighest = maxOf(synced.highestLevelReached, nextLevel.number)

        val history = synced.evolutionHistory.toMutableList()
        if (nextLevel.number > prevLevel.number && nextLevel.number > synced.highestLevelReached) {
            history.add(
                0,
                FlameEvolutionEvent(
                    levelNumber = nextLevel.number,
                    levelName = nextLevel.displayName,
                    dateKey = todayKey,
                    streakDays = nextStreak,
                    type = "LEVEL_UP"
                )
            )
        }

        var nextRecoveries = synced.recoveriesAvailable
        var nextMilestone = synced.lastRewardedMilestoneDay
        if (nextStreak >= MILESTONE_RECOVERY_INTERVAL_DAYS &&
            nextStreak / MILESTONE_RECOVERY_INTERVAL_DAYS > nextMilestone / MILESTONE_RECOVERY_INTERVAL_DAYS
        ) {
            nextRecoveries = (nextRecoveries + 1).coerceAtMost(MAX_RECOVERIES)
            nextMilestone = nextStreak
        }

        return synced.copy(
            currentStreak = nextStreak,
            bestStreak = nextBest,
            highestLevelReached = nextHighest,
            lastActiveDate = todayKey,
            lastCompletedDate = todayKey,
            streakStartDate = if (nextStreak == 1) todayKey else synced.streakStartDate.ifBlank { todayKey },
            dailySeconds = nextDaily,
            dayStatuses = statuses,
            recoveriesAvailable = nextRecoveries,
            lastRewardedMilestoneDay = nextMilestone,
            lostStreakSnapshot = 0,
            pendingRecoveryDates = emptyList(),
            evolutionHistory = history.take(60)
        )
    }

    /**
     * Atomically applies 1 recovery to preserve a recently lost streak.
     * Prevents duplicate use and never exceeds max 5 recoveries.
     */
    fun recoverStreak(current: VibeFlameState, todayKey: String): VibeFlameState {
        if (!current.canRecoverStreak) return current
        if (current.recoveriesAvailable <= 0) return current
        val missedDates = current.pendingRecoveryDates.filter { it !in current.recoveredDates }
        if (missedDates.isEmpty()) return current

        val statuses = current.dayStatuses.toMutableMap()
        for (dk in missedDates) {
            statuses[dk] = DayStatus.RECOVERED
        }
        val restoredStreak = current.lostStreakSnapshot.coerceAtLeast(1)
        val restoredLevel = VibeFlameLevel.forDays(restoredStreak)
        val nextRecovered = (current.recoveredDates + missedDates).distinct().takeLast(60)
        val history = listOf(
            FlameEvolutionEvent(
                levelNumber = restoredLevel.number,
                levelName = restoredLevel.displayName,
                dateKey = todayKey,
                streakDays = restoredStreak,
                type = "RECOVERY"
            )
        ) + current.evolutionHistory

        return current.copy(
            currentStreak = restoredStreak,
            bestStreak = maxOf(current.bestStreak, restoredStreak),
            highestLevelReached = maxOf(current.highestLevelReached, restoredLevel.number),
            lastCompletedDate = missedDates.maxOrNull() ?: current.lastCompletedDate,
            dayStatuses = statuses,
            recoveriesAvailable = (current.recoveriesAvailable - 1).coerceAtLeast(0),
            recoveriesUsed = current.recoveriesUsed + 1,
            recoveredDates = nextRecovered,
            lostStreakSnapshot = 0,
            pendingRecoveryDates = emptyList(),
            evolutionHistory = history.take(60)
        )
    }

    fun acknowledgeEvolution(current: VibeFlameState): VibeFlameState {
        val levelNum = current.currentLevel.number
        if (levelNum <= current.lastSeenLevel) return current
        return current.copy(lastSeenLevel = levelNum)
    }
}

/**
 * Isolated local persistence manager for VIBE FLAME.
 * Keeps PersistedState and Firestore schemas untouched (zero regression).
 */
class VibeFlameManager(context: Context) {
    private val prefs = context.getSharedPreferences("vibeats_vibe_flame", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val _state = MutableStateFlow(loadAndSync())
    val state: StateFlow<VibeFlameState> = _state.asStateFlow()

    private fun loadAndSync(): VibeFlameState {
        val today = VibeFlameEngine.formatDateKey(System.currentTimeMillis())
        val raw = prefs.getString(KEY_STATE, null)
        val base = raw?.let {
            runCatching { json.decodeFromString<VibeFlameState>(it) }.getOrNull()
        } ?: VibeFlameState()
        val synced = VibeFlameEngine.ensureSyncedForDate(base, today)
        if (synced != base) {
            save(synced)
        }
        return synced
    }

    private fun save(next: VibeFlameState) {
        runCatching {
            prefs.edit().putString(KEY_STATE, json.encodeToString(next)).apply()
        }
    }

    fun refreshToday() {
        val today = VibeFlameEngine.formatDateKey(System.currentTimeMillis())
        val next = VibeFlameEngine.ensureSyncedForDate(_state.value, today)
        if (next != _state.value) {
            _state.value = next
            save(next)
        }
    }

    fun recordEffectiveSeconds(deltaSec: Long) {
        if (deltaSec <= 0L) return
        val today = VibeFlameEngine.formatDateKey(System.currentTimeMillis())
        val prev = _state.value
        val next = VibeFlameEngine.recordEffectiveSeconds(prev, deltaSec, today)
        if (next != prev) {
            _state.value = next
            save(next)
        }
    }

    fun recoverStreak(): Boolean {
        val today = VibeFlameEngine.formatDateKey(System.currentTimeMillis())
        val prev = _state.value
        if (!prev.canRecoverStreak) return false
        val next = VibeFlameEngine.recoverStreak(prev, today)
        if (next != prev) {
            _state.value = next
            save(next)
            return true
        }
        return false
    }

    fun acknowledgeEvolution() {
        val prev = _state.value
        val next = VibeFlameEngine.acknowledgeEvolution(prev)
        if (next != prev) {
            _state.value = next
            save(next)
        }
    }

    companion object {
        private const val KEY_STATE = "vibe_flame_state_v1"
    }
}
