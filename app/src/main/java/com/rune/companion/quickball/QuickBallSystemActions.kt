package com.rune.companion.quickball

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.media.AudioManager
import android.os.Build

object QuickBallSystemActions {
    fun globalActionCode(action: QuickBallAction): Int? = when (action) {
        QuickBallAction.HOME -> AccessibilityService.GLOBAL_ACTION_HOME
        QuickBallAction.BACK -> AccessibilityService.GLOBAL_ACTION_BACK
        QuickBallAction.RECENTS -> AccessibilityService.GLOBAL_ACTION_RECENTS
        QuickBallAction.POWER_MENU -> AccessibilityService.GLOBAL_ACTION_POWER_DIALOG
        QuickBallAction.LOCK_SCREEN -> AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN
        else -> null
    }

    fun adjustMediaVolume(context: Context, raise: Boolean): Boolean {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && audioManager.isVolumeFixed) {
            return false
        }
        val direction = if (raise) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        return try {
            audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                direction,
                AudioManager.FLAG_SHOW_UI,
            )
            true
        } catch (_: RuntimeException) {
            false
        }
    }
}
