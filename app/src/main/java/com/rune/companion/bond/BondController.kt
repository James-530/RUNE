package com.rune.companion.bond

import android.content.Context
import android.util.Log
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

    fun refresh(context: Context) {
        val appContext = context.applicationContext
        val store = BondStateStore(appContext)
        val current = loadStateIfNeeded(store)
        val claims = QuestStateStore(appContext)
            .load(DailyQuestCatalog.quests)
            .claims
        val updated = BondEngine.synchronizeClaims(current, claims)
        applyState(store, updated)
    }

    fun reload(context: Context) {
        loaded = false
        refresh(context)
    }

    fun recordDailyVisit(context: Context) {
        val store = BondStateStore(context.applicationContext)
        val current = loadStateIfNeeded(store)
        val updated = BondEngine.recordDailyVisit(current, todayIsoDate())
        applyState(store, updated)
    }

    fun recordInteraction(context: Context) {
        val store = BondStateStore(context.applicationContext)
        val current = loadStateIfNeeded(store)
        val updated = BondEngine.recordInteraction(current, todayIsoDate())
        applyState(store, updated)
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

    private fun applyState(store: BondStateStore, updated: BondState) {
        if (updated == state) {
            publish(state)
            return
        }
        if (store.save(updated)) {
            state = updated
        } else {
            Log.w(TAG, "Unable to save bond state; keeping last saved state")
        }
        publish(state)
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
