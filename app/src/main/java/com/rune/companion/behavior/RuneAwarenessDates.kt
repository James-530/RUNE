package com.rune.companion.behavior

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Pure calendar-day helper for Companion Awareness; no clock or storage access. */
object RuneAwarenessDates {
    fun calendarDaysAway(previousVisitDate: String?, today: LocalDate): Int {
        val previous = previousVisitDate
            ?.takeIf { it.isNotBlank() }
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: return 0
        return ChronoUnit.DAYS.between(previous, today)
            .coerceIn(0L, Int.MAX_VALUE.toLong())
            .toInt()
    }
}
