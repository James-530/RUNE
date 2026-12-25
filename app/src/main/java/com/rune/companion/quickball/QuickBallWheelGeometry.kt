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
    const val VISIBLE_HALF_ARC_DEG = 90f
    const val FADE_START_DEG = 72f
    const val CENTER_INSET_DP = 42f
    const val CENTER_ZONE_DP = 42f
    const val WHEEL_RADIUS_DP = 108f
    const val ICON_RADIUS_DP = 20f
    const val CHARACTER_HEIGHT_DP = 96f
    const val WHEEL_GUIDE_RADIUS_DP = WHEEL_RADIUS_DP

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

    fun snapRotation(rotationDegrees: Float): Float {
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
    ): Float {
        val index = Math.floorMod(actionIndex, ACTION_COUNT)
        val direction = if (side == QuickBallDockSide.RIGHT) 1f else -1f
        return normalizeAngle(
            inwardAnchorAngleDegrees(side) +
                direction * index * SLOT_STEP_DEG +
                rotationDegrees,
        )
    }

    fun relativeAngleDegrees(
        actionIndex: Int,
        side: QuickBallDockSide,
        rotationDegrees: Float,
    ): Float = normalizeAngle(
        actionAngleDegrees(actionIndex, side, rotationDegrees) -
            inwardAnchorAngleDegrees(side),
    )

    fun visibilityAlpha(relativeAngleDegrees: Float): Float {
        val absolute = abs(relativeAngleDegrees)
        if (absolute >= VISIBLE_HALF_ARC_DEG) return 0f
        if (absolute <= FADE_START_DEG) return 1f
        val progress =
            (VISIBLE_HALF_ARC_DEG - absolute) / (VISIBLE_HALF_ARC_DEG - FADE_START_DEG)
        return progress * progress * (3f - 2f * progress)
    }

    fun visibleActions(
        side: QuickBallDockSide,
        rotationDegrees: Float,
    ): List<QuickBallVisibleAction> =
        (0 until ACTION_COUNT).mapNotNull { actionIndex ->
            val relative = relativeAngleDegrees(actionIndex, side, rotationDegrees)
            val alpha = visibilityAlpha(relative)
            if (alpha <= 0f) {
                null
            } else {
                QuickBallVisibleAction(
                    index = actionIndex,
                    action = QuickBallAction.wheelOrder[actionIndex],
                    relativeAngleDegrees = relative,
                    alpha = alpha,
                )
            }
        }

    fun focusedActionIndex(
        side: QuickBallDockSide,
        rotationDegrees: Float,
    ): Int {
        val steps = round(rotationDegrees / SLOT_STEP_DEG).toInt()
        return if (side == QuickBallDockSide.RIGHT) {
            Math.floorMod(-steps, ACTION_COUNT)
        } else {
            Math.floorMod(steps, ACTION_COUNT)
        }
    }

    fun focusedAction(
        side: QuickBallDockSide,
        rotationDegrees: Float,
    ): QuickBallAction =
        QuickBallAction.wheelOrder[focusedActionIndex(side, rotationDegrees)]

    fun iconPosition(
        actionIndex: Int,
        rotationDegrees: Float,
        side: QuickBallDockSide,
        centerX: Float,
        centerY: Float,
        radius: Float,
    ): QuickBallPoint {
        val angleDegrees = actionAngleDegrees(actionIndex, side, rotationDegrees)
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
    ): QuickBallWheelHit {
        var nearest: QuickBallVisibleAction? = null
        var nearestDistance = Float.MAX_VALUE
        for (visible in visibleActions(side, rotationDegrees)) {
            val icon = iconPosition(
                actionIndex = visible.index,
                rotationDegrees = rotationDegrees,
                side = side,
                centerX = centerX,
                centerY = centerY,
                radius = wheelRadius,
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
