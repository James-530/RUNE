package com.rune.companion.customization

import com.rune.companion.achievements.AchievementCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomizationControllerTest {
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
    fun refresh_emptyStorage_publishesDefaultEquipment() {
        val preferences = FakeCustomizationPreferences()
        val controller = controller(preferences) { snapshot() }

        controller.refresh()

        val uiState = controller.uiState.value
        assertTrue(uiState.loaded)
        assertEquals(EquippedCosmetics(), uiState.equipped)
        assertEquals(CustomizationCatalog.items.size, uiState.items.size)
        assertTrue(uiState.itemState(CustomizationCatalog.DEFAULT_OUTFIT_ID).equipped)
        assertTrue(uiState.itemState(CustomizationCatalog.DEFAULT_HEAD_ACCESSORY_ID).equipped)
        assertTrue(uiState.itemState(CustomizationCatalog.DEFAULT_EFFECT_ID).equipped)
    }

    @Test
    fun refresh_invalidSavedIds_sanitizesToDefaults() {
        val preferences = FakeCustomizationPreferences()
        preferences.values[CustomizationStateStore.KEY_EQUIPPED_OUTFIT] = "unknown_outfit"
        preferences.values[CustomizationStateStore.KEY_EQUIPPED_HEAD_ACCESSORY] =
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID
        preferences.values[CustomizationStateStore.KEY_EQUIPPED_EFFECT] =
            CustomizationCatalog.EFFECT_SOFT_GLOW_ID
        val controller = controller(preferences) { snapshot(playerLevel = 1) }

        controller.refresh()

        assertEquals(EquippedCosmetics(), controller.uiState.value.equipped)
    }

    @Test
    fun refresh_lockedSavedEquipment_sanitizesToDefault() {
        val preferences = FakeCustomizationPreferences()
        preferences.values[CustomizationStateStore.KEY_EQUIPPED_OUTFIT] =
            CustomizationCatalog.OUTFIT_STARLIGHT_SHELL_ID
        val controller = controller(preferences) { snapshot(playerLevel = 4) }

        controller.refresh()

        assertEquals(
            CustomizationCatalog.DEFAULT_OUTFIT_ID,
            controller.uiState.value.equipped.outfitId,
        )
    }

    @Test
    fun refresh_wrongSlotSavedEquipment_sanitizesToDefault() {
        val preferences = FakeCustomizationPreferences()
        preferences.values[CustomizationStateStore.KEY_EQUIPPED_HEAD_ACCESSORY] =
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID
        val controller = controller(preferences) { snapshot(bondLevel = 2) }

        controller.refresh()

        assertEquals(
            CustomizationCatalog.DEFAULT_HEAD_ACCESSORY_ID,
            controller.uiState.value.equipped.headAccessoryId,
        )
    }

    @Test
    fun equip_unlockedItem_savesAndPublishes() {
        val preferences = FakeCustomizationPreferences()
        val controller = controller(preferences) { snapshot(bondLevel = 2) }
        controller.refresh()

        val result = controller.equip(
            slot = CosmeticSlot.OUTFIT,
            itemId = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
        )

        assertEquals(EquipResult.EQUIPPED, result)
        assertEquals(
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            controller.uiState.value.equipped.outfitId,
        )
        assertEquals(
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            preferences.values[CustomizationStateStore.KEY_EQUIPPED_OUTFIT],
        )
        assertTrue(
            controller.uiState.value.itemState(CustomizationCatalog.OUTFIT_AZURE_TRIM_ID).equipped,
        )
        assertFalse(
            controller.uiState.value.itemState(CustomizationCatalog.DEFAULT_OUTFIT_ID).equipped,
        )
    }

    @Test
    fun equip_unknownItem_isRejectedWithoutSaving() {
        val preferences = FakeCustomizationPreferences()
        val controller = controller(preferences) { snapshot() }
        controller.refresh()
        val savesBefore = preferences.saveCount

        val result = controller.equip(CosmeticSlot.OUTFIT, "missing_item")

        assertEquals(EquipResult.UNKNOWN_ITEM, result)
        assertEquals(EquippedCosmetics(), controller.uiState.value.equipped)
        assertEquals(savesBefore, preferences.saveCount)
    }

    @Test
    fun equip_wrongSlot_isRejectedWithoutSaving() {
        val preferences = FakeCustomizationPreferences()
        val controller = controller(preferences) { snapshot(bondLevel = 2) }
        controller.refresh()
        val savesBefore = preferences.saveCount

        val result = controller.equip(
            slot = CosmeticSlot.HEAD_ACCESSORY,
            itemId = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
        )

        assertEquals(EquipResult.WRONG_SLOT, result)
        assertEquals(EquippedCosmetics(), controller.uiState.value.equipped)
        assertEquals(savesBefore, preferences.saveCount)
    }

    @Test
    fun equip_lockedItem_isRejectedWithoutSaving() {
        val preferences = FakeCustomizationPreferences()
        val controller = controller(preferences) { snapshot(bondLevel = 1) }
        controller.refresh()
        val savesBefore = preferences.saveCount

        val result = controller.equip(
            slot = CosmeticSlot.OUTFIT,
            itemId = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
        )

        assertEquals(EquipResult.LOCKED, result)
        assertEquals(EquippedCosmetics(), controller.uiState.value.equipped)
        assertEquals(savesBefore, preferences.saveCount)
    }

    @Test
    fun unequip_resetsSlotToDefaultAndSaves() {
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

        val result = controller.unequip(CosmeticSlot.OUTFIT)

        assertEquals(EquipResult.EQUIPPED, result)
        assertEquals(
            CustomizationCatalog.DEFAULT_OUTFIT_ID,
            controller.uiState.value.equipped.outfitId,
        )
        assertFalse(
            preferences.values.containsKey(CustomizationStateStore.KEY_EQUIPPED_OUTFIT),
        )
    }

    @Test
    fun equip_saveFailure_preservesPreviouslyPublishedState() {
        val preferences = FakeCustomizationPreferences()
        val controller = controller(preferences) { snapshot(bondLevel = 3) }
        controller.refresh()
        assertEquals(
            EquipResult.EQUIPPED,
            controller.equip(
                CosmeticSlot.OUTFIT,
                CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            ),
        )
        val publishedBefore = controller.uiState.value
        preferences.saveResult = false

        val result = controller.equip(
            slot = CosmeticSlot.HEAD_ACCESSORY,
            itemId = CustomizationCatalog.HEAD_ACCESSORY_SIGNAL_CREST_ID,
        )

        assertEquals(EquipResult.SAVE_FAILED, result)
        assertEquals(publishedBefore, controller.uiState.value)
        assertEquals(
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            preferences.values[CustomizationStateStore.KEY_EQUIPPED_OUTFIT],
        )
        assertFalse(
            preferences.values.containsKey(
                CustomizationStateStore.KEY_EQUIPPED_HEAD_ACCESSORY,
            ),
        )
    }

    @Test
    fun unequip_saveFailure_preservesPreviouslyPublishedState() {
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
        val publishedBefore = controller.uiState.value
        preferences.saveResult = false

        val result = controller.unequip(CosmeticSlot.OUTFIT)

        assertEquals(EquipResult.SAVE_FAILED, result)
        assertEquals(publishedBefore, controller.uiState.value)
        assertEquals(
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            preferences.values[CustomizationStateStore.KEY_EQUIPPED_OUTFIT],
        )
    }

    @Test
    fun refresh_unlockChanges_updateItemStatuses() {
        val preferences = FakeCustomizationPreferences()
        var currentSnapshot = snapshot(bondLevel = 1)
        val controller = controller(preferences) { currentSnapshot }
        controller.refresh()

        assertFalse(
            controller.uiState.value
                .itemState(CustomizationCatalog.OUTFIT_AZURE_TRIM_ID)
                .unlockStatus
                .unlocked,
        )

        currentSnapshot = snapshot(bondLevel = 2)
        controller.refresh()

        assertTrue(
            controller.uiState.value
                .itemState(CustomizationCatalog.OUTFIT_AZURE_TRIM_ID)
                .unlockStatus
                .unlocked,
        )
        assertEquals(
            EquipResult.EQUIPPED,
            controller.equip(
                CosmeticSlot.OUTFIT,
                CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            ),
        )
    }

    @Test
    fun refresh_achievementUnlock_updatesItemStatus() {
        val preferences = FakeCustomizationPreferences()
        var currentSnapshot = snapshot()
        val controller = controller(preferences) { currentSnapshot }
        controller.refresh()

        assertFalse(
            controller.uiState.value
                .itemState(CustomizationCatalog.HEAD_ACCESSORY_HALO_RING_ID)
                .unlockStatus
                .unlocked,
        )

        currentSnapshot = snapshot(
            achievements = setOf(AchievementCatalog.FIRST_STEPS_ID),
        )
        controller.refresh()

        assertTrue(
            controller.uiState.value
                .itemState(CustomizationCatalog.HEAD_ACCESSORY_HALO_RING_ID)
                .unlockStatus
                .unlocked,
        )
    }

    @Test
    fun refresh_snapshotDecrease_sanitizesEquippedItem() {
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

        currentSnapshot = snapshot(bondLevel = 1)
        controller.refresh()

        assertEquals(
            CustomizationCatalog.DEFAULT_OUTFIT_ID,
            controller.uiState.value.equipped.outfitId,
        )
        assertFalse(
            controller.uiState.value
                .itemState(CustomizationCatalog.OUTFIT_AZURE_TRIM_ID)
                .unlockStatus
                .unlocked,
        )
    }

    @Test
    fun reload_picksUpExternalStoreChanges() {
        val preferences = FakeCustomizationPreferences()
        val controller = controller(preferences) { snapshot(bondLevel = 2) }
        controller.refresh()
        assertEquals(EquippedCosmetics(), controller.uiState.value.equipped)

        preferences.values[CustomizationStateStore.KEY_EQUIPPED_OUTFIT] =
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID
        controller.reload()

        assertEquals(
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            controller.uiState.value.equipped.outfitId,
        )
    }
}
