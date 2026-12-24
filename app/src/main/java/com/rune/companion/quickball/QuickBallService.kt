package com.rune.companion.quickball

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.DisplayMetrics
import android.util.Log
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.rune.companion.MainActivity
import com.rune.companion.R
import com.rune.companion.RuneApplication
import kotlin.math.roundToInt

class QuickBallService : Service() {
    private lateinit var windowManager: WindowManager
    private lateinit var positionStore: QuickBallPositionStore
    private var overlayView: QuickBallOverlayView? = null
    private var menuView: QuickBallMenuView? = null
    private var windowParams: WindowManager.LayoutParams? = null
    private var safeArea = QuickBallRect(0f, 0f, 0f, 0f)
    private var orbPosition = QuickBallPoint(0f, 0f)
    private var positionFraction = QuickBallFraction(1f, 0.33f)
    private var dragStartPosition = QuickBallPoint(0f, 0f)
    private var orbTouchDownTime = 0L
    private var lastOutsideTouchDownTime = Long.MIN_VALUE
    private var menuOpen = false
    private var overlayAdded = false

    private val menuActions = object : QuickBallMenuView.Actions {
        override fun onOpenRune() {
            openRune()
        }

        override fun onHideQuickBall() {
            hideQuickBall()
        }

        override fun onOutsideTouch(downTime: Long) {
            lastOutsideTouchDownTime = downTime
            closeMenu()
        }
    }

    private val overlayActions = object : QuickBallOverlayView.Actions {
        override fun onOrbPressed(downTime: Long) {
            orbTouchDownTime = downTime
            dragStartPosition = orbPosition
        }

        override fun onOrbDragStart() {
            if (menuOpen) closeMenu()
            dragStartPosition = orbPosition
        }

        override fun onOrbDrag(dx: Float, dy: Float) {
            moveOrb(QuickBallPoint(dragStartPosition.x + dx, dragStartPosition.y + dy))
        }

        override fun onOrbDragEnd() {
            val overlay = overlayView ?: return
            positionFraction = QuickBallGeometry.toFraction(
                position = orbPosition,
                orbSize = overlay.orbSizePx,
                safeArea = safeArea,
            )
            positionStore.save(positionFraction)
        }

        override fun onOrbTap() {
            if (orbTouchDownTime == lastOutsideTouchDownTime) return
            toggleMenu()
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        positionStore = QuickBallPositionStore(this)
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
            else -> if (!overlayAdded) stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val overlay = overlayView ?: return
        val params = windowParams ?: return

        if (menuOpen) closeMenu()
        if (overlayView == null) return
        safeArea = computeSafeArea()
        orbPosition = QuickBallGeometry.fromFraction(positionFraction, overlay.orbSizePx, safeArea)
        params.x = orbPosition.x.roundToInt()
        params.y = orbPosition.y.roundToInt()
        updateOverlayLayout(overlay, params)
    }

    override fun onDestroy() {
        removeOverlay()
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

        if (overlayAdded) {
            QuickBallController.setRunning(true)
            return
        }

        val overlay = QuickBallOverlayView(this, overlayActions)
        overlayView = overlay
        safeArea = computeSafeArea()
        positionFraction = positionStore.load()
        orbPosition = QuickBallGeometry.fromFraction(positionFraction, overlay.orbSizePx, safeArea)

        val params = WindowManager.LayoutParams(
            overlay.orbSizePx.roundToInt(),
            overlay.orbSizePx.roundToInt(),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            BASE_WINDOW_FLAGS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.LEFT
            x = orbPosition.x.roundToInt()
            y = orbPosition.y.roundToInt()
        }
        windowParams = params

        try {
            windowManager.addView(overlay, params)
            overlayAdded = true
            QuickBallController.setRunning(true)
        } catch (error: RuntimeException) {
            Log.w(TAG, "Unable to add Quick Ball overlay", error)
            overlayView = null
            windowParams = null
            QuickBallController.setRunning(false)
            stopSelf()
        }
    }

    private fun hideQuickBall() {
        removeOverlay()
        QuickBallController.setRunning(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        notificationManager().cancel(NOTIFICATION_ID)
        stopSelf()
    }

    private fun toggleMenu() {
        if (menuOpen) closeMenu() else openMenu()
    }

    private fun openMenu() {
        if (menuOpen || menuView != null) return
        val overlay = overlayView ?: return

        val menu = QuickBallMenuView(this, menuActions)
        val menuPosition = QuickBallGeometry.placeMenu(
            orbPosition = orbPosition,
            orbSize = overlay.orbSizePx,
            menuSize = menu.menuSize,
            gap = overlay.menuGapPx,
            safeArea = safeArea,
        )
        val params = WindowManager.LayoutParams(
            menu.menuSize.width.roundToInt(),
            menu.menuSize.height.roundToInt(),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            BASE_WINDOW_FLAGS or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.LEFT
            x = menuPosition.x.roundToInt()
            y = menuPosition.y.roundToInt()
        }

        try {
            windowManager.addView(menu, params)
        } catch (error: RuntimeException) {
            Log.w(TAG, "Unable to show Quick Ball menu", error)
            return
        }
        menuView = menu
        menuOpen = true
        overlay.setMenuOpen(true)
    }

    private fun closeMenu() {
        if (!menuOpen && menuView == null) return
        removeMenuView()
    }

    private fun removeMenuView() {
        val menu = menuView
        menuView = null
        menuOpen = false
        overlayView?.setMenuOpen(false)
        if (menu == null) return
        try {
            windowManager.removeViewImmediate(menu)
        } catch (error: RuntimeException) {
            Log.w(TAG, "Quick Ball menu was already removed", error)
        }
    }

    private fun moveOrb(target: QuickBallPoint) {
        val overlay = overlayView ?: return
        val params = windowParams ?: return

        val clamped = QuickBallGeometry.clampOrb(target, overlay.orbSizePx, safeArea)
        orbPosition = clamped
        params.x = clamped.x.roundToInt()
        params.y = clamped.y.roundToInt()
        updateOverlayLayout(overlay, params)
    }

    private fun updateOverlayLayout(
        overlay: QuickBallOverlayView,
        params: WindowManager.LayoutParams,
    ) {
        try {
            windowManager.updateViewLayout(overlay, params)
        } catch (error: RuntimeException) {
            Log.w(TAG, "Unable to update Quick Ball overlay", error)
            hideQuickBall()
        }
    }

    private fun removeOverlay() {
        removeMenuView()
        val overlay = overlayView ?: return
        if (overlayAdded) {
            try {
                windowManager.removeViewImmediate(overlay)
            } catch (error: RuntimeException) {
                Log.w(TAG, "Quick Ball overlay was already removed", error)
            }
        }
        overlayView = null
        windowParams = null
        overlayAdded = false
        menuOpen = false
    }

    private fun openRune() {
        closeMenu()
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
        }
    }

    private fun computeSafeArea(): QuickBallRect {
        val density = resources.displayMetrics.density
        val margin = SAFE_AREA_MARGIN_DP * density

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val metrics = windowManager.currentWindowMetrics
            val bounds = metrics.bounds
            val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout(),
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

        private const val BASE_WINDOW_FLAGS =
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
    }
}
