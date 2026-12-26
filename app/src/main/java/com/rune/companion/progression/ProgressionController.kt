package com.rune.companion.progression

import android.content.Context
import android.util.Log
import com.rune.companion.behavior.RuneBehaviorEvent
import com.rune.companion.behavior.RuneBehaviorEventType
import com.rune.companion.quests.DailyQuestCatalog
import com.rune.companion.quests.QuestStateStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ProgressionUiState(
    val loaded: Boolean = false,
    val progress: LevelProgress = LevelProgress(),
    val pendingLevelUp: LevelUpEvent? = null,
)

object ProgressionController {
    private const val TAG = "ProgressionController"

    private val _uiState = MutableStateFlow(ProgressionUiState())
    val uiState: StateFlow<ProgressionUiState> = _uiState.asStateFlow()

    private var state = ProgressionState()
    private var loaded = false

    fun refresh(
        context: Context,
        onBehaviorEvent: (RuneBehaviorEvent) -> Boolean = { false },
    ) {
        val appContext = context.applicationContext
        val store = ProgressionStateStore(appContext)
        val current = loadStateIfNeeded(store)
        val previousLevel = ProgressionEngine.levelForXp(current.totalXp)
        val claims = QuestStateStore(appContext).load(DailyQuestCatalog.quests).claims
        val result = ProgressionEngine.synchronizeAndSave(current, claims) { updated ->
            store.save(updated)
        }
        if (result.saved) {
            state = result.state
            progressionLevelUpBehaviorEvents(
                saved = result.saved,
                previousLevel = previousLevel,
                newLevel = ProgressionEngine.levelForXp(result.state.totalXp),
            ).forEach { event -> onBehaviorEvent(event) }
        } else {
            Log.w(TAG, "Unable to save progression; keeping last saved state")
        }
        publish(state)
    }

    fun reload(context: Context) {
        loaded = false
        refresh(context)
    }

    fun dismissLevelUp(context: Context) {
        val appContext = context.applicationContext
        val store = ProgressionStateStore(appContext)
        val current = loadStateIfNeeded(store)
        val result = ProgressionEngine.dismissPendingLevelUpAndSave(current) { updated ->
            store.save(updated)
        }
        if (result.saved) {
            state = result.state
            publish(state)
        } else {
            Log.w(TAG, "Unable to save level-up dismissal; keeping pending level-up")
        }
    }

    private fun loadStateIfNeeded(store: ProgressionStateStore): ProgressionState {
        if (!loaded) {
            state = store.load()
            loaded = true
        }
        return state
    }

    private fun publish(current: ProgressionState) {
        _uiState.value = ProgressionUiState(
            loaded = true,
            progress = ProgressionEngine.levelProgress(current.totalXp),
            pendingLevelUp = current.pendingLevelUp,
        )
    }
}

internal fun progressionLevelUpBehaviorEvents(
    saved: Boolean,
    previousLevel: Int,
    newLevel: Int,
): List<RuneBehaviorEvent> {
    if (!saved || newLevel <= previousLevel) return emptyList()
    return listOf(
        RuneBehaviorEvent(
            type = RuneBehaviorEventType.LevelUp,
            identity = "level-up:$newLevel",
        ),
    )
}
