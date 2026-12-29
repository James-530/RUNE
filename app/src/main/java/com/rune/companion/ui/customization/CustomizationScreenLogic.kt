package com.rune.companion.ui.customization

import com.rune.companion.customization.CosmeticItemUiState
import com.rune.companion.customization.CosmeticSlot
import com.rune.companion.customization.CustomizationCatalog
import com.rune.companion.customization.CustomizationUiState
import com.rune.companion.customization.EquipResult
import com.rune.companion.customization.EquippedCosmetics

enum class CustomizationNotice {
    LOCKED,
    SAVE_FAILED,
    EQUIP_FAILED,
}

enum class CustomizationItemStatus {
    EQUIPPED,
    LOCKED,
    UNLOCKED,
}

data class CustomizationScreenState(
    val selectedSlot: CosmeticSlot = CosmeticSlot.OUTFIT,
    val previewEquipped: EquippedCosmetics = EquippedCosmetics(),
    val notice: CustomizationNotice? = null,
)

object CustomizationScreenLogic {
    fun initialState(savedEquipped: EquippedCosmetics): CustomizationScreenState =
        CustomizationScreenState(previewEquipped = savedEquipped)

    fun syncSaved(
        state: CustomizationScreenState,
        savedEquipped: EquippedCosmetics,
    ): CustomizationScreenState = state.copy(
        previewEquipped = savedEquipped,
        notice = null,
    )

    fun leave(
        savedEquipped: EquippedCosmetics,
    ): CustomizationScreenState = initialState(savedEquipped)

    fun selectSlot(
        state: CustomizationScreenState,
        slot: CosmeticSlot,
    ): CustomizationScreenState = state.copy(
        selectedSlot = slot,
        notice = null,
    )

    fun selectItem(
        state: CustomizationScreenState,
        item: CosmeticItemUiState,
        availableItemIds: Set<String>,
    ): CustomizationScreenState {
        if (!canPreview(item, availableItemIds)) {
            return if (!item.unlockStatus.unlocked) {
                state.copy(notice = CustomizationNotice.LOCKED)
            } else {
                state
            }
        }
        return state.copy(
            selectedSlot = item.item.slot,
            previewEquipped = state.previewEquipped.with(
                item.item.slot,
                item.item.id,
            ),
            notice = null,
        )
    }

    fun canPreview(
        item: CosmeticItemUiState,
        availableItemIds: Set<String>,
    ): Boolean {
        val isDefault = item.item.id == CustomizationCatalog.defaultIdFor(item.item.slot)
        val isAvailable = isDefault || item.item.id in availableItemIds
        return isAvailable && item.unlockStatus.unlocked
    }

    fun visibleItems(
        items: List<CosmeticItemUiState>,
        availableItemIds: Set<String>,
    ): List<CosmeticItemUiState> = items.filter { item ->
        val isDefault = item.item.id == CustomizationCatalog.defaultIdFor(item.item.slot)
        isDefault || item.item.id in availableItemIds
    }

    fun statusFor(
        item: CosmeticItemUiState,
        savedEquipped: EquippedCosmetics,
    ): CustomizationItemStatus = when {
        savedEquipped.idFor(item.item.slot) == item.item.id ->
            CustomizationItemStatus.EQUIPPED
        !item.unlockStatus.unlocked -> CustomizationItemStatus.LOCKED
        else -> CustomizationItemStatus.UNLOCKED
    }

    fun isPreviewSelected(
        item: CosmeticItemUiState,
        state: CustomizationScreenState,
    ): Boolean = state.previewEquipped.idFor(item.item.slot) == item.item.id

    fun canEquip(
        state: CustomizationScreenState,
        uiState: CustomizationUiState,
        availableItemIds: Set<String>,
    ): Boolean {
        val itemId = state.previewEquipped.idFor(state.selectedSlot)
        val item = uiState.items.firstOrNull {
            it.item.slot == state.selectedSlot && it.item.id == itemId
        } ?: return false
        return canPreview(item, availableItemIds)
    }

    fun canUnequip(
        state: CustomizationScreenState,
        savedEquipped: EquippedCosmetics,
    ): Boolean {
        val slot = state.selectedSlot
        return state.previewEquipped.idFor(slot) !=
            CustomizationCatalog.defaultIdFor(slot) ||
            savedEquipped.idFor(slot) != CustomizationCatalog.defaultIdFor(slot)
    }

    fun onEquipResult(
        state: CustomizationScreenState,
        savedEquipped: EquippedCosmetics,
        result: EquipResult,
    ): CustomizationScreenState = when (result) {
        EquipResult.EQUIPPED -> state.copy(
            previewEquipped = savedEquipped,
            notice = null,
        )

        EquipResult.LOCKED -> state.copy(notice = CustomizationNotice.LOCKED)
        EquipResult.SAVE_FAILED -> state.copy(notice = CustomizationNotice.SAVE_FAILED)
        EquipResult.UNKNOWN_ITEM,
        EquipResult.WRONG_SLOT,
        EquipResult.NOT_AVAILABLE,
        -> state.copy(notice = CustomizationNotice.EQUIP_FAILED)
    }

    fun onUnequipResult(
        state: CustomizationScreenState,
        savedEquipped: EquippedCosmetics,
        result: EquipResult,
    ): CustomizationScreenState = onEquipResult(
        state = state,
        savedEquipped = savedEquipped,
        result = result,
    )
}
