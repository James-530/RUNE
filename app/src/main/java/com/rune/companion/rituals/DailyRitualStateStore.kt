package com.rune.companion.rituals

import android.content.Context

class DailyRitualStateStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    fun load(): DailyRitualState {
        val activeDate = preferences.getString(KEY_ACTIVE_DATE, null)
            ?.takeIf { it.isNotBlank() }
        val completedIds = preferences.getStringSet(KEY_COMPLETED_IDS, emptySet())
            .orEmpty()
            .mapNotNull { DailyRitualId.fromKey(it) }
            .toSet()
        return DailyRitualState(
            activeDate = activeDate,
            completedIds = completedIds,
        )
    }

    fun save(state: DailyRitualState): Boolean {
        val editor = preferences.edit()
        if (state.activeDate == null) {
            editor.remove(KEY_ACTIVE_DATE)
        } else {
            editor.putString(KEY_ACTIVE_DATE, state.activeDate)
        }
        editor.putStringSet(
            KEY_COMPLETED_IDS,
            state.completedIds.map { it.key }.toSet(),
        )
        return editor.commit()
    }

    private companion object {
        const val PREFERENCES_NAME = "rune_daily_rituals"
        const val KEY_ACTIVE_DATE = "active_date"
        const val KEY_COMPLETED_IDS = "completed_ids"
    }
}
