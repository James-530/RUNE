package com.rune.companion.quickball

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickBallWheelAccessibilityTest {
    private val side = QuickBallDockSide.RIGHT
    private val width = QuickBallWheelGeometry.BASE_WIDTH_DP
    private val height = QuickBallWheelGeometry.BASE_HEIGHT_DP
    private val centerY = height / 2f
    private val radius = QuickBallWheelGeometry.WHEEL_RADIUS_DP
    private val iconRadius = QuickBallWheelGeometry.ICON_RADIUS_DP
    private val centerRadius = QuickBallWheelGeometry.CENTER_ZONE_DP

    @Test
    fun virtualIds_roundTripEveryWheelActionAndRejectInvalidIds() {
        val seen = mutableSetOf<Int>()
        for (index in 0 until QuickBallWheelGeometry.ACTION_COUNT) {
            val virtualId = QuickBallWheelAccessibility.virtualIdForActionIndex(index)
            assertEquals(
                index,
                QuickBallWheelAccessibility.actionIndexForVirtualId(virtualId!!),
            )
            assertTrue(seen.add(virtualId))
        }
        assertNull(QuickBallWheelAccessibility.virtualIdForActionIndex(-1))
        assertNull(
            QuickBallWheelAccessibility.virtualIdForActionIndex(
                QuickBallWheelGeometry.ACTION_COUNT,
            ),
        )
        assertNull(QuickBallWheelAccessibility.actionIndexForVirtualId(-1))
        assertNull(
            QuickBallWheelAccessibility.actionIndexForVirtualId(
                QuickBallWheelAccessibility.VIRTUAL_ID_BASE - 1,
            ),
        )
        assertNull(
            QuickBallWheelAccessibility.actionIndexForVirtualId(
                QuickBallWheelAccessibility.VIRTUAL_ID_BASE +
                    QuickBallWheelGeometry.ACTION_COUNT,
            ),
        )
    }

    @Test
    fun visibleActionIndices_matchVisibleGeometryRegardlessOfAvailability() {
        for (side in QuickBallDockSide.entries) {
            for (rotation in listOf(0f, 12f, -36f, 90f)) {
                val expected = QuickBallWheelGeometry
                    .visibleActions(side, rotation)
                    .map { it.index }
                assertEquals(
                    expected,
                    QuickBallWheelAccessibility.visibleActionIndices(side, rotation),
                )
            }
        }
    }

    @Test
    fun actionBounds_matchVisibleIconPositionsAndHideFadedActions() {
        val side = QuickBallDockSide.RIGHT
        val centerX = QuickBallWheelGeometry.centerXForWindow(width, side, 1f)
        val rotation = 0f
        val visible = QuickBallWheelAccessibility.visibleActionIndices(side, rotation)

        for (index in visible) {
            val position = QuickBallWheelGeometry.iconPosition(
                actionIndex = index,
                rotationDegrees = rotation,
                side = side,
                centerX = centerX,
                centerY = centerY,
                radius = radius,
            )
            val bounds = QuickBallWheelAccessibility.actionBounds(
                actionIndex = index,
                side = side,
                rotationDegrees = rotation,
                centerX = centerX,
                centerY = centerY,
                radius = radius,
                iconRadius = iconRadius,
            )!!
            assertEquals(position.x - iconRadius, bounds.left, 0.001f)
            assertEquals(position.y - iconRadius, bounds.top, 0.001f)
            assertEquals(position.x + iconRadius, bounds.right, 0.001f)
            assertEquals(position.y + iconRadius, bounds.bottom, 0.001f)
        }

        val hiddenIndex = (0 until QuickBallWheelGeometry.ACTION_COUNT)
            .first { it !in visible }
        assertNull(
            QuickBallWheelAccessibility.actionBounds(
                actionIndex = hiddenIndex,
                side = side,
                rotationDegrees = rotation,
                centerX = centerX,
                centerY = centerY,
                radius = radius,
                iconRadius = iconRadius,
            ),
        )
    }

    @Test
    fun actionAtPoint_mapsIconHitsAndRejectsNonActionZones() {
        val side = QuickBallDockSide.RIGHT
        val centerX = QuickBallWheelGeometry.centerXForWindow(width, side, 1f)
        val rotation = 0f
        val home = QuickBallWheelGeometry.iconPosition(
            actionIndex = 0,
            rotationDegrees = rotation,
            side = side,
            centerX = centerX,
            centerY = centerY,
            radius = radius,
        )
        assertEquals(
            0,
            QuickBallWheelAccessibility.actionAtPoint(
                x = home.x,
                y = home.y,
                centerX = centerX,
                centerY = centerY,
                side = side,
                rotationDegrees = rotation,
                centerRadius = centerRadius,
                wheelRadius = radius,
                iconRadius = iconRadius,
            ),
        )
        assertNull(
            QuickBallWheelAccessibility.actionAtPoint(
                x = centerX,
                y = centerY,
                centerX = centerX,
                centerY = centerY,
                side = side,
                rotationDegrees = rotation,
                centerRadius = centerRadius,
                wheelRadius = radius,
                iconRadius = iconRadius,
            ),
        )
        assertNull(
            QuickBallWheelAccessibility.actionAtPoint(
                x = centerX,
                y = centerY - radius,
                centerX = centerX,
                centerY = centerY,
                side = side,
                rotationDegrees = rotation,
                centerRadius = centerRadius,
                wheelRadius = radius,
                iconRadius = iconRadius,
            ),
        )
    }

    @Test
    fun filteredEnabledActions_onlyExposeEnabledVirtualIndicesAndBounds() {
        val enabled = listOf(QuickBallAction.HOME, QuickBallAction.VOLUME_UP)
        val visible = QuickBallWheelAccessibility.visibleActionIndices(side, 0f, enabled)
        assertTrue(visible.isNotEmpty())
        assertTrue(visible.all { it < enabled.size })
        assertFalse(visible.contains(2))

        val homePosition = QuickBallWheelGeometry.iconPosition(
            actionIndex = 0,
            rotationDegrees = 0f,
            side = side,
            centerX = QuickBallWheelGeometry.centerXForWindow(width, side, 1f),
            centerY = centerY,
            radius = radius,
            enabledActions = enabled,
        )
        assertEquals(
            0,
            QuickBallWheelAccessibility.actionAtPoint(
                x = homePosition.x,
                y = homePosition.y,
                centerX = QuickBallWheelGeometry.centerXForWindow(width, side, 1f),
                centerY = centerY,
                side = side,
                rotationDegrees = 0f,
                centerRadius = centerRadius,
                wheelRadius = radius,
                iconRadius = iconRadius,
                enabledActions = enabled,
            ),
        )
    }

    @Test
    fun slotPages_exposeOnlyTheCurrentPageAccessibilityNodeSet() {
        val slots = QuickBallSlotRules.defaultSlots()
        val centerX = QuickBallWheelGeometry.centerXForWindow(width, side, 1f)
        assertEquals(
            (0 until 5).toList(),
            QuickBallWheelAccessibility.visibleActionIndicesForSlots(side, 0f, slots),
        )
        assertEquals(
            (5 until 10).toList(),
            QuickBallWheelAccessibility.visibleActionIndicesForSlots(side, -180f, slots),
        )
        assertNull(
            QuickBallWheelAccessibility.actionBoundsForSlots(
                actionIndex = 5,
                side = side,
                rotationDegrees = 0f,
                centerX = centerX,
                centerY = centerY,
                radius = radius,
                iconRadius = iconRadius,
                slots = slots,
            ),
        )
        val centerPosition = QuickBallWheelGeometry.iconPositionForSlots(
            actionIndex = 7,
            rotationDegrees = -180f,
            side = side,
            centerX = centerX,
            centerY = centerY,
            radius = radius,
            slots = slots,
        )
        assertEquals(
            7,
            QuickBallWheelAccessibility.actionAtPointForSlots(
                x = centerPosition.x,
                y = centerPosition.y,
                centerX = centerX,
                centerY = centerY,
                side = side,
                rotationDegrees = -180f,
                centerRadius = centerRadius,
                wheelRadius = radius,
                iconRadius = iconRadius,
                slots = slots,
            ),
        )
    }

    @Test
    fun emptySelection_exposesNoAccessibilityActions() {
        val enabled = emptyList<QuickBallAction>()
        assertTrue(QuickBallWheelAccessibility.visibleActionIndices(side, 0f, enabled).isEmpty())
        assertNull(
            QuickBallWheelAccessibility.actionBounds(
                actionIndex = 0,
                side = side,
                rotationDegrees = 0f,
                centerX = QuickBallWheelGeometry.centerXForWindow(width, side, 1f),
                centerY = centerY,
                radius = radius,
                iconRadius = iconRadius,
                enabledActions = enabled,
            ),
        )
    }
}
