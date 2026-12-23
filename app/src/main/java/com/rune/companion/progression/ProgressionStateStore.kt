package com.rune.companion.progression

import android.content.Context

class ProgressionStateStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    fun load(): ProgressionState {
        val totalXp = preferences.getLong(KEY_TOTAL_XP, 0L).coerceAtLeast(0L)
        val processedClaims = preferences.getStringSet(KEY_PROCESSED_CLAIMS, emptySet())
            ?.filter { it.isNotBlank() }
            ?.toSet()
            .orEmpty()
        val pendingFrom = preferences.getInt(KEY_PENDING_LEVEL_UP_FROM, -1)
        val pendingTo = preferences.getInt(KEY_PENDING_LEVEL_UP_TO, -1)
        val pendingLevelUp = if (pendingFrom >= 1 && pendingTo > pendingFrom) {
            LevelUpEvent(previousLevel = pendingFrom, newLevel = pendingTo)
        } else {
            null
        }
        return ProgressionState(
            totalXp = totalXp,
            processedClaimKeys = processedClaims,
            pendingLevelUp = pendingLevelUp,
        )
    }

    fun save(state: ProgressionState): Boolean {
        val editor = preferences.edit()
        editor.putLong(KEY_TOTAL_XP, state.totalXp.coerceAtLeast(0L))
        editor.putStringSet(KEY_PROCESSED_CLAIMS, state.processedClaimKeys.toSet())
        val pending = state.pendingLevelUp
        if (pending == null) {
            editor.remove(KEY_PENDING_LEVEL_UP_FROM)
            editor.remove(KEY_PENDING_LEVEL_UP_TO)
        } else {
            editor.putInt(KEY_PENDING_LEVEL_UP_FROM, pending.previousLevel)
            editor.putInt(KEY_PENDING_LEVEL_UP_TO, pending.newLevel)
        }
        return editor.commit()
    }

    private companion object {
        const val PREFERENCES_NAME = "rune_progression_state"
        const val KEY_TOTAL_XP = "total_xp"
        const val KEY_PROCESSED_CLAIMS = "processed_claims"
        const val KEY_PENDING_LEVEL_UP_FROM = "pending_level_up_from"
        const val KEY_PENDING_LEVEL_UP_TO = "pending_level_up_to"
    }
}
