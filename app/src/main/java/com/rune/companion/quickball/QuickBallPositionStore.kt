package com.rune.companion.quickball

import android.content.Context

class QuickBallPositionStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    fun load(): QuickBallFraction {
        val x = preferences.getFloat(KEY_X, DEFAULT_X)
        val y = preferences.getFloat(KEY_Y, DEFAULT_Y)
        return QuickBallFraction(
            x = x.coerceIn(0f, 1f),
            y = y.coerceIn(0f, 1f),
        )
    }

    fun save(fraction: QuickBallFraction) {
        preferences.edit()
            .putFloat(KEY_X, fraction.x.coerceIn(0f, 1f))
            .putFloat(KEY_Y, fraction.y.coerceIn(0f, 1f))
            .apply()
    }

    fun saveForRestore(fraction: QuickBallFraction): Boolean =
        preferences.edit()
            .putFloat(KEY_X, fraction.x.coerceIn(0f, 1f))
            .putFloat(KEY_Y, fraction.y.coerceIn(0f, 1f))
            .commit()

    private companion object {
        const val PREFERENCES_NAME = "quick_ball_position"
        const val KEY_X = "x_fraction"
        const val KEY_Y = "y_fraction"
        const val DEFAULT_X = 1f
        const val DEFAULT_Y = 0.33f
    }
}
