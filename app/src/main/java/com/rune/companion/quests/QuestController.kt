package com.rune.companion.quests

import android.content.Context
import com.rune.companion.behavior.RuneBehaviorEvent
import com.rune.companion.behavior.RuneBehaviorEventType
import com.rune.companion.memory.EchoArchiveController
import com.rune.companion.memory.MemoryCatalog
import com.rune.companion.memory.MemoryEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

data class DailyQuestsUiState(
    val activeDate: String? = null,
    val quests: List<DailyQuestItem> = emptyList(),
    val presentation: DailyQuestPresentation = DailyQuestPresentation(),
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

    fun recordEvent(
        context: Context,
        event: QuestEvent,
        onBehaviorEvent: (RuneBehaviorEvent) -> Boolean = { false },
    ) {
        val today = todayIsoDate()
        val current = loadStateIfNeeded(context)
        val updated = DailyQuestEngine.recordEvent(current, event, today, DailyQuestCatalog.quests)
        val saved = applyState(context, updated)
        if (saved) {
            EchoArchiveController.recordAll(
                context = context.applicationContext,
                newMemories = questProgressionArchiveMemories(
                    saved = saved,
                    date = today,
                    previousState = current,
                    updatedState = updated,
                    catalog = DailyQuestCatalog.quests,
                    recordedAtEpochMillis = System.currentTimeMillis(),
                ),
            )
        }
        val behaviorEvents = dailyActivityCompletedBehaviorEvents(
            saved = saved,
            date = today,
            event = event,
            previousState = current,
            updatedState = updated,
            catalog = DailyQuestCatalog.quests,
        ) + questProgressBehaviorEvents(
            saved = saved,
            date = today,
            event = event,
            previousState = current,
            updatedState = updated,
            catalog = DailyQuestCatalog.quests,
        )
        behaviorEvents.forEach { behaviorEvent -> onBehaviorEvent(behaviorEvent) }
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
        val allQuestsClaimed = outcome.result == ClaimResult.CLAIMED &&
            DailyQuestCatalog.quests.isNotEmpty() &&
            DailyQuestCatalog.quests.all { candidate ->
                DailyQuestEngine.isClaimed(outcome.state, candidate.id)
            }
        questClaimedBehaviorEvents(
            result = outcome.result,
            saved = saved,
            date = today,
            questId = questId,
            allDailyQuestsClaimed = allQuestsClaimed,
        ).forEach { event -> onBehaviorEvent(event) }
        if (outcome.result == ClaimResult.CLAIMED && saved) {
            val definition = DailyQuestCatalog.quests.firstOrNull { it.id == questId }
            EchoArchiveController.recordAll(
                context = context.applicationContext,
                newMemories = questClaimArchiveMemories(
                    result = outcome.result,
                    saved = saved,
                    date = today,
                    questId = questId,
                    rewardXp = definition?.rewardXp ?: 0,
                    allDailyQuestsClaimed = allQuestsClaimed,
                    recordedAtEpochMillis = System.currentTimeMillis(),
                ),
            )
        }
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
        val presentation = QuestPresentationEngine.build(
            state = updated,
            catalog = DailyQuestCatalog.quests,
        )
        _uiState.value = DailyQuestsUiState(
            activeDate = updated.activeDate,
            quests = presentation.items.map { it.quest },
            presentation = presentation,
            loaded = true,
        )
        return saved
    }

    private fun store(context: Context): QuestStateStore =
        QuestStateStore(context.applicationContext)

    private fun todayIsoDate(): String = LocalDate.now().toString()
}

internal fun questClaimArchiveMemories(
    result: ClaimResult,
    saved: Boolean,
    date: String,
    questId: String,
    rewardXp: Int,
    allDailyQuestsClaimed: Boolean,
    recordedAtEpochMillis: Long,
): List<MemoryEntry> {
    if (result != ClaimResult.CLAIMED || !saved || date.isBlank()) return emptyList()
    val memories = mutableListOf(
        MemoryCatalog.questClaimed(
            date = date,
            questId = questId,
            rewardXp = rewardXp,
            recordedAtEpochMillis = recordedAtEpochMillis,
        ),
    )
    if (allDailyQuestsClaimed) {
        memories += MemoryCatalog.questMilestone(
            date = date,
            recordedAtEpochMillis = recordedAtEpochMillis,
        )
    }
    return memories
}

internal fun questClaimedBehaviorEvents(
    result: ClaimResult,
    saved: Boolean,
    date: String,
    questId: String,
    allDailyQuestsClaimed: Boolean = false,
): List<RuneBehaviorEvent> {
    if (result != ClaimResult.CLAIMED || !saved) return emptyList()
    if (allDailyQuestsClaimed) {
        return listOf(
            RuneBehaviorEvent(
                type = RuneBehaviorEventType.AllDailyQuestsCompleted,
                identity = "all-daily-quests-completed:$date",
            ),
        )
    }
    return listOf(
        RuneBehaviorEvent(
            type = RuneBehaviorEventType.QuestClaimed,
            identity = "quest-claimed:$date|$questId",
        ),
    )
}

internal fun questProgressBehaviorEvents(
    saved: Boolean,
    date: String,
    event: QuestEvent,
    previousState: DailyQuestState,
    updatedState: DailyQuestState,
    catalog: List<DailyQuestDefinition>,
): List<RuneBehaviorEvent> {
    if (!saved) return emptyList()
    val definition = catalog.firstOrNull { it.event == event } ?: return emptyList()
    if (updatedState.activeDate != date) return emptyList()
    val previousProgress = if (previousState.activeDate == date) {
        previousState.progressByQuestId[definition.id] ?: 0
    } else {
        0
    }
    val updatedProgress = updatedState.progressByQuestId[definition.id] ?: 0
    if (updatedProgress <= previousProgress || updatedProgress >= definition.target) {
        return emptyList()
    }
    if (DailyQuestEngine.isClaimed(updatedState, definition.id)) return emptyList()
    return listOf(
        RuneBehaviorEvent(
            type = RuneBehaviorEventType.QuestProgress,
            identity = "quest-progress:$date|${definition.id}|$updatedProgress",
        ),
    )
}

internal fun questProgressionArchiveMemories(
    saved: Boolean,
    date: String,
    previousState: DailyQuestState,
    updatedState: DailyQuestState,
    catalog: List<DailyQuestDefinition>,
    recordedAtEpochMillis: Long,
): List<MemoryEntry> {
    if (!saved || date.isBlank() || updatedState.activeDate != date) return emptyList()
    if (catalog.isEmpty()) return emptyList()
    if (!DailyQuestEngine.items(updatedState, catalog).all { it.completed }) return emptyList()
    val previousAllCompleted = previousState.activeDate == date &&
        DailyQuestEngine.items(previousState, catalog).all { it.completed }
    if (previousAllCompleted) return emptyList()
    return listOf(
        MemoryCatalog.questMilestone(
            date = date,
            recordedAtEpochMillis = recordedAtEpochMillis,
        ),
    )
}

internal fun dailyActivityCompletedBehaviorEvents(
    saved: Boolean,
    date: String,
    event: QuestEvent,
    previousState: DailyQuestState,
    updatedState: DailyQuestState,
    catalog: List<DailyQuestDefinition>,
): List<RuneBehaviorEvent> {
    if (!saved) return emptyList()
    val definition = catalog.firstOrNull { it.event == event } ?: return emptyList()
    if (updatedState.activeDate != date) return emptyList()
    val previousProgress = if (previousState.activeDate == date) {
        previousState.progressByQuestId[definition.id] ?: 0
    } else {
        0
    }
    val updatedProgress = updatedState.progressByQuestId[definition.id] ?: 0
    if (previousProgress >= definition.target || updatedProgress < definition.target) {
        return emptyList()
    }
    if (DailyQuestEngine.isClaimed(updatedState, definition.id)) return emptyList()
    return listOf(
        RuneBehaviorEvent(
            type = RuneBehaviorEventType.DailyActivityCompleted,
            identity = "daily-completed:$date|${definition.id}",
        ),
    )
}
