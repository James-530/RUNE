package com.rune.companion.bond

import android.content.Context

class BondStateStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    fun load(): BondState {
        val totalPoints = preferences.getLong(KEY_TOTAL_POINTS, 0L).coerceAtLeast(0L)
        val processedClaimKeys = preferences.getStringSet(KEY_PROCESSED_CLAIM_KEYS, emptySet())
            ?.filter { it.isNotBlank() }
            ?.toSet()
            .orEmpty()
        val lastVisitDate = preferences.getString(KEY_LAST_VISIT_DATE, null)
            ?.takeIf { it.isNotBlank() }
        val interactionDate = preferences.getString(KEY_INTERACTION_DATE, null)
            ?.takeIf { it.isNotBlank() }
        val interactionsToday = preferences.getInt(KEY_INTERACTIONS_TODAY, 0)
            .coerceIn(0, BondCatalog.DAILY_INTERACTION_CAP)
        val pendingMilestoneLevel = preferences.getInt(KEY_PENDING_MILESTONE_LEVEL, 0)
            .takeIf { level ->
                level > 1 && BondCatalog.levels.any { it.level == level }
            }
        val greetingDate = preferences.getString(KEY_GREETING_DATE, null)
            ?.takeIf { it.isNotBlank() }
        val questInteractionDate = preferences.getString(KEY_QUEST_INTERACTION_DATE, null)
            ?.takeIf { it.isNotBlank() }
        val processedRitualKeys = preferences.getStringSet(KEY_PROCESSED_RITUAL_KEYS, emptySet())
            ?.filter { it.isNotBlank() }
            ?.toSet()
            .orEmpty()
        return BondState(
            totalPoints = totalPoints,
            processedClaimKeys = processedClaimKeys,
            lastVisitDate = lastVisitDate,
            interactionDate = interactionDate,
            interactionsToday = interactionsToday,
            pendingMilestoneLevel = pendingMilestoneLevel,
            greetingDate = greetingDate,
            questInteractionDate = questInteractionDate,
            processedRitualKeys = processedRitualKeys,
        )
    }

    fun save(state: BondState): Boolean {
        val editor = preferences.edit()
        editor.putLong(KEY_TOTAL_POINTS, state.totalPoints.coerceAtLeast(0L))
        editor.putStringSet(KEY_PROCESSED_CLAIM_KEYS, state.processedClaimKeys.toSet())
        if (state.lastVisitDate == null) {
            editor.remove(KEY_LAST_VISIT_DATE)
        } else {
            editor.putString(KEY_LAST_VISIT_DATE, state.lastVisitDate)
        }
        if (state.interactionDate == null) {
            editor.remove(KEY_INTERACTION_DATE)
        } else {
            editor.putString(KEY_INTERACTION_DATE, state.interactionDate)
        }
        editor.putInt(
            KEY_INTERACTIONS_TODAY,
            state.interactionsToday.coerceIn(0, BondCatalog.DAILY_INTERACTION_CAP),
        )
        if (state.pendingMilestoneLevel == null) {
            editor.remove(KEY_PENDING_MILESTONE_LEVEL)
        } else {
            editor.putInt(KEY_PENDING_MILESTONE_LEVEL, state.pendingMilestoneLevel)
        }
        if (state.greetingDate == null) {
            editor.remove(KEY_GREETING_DATE)
        } else {
            editor.putString(KEY_GREETING_DATE, state.greetingDate)
        }
        if (state.questInteractionDate == null) {
            editor.remove(KEY_QUEST_INTERACTION_DATE)
        } else {
            editor.putString(KEY_QUEST_INTERACTION_DATE, state.questInteractionDate)
        }
        editor.putStringSet(KEY_PROCESSED_RITUAL_KEYS, state.processedRitualKeys.toSet())
        return editor.commit()
    }

    private companion object {
        const val PREFERENCES_NAME = "rune_bond_state"
        const val KEY_TOTAL_POINTS = "bond_points"
        const val KEY_PROCESSED_CLAIM_KEYS = "processed_claim_keys"
        const val KEY_LAST_VISIT_DATE = "last_visit_date"
        const val KEY_INTERACTION_DATE = "interaction_date"
        const val KEY_INTERACTIONS_TODAY = "interactions_today"
        const val KEY_PENDING_MILESTONE_LEVEL = "pending_milestone_level"
        const val KEY_GREETING_DATE = "greeting_date"
        const val KEY_QUEST_INTERACTION_DATE = "quest_interaction_date"
        const val KEY_PROCESSED_RITUAL_KEYS = "processed_ritual_keys"
    }
}
