package com.rune.companion.behavior

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class RuneAwarenessEngineTest {
    private fun cue(
        localHour: Int = 12,
        calendarDaysAway: Int = 0,
        unclaimedQuestCount: Int = 0,
    ): RuneAwarenessCue? = RuneAwarenessEngine.resolveCue(
        localHour = localHour,
        calendarDaysAway = calendarDaysAway,
        unclaimedQuestCount = unclaimedQuestCount,
    )

    @Test
    fun longAbsence_cueIsSelectedIndependently() {
        assertEquals(
            RuneAwarenessCue(RuneAwarenessCueType.LONG_ABSENCE),
            cue(localHour = 12, calendarDaysAway = 2, unclaimedQuestCount = 0),
        )
        assertEquals(
            RuneAwarenessCue(RuneAwarenessCueType.LONG_ABSENCE),
            cue(localHour = 23, calendarDaysAway = 5, unclaimedQuestCount = 3),
        )
    }

    @Test
    fun lateNight_cueIsSelectedIndependently() {
        assertEquals(
            RuneAwarenessCue(RuneAwarenessCueType.LATE_NIGHT),
            cue(localHour = 23, calendarDaysAway = 0, unclaimedQuestCount = 0),
        )
        assertEquals(
            RuneAwarenessCue(RuneAwarenessCueType.LATE_NIGHT),
            cue(localHour = 3, calendarDaysAway = 1, unclaimedQuestCount = 2),
        )
    }

    @Test
    fun pendingQuests_cueIsSelectedIndependently() {
        assertEquals(
            RuneAwarenessCue(RuneAwarenessCueType.PENDING_QUESTS),
            cue(localHour = 12, calendarDaysAway = 0, unclaimedQuestCount = 1),
        )
        assertEquals(
            RuneAwarenessCueType.PENDING_QUESTS,
            cue(localHour = 12, calendarDaysAway = 1, unclaimedQuestCount = 3)?.type,
        )
    }

    @Test
    fun priority_prefersLongAbsenceThenLateNightThenPendingQuests() {
        assertEquals(
            RuneAwarenessCueType.LONG_ABSENCE,
            cue(localHour = 23, calendarDaysAway = 2, unclaimedQuestCount = 3)?.type,
        )
        assertEquals(
            RuneAwarenessCueType.LATE_NIGHT,
            cue(localHour = 22, calendarDaysAway = 0, unclaimedQuestCount = 3)?.type,
        )
    }

    @Test
    fun absenceThreshold_exactBoundaries() {
        assertNull(cue(calendarDaysAway = -1))
        assertNull(cue(calendarDaysAway = 0))
        assertNull(cue(calendarDaysAway = 1))
        assertEquals(
            RuneAwarenessCueType.LONG_ABSENCE,
            cue(calendarDaysAway = 2)?.type,
        )
        assertEquals(
            RuneAwarenessCueType.LONG_ABSENCE,
            cue(calendarDaysAway = 3)?.type,
        )
    }

    @Test
    fun lateNightHours_exactBoundaries() {
        assertFalse(RuneAwarenessEngine.isLateNight(5))
        assertFalse(RuneAwarenessEngine.isLateNight(21))
        assertNull(cue(localHour = 21))
        assertEquals(RuneAwarenessCueType.LATE_NIGHT, cue(localHour = 22)?.type)
        assertEquals(RuneAwarenessCueType.LATE_NIGHT, cue(localHour = 23)?.type)
        assertEquals(RuneAwarenessCueType.LATE_NIGHT, cue(localHour = 0)?.type)
        assertEquals(RuneAwarenessCueType.LATE_NIGHT, cue(localHour = 4)?.type)
        assertNull(cue(localHour = 5))
    }

    @Test
    fun daytimeWithNoPendingQuests_isSilent() {
        assertNull(cue(localHour = 5))
        assertNull(cue(localHour = 12))
        assertNull(cue(localHour = 21))
        assertNull(cue(localHour = 12, unclaimedQuestCount = 0))
    }

    @Test
    fun invalidInputs_neverFabricateAHigherPriorityCue() {
        assertNull(cue(localHour = -1))
        assertNull(cue(localHour = 24))
        assertNull(cue(localHour = 99))
        assertNull(cue(calendarDaysAway = -5))
        assertNull(cue(unclaimedQuestCount = -3))
        assertEquals(
            RuneAwarenessCueType.PENDING_QUESTS,
            cue(localHour = 99, unclaimedQuestCount = 1)?.type,
        )
        assertEquals(
            RuneAwarenessCueType.PENDING_QUESTS,
            cue(localHour = 99, calendarDaysAway = -1, unclaimedQuestCount = 1)?.type,
        )
    }

    @Test
    fun identicalInputs_produceIdenticalResults() {
        val first = cue(localHour = 23, calendarDaysAway = 3, unclaimedQuestCount = 2)
        val second = cue(localHour = 23, calendarDaysAway = 3, unclaimedQuestCount = 2)
        assertEquals(first, second)
    }
}
