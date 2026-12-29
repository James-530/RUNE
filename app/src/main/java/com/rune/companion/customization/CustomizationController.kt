package com.rune.companion.customization

import android.content.Context
import android.util.Log
import com.rune.companion.achievements.AchievementStateStore
import com.rune.companion.behavior.RuneBehaviorEvent
import com.rune.companion.behavior.RuneBehaviorEventType
import com.rune.companion.bond.BondEngine
import com.rune.companion.bond.BondStateStore
import com.rune.companion.progression.ProgressionEngine
import com.rune.companion.progression.ProgressionStateStore
import com.rune.companion.ui.customization.CustomizationArtwork
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CosmeticItemUiState(
    val item: CosmeticItem,
    val unlockStatus: UnlockStatus,
    val equipped: Boolean,
)

data class CustomizationUiState(
    val loaded: Boolean = false,
    val equipped: EquippedCosmetics = EquippedCosmetics(),
    val items: List<CosmeticItemUiState> = emptyList(),
)

class CustomizationControllerCore(
    private val store: CustomizationStateStore,
    private val snapshotProvider: () -> UnlockSnapshot,
    private val catalog: List<CosmeticItem> = CustomizationCatalog.items,
    uiStateFlow: MutableStateFlow<CustomizationUiState> = MutableStateFlow(CustomizationUiState()),
    private val onWarning: (String) -> Unit = {},
    private val availableItemIds: Set<String> = CustomizationCatalog.items.map { it.id }.toSet(),
) {
    val uiState: StateFlow<CustomizationUiState> = uiStateFlow.asStateFlow()

    private val _uiState = uiStateFlow
    private var state = CustomizationState()
    private var loaded = false
    private var equipTransitionSequence = 0L

    fun refresh() {
        val snapshot = snapshotProvider()
        val current = loadStateIfNeeded()
        state = CustomizationEngine.sanitize(current, snapshot, catalog)
        state = CustomizationState(
            equipped = CustomizationEngine.normalizeEquippedForAvailability(
                state.equipped,
                availableItemIds,
            ),
        )
        publish(state, snapshot)
    }

    fun reload() {
        loaded = false
        refresh()
    }

    fun equip(
        slot: CosmeticSlot,
        itemId: String,
        onBehaviorEvent: (RuneBehaviorEvent) -> Boolean = { false },
    ): EquipResult {
        val snapshot = snapshotProvider()
        val current = CustomizationEngine.sanitize(loadStateIfNeeded(), snapshot, catalog)
        state = current
        val outcome = CustomizationEngine.equip(
            state = current,
            slot = slot,
            itemId = itemId,
            snapshot = snapshot,
            catalog = catalog,
        )
        if (outcome.result != EquipResult.EQUIPPED) {
            publish(state, snapshot)
            return outcome.result
        }
        if (outcome.state == state) {
            publish(state, snapshot)
            return EquipResult.EQUIPPED
        }
        if (CustomizationEngine.normalizeEquippedForAvailability(
                outcome.state.equipped,
                availableItemIds,
            ) != outcome.state.equipped) {
            publish(state, snapshot)
            return EquipResult.NOT_AVAILABLE
        }
        return if (store.save(outcome.state.equipped)) {
            val fromId = state.equipped.idFor(slot)
            val toId = outcome.state.equipped.idFor(slot)
            state = outcome.state
            publish(state, snapshot)
            if (fromId != toId) {
                equipTransitionSequence += 1L
                onBehaviorEvent(
                    customizationChangedBehaviorEvent(
                        slot = slot,
                        fromId = fromId,
                        toId = toId,
                        sequence = equipTransitionSequence,
                    ),
                )
            }
            EquipResult.EQUIPPED
        } else {
            onWarning("Unable to save customization; keeping last saved state")
            publish(state, snapshot)
            EquipResult.SAVE_FAILED
        }
    }

    fun unequip(
        slot: CosmeticSlot,
        onBehaviorEvent: (RuneBehaviorEvent) -> Boolean = { false },
    ): EquipResult =
        equip(slot, CustomizationCatalog.defaultIdFor(slot), onBehaviorEvent)

    private fun loadStateIfNeeded(): CustomizationState {
        if (!loaded) {
            state = CustomizationState(
                equipped = CustomizationEngine.normalizeEquippedForAvailability(
                    store.load(),
                    availableItemIds,
                ),
            )
            loaded = true
        }
        return state
    }

    private fun publish(
        current: CustomizationState,
        snapshot: UnlockSnapshot,
    ) {
        val items = catalog.map { item ->
            CosmeticItemUiState(
                item = item,
                unlockStatus = CustomizationEngine.evaluateUnlock(item, snapshot),
                equipped = current.equipped.idFor(item.slot) == item.id,
            )
        }
        _uiState.value = CustomizationUiState(
            loaded = true,
            equipped = current.equipped,
            items = items,
        )
    }
}

object CustomizationController {
    private const val TAG = "CustomizationController"

    private val _uiState = MutableStateFlow(CustomizationUiState())
    val uiState: StateFlow<CustomizationUiState> = _uiState.asStateFlow()

    private var core: CustomizationControllerCore? = null
    private var coreContext: Context? = null

    fun refresh(context: Context) {
        coreFor(context).refresh()
    }

    fun reload(context: Context) {
        coreFor(context).reload()
    }

    fun equip(
        context: Context,
        slot: CosmeticSlot,
        itemId: String,
        onBehaviorEvent: (RuneBehaviorEvent) -> Boolean = { false },
    ): EquipResult = coreFor(context).equip(slot, itemId, onBehaviorEvent)

    fun unequip(
        context: Context,
        slot: CosmeticSlot,
        onBehaviorEvent: (RuneBehaviorEvent) -> Boolean = { false },
    ): EquipResult = coreFor(context).unequip(slot, onBehaviorEvent)

    private fun coreFor(context: Context): CustomizationControllerCore {
        val appContext = context.applicationContext
        val existing = core
        if (existing != null && coreContext === appContext) {
            return existing
        }
        val created = CustomizationControllerCore(
            store = CustomizationStateStore(appContext),
            snapshotProvider = { loadSnapshot(appContext) },
            uiStateFlow = _uiState,
            onWarning = { message -> Log.w(TAG, message) },
            availableItemIds = CustomizationArtwork.availableItemIds(appContext),
        )
        core = created
        coreContext = appContext
        return created
    }

    private fun loadSnapshot(context: Context): UnlockSnapshot {
        val bondProgress = BondEngine.progressFor(
            BondStateStore(context).load().totalPoints,
        )
        val levelProgress = ProgressionEngine.levelProgress(
            ProgressionStateStore(context).load().totalXp,
        )
        val achievementState = AchievementStateStore(context).load()
        return CustomizationEngine.buildSnapshot(
            bondProgress = bondProgress,
            levelProgress = levelProgress,
            achievementState = achievementState,
        )
    }
}

internal fun customizationChangedBehaviorEvent(
    slot: CosmeticSlot,
    fromId: String,
    toId: String,
    sequence: Long,
): RuneBehaviorEvent = RuneBehaviorEvent(
    type = RuneBehaviorEventType.CustomizationChanged,
    identity = "customization:${slot.name}:$fromId->$toId:$sequence",
)
