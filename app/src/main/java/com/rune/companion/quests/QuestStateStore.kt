package com.rune.companion.quests

import android.content.Context

class QuestStateStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    fun load(catalog: List<DailyQuestDefinition>): DailyQuestState {
        val activeDate = preferences.getString(KEY_ACTIVE_DATE, null)
        val progress = catalog.associate { definition ->
            val saved = preferences.getInt(progressKey(definition.id), 0)
            definition.id to saved.coerceIn(0, definition.target)
        }
        val claims = QuestLedgerCodec.decode(
            preferences.getStringSet(KEY_CLAIMS, emptySet()).orEmpty(),
        )
        return DailyQuestState(
            activeDate = activeDate,
            progressByQuestId = progress,
            claims = claims,
        )
    }

    fun save(state: DailyQuestState, catalog: List<DailyQuestDefinition>): Boolean {
        val editor = preferences.edit()
        if (state.activeDate == null) {
            editor.remove(KEY_ACTIVE_DATE)
        } else {
            editor.putString(KEY_ACTIVE_DATE, state.activeDate)
        }
        catalog.forEach { definition ->
            val progress = (state.progressByQuestId[definition.id] ?: 0)
                .coerceIn(0, definition.target)
            editor.putInt(progressKey(definition.id), progress)
        }
        editor.putStringSet(KEY_CLAIMS, QuestLedgerCodec.encodeAll(state.claims))
        return editor.commit()
    }

    private fun progressKey(questId: String): String = "$KEY_PROGRESS_PREFIX$questId"

    private companion object {
        const val PREFERENCES_NAME = "rune_quest_state"
        const val KEY_ACTIVE_DATE = "active_date"
        const val KEY_PROGRESS_PREFIX = "progress_"
        const val KEY_CLAIMS = "claims"
    }
}
