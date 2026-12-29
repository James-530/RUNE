package com.rune.companion.customization

import com.rune.companion.achievements.AchievementCatalog
import com.rune.companion.behavior.RuneBehaviorEvent
import com.rune.companion.behavior.RuneBehaviorEventType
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
    fun refresh_resetsEquippedIdsWithoutAvailableArtwork() {
        val preferences = FakeCustomizationPreferences()
        preferences.values[CustomizationStateStore.KEY_EQUIPPED_OUTFIT] =
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID
        preferences.values[CustomizationStateStore.KEY_EQUIPPED_HEAD_ACCESSORY] =
            CustomizationCatalog.HEAD_ACCESSORY_HALO_RING_ID
        val core = CustomizationControllerCore(
            store = CustomizationStateStore(preferences),
            snapshotProvider = { snapshot() },
            availableItemIds = setOf(
                CustomizationCatalog.DEFAULT_OUTFIT_ID,
                CustomizationCatalog.DEFAULT_HEAD_ACCESSORY_ID,
                CustomizationCatalog.DEFAULT_EFFECT_ID,
            ),
        )

        core.refresh()

        assertEquals(EquippedCosmetics(), core.uiState.value.equipped)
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
    fun equip_unavailableItem_isRejectedWithoutChangingState() {
        val preferences = FakeCustomizationPreferences()
        val controller = CustomizationControllerCore(
            store = CustomizationStateStore(preferences),
            snapshotProvider = { snapshot(bondLevel = 2) },
            availableItemIds = setOf(
                CustomizationCatalog.DEFAULT_OUTFIT_ID,
                CustomizationCatalog.DEFAULT_HEAD_ACCESSORY_ID,
                CustomizationCatalog.DEFAULT_EFFECT_ID,
            ),
        )
        controller.refresh()

        val result = controller.equip(
            slot = CosmeticSlot.OUTFIT,
            itemId = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
        )

        assertEquals(EquipResult.NOT_AVAILABLE, result)
        assertEquals(EquippedCosmetics(), controller.uiState.value.equipped)
        assertEquals(
            null,
            preferences.values[CustomizationStateStore.KEY_EQUIPPED_OUTFIT],
        )
    }

    @Test
    fun equip_availableItem_stillSaves() {
        val preferences = FakeCustomizationPreferences()
        val controller = CustomizationControllerCore(
            store = CustomizationStateStore(preferences),
            snapshotProvider = { snapshot(bondLevel = 2) },
            availableItemIds = setOf(
                CustomizationCatalog.DEFAULT_OUTFIT_ID,
                CustomizationCatalog.DEFAULT_HEAD_ACCESSORY_ID,
                CustomizationCatalog.DEFAULT_EFFECT_ID,
                CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            ),
        )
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

    @Test
    fun successfulEquipAndUnequip_emitOneEventEach() {
        val preferences = FakeCustomizationPreferences()
        val controller = controller(preferences) { snapshot(bondLevel = 2) }
        controller.refresh()
        val events = mutableListOf<RuneBehaviorEvent>()
        val listener: (RuneBehaviorEvent) -> Boolean = { event ->
            events += event
            true
        }

        val equipResult = controller.equip(
            slot = CosmeticSlot.OUTFIT,
            itemId = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            onBehaviorEvent = listener,
        )
        val unequipResult = controller.unequip(
            slot = CosmeticSlot.OUTFIT,
            onBehaviorEvent = listener,
        )

        assertEquals(EquipResult.EQUIPPED, equipResult)
        assertEquals(EquipResult.EQUIPPED, unequipResult)
        assertEquals(2, events.size)
        assertTrue(events.all { it.type == RuneBehaviorEventType.CustomizationChanged })
        assertEquals(
            "customization:OUTFIT:outfit_default->outfit_azure_trim:1",
            events[0].identity,
        )
        assertEquals(
            "customization:OUTFIT:outfit_azure_trim->outfit_default:2",
            events[1].identity,
        )
    }

    @Test
    fun sameItemEquipAndDefaultUnequip_emitNone() {
        val preferences = FakeCustomizationPreferences()
        val controller = controller(preferences) { snapshot(bondLevel = 2) }
        controller.refresh()
        val events = mutableListOf<RuneBehaviorEvent>()
        val listener: (RuneBehaviorEvent) -> Boolean = { event ->
            events += event
            true
        }
        val savesBefore = preferences.saveCount

        assertEquals(
            EquipResult.EQUIPPED,
            controller.equip(
                slot = CosmeticSlot.OUTFIT,
                itemId = CustomizationCatalog.DEFAULT_OUTFIT_ID,
                onBehaviorEvent = listener,
            ),
        )
        assertEquals(
            EquipResult.EQUIPPED,
            controller.unequip(
                slot = CosmeticSlot.OUTFIT,
                onBehaviorEvent = listener,
            ),
        )
        assertTrue(events.isEmpty())
        assertEquals(savesBefore, preferences.saveCount)

        assertEquals(
            EquipResult.EQUIPPED,
            controller.equip(
                slot = CosmeticSlot.OUTFIT,
                itemId = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            ),
        )
        val savesAfterEquip = preferences.saveCount
        assertEquals(
            EquipResult.EQUIPPED,
            controller.equip(
                slot = CosmeticSlot.OUTFIT,
                itemId = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
                onBehaviorEvent = listener,
            ),
        )
        assertTrue(events.isEmpty())
        assertEquals(savesAfterEquip, preferences.saveCount)
    }

    @Test
    fun rejectedEquipOperations_emitNone() {
        val preferences = FakeCustomizationPreferences()
        val controller = controller(preferences) { snapshot(bondLevel = 1) }
        controller.refresh()
        val events = mutableListOf<RuneBehaviorEvent>()
        val listener: (RuneBehaviorEvent) -> Boolean = { event ->
            events += event
            true
        }

        assertEquals(
            EquipResult.UNKNOWN_ITEM,
            controller.equip(CosmeticSlot.OUTFIT, "missing_item", listener),
        )
        assertEquals(
            EquipResult.WRONG_SLOT,
            controller.equip(
                CosmeticSlot.HEAD_ACCESSORY,
                CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
                listener,
            ),
        )
        assertEquals(
            EquipResult.LOCKED,
            controller.equip(
                CosmeticSlot.OUTFIT,
                CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
                listener,
            ),
        )
        assertTrue(events.isEmpty())
        assertEquals(EquippedCosmetics(), controller.uiState.value.equipped)
    }

    @Test
    fun saveFailure_emitsNone() {
        val preferences = FakeCustomizationPreferences()
        val controller = controller(preferences) { snapshot(bondLevel = 2) }
        controller.refresh()
        preferences.saveResult = false
        val events = mutableListOf<RuneBehaviorEvent>()

        val result = controller.equip(
            slot = CosmeticSlot.OUTFIT,
            itemId = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            onBehaviorEvent = { event ->
                events += event
                true
            },
        )

        assertEquals(EquipResult.SAVE_FAILED, result)
        assertTrue(events.isEmpty())
        assertEquals(EquippedCosmetics(), controller.uiState.value.equipped)
        assertFalse(
            preferences.values.containsKey(CustomizationStateStore.KEY_EQUIPPED_OUTFIT),
        )
    }

    @Test
    fun sanitizationRefreshAndReload_emitNone() {
        val preferences = FakeCustomizationPreferences()
        preferences.values[CustomizationStateStore.KEY_EQUIPPED_OUTFIT] =
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID
        val controller = controller(preferences) { snapshot(bondLevel = 1) }
        val events = mutableListOf<RuneBehaviorEvent>()
        val listener: (RuneBehaviorEvent) -> Boolean = { event ->
            events += event
            true
        }

        controller.refresh()
        controller.reload()
        assertEquals(
            EquippedCosmetics(),
            controller.uiState.value.equipped,
        )

        val savesBefore = preferences.saveCount
        controller.equip(
            slot = CosmeticSlot.OUTFIT,
            itemId = CustomizationCatalog.DEFAULT_OUTFIT_ID,
            onBehaviorEvent = listener,
        )

        assertTrue(events.isEmpty())
        assertEquals(savesBefore, preferences.saveCount)
    }

    @Test
    fun repeatedToggles_produceDistinctIdentities() {
        val preferences = FakeCustomizationPreferences()
        val controller = controller(preferences) { snapshot(bondLevel = 2) }
        controller.refresh()
        val events = mutableListOf<RuneBehaviorEvent>()
        val listener: (RuneBehaviorEvent) -> Boolean = { event ->
            events += event
            true
        }

        controller.equip(
            CosmeticSlot.OUTFIT,
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            listener,
        )
        controller.unequip(CosmeticSlot.OUTFIT, listener)
        controller.equip(
            CosmeticSlot.OUTFIT,
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            listener,
        )
        controller.unequip(CosmeticSlot.OUTFIT, listener)

        assertEquals(4, events.size)
        assertEquals(4, events.map { it.identity }.toSet().size)
        assertEquals(
            "customization:OUTFIT:outfit_default->outfit_azure_trim:1",
            events[0].identity,
        )
        assertEquals(
            "customization:OUTFIT:outfit_azure_trim->outfit_default:2",
            events[1].identity,
        )
        assertEquals(
            "customization:OUTFIT:outfit_default->outfit_azure_trim:3",
            events[2].identity,
        )
        assertEquals(
            "customization:OUTFIT:outfit_azure_trim->outfit_default:4",
            events[3].identity,
        )
    }

    @Test
    fun callbackInvocation_doesNotAlterStateOrPreferences() {
        val preferences = FakeCustomizationPreferences()
        val controller = controller(preferences) { snapshot(bondLevel = 2) }
        controller.refresh()
        var callbackCount = 0

        val result = controller.equip(
            slot = CosmeticSlot.OUTFIT,
            itemId = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            onBehaviorEvent = { event ->
                callbackCount++
                assertEquals(
                    "customization:OUTFIT:outfit_default->outfit_azure_trim:1",
                    event.identity,
                )
                false
            },
        )

        assertEquals(EquipResult.EQUIPPED, result)
        assertEquals(1, callbackCount)
        assertEquals(
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            controller.uiState.value.equipped.outfitId,
        )
        assertEquals(
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            preferences.values[CustomizationStateStore.KEY_EQUIPPED_OUTFIT],
        )
    }
}
