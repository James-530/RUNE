package com.rune.companion.quickball

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickBallWheelFilteredGeometryTest {
    private val side = QuickBallDockSide.RIGHT
    private val centerX = QuickBallWheelGeometry.centerXForWindow(
        QuickBallWheelGeometry.BASE_WIDTH_DP,
        side,
        1f,
    )
    private val centerY = QuickBallWheelGeometry.BASE_HEIGHT_DP / 2f

    @Test
    fun allTenEnabled_keepsApproved36DegreeGeometry() {
        assertEquals(36f, QuickBallWheelGeometry.slotStepDegrees(10), 0.001f)
        assertEquals(
            QuickBallWheelGeometry.visibleActions(side, 0f),
            QuickBallWheelGeometry.visibleActions(side, 0f, QuickBallAction.wheelOrder),
        )
    }

    @Test
    fun fiveOrFewerEnabled_showAllEnabledAndCannotRotate() {
        for (count in 1..5) {
            val enabled = QuickBallAction.wheelOrder.take(count)
            assertFalse(QuickBallWheelGeometry.canRotate(count))
            assertEquals(0f, QuickBallWheelGeometry.snapRotation(-54f, enabled), 0.001f)
            for (dockSide in QuickBallDockSide.entries) {
                val visible = QuickBallWheelGeometry.visibleActions(dockSide, 0f, enabled)
                assertEquals("count=$count", count, visible.size)
                assertEquals(enabled.toSet(), visible.map { it.action }.toSet())
            }
        }
    }

    @Test
    fun sixEnabled_swipeRevealsHiddenActionWithoutEmptySlots() {
        val enabled = listOf(
            QuickBallAction.HOME,
            QuickBallAction.BACK,
            QuickBallAction.RECENTS,
            QuickBallAction.VOLUME_DOWN,
            QuickBallAction.OPEN_RUNE,
            QuickBallAction.VOLUME_UP,
        )
        assertTrue(QuickBallWheelGeometry.canRotate(enabled.size))
        val atRest = QuickBallWheelGeometry.visibleActions(side, 0f, enabled)
        assertEquals(5, atRest.size)
        val hiddenAtRest = enabled.toSet() - atRest.map { it.action }.toSet()
        assertEquals(setOf(QuickBallAction.VOLUME_DOWN), hiddenAtRest)

        val afterSwipe = QuickBallWheelGeometry.visibleActions(side, -36f, enabled)
        assertEquals(5, afterSwipe.size)
        assertTrue(hiddenAtRest.all { it in afterSwipe.map { visible -> visible.action } })
        assertTrue(afterSwipe.all { it.action in enabled })
        assertEquals(4, afterSwipe.map { it.action }.toSet().intersect(atRest.map { it.action }.toSet()).size)
    }

    @Test
    fun fiveOrMoreEnabled_alwaysShowFiveDistinctEnabledActionsAcrossRotation() {
        for (count in 5..10) {
            val enabled = QuickBallAction.wheelOrder.take(count)
            for (dockSide in QuickBallDockSide.entries) {
                for (step in -count..count) {
                    val visible = QuickBallWheelGeometry.visibleActions(
                        dockSide,
                        step * QuickBallWheelGeometry.SLOT_STEP_DEG,
                        enabled,
                    )
                    assertEquals("count=$count step=$step", 5, visible.size)
                    assertEquals(5, visible.map { it.action }.toSet().size)
                    assertTrue(visible.all { it.action in enabled })
                }
            }
        }
    }

    @Test
    fun emptySelection_exposesNoActionsOrIconHits() {
        val enabled = emptyList<QuickBallAction>()
        assertTrue(QuickBallWheelGeometry.visibleActions(side, 0f, enabled).isEmpty())
        assertEquals(-1, QuickBallWheelGeometry.focusedActionIndex(side, 0f, enabled))
        val hit = QuickBallWheelGeometry.hitTest(
            x = centerX - QuickBallWheelGeometry.WHEEL_RADIUS_DP,
            y = centerY,
            centerX = centerX,
            centerY = centerY,
            side = side,
            rotationDegrees = 0f,
            centerRadius = QuickBallWheelGeometry.CENTER_ZONE_DP,
            wheelRadius = QuickBallWheelGeometry.WHEEL_RADIUS_DP,
            iconRadius = QuickBallWheelGeometry.ICON_RADIUS_DP,
            enabledActions = enabled,
        )
        assertEquals(QuickBallWheelTouchZone.WHEEL, hit.zone)
    }

    @Test
    fun disabledActionPosition_cannotReceiveAnIconTap() {
        val enabled = listOf(QuickBallAction.HOME, QuickBallAction.OPEN_RUNE)
        val emptySlotPosition = QuickBallWheelGeometry.iconPosition(
            actionIndex = 2,
            rotationDegrees = 0f,
            side = side,
            centerX = centerX,
            centerY = centerY,
            radius = QuickBallWheelGeometry.WHEEL_RADIUS_DP,
            enabledActions = QuickBallAction.wheelOrder,
        )
        val hit = QuickBallWheelGeometry.hitTest(
            x = emptySlotPosition.x,
            y = emptySlotPosition.y,
            centerX = centerX,
            centerY = centerY,
            side = side,
            rotationDegrees = 0f,
            centerRadius = QuickBallWheelGeometry.CENTER_ZONE_DP,
            wheelRadius = QuickBallWheelGeometry.WHEEL_RADIUS_DP,
            iconRadius = QuickBallWheelGeometry.ICON_RADIUS_DP,
            enabledActions = enabled,
        )
        assertEquals(QuickBallWheelTouchZone.WHEEL, hit.zone)
    }
}
