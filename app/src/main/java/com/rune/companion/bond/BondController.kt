package com.rune.companion.bond

import android.content.Context
import android.util.Log
import com.rune.companion.behavior.RuneBehaviorEvent
import com.rune.companion.behavior.RuneBehaviorEventType
import com.rune.companion.behavior.RuneDialogue
import com.rune.companion.memory.EchoArchiveController
import com.rune.companion.memory.MemoryCatalog
import com.rune.companion.memory.MemoryEntry
import com.rune.companion.quests.DailyQuestCatalog
import com.rune.companion.quests.QuestStateStore
import com.rune.companion.ui.character.RuneExpression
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
        recordBondMemories(appContext, saved, current, updated)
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
        recordBondMemories(context.applicationContext, saved, current, updated)
    }

    fun recordInteraction(
        context: Context,
        onBehaviorEvent: (RuneBehaviorEvent) -> Boolean = { false },
    ) {
        val appContext = context.applicationContext
        val store = BondStateStore(appContext)
        val current = loadStateIfNeeded(store)
        val today = todayIsoDate()
        val claims = QuestStateStore(appContext)
            .load(DailyQuestCatalog.quests)
            .claims
        val hasCompletedQuestToday = claims.any { it.date == today }
        val synced = BondEngine.synchronizeClaims(current, claims)
        val greeted = BondEngine.recordGreeting(synced, today)
        val updated = BondEngine.recordInteraction(
            state = greeted,
            today = today,
            hasCompletedQuestToday = hasCompletedQuestToday,
        )
        val saved = applyState(store, updated)
        bondMilestoneBehaviorEvents(
            saved = saved,
            previousPendingMilestoneLevel = current.pendingMilestoneLevel,
            newPendingMilestoneLevel = updated.pendingMilestoneLevel,
        ).forEach { event -> onBehaviorEvent(event) }
        recordBondMemories(appContext, saved, current, updated)
    }

    fun recordRitualCompletion(
        context: Context,
        ritualKey: String,
        onBehaviorEvent: (RuneBehaviorEvent) -> Boolean = { false },
    ) {
        val store = BondStateStore(context.applicationContext)
        val current = loadStateIfNeeded(store)
        val updated = BondEngine.recordRitualCompletion(
            state = current,
            today = todayIsoDate(),
            ritualKey = ritualKey,
        )
        val saved = applyState(store, updated)
        bondMilestoneBehaviorEvents(
            saved = saved,
            previousPendingMilestoneLevel = current.pendingMilestoneLevel,
            newPendingMilestoneLevel = updated.pendingMilestoneLevel,
        ).forEach { event -> onBehaviorEvent(event) }
        recordBondMemories(context.applicationContext, saved, current, updated)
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

    private fun recordBondMemories(
        context: Context,
        saved: Boolean,
        previous: BondState,
        updated: BondState,
    ) {
        if (!saved || updated == previous) return
        val today = todayIsoDate()
        EchoArchiveController.recordAll(
            context = context,
            newMemories = bondArchiveMemories(
                saved = saved,
                previous = previous,
                updated = updated,
                today = today,
                recordedAtEpochMillis = System.currentTimeMillis(),
            ),
        )
    }

    private fun todayIsoDate(): String = LocalDate.now().toString()
}

internal fun bondArchiveMemories(
    saved: Boolean,
    previous: BondState,
    updated: BondState,
    today: String,
    recordedAtEpochMillis: Long,
): List<MemoryEntry> {
    if (!saved || today.isBlank() || updated == previous) return emptyList()
    val memories = mutableListOf<MemoryEntry>()
    val previousLevel = BondEngine.progressFor(previous.totalPoints).level
    val updatedLevel = BondEngine.progressFor(updated.totalPoints).level
    if (updatedLevel > previousLevel) {
        for (level in (previousLevel + 1)..updatedLevel) {
            memories += MemoryCatalog.bondMilestone(
                date = today,
                level = level,
                recordedAtEpochMillis = recordedAtEpochMillis,
            )
        }
    }
    if (previous.interactionDate == null && updated.interactionDate != null) {
        memories += MemoryCatalog.firstInteraction(
            date = today,
            recordedAtEpochMillis = recordedAtEpochMillis,
        )
    }
    val previousInteractions = if (previous.interactionDate == today) {
        previous.interactionsToday
    } else {
        0
    }
    if (updated.interactionDate == today &&
        updated.interactionsToday >= BondCatalog.DAILY_INTERACTION_CAP &&
        previousInteractions < BondCatalog.DAILY_INTERACTION_CAP
    ) {
        memories += MemoryCatalog.companionMilestone(
            date = today,
            interactionCount = updated.interactionsToday,
            recordedAtEpochMillis = recordedAtEpochMillis,
        )
    }
    return memories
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
            expression = bondMilestoneExpression(newPendingMilestoneLevel),
            dialogue = bondMilestoneDialogue(newPendingMilestoneLevel),
        ),
    )
}

internal fun bondMilestoneDialogue(level: Int): RuneDialogue = when (level) {
    1 -> RuneDialogue.BondFirstSignal
    2 -> RuneDialogue.BondEcho
    3 -> RuneDialogue.BondResonance
    4 -> RuneDialogue.BondHarmony
    5 -> RuneDialogue.BondMystic
    else -> RuneDialogue.GrowingCloser
}

internal fun bondMilestoneExpression(level: Int): RuneExpression? = when (level) {
    2 -> RuneExpression.Curious
    3 -> RuneExpression.Happy
    4 -> RuneExpression.Happy
    5 -> RuneExpression.Surprised
    else -> null
}
