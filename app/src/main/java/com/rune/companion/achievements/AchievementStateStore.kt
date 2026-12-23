package com.rune.companion.achievements

import android.content.Context

class AchievementStateStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    fun load(): AchievementState {
        val unlocked = preferences.getStringSet(KEY_UNLOCKED_ACHIEVEMENTS, emptySet())
            ?.filter { it.isNotBlank() }
            ?.toSet()
            .orEmpty()
        return AchievementState(unlockedIds = unlocked)
    }

    fun save(state: AchievementState): Boolean {
        val unlockedCopy = state.unlockedIds.toSet()
        val editor = preferences.edit()
        editor.putStringSet(KEY_UNLOCKED_ACHIEVEMENTS, unlockedCopy)
        return editor.commit()
    }

    private companion object {
        const val PREFERENCES_NAME = "rune_achievement_state"
        const val KEY_UNLOCKED_ACHIEVEMENTS = "unlocked_achievements"
    }
}
