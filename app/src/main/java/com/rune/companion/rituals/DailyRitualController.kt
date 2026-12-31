package com.rune.companion.rituals

import android.content.Context
import android.util.Log
import com.rune.companion.behavior.RuneBehaviorEvent
import com.rune.companion.bond.BondController
import com.rune.companion.memory.EchoArchiveController
import com.rune.companion.memory.MemoryCatalog
import com.rune.companion.memory.MemoryEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

data class DailyRitualUiState(
    val loaded: Boolean = false,
    val activeDate: String? = null,
    val items: List<DailyRitualItem> = emptyList(),
    val completedCount: Int = 0,
    val totalCount: Int = DailyRitualId.entries.size,
) {
    val allComplete: Boolean
        get() = loaded && totalCount > 0 && completedCount >= totalCount
}

object DailyRitualController {
    private const val TAG = "DailyRitualController"

    private val _uiState = MutableStateFlow(DailyRitualUiState())
    val uiState: StateFlow<DailyRitualUiState> = _uiState.asStateFlow()

    private var state = DailyRitualState()
    private var loaded = false

    fun refresh(context: Context) {
        val store = DailyRitualStateStore(context.applicationContext)
        val current = loadStateIfNeeded(store)
        val today = todayIsoDate()
        val updated = DailyRitualEngine.ensureCurrentDay(current, today)
        applyState(store, updated)
    }

    fun reload(context: Context) {
        loaded = false
        refresh(context)
    }

    fun complete(
        context: Context,
        ritualId: DailyRitualId,
        onBehaviorEvent: (RuneBehaviorEvent) -> Boolean = { false },
    ): DailyRitualCompletionResult {
        val appContext = context.applicationContext
        val store = DailyRitualStateStore(appContext)
        val current = loadStateIfNeeded(store)
        val today = todayIsoDate()
        val outcome = DailyRitualEngine.complete(
            state = current,
            today = today,
            ritualId = ritualId,
        )
        if (outcome.result != DailyRitualCompletionResult.COMPLETED) {
            applyState(store, outcome.state)
            return outcome.result
        }
        val saved = applyState(store, outcome.state)
        if (saved) {
            val allRitualsComplete =
                outcome.state.completedIds.size >= DailyRitualId.entries.size
            EchoArchiveController.recordAll(
                context = appContext,
                newMemories = dailyRitualArchiveMemories(
                    saved = saved,
                    result = outcome.result,
                    date = today,
                    ritualId = ritualId,
                    allRitualsComplete = allRitualsComplete,
                    recordedAtEpochMillis = System.currentTimeMillis(),
                ),
            )
            dailyRitualBehaviorEvents(
                saved = true,
                date = today,
                ritualId = ritualId,
            ).forEach { event -> onBehaviorEvent(event) }
            BondController.recordRitualCompletion(
                context = appContext,
                ritualKey = ritualId.key,
                onBehaviorEvent = onBehaviorEvent,
            )
        }
        return outcome.result
    }

    private fun loadStateIfNeeded(store: DailyRitualStateStore): DailyRitualState {
        if (!loaded) {
            state = store.load()
            loaded = true
        }
        return state
    }

    private fun applyState(store: DailyRitualStateStore, updated: DailyRitualState): Boolean {
        var saved = true
        if (updated != state) {
            saved = store.save(updated)
            if (saved) {
                state = updated
            } else {
                Log.w(TAG, "Unable to save daily ritual state; keeping last saved state")
            }
        }
        publish(state)
        return saved
    }

    private fun publish(current: DailyRitualState) {
        val today = current.activeDate ?: todayIsoDate()
        val items = DailyRitualEngine.items(current, today)
        _uiState.value = DailyRitualUiState(
            loaded = true,
            activeDate = current.activeDate,
            items = items,
            completedCount = items.count { it.completed },
            totalCount = items.size,
        )
    }

    private fun todayIsoDate(): String = LocalDate.now().toString()
}

internal fun dailyRitualArchiveMemories(
    saved: Boolean,
    result: DailyRitualCompletionResult,
    date: String,
    ritualId: DailyRitualId,
    allRitualsComplete: Boolean,
    recordedAtEpochMillis: Long,
): List<MemoryEntry> {
    if (!saved || result != DailyRitualCompletionResult.COMPLETED || date.isBlank()) {
        return emptyList()
    }
    val memories = mutableListOf(
        MemoryCatalog.dailyRitualCompleted(
            date = date,
            ritualKey = ritualId.key,
            recordedAtEpochMillis = recordedAtEpochMillis,
        ),
    )
    if (allRitualsComplete) {
        memories += MemoryCatalog.dailyRitualsComplete(
            date = date,
            recordedAtEpochMillis = recordedAtEpochMillis,
        )
    }
    return memories
}
