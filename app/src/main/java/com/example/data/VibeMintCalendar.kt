package com.example.data

import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Controls the annual VibeMint (formerly Replay) availability window:
 * Active from December 1st (00:00) through January 1st (23:59).
 * Displays a live countdown in days, switching to hours when less than 24 hours remain.
 */
object VibeMintCalendar {
    data class CountdownState(
        val year: Int,
        val isOpen: Boolean,
        val daysRemaining: Long,
        val hoursRemaining: Long,
        val minutesRemaining: Long,
        val primaryLabel: String,   // e.g. "12 días" or "8 horas"
        val subtitle: String        // Contextual Spanish caption
    )

    fun currentState(nowMs: Long = System.currentTimeMillis()): CountdownState {
        val now = Calendar.getInstance().apply { timeInMillis = nowMs }
        val month = now.get(Calendar.MONTH)
        val day = now.get(Calendar.DAY_OF_MONTH)
        val currentYear = now.get(Calendar.YEAR)

        val isOpen = (month == Calendar.DECEMBER) || (month == Calendar.JANUARY && day == 1)

        return if (isOpen) {
            val endCal = Calendar.getInstance().apply {
                timeInMillis = nowMs
                if (month == Calendar.DECEMBER) {
                    set(Calendar.YEAR, currentYear + 1)
                }
                set(Calendar.MONTH, Calendar.JANUARY)
                set(Calendar.DAY_OF_MONTH, 2)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val diffMs = (endCal.timeInMillis - nowMs).coerceAtLeast(0L)
            val days = TimeUnit.MILLISECONDS.toDays(diffMs)
            val hours = TimeUnit.MILLISECONDS.toHours(diffMs)
            val mins = TimeUnit.MILLISECONDS.toMinutes(diffMs) % 60
            val vibeYear = if (month == Calendar.JANUARY) currentYear - 1 else currentYear

            val primary = when {
                days >= 1L -> if (days == 1L) "1 día" else "$days días"
                hours >= 1L -> if (hours == 1L) "1 hora" else "$hours horas"
                else -> "${mins.coerceAtLeast(1)} min"
            }
            val subtitle = when {
                days >= 1L -> "Disponible hasta el 1 de enero · Quedan $primary"
                else -> "Últimas horas de VibeMint $vibeYear"
            }
            CountdownState(
                year = vibeYear,
                isOpen = true,
                daysRemaining = days,
                hoursRemaining = hours,
                minutesRemaining = mins,
                primaryLabel = primary,
                subtitle = subtitle
            )
        } else {
            val nextOpen = Calendar.getInstance().apply {
                set(Calendar.YEAR, currentYear)
                set(Calendar.MONTH, Calendar.DECEMBER)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val diffMs = (nextOpen.timeInMillis - nowMs).coerceAtLeast(0L)
            val days = TimeUnit.MILLISECONDS.toDays(diffMs)
            val hours = TimeUnit.MILLISECONDS.toHours(diffMs)
            val mins = TimeUnit.MILLISECONDS.toMinutes(diffMs) % 60
            val primary = when {
                days >= 1L -> if (days == 1L) "1 día" else "$days días"
                hours >= 1L -> if (hours == 1L) "1 hora" else "$hours horas"
                else -> "${mins.coerceAtLeast(1)} min"
            }
            CountdownState(
                year = currentYear,
                isOpen = false,
                daysRemaining = days,
                hoursRemaining = hours,
                minutesRemaining = mins,
                primaryLabel = primary,
                subtitle = "VibeMint $currentYear vuelve el 1 de diciembre"
            )
        }
    }
}
