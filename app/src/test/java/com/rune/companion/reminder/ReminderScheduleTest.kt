package com.rune.companion.reminder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime

class ReminderScheduleTest {
    private val utc: ZoneId = ZoneId.of("UTC")

    private fun at(
        year: Int = 2026,
        month: Int = 12,
        day: Int = 24,
        hour: Int,
        minute: Int,
        second: Int = 0,
        nano: Int = 0,
        zone: ZoneId = utc,
    ): ZonedDateTime = ZonedDateTime.of(year, month, day, hour, minute, second, nano, zone)

    @Test
    fun defaultSettings_areDisabledAtEightAm() {
        val settings = ReminderSettings()

        assertFalse(settings.enabled)
        assertEquals(8, settings.hour)
        assertEquals(0, settings.minute)
        assertEquals(8, ReminderSchedule.DEFAULT_HOUR)
        assertEquals(0, ReminderSchedule.DEFAULT_MINUTE)
    }

    @Test
    fun futureTimeToday_schedulesLaterToday() {
        val now = at(hour = 7, minute = 15)

        val trigger = ReminderSchedule.nextTrigger(now, hour = 8, minute = 0)

        assertEquals(at(hour = 8, minute = 0).toInstant(), trigger.toInstant())
    }

    @Test
    fun timeJustAhead_schedulesToday() {
        val now = at(hour = 7, minute = 59, second = 59)

        val trigger = ReminderSchedule.nextTrigger(now, hour = 8, minute = 0)

        assertEquals(at(hour = 8, minute = 0).toInstant(), trigger.toInstant())
    }

    @Test
    fun pastTime_schedulesTomorrow() {
        val now = at(hour = 8, minute = 0, second = 30)

        val trigger = ReminderSchedule.nextTrigger(now, hour = 8, minute = 0)

        assertEquals(at(day = 25, hour = 8, minute = 0).toInstant(), trigger.toInstant())
    }

    @Test
    fun exactTimeBoundary_schedulesTomorrow() {
        val now = at(hour = 8, minute = 0)

        val trigger = ReminderSchedule.nextTrigger(now, hour = 8, minute = 0)

        assertEquals(at(day = 25, hour = 8, minute = 0).toInstant(), trigger.toInstant())
    }

    @Test
    fun exactMidnightBoundary_schedulesTomorrow() {
        val now = at(hour = 0, minute = 0)

        val trigger = ReminderSchedule.nextTrigger(now, hour = 0, minute = 0)

        assertEquals(at(day = 25, hour = 0, minute = 0).toInstant(), trigger.toInstant())
    }

    @Test
    fun midnightTarget_fromLateEveningRollsToNextDay() {
        val now = at(hour = 23, minute = 59, second = 30)

        val trigger = ReminderSchedule.nextTrigger(now, hour = 0, minute = 0)

        assertEquals(at(day = 25, hour = 0, minute = 0).toInstant(), trigger.toInstant())
    }

    @Test
    fun lateEveningTarget_fromMidnightStaysToday() {
        val now = at(hour = 0, minute = 0)

        val trigger = ReminderSchedule.nextTrigger(now, hour = 23, minute = 59)

        assertEquals(at(hour = 23, minute = 59).toInstant(), trigger.toInstant())
    }

    @Test
    fun invalidValues_areNormalizedSafely() {
        assertEquals(0, ReminderSchedule.normalizeHour(-5))
        assertEquals(23, ReminderSchedule.normalizeHour(24))
        assertEquals(0, ReminderSchedule.normalizeMinute(-1))
        assertEquals(59, ReminderSchedule.normalizeMinute(60))

        val now = at(hour = 10, minute = 0)
        val trigger = ReminderSchedule.nextTrigger(now, hour = 99, minute = -3)

        assertEquals(at(hour = 23, minute = 0).toInstant(), trigger.toInstant())
    }

    @Test
    fun usesSuppliedTimezoneInsteadOfDeviceTimezone() {
        val utcNow = at(hour = 0, minute = 0)
        val tokyo = ZoneId.of("Asia/Tokyo")
        val tokyoNow = utcNow.withZoneSameInstant(tokyo)

        val utcTrigger = ReminderSchedule.nextTrigger(utcNow, hour = 8, minute = 0)
        val tokyoTrigger = ReminderSchedule.nextTrigger(tokyoNow, hour = 8, minute = 0)

        assertEquals(utc, utcTrigger.zone)
        assertEquals("2026-12-24T08:00:00Z", utcTrigger.toInstant().toString())
        assertEquals(tokyo, tokyoTrigger.zone)
        assertEquals(LocalDate.of(2026, 12, 25), tokyoTrigger.toLocalDate())
        assertEquals(LocalTime.of(8, 0), tokyoTrigger.toLocalTime())
        assertEquals("2026-12-24T23:00:00Z", tokyoTrigger.toInstant().toString())
    }

    @Test
    fun springForwardGap_resolvesForward() {
        val newYork = ZoneId.of("America/New_York")
        val now = ZonedDateTime.of(2026, 3, 8, 1, 0, 0, 0, newYork)

        val trigger = ReminderSchedule.nextTrigger(now, hour = 2, minute = 30)

        assertEquals(LocalDate.of(2026, 3, 8), trigger.toLocalDate())
        assertEquals(LocalTime.of(3, 30), trigger.toLocalTime())
        assertEquals(ZoneOffset.ofHours(-4), trigger.offset)
        assertTrue(trigger.isAfter(now))
    }

    @Test
    fun fallBackOverlap_beforeOverlapUsesFirstOccurrence() {
        val newYork = ZoneId.of("America/New_York")
        val now = ZonedDateTime.ofStrict(
            LocalDateTime.of(2026, 11, 1, 0, 30),
            ZoneOffset.ofHours(-4),
            newYork,
        )

        val trigger = ReminderSchedule.nextTrigger(now, hour = 1, minute = 30)

        assertEquals(LocalDate.of(2026, 11, 1), trigger.toLocalDate())
        assertEquals(LocalTime.of(1, 30), trigger.toLocalTime())
        assertEquals(ZoneOffset.ofHours(-4), trigger.offset)
        assertTrue(trigger.isAfter(now))
    }

    @Test
    fun fallBackOverlap_afterFirstOccurrenceUsesSecondOccurrence() {
        val newYork = ZoneId.of("America/New_York")
        val now = ZonedDateTime.ofStrict(
            LocalDateTime.of(2026, 11, 1, 1, 10),
            ZoneOffset.ofHours(-5),
            newYork,
        )

        val trigger = ReminderSchedule.nextTrigger(now, hour = 1, minute = 30)

        assertEquals(LocalDate.of(2026, 11, 1), trigger.toLocalDate())
        assertEquals(LocalTime.of(1, 30), trigger.toLocalTime())
        assertEquals(ZoneOffset.ofHours(-5), trigger.offset)
        assertTrue(trigger.isAfter(now))
    }
}
