package com.rune.companion.bond

import android.content.Context
import android.util.Log
import com.rune.companion.behavior.RuneBehaviorEvent
import com.rune.companion.behavior.RuneBehaviorEventType
import com.rune.companion.quests.DailyQuestCatalog
import com.rune.companion.quests.QuestStateStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

data class BondUiState(
    val loaded: Boolean = false,
    val progress: BondProgress = BondEngine.progressFor(0L),
    val pendingMilestoneLevel: Int? = null,
)

object BondController {
    private const val TAG = "BondController"

    private val _uiState = MutableStateFlow(BondUiState())
    val uiState: StateFlow<BondUiState> = _uiState.asStateFlow()

    private var state = BondState()
    private var loaded = false

    /** Previous persisted visit date, captured before recordDailyVisit updates it. */
    var previousVisitDate: String? = null
        private set

    fun refresh(
        context: Context,
        onBehaviorEvent: (RuneBehaviorEvent) -> Boolean = { false },
    ) {
        val appContext = context.applicationContext
        val store = BondStateStore(appContext)
        val current = loadStateIfNeeded(store)
        val claims = QuestStateStore(appContext)
            .load(DailyQuestCatalog.quests)
            .claims
        val updated = BondEngine.synchronizeClaims(current, claims)
        val saved = applyState(store, updated)
        bondMilestoneBehaviorEvents(
            saved = saved,
            previousPendingMilestoneLevel = current.pendingMilestoneLevel,
            newPendingMilestoneLevel = updated.pendingMilestoneLevel,
        ).forEach { event -> onBehaviorEvent(event) }
    }

    fun reload(context: Context) {
        loaded = false
        refresh(context)
    }

    fun recordDailyVisit(
        context: Context,
        onBehaviorEvent: (RuneBehaviorEvent) -> Boolean = { false },
    ) {
        val store = BondStateStore(context.applicationContext)
        val current = loadStateIfNeeded(store)
        val today = todayIsoDate()
        if (current.lastVisitDate != today) {
            previousVisitDate = current.lastVisitDate
        }
        val updated = BondEngine.recordDailyVisit(current, today)
        val saved = applyState(store, updated)
        bondMilestoneBehaviorEvents(
            saved = saved,
            previousPendingMilestoneLevel = current.pendingMilestoneLevel,
            newPendingMilestoneLevel = updated.pendingMilestoneLevel,
        ).forEach { event -> onBehaviorEvent(event) }
    }

    fun recordInteraction(
        context: Context,
        onBehaviorEvent: (RuneBehaviorEvent) -> Boolean = { false },
    ) {
        val store = BondStateStore(context.applicationContext)
        val current = loadStateIfNeeded(store)
        val updated = BondEngine.recordInteraction(current, todayIsoDate())
        val saved = applyState(store, updated)
        bondMilestoneBehaviorEvents(
            saved = saved,
            previousPendingMilestoneLevel = current.pendingMilestoneLevel,
            newPendingMilestoneLevel = updated.pendingMilestoneLevel,
        ).forEach { event -> onBehaviorEvent(event) }
    }

    fun dismissMilestone(context: Context) {
        val store = BondStateStore(context.applicationContext)
        val current = loadStateIfNeeded(store)
        val updated = BondEngine.dismissMilestone(current)
        applyState(store, updated)
    }

    private fun loadStateIfNeeded(store: BondStateStore): BondState {
        if (!loaded) {
            state = store.load()
            loaded = true
        }
        return state
    }

    private fun applyState(store: BondStateStore, updated: BondState): Boolean {
        if (updated == state) {
            publish(state)
            return true
        }
        val saved = if (store.save(updated)) {
            state = updated
            true
        } else {
            Log.w(TAG, "Unable to save bond state; keeping last saved state")
            false
        }
        publish(state)
        return saved
    }

    private fun publish(current: BondState) {
        _uiState.value = BondUiState(
            loaded = true,
            progress = BondEngine.progressFor(current.totalPoints),
            pendingMilestoneLevel = current.pendingMilestoneLevel,
        )
    }

    private fun todayIsoDate(): String = LocalDate.now().toString()
}

internal fun bondMilestoneBehaviorEvents(
    saved: Boolean,
    previousPendingMilestoneLevel: Int?,
    newPendingMilestoneLevel: Int?,
): List<RuneBehaviorEvent> {
    if (!saved || newPendingMilestoneLevel == null) return emptyList()
    if (newPendingMilestoneLevel == previousPendingMilestoneLevel) return emptyList()
    return listOf(
        RuneBehaviorEvent(
            type = RuneBehaviorEventType.BondMilestone,
            identity = "bond-milestone:$newPendingMilestoneLevel",
        ),
    )
}
