package com.rune.companion.quickball

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickBallActionTest {
    @Test
    fun wheelOrder_containsAllTenActionsInApprovedOrder() {
        assertEquals(
            listOf(
                QuickBallAction.HOME,
                QuickBallAction.BACK,
                QuickBallAction.RECENTS,
                QuickBallAction.POWER_MENU,
                QuickBallAction.LOCK_SCREEN,
                QuickBallAction.VOLUME_UP,
                QuickBallAction.VOLUME_DOWN,
                QuickBallAction.SCREENSHOT,
                QuickBallAction.OPEN_RUNE,
                QuickBallAction.HIDE_QUICK_BALL,
            ),
            QuickBallAction.wheelOrder,
        )
    }

    @Test
    fun accessibilityDependentActionsAreUnavailableWithoutService() {
        val dependent = setOf(
            QuickBallAction.HOME,
            QuickBallAction.BACK,
            QuickBallAction.RECENTS,
            QuickBallAction.POWER_MENU,
            QuickBallAction.LOCK_SCREEN,
            QuickBallAction.SCREENSHOT,
        )
        for (action in QuickBallAction.wheelOrder) {
            assertEquals(action in dependent, action.requiresAccessibility)
            assertEquals(
                action !in dependent,
                QuickBallActionRules.isAvailable(
                    action,
                    accessibilityConnected = false,
                    sdkInt = 37,
                ),
            )
        }
    }

    @Test
    fun nonAccessibilityActionsRemainAvailableAtMinimumSdk() {
        for (action in listOf(
            QuickBallAction.VOLUME_UP,
            QuickBallAction.VOLUME_DOWN,
            QuickBallAction.OPEN_RUNE,
            QuickBallAction.HIDE_QUICK_BALL,
        )) {
            assertTrue(QuickBallActionRules.isAvailable(action, false, 26))
        }
    }

    @Test
    fun androidVersionGatesLockScreenAndScreenshot() {
        assertFalse(QuickBallActionRules.isAvailable(QuickBallAction.LOCK_SCREEN, true, 27))
        assertTrue(QuickBallActionRules.isAvailable(QuickBallAction.LOCK_SCREEN, true, 28))
        assertFalse(QuickBallActionRules.isAvailable(QuickBallAction.SCREENSHOT, true, 29))
        assertTrue(QuickBallActionRules.isAvailable(QuickBallAction.SCREENSHOT, true, 30))
        assertTrue(QuickBallActionRules.isAvailable(QuickBallAction.HOME, true, 26))
        assertTrue(QuickBallActionRules.isAvailable(QuickBallAction.POWER_MENU, true, 26))
    }

    @Test
    fun keepsMenuOpen_isTrueOnlyForVolumeActions() {
        assertTrue(QuickBallActionRules.keepsMenuOpen(QuickBallAction.VOLUME_UP))
        assertTrue(QuickBallActionRules.keepsMenuOpen(QuickBallAction.VOLUME_DOWN))
        for (action in QuickBallAction.wheelOrder) {
            if (action == QuickBallAction.VOLUME_UP || action == QuickBallAction.VOLUME_DOWN) {
                continue
            }
            assertFalse(action.name, QuickBallActionRules.keepsMenuOpen(action))
        }
    }

    @Test
    fun unavailableReason_prioritizesMissingAccessibility() {
        assertEquals(
            QuickBallActionUnavailableReason.ACCESSIBILITY,
            QuickBallActionRules.unavailableReason(QuickBallAction.HOME, false, 37),
        )
        assertEquals(
            QuickBallActionUnavailableReason.ANDROID_VERSION,
            QuickBallActionRules.unavailableReason(QuickBallAction.SCREENSHOT, true, 29),
        )
        assertNull(
            QuickBallActionRules.unavailableReason(QuickBallAction.VOLUME_UP, false, 26),
        )
        assertNull(
            QuickBallActionRules.unavailableReason(QuickBallAction.HOME, true, 37),
        )
    }
}
