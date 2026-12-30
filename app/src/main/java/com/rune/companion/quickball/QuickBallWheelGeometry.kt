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
    const val SLOT_STEP_DEG = 36f
    const val VISIBLE_HALF_ARC_DEG = 90f
    const val FADE_START_DEG = 72f
    const val SLOT_SWIPE_THRESHOLD_DEG = 10f
    const val CENTER_INSET_DP = 42f
    const val CENTER_ZONE_DP = 42f
    const val WHEEL_RADIUS_DP = 108f
    const val ICON_RADIUS_DP = 20f
    const val CHARACTER_HEIGHT_DP = 96f
    const val WHEEL_GUIDE_RADIUS_DP = WHEEL_RADIUS_DP

    private data class SlotEntry(
        val index: Int,
        val action: QuickBallAction,
        val pageIndex: Int,
        val localAngleDegrees: Float,
    )

    /** Items within a slot keep the approved 36-degree spacing. */
    fun slotStepDegrees(actionCount: Int): Float = SLOT_STEP_DEG

    /** Rotation is only enabled when at least two slot pages exist. */
    fun canRotate(actionCount: Int): Boolean = actionCount > QuickBallSlotRules.SLOT_CAPACITY

    fun canRotatePages(pageCount: Int): Boolean = pageCount > 1

    fun pageStepDegrees(pageCount: Int): Float =
        if (pageCount <= 1) 0f else 360f / pageCount

    fun pageForRotation(rotationDegrees: Float, pageCount: Int): Int {
        if (pageCount <= 1) return 0
        val step = pageStepDegrees(pageCount)
        val page = round(-rotationDegrees / step).toInt()
        return Math.floorMod(page, pageCount)
    }

    fun restRotationForPage(pageIndex: Int, pageCount: Int): Float {
        if (pageCount <= 1) return 0f
        return normalizeAngle(-Math.floorMod(pageIndex, pageCount) * pageStepDegrees(pageCount))
    }

    private fun nearestEquivalentAngle(currentDegrees: Float, targetDegrees: Float): Float {
        val turns = round((currentDegrees - targetDegrees) / 360f)
        return targetDegrees + turns * 360f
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
    ): Float = snapRotationForSlots(
        rotationDegrees,
        QuickBallSlotRules.pagesFromFlat(enabledActions),
    )

    fun snapRotationForSlots(
        rotationDegrees: Float,
        slots: List<List<QuickBallAction>>,
    ): Float {
        val pageCount = slots.size
        if (pageCount <= 1) return 0f
        val normalized = normalizeAngle(rotationDegrees)
        var best = restRotationForPage(0, pageCount)
        var bestDistance = abs(shortestAngleDelta(normalized, best))
        for (page in 1 until pageCount) {
            val candidate = restRotationForPage(page, pageCount)
            val distance = abs(shortestAngleDelta(normalized, candidate))
            if (distance < bestDistance) {
                best = candidate
                bestDistance = distance
            }
        }
        return best
    }

    /**
     * Chooses the snap target for one swipe gesture. A drag past the threshold
     * advances or reverses one slot page; smaller drags settle back on the
     * page where the gesture started.
     */
    fun swipeTargetRotation(
        rotationAtGestureStartDegrees: Float,
        currentRotationDegrees: Float,
        slots: List<List<QuickBallAction>>,
    ): Float {
        val pageCount = slots.size
        if (pageCount <= 1) return 0f
        val startRotation = normalizeAngle(rotationAtGestureStartDegrees)
        val currentRotation = normalizeAngle(currentRotationDegrees)
        val startPage = pageForRotation(startRotation, pageCount)
        val dragDelta = shortestAngleDelta(startRotation, currentRotation)
        val targetPage = if (abs(dragDelta) >= SLOT_SWIPE_THRESHOLD_DEG) {
            val direction = if (dragDelta > 0f) 1 else -1
            Math.floorMod(startPage + direction, pageCount)
        } else {
            startPage
        }
        val targetRest = restRotationForPage(targetPage, pageCount)
        return nearestEquivalentAngle(currentRotation, targetRest)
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

    private fun buildEntries(slots: List<List<QuickBallAction>>): List<SlotEntry> {
        val entries = mutableListOf<SlotEntry>()
        var flatIndex = 0
        slots.forEachIndexed { pageIndex, page ->
            val count = page.size
            page.forEachIndexed { itemIndex, action ->
                val localAngle = if (count <= 1) {
                    0f
                } else {
                    (itemIndex - (count - 1) / 2f) * SLOT_STEP_DEG
                }
                entries += SlotEntry(
                    index = flatIndex++,
                    action = action,
                    pageIndex = pageIndex,
                    localAngleDegrees = localAngle,
                )
            }
        }
        return entries
    }

    private fun relativeAngleForEntry(
        entry: SlotEntry,
        side: QuickBallDockSide,
        rotationDegrees: Float,
        pageCount: Int,
    ): Float {
        val direction = if (side == QuickBallDockSide.RIGHT) 1f else -1f
        val pageOffset = if (pageCount > 1) {
            entry.pageIndex * pageStepDegrees(pageCount)
        } else {
            0f
        }
        return normalizeAngle(
            direction * entry.localAngleDegrees + pageOffset + rotationDegrees,
        )
    }

    fun relativeAngleDegrees(
        actionIndex: Int,
        side: QuickBallDockSide,
        rotationDegrees: Float,
        enabledActions: List<QuickBallAction> = QuickBallAction.wheelOrder,
    ): Float = relativeAngleDegreesForSlots(
        actionIndex,
        side,
        rotationDegrees,
        QuickBallSlotRules.pagesFromFlat(enabledActions),
    )

    fun relativeAngleDegreesForSlots(
        actionIndex: Int,
        side: QuickBallDockSide,
        rotationDegrees: Float,
        slots: List<List<QuickBallAction>>,
    ): Float {
        val entry = buildEntries(slots).firstOrNull { it.index == actionIndex } ?: return 0f
        return relativeAngleForEntry(entry, side, rotationDegrees, slots.size)
    }

    fun actionAngleDegrees(
        actionIndex: Int,
        side: QuickBallDockSide,
        rotationDegrees: Float,
        enabledActions: List<QuickBallAction> = QuickBallAction.wheelOrder,
    ): Float = actionAngleDegreesForSlots(
        actionIndex,
        side,
        rotationDegrees,
        QuickBallSlotRules.pagesFromFlat(enabledActions),
    )

    fun actionAngleDegreesForSlots(
        actionIndex: Int,
        side: QuickBallDockSide,
        rotationDegrees: Float,
        slots: List<List<QuickBallAction>>,
    ): Float = normalizeAngle(
        inwardAnchorAngleDegrees(side) +
            relativeAngleDegreesForSlots(actionIndex, side, rotationDegrees, slots),
    )

    fun visibilityAlpha(relativeAngleDegrees: Float): Float {
        val absolute = abs(relativeAngleDegrees)
        if (absolute >= VISIBLE_HALF_ARC_DEG) return 0f
        if (absolute <= FADE_START_DEG) return 1f
        val progress =
            (VISIBLE_HALF_ARC_DEG - absolute) / (VISIBLE_HALF_ARC_DEG - FADE_START_DEG)
        return progress * progress * (3f - 2f * progress)
    }

    /**
     * Shows the actions of the slot page currently facing the semicircle.
     * Empty positions are skipped so they never render or receive touches.
     */
    fun visibleActions(
        side: QuickBallDockSide,
        rotationDegrees: Float,
        enabledActions: List<QuickBallAction> = QuickBallAction.wheelOrder,
    ): List<QuickBallVisibleAction> = visibleActionsForSlots(
        side,
        rotationDegrees,
        QuickBallSlotRules.pagesFromFlat(enabledActions),
    )

    fun visibleActionsForSlots(
        side: QuickBallDockSide,
        rotationDegrees: Float,
        slots: List<List<QuickBallAction>>,
    ): List<QuickBallVisibleAction> {
        if (slots.isEmpty()) return emptyList()
        val entries = buildEntries(slots)
        return entries.mapNotNull { entry ->
            val relative = relativeAngleForEntry(entry, side, rotationDegrees, slots.size)
            val alpha = visibilityAlpha(relative)
            if (alpha <= 0f) {
                null
            } else {
                QuickBallVisibleAction(
                    index = entry.index,
                    action = entry.action,
                    relativeAngleDegrees = relative,
                    alpha = alpha,
                )
            }
        }
    }

    fun focusedActionIndex(
        side: QuickBallDockSide,
        rotationDegrees: Float,
        enabledActions: List<QuickBallAction> = QuickBallAction.wheelOrder,
    ): Int = focusedActionIndexForSlots(
        side,
        rotationDegrees,
        QuickBallSlotRules.pagesFromFlat(enabledActions),
    )

    fun focusedActionIndexForSlots(
        side: QuickBallDockSide,
        rotationDegrees: Float,
        slots: List<List<QuickBallAction>>,
    ): Int = visibleActionsForSlots(side, rotationDegrees, slots)
        .minWithOrNull(
            compareBy<QuickBallVisibleAction> { abs(it.relativeAngleDegrees) }
                .thenBy { it.index },
        )
        ?.index
        ?: -1

    fun focusedAction(
        side: QuickBallDockSide,
        rotationDegrees: Float,
        enabledActions: List<QuickBallAction> = QuickBallAction.wheelOrder,
    ): QuickBallAction = focusedActionForSlots(
        side,
        rotationDegrees,
        QuickBallSlotRules.pagesFromFlat(enabledActions),
    )

    fun focusedActionForSlots(
        side: QuickBallDockSide,
        rotationDegrees: Float,
        slots: List<List<QuickBallAction>>,
    ): QuickBallAction {
        val index = focusedActionIndexForSlots(side, rotationDegrees, slots)
        return QuickBallSlotRules.allAssigned(slots).getOrNull(index) ?: QuickBallAction.HOME
    }

    private fun pointForRelativeAngle(
        relativeAngleDegrees: Float,
        side: QuickBallDockSide,
        centerX: Float,
        centerY: Float,
        radius: Float,
    ): QuickBallPoint {
        val angleDegrees = normalizeAngle(
            inwardAnchorAngleDegrees(side) + relativeAngleDegrees,
        )
        val radians = Math.toRadians(angleDegrees.toDouble())
        return QuickBallPoint(
            x = centerX + (sin(radians) * radius).toFloat(),
            y = centerY - (cos(radians) * radius).toFloat(),
        )
    }

    fun iconPosition(
        actionIndex: Int,
        rotationDegrees: Float,
        side: QuickBallDockSide,
        centerX: Float,
        centerY: Float,
        radius: Float,
        enabledActions: List<QuickBallAction> = QuickBallAction.wheelOrder,
    ): QuickBallPoint = iconPositionForSlots(
        actionIndex = actionIndex,
        rotationDegrees = rotationDegrees,
        side = side,
        centerX = centerX,
        centerY = centerY,
        radius = radius,
        slots = QuickBallSlotRules.pagesFromFlat(enabledActions),
    )

    fun iconPositionForSlots(
        actionIndex: Int,
        rotationDegrees: Float,
        side: QuickBallDockSide,
        centerX: Float,
        centerY: Float,
        radius: Float,
        slots: List<List<QuickBallAction>>,
    ): QuickBallPoint {
        val relative = relativeAngleDegreesForSlots(
            actionIndex,
            side,
            rotationDegrees,
            slots,
        )
        return pointForRelativeAngle(relative, side, centerX, centerY, radius)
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
    ): QuickBallWheelHit = hitTestForSlots(
        x = x,
        y = y,
        centerX = centerX,
        centerY = centerY,
        side = side,
        rotationDegrees = rotationDegrees,
        centerRadius = centerRadius,
        wheelRadius = wheelRadius,
        iconRadius = iconRadius,
        slots = QuickBallSlotRules.pagesFromFlat(enabledActions),
    )

    fun hitTestForSlots(
        x: Float,
        y: Float,
        centerX: Float,
        centerY: Float,
        side: QuickBallDockSide,
        rotationDegrees: Float,
        centerRadius: Float,
        wheelRadius: Float,
        iconRadius: Float,
        slots: List<List<QuickBallAction>>,
    ): QuickBallWheelHit {
        var nearest: QuickBallVisibleAction? = null
        var nearestDistance = Float.MAX_VALUE
        for (visible in visibleActionsForSlots(side, rotationDegrees, slots)) {
            val icon = pointForRelativeAngle(
                visible.relativeAngleDegrees,
                side,
                centerX,
                centerY,
                wheelRadius,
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
