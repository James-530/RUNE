package com.rune.companion.quickball

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.rune.companion.R

enum class QuickBallAction(
    @param:DrawableRes val iconRes: Int,
    @param:StringRes val labelRes: Int,
    val requiresAccessibility: Boolean,
) {
    HOME(
        iconRes = R.drawable.ic_quick_ball_action_home,
        labelRes = R.string.quick_ball_action_home,
        requiresAccessibility = true,
    ),
    BACK(
        iconRes = R.drawable.ic_quick_ball_action_back,
        labelRes = R.string.quick_ball_action_back,
        requiresAccessibility = true,
    ),
    RECENTS(
        iconRes = R.drawable.ic_quick_ball_action_recents,
        labelRes = R.string.quick_ball_action_recents,
        requiresAccessibility = true,
    ),
    POWER_MENU(
        iconRes = R.drawable.ic_quick_ball_action_power,
        labelRes = R.string.quick_ball_action_power_menu,
        requiresAccessibility = true,
    ),
    LOCK_SCREEN(
        iconRes = R.drawable.ic_quick_ball_action_lock,
        labelRes = R.string.quick_ball_action_lock_screen,
        requiresAccessibility = true,
    ),
    VOLUME_UP(
        iconRes = R.drawable.ic_quick_ball_action_volume_up,
        labelRes = R.string.quick_ball_action_volume_up,
        requiresAccessibility = false,
    ),
    VOLUME_DOWN(
        iconRes = R.drawable.ic_quick_ball_action_volume_down,
        labelRes = R.string.quick_ball_action_volume_down,
        requiresAccessibility = false,
    ),
    SCREENSHOT(
        iconRes = R.drawable.ic_quick_ball_action_screenshot,
        labelRes = R.string.quick_ball_action_screenshot,
        requiresAccessibility = true,
    ),
    OPEN_RUNE(
        iconRes = R.drawable.ic_quick_ball_action_open_rune,
        labelRes = R.string.quick_ball_action_open_rune,
        requiresAccessibility = false,
    ),
    HIDE_QUICK_BALL(
        iconRes = R.drawable.ic_quick_ball_action_hide,
        labelRes = R.string.quick_ball_action_hide_quick_ball,
        requiresAccessibility = false,
    );

    companion object {
        val wheelOrder: List<QuickBallAction> = entries.toList()
    }
}

object QuickBallActionRules {
    fun isAvailable(
        action: QuickBallAction,
        accessibilityConnected: Boolean,
        sdkInt: Int,
    ): Boolean {
        if (action.requiresAccessibility && !accessibilityConnected) return false
        return when (action) {
            QuickBallAction.LOCK_SCREEN -> sdkInt >= 28
            QuickBallAction.SCREENSHOT -> sdkInt >= 30
            else -> true
        }
    }

    fun unavailableReason(
        action: QuickBallAction,
        accessibilityConnected: Boolean,
        sdkInt: Int,
    ): QuickBallActionUnavailableReason? {
        if (isAvailable(action, accessibilityConnected, sdkInt)) return null
        return if (action.requiresAccessibility && !accessibilityConnected) {
            QuickBallActionUnavailableReason.ACCESSIBILITY
        } else {
            QuickBallActionUnavailableReason.ANDROID_VERSION
        }
    }

    fun keepsMenuOpen(action: QuickBallAction): Boolean =
        action == QuickBallAction.VOLUME_UP || action == QuickBallAction.VOLUME_DOWN
}

enum class QuickBallActionUnavailableReason {
    ACCESSIBILITY,
    ANDROID_VERSION,
    SYSTEM_UNAVAILABLE,
}
