package com.rune.companion.quickball

import android.animation.ValueAnimator
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.DisplayMetrics
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.rune.companion.MainActivity
import com.rune.companion.R
import com.rune.companion.RuneApplication
import kotlin.math.abs
import kotlin.math.roundToInt

class QuickBallService : Service() {
    private lateinit var windowManager: WindowManager
    private lateinit var positionStore: QuickBallPositionStore
    private lateinit var characterLoader: QuickBallCharacterLoader
    private lateinit var screenshotSaver: QuickBallScreenshotSaver
    private val handler = Handler(Looper.getMainLooper())

    private var overlayView: QuickBallOverlayView? = null
    private var orbParams: WindowManager.LayoutParams? = null
    private var orbAttached = false
    private var wheelView: QuickBallWheelView? = null
    private var wheelParams: WindowManager.LayoutParams? = null
    private var wheelHomePlacement: QuickBallExpandedPlacement? = null
    private var wheelWindowX = 0f
    private var wheelWindowY = 0f
    private var wheelWindowSize = QuickBallSize(0f, 0f)
    private var wheelMoveStartX = 0f
    private var wheelMoveStartY = 0f
    private var wheelMoveEndX = 0f
    private var wheelMoveEndY = 0f
    private var moveWheelDuringTransition = false
    private var pendingAction: QuickBallAction? = null

    private var safeArea = QuickBallRect(0f, 0f, 0f, 0f)
    private var orbPosition = QuickBallPoint(0f, 0f)
    private var positionFraction = QuickBallFraction(1f, 0.33f)
    private var dockSide = QuickBallDockSide.RIGHT
    private var orbDragStartPosition = QuickBallPoint(0f, 0f)
    private var orbTouchDownTime = 0L
    private var lastOutsideTouchDownTime = Long.MIN_VALUE
    private var orbMinimized = false
    private var wheelOpen = false
    private var wheelCollapsing = false
    private var snapAnimator: ValueAnimator? = null
    private var character: QuickBallCharacter? = null
    private var screenshotPending = false
    private var destroyed = false
    private lateinit var itemsReceiver: BroadcastReceiver

    private val wheelActions = object : QuickBallWheelView.Actions {
        override fun onActionSelected(action: QuickBallAction) {
            if (!wheelOpen || wheelCollapsing || wheelView == null) return
            if (!isActionAvailable(action)) {
                showActionUnavailable(action)
                return
            }
            if (QuickBallActionRules.keepsMenuOpen(action)) {
                executeAction(action)
                return
            }
            beginNormalCollapse(action)
        }

        override fun onActionUnavailable(action: QuickBallAction) {
            if (!wheelOpen || wheelCollapsing) return
            if (isActionAvailable(action)) {
                if (QuickBallActionRules.keepsMenuOpen(action)) {
                    executeAction(action)
                } else {
                    beginNormalCollapse(action)
                }
            } else {
                showActionUnavailable(action)
            }
        }

        override fun onCloseRequested() {
            if (!wheelOpen || wheelCollapsing) return
            beginNormalCollapse(null)
        }

        override fun onOutsideTouch(downTime: Long) {
            lastOutsideTouchDownTime = downTime
            if (wheelOpen && !wheelCollapsing) beginNormalCollapse(null)
        }

        override fun onMenuDragStart() {
            if (!wheelOpen || wheelCollapsing) return
            wheelMoveStartX = wheelWindowX
            wheelMoveStartY = wheelWindowY
            moveWheelDuringTransition = false
        }

        override fun onMenuDrag(dx: Float, dy: Float) {
            if (!wheelOpen || wheelCollapsing) return
            val target = QuickBallDockingGeometry.clampExpandedWindow(
                position = QuickBallPoint(wheelMoveStartX + dx, wheelMoveStartY + dy),
                windowSize = wheelWindowSize,
                safeArea = safeArea,
            )
            updateWheelWindow(target.x, target.y)
        }

        override fun onMenuDragEnd(dx: Float, dy: Float) {
            // The menu stays where the drag left it, clamped inside the safe area.
        }

        override fun onMenuDragCancelled() {
            // The menu stays where the cancelled drag left it, clamped inside the safe area.
        }

        override fun onTransitionProgress(progress: Float) {
            if (!moveWheelDuringTransition || wheelView == null) return
            val fraction = (1f - progress).coerceIn(0f, 1f)
            updateWheelWindow(
                wheelMoveStartX + (wheelMoveEndX - wheelMoveStartX) * fraction,
                wheelMoveStartY + (wheelMoveEndY - wheelMoveStartY) * fraction,
            )
        }

        override fun onRevealFinished() = Unit

        override fun onCollapseFinished() {
            if (destroyed) return
            val action = pendingAction
            pendingAction = null
            val targetOrb = orbPosition
            removeWheelImmediate()
            orbPosition = targetOrb
            if (overlayView != null) {
                if (!attachOrbWindow()) {
                    Log.w(TAG, "Unable to restore Quick Ball overlay")
                    stopQuickBallSilently()
                    return
                }
            }
            if (action != null) executeAction(action)
        }
    }

    private val overlayActions = object : QuickBallOverlayView.Actions {
        override fun onOrbPressed(downTime: Long) {
            finishOrbSnap()
            orbTouchDownTime = downTime
            orbDragStartPosition = orbPosition
        }

        override fun onOrbDragStart() {
            cancelOrbSnap()
            orbDragStartPosition = orbPosition
        }

        override fun onOrbDrag(dx: Float, dy: Float) {
            if (orbMinimized) {
                val overlay = overlayView ?: return
                val maxY = (safeArea.bottom - overlay.orbSizePx).coerceAtLeast(safeArea.top)
                orbPosition = orbPosition.copy(
                    y = (orbDragStartPosition.y + dy).coerceIn(safeArea.top, maxY),
                )
                applyOrbWindowState(overlay, updateLayout = true)
                return
            }
            moveOrb(
                QuickBallPoint(
                    orbDragStartPosition.x + dx,
                    orbDragStartPosition.y + dy,
                ),
            )
        }

        override fun onOrbDragEnd() {
            if (orbMinimized) {
                val overlay = overlayView ?: return
                positionFraction = QuickBallDockingGeometry.dockedFraction(
                    side = dockSide,
                    positionY = orbPosition.y,
                    orbSize = overlay.orbSizePx,
                    safeArea = safeArea,
                )
                positionStore.save(positionFraction)
                return
            }
            dockOrbToNearest()
        }

        override fun onOrbTap() {
            if (orbMinimized) {
                restoreOrb()
                openWheel()
                return
            }
            if (orbTouchDownTime == lastOutsideTouchDownTime) return
            finishOrbSnap()
            openWheel()
        }

        override fun onOrbMinimizeRequested() {
            if (orbMinimized || wheelOpen) return
            minimizeOrb(dockSide)
        }

        override fun onOrbRestoreRequested() {
            restoreOrb()
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        positionStore = QuickBallPositionStore(this)
        characterLoader = QuickBallCharacterLoader(this)
        screenshotSaver = QuickBallScreenshotSaver(this)
        QuickBallItemsController.refresh(this)
        itemsReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (!destroyed) refreshWheelItemSelection()
            }
        }
        ContextCompat.registerReceiver(
            this,
            itemsReceiver,
            IntentFilter(QuickBallItemsController.ACTION_ITEMS_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        characterLoader.load { loaded ->
            character = loaded
            wheelView?.setCharacter(loaded)
        }
        createNotificationChannel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (RuneApplication.recoveryBlocked) {
            stopSelf()
            return START_NOT_STICKY
        }
        when (intent?.action) {
            ACTION_SHOW -> showQuickBall()
            ACTION_HIDE -> hideQuickBall()
            else -> if (overlayView == null) stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val overlay = overlayView ?: return
        cancelOrbSnap()
        if (wheelOpen || wheelView != null) {
            removeWheelImmediate()
        }
        safeArea = computeSafeArea()
        val restored = QuickBallDockingGeometry.restoreDocked(
            fraction = positionFraction,
            orbSize = overlay.orbSizePx,
            safeArea = safeArea,
        )
        positionFraction = restored.fraction
        dockSide = restored.side
        orbPosition = restored.position
        overlay.setDockSide(dockSide)
        overlay.setMinimized(orbMinimized, dockSide)
        if (orbAttached) {
            applyOrbWindowState(overlay, updateLayout = true)
        } else if (overlayView != null) {
            if (!attachOrbWindow()) {
                Log.w(TAG, "Unable to restore Quick Ball overlay after rotation")
                stopQuickBallSilently()
            }
        }
    }

    override fun onDestroy() {
        destroyed = true
        if (::itemsReceiver.isInitialized) {
            runCatching { unregisterReceiver(itemsReceiver) }
        }
        handler.removeCallbacksAndMessages(null)
        removeAllOverlays()
        characterLoader.release()
        screenshotSaver.release()
        QuickBallController.setRunning(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        notificationManager().cancel(NOTIFICATION_ID)
        super.onDestroy()
    }

    private fun showQuickBall() {
        if (!Settings.canDrawOverlays(this)) {
            QuickBallController.setRunning(false)
            stopSelf()
            return
        }

        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        if (overlayView != null) {
            QuickBallController.setRunning(true)
            return
        }

        val overlay = QuickBallOverlayView(this, overlayActions)
        overlayView = overlay
        safeArea = computeSafeArea()
        val restored = QuickBallDockingGeometry.restoreDocked(
            fraction = positionStore.load(),
            orbSize = overlay.orbSizePx,
            safeArea = safeArea,
        )
        positionFraction = restored.fraction
        dockSide = restored.side
        orbPosition = restored.position
        orbMinimized = false
        overlay.setDockSide(dockSide)
        overlay.setMinimized(false, dockSide)

        val params = WindowManager.LayoutParams(
            overlay.orbSizePx.roundToInt(),
            overlay.orbSizePx.roundToInt(),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            BASE_WINDOW_FLAGS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.LEFT
        }
        orbParams = params
        applyOrbWindowState(overlay, params, updateLayout = false)

        if (!attachOrbWindow()) {
            Log.w(TAG, "Unable to add Quick Ball overlay")
            overlayView = null
            orbParams = null
            QuickBallController.setRunning(false)
            stopSelf()
            return
        }
        QuickBallController.setRunning(true)
    }

    private fun hideQuickBall() {
        removeAllOverlays()
        QuickBallController.setRunning(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        notificationManager().cancel(NOTIFICATION_ID)
        stopSelf()
    }

    private fun stopQuickBallSilently() {
        removeAllOverlays()
        QuickBallController.setRunning(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        notificationManager().cancel(NOTIFICATION_ID)
        stopSelf()
    }

    private fun attachOrbWindow(): Boolean {
        val overlay = overlayView ?: return false
        if (orbAttached) return true
        val params = orbParams ?: return false
        applyOrbWindowState(overlay, params, updateLayout = false)
        return try {
            windowManager.addView(overlay, params)
            orbAttached = true
            true
        } catch (error: RuntimeException) {
            Log.w(TAG, "Unable to add Quick Ball overlay", error)
            false
        }
    }

    private fun removeOrbWindowOnly() {
        val overlay = overlayView ?: return
        if (!orbAttached) return
        try {
            windowManager.removeViewImmediate(overlay)
        } catch (error: RuntimeException) {
            Log.w(TAG, "Quick Ball orb was already removed", error)
        }
        orbAttached = false
    }

    private fun openWheel() {
        if (wheelOpen || wheelView != null || orbMinimized) return
        val overlay = overlayView ?: return
        if (!orbAttached) return

        val density = resources.displayMetrics.density
        val baseSize = QuickBallSize(
            QuickBallWheelGeometry.BASE_WIDTH_DP * density,
            QuickBallWheelGeometry.BASE_HEIGHT_DP * density,
        )
        val placement = QuickBallDockingGeometry.fitExpandedWindow(
            maxSize = baseSize,
            safeArea = safeArea,
            preferredSide = dockSide,
            anchorCenterY = orbPosition.y + overlay.orbSizePx / 2f,
        )
        val widthPx = placement.width.roundToInt().coerceAtLeast(1)
        val heightPx = placement.height.roundToInt().coerceAtLeast(1)
        val windowX = placement.windowX.roundToInt().toFloat()
        val windowY = placement.windowY.roundToInt().toFloat()
        val actualSize = QuickBallSize(widthPx.toFloat(), heightPx.toFloat())
        val homePlacement = placement.copy(
            windowX = windowX,
            windowY = windowY,
            width = actualSize.width,
            height = actualSize.height,
        )

        val view = QuickBallWheelView(this, overlay.orbSizePx, dockSide, wheelActions)
        val enabledList = QuickBallItemSelection.orderedWheelActions(
            QuickBallItemsController.refresh(this),
        )
        view.setEnabledActions(enabledList)
        view.setAvailableActions(
            enabledList.filter { isActionAvailable(it) }.toSet(),
        )
        character?.let { view.setCharacter(it) }
        val params = WindowManager.LayoutParams(
            widthPx,
            heightPx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            BASE_WINDOW_FLAGS or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.LEFT
            x = windowX.roundToInt()
            y = windowY.roundToInt()
        }

        try {
            windowManager.addView(view, params)
        } catch (error: RuntimeException) {
            Log.w(TAG, "Unable to show Quick Ball wheel", error)
            return
        }

        wheelView = view
        wheelParams = params
        wheelWindowX = windowX
        wheelWindowY = windowY
        wheelWindowSize = actualSize
        wheelHomePlacement = homePlacement
        moveWheelDuringTransition = false
        wheelCollapsing = false
        pendingAction = null
        wheelOpen = true

        removeOrbWindowOnly()
        val relativeOrbX = orbPosition.x - homePlacement.windowX
        val relativeOrbY = orbPosition.y - homePlacement.windowY
        view.reveal(relativeOrbX, relativeOrbY)
    }

    private fun beginNormalCollapse(action: QuickBallAction?) {
        val placement = wheelHomePlacement ?: return
        if (wheelView == null || !wheelOpen || wheelCollapsing) return
        wheelCollapsing = true
        pendingAction = action
        val relativeOrbX = orbPosition.x - placement.windowX
        val relativeOrbY = orbPosition.y - placement.windowY
        beginCollapse(
            relativeOrbX = relativeOrbX,
            relativeOrbY = relativeOrbY,
            endWindowX = placement.windowX,
            endWindowY = placement.windowY,
        )
    }

    private fun minimizeOrb(side: QuickBallDockSide) {
        val overlay = overlayView ?: return
        if (orbMinimized || wheelOpen || !orbAttached) return
        finishOrbSnap()
        dockSide = side
        positionFraction = QuickBallDockingGeometry.dockedFraction(
            side = side,
            positionY = orbPosition.y,
            orbSize = overlay.orbSizePx,
            safeArea = safeArea,
        )
        positionStore.save(positionFraction)
        orbMinimized = true
        overlay.setDockSide(side)
        overlay.setMinimized(true, side)
        applyOrbWindowState(overlay, updateLayout = true)
    }

    private fun restoreOrb() {
        val overlay = overlayView ?: return
        if (!orbMinimized || wheelOpen || !orbAttached) return
        finishOrbSnap()
        orbMinimized = false
        val restored = QuickBallDockingGeometry.restoreDocked(
            fraction = positionFraction,
            orbSize = overlay.orbSizePx,
            safeArea = safeArea,
        )
        positionFraction = restored.fraction
        dockSide = restored.side
        orbPosition = restored.position
        overlay.setDockSide(dockSide)
        overlay.setMinimized(false, dockSide)
        applyOrbWindowState(overlay, updateLayout = true)
    }

    private fun dockOrbToNearest() {
        val overlay = overlayView ?: return
        val target = QuickBallDockingGeometry.nearestDockTarget(
            position = orbPosition,
            orbSize = overlay.orbSizePx,
            safeArea = safeArea,
        )
        positionFraction = target.fraction
        dockSide = target.side
        overlay.setDockSide(dockSide)
        positionStore.save(positionFraction)
        if (wheelOpen) return
        startOrbSnap(target.position)
    }

    private fun applyOrbWindowState(
        overlay: QuickBallOverlayView,
        updateLayout: Boolean,
    ) {
        val params = orbParams ?: return
        applyOrbWindowState(overlay, params, updateLayout)
    }

    private fun applyOrbWindowState(
        overlay: QuickBallOverlayView,
        params: WindowManager.LayoutParams,
        updateLayout: Boolean,
    ) {
        val density = resources.displayMetrics.density
        if (orbMinimized) {
            val placement = QuickBallDockingGeometry.minimizedTabPlacement(
                orbPosition = orbPosition,
                orbSize = overlay.orbSizePx,
                tabWidth = overlay.minimizedTabWidthPx,
                side = dockSide,
                safeArea = safeArea,
                edgeMargin = SAFE_AREA_MARGIN_DP * density,
            )
            params.width = placement.width.roundToInt()
            params.height = placement.height.roundToInt()
            params.x = placement.windowX.roundToInt()
            params.y = placement.windowY.roundToInt()
        } else {
            params.width = overlay.orbSizePx.roundToInt()
            params.height = overlay.orbSizePx.roundToInt()
            params.x = orbPosition.x.roundToInt()
            params.y = orbPosition.y.roundToInt()
        }
        if (updateLayout) {
            updateOrbWindowLayout(overlay, params)
        }
    }

    private fun beginCollapse(
        relativeOrbX: Float,
        relativeOrbY: Float,
        endWindowX: Float,
        endWindowY: Float,
    ) {
        val wheel = wheelView ?: return
        wheelMoveStartX = wheelWindowX
        wheelMoveStartY = wheelWindowY
        wheelMoveEndX = endWindowX
        wheelMoveEndY = endWindowY
        moveWheelDuringTransition = true
        wheel.collapse(relativeOrbX, relativeOrbY)
    }

    private fun updateWheelWindow(x: Float, y: Float) {
        val wheel = wheelView ?: return
        val params = wheelParams ?: return
        wheelWindowX = x
        wheelWindowY = y
        params.x = x.roundToInt()
        params.y = y.roundToInt()
        try {
            windowManager.updateViewLayout(wheel, params)
        } catch (error: RuntimeException) {
            Log.w(TAG, "Unable to move Quick Ball wheel", error)
            removeWheelImmediate()
            if (!attachOrbWindow()) stopQuickBallSilently()
        }
    }

    private fun removeWheelImmediate() {
        val wheel = wheelView
        wheelView = null
        wheelParams = null
        wheelHomePlacement = null
        wheelOpen = false
        wheelCollapsing = false
        moveWheelDuringTransition = false
        pendingAction = null
        if (wheel == null) return
        try {
            windowManager.removeViewImmediate(wheel)
        } catch (error: RuntimeException) {
            Log.w(TAG, "Quick Ball wheel was already removed", error)
        }
    }

    private fun moveOrb(target: QuickBallPoint) {
        val overlay = overlayView ?: return
        val params = orbParams ?: return
        if (!orbAttached) return
        val clamped = QuickBallGeometry.clampOrb(target, overlay.orbSizePx, safeArea)
        orbPosition = clamped
        params.x = clamped.x.roundToInt()
        params.y = clamped.y.roundToInt()
        updateOrbWindowLayout(overlay, params)
    }

    private fun updateOrbWindowLayout(
        overlay: QuickBallOverlayView,
        params: WindowManager.LayoutParams,
    ) {
        if (!orbAttached) return
        try {
            windowManager.updateViewLayout(overlay, params)
        } catch (error: RuntimeException) {
            Log.w(TAG, "Unable to update Quick Ball overlay", error)
            hideQuickBall()
        }
    }

    private fun startOrbSnap(target: QuickBallPoint) {
        cancelOrbSnap()
        val start = orbPosition
        if (abs(start.x - target.x) < 0.5f && abs(start.y - target.y) < 0.5f) {
            orbPosition = target
            orbParams?.let { params ->
                params.x = target.x.roundToInt()
                params.y = target.y.roundToInt()
                overlayView?.let { updateOrbWindowLayout(it, params) }
            }
            return
        }
        val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = ORB_SNAP_DURATION_MS
            interpolator = DecelerateInterpolator()
            addUpdateListener { animation ->
                val fraction = animation.animatedValue as Float
                orbPosition = QuickBallPoint(
                    start.x + (target.x - start.x) * fraction,
                    start.y + (target.y - start.y) * fraction,
                )
                orbParams?.let { params ->
                    params.x = orbPosition.x.roundToInt()
                    params.y = orbPosition.y.roundToInt()
                    overlayView?.let { updateOrbWindowLayout(it, params) }
                }
            }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                private var cancelled = false

                override fun onAnimationCancel(animation: android.animation.Animator) {
                    cancelled = true
                }

                override fun onAnimationEnd(animation: android.animation.Animator) {
                    if (snapAnimator === animation) snapAnimator = null
                    if (cancelled) return
                    orbPosition = target
                    orbParams?.let { params ->
                        params.x = target.x.roundToInt()
                        params.y = target.y.roundToInt()
                        if (orbAttached) {
                            overlayView?.let { updateOrbWindowLayout(it, params) }
                        }
                    }
                }
            })
        }
        snapAnimator = animator
        animator.start()
    }

    private fun cancelOrbSnap() {
        val animator = snapAnimator
        snapAnimator = null
        animator?.cancel()
    }

    private fun finishOrbSnap() {
        val animator = snapAnimator
        snapAnimator = null
        animator?.end()
    }

    private fun refreshWheelItemSelection() {
        val enabledList = QuickBallItemSelection.orderedWheelActions(
            QuickBallItemsController.refresh(this),
        )
        wheelView?.let { view ->
            view.setEnabledActions(enabledList)
            view.setAvailableActions(
                enabledList.filter { isActionAvailable(it) }.toSet(),
            )
        }
    }

    private fun isActionAvailable(action: QuickBallAction): Boolean =
        QuickBallActionRules.isAvailable(
            action = action,
            accessibilityConnected = QuickBallAccessibilityService.isConnected(),
            sdkInt = Build.VERSION.SDK_INT,
        )

    private fun showActionUnavailable(action: QuickBallAction) {
        val connected = QuickBallAccessibilityService.isConnected()
        val baseReason = QuickBallActionRules.unavailableReason(
            action = action,
            accessibilityConnected = connected,
            sdkInt = Build.VERSION.SDK_INT,
        )
        val label = getString(action.labelRes)
        val message = when {
            baseReason == QuickBallActionUnavailableReason.ACCESSIBILITY ->
                getString(R.string.quick_ball_action_unavailable_accessibility, label)

            baseReason == QuickBallActionUnavailableReason.ANDROID_VERSION ->
                getString(R.string.quick_ball_action_unavailable_version, label)

            else -> getString(R.string.quick_ball_action_unavailable_system, label)
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun executeAction(action: QuickBallAction) {
        if (!isActionAvailable(action)) {
            showActionUnavailable(action)
            return
        }
        val code = QuickBallSystemActions.globalActionCode(action)
        if (code != null) {
            if (!QuickBallAccessibilityService.performGlobalAction(code)) {
                Toast.makeText(
                    this,
                    getString(R.string.quick_ball_action_failed, getString(action.labelRes)),
                    Toast.LENGTH_SHORT,
                ).show()
            }
            return
        }
        when (action) {
            QuickBallAction.VOLUME_UP -> adjustVolume(raise = true)
            QuickBallAction.VOLUME_DOWN -> adjustVolume(raise = false)
            QuickBallAction.SCREENSHOT -> captureScreenshot()
            QuickBallAction.OPEN_RUNE -> openRune()
            QuickBallAction.HIDE_QUICK_BALL -> hideQuickBall()
            else -> Unit
        }
    }

    private fun adjustVolume(raise: Boolean) {
        if (!QuickBallSystemActions.adjustMediaVolume(this, raise)) {
            Toast.makeText(
                this,
                getString(R.string.quick_ball_volume_unavailable),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    private fun captureScreenshot() {
        if (screenshotPending) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R ||
            !QuickBallAccessibilityService.isConnected()
        ) {
            Toast.makeText(
                this,
                getString(R.string.quick_ball_screenshot_failed),
                Toast.LENGTH_SHORT,
            ).show()
            return
        }
        val overlay = overlayView ?: return
        screenshotPending = true
        overlay.visibility = View.INVISIBLE
        handler.postDelayed({
            if (destroyed || !screenshotPending) return@postDelayed
            val started = QuickBallAccessibilityService.requestScreenshot { bitmap, _ ->
                if (destroyed || overlayView == null) {
                    bitmap?.recycle()
                    screenshotPending = false
                    return@requestScreenshot
                }
                screenshotPending = false
                overlayView?.visibility = View.VISIBLE
                if (bitmap != null) {
                    screenshotSaver.save(bitmap) { saved ->
                        if (destroyed) return@save
                        Toast.makeText(
                            this,
                            getString(
                                if (saved) {
                                    R.string.quick_ball_screenshot_saved
                                } else {
                                    R.string.quick_ball_screenshot_failed
                                },
                            ),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                } else {
                    Toast.makeText(
                        this,
                        getString(R.string.quick_ball_screenshot_failed),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
            if (!started) {
                screenshotPending = false
                overlayView?.visibility = View.VISIBLE
                Toast.makeText(
                    this,
                    getString(R.string.quick_ball_screenshot_failed),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }, SCREENSHOT_HIDE_DELAY_MS)
    }

    private fun openRune() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
        }
        try {
            startActivity(intent)
        } catch (error: RuntimeException) {
            Log.w(TAG, "Unable to open RUNE", error)
            Toast.makeText(
                this,
                getString(
                    R.string.quick_ball_action_failed,
                    getString(QuickBallAction.OPEN_RUNE.labelRes),
                ),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    private fun removeAllOverlays() {
        cancelOrbSnap()
        removeWheelImmediate()
        val overlay = overlayView
        if (overlay != null && orbAttached) {
            try {
                windowManager.removeViewImmediate(overlay)
            } catch (error: RuntimeException) {
                Log.w(TAG, "Quick Ball overlay was already removed", error)
            }
        }
        orbAttached = false
        overlayView = null
        orbParams = null
        orbMinimized = false
        screenshotPending = false
        lastOutsideTouchDownTime = Long.MIN_VALUE
    }

    private fun computeSafeArea(): QuickBallRect {
        val density = resources.displayMetrics.density
        val margin = SAFE_AREA_MARGIN_DP * density

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val metrics = windowManager.currentWindowMetrics
            val bounds = metrics.bounds
            val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
                WindowInsets.Type.systemBars() or
                    WindowInsets.Type.displayCutout() or
                    WindowInsets.Type.systemGestures(),
            )
            return QuickBallGeometry.safeArea(
                displayWidth = bounds.width().toFloat(),
                displayHeight = bounds.height().toFloat(),
                insets = QuickBallInsets(
                    left = insets.left.toFloat(),
                    top = insets.top.toFloat(),
                    right = insets.right.toFloat(),
                    bottom = insets.bottom.toFloat(),
                ),
                margin = margin,
            )
        }

        val displayMetrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealMetrics(displayMetrics)
        val statusBarHeight = readSystemDimension("status_bar_height", 24f * density)
        val navigationBarHeight = readSystemDimension("navigation_bar_height", 48f * density)
        val landscape = displayMetrics.widthPixels > displayMetrics.heightPixels
        val insets = if (landscape) {
            QuickBallInsets(left = 0f, top = statusBarHeight, right = navigationBarHeight, bottom = 0f)
        } else {
            QuickBallInsets(left = 0f, top = statusBarHeight, right = 0f, bottom = navigationBarHeight)
        }
        return QuickBallGeometry.safeArea(
            displayWidth = displayMetrics.widthPixels.toFloat(),
            displayHeight = displayMetrics.heightPixels.toFloat(),
            insets = insets,
            margin = margin,
        )
    }

    private fun readSystemDimension(name: String, fallback: Float): Float {
        val id = resources.getIdentifier(name, "dimen", "android")
        if (id == 0) return fallback
        val value = resources.getDimensionPixelSize(id).toFloat()
        return if (value > 0f) value else fallback
    }

    private fun notificationManager(): NotificationManager =
        getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.quick_ball_notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.quick_ball_notification_channel_description)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }
        notificationManager().createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val hideIntent = Intent(this, QuickBallService::class.java).setAction(ACTION_HIDE)
        val hidePendingIntent = PendingIntent.getService(
            this,
            1,
            hideIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_quick_ball_notification)
            .setContentTitle(getString(R.string.quick_ball_notification_title))
            .setContentText(getString(R.string.quick_ball_notification_text))
            .setContentIntent(openAppPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(
                R.drawable.ic_quick_ball_notification,
                getString(R.string.quick_ball_hide),
                hidePendingIntent,
            )
            .build()
    }

    companion object {
        internal const val ACTION_SHOW = "com.rune.companion.quickball.action.SHOW"
        internal const val ACTION_HIDE = "com.rune.companion.quickball.action.HIDE"
        private const val TAG = "QuickBallService"
        private const val CHANNEL_ID = "rune_quick_ball"
        private const val NOTIFICATION_ID = 1001
        private const val SAFE_AREA_MARGIN_DP = 8f
        private const val ORB_SNAP_DURATION_MS = 200L
        private const val SCREENSHOT_HIDE_DELAY_MS = 90L

        private const val BASE_WINDOW_FLAGS =
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
    }
}
