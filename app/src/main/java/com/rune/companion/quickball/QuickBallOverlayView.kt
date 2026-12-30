package com.rune.companion.quickball

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import com.rune.companion.R
import kotlin.math.min

class QuickBallOverlayView(
    context: Context,
    private val actions: Actions,
) : FrameLayout(context) {
    interface Actions {
        fun onOrbPressed(downTime: Long)
        fun onOrbDragStart()
        fun onOrbDrag(dx: Float, dy: Float)
        fun onOrbDragEnd()
        fun onOrbTap()
        fun onOrbMinimizeRequested()
        fun onOrbRestoreRequested()
    }

    private val density = resources.displayMetrics.density

    val orbSizePx: Float = OrbSizeDp * density
    val minimizedTabWidthPx: Float = MinimizedTabWidthDp * density
    val menuGapPx: Float = MenuGapDp * density

    private val abyssColor = ContextCompat.getColor(context, R.color.rune_abyss)
    private val midnightColor = ContextCompat.getColor(context, R.color.rune_midnight)
    private val violetColor = ContextCompat.getColor(context, R.color.rune_violet)
    private val cyanColor = ContextCompat.getColor(context, R.color.rune_cyan)

    private val orbView = OrbView(context)
    private var menuOpen = false

    init {
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        addView(
            orbView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )
    }

    fun setMenuOpen(menuOpen: Boolean) {
        this.menuOpen = menuOpen
        updateAccessibilityDescription()
    }

    fun setMinimized(minimized: Boolean, side: QuickBallDockSide) {
        orbView.setMinimized(minimized, side)
        updateAccessibilityDescription()
    }

    fun setDockSide(side: QuickBallDockSide) {
        orbView.setDockSide(side)
    }

    private fun updateAccessibilityDescription() {
        orbView.contentDescription = if (orbView.isMinimized) {
            context.getString(R.string.quick_ball_accessibility_minimized)
        } else {
            context.getString(
                if (menuOpen) {
                    R.string.quick_ball_accessibility_menu_open
                } else {
                    R.string.quick_ball_accessibility_label
                },
            )
        }
    }

    private inner class OrbView(context: Context) : View(context) {
        private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
        private val doubleTapTimeoutMs = ViewConfiguration.getDoubleTapTimeout().toLong()
        private val doubleTapSlop = touchSlop * 2f
        private val ringWidth = 2f * density
        private val tabHandleWidth = TabHandleWidthDp * density
        private val tabHandleHeight = TabHandleHeightDp * density
        private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = ringWidth
            color = violetColor
        }
        private val glowRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f * density
            color = Color.argb(
                0x88,
                Color.red(cyanColor),
                Color.green(cyanColor),
                Color.blue(cyanColor),
            )
        }
        private val diamondPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = cyanColor
        }
        private val innerDiamondPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = abyssColor
        }
        private val pressedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(0x30, 0xFF, 0xFF, 0xFF)
        }
        private val tabFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = midnightColor
        }
        private val tabRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = ringWidth
            color = violetColor
        }
        private val diamondPath = Path()
        private val innerDiamondPath = Path()
        private val tabRect = RectF()
        private val swipeRecognizer = QuickBallEdgeSwipeRecognizer(touchSlop.toFloat())

        private var dockSide = QuickBallDockSide.RIGHT
        private var minimizedSide = QuickBallDockSide.RIGHT
        private var activePointerId: Int? = null
        private var downRawX = 0f
        private var downRawY = 0f
        private var dragging = false
        private var pressed = false
        private var movedBeyondSlop = false
        private var doubleTapCandidate = false
        private var hasLastTap = false
        private var lastTapUpTimeMs = 0L
        private var lastTapX = 0f
        private var lastTapY = 0f
        private var pendingSingleTap: Runnable? = null

        var isMinimized: Boolean = false
            private set

        init {
            isClickable = true
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            contentDescription = context.getString(R.string.quick_ball_accessibility_label)
        }

        fun setDockSide(side: QuickBallDockSide) {
            if (dockSide != side) {
                dockSide = side
                invalidate()
            }
        }

        fun setMinimized(minimized: Boolean, side: QuickBallDockSide) {
            if (isMinimized == minimized && minimizedSide == side) return
            swipeRecognizer.cancel()
            cancelPendingSingleTap()
            hasLastTap = false
            doubleTapCandidate = false
            activePointerId = null
            isMinimized = minimized
            minimizedSide = side
            if (minimized) {
                dockSide = side
            }
            dragging = false
            pressed = false
            invalidate()
        }

        override fun onDetachedFromWindow() {
            cancelPendingSingleTap()
            swipeRecognizer.cancel()
            super.onDetachedFromWindow()
        }

        override fun onDraw(canvas: Canvas) {
            if (isMinimized) {
                drawMinimizedTab(canvas)
            } else {
                drawOrb(canvas)
            }
        }

        private fun drawOrb(canvas: Canvas) {
            val centerX = width / 2f
            val centerY = height / 2f
            val radius = minOf(width, height) / 2f - ringWidth / 2f
            if (radius <= 0f) return

            corePaint.shader = RadialGradient(
                centerX,
                centerY,
                radius,
                intArrayOf(midnightColor, abyssColor),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(centerX, centerY, radius, corePaint)
            if (pressed) {
                canvas.drawCircle(centerX, centerY, radius, pressedPaint)
            }
            canvas.drawCircle(centerX, centerY, radius, ringPaint)
            canvas.drawCircle(centerX, centerY, radius * 0.68f, glowRingPaint)

            val diamondRadius = radius * 0.36f
            buildDiamond(diamondPath, centerX, centerY, diamondRadius)
            canvas.drawPath(diamondPath, diamondPaint)

            buildDiamond(innerDiamondPath, centerX, centerY, diamondRadius * 0.42f)
            canvas.drawPath(innerDiamondPath, innerDiamondPaint)
        }

        private fun drawMinimizedTab(canvas: Canvas) {
            val handleWidth = min(tabHandleWidth, width.toFloat())
            val handleHeight = min(tabHandleHeight, height.toFloat())
            if (handleWidth <= 0f || handleHeight <= 0f) return

            val left = if (minimizedSide == QuickBallDockSide.LEFT) {
                0f
            } else {
                width - handleWidth
            }
            val top = (height - handleHeight) / 2f
            val inset = ringWidth / 2f
            tabRect.set(
                left + inset,
                top + inset,
                left + handleWidth - inset,
                top + handleHeight - inset,
            )
            val radius = handleWidth / 2f
            canvas.drawRoundRect(tabRect, radius, radius, tabFillPaint)
            if (pressed) {
                canvas.drawRoundRect(tabRect, radius, radius, pressedPaint)
            }
            canvas.drawRoundRect(tabRect, radius, radius, tabRingPaint)

            val centerX = left + handleWidth / 2f
            val centerY = height / 2f
            val diamondRadius = handleWidth * 0.28f
            buildDiamond(diamondPath, centerX, centerY, diamondRadius)
            canvas.drawPath(diamondPath, diamondPaint)
            buildDiamond(innerDiamondPath, centerX, centerY, diamondRadius * 0.44f)
            canvas.drawPath(innerDiamondPath, innerDiamondPaint)
        }

        private fun buildDiamond(
            path: Path,
            centerX: Float,
            centerY: Float,
            radius: Float,
        ) {
            path.reset()
            path.moveTo(centerX, centerY - radius)
            path.lineTo(centerX + radius, centerY)
            path.lineTo(centerX, centerY + radius)
            path.lineTo(centerX - radius, centerY)
            path.close()
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            return if (isMinimized) {
                handleMinimizedTouch(event)
            } else {
                handleOrbTouch(event)
            }
        }

        private fun handleOrbTouch(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    val pointerIndex = event.actionIndex
                    val pointerId = event.getPointerId(pointerIndex)
                    activePointerId = pointerId
                    downRawX = rawX(event, pointerIndex)
                    downRawY = rawY(event, pointerIndex)
                    dragging = false
                    movedBeyondSlop = false
                    pressed = true
                    invalidate()
                    doubleTapCandidate = hasLastTap &&
                        QuickBallOrbTapRules.isDoubleTap(
                            firstUpTimeMs = lastTapUpTimeMs,
                            secondDownTimeMs = event.downTime,
                            firstX = lastTapX,
                            firstY = lastTapY,
                            secondX = downRawX,
                            secondY = downRawY,
                            timeoutMs = doubleTapTimeoutMs,
                            slop = doubleTapSlop,
                        )
                    if (doubleTapCandidate) {
                        hasLastTap = false
                        cancelPendingSingleTap()
                    }
                    actions.onOrbPressed(event.downTime)
                    return true
                }

                MotionEvent.ACTION_MOVE -> {
                    val pointerId = activePointerId ?: return true
                    val pointerIndex = event.findPointerIndex(pointerId)
                    if (pointerIndex < 0) {
                        cancelOrbGesture()
                        return true
                    }
                    val dx = rawX(event, pointerIndex) - downRawX
                    val dy = rawY(event, pointerIndex) - downRawY
                    if (!movedBeyondSlop && dx * dx + dy * dy > touchSlop * touchSlop) {
                        movedBeyondSlop = true
                        pressed = false
                        invalidate()
                    }
                    if (movedBeyondSlop && !dragging) {
                        doubleTapCandidate = false
                        cancelPendingSingleTap()
                        hasLastTap = false
                        dragging = true
                        actions.onOrbDragStart()
                    }
                    if (dragging) {
                        actions.onOrbDrag(dx, dy)
                    }
                    return true
                }

                MotionEvent.ACTION_UP -> {
                    val pointerId = activePointerId ?: return true
                    val pointerIndex = event.actionIndex
                    if (event.getPointerId(pointerIndex) != pointerId) {
                        cancelOrbGesture()
                        return true
                    }
                    val rawX = rawX(event, pointerIndex)
                    val rawY = rawY(event, pointerIndex)
                    val dx = rawX - downRawX
                    val dy = rawY - downRawY
                    if (dx * dx + dy * dy > touchSlop * touchSlop) {
                        movedBeyondSlop = true
                    }
                    val wasDragging = dragging
                    val wasDoubleTap = doubleTapCandidate && !wasDragging && !movedBeyondSlop
                    dragging = false
                    pressed = false
                    activePointerId = null
                    doubleTapCandidate = false
                    invalidate()
                    when {
                        wasDragging -> actions.onOrbDragEnd()

                        wasDoubleTap -> {
                            hasLastTap = false
                            cancelPendingSingleTap()
                            actions.onOrbMinimizeRequested()
                        }

                        !movedBeyondSlop -> registerCleanTap(event.eventTime, rawX, rawY)
                    }
                    return true
                }

                MotionEvent.ACTION_CANCEL -> {
                    cancelOrbGesture()
                    return true
                }

                MotionEvent.ACTION_POINTER_UP -> {
                    val pointerIndex = event.actionIndex
                    if (event.getPointerId(pointerIndex) == activePointerId) {
                        cancelOrbGesture()
                    }
                    return true
                }

                MotionEvent.ACTION_POINTER_DOWN -> return true
            }
            return super.onTouchEvent(event)
        }

        private fun registerCleanTap(upTimeMs: Long, x: Float, y: Float) {
            cancelPendingSingleTap()
            hasLastTap = true
            lastTapUpTimeMs = upTimeMs
            lastTapX = x
            lastTapY = y
            val runnable = Runnable {
                pendingSingleTap = null
                hasLastTap = false
                if (!isMinimized) actions.onOrbTap()
            }
            pendingSingleTap = runnable
            postDelayed(runnable, doubleTapTimeoutMs)
        }

        private fun cancelPendingSingleTap() {
            pendingSingleTap?.let { removeCallbacks(it) }
            pendingSingleTap = null
        }

        private fun handleMinimizedTouch(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    val pointerIndex = event.actionIndex
                    val pointerId = event.getPointerId(pointerIndex)
                    activePointerId = pointerId
                    downRawX = rawX(event, pointerIndex)
                    downRawY = rawY(event, pointerIndex)
                    dragging = false
                    movedBeyondSlop = false
                    pressed = true
                    invalidate()
                    swipeRecognizer.onDown(pointerId, downRawX, downRawY)
                    actions.onOrbPressed(event.downTime)
                    return true
                }

                MotionEvent.ACTION_MOVE -> {
                    val pointerId = activePointerId ?: return true
                    val pointerIndex = event.findPointerIndex(pointerId)
                    if (pointerIndex < 0) {
                        cancelMinimizedGesture()
                        return true
                    }
                    val rawX = rawX(event, pointerIndex)
                    val rawY = rawY(event, pointerIndex)
                    val dx = rawX - downRawX
                    val dy = rawY - downRawY
                    if (!swipeRecognizer.isRecognized) {
                        swipeRecognizer.onMove(
                            pointerId,
                            rawX,
                            rawY,
                            QuickBallDockingGeometry.edgeSwipeDirection(
                                side = minimizedSide,
                                towardEdge = false,
                            ),
                        )
                    }
                    if (swipeRecognizer.isRecognized) {
                        if (pressed) {
                            pressed = false
                            invalidate()
                        }
                        return true
                    }
                    if (!movedBeyondSlop && dx * dx + dy * dy > touchSlop * touchSlop) {
                        movedBeyondSlop = true
                    }
                    if (movedBeyondSlop && !dragging) {
                        swipeRecognizer.cancel(pointerId)
                        pressed = false
                        dragging = true
                        invalidate()
                        actions.onOrbDragStart()
                    }
                    if (dragging) {
                        actions.onOrbDrag(dx, dy)
                    }
                    return true
                }

                MotionEvent.ACTION_UP -> {
                    val pointerId = activePointerId ?: return true
                    val pointerIndex = event.actionIndex
                    if (event.getPointerId(pointerIndex) != pointerId) {
                        cancelMinimizedGesture()
                        return true
                    }
                    val rawX = rawX(event, pointerIndex)
                    val rawY = rawY(event, pointerIndex)
                    val dx = rawX - downRawX
                    val dy = rawY - downRawY
                    val result = swipeRecognizer.onUp(
                        pointerId,
                        rawX,
                        rawY,
                        QuickBallDockingGeometry.edgeSwipeDirection(
                            side = minimizedSide,
                            towardEdge = false,
                        ),
                    )
                    val wasDragging = dragging
                    activePointerId = null
                    dragging = false
                    movedBeyondSlop = false
                    pressed = false
                    invalidate()
                    when {
                        result.confirmed -> actions.onOrbRestoreRequested()
                        wasDragging -> actions.onOrbDragEnd()
                        dx * dx + dy * dy <= touchSlop * touchSlop -> performClick()
                    }
                    return true
                }

                MotionEvent.ACTION_CANCEL -> {
                    cancelMinimizedGesture()
                    return true
                }

                MotionEvent.ACTION_POINTER_UP -> {
                    val pointerIndex = event.actionIndex
                    if (event.getPointerId(pointerIndex) == activePointerId) {
                        cancelMinimizedGesture()
                    }
                    return true
                }

                MotionEvent.ACTION_POINTER_DOWN -> return true
            }
            return super.onTouchEvent(event)
        }

        private fun cancelOrbGesture() {
            val wasDragging = dragging
            activePointerId = null
            doubleTapCandidate = false
            dragging = false
            movedBeyondSlop = false
            pressed = false
            invalidate()
            if (wasDragging) actions.onOrbDragEnd()
        }

        private fun cancelMinimizedGesture() {
            val wasDragging = dragging
            swipeRecognizer.cancel()
            activePointerId = null
            dragging = false
            movedBeyondSlop = false
            pressed = false
            invalidate()
            if (wasDragging) actions.onOrbDragEnd()
        }

        private fun rawX(event: MotionEvent, pointerIndex: Int): Float =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.getRawX(pointerIndex)
            } else {
                event.rawX + (event.getX(pointerIndex) - event.getX(0))
            }

        private fun rawY(event: MotionEvent, pointerIndex: Int): Float =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.getRawY(pointerIndex)
            } else {
                event.rawY + (event.getY(pointerIndex) - event.getY(0))
            }

        override fun performClick(): Boolean {
            super.performClick()
            if (isMinimized) {
                actions.onOrbTap()
            } else {
                hasLastTap = false
                cancelPendingSingleTap()
                val runnable = Runnable {
                    pendingSingleTap = null
                    if (!isMinimized) actions.onOrbTap()
                }
                pendingSingleTap = runnable
                postDelayed(runnable, doubleTapTimeoutMs)
            }
            return true
        }
    }

    private companion object {
        const val OrbSizeDp = 56f
        const val MinimizedTabWidthDp = 24f
        const val TabHandleWidthDp = 14f
        const val TabHandleHeightDp = 40f
        const val MenuGapDp = 8f
    }
}
