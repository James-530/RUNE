package com.rune.companion.quickball

import android.content.Context

class QuickBallItemsStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    fun load(): Set<QuickBallAction> =
        QuickBallItemSelection.sanitize(preferences.getStringSet(KEY_ENABLED, null))

    fun save(enabled: Set<QuickBallAction>): Boolean =
        preferences.edit()
            .putStringSet(KEY_ENABLED, QuickBallItemSelection.encode(enabled))
            .commit()

    private companion object {
        const val PREFERENCES_NAME = "quick_ball_items"
        const val KEY_ENABLED = "enabled_items"
    }
}
