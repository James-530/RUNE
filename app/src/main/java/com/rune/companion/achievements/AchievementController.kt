package com.rune.companion.achievements

import android.content.Context
import android.util.Log
import com.rune.companion.behavior.RuneBehaviorEvent
import com.rune.companion.behavior.RuneBehaviorEventType
import com.rune.companion.progression.ProgressionEngine
import com.rune.companion.progression.ProgressionStateStore
import com.rune.companion.quests.DailyQuestCatalog
import com.rune.companion.quests.QuestStateStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AchievementsUiState(
    val loaded: Boolean = false,
    val items: List<AchievementItem> = emptyList(),
    val unlockedCount: Int = 0,
    val totalCount: Int = AchievementCatalog.achievements.size,
)

object AchievementController {
    private const val TAG = "AchievementController"

    private val _uiState = MutableStateFlow(AchievementsUiState())
    val uiState: StateFlow<AchievementsUiState> = _uiState.asStateFlow()

    private var state = AchievementState()
    private var loaded = false

    fun refresh(
        context: Context,
        onBehaviorEvent: (RuneBehaviorEvent) -> Boolean = { false },
    ) {
        val appContext = context.applicationContext
        val store = AchievementStateStore(appContext)
        val current = loadStateIfNeeded(store)
        val claims = QuestStateStore(appContext).load(DailyQuestCatalog.quests).claims
        val totalXp = ProgressionStateStore(appContext).load().totalXp
        val snapshot = AchievementEngine.buildSnapshot(
            claims = claims,
            level = ProgressionEngine.levelForXp(totalXp),
        )
        val result = AchievementEngine.synchronizeAndSave(current, snapshot) { updated ->
            store.save(updated)
        }
        if (result.saved) {
            state = result.state
        } else {
            Log.w(TAG, "Unable to save achievements; keeping last saved state")
        }
        publish(state, snapshot)
        achievementUnlockedBehaviorEvents(
            saved = result.saved,
            newlyUnlockedIds = result.newlyUnlockedIds,
        ).forEach { event -> onBehaviorEvent(event) }
    }

    fun reload(context: Context) {
        loaded = false
        refresh(context)
    }

    private fun loadStateIfNeeded(store: AchievementStateStore): AchievementState {
        if (!loaded) {
            state = store.load()
            loaded = true
        }
        return state
    }

    private fun publish(
        current: AchievementState,
        snapshot: AchievementSnapshot,
    ) {
        val items = AchievementEngine.buildItems(current, snapshot)
        _uiState.value = AchievementsUiState(
            loaded = true,
            items = items,
            unlockedCount = items.count { it.unlocked },
            totalCount = items.size,
        )
    }
}

internal fun achievementUnlockedBehaviorEvents(
    saved: Boolean,
    newlyUnlockedIds: Set<String>,
): List<RuneBehaviorEvent> {
    if (!saved || newlyUnlockedIds.isEmpty()) return emptyList()
    return AchievementCatalog.achievements
        .map { it.id }
        .filter { it in newlyUnlockedIds }
        .map { id ->
            RuneBehaviorEvent(
                type = RuneBehaviorEventType.AchievementUnlocked,
                identity = "achievement-unlocked:$id",
            )
        }
}
