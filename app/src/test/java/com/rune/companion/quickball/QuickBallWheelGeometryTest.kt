package com.rune.companion.quickball

import kotlin.math.sin
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickBallWheelGeometryTest {
    private val width = QuickBallWheelGeometry.BASE_WIDTH_DP
    private val height = QuickBallWheelGeometry.BASE_HEIGHT_DP
    private val centerY = height / 2f
    private val radius = QuickBallWheelGeometry.WHEEL_RADIUS_DP
    private val iconRadius = QuickBallWheelGeometry.ICON_RADIUS_DP
    private val centerRadius = QuickBallWheelGeometry.CENTER_ZONE_DP

    private fun distanceToCenter(point: QuickBallPoint, centerX: Float): Float {
        val dx = point.x - centerX
        val dy = point.y - centerY
        return sqrt(dx * dx + dy * dy)
    }

    @Test
    fun normalizeAngle_wrapsToSignedHalfTurn() {
        assertEquals(0f, QuickBallWheelGeometry.normalizeAngle(0f), 0.001f)
        assertEquals(170f, QuickBallWheelGeometry.normalizeAngle(170f), 0.001f)
        assertEquals(-170f, QuickBallWheelGeometry.normalizeAngle(190f), 0.001f)
        assertEquals(-90f, QuickBallWheelGeometry.normalizeAngle(270f), 0.001f)
        assertEquals(89f, QuickBallWheelGeometry.normalizeAngle(-271f), 0.001f)
        assertEquals(0f, QuickBallWheelGeometry.normalizeAngle(Float.NaN), 0f)
    }

    @Test
    fun shortestAngleDelta_crossesTheWrapBoundary() {
        assertEquals(20f, QuickBallWheelGeometry.shortestAngleDelta(170f, -170f), 0.001f)
        assertEquals(-20f, QuickBallWheelGeometry.shortestAngleDelta(-170f, 170f), 0.001f)
        assertEquals(0f, QuickBallWheelGeometry.shortestAngleDelta(45f, 45f), 0.001f)
    }

    @Test
    fun pointerAngle_usesZeroAtTopAndPositiveClockwise() {
        assertEquals(
            0f,
            QuickBallWheelGeometry.pointerAngle(0f, 0f, 0f, -100f),
            0.001f,
        )
        assertEquals(
            90f,
            QuickBallWheelGeometry.pointerAngle(0f, 0f, 100f, 0f),
            0.001f,
        )
        assertEquals(
            180f,
            QuickBallWheelGeometry.pointerAngle(0f, 0f, 0f, 100f),
            0.001f,
        )
        assertEquals(
            -90f,
            QuickBallWheelGeometry.pointerAngle(0f, 0f, -100f, 0f),
            0.001f,
        )
    }

    @Test
    fun rotateByDrag_accumulatesShortestDeltaAndWrapsAcrossHalfTurn() {
        assertEquals(
            -170f,
            QuickBallWheelGeometry.rotateByDrag(170f, 170f, -170f),
            0.001f,
        )
        val first = QuickBallWheelGeometry.rotateByDrag(0f, 0f, 100f)
        val second = QuickBallWheelGeometry.rotateByDrag(first, 100f, -120f)
        assertEquals(-120f, second, 0.001f)
    }

    @Test
    fun snapRotation_selectsNearestSlotPageRest() {
        assertEquals(0f, QuickBallWheelGeometry.snapRotation(10f), 0.001f)
        assertEquals(0f, QuickBallWheelGeometry.snapRotation(24f), 0.001f)
        assertEquals(0f, QuickBallWheelGeometry.snapRotation(50f), 0.001f)
        assertEquals(0f, QuickBallWheelGeometry.snapRotation(71f), 0.001f)
        assertEquals(-180f, QuickBallWheelGeometry.snapRotation(100f), 0.001f)
        assertEquals(-180f, QuickBallWheelGeometry.snapRotation(170f), 0.001f)
        assertEquals(-180f, QuickBallWheelGeometry.snapRotation(-100f), 0.001f)
        assertEquals(0f, QuickBallWheelGeometry.snapRotation(-71f), 0.001f)
        assertEquals(
            0f,
            QuickBallWheelGeometry.snapRotation(170f, QuickBallAction.wheelOrder.take(5)),
            0.001f,
        )
    }

    @Test
    fun centerMirrorsBetweenLeftAndRightDocks() {
        val left = QuickBallWheelGeometry.centerXForWindow(width, QuickBallDockSide.LEFT, 1f)
        val right = QuickBallWheelGeometry.centerXForWindow(width, QuickBallDockSide.RIGHT, 1f)
        assertEquals(42f, left, 0.001f)
        assertEquals(138f, right, 0.001f)
        assertEquals(width, left + right, 0.001f)
        assertEquals(138f, centerY, 0.001f)
    }

    @Test
    fun iconPositions_mirrorAutomaticallyForLeftAndRightDocksAtRest() {
        val leftCenterX = QuickBallWheelGeometry.centerXForWindow(width, QuickBallDockSide.LEFT, 1f)
        val rightCenterX = QuickBallWheelGeometry.centerXForWindow(width, QuickBallDockSide.RIGHT, 1f)
        for (index in 0 until QuickBallWheelGeometry.ACTION_COUNT) {
            val right = QuickBallWheelGeometry.iconPosition(
                actionIndex = index,
                rotationDegrees = 0f,
                side = QuickBallDockSide.RIGHT,
                centerX = rightCenterX,
                centerY = centerY,
                radius = radius,
            )
            val left = QuickBallWheelGeometry.iconPosition(
                actionIndex = index,
                rotationDegrees = 0f,
                side = QuickBallDockSide.LEFT,
                centerX = leftCenterX,
                centerY = centerY,
                radius = radius,
            )
            assertEquals(width - right.x, left.x, 0.001f)
            assertEquals(right.y, left.y, 0.001f)
            assertEquals(radius, distanceToCenter(right, rightCenterX), 0.001f)
            assertEquals(radius, distanceToCenter(left, leftCenterX), 0.001f)
        }
    }

    @Test
    fun visibleIcons_stayInsideSemicircleWindowWithGenerousSpacing() {
        val leftCenterX = QuickBallWheelGeometry.centerXForWindow(width, QuickBallDockSide.LEFT, 1f)
        val rightCenterX = QuickBallWheelGeometry.centerXForWindow(width, QuickBallDockSide.RIGHT, 1f)
        for (side in QuickBallDockSide.entries) {
            val centerX = if (side == QuickBallDockSide.LEFT) leftCenterX else rightCenterX
            val visible = QuickBallWheelGeometry.visibleActions(side, 0f)
            assertEquals(5, visible.size)
            for (item in visible) {
                val position = QuickBallWheelGeometry.iconPosition(
                    actionIndex = item.index,
                    rotationDegrees = 0f,
                    side = side,
                    centerX = centerX,
                    centerY = centerY,
                    radius = radius,
                )
                assertTrue(position.x - iconRadius >= 0f)
                assertTrue(position.x + iconRadius <= width)
                assertTrue(position.y - iconRadius >= 0f)
                assertTrue(position.y + iconRadius <= height)
                if (side == QuickBallDockSide.RIGHT) {
                    assertTrue(position.x <= centerX)
                } else {
                    assertTrue(position.x >= centerX)
                }
            }

            val home = QuickBallWheelGeometry.iconPosition(
                actionIndex = 0,
                rotationDegrees = 0f,
                side = side,
                centerX = centerX,
                centerY = centerY,
                radius = radius,
            )
            val next = QuickBallWheelGeometry.iconPosition(
                actionIndex = 1,
                rotationDegrees = 0f,
                side = side,
                centerX = centerX,
                centerY = centerY,
                radius = radius,
            )
            val spacingDx = home.x - next.x
            val spacingDy = home.y - next.y
            val spacing = sqrt(spacingDx * spacingDx + spacingDy * spacingDy)
            val expectedSpacing = 2f * radius * sin(Math.toRadians(18.0)).toFloat()
            assertEquals(expectedSpacing, spacing, 0.01f)
            assertTrue(spacing > iconRadius * 2f + 16f)
        }
        assertEquals(36f, QuickBallWheelGeometry.SLOT_STEP_DEG, 0.001f)
        assertEquals(10, QuickBallWheelGeometry.ACTION_COUNT)
    }

    @Test
    fun visibleActions_fadeInAndOutAcrossSemicircleBoundaries() {
        val rest = QuickBallWheelGeometry.visibleActions(QuickBallDockSide.RIGHT, 0f)
        assertEquals(
            listOf(
                QuickBallAction.HOME,
                QuickBallAction.BACK,
                QuickBallAction.RECENTS,
                QuickBallAction.POWER_MENU,
                QuickBallAction.LOCK_SCREEN,
            ),
            rest.map { it.action },
        )
        assertTrue(rest.all { it.alpha == 1f })
        assertTrue(
            rest.all {
                kotlin.math.abs(it.relativeAngleDegrees) <= QuickBallWheelGeometry.FADE_START_DEG
            },
        )

        val rotating = QuickBallWheelGeometry.visibleActions(QuickBallDockSide.RIGHT, 12f)
        val partial = rotating.firstOrNull { it.action == QuickBallAction.LOCK_SCREEN }
        assertTrue(partial != null)
        assertTrue(partial!!.alpha > 0f && partial.alpha < 1f)
        assertEquals(
            0f,
            QuickBallWheelGeometry.visibilityAlpha(90f),
            0.001f,
        )
        assertEquals(
            1f,
            QuickBallWheelGeometry.visibilityAlpha(-72f),
            0.001f,
        )
    }

    @Test
    fun swipeRotation_switchesBetweenSlotPagesInBothDirections() {
        val slots = QuickBallSlotRules.defaultSlots()
        val pageOne = QuickBallAction.wheelOrder.take(5)
        val pageTwo = QuickBallAction.wheelOrder.drop(5)
        for (side in QuickBallDockSide.entries) {
            assertEquals(
                pageOne,
                QuickBallWheelGeometry.visibleActions(side, 0f).map { it.action },
            )
            assertEquals(
                pageTwo,
                QuickBallWheelGeometry.visibleActions(side, -180f).map { it.action },
            )
            assertEquals(
                pageTwo,
                QuickBallWheelGeometry.visibleActions(side, 180f).map { it.action },
            )
            assertEquals(
                0f,
                QuickBallWheelGeometry.swipeTargetRotation(0f, 4f, slots),
                0.001f,
            )
            assertEquals(
                QuickBallAction.SCREENSHOT,
                QuickBallWheelGeometry.focusedAction(
                    side,
                    QuickBallWheelGeometry.swipeTargetRotation(0f, 30f, slots),
                ),
            )
            assertEquals(
                QuickBallAction.SCREENSHOT,
                QuickBallWheelGeometry.focusedAction(
                    side,
                    QuickBallWheelGeometry.swipeTargetRotation(0f, -30f, slots),
                ),
            )
            assertEquals(
                QuickBallAction.RECENTS,
                QuickBallWheelGeometry.focusedAction(
                    side,
                    QuickBallWheelGeometry.swipeTargetRotation(-180f, -150f, slots),
                ),
            )
            assertEquals(
                QuickBallAction.RECENTS,
                QuickBallWheelGeometry.focusedAction(
                    side,
                    QuickBallWheelGeometry.swipeTargetRotation(-180f, 150f, slots),
                ),
            )
        }
    }

    @Test
    fun iconPositions_rotateSmoothlyAlongTheArcAndKeepRadius() {
        val centerX = QuickBallWheelGeometry.centerXForWindow(width, QuickBallDockSide.RIGHT, 1f)
        val start = QuickBallWheelGeometry.iconPosition(
            actionIndex = 0,
            rotationDegrees = 0f,
            side = QuickBallDockSide.RIGHT,
            centerX = centerX,
            centerY = centerY,
            radius = radius,
        )
        val midpoint = QuickBallWheelGeometry.iconPosition(
            actionIndex = 0,
            rotationDegrees = 18f,
            side = QuickBallDockSide.RIGHT,
            centerX = centerX,
            centerY = centerY,
            radius = radius,
        )
        val nextSlot = QuickBallWheelGeometry.iconPosition(
            actionIndex = 0,
            rotationDegrees = 36f,
            side = QuickBallDockSide.RIGHT,
            centerX = centerX,
            centerY = centerY,
            radius = radius,
        )
        val neighbor = QuickBallWheelGeometry.iconPosition(
            actionIndex = 1,
            rotationDegrees = 0f,
            side = QuickBallDockSide.RIGHT,
            centerX = centerX,
            centerY = centerY,
            radius = radius,
        )
        assertEquals(radius, distanceToCenter(start, centerX), 0.001f)
        assertEquals(radius, distanceToCenter(midpoint, centerX), 0.001f)
        assertEquals(radius, distanceToCenter(nextSlot, centerX), 0.001f)
        val moveDx = midpoint.x - start.x
        val moveDy = midpoint.y - start.y
        val moved = sqrt(moveDx * moveDx + moveDy * moveDy)
        assertTrue(moved > 30f)
        assertEquals(neighbor.x, nextSlot.x, 0.001f)
        assertEquals(neighbor.y, nextSlot.y, 0.001f)
    }

    @Test
    fun actionAngles_followDockSideAndRotationDirection() {
        assertEquals(-90f, QuickBallWheelGeometry.inwardAnchorAngleDegrees(QuickBallDockSide.RIGHT), 0.001f)
        assertEquals(90f, QuickBallWheelGeometry.inwardAnchorAngleDegrees(QuickBallDockSide.LEFT), 0.001f)
        assertEquals(
            -162f,
            QuickBallWheelGeometry.actionAngleDegrees(0, QuickBallDockSide.RIGHT, 0f),
            0.001f,
        )
        assertEquals(
            162f,
            QuickBallWheelGeometry.actionAngleDegrees(0, QuickBallDockSide.LEFT, 0f),
            0.001f,
        )
        assertEquals(
            -36f,
            QuickBallWheelGeometry.relativeAngleDegrees(1, QuickBallDockSide.RIGHT, 0f),
            0.001f,
        )
        assertEquals(
            36f,
            QuickBallWheelGeometry.relativeAngleDegrees(1, QuickBallDockSide.LEFT, 0f),
            0.001f,
        )
        assertEquals(QuickBallAction.RECENTS, QuickBallWheelGeometry.focusedAction(QuickBallDockSide.RIGHT, 0f))
        assertEquals(QuickBallAction.BACK, QuickBallWheelGeometry.focusedAction(QuickBallDockSide.RIGHT, 36f))
        assertEquals(QuickBallAction.POWER_MENU, QuickBallWheelGeometry.focusedAction(QuickBallDockSide.RIGHT, -36f))
        assertEquals(QuickBallAction.RECENTS, QuickBallWheelGeometry.focusedAction(QuickBallDockSide.LEFT, 0f))
        assertEquals(QuickBallAction.BACK, QuickBallWheelGeometry.focusedAction(QuickBallDockSide.LEFT, -36f))
        assertEquals(QuickBallAction.POWER_MENU, QuickBallWheelGeometry.focusedAction(QuickBallDockSide.LEFT, 36f))
    }

    @Test
    fun hitTest_separatesCharacterArcAndBackgroundZones() {
        val centerX = QuickBallWheelGeometry.centerXForWindow(width, QuickBallDockSide.RIGHT, 1f)

        val centerHit = QuickBallWheelGeometry.hitTest(
            centerX, centerY, centerX, centerY, QuickBallDockSide.RIGHT, 0f,
            centerRadius, radius, iconRadius,
        )
        assertEquals(QuickBallWheelTouchZone.MENU_MOVE, centerHit.zone)
        assertNull(centerHit.actionIndex)

        val home = QuickBallWheelGeometry.iconPosition(
            actionIndex = 0,
            rotationDegrees = 0f,
            side = QuickBallDockSide.RIGHT,
            centerX = centerX,
            centerY = centerY,
            radius = radius,
        )
        val iconHit = QuickBallWheelGeometry.hitTest(
            home.x, home.y, centerX, centerY, QuickBallDockSide.RIGHT, 0f,
            centerRadius, radius, iconRadius,
        )
        assertEquals(QuickBallWheelTouchZone.ACTION_ICON, iconHit.zone)
        assertEquals(0, iconHit.actionIndex)

        val betweenAngle = Math.toRadians(-72.0)
        val betweenX = centerX + (sin(betweenAngle) * radius).toFloat()
        val betweenY = centerY - (kotlin.math.cos(betweenAngle) * radius).toFloat()
        val betweenIcons = QuickBallWheelGeometry.hitTest(
            betweenX, betweenY, centerX, centerY, QuickBallDockSide.RIGHT, 0f,
            centerRadius, radius, iconRadius,
        )
        assertEquals(QuickBallWheelTouchZone.WHEEL, betweenIcons.zone)
        assertNull(betweenIcons.actionIndex)

        val insideBackground = QuickBallWheelGeometry.hitTest(
            centerX - 60f, centerY, centerX, centerY, QuickBallDockSide.RIGHT, 0f,
            centerRadius, radius, iconRadius,
        )
        assertEquals(QuickBallWheelTouchZone.MENU_MOVE, insideBackground.zone)

        val openSide = QuickBallWheelGeometry.hitTest(
            centerX + 60f, centerY, centerX, centerY, QuickBallDockSide.RIGHT, 0f,
            centerRadius, radius, iconRadius,
        )
        assertEquals(QuickBallWheelTouchZone.MENU_MOVE, openSide.zone)
    }

    @Test
    fun hitTest_mirrorsOnLeftDockAndFollowsRotation() {
        val leftCenterX = QuickBallWheelGeometry.centerXForWindow(width, QuickBallDockSide.LEFT, 1f)
        val home = QuickBallWheelGeometry.iconPosition(
            actionIndex = 0,
            rotationDegrees = 0f,
            side = QuickBallDockSide.LEFT,
            centerX = leftCenterX,
            centerY = centerY,
            radius = radius,
        )
        val leftHit = QuickBallWheelGeometry.hitTest(
            home.x, home.y, leftCenterX, centerY, QuickBallDockSide.LEFT, 0f,
            centerRadius, radius, iconRadius,
        )
        assertEquals(QuickBallWheelTouchZone.ACTION_ICON, leftHit.zone)
        assertEquals(0, leftHit.actionIndex)

        val betweenAngle = Math.toRadians(72.0)
        val betweenX = leftCenterX + (sin(betweenAngle) * radius).toFloat()
        val betweenY = centerY - (kotlin.math.cos(betweenAngle) * radius).toFloat()
        val leftRing = QuickBallWheelGeometry.hitTest(
            betweenX, betweenY, leftCenterX, centerY, QuickBallDockSide.LEFT, 0f,
            centerRadius, radius, iconRadius,
        )
        assertEquals(QuickBallWheelTouchZone.WHEEL, leftRing.zone)

        val rightCenterX = QuickBallWheelGeometry.centerXForWindow(width, QuickBallDockSide.RIGHT, 1f)
        val rotatedHit = QuickBallWheelGeometry.hitTest(
            rightCenterX - radius, centerY, rightCenterX, centerY,
            QuickBallDockSide.RIGHT, 36f, centerRadius, radius, iconRadius,
        )
        assertEquals(QuickBallWheelTouchZone.ACTION_ICON, rotatedHit.zone)
        assertEquals(1, rotatedHit.actionIndex)
    }

    @Test
    fun gestureRules_belowLockThresholdStaysPendingForEveryZoneAndSide() {
        val slop = 12f
        for (side in QuickBallDockSide.entries) {
            for (zone in QuickBallWheelTouchZone.entries) {
                assertNull(
                    QuickBallWheelGestureRules.dragModeFor(
                        zone, dx = 4f, dy = 4f, touchSlop = slop, side = side,
                    ),
                )
                assertNull(
                    QuickBallWheelGestureRules.dragModeFor(
                        zone, dx = 12f, dy = 0f, touchSlop = slop, side = side,
                    ),
                )
            }
        }
    }

    @Test
    fun gestureRules_actionAreaDragsRotateInEveryDirection() {
        for (side in QuickBallDockSide.entries) {
            for (zone in listOf(
                QuickBallWheelTouchZone.ACTION_ICON,
                QuickBallWheelTouchZone.WHEEL,
            )) {
                for ((dx, dy) in listOf(
                    24f to 0f,
                    -24f to 0f,
                    -6f to 25f,
                    -24f to 24f,
                )) {
                    assertEquals(
                        QuickBallWheelGestureMode.ROTATE,
                        QuickBallWheelGestureRules.dragModeFor(
                            zone,
                            dx = dx,
                            dy = dy,
                            touchSlop = 12f,
                            side = side,
                        ),
                    )
                }
            }
        }
    }

    @Test
    fun gestureRules_characterOrBackgroundDragMovesMenu() {
        for (side in QuickBallDockSide.entries) {
            assertEquals(
                QuickBallWheelGestureMode.MENU_DRAG,
                QuickBallWheelGestureRules.dragModeFor(
                    QuickBallWheelTouchZone.MENU_MOVE,
                    dx = -24f,
                    dy = 0f,
                    touchSlop = 12f,
                    side = side,
                ),
            )
        }
    }

    @Test
    fun tapResults_matchZonesAndProtectActionsAfterMovement() {
        assertEquals(
            QuickBallWheelTapResult.EXECUTE_ACTION,
            QuickBallWheelGestureRules.tapResult(QuickBallWheelTouchZone.ACTION_ICON, 4),
        )
        assertEquals(
            QuickBallWheelTapResult.NONE,
            QuickBallWheelGestureRules.tapResult(QuickBallWheelTouchZone.ACTION_ICON, null),
        )
        assertEquals(
            QuickBallWheelTapResult.CLOSE_MENU,
            QuickBallWheelGestureRules.tapResult(QuickBallWheelTouchZone.MENU_MOVE, null),
        )
        assertEquals(
            QuickBallWheelTapResult.CLOSE_MENU,
            QuickBallWheelGestureRules.tapResult(QuickBallWheelTouchZone.WHEEL, null),
        )
        for (zone in QuickBallWheelTouchZone.entries) {
            assertEquals(
                QuickBallWheelTapResult.NONE,
                QuickBallWheelGestureRules.tapResult(
                    zone,
                    actionIndex = 4,
                    movedBeyondSlop = true,
                ),
            )
        }
        assertTrue(QuickBallWheelGestureRules.exceedsSlop(20f, 0f, 8f))
        assertFalse(QuickBallWheelGestureRules.exceedsSlop(4f, 4f, 8f))
    }
}
