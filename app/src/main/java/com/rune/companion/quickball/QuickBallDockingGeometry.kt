package com.rune.companion.quickball

import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

enum class QuickBallDockSide {
    LEFT,
    RIGHT,
}

enum class QuickBallSwipeDirection {
    LEFT,
    RIGHT,
}

data class QuickBallSwipeSample(
    val pointerId: Int,
    val rawX: Float,
    val rawY: Float,
)

data class QuickBallSwipeResult(
    val confirmed: Boolean,
    val dx: Float,
    val dy: Float,
    val movedBeyondTouchSlop: Boolean,
)

class QuickBallEdgeSwipeRecognizer(
    private val touchSlop: Float,
) {
    var activePointerId: Int? = null
        private set

    val isTracking: Boolean
        get() = activePointerId != null

    val isRecognized: Boolean
        get() = recognized

    val peakDirectionalDx: Float
        get() = peakDirectionalDxValue

    val peakDy: Float
        get() = peakDyValue

    val touchSequence: List<QuickBallSwipeSample>
        get() = samples.toList()

    private var recognized = false
    private var downRawX = 0f
    private var downRawY = 0f
    private var peakDirectionalDxValue = 0f
    private var peakDyValue = 0f
    private var maxTravelDistance = 0f
    private val samples = mutableListOf<QuickBallSwipeSample>()

    fun onDown(pointerId: Int, rawX: Float, rawY: Float) {
        reset()
        if (!rawX.isFinite() || !rawY.isFinite()) return
        activePointerId = pointerId
        downRawX = rawX
        downRawY = rawY
        samples += QuickBallSwipeSample(pointerId, rawX, rawY)
    }

    fun onMove(
        pointerId: Int,
        rawX: Float,
        rawY: Float,
        direction: QuickBallSwipeDirection,
    ): Boolean {
        if (activePointerId == null || pointerId != activePointerId) return false
        if (!rawX.isFinite() || !rawY.isFinite()) {
            reset()
            return false
        }
        samples += QuickBallSwipeSample(pointerId, rawX, rawY)
        trackDelta(rawX - downRawX, rawY - downRawY, direction)
        return recognized
    }

    fun onUp(
        pointerId: Int,
        rawX: Float,
        rawY: Float,
        direction: QuickBallSwipeDirection,
    ): QuickBallSwipeResult {
        if (activePointerId == null || pointerId != activePointerId) {
            reset()
            return QuickBallSwipeResult(false, 0f, 0f, false)
        }
        if (rawX.isFinite() && rawY.isFinite()) {
            samples += QuickBallSwipeSample(pointerId, rawX, rawY)
            trackDelta(rawX - downRawX, rawY - downRawY, direction)
        }
        val confirmed = recognized && peakDirectionalDxValue > touchSlop
        val dx = if (confirmed) {
            if (direction == QuickBallSwipeDirection.RIGHT) {
                peakDirectionalDxValue
            } else {
                -peakDirectionalDxValue
            }
        } else {
            0f
        }
        val result = QuickBallSwipeResult(
            confirmed = confirmed,
            dx = dx,
            dy = if (confirmed) peakDyValue else 0f,
            movedBeyondTouchSlop = maxTravelDistance > touchSlop,
        )
        reset()
        return result
    }

    fun cancel(pointerId: Int? = null): Boolean {
        if (activePointerId == null) return false
        if (pointerId != null && pointerId != activePointerId) return false
        reset()
        return true
    }

    fun reset() {
        activePointerId = null
        recognized = false
        downRawX = 0f
        downRawY = 0f
        peakDirectionalDxValue = 0f
        peakDyValue = 0f
        maxTravelDistance = 0f
        samples.clear()
    }

    private fun trackDelta(
        dx: Float,
        dy: Float,
        direction: QuickBallSwipeDirection,
    ) {
        if (!dx.isFinite() || !dy.isFinite()) return
        val travel = sqrt(dx * dx + dy * dy)
        if (travel > maxTravelDistance) maxTravelDistance = travel
        val directionalDx = if (direction == QuickBallSwipeDirection.RIGHT) dx else -dx
        if (directionalDx > peakDirectionalDxValue && abs(dx) > abs(dy)) {
            peakDirectionalDxValue = directionalDx
            peakDyValue = dy
            if (directionalDx > touchSlop) recognized = true
        }
    }
}

object QuickBallOrbTapRules {
    fun isDoubleTap(
        firstUpTimeMs: Long,
        secondDownTimeMs: Long,
        firstX: Float,
        firstY: Float,
        secondX: Float,
        secondY: Float,
        timeoutMs: Long,
        slop: Float,
    ): Boolean {
        if (secondDownTimeMs < firstUpTimeMs) return false
        if (secondDownTimeMs - firstUpTimeMs > timeoutMs) return false
        val dx = secondX - firstX
        val dy = secondY - firstY
        return dx * dx + dy * dy <= slop * slop
    }
}

data class QuickBallDockTarget(
    val side: QuickBallDockSide,
    val position: QuickBallPoint,
    val fraction: QuickBallFraction,
)

data class QuickBallMinimizedTabPlacement(
    val side: QuickBallDockSide,
    val windowX: Float,
    val windowY: Float,
    val width: Float,
    val height: Float,
)

data class QuickBallExpandedPlacement(
    val windowX: Float,
    val windowY: Float,
    val width: Float,
    val height: Float,
    val scale: Float,
)

object QuickBallDockingGeometry {
    fun sideForFraction(fraction: QuickBallFraction): QuickBallDockSide =
        if (fraction.x < 0.5f) QuickBallDockSide.LEFT else QuickBallDockSide.RIGHT

    fun normalizedDockedFraction(fraction: QuickBallFraction): QuickBallFraction {
        val y = fraction.y.coerceIn(0f, 1f)
        return QuickBallFraction(
            x = if (sideForFraction(fraction) == QuickBallDockSide.LEFT) 0f else 1f,
            y = y,
        )
    }

    fun dockedFraction(
        side: QuickBallDockSide,
        positionY: Float,
        orbSize: Float,
        safeArea: QuickBallRect,
    ): QuickBallFraction {
        val rangeY = (safeArea.height - orbSize).coerceAtLeast(0f)
        val clampedY = positionY.coerceIn(
            safeArea.top,
            (safeArea.bottom - orbSize).coerceAtLeast(safeArea.top),
        )
        val fractionY = if (rangeY > 0f) (clampedY - safeArea.top) / rangeY else 0f
        return QuickBallFraction(
            x = if (side == QuickBallDockSide.LEFT) 0f else 1f,
            y = fractionY.coerceIn(0f, 1f),
        )
    }

    fun restoreDocked(
        fraction: QuickBallFraction,
        orbSize: Float,
        safeArea: QuickBallRect,
    ): QuickBallDockTarget {
        val docked = normalizedDockedFraction(fraction)
        val side = sideForFraction(docked)
        val position = QuickBallGeometry.fromFraction(docked, orbSize, safeArea)
        return QuickBallDockTarget(
            side = side,
            position = position,
            fraction = dockedFraction(side, position.y, orbSize, safeArea),
        )
    }

    fun nearestDockTarget(
        position: QuickBallPoint,
        orbSize: Float,
        safeArea: QuickBallRect,
    ): QuickBallDockTarget {
        val clamped = QuickBallGeometry.clampOrb(position, orbSize, safeArea)
        val leftX = safeArea.left
        val maxX = (safeArea.right - orbSize).coerceAtLeast(safeArea.left)
        val midpoint = leftX + (maxX - leftX) / 2f
        val side = if (clamped.x < midpoint) QuickBallDockSide.LEFT else QuickBallDockSide.RIGHT
        val targetX = if (side == QuickBallDockSide.LEFT) leftX else maxX
        val targetPosition = QuickBallPoint(targetX, clamped.y)
        return QuickBallDockTarget(
            side = side,
            position = targetPosition,
            fraction = dockedFraction(side, targetPosition.y, orbSize, safeArea),
        )
    }

    fun fitExpandedWindow(
        maxSize: QuickBallSize,
        safeArea: QuickBallRect,
        preferredSide: QuickBallDockSide,
        anchorCenterY: Float,
    ): QuickBallExpandedPlacement {
        if (maxSize.width <= 0f || maxSize.height <= 0f) {
            return QuickBallExpandedPlacement(
                windowX = safeArea.left,
                windowY = safeArea.top,
                width = 0f,
                height = 0f,
                scale = 0f,
            )
        }
        val scale = min(
            1f,
            min(safeArea.width / maxSize.width, safeArea.height / maxSize.height),
        ).coerceAtLeast(0f)
        val width = maxSize.width * scale
        val height = maxSize.height * scale
        val maxX = (safeArea.right - width).coerceAtLeast(safeArea.left)
        val maxY = (safeArea.bottom - height).coerceAtLeast(safeArea.top)
        val x = if (preferredSide == QuickBallDockSide.LEFT) safeArea.left else maxX
        val y = (anchorCenterY - height / 2f).coerceIn(safeArea.top, maxY)
        return QuickBallExpandedPlacement(
            windowX = x,
            windowY = y,
            width = width,
            height = height,
            scale = scale,
        )
    }

    fun clampExpandedWindow(
        position: QuickBallPoint,
        windowSize: QuickBallSize,
        safeArea: QuickBallRect,
    ): QuickBallPoint {
        val maxX = (safeArea.right - windowSize.width).coerceAtLeast(safeArea.left)
        val maxY = (safeArea.bottom - windowSize.height).coerceAtLeast(safeArea.top)
        return QuickBallPoint(
            x = position.x.coerceIn(safeArea.left, maxX),
            y = position.y.coerceIn(safeArea.top, maxY),
        )
    }

    fun edgeSwipeDirection(
        side: QuickBallDockSide,
        towardEdge: Boolean,
    ): QuickBallSwipeDirection = when {
        side == QuickBallDockSide.RIGHT && towardEdge -> QuickBallSwipeDirection.RIGHT
        side == QuickBallDockSide.RIGHT -> QuickBallSwipeDirection.LEFT
        towardEdge -> QuickBallSwipeDirection.LEFT
        else -> QuickBallSwipeDirection.RIGHT
    }

    fun minimizedTabPlacement(
        orbPosition: QuickBallPoint,
        orbSize: Float,
        tabWidth: Float,
        side: QuickBallDockSide,
        safeArea: QuickBallRect,
        edgeMargin: Float,
    ): QuickBallMinimizedTabPlacement {
        val tabHeight = orbSize
        val leftEdge = safeArea.left - edgeMargin
        val rightEdge = safeArea.right + edgeMargin
        val x = if (side == QuickBallDockSide.LEFT) leftEdge else rightEdge - tabWidth
        val maxY = (safeArea.bottom - tabHeight).coerceAtLeast(safeArea.top)
        val y = orbPosition.y.coerceIn(safeArea.top, maxY)
        return QuickBallMinimizedTabPlacement(
            side = side,
            windowX = x,
            windowY = y,
            width = tabWidth,
            height = tabHeight,
        )
    }
}
