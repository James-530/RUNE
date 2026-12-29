package com.rune.companion.behavior

enum class RuneAwarenessCueType {
    LONG_ABSENCE,
    LATE_NIGHT,
    PENDING_QUESTS,
}

data class RuneAwarenessCue(
    val type: RuneAwarenessCueType,
)

/**
 * Pure awareness rules. Callers supply local time and already-loaded counts;
 * the engine has no clock, preferences, or UI dependency. Cue priority is
 * long absence, then late night, then pending quests, then silence.
 */
object RuneAwarenessEngine {
    const val LONG_ABSENCE_MIN_DAYS = 2
    const val LATE_NIGHT_START_HOUR = 22
    const val LATE_NIGHT_END_HOUR = 4

    fun resolveCue(
        localHour: Int,
        calendarDaysAway: Int,
        unclaimedQuestCount: Int,
    ): RuneAwarenessCue? = when {
        calendarDaysAway >= LONG_ABSENCE_MIN_DAYS -> {
            RuneAwarenessCue(RuneAwarenessCueType.LONG_ABSENCE)
        }

        isLateNight(localHour) -> RuneAwarenessCue(RuneAwarenessCueType.LATE_NIGHT)

        unclaimedQuestCount > 0 -> RuneAwarenessCue(RuneAwarenessCueType.PENDING_QUESTS)

        else -> null
    }

    fun isLateNight(localHour: Int): Boolean =
        localHour in LATE_NIGHT_START_HOUR..23 || localHour in 0..LATE_NIGHT_END_HOUR
}
