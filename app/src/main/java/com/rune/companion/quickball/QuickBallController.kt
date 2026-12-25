package com.rune.companion.quickball

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.rune.companion.RuneApplication
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object QuickBallController {
    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun overlayPermissionIntent(context: Context): Intent = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}"),
    )

    fun isAccessibilityEnabled(context: Context): Boolean =
        QuickBallAccessibilityService.isEnabled(context)

    fun accessibilitySettingsIntent(): Intent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun show(context: Context): Boolean {
        if (RuneApplication.recoveryBlocked) return false
        if (!canDrawOverlays(context)) return false
        val intent = Intent(context, QuickBallService::class.java)
            .setAction(QuickBallService.ACTION_SHOW)
        return try {
            ContextCompat.startForegroundService(context, intent)
            _isRunning.value = true
            true
        } catch (_: RuntimeException) {
            _isRunning.value = false
            false
        }
    }

    fun hide(context: Context) {
        val intent = Intent(context, QuickBallService::class.java)
            .setAction(QuickBallService.ACTION_HIDE)
        try {
            context.startService(intent)
        } catch (_: RuntimeException) {
            _isRunning.value = false
        }
    }

    internal fun setRunning(running: Boolean) {
        _isRunning.value = running
    }
}
