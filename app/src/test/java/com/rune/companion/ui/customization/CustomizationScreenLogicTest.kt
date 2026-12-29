package com.rune.companion.ui.customization

import com.rune.companion.customization.CosmeticItemUiState
import com.rune.companion.ui.customization.CustomizationNotice
import com.rune.companion.customization.CosmeticSlot
import com.rune.companion.customization.CustomizationCatalog
import com.rune.companion.customization.CustomizationControllerCore
import com.rune.companion.customization.CustomizationPreferences
import com.rune.companion.customization.CustomizationStateStore
import com.rune.companion.customization.CustomizationUiState
import com.rune.companion.customization.EquipResult
import com.rune.companion.customization.EquippedCosmetics
import com.rune.companion.customization.UnlockSnapshot
import com.rune.companion.ui.character.RuneAssetPaths
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomizationScreenLogicTest {
    private class FakeCustomizationPreferences : CustomizationPreferences {
        val values = mutableMapOf<String, String>()
        var saveResult = true
        var saveCount = 0

        override fun getString(key: String): String? = values[key]

        override fun putStrings(values: Map<String, String?>): Boolean {
            saveCount++
            if (!saveResult) return false
            for ((key, value) in values) {
                if (value == null) {
                    this.values.remove(key)
                } else {
                    this.values[key] = value
                }
            }
            return true
        }
    }

    private val allAvailableIds: Set<String> =
        CustomizationCatalog.items.map { it.id }.toSet()

    private val defaultIds: Set<String> =
        CosmeticSlot.entries.map { CustomizationCatalog.defaultIdFor(it) }.toSet()

    private fun snapshot(
        bondLevel: Int = 1,
        playerLevel: Int = 1,
        achievements: Set<String> = emptySet(),
    ) = UnlockSnapshot(
        bondLevel = bondLevel,
        playerLevel = playerLevel,
        unlockedAchievementIds = achievements,
    )

    private fun controller(
        preferences: FakeCustomizationPreferences,
        snapshotProvider: () -> UnlockSnapshot,
    ) = CustomizationControllerCore(
        store = CustomizationStateStore(preferences),
        snapshotProvider = snapshotProvider,
    )

    private fun CustomizationUiState.itemState(itemId: String): CosmeticItemUiState =
        items.first { it.item.id == itemId }

    @Test
    fun selectingUnlockedItem_updatesPreviewWithoutSavingEquipment() {
        val preferences = FakeCustomizationPreferences()
        val controller = controller(preferences) { snapshot(bondLevel = 2) }
        controller.refresh()
        val saved = controller.uiState.value.equipped
        var screen = CustomizationScreenLogic.initialState(saved)
        val azure = controller.uiState.value.itemState(
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
        )
        val savesBefore = preferences.saveCount

        screen = CustomizationScreenLogic.selectItem(
            state = screen,
            item = azure,
            availableItemIds = allAvailableIds,
        )

        assertEquals(
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            screen.previewEquipped.outfitId,
        )
        assertTrue(CustomizationScreenLogic.isPreviewSelected(azure, screen))
        assertEquals(
            CustomizationItemStatus.UNLOCKED,
            CustomizationScreenLogic.statusFor(azure, saved),
        )
        assertEquals(saved, controller.uiState.value.equipped)
        assertEquals(savesBefore, preferences.saveCount)
        assertTrue(preferences.values.isEmpty())

        val restoredOnLeave = CustomizationScreenLogic.leave(
            controller.uiState.value.equipped,
        )
        assertEquals(saved, restoredOnLeave.previewEquipped)
    }

    @Test
    fun equipSavesPreview_andUnequipReturnsSlotToDefault() {
        val preferences = FakeCustomizationPreferences()
        val controller = controller(preferences) { snapshot(bondLevel = 2) }
        controller.refresh()
        var screen = CustomizationScreenLogic.initialState(
            controller.uiState.value.equipped,
        )
        val azure = controller.uiState.value.itemState(
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
        )
        screen = CustomizationScreenLogic.selectItem(screen, azure, allAvailableIds)

        val equipResult = controller.equip(
            slot = CosmeticSlot.OUTFIT,
            itemId = screen.previewEquipped.outfitId,
        )
        screen = CustomizationScreenLogic.onEquipResult(
            state = screen,
            savedEquipped = controller.uiState.value.equipped,
            result = equipResult,
        )

        assertEquals(EquipResult.EQUIPPED, equipResult)
        assertEquals(
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            preferences.values[CustomizationStateStore.KEY_EQUIPPED_OUTFIT],
        )
        assertEquals(
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            screen.previewEquipped.outfitId,
        )
        assertEquals(
            CustomizationItemStatus.EQUIPPED,
            CustomizationScreenLogic.statusFor(azure, controller.uiState.value.equipped),
        )
        assertNull(screen.notice)

        val unequipResult = controller.unequip(CosmeticSlot.OUTFIT)
        screen = CustomizationScreenLogic.onUnequipResult(
            state = screen,
            savedEquipped = controller.uiState.value.equipped,
            result = unequipResult,
        )

        assertEquals(EquipResult.EQUIPPED, unequipResult)
        assertEquals(
            CustomizationCatalog.DEFAULT_OUTFIT_ID,
            controller.uiState.value.equipped.outfitId,
        )
        assertEquals(
            CustomizationCatalog.DEFAULT_OUTFIT_ID,
            screen.previewEquipped.outfitId,
        )
        assertFalse(
            preferences.values.containsKey(CustomizationStateStore.KEY_EQUIPPED_OUTFIT),
        )
    }

    @Test
    fun lockedItem_cannotBePreviewedOrEquipped() {
        val preferences = FakeCustomizationPreferences()
        val controller = controller(preferences) { snapshot(bondLevel = 1) }
        controller.refresh()
        val initial = CustomizationScreenLogic.initialState(
            controller.uiState.value.equipped,
        )
        val locked = controller.uiState.value.itemState(
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
        )
        val savesBefore = preferences.saveCount

        val afterSelect = CustomizationScreenLogic.selectItem(
            state = initial,
            item = locked,
            availableItemIds = allAvailableIds,
        )

        assertFalse(CustomizationScreenLogic.canPreview(locked, allAvailableIds))
        assertEquals(initial.previewEquipped, afterSelect.previewEquipped)
        assertEquals(CustomizationNotice.LOCKED, afterSelect.notice)
        assertEquals(
            CustomizationItemStatus.LOCKED,
            CustomizationScreenLogic.statusFor(
                locked,
                controller.uiState.value.equipped,
            ),
        )

        val result = controller.equip(CosmeticSlot.OUTFIT, locked.item.id)
        assertEquals(EquipResult.LOCKED, result)
        assertEquals(savesBefore, preferences.saveCount)
        assertEquals(EquippedCosmetics(), controller.uiState.value.equipped)
        val afterEquip = CustomizationScreenLogic.onEquipResult(
            state = afterSelect,
            savedEquipped = controller.uiState.value.equipped,
            result = result,
        )
        assertEquals(CustomizationNotice.LOCKED, afterEquip.notice)
    }

    @Test
    fun saveFailure_keepsSavedEquipmentAndShowsError() {
        val preferences = FakeCustomizationPreferences()
        val controller = controller(preferences) { snapshot(bondLevel = 2) }
        controller.refresh()
        var screen = CustomizationScreenLogic.initialState(
            controller.uiState.value.equipped,
        )
        val azure = controller.uiState.value.itemState(
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
        )
        screen = CustomizationScreenLogic.selectItem(screen, azure, allAvailableIds)
        preferences.saveResult = false

        val result = controller.equip(
            slot = CosmeticSlot.OUTFIT,
            itemId = screen.previewEquipped.outfitId,
        )
        screen = CustomizationScreenLogic.onEquipResult(
            state = screen,
            savedEquipped = controller.uiState.value.equipped,
            result = result,
        )

        assertEquals(EquipResult.SAVE_FAILED, result)
        assertEquals(CustomizationNotice.SAVE_FAILED, screen.notice)
        assertEquals(
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            screen.previewEquipped.outfitId,
        )
        assertEquals(EquippedCosmetics(), controller.uiState.value.equipped)
        assertFalse(
            preferences.values.containsKey(CustomizationStateStore.KEY_EQUIPPED_OUTFIT),
        )

        val reopened = CustomizationScreenLogic.initialState(
            controller.uiState.value.equipped,
        )
        assertEquals(EquippedCosmetics(), reopened.previewEquipped)
    }

    @Test
    fun unequipSaveFailure_preservesSavedEquipmentAndShowsError() {
        val preferences = FakeCustomizationPreferences()
        val controller = controller(preferences) { snapshot(bondLevel = 2) }
        controller.refresh()
        assertEquals(
            EquipResult.EQUIPPED,
            controller.equip(
                CosmeticSlot.OUTFIT,
                CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            ),
        )
        var screen = CustomizationScreenLogic.initialState(
            controller.uiState.value.equipped,
        )
        preferences.saveResult = false

        val result = controller.unequip(CosmeticSlot.OUTFIT)
        screen = CustomizationScreenLogic.onUnequipResult(
            state = screen,
            savedEquipped = controller.uiState.value.equipped,
            result = result,
        )

        assertEquals(EquipResult.SAVE_FAILED, result)
        assertEquals(CustomizationNotice.SAVE_FAILED, screen.notice)
        assertEquals(
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            screen.previewEquipped.outfitId,
        )
        assertEquals(
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            controller.uiState.value.equipped.outfitId,
        )
        assertEquals(
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            preferences.values[CustomizationStateStore.KEY_EQUIPPED_OUTFIT],
        )
    }

    @Test
    fun lifecycleRefresh_updatesUnlockStatusAndRestoresSavedPreview() {
        val preferences = FakeCustomizationPreferences()
        var currentSnapshot = snapshot(bondLevel = 2)
        val controller = controller(preferences) { currentSnapshot }
        controller.refresh()
        assertEquals(
            EquipResult.EQUIPPED,
            controller.equip(
                CosmeticSlot.OUTFIT,
                CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            ),
        )
        var screen = CustomizationScreenLogic.initialState(
            controller.uiState.value.equipped,
        )
        screen = CustomizationScreenLogic.selectItem(
            state = screen,
            item = controller.uiState.value.itemState(
                CustomizationCatalog.DEFAULT_OUTFIT_ID,
            ),
            availableItemIds = allAvailableIds,
        )
        assertEquals(
            CustomizationCatalog.DEFAULT_OUTFIT_ID,
            screen.previewEquipped.outfitId,
        )

        currentSnapshot = snapshot(bondLevel = 1)
        controller.refresh()
        screen = CustomizationScreenLogic.syncSaved(
            state = screen,
            savedEquipped = controller.uiState.value.equipped,
        )

        assertEquals(
            CustomizationCatalog.DEFAULT_OUTFIT_ID,
            controller.uiState.value.equipped.outfitId,
        )
        assertEquals(
            CustomizationCatalog.DEFAULT_OUTFIT_ID,
            screen.previewEquipped.outfitId,
        )
        assertNull(screen.notice)
        val lowered = controller.uiState.value.itemState(
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
        )
        assertFalse(lowered.unlockStatus.unlocked)
        assertFalse(CustomizationScreenLogic.canPreview(lowered, allAvailableIds))

        currentSnapshot = snapshot(bondLevel = 2)
        controller.refresh()
        screen = CustomizationScreenLogic.syncSaved(
            state = screen,
            savedEquipped = controller.uiState.value.equipped,
        )

        assertTrue(
            controller.uiState.value.itemState(
                CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            ).unlockStatus.unlocked,
        )
        assertEquals(
            CustomizationCatalog.DEFAULT_OUTFIT_ID,
            screen.previewEquipped.outfitId,
        )
    }

    @Test
    fun artworkAvailability_alwaysKeepsDefaultsAndHidesMissingArtwork() {
        val azure = CustomizationCatalog.items.first {
            it.id == CustomizationCatalog.OUTFIT_AZURE_TRIM_ID
        }

        val withoutArtwork = CustomizationArtwork.visibleItemIds(
            catalog = CustomizationCatalog.items,
            assetExists = { false },
        )
        assertEquals(defaultIds, withoutArtwork)

        val withAzureOnly = CustomizationArtwork.visibleItemIds(
            catalog = CustomizationCatalog.items,
            assetExists = { path -> path == RuneAssetPaths.cosmetic(azure) },
        )
        assertEquals(defaultIds + azure.id, withAzureOnly)
    }

    @Test
    fun hiddenSavedCosmetic_cannotBeEquippedButSlotCanBeUnequipped() {
        val preferences = FakeCustomizationPreferences()
        preferences.values[CustomizationStateStore.KEY_EQUIPPED_OUTFIT] =
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID
        val controller = controller(preferences) { snapshot(bondLevel = 2) }
        controller.refresh()
        val screen = CustomizationScreenLogic.initialState(
            controller.uiState.value.equipped,
        )
        val visible = CustomizationScreenLogic.visibleItems(
            items = controller.uiState.value.items,
            availableItemIds = defaultIds,
        )

        assertTrue(visible.all { it.item.id in defaultIds })
        assertFalse(
            CustomizationScreenLogic.canEquip(
                state = screen,
                uiState = controller.uiState.value,
                availableItemIds = defaultIds,
            ),
        )
        assertTrue(
            CustomizationScreenLogic.canUnequip(
                state = screen,
                savedEquipped = controller.uiState.value.equipped,
            ),
        )
    }

    @Test
    fun onEquipResult_notAvailable_setsEquipFailedNotice() {
        val screen = CustomizationScreenLogic.initialState(EquippedCosmetics())

        val after = CustomizationScreenLogic.onEquipResult(
            state = screen,
            savedEquipped = EquippedCosmetics(),
            result = EquipResult.NOT_AVAILABLE,
        )

        assertEquals(CustomizationNotice.EQUIP_FAILED, after.notice)
    }
}
