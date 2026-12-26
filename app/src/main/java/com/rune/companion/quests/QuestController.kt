package com.rune.companion.quests

import android.content.Context
import com.rune.companion.behavior.RuneBehaviorEvent
import com.rune.companion.behavior.RuneBehaviorEventType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

data class DailyQuestsUiState(
    val activeDate: String? = null,
    val quests: List<DailyQuestItem> = emptyList(),
    val loaded: Boolean = false,
)

object QuestController {
    private val _uiState = MutableStateFlow(DailyQuestsUiState())
    val uiState: StateFlow<DailyQuestsUiState> = _uiState.asStateFlow()

    private var state = DailyQuestState()
    private var loaded = false

    fun refresh(context: Context) {
        val today = todayIsoDate()
        val current = loadStateIfNeeded(context)
        val updated = DailyQuestEngine.ensureCurrentDay(current, today, DailyQuestCatalog.quests)
        applyState(context, updated)
    }

    fun reload(context: Context) {
        loaded = false
        refresh(context)
    }

    fun recordEvent(context: Context, event: QuestEvent) {
        val today = todayIsoDate()
        val current = loadStateIfNeeded(context)
        val updated = DailyQuestEngine.recordEvent(current, event, today, DailyQuestCatalog.quests)
        applyState(context, updated)
    }

    fun claim(
        context: Context,
        questId: String,
        onBehaviorEvent: (RuneBehaviorEvent) -> Boolean = { false },
    ): ClaimResult {
        val today = todayIsoDate()
        val current = loadStateIfNeeded(context)
        val outcome = DailyQuestEngine.claim(
            state = current,
            questId = questId,
            today = today,
            claimedAtEpochMillis = System.currentTimeMillis(),
            catalog = DailyQuestCatalog.quests,
        )
        val saved = applyState(context, outcome.state)
        questClaimedBehaviorEvents(
            result = outcome.result,
            saved = saved,
            date = today,
            questId = questId,
        ).forEach { event -> onBehaviorEvent(event) }
        return outcome.result
    }

    private fun loadStateIfNeeded(context: Context): DailyQuestState {
        if (!loaded) {
            state = store(context).load(DailyQuestCatalog.quests)
            loaded = true
        }
        return state
    }

    private fun applyState(context: Context, updated: DailyQuestState): Boolean {
        var saved = true
        if (updated != state) {
            saved = store(context).save(updated, DailyQuestCatalog.quests)
            state = updated
        }
        _uiState.value = DailyQuestsUiState(
            activeDate = updated.activeDate,
            quests = DailyQuestEngine.items(updated, DailyQuestCatalog.quests),
            loaded = true,
        )
        return saved
    }

    private fun store(context: Context): QuestStateStore =
        QuestStateStore(context.applicationContext)

    private fun todayIsoDate(): String = LocalDate.now().toString()
}

internal fun questClaimedBehaviorEvents(
    result: ClaimResult,
    saved: Boolean,
    date: String,
    questId: String,
): List<RuneBehaviorEvent> {
    if (result != ClaimResult.CLAIMED || !saved) return emptyList()
    return listOf(
        RuneBehaviorEvent(
            type = RuneBehaviorEventType.QuestClaimed,
            identity = "quest-claimed:$date|$questId",
        ),
    )
}
