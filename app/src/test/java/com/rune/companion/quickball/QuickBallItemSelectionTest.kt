package com.rune.companion.quickball

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickBallItemSelectionTest {
    @Test
    fun missingPreference_defaultsEveryActionToEnabled() {
        assertEquals(
            QuickBallAction.wheelOrder.toSet(),
            QuickBallItemSelection.sanitize(null),
        )
        assertEquals(10, QuickBallItemSelection.allEnabled.size)
    }

    @Test
    fun encodeAndSanitize_roundTripCustomizedSelections() {
        val selected = setOf(
            QuickBallAction.HOME,
            QuickBallAction.VOLUME_UP,
            QuickBallAction.OPEN_RUNE,
        )
        assertEquals(selected, QuickBallItemSelection.sanitize(QuickBallItemSelection.encode(selected)))
        assertEquals(
            listOf(QuickBallAction.HOME, QuickBallAction.VOLUME_UP, QuickBallAction.OPEN_RUNE),
            QuickBallItemSelection.orderedWheelActions(selected),
        )
    }

    @Test
    fun sanitize_ignoresUnknownNamesAndKeepsWheelOrder() {
        val sanitized = QuickBallItemSelection.sanitize(
            setOf("VOLUME_DOWN", "UNKNOWN_ACTION", "HOME", ""),
        )
        assertEquals(
            setOf(QuickBallAction.HOME, QuickBallAction.VOLUME_DOWN),
            sanitized,
        )
        assertEquals(
            listOf(QuickBallAction.HOME, QuickBallAction.VOLUME_DOWN),
            QuickBallItemSelection.orderedWheelActions(sanitized),
        )
    }

    @Test
    fun emptySelection_isPreservedAndNotTreatedAsMissing() {
        assertTrue(QuickBallItemSelection.sanitize(emptySet()).isEmpty())
        assertTrue(QuickBallItemSelection.orderedWheelActions(emptySet()).isEmpty())
    }

    @Test
    fun individualActions_canBeDisabledAndReEnabledWithoutAffectingOthers() {
        val initial = QuickBallItemSelection.allEnabled
        val disabled = initial - QuickBallAction.HIDE_QUICK_BALL
        assertFalse(QuickBallAction.HIDE_QUICK_BALL in disabled)
        assertEquals(9, disabled.size)
        assertTrue(QuickBallAction.HOME in disabled)

        val reEnabled = disabled + QuickBallAction.HIDE_QUICK_BALL
        assertEquals(initial, reEnabled)
    }
}
