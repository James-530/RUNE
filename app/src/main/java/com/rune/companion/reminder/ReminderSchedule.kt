package com.rune.companion.reminder

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

object ReminderSchedule {
    const val DEFAULT_HOUR = 8
    const val DEFAULT_MINUTE = 0

    fun normalizeHour(hour: Int): Int = hour.coerceIn(0, 23)

    fun normalizeMinute(minute: Int): Int = minute.coerceIn(0, 59)

    fun nextTrigger(now: ZonedDateTime, hour: Int, minute: Int): ZonedDateTime {
        val time = LocalTime.of(normalizeHour(hour), normalizeMinute(minute))
        val zone = now.zone
        val today = now.toLocalDate()
        val nextToday = triggerCandidates(today, time, zone)
            .filter { it.isAfter(now) }
            .minByOrNull { it.toInstant() }
        if (nextToday != null) return nextToday

        return triggerCandidates(today.plusDays(1), time, zone)
            .minByOrNull { it.toInstant() }
            ?: error("Unable to calculate next reminder trigger")
    }

    private fun triggerCandidates(
        date: LocalDate,
        time: LocalTime,
        zone: ZoneId,
    ): List<ZonedDateTime> {
        val local = LocalDateTime.of(date, time)
        val validOffsets = zone.rules.getValidOffsets(local)
        if (validOffsets.isEmpty()) {
            // During a spring-forward gap, java.time shifts the local time forward.
            return listOf(ZonedDateTime.of(local, zone))
        }
        return validOffsets.map { offset ->
            ZonedDateTime.ofStrict(local, offset, zone)
        }
    }
}
