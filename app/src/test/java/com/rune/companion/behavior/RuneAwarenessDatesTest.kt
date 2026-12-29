package com.rune.companion.behavior

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class RuneAwarenessDatesTest {
    private val today = LocalDate.of(2026, 12, 29)

    @Test
    fun missingOrInvalidPreviousDate_returnsZero() {
        assertEquals(0, RuneAwarenessDates.calendarDaysAway(null, today))
        assertEquals(0, RuneAwarenessDates.calendarDaysAway("", today))
        assertEquals(0, RuneAwarenessDates.calendarDaysAway("   ", today))
        assertEquals(0, RuneAwarenessDates.calendarDaysAway("not-a-date", today))
        assertEquals(0, RuneAwarenessDates.calendarDaysAway("2026-13-45", today))
    }

    @Test
    fun validPreviousDate_usesLocalCalendarDays() {
        assertEquals(0, RuneAwarenessDates.calendarDaysAway("2026-12-29", today))
        assertEquals(1, RuneAwarenessDates.calendarDaysAway("2026-12-28", today))
        assertEquals(2, RuneAwarenessDates.calendarDaysAway("2026-12-27", today))
        assertEquals(8, RuneAwarenessDates.calendarDaysAway("2026-12-21", today))
    }

    @Test
    fun futureOrYearBoundaryDates_areHandledSafely() {
        assertEquals(0, RuneAwarenessDates.calendarDaysAway("2026-12-30", today))
        assertEquals(6, RuneAwarenessDates.calendarDaysAway("2026-12-26", LocalDate.of(2027, 1, 1)))
        assertEquals(2, RuneAwarenessDates.calendarDaysAway("2024-02-28", LocalDate.of(2024, 3, 1)))
    }
}
