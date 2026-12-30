package com.rune.companion.quickball

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeProvider
import android.widget.Button
import androidx.core.content.ContextCompat
import com.rune.companion.R
import com.rune.companion.ui.character.RuneAnchors
import com.rune.companion.ui.character.RuneCharacterLayerLayout
import com.rune.companion.ui.character.RuneIdleMotion
import com.rune.companion.ui.character.RuneProductionLayer
import com.rune.companion.ui.character.RuneStageSpec
import com.rune.companion.ui.character.expressionAlphaForBlink
import kotlin.math.roundToInt

class QuickBallWheelView(
    context: Context,
    private val orbSizePx: Float,
    side: QuickBallDockSide,
    private val actions: Actions,
) : View(context) {
    interface Actions {
        fun onActionSelected(action: QuickBallAction)
        fun onActionUnavailable(action: QuickBallAction)
        fun onCloseRequested()
        fun onOutsideTouch(downTime: Long)
        fun onMenuDragStart()
        fun onMenuDrag(dx: Float, dy: Float)
        fun onMenuDragEnd(dx: Float, dy: Float)
        fun onMenuDragCancelled()
        fun onTransitionProgress(progress: Float)
        fun onRevealFinished()
        fun onCollapseFinished()
    }

    private enum class TransitionMode {
        NONE,
        REVEAL,
        COLLAPSE,
    }

    private val density = resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val gestureLockDistance = maxOf(touchSlop * 1.5f, 12f * density)
    private val iconDrawables: List<Drawable> = QuickBallAction.wheelOrder.map { action ->
        ContextCompat.getDrawable(context, action.iconRes)!!.mutate()
    }

    private val abyssColor = ContextCompat.getColor(context, R.color.rune_abyss)
    private val midnightColor = ContextCompat.getColor(context, R.color.rune_midnight)
    private val violetColor = ContextCompat.getColor(context, R.color.rune_violet)
    private val legacyCyanColor = ContextCompat.getColor(context, R.color.rune_cyan)

    private val voidNavy = Color.rgb(9, 13, 31)
    private val mysticIndigo = Color.rgb(23, 27, 56)
    private val arcaneViolet = Color.rgb(112, 71, 200)
    private val cyberCyan = Color.rgb(0, 217, 245)
    private val etherealLilac = Color.rgb(167, 139, 250)
    private val lunarSilver = Color.rgb(217, 231, 245)

    private val ringWidth = 2f * density
    private val orbCorePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val orbRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = ringWidth
        color = violetColor
    }
    private val orbGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
        color = Color.argb(0x88, Color.red(legacyCyanColor), Color.green(legacyCyanColor), Color.blue(legacyCyanColor))
    }
    private val orbDiamondPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = legacyCyanColor
    }
    private val orbInnerDiamondPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = abyssColor
    }
    private val orbDiamondPath = Path()
    private val orbInnerDiamondPath = Path()

    private val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val iconFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val iconStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val characterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isFilterBitmap = true
    }
    private val placeholderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f * density
        color = etherealLilac
    }
    private val characterRect = RectF()
    private val hoverSourceRect = Rect()
    private val characterAnchors = RuneAnchors()

    private var productionLayers: QuickBallProductionLayers? = null
    private var characterFrames: List<Bitmap> = emptyList()
    private var fallbackCharacterBitmap: Bitmap? = null
    private var availableActions: Set<QuickBallAction> = QuickBallAction.wheelOrder.toSet()
    private var slotPages: List<List<QuickBallAction>> =
        QuickBallSlotRules.pagesFromFlat(QuickBallAction.wheelOrder)
    private var enabledActions: List<QuickBallAction> = QuickBallAction.wheelOrder
    private var dockSide = side

    private var rotationDegrees = 0f
    private var rotationAtRotateStart = 0f
    private var snapActive = false
    private var snapStartRotation = 0f
    private var snapTargetRaw = 0f
    private var snapElapsedMs = 0f

    private var gestureMode = QuickBallWheelGestureMode.NONE
    private var downX = 0f
    private var downY = 0f
    private var downRawX = 0f
    private var downRawY = 0f
    private var pendingZone = QuickBallWheelTouchZone.MENU_MOVE
    private var pendingActionIndex: Int? = null
    private var previousPointerAngle = 0f
    private var activePointerId: Int? = null
    private var movedBeyondSlop = false

    private var revealed = false
    private var interactive = false
    private var transitionMode = TransitionMode.NONE
    private var transitionProgress = 1f
    private var transitionOrbRelX = 0f
    private var transitionOrbRelY = 0f
    private var characterIdleElapsedMs = QuickBallIdleAnimation.START_ELAPSED_MS

    private var frameScheduled = false
    private var lastFrameTimeMs = 0L

    private val frameRunnable = Runnable { doFrame() }

    private val accessibilityManager =
        context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    private val viewLocationOnScreen = IntArray(2)
    private var accessibilityFocusedVirtualId = QuickBallWheelAccessibility.NO_VIRTUAL_ID
    private var hoveredVirtualId = QuickBallWheelAccessibility.NO_VIRTUAL_ID

    private val accessibilityNodeProvider = object : AccessibilityNodeProvider() {
        override fun createAccessibilityNodeInfo(virtualViewId: Int): AccessibilityNodeInfo? {
            if (virtualViewId == HOST_VIEW_ID) return createHostAccessibilityNodeInfo()
            val actionIndex = QuickBallWheelAccessibility.actionIndexForVirtualId(virtualViewId)
                ?: return null
            return createActionAccessibilityNodeInfo(actionIndex)
        }

        override fun performAction(
            virtualViewId: Int,
            action: Int,
            arguments: Bundle?,
        ): Boolean {
            val actionIndex = QuickBallWheelAccessibility.actionIndexForVirtualId(virtualViewId)
                ?: return false
            if (!isActionAccessible(actionIndex)) return false
            return when (action) {
                AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS -> {
                    focusAccessibilityAction(virtualViewId)
                    true
                }

                AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS -> {
                    clearAccessibilityFocus(virtualViewId)
                }

                AccessibilityNodeInfo.ACTION_CLICK -> clickAccessibilityAction(
                    virtualViewId = virtualViewId,
                    actionIndex = actionIndex,
                )

                else -> false
            }
        }

        override fun findFocus(focus: Int): AccessibilityNodeInfo? {
            if (focus != AccessibilityNodeInfo.FOCUS_ACCESSIBILITY) return null
            val virtualViewId = accessibilityFocusedVirtualId
            val actionIndex = QuickBallWheelAccessibility.actionIndexForVirtualId(virtualViewId)
                ?: return null
            if (!isActionAccessible(actionIndex)) return null
            return createActionAccessibilityNodeInfo(actionIndex)
        }
    }

    init {
        setBackgroundColor(Color.TRANSPARENT)
        contentDescription = context.getString(R.string.quick_ball_wheel_accessibility_label)
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        setAccessibilityDelegate(object : View.AccessibilityDelegate() {
            override fun getAccessibilityNodeProvider(host: View): AccessibilityNodeProvider =
                accessibilityNodeProvider
        })
    }

    fun setCharacter(character: QuickBallCharacter?) {
        productionLayers = character?.production
        characterFrames = character?.frames.orEmpty()
        fallbackCharacterBitmap = character?.fallbackBitmap
        invalidate()
    }

    fun setAvailableActions(actions: Set<QuickBallAction>) {
        if (availableActions == actions) return
        availableActions = actions
        invalidate()
        notifyWheelAccessibilityChanged()
    }

    fun setSlots(slots: List<List<QuickBallAction>>) {
        val sanitized = QuickBallSlotRules.sanitizeSlots(slots)
        if (slotPages == sanitized) return
        slotPages = sanitized
        enabledActions = QuickBallSlotRules.allAssigned(sanitized)
        snapActive = false
        rotationDegrees = QuickBallWheelGeometry.snapRotationForSlots(rotationDegrees, slotPages)
        invalidate()
        notifyWheelAccessibilityChanged()
    }

    fun setEnabledActions(actions: List<QuickBallAction>) {
        setSlots(QuickBallSlotRules.pagesFromFlat(actions))
    }

    private fun canRotate(): Boolean = QuickBallWheelGeometry.canRotatePages(slotPages.size)

    fun setDockSide(side: QuickBallDockSide) {
        if (dockSide != side) {
            dockSide = side
            invalidate()
            notifyWheelAccessibilityChanged()
        }
    }

    fun reveal(orbRelativeX: Float, orbRelativeY: Float) {
        transitionOrbRelX = orbRelativeX
        transitionOrbRelY = orbRelativeY
        transitionProgress = 0f
        transitionMode = TransitionMode.REVEAL
        rotationDegrees = 0f
        snapActive = false
        activePointerId = null
        movedBeyondSlop = false
        gestureMode = QuickBallWheelGestureMode.NONE
        interactive = false
        revealed = true
        characterIdleElapsedMs = QuickBallIdleAnimation.START_ELAPSED_MS
        invalidate()
        scheduleFrame()
        notifyWheelAccessibilityChanged()
    }

    fun collapse(orbRelativeX: Float, orbRelativeY: Float) {
        transitionOrbRelX = orbRelativeX
        transitionOrbRelY = orbRelativeY
        transitionMode = TransitionMode.COLLAPSE
        snapActive = false
        interactive = false
        activePointerId = null
        movedBeyondSlop = false
        gestureMode = QuickBallWheelGestureMode.NONE
        invalidate()
        scheduleFrame()
        notifyWheelAccessibilityChanged()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (revealed) scheduleFrame()
        notifyWheelAccessibilityChanged()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(frameRunnable)
        frameScheduled = false
        lastFrameTimeMs = 0L
        interactive = false
        accessibilityFocusedVirtualId = QuickBallWheelAccessibility.NO_VIRTUAL_ID
        hoveredVirtualId = QuickBallWheelAccessibility.NO_VIRTUAL_ID
        super.onDetachedFromWindow()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE) {
            lastFrameTimeMs = 0L
            if (revealed) scheduleFrame()
        } else {
            removeCallbacks(frameRunnable)
            frameScheduled = false
            lastFrameTimeMs = 0L
        }
        if (revealed) notifyWheelAccessibilityChanged()
    }

    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        super.onSizeChanged(width, height, oldWidth, oldHeight)
        if (revealed) notifyWheelAccessibilityChanged()
    }

    override fun dispatchHoverEvent(event: MotionEvent): Boolean {
        if (!accessibilityManager.isEnabled || !accessibilityManager.isTouchExplorationEnabled) {
            return super.dispatchHoverEvent(event)
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_HOVER_ENTER,
            MotionEvent.ACTION_HOVER_MOVE -> updateHoveredAccessibilityAction(event.x, event.y)

            MotionEvent.ACTION_HOVER_EXIT -> updateHoveredAccessibilityAction(null, null)
            else -> Unit
        }
        return true
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_OUTSIDE) {
            actions.onOutsideTouch(event.downTime)
            return true
        }
        return super.dispatchTouchEvent(event)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!revealed || transitionMode != TransitionMode.NONE || !interactive) {
            return true
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> handleDown(event)
            MotionEvent.ACTION_MOVE -> handleMove(event)
            MotionEvent.ACTION_UP -> handleUp(event)
            MotionEvent.ACTION_CANCEL -> handleCancel()
            MotionEvent.ACTION_POINTER_UP -> handlePointerUp(event)
            MotionEvent.ACTION_POINTER_DOWN -> Unit
        }
        return true
    }

    private fun handleDown(event: MotionEvent) {
        if (snapActive) {
            rotationDegrees = QuickBallWheelGeometry.normalizeAngle(snapTargetRaw)
            snapActive = false
            invalidate()
        }
        val pointerIndex = event.actionIndex
        val pointerId = event.getPointerId(pointerIndex)
        val rawDownX = rawX(event, pointerIndex)
        val rawDownY = rawY(event, pointerIndex)
        downX = event.getX(pointerIndex)
        downY = event.getY(pointerIndex)
        downRawX = rawDownX
        downRawY = rawDownY
        activePointerId = pointerId
        movedBeyondSlop = false
        val unit = unitSize()
        val centerX = semicircleCenterX(unit)
        val centerY = height / 2f
        previousPointerAngle = QuickBallWheelGeometry.pointerAngle(
            centerX,
            centerY,
            downX,
            downY,
        )
        val hit = QuickBallWheelGeometry.hitTestForSlots(
            x = downX,
            y = downY,
            centerX = centerX,
            centerY = centerY,
            side = dockSide,
            rotationDegrees = rotationDegrees,
            centerRadius = QuickBallWheelGeometry.CENTER_ZONE_DP * unit,
            wheelRadius = QuickBallWheelGeometry.WHEEL_RADIUS_DP * unit,
            iconRadius = QuickBallWheelGeometry.ICON_RADIUS_DP * unit,
            slots = slotPages,
        )
        pendingZone = hit.zone
        pendingActionIndex = hit.actionIndex
        gestureMode = QuickBallWheelGestureMode.PENDING
    }

    private fun handleMove(event: MotionEvent) {
        val pointerId = activePointerId ?: return
        val pointerIndex = event.findPointerIndex(pointerId)
        if (pointerIndex < 0) {
            handleCancelledGesture()
            return
        }
        val rawX = rawX(event, pointerIndex)
        val rawY = rawY(event, pointerIndex)
        val rawDx = rawX - downRawX
        val rawDy = rawY - downRawY
        if (QuickBallWheelGestureRules.exceedsSlop(rawDx, rawDy, touchSlop.toFloat())) {
            movedBeyondSlop = true
        }

        if (gestureMode == QuickBallWheelGestureMode.PENDING) {
            val detected = QuickBallWheelGestureRules.dragModeFor(
                zone = if (canRotate()) pendingZone else QuickBallWheelTouchZone.MENU_MOVE,
                dx = rawDx,
                dy = rawDy,
                touchSlop = gestureLockDistance,
                side = dockSide,
            ) ?: return
            gestureMode = detected
            when (detected) {
                QuickBallWheelGestureMode.MENU_DRAG -> actions.onMenuDragStart()
                QuickBallWheelGestureMode.ROTATE -> {
                    rotationAtRotateStart = rotationDegrees
                    val unit = unitSize()
                    previousPointerAngle = QuickBallWheelGeometry.pointerAngle(
                        semicircleCenterX(unit),
                        height / 2f,
                        event.getX(pointerIndex),
                        event.getY(pointerIndex),
                    )
                }
                else -> Unit
            }
        }

        when (gestureMode) {
            QuickBallWheelGestureMode.MENU_DRAG -> actions.onMenuDrag(rawDx, rawDy)

            QuickBallWheelGestureMode.ROTATE -> {
                val unit = unitSize()
                val currentAngle = QuickBallWheelGeometry.pointerAngle(
                    semicircleCenterX(unit),
                    height / 2f,
                    event.getX(pointerIndex),
                    event.getY(pointerIndex),
                )
                rotationDegrees = QuickBallWheelGeometry.rotateByDrag(
                    currentRotationDegrees = rotationDegrees,
                    previousPointerAngleDegrees = previousPointerAngle,
                    currentPointerAngleDegrees = currentAngle,
                )
                previousPointerAngle = currentAngle
                invalidate()
            }

            else -> Unit
        }
    }

    private fun handleUp(event: MotionEvent) {
        val pointerId = activePointerId ?: return
        val pointerIndex = event.actionIndex
        if (event.getPointerId(pointerIndex) != pointerId) {
            handleCancelledGesture()
            return
        }
        val rawX = rawX(event, pointerIndex)
        val rawY = rawY(event, pointerIndex)
        val rawDx = rawX - downRawX
        val rawDy = rawY - downRawY
        if (QuickBallWheelGestureRules.exceedsSlop(rawDx, rawDy, touchSlop.toFloat())) {
            movedBeyondSlop = true
        }
        val currentMode = gestureMode
        val zone = pendingZone
        val actionIndex = pendingActionIndex
        val moved = movedBeyondSlop
        activePointerId = null
        movedBeyondSlop = false
        gestureMode = QuickBallWheelGestureMode.NONE
        pendingActionIndex = null

        when {
            currentMode == QuickBallWheelGestureMode.MENU_DRAG -> {
                actions.onMenuDragEnd(rawDx, rawDy)
                notifyWheelAccessibilityChanged()
            }

            currentMode == QuickBallWheelGestureMode.ROTATE -> startSnapRotation()

            else -> {
                val tapResult = QuickBallWheelGestureRules.tapResult(
                    zone = zone,
                    actionIndex = actionIndex,
                    movedBeyondSlop = moved,
                )
                when (tapResult) {
                    QuickBallWheelTapResult.EXECUTE_ACTION -> {
                        val action = actionIndex
                            ?.let { enabledActions.getOrNull(it) }
                        if (action != null) {
                            if (action in availableActions) {
                                actions.onActionSelected(action)
                            } else {
                                actions.onActionUnavailable(action)
                            }
                        }
                    }

                    QuickBallWheelTapResult.CLOSE_MENU -> actions.onCloseRequested()
                    QuickBallWheelTapResult.NONE -> Unit
                }
            }
        }
    }

    private fun handlePointerUp(event: MotionEvent) {
        val pointerIndex = event.actionIndex
        val pointerId = event.getPointerId(pointerIndex)
        if (pointerId == activePointerId) {
            handleCancelledGesture()
        }
    }

    private fun handleCancel() {
        handleCancelledGesture()
    }

    private fun handleCancelledGesture() {
        activePointerId = null
        movedBeyondSlop = false
        when (gestureMode) {
            QuickBallWheelGestureMode.MENU_DRAG -> {
                actions.onMenuDragCancelled()
                notifyWheelAccessibilityChanged()
            }

            QuickBallWheelGestureMode.ROTATE -> startSnapRotation()
            else -> Unit
        }
        gestureMode = QuickBallWheelGestureMode.NONE
        pendingActionIndex = null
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

    private fun startSnapRotation() {
        if (!canRotate()) {
            rotationDegrees = 0f
            invalidate()
            return
        }
        val targetRaw = QuickBallWheelGeometry.swipeTargetRotation(
            rotationAtGestureStartDegrees = rotationAtRotateStart,
            currentRotationDegrees = rotationDegrees,
            slots = slotPages,
        )
        snapStartRotation = rotationDegrees
        snapTargetRaw = targetRaw
        snapElapsedMs = 0f
        snapActive = true
        scheduleFrame()
    }

    private fun scheduleFrame() {
        if (
            frameScheduled ||
            !isAttachedToWindow ||
            windowVisibility != VISIBLE ||
            !isShown
        ) {
            return
        }
        frameScheduled = true
        postOnAnimation(frameRunnable)
    }

    private fun doFrame() {
        frameScheduled = false
        if (!isAttachedToWindow || windowVisibility != VISIBLE || !isShown) {
            lastFrameTimeMs = 0L
            return
        }
        val now = SystemClock.uptimeMillis()
        val rawDeltaMs = if (lastFrameTimeMs == 0L) {
            0L
        } else {
            (now - lastFrameTimeMs).coerceAtMost(MAX_IDLE_FRAME_STEP_MS)
        }
        val deltaMs = rawDeltaMs.coerceAtMost(MAX_TRANSITION_FRAME_STEP_MS).toFloat()
        lastFrameTimeMs = now
        var needsAnotherFrame = false

        if (transitionMode != TransitionMode.NONE) {
            val duration = when (transitionMode) {
                TransitionMode.REVEAL -> EXPAND_DURATION_MS
                TransitionMode.COLLAPSE -> COLLAPSE_DURATION_MS
                TransitionMode.NONE -> 1f
            }
            val step = deltaMs / duration
            transitionProgress = when (transitionMode) {
                TransitionMode.REVEAL -> (transitionProgress + step).coerceAtMost(1f)
                TransitionMode.COLLAPSE -> (transitionProgress - step).coerceAtLeast(0f)
                TransitionMode.NONE -> transitionProgress
            }
            actions.onTransitionProgress(transitionProgress)
            invalidate()
            when {
                transitionMode == TransitionMode.REVEAL && transitionProgress >= 1f -> {
                    transitionMode = TransitionMode.NONE
                    interactive = true
                    characterIdleElapsedMs = QuickBallIdleAnimation.START_ELAPSED_MS
                    actions.onRevealFinished()
                    notifyWheelAccessibilityChanged()
                    needsAnotherFrame = true
                }

                transitionMode == TransitionMode.COLLAPSE && transitionProgress <= 0f -> {
                    transitionMode = TransitionMode.NONE
                    revealed = false
                    interactive = false
                    invalidate()
                    actions.onCollapseFinished()
                    lastFrameTimeMs = 0L
                    return
                }

                else -> needsAnotherFrame = true
            }
        }

        if (snapActive && transitionMode == TransitionMode.NONE) {
            snapElapsedMs += deltaMs
            val progress = (snapElapsedMs / SNAP_DURATION_MS).coerceIn(0f, 1f)
            val eased = 1f - (1f - progress) * (1f - progress) * (1f - progress)
            rotationDegrees = QuickBallWheelGeometry.normalizeAngle(
                snapStartRotation + (snapTargetRaw - snapStartRotation) * eased,
            )
            invalidate()
            if (progress >= 1f) {
                rotationDegrees = QuickBallWheelGeometry.normalizeAngle(snapTargetRaw)
                snapActive = false
                notifyWheelAccessibilityChanged()
            } else {
                needsAnotherFrame = true
            }
        }

        val characterAnimationActive = QuickBallIdleAnimation.shouldRun(
            revealed = revealed,
            interactive = interactive,
            transitionInProgress = transitionMode != TransitionMode.NONE,
            windowVisible = isAttachedToWindow && windowVisibility == VISIBLE && isShown,
            attached = isAttachedToWindow,
        )
        if (characterAnimationActive) {
            characterIdleElapsedMs = QuickBallIdleAnimation.advanceElapsedMs(
                elapsedMs = characterIdleElapsedMs,
                deltaMs = rawDeltaMs,
                active = true,
            )
            needsAnotherFrame = true
            invalidate()
        }

        if (needsAnotherFrame) {
            scheduleFrame()
        } else {
            lastFrameTimeMs = 0L
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return
        val unit = unitSize()
        val centerX = semicircleCenterX(unit)
        val centerY = height / 2f
        val progress = transitionProgress.coerceIn(0f, 1f)

        val iconsAlpha = smoothStep(((progress - 0.30f) / 0.70f).coerceIn(0f, 1f))
        val characterAlpha = smoothStep(((progress - 0.15f) / 0.50f).coerceIn(0f, 1f))
        val orbAlpha = 1f - smoothStep((progress / 0.50f).coerceIn(0f, 1f))

        if (iconsAlpha > 0f) {
            drawSemicircleArc(canvas, centerX, centerY, unit, iconsAlpha)
        }

        if (characterAlpha > 0f) {
            val characterScale = 0.60f + 0.40f * smoothStep(progress)
            drawCharacter(canvas, centerX, centerY, unit, characterAlpha, characterScale)
        }

        if (iconsAlpha > 0f) {
            drawWheelActions(canvas, centerX, centerY, unit, iconsAlpha)
        }

        if (orbAlpha > 0f) {
            val eased = smoothStep(progress)
            val orbCenterX = (transitionOrbRelX + orbSizePx / 2f) +
                (centerX - (transitionOrbRelX + orbSizePx / 2f)) * eased
            val orbCenterY = (transitionOrbRelY + orbSizePx / 2f) +
                (centerY - (transitionOrbRelY + orbSizePx / 2f)) * eased
            drawOrb(canvas, orbCenterX, orbCenterY, orbAlpha)
        }
    }

    private fun drawSemicircleArc(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        unit: Float,
        alpha: Float,
    ) {
        val sweep = if (dockSide == QuickBallDockSide.RIGHT) -180f else 180f
        guidePaint.strokeWidth = 1.25f * unit
        guidePaint.color = withAlpha(etherealLilac, (0.36f * alpha * 255f).toInt())
        val guideRadius = QuickBallWheelGeometry.WHEEL_GUIDE_RADIUS_DP * unit
        canvas.drawArc(
            RectF(
                centerX - guideRadius,
                centerY - guideRadius,
                centerX + guideRadius,
                centerY + guideRadius,
            ),
            270f,
            sweep,
            false,
            guidePaint,
        )
    }

    private fun drawWheelActions(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        unit: Float,
        baseAlpha: Float,
    ) {
        val radius = QuickBallWheelGeometry.WHEEL_RADIUS_DP * unit
        val iconRadius = QuickBallWheelGeometry.ICON_RADIUS_DP * unit
        val drawableSize = 20f * unit
        val halfIcon = drawableSize / 2f
        val focusedIndex = QuickBallWheelGeometry.focusedActionIndexForSlots(
            dockSide,
            rotationDegrees,
            slotPages,
        )

        for (visible in QuickBallWheelGeometry.visibleActionsForSlots(
            dockSide,
            rotationDegrees,
            slotPages,
        )) {
            val position = QuickBallWheelGeometry.iconPositionForSlots(
                actionIndex = visible.index,
                rotationDegrees = rotationDegrees,
                side = dockSide,
                centerX = centerX,
                centerY = centerY,
                radius = radius,
                slots = slotPages,
            )
            val available = visible.action in availableActions
            val focused = visible.index == focusedIndex
            val alpha = (visible.alpha * baseAlpha).coerceIn(0f, 1f)
            val buttonAlpha = if (available) alpha else alpha * 0.55f

            iconFillPaint.color = withAlpha(
                if (focused) mysticIndigo else voidNavy,
                (0.92f * buttonAlpha * 255f).toInt(),
            )
            canvas.drawCircle(position.x, position.y, iconRadius, iconFillPaint)

            if (focused && available) {
                iconStrokePaint.strokeWidth = 4f * unit
                iconStrokePaint.color = withAlpha(cyberCyan, (0.22f * alpha * 255f).toInt())
                canvas.drawCircle(position.x, position.y, iconRadius + 2f * unit, iconStrokePaint)
            }

            iconStrokePaint.strokeWidth = 1.4f * unit
            iconStrokePaint.color = withAlpha(
                when {
                    focused && available -> cyberCyan
                    available -> arcaneViolet
                    else -> lunarSilver
                },
                ((if (available) 0.82f else 0.32f) * buttonAlpha * 255f).toInt(),
            )
            canvas.drawCircle(position.x, position.y, iconRadius, iconStrokePaint)

            val drawable = iconDrawables[visible.action.ordinal]
            drawable.setBounds(
                (position.x - halfIcon).roundToInt(),
                (position.y - halfIcon).roundToInt(),
                (position.x + halfIcon).roundToInt(),
                (position.y + halfIcon).roundToInt(),
            )
            drawable.setTint(
                when {
                    focused && available -> cyberCyan
                    available -> lunarSilver
                    else -> lunarSilver
                },
            )
            drawable.alpha = ((if (available) 0.95f else 0.34f) * buttonAlpha * 255f).toInt()
                .coerceIn(0, 255)
            drawable.draw(canvas)
        }
    }

    private fun drawCharacter(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        unit: Float,
        alpha: Float,
        scale: Float,
    ) {
        val characterHeight = QuickBallWheelGeometry.CHARACTER_HEIGHT_DP * unit
        val production = productionLayers
        if (production != null) {
            drawProductionCharacter(
                canvas = canvas,
                layers = production,
                centerX = centerX,
                centerY = centerY,
                characterHeight = characterHeight,
                alpha = alpha,
                scale = scale,
            )
            return
        }
        val frame = if (characterFrames.isNotEmpty()) {
            characterFrames[
                QuickBallIdleAnimation.frameIndex(
                    elapsedMs = characterIdleElapsedMs,
                    frameCount = characterFrames.size,
                )
            ]
        } else {
            null
        }
        val bitmap = frame ?: fallbackCharacterBitmap
        val aspect = if (bitmap != null && bitmap.height > 0) {
            bitmap.width.toFloat() / bitmap.height.toFloat()
        } else {
            2f / 3f
        }
        val characterWidth = characterHeight * aspect
        val animationActive = QuickBallIdleAnimation.shouldRun(
            revealed = revealed,
            interactive = interactive,
            transitionInProgress = transitionMode != TransitionMode.NONE,
            windowVisible = isAttachedToWindow && windowVisibility == VISIBLE && isShown,
            attached = isAttachedToWindow,
        )
        val bob = if (animationActive) {
            RuneIdleMotion.bobOffset(
                timeMs = characterIdleElapsedMs,
                amplitude = RuneStageSpec.BOB_AMPLITUDE * characterHeight / RuneStageSpec.BODY_HEIGHT,
                periodMs = RuneStageSpec.BOB_PERIOD_MS,
            )
        } else {
            0f
        }

        canvas.save()
        canvas.translate(centerX, centerY + bob)
        canvas.scale(scale, scale)
        if (bitmap != null) {
            characterPaint.alpha = (alpha * 255f).toInt().coerceIn(0, 255)
            characterRect.set(
                -characterWidth / 2f,
                -characterHeight / 2f,
                characterWidth / 2f,
                characterHeight / 2f,
            )
            canvas.drawBitmap(bitmap, null, characterRect, characterPaint)
        } else {
            placeholderPaint.alpha = (alpha * 255f).toInt().coerceIn(0, 255)
            placeholderPaint.strokeWidth = 2f * unit
            canvas.drawCircle(0f, 0f, 20f * unit, placeholderPaint)
            canvas.drawLine(0f, -12f * unit, 0f, 12f * unit, placeholderPaint)
            canvas.drawLine(-12f * unit, 0f, 12f * unit, 0f, placeholderPaint)
        }
        canvas.restore()
    }

    private fun drawProductionCharacter(
        canvas: Canvas,
        layers: QuickBallProductionLayers,
        centerX: Float,
        centerY: Float,
        characterHeight: Float,
        alpha: Float,
        scale: Float,
    ) {
        val timeMs = characterIdleElapsedMs
        val designScale = characterHeight / RuneStageSpec.BODY_HEIGHT
        val animationActive = QuickBallIdleAnimation.shouldRun(
            revealed = revealed,
            interactive = interactive,
            transitionInProgress = transitionMode != TransitionMode.NONE,
            windowVisible = isAttachedToWindow && windowVisibility == VISIBLE && isShown,
            attached = isAttachedToWindow,
        )
        val bob = if (animationActive) {
            RuneCharacterLayerLayout.bobOffset(timeMs)
        } else {
            0f
        }
        val blink = RuneIdleMotion.blinkAmount(timeMs)
        val glyphAlpha = RuneIdleMotion.pulseAlpha(timeMs)
        val hoverFrameIndex = RuneIdleMotion.frameIndex(timeMs)
        val order = RuneCharacterLayerLayout.productionDrawOrder

        canvas.save()
        canvas.translate(centerX, centerY)
        canvas.scale(scale, scale)
        for (index in order.indices) {
            when (order[index]) {
                RuneProductionLayer.RING_VIOLET -> {
                    val anchor = characterAnchors.ringCenter
                    val bitmap = layers.ringViolet
                    if (anchor != null && bitmap != null) {
                        drawProductionLayer(
                            canvas = canvas,
                            bitmap = bitmap,
                            offsetX = RuneCharacterLayerLayout.anchorOffsetX(anchor),
                            offsetY = RuneCharacterLayerLayout.anchorOffsetY(anchor),
                            designWidth = RuneStageSpec.RING_WIDTH,
                            designHeight = RuneStageSpec.RING_HEIGHT,
                            designScale = designScale,
                            alpha = alpha,
                        )
                    }
                }

                RuneProductionLayer.RING_CYAN -> {
                    val anchor = characterAnchors.ringCenter
                    val bitmap = layers.ringCyan
                    if (anchor != null && bitmap != null) {
                        drawProductionLayer(
                            canvas = canvas,
                            bitmap = bitmap,
                            offsetX = RuneCharacterLayerLayout.anchorOffsetX(anchor),
                            offsetY = RuneCharacterLayerLayout.anchorOffsetY(anchor),
                            designWidth = RuneStageSpec.RING_WIDTH,
                            designHeight = RuneStageSpec.RING_HEIGHT,
                            designScale = designScale,
                            alpha = alpha,
                        )
                    }
                }

                RuneProductionLayer.BODY -> {
                    drawProductionLayer(
                        canvas = canvas,
                        bitmap = layers.body,
                        offsetX = 0f,
                        offsetY = bob,
                        designWidth = RuneStageSpec.BODY_WIDTH,
                        designHeight = RuneStageSpec.BODY_HEIGHT,
                        designScale = designScale,
                        alpha = alpha,
                    )
                }

                RuneProductionLayer.EXPRESSION -> {
                    val anchor = characterAnchors.faceplate
                    if (anchor != null) {
                        val offsetX = RuneCharacterLayerLayout.anchorOffsetX(anchor)
                        val offsetY = RuneCharacterLayerLayout.anchorOffsetY(anchor, bob)
                        val neutralEyes = layers.neutralEyes
                        val blinkEyes = layers.blinkEyes
                        if (neutralEyes != null) {
                            drawProductionLayer(
                                canvas = canvas,
                                bitmap = neutralEyes,
                                offsetX = offsetX,
                                offsetY = offsetY,
                                designWidth = RuneStageSpec.EXPRESSION_WIDTH,
                                designHeight = RuneStageSpec.EXPRESSION_HEIGHT,
                                designScale = designScale,
                                alpha = alpha * expressionAlphaForBlink(
                                    blinkAmount = blink,
                                    hasBlinkImage = blinkEyes != null,
                                ),
                            )
                        }
                        if (blinkEyes != null) {
                            drawProductionLayer(
                                canvas = canvas,
                                bitmap = blinkEyes,
                                offsetX = offsetX,
                                offsetY = offsetY,
                                designWidth = RuneStageSpec.EXPRESSION_WIDTH,
                                designHeight = RuneStageSpec.EXPRESSION_HEIGHT,
                                designScale = designScale,
                                alpha = alpha * blink.coerceIn(0f, 1f),
                            )
                        }
                    }
                }

                RuneProductionLayer.GLYPH_GLOW -> {
                    val anchor = characterAnchors.chestGlyph
                    val bitmap = layers.glyphGlow
                    if (anchor != null && bitmap != null) {
                        drawProductionLayer(
                            canvas = canvas,
                            bitmap = bitmap,
                            offsetX = RuneCharacterLayerLayout.anchorOffsetX(anchor),
                            offsetY = RuneCharacterLayerLayout.anchorOffsetY(anchor, bob),
                            designWidth = RuneStageSpec.GLYPH_GLOW_SIZE,
                            designHeight = RuneStageSpec.GLYPH_GLOW_SIZE,
                            designScale = designScale,
                            alpha = alpha * glyphAlpha,
                        )
                    }
                }

                RuneProductionLayer.HOVER_CORE -> {
                    val anchor = characterAnchors.hoverCore
                    val bitmap = layers.hoverStrip
                    if (anchor != null && bitmap != null) {
                        drawProductionHoverCore(
                            canvas = canvas,
                            bitmap = bitmap,
                            offsetX = RuneCharacterLayerLayout.anchorOffsetX(anchor),
                            offsetY = RuneCharacterLayerLayout.anchorOffsetY(anchor),
                            designScale = designScale,
                            alpha = alpha,
                            frameIndex = hoverFrameIndex,
                        )
                    }
                }
            }
        }
        canvas.restore()
    }

    private fun drawProductionLayer(
        canvas: Canvas,
        bitmap: Bitmap,
        offsetX: Float,
        offsetY: Float,
        designWidth: Float,
        designHeight: Float,
        designScale: Float,
        alpha: Float,
    ) {
        val layerAlpha = alpha.coerceIn(0f, 1f)
        if (layerAlpha <= 0f) return
        setCharacterDestRect(offsetX, offsetY, designWidth, designHeight, designScale)
        characterPaint.alpha = (layerAlpha * 255f).toInt().coerceIn(0, 255)
        canvas.drawBitmap(bitmap, null, characterRect, characterPaint)
    }

    private fun drawProductionHoverCore(
        canvas: Canvas,
        bitmap: Bitmap,
        offsetX: Float,
        offsetY: Float,
        designScale: Float,
        alpha: Float,
        frameIndex: Int,
    ) {
        val layerAlpha = alpha.coerceIn(0f, 1f)
        if (layerAlpha <= 0f) return
        val frameWidth = bitmap.width / RuneStageSpec.HOVER_FRAME_COUNT
        if (frameWidth <= 0) return
        val frame = frameIndex.coerceIn(0, RuneStageSpec.HOVER_FRAME_COUNT - 1)
        hoverSourceRect.set(frame * frameWidth, 0, (frame + 1) * frameWidth, bitmap.height)
        setCharacterDestRect(
            offsetX = offsetX,
            offsetY = offsetY,
            designWidth = RuneStageSpec.HOVER_FRAME_WIDTH,
            designHeight = RuneStageSpec.HOVER_FRAME_HEIGHT,
            designScale = designScale,
        )
        characterPaint.alpha = (layerAlpha * 255f).toInt().coerceIn(0, 255)
        canvas.drawBitmap(bitmap, hoverSourceRect, characterRect, characterPaint)
    }

    private fun setCharacterDestRect(
        offsetX: Float,
        offsetY: Float,
        designWidth: Float,
        designHeight: Float,
        designScale: Float,
    ) {
        val halfWidth = designWidth * designScale / 2f
        val halfHeight = designHeight * designScale / 2f
        val centerX = offsetX * designScale
        val centerY = offsetY * designScale
        characterRect.set(
            centerX - halfWidth,
            centerY - halfHeight,
            centerX + halfWidth,
            centerY + halfHeight,
        )
    }

    private fun drawOrb(canvas: Canvas, centerX: Float, centerY: Float, alpha: Float) {
        val radius = orbSizePx / 2f
        if (radius <= 0f) return
        val coreRadius = radius - ringWidth / 2f
        orbCorePaint.alpha = (alpha * 255f).toInt().coerceIn(0, 255)
        orbCorePaint.shader = RadialGradient(
            0f,
            0f,
            coreRadius.coerceAtLeast(1f),
            intArrayOf(midnightColor, abyssColor),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
        orbRingPaint.alpha = orbCorePaint.alpha
        orbGlowPaint.alpha = orbCorePaint.alpha
        orbDiamondPaint.alpha = orbCorePaint.alpha
        orbInnerDiamondPaint.alpha = orbCorePaint.alpha

        canvas.save()
        canvas.translate(centerX, centerY)
        canvas.drawCircle(0f, 0f, coreRadius, orbCorePaint)
        canvas.drawCircle(0f, 0f, coreRadius, orbRingPaint)
        canvas.drawCircle(0f, 0f, radius * 0.68f, orbGlowPaint)

        val diamondRadius = radius * 0.36f
        buildDiamond(orbDiamondPath, diamondRadius)
        canvas.drawPath(orbDiamondPath, orbDiamondPaint)
        buildDiamond(orbInnerDiamondPath, diamondRadius * 0.42f)
        canvas.drawPath(orbInnerDiamondPath, orbInnerDiamondPaint)
        canvas.restore()
    }

    private fun buildDiamond(path: Path, radius: Float) {
        path.reset()
        path.moveTo(0f, -radius)
        path.lineTo(radius, 0f)
        path.lineTo(0f, radius)
        path.lineTo(-radius, 0f)
        path.close()
    }

    private fun semicircleCenterX(unit: Float): Float =
        QuickBallWheelGeometry.centerXForWindow(width.toFloat(), dockSide, unit)

    private fun unitSize(): Float = minOf(
        width / QuickBallWheelGeometry.BASE_WIDTH_DP,
        height / QuickBallWheelGeometry.BASE_HEIGHT_DP,
    )

    private fun isWheelAccessible(): Boolean =
        revealed &&
            interactive &&
            transitionMode == TransitionMode.NONE &&
            isAttachedToWindow &&
            windowVisibility == VISIBLE

    private fun visibleAccessibilityActionIndices(): List<Int> =
        if (isWheelAccessible()) {
            QuickBallWheelAccessibility.visibleActionIndicesForSlots(
                dockSide,
                rotationDegrees,
                slotPages,
            )
        } else {
            emptyList()
        }

    private fun isActionAccessible(actionIndex: Int): Boolean =
        actionIndex in visibleAccessibilityActionIndices()

    private fun createHostAccessibilityNodeInfo(): AccessibilityNodeInfo {
        val info = AccessibilityNodeInfo.obtain(this)
        for (actionIndex in visibleAccessibilityActionIndices()) {
            val virtualViewId =
                QuickBallWheelAccessibility.virtualIdForActionIndex(actionIndex) ?: continue
            info.addChild(this, virtualViewId)
        }
        return info
    }

    private fun createActionAccessibilityNodeInfo(actionIndex: Int): AccessibilityNodeInfo? {
        if (!isActionAccessible(actionIndex)) return null
        val action = enabledActions.getOrNull(actionIndex) ?: return null
        val virtualViewId =
            QuickBallWheelAccessibility.virtualIdForActionIndex(actionIndex) ?: return null
        val unit = unitSize()
        if (unit <= 0f) return null
        val bounds = QuickBallWheelAccessibility.actionBoundsForSlots(
            actionIndex = actionIndex,
            side = dockSide,
            rotationDegrees = rotationDegrees,
            centerX = semicircleCenterX(unit),
            centerY = height / 2f,
            radius = QuickBallWheelGeometry.WHEEL_RADIUS_DP * unit,
            iconRadius = QuickBallWheelGeometry.ICON_RADIUS_DP * unit,
            slots = slotPages,
        ) ?: return null
        val viewBounds = Rect(
            bounds.left.roundToInt().coerceIn(0, width),
            bounds.top.roundToInt().coerceIn(0, height),
            bounds.right.roundToInt().coerceIn(0, width),
            bounds.bottom.roundToInt().coerceIn(0, height),
        )
        if (viewBounds.right <= viewBounds.left || viewBounds.bottom <= viewBounds.top) return null
        getLocationOnScreen(viewLocationOnScreen)
        val screenBounds = Rect(viewBounds).apply {
            offset(viewLocationOnScreen[0], viewLocationOnScreen[1])
        }
        val available = action in availableActions
        val focused = virtualViewId == accessibilityFocusedVirtualId
        return AccessibilityNodeInfo.obtain().apply {
            setSource(this@QuickBallWheelView, virtualViewId)
            setParent(this@QuickBallWheelView)
            packageName = context.packageName
            className = Button::class.java.name
            contentDescription = context.getString(action.labelRes)
            isEnabled = available
            isClickable = available
            isFocusable = true
            isVisibleToUser = true
            isAccessibilityFocused = focused
            setBoundsInParent(viewBounds)
            setBoundsInScreen(screenBounds)
            if (available) addAction(AccessibilityNodeInfo.ACTION_CLICK)
            addAction(
                if (focused) {
                    AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS
                } else {
                    AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS
                },
            )
        }
    }

    private fun focusAccessibilityAction(virtualViewId: Int) {
        val previous = accessibilityFocusedVirtualId
        if (previous == virtualViewId) return
        accessibilityFocusedVirtualId = virtualViewId
        if (previous != QuickBallWheelAccessibility.NO_VIRTUAL_ID) {
            sendVirtualAccessibilityEvent(
                previous,
                AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUS_CLEARED,
            )
        }
        sendVirtualAccessibilityEvent(
            virtualViewId,
            AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED,
        )
    }

    private fun clearAccessibilityFocus(virtualViewId: Int): Boolean {
        if (accessibilityFocusedVirtualId != virtualViewId) return false
        accessibilityFocusedVirtualId = QuickBallWheelAccessibility.NO_VIRTUAL_ID
        sendVirtualAccessibilityEvent(
            virtualViewId,
            AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUS_CLEARED,
        )
        return true
    }

    private fun clickAccessibilityAction(virtualViewId: Int, actionIndex: Int): Boolean {
        val action = enabledActions.getOrNull(actionIndex) ?: return false
        if (action !in availableActions) return false
        actions.onActionSelected(action)
        sendVirtualAccessibilityEvent(virtualViewId, AccessibilityEvent.TYPE_VIEW_CLICKED)
        return true
    }

    private fun updateHoveredAccessibilityAction(x: Float?, y: Float?) {
        val actionIndex = if (x != null && y != null && isWheelAccessible()) {
            val unit = unitSize()
            if (unit <= 0f) {
                null
            } else {
                QuickBallWheelAccessibility.actionAtPointForSlots(
                    x = x,
                    y = y,
                    centerX = semicircleCenterX(unit),
                    centerY = height / 2f,
                    side = dockSide,
                    rotationDegrees = rotationDegrees,
                    centerRadius = QuickBallWheelGeometry.CENTER_ZONE_DP * unit,
                    wheelRadius = QuickBallWheelGeometry.WHEEL_RADIUS_DP * unit,
                    iconRadius = QuickBallWheelGeometry.ICON_RADIUS_DP * unit,
                    slots = slotPages,
                )
            }
        } else {
            null
        }
        val nextVirtualId = actionIndex
            ?.let { QuickBallWheelAccessibility.virtualIdForActionIndex(it) }
            ?: QuickBallWheelAccessibility.NO_VIRTUAL_ID
        if (nextVirtualId == hoveredVirtualId) return
        val previous = hoveredVirtualId
        hoveredVirtualId = nextVirtualId
        if (previous != QuickBallWheelAccessibility.NO_VIRTUAL_ID) {
            sendVirtualAccessibilityEvent(previous, AccessibilityEvent.TYPE_VIEW_HOVER_EXIT)
        }
        if (nextVirtualId != QuickBallWheelAccessibility.NO_VIRTUAL_ID) {
            sendVirtualAccessibilityEvent(nextVirtualId, AccessibilityEvent.TYPE_VIEW_HOVER_ENTER)
        }
    }

    private fun notifyWheelAccessibilityChanged() {
        clearStaleAccessibilityState()
        if (!accessibilityManager.isEnabled) return
        val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED)
        event.contentChangeTypes = AccessibilityEvent.CONTENT_CHANGE_TYPE_SUBTREE
        event.packageName = context.packageName
        event.className = QuickBallWheelView::class.java.name
        event.setSource(this)
        val parent = parent
        if (parent != null) {
            parent.requestSendAccessibilityEvent(this, event)
        } else {
            sendAccessibilityEventUnchecked(event)
        }
    }

    private fun clearStaleAccessibilityState() {
        val visibleIds = visibleAccessibilityActionIndices()
            .mapNotNull { QuickBallWheelAccessibility.virtualIdForActionIndex(it) }
            .toSet()
        val focused = accessibilityFocusedVirtualId
        if (focused != QuickBallWheelAccessibility.NO_VIRTUAL_ID && focused !in visibleIds) {
            accessibilityFocusedVirtualId = QuickBallWheelAccessibility.NO_VIRTUAL_ID
            sendVirtualAccessibilityEvent(
                focused,
                AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUS_CLEARED,
            )
        }
        val hovered = hoveredVirtualId
        if (hovered != QuickBallWheelAccessibility.NO_VIRTUAL_ID && hovered !in visibleIds) {
            hoveredVirtualId = QuickBallWheelAccessibility.NO_VIRTUAL_ID
            sendVirtualAccessibilityEvent(hovered, AccessibilityEvent.TYPE_VIEW_HOVER_EXIT)
        }
    }

    private fun sendVirtualAccessibilityEvent(virtualViewId: Int, eventType: Int) {
        if (!accessibilityManager.isEnabled) return
        val actionIndex =
            QuickBallWheelAccessibility.actionIndexForVirtualId(virtualViewId) ?: return
        val action = enabledActions.getOrNull(actionIndex) ?: return
        val event = AccessibilityEvent.obtain(eventType)
        event.packageName = context.packageName
        event.className = Button::class.java.name
        event.contentDescription = context.getString(action.labelRes)
        event.setSource(this, virtualViewId)
        val parent = parent
        if (parent != null) {
            parent.requestSendAccessibilityEvent(this, event)
        } else {
            sendAccessibilityEventUnchecked(event)
        }
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    private fun smoothStep(value: Float): Float = value * value * (3f - 2f * value)

    private companion object {
        const val EXPAND_DURATION_MS = 210f
        const val COLLAPSE_DURATION_MS = 170f
        const val SNAP_DURATION_MS = 160f
        const val MAX_TRANSITION_FRAME_STEP_MS = 40L
        const val MAX_IDLE_FRAME_STEP_MS = 250L
    }
}

internal object QuickBallWheelAccessibility {
    const val VIRTUAL_ID_BASE = 0x1000
    const val NO_VIRTUAL_ID = Int.MIN_VALUE

    fun virtualIdForActionIndex(actionIndex: Int): Int? =
        if (actionIndex in 0 until QuickBallWheelGeometry.ACTION_COUNT) {
            VIRTUAL_ID_BASE + actionIndex
        } else {
            null
        }

    fun actionIndexForVirtualId(virtualViewId: Int): Int? {
        val actionIndex = virtualViewId - VIRTUAL_ID_BASE
        return actionIndex.takeIf { it in 0 until QuickBallWheelGeometry.ACTION_COUNT }
    }

    fun visibleActionIndices(
        side: QuickBallDockSide,
        rotationDegrees: Float,
        enabledActions: List<QuickBallAction> = QuickBallAction.wheelOrder,
    ): List<Int> = visibleActionIndicesForSlots(
        side,
        rotationDegrees,
        QuickBallSlotRules.pagesFromFlat(enabledActions),
    )

    fun visibleActionIndicesForSlots(
        side: QuickBallDockSide,
        rotationDegrees: Float,
        slots: List<List<QuickBallAction>>,
    ): List<Int> = QuickBallWheelGeometry
        .visibleActionsForSlots(side, rotationDegrees, slots)
        .map { it.index }

    fun actionAtPoint(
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
    ): Int? = actionAtPointForSlots(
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

    fun actionAtPointForSlots(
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
    ): Int? = QuickBallWheelGeometry.hitTestForSlots(
        x = x,
        y = y,
        centerX = centerX,
        centerY = centerY,
        side = side,
        rotationDegrees = rotationDegrees,
        centerRadius = centerRadius,
        wheelRadius = wheelRadius,
        iconRadius = iconRadius,
        slots = slots,
    ).takeIf { it.zone == QuickBallWheelTouchZone.ACTION_ICON }?.actionIndex

    fun actionBounds(
        actionIndex: Int,
        side: QuickBallDockSide,
        rotationDegrees: Float,
        centerX: Float,
        centerY: Float,
        radius: Float,
        iconRadius: Float,
        enabledActions: List<QuickBallAction> = QuickBallAction.wheelOrder,
    ): QuickBallRect? = actionBoundsForSlots(
        actionIndex = actionIndex,
        side = side,
        rotationDegrees = rotationDegrees,
        centerX = centerX,
        centerY = centerY,
        radius = radius,
        iconRadius = iconRadius,
        slots = QuickBallSlotRules.pagesFromFlat(enabledActions),
    )

    fun actionBoundsForSlots(
        actionIndex: Int,
        side: QuickBallDockSide,
        rotationDegrees: Float,
        centerX: Float,
        centerY: Float,
        radius: Float,
        iconRadius: Float,
        slots: List<List<QuickBallAction>>,
    ): QuickBallRect? {
        if (actionIndex !in visibleActionIndicesForSlots(side, rotationDegrees, slots)) return null
        val position = QuickBallWheelGeometry.iconPositionForSlots(
            actionIndex = actionIndex,
            rotationDegrees = rotationDegrees,
            side = side,
            centerX = centerX,
            centerY = centerY,
            radius = radius,
            slots = slots,
        )
        return QuickBallRect(
            left = position.x - iconRadius,
            top = position.y - iconRadius,
            right = position.x + iconRadius,
            bottom = position.y + iconRadius,
        )
    }
}
