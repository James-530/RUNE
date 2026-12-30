package com.rune.companion.quickball

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.round
import kotlin.math.sin

enum class QuickBallWheelTouchZone {
    ACTION_ICON,
    WHEEL,
    MENU_MOVE,
}

enum class QuickBallWheelGestureMode {
    NONE,
    PENDING,
    ROTATE,
    MENU_DRAG,
}

enum class QuickBallWheelTapResult {
    EXECUTE_ACTION,
    CLOSE_MENU,
    NONE,
}

data class QuickBallWheelHit(
    val zone: QuickBallWheelTouchZone,
    val actionIndex: Int? = null,
)

object QuickBallWheelGestureRules {
    fun exceedsSlop(dx: Float, dy: Float, touchSlop: Float): Boolean =
        dx * dx + dy * dy > touchSlop * touchSlop

    fun dragModeFor(
        zone: QuickBallWheelTouchZone,
        dx: Float,
        dy: Float,
        touchSlop: Float,
        side: QuickBallDockSide,
    ): QuickBallWheelGestureMode? {
        if (!exceedsSlop(dx, dy, touchSlop)) return null
        if (zone == QuickBallWheelTouchZone.MENU_MOVE) {
            return QuickBallWheelGestureMode.MENU_DRAG
        }
        return QuickBallWheelGestureMode.ROTATE
    }

    fun tapResult(
        zone: QuickBallWheelTouchZone,
        actionIndex: Int?,
        movedBeyondSlop: Boolean = false,
    ): QuickBallWheelTapResult {
        if (movedBeyondSlop) return QuickBallWheelTapResult.NONE
        return when (zone) {
            QuickBallWheelTouchZone.ACTION_ICON ->
                if (actionIndex != null) {
                    QuickBallWheelTapResult.EXECUTE_ACTION
                } else {
                    QuickBallWheelTapResult.NONE
                }

            QuickBallWheelTouchZone.MENU_MOVE,
            QuickBallWheelTouchZone.WHEEL,
            -> QuickBallWheelTapResult.CLOSE_MENU
        }
    }
}

data class QuickBallVisibleAction(
    val index: Int,
    val action: QuickBallAction,
    val relativeAngleDegrees: Float,
    val alpha: Float,
)

object QuickBallWheelGeometry {
    const val BASE_WIDTH_DP = 180f
    const val BASE_HEIGHT_DP = 276f
    const val ACTION_COUNT = 10
    const val SLOT_STEP_DEG = 360f / ACTION_COUNT
    private const val MAX_VISIBLE_ACTIONS = 5
    const val VISIBLE_HALF_ARC_DEG = 90f
    const val FADE_START_DEG = 72f
    const val CENTER_INSET_DP = 42f
    const val CENTER_ZONE_DP = 42f
    const val WHEEL_RADIUS_DP = 108f
    const val ICON_RADIUS_DP = 20f
    const val CHARACTER_HEIGHT_DP = 96f
    const val WHEEL_GUIDE_RADIUS_DP = WHEEL_RADIUS_DP

    /** The semicircle window fits five slots at the approved 36° step. */
    fun slotStepDegrees(actionCount: Int): Float = SLOT_STEP_DEG

    /** Rotation is only meaningful when there are hidden actions to reveal. */
    fun canRotate(actionCount: Int): Boolean = actionCount > MAX_VISIBLE_ACTIONS

    /** Index of the enabled action sitting at the inward anchor for this rotation. */
    fun carouselOffset(
        rotationDegrees: Float,
        actionCount: Int,
        side: QuickBallDockSide,
    ): Int {
        if (actionCount <= 0) return 0
        val steps = round(rotationDegrees / SLOT_STEP_DEG).toInt()
        return Math.floorMod(if (side == QuickBallDockSide.RIGHT) -steps else steps, actionCount)
    }

    fun normalizeAngle(degrees: Float): Float {
        if (!degrees.isFinite()) return 0f
        var value = degrees % 360f
        if (value >= 180f) value -= 360f
        if (value < -180f) value += 360f
        return value
    }

    fun shortestAngleDelta(fromDegrees: Float, toDegrees: Float): Float =
        normalizeAngle(toDegrees - fromDegrees)

    fun pointerAngle(centerX: Float, centerY: Float, x: Float, y: Float): Float {
        val dx = (x - centerX).toDouble()
        val up = (centerY - y).toDouble()
        return Math.toDegrees(atan2(dx, up)).toFloat()
    }

    fun rotateByDrag(
        currentRotationDegrees: Float,
        previousPointerAngleDegrees: Float,
        currentPointerAngleDegrees: Float,
    ): Float = normalizeAngle(
        currentRotationDegrees +
            shortestAngleDelta(previousPointerAngleDegrees, currentPointerAngleDegrees),
    )

    fun snapRotation(
        rotationDegrees: Float,
        enabledActions: List<QuickBallAction> = QuickBallAction.wheelOrder,
    ): Float {
        if (!canRotate(enabledActions.size)) return 0f
        val snapped = round(rotationDegrees / SLOT_STEP_DEG) * SLOT_STEP_DEG
        return normalizeAngle(snapped)
    }

    fun centerXForWindow(
        windowWidth: Float,
        side: QuickBallDockSide,
        unit: Float,
    ): Float = if (side == QuickBallDockSide.LEFT) {
        CENTER_INSET_DP * unit
    } else {
        windowWidth - CENTER_INSET_DP * unit
    }

    fun inwardAnchorAngleDegrees(side: QuickBallDockSide): Float =
        if (side == QuickBallDockSide.RIGHT) -90f else 90f

    fun actionAngleDegrees(
        actionIndex: Int,
        side: QuickBallDockSide,
        rotationDegrees: Float,
        enabledActions: List<QuickBallAction> = QuickBallAction.wheelOrder,
    ): Float = if (enabledActions.size == ACTION_COUNT) {
        val direction = if (side == QuickBallDockSide.RIGHT) 1f else -1f
        normalizeAngle(
            inwardAnchorAngleDegrees(side) +
                direction * Math.floorMod(actionIndex, ACTION_COUNT) * SLOT_STEP_DEG +
                rotationDegrees,
        )
    } else {
        normalizeAngle(
            inwardAnchorAngleDegrees(side) +
                relativeAngleDegrees(actionIndex, side, rotationDegrees, enabledActions),
        )
    }

    fun relativeAngleDegrees(
        actionIndex: Int,
        side: QuickBallDockSide,
        rotationDegrees: Float,
        enabledActions: List<QuickBallAction> = QuickBallAction.wheelOrder,
    ): Float = if (enabledActions.size == ACTION_COUNT) {
        val direction = if (side == QuickBallDockSide.RIGHT) 1f else -1f
        normalizeAngle(
            direction * Math.floorMod(actionIndex, ACTION_COUNT) * SLOT_STEP_DEG + rotationDegrees,
        )
    } else {
        visibleActions(side, rotationDegrees, enabledActions)
            .firstOrNull { it.index == actionIndex }
            ?.relativeAngleDegrees
            ?: 0f
    }

    fun visibilityAlpha(relativeAngleDegrees: Float): Float {
        val absolute = abs(relativeAngleDegrees)
        if (absolute >= VISIBLE_HALF_ARC_DEG) return 0f
        if (absolute <= FADE_START_DEG) return 1f
        val progress =
            (VISIBLE_HALF_ARC_DEG - absolute) / (VISIBLE_HALF_ARC_DEG - FADE_START_DEG)
        return progress * progress * (3f - 2f * progress)
    }

    /**
     * Full ten-action wheel keeps smooth continuous rotation and edge fading.
     * Reduced selections use five fixed visible slots populated by consecutive
     * enabled actions, so no empty slot can ever appear.
     */
    fun visibleActions(
        side: QuickBallDockSide,
        rotationDegrees: Float,
        enabledActions: List<QuickBallAction> = QuickBallAction.wheelOrder,
    ): List<QuickBallVisibleAction> {
        val count = enabledActions.size
        if (count == 0) return emptyList()
        if (count == ACTION_COUNT) {
            return (0 until ACTION_COUNT).mapNotNull { actionIndex ->
                val relative = relativeAngleDegrees(actionIndex, side, rotationDegrees)
                val alpha = visibilityAlpha(relative)
                if (alpha <= 0f) {
                    null
                } else {
                    QuickBallVisibleAction(
                        index = actionIndex,
                        action = enabledActions[actionIndex],
                        relativeAngleDegrees = relative,
                        alpha = alpha,
                    )
                }
            }
        }
        val visibleCount = minOf(count, MAX_VISIBLE_ACTIONS)
        val startStep = -(visibleCount / 2)
        val direction = if (side == QuickBallDockSide.RIGHT) 1 else -1
        val offset = carouselOffset(rotationDegrees, count, side)
        return (startStep until startStep + visibleCount).map { step ->
            val relative = step * SLOT_STEP_DEG
            val enabledIndex = Math.floorMod(offset + direction * step, count)
            QuickBallVisibleAction(
                index = enabledIndex,
                action = enabledActions[enabledIndex],
                relativeAngleDegrees = relative,
                alpha = visibilityAlpha(relative),
            )
        }
    }

    fun focusedActionIndex(
        side: QuickBallDockSide,
        rotationDegrees: Float,
        enabledActions: List<QuickBallAction> = QuickBallAction.wheelOrder,
    ): Int {
        val count = enabledActions.size
        if (count == 0) return -1
        if (count == ACTION_COUNT) {
            val steps = round(rotationDegrees / SLOT_STEP_DEG).toInt()
            return if (side == QuickBallDockSide.RIGHT) {
                Math.floorMod(-steps, ACTION_COUNT)
            } else {
                Math.floorMod(steps, ACTION_COUNT)
            }
        }
        return carouselOffset(rotationDegrees, count, side)
    }

    fun focusedAction(
        side: QuickBallDockSide,
        rotationDegrees: Float,
        enabledActions: List<QuickBallAction> = QuickBallAction.wheelOrder,
    ): QuickBallAction =
        enabledActions.getOrNull(focusedActionIndex(side, rotationDegrees, enabledActions))
            ?: QuickBallAction.HOME

    fun iconPosition(
        actionIndex: Int,
        rotationDegrees: Float,
        side: QuickBallDockSide,
        centerX: Float,
        centerY: Float,
        radius: Float,
        enabledActions: List<QuickBallAction> = QuickBallAction.wheelOrder,
    ): QuickBallPoint {
        val angleDegrees = actionAngleDegrees(
            actionIndex,
            side,
            rotationDegrees,
            enabledActions,
        )
        val radians = Math.toRadians(angleDegrees.toDouble())
        return QuickBallPoint(
            x = centerX + (sin(radians) * radius).toFloat(),
            y = centerY - (cos(radians) * radius).toFloat(),
        )
    }

    fun hitTest(
        x: Float,
        y: Float,
        centerX: Float,
        centerY: Float,
        side: QuickBallDockSide,
        rotationDegrees: Float,
        centerRadius: Float,
        wheelRadius: Float,
        iconRadius: Float,
        enabledActions: List<QuickBallAction> = QuickBallAction.wheelOrder,
    ): QuickBallWheelHit {
        var nearest: QuickBallVisibleAction? = null
        var nearestDistance = Float.MAX_VALUE
        for (visible in visibleActions(side, rotationDegrees, enabledActions)) {
            val icon = iconPosition(
                actionIndex = visible.index,
                rotationDegrees = rotationDegrees,
                side = side,
                centerX = centerX,
                centerY = centerY,
                radius = wheelRadius,
                enabledActions = enabledActions,
            )
            val iconDx = x - icon.x
            val iconDy = y - icon.y
            val iconDistance = kotlin.math.sqrt(iconDx * iconDx + iconDy * iconDy)
            if (iconDistance <= iconRadius && iconDistance < nearestDistance) {
                nearest = visible
                nearestDistance = iconDistance
            }
        }
        if (nearest != null) {
            return QuickBallWheelHit(
                zone = QuickBallWheelTouchZone.ACTION_ICON,
                actionIndex = nearest.index,
            )
        }

        val dx = x - centerX
        val dy = y - centerY
        val distance = kotlin.math.sqrt(dx * dx + dy * dy)
        if (distance <= centerRadius) {
            return QuickBallWheelHit(QuickBallWheelTouchZone.MENU_MOVE)
        }

        val onArcSide = if (side == QuickBallDockSide.RIGHT) dx <= 0f else dx >= 0f
        if (onArcSide && abs(distance - wheelRadius) <= iconRadius) {
            return QuickBallWheelHit(QuickBallWheelTouchZone.WHEEL)
        }
        return QuickBallWheelHit(QuickBallWheelTouchZone.MENU_MOVE)
    }
}
