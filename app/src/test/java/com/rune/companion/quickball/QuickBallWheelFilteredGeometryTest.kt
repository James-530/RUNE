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
    fun fiveOrFewerEnabled_haveOneSlotAndCannotRotate() {
        for (count in 1..5) {
            val enabled = QuickBallAction.wheelOrder.take(count)
            assertEquals(1, QuickBallSlotRules.pagesFromFlat(enabled).size)
            assertFalse(QuickBallWheelGeometry.canRotate(count))
            assertEquals(0f, QuickBallWheelGeometry.snapRotation(-54f, enabled), 0.001f)
            for (dockSide in QuickBallDockSide.entries) {
                val visible = QuickBallWheelGeometry.visibleActions(dockSide, 0f, enabled)
                assertEquals("count=$count", count, visible.size)
                assertEquals(enabled, visible.map { it.action })
            }
        }
    }

    @Test
    fun sixEnabled_hasTwoSlotsAndSwipeShowsSecondSlotWithoutPlaceholders() {
        val enabled = QuickBallAction.wheelOrder.take(6)
        val slots = QuickBallSlotRules.pagesFromFlat(enabled)
        assertEquals(2, slots.size)
        assertEquals(enabled.take(5), slots[0])
        assertEquals(enabled.drop(5), slots[1])
        assertTrue(QuickBallWheelGeometry.canRotate(enabled.size))

        val firstSlot = QuickBallWheelGeometry.visibleActions(side, 0f, enabled)
        assertEquals(enabled.take(5), firstSlot.map { it.action })

        val secondSlot = QuickBallWheelGeometry.visibleActions(side, -180f, enabled)
        assertEquals(listOf(QuickBallAction.VOLUME_UP), secondSlot.map { it.action })
        assertEquals(0f, secondSlot.single().relativeAngleDegrees, 0.001f)
    }

    @Test
    fun allCounts_haveExpectedSlotCountAndRotationAvailability() {
        for (count in 0..QuickBallAction.wheelOrder.size) {
            val enabled = QuickBallAction.wheelOrder.take(count)
            val slots = QuickBallSlotRules.pagesFromFlat(enabled)
            val expectedSlots = if (count == 0) 0 else (count + 4) / 5
            assertEquals("count=$count", expectedSlots, slots.size)
            assertEquals("count=$count", count > 5, QuickBallWheelGeometry.canRotate(count))
            assertTrue(slots.all { it.size in 1..QuickBallSlotRules.SLOT_CAPACITY })
            assertTrue(slots.all { it.size <= 5 })
        }
    }

    @Test
    fun tenEnabled_hasTwoSlotsOfFiveWithNoEmptyIcons() {
        val slots = QuickBallSlotRules.defaultSlots()
        assertEquals(2, slots.size)
        assertEquals(QuickBallAction.wheelOrder.take(5), slots[0])
        assertEquals(QuickBallAction.wheelOrder.drop(5), slots[1])
        for (dockSide in QuickBallDockSide.entries) {
            val first = QuickBallWheelGeometry.visibleActions(dockSide, 0f)
            val second = QuickBallWheelGeometry.visibleActions(dockSide, -180f)
            assertEquals(5, first.size)
            assertEquals(5, second.size)
            assertEquals(slots[0], first.map { it.action })
            assertEquals(slots[1], second.map { it.action })
            assertTrue(first.all { it.alpha == 1f })
            assertTrue(second.all { it.alpha == 1f })
            assertTrue((first.map { it.action } intersect second.map { it.action }.toSet()).isEmpty())
        }
    }

    @Test
    fun customSlotMembership_isRenderedPerSlot() {
        val slots = listOf(
            listOf(QuickBallAction.HOME, QuickBallAction.OPEN_RUNE, QuickBallAction.VOLUME_UP),
            listOf(
                QuickBallAction.SCREENSHOT,
                QuickBallAction.VOLUME_DOWN,
                QuickBallAction.HIDE_QUICK_BALL,
            ),
        )
        val first = QuickBallWheelGeometry.visibleActionsForSlots(side, 0f, slots)
        val second = QuickBallWheelGeometry.visibleActionsForSlots(side, -180f, slots)
        assertEquals(slots[0], first.map { it.action })
        assertEquals(slots[1], second.map { it.action })
        assertEquals(listOf(-36f, 0f, 36f), first.map { it.relativeAngleDegrees })
        assertEquals(listOf(-36f, 0f, 36f), second.map { it.relativeAngleDegrees })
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
    fun hiddenSlotAction_cannotReceiveAnIconTapUntilItsSlotIsShown() {
        val slots = QuickBallSlotRules.defaultSlots()
        val secondSlotRestPosition = QuickBallWheelGeometry.iconPositionForSlots(
            actionIndex = 5,
            rotationDegrees = -180f,
            side = side,
            centerX = centerX,
            centerY = centerY,
            radius = QuickBallWheelGeometry.WHEEL_RADIUS_DP,
            slots = slots,
        )
        val hiddenPosition = QuickBallWheelGeometry.iconPositionForSlots(
            actionIndex = 5,
            rotationDegrees = 0f,
            side = side,
            centerX = centerX,
            centerY = centerY,
            radius = QuickBallWheelGeometry.WHEEL_RADIUS_DP,
            slots = slots,
        )
        val hiddenHit = QuickBallWheelGeometry.hitTestForSlots(
            x = hiddenPosition.x,
            y = hiddenPosition.y,
            centerX = centerX,
            centerY = centerY,
            side = side,
            rotationDegrees = 0f,
            centerRadius = QuickBallWheelGeometry.CENTER_ZONE_DP,
            wheelRadius = QuickBallWheelGeometry.WHEEL_RADIUS_DP,
            iconRadius = QuickBallWheelGeometry.ICON_RADIUS_DP,
            slots = slots,
        )
        assertTrue(hiddenHit.actionIndex != 5)

        val visibleHit = QuickBallWheelGeometry.hitTestForSlots(
            x = secondSlotRestPosition.x,
            y = secondSlotRestPosition.y,
            centerX = centerX,
            centerY = centerY,
            side = side,
            rotationDegrees = -180f,
            centerRadius = QuickBallWheelGeometry.CENTER_ZONE_DP,
            wheelRadius = QuickBallWheelGeometry.WHEEL_RADIUS_DP,
            iconRadius = QuickBallWheelGeometry.ICON_RADIUS_DP,
            slots = slots,
        )
        assertEquals(QuickBallWheelTouchZone.ACTION_ICON, visibleHit.zone)
        assertEquals(5, visibleHit.actionIndex)
    }
}
