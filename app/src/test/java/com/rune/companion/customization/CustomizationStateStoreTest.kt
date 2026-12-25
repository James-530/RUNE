package com.rune.companion.customization

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomizationStateStoreTest {
    private class FakeCustomizationPreferences : CustomizationPreferences {
        val values = mutableMapOf<String, String>()
        var saveResult = true

        override fun getString(key: String): String? = values[key]

        override fun putStrings(values: Map<String, String?>): Boolean {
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

    @Test
    fun emptyPreferences_loadsDefaultEquipment() {
        val store = CustomizationStateStore(FakeCustomizationPreferences())

        val loaded = store.load()

        assertEquals(EquippedCosmetics(), loaded)
    }

    @Test
    fun saveAndLoad_roundTripsEquippedIds() {
        val preferences = FakeCustomizationPreferences()
        val store = CustomizationStateStore(preferences)
        val equipped = EquippedCosmetics(
            outfitId = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            headAccessoryId = CustomizationCatalog.HEAD_ACCESSORY_HALO_RING_ID,
            effectId = CustomizationCatalog.EFFECT_SOFT_GLOW_ID,
        )

        assertTrue(store.save(equipped))

        assertEquals(equipped, store.load())
        assertEquals(
            mapOf(
                CustomizationStateStore.KEY_EQUIPPED_OUTFIT to
                    CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
                CustomizationStateStore.KEY_EQUIPPED_HEAD_ACCESSORY to
                    CustomizationCatalog.HEAD_ACCESSORY_HALO_RING_ID,
                CustomizationStateStore.KEY_EQUIPPED_EFFECT to
                    CustomizationCatalog.EFFECT_SOFT_GLOW_ID,
            ),
            preferences.values,
        )
    }

    @Test
    fun saveDefaultEquipment_removesStoredIds() {
        val preferences = FakeCustomizationPreferences()
        val store = CustomizationStateStore(preferences)
        assertTrue(
            store.save(
                EquippedCosmetics(
                    outfitId = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
                    headAccessoryId = CustomizationCatalog.HEAD_ACCESSORY_HALO_RING_ID,
                    effectId = CustomizationCatalog.EFFECT_SOFT_GLOW_ID,
                ),
            ),
        )

        assertTrue(store.save(EquippedCosmetics()))

        assertTrue(preferences.values.isEmpty())
        assertEquals(EquippedCosmetics(), store.load())
    }

    @Test
    fun blankSavedValues_loadAsDefaults() {
        val preferences = FakeCustomizationPreferences()
        preferences.values[CustomizationStateStore.KEY_EQUIPPED_OUTFIT] = "   "
        preferences.values[CustomizationStateStore.KEY_EQUIPPED_HEAD_ACCESSORY] = ""
        preferences.values[CustomizationStateStore.KEY_EQUIPPED_EFFECT] = "  "
        val store = CustomizationStateStore(preferences)

        assertEquals(EquippedCosmetics(), store.load())
    }

    @Test
    fun invalidSavedIds_areLoadedForControllerSanitization() {
        val preferences = FakeCustomizationPreferences()
        preferences.values[CustomizationStateStore.KEY_EQUIPPED_OUTFIT] = "unknown_outfit"
        preferences.values[CustomizationStateStore.KEY_EQUIPPED_HEAD_ACCESSORY] =
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID
        preferences.values[CustomizationStateStore.KEY_EQUIPPED_EFFECT] =
            CustomizationCatalog.EFFECT_SOFT_GLOW_ID
        val store = CustomizationStateStore(preferences)

        val loaded = store.load()

        assertEquals("unknown_outfit", loaded.outfitId)
        assertEquals(CustomizationCatalog.OUTFIT_AZURE_TRIM_ID, loaded.headAccessoryId)
        assertEquals(CustomizationCatalog.EFFECT_SOFT_GLOW_ID, loaded.effectId)
    }

    @Test
    fun saveFailure_returnsFalseAndLeavesStoredValuesUnchanged() {
        val preferences = FakeCustomizationPreferences()
        preferences.values[CustomizationStateStore.KEY_EQUIPPED_OUTFIT] =
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID
        preferences.saveResult = false
        val store = CustomizationStateStore(preferences)

        val saved = store.save(
            EquippedCosmetics(
                outfitId = CustomizationCatalog.OUTFIT_STARLIGHT_SHELL_ID,
            ),
        )

        assertFalse(saved)
        assertEquals(
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            preferences.values[CustomizationStateStore.KEY_EQUIPPED_OUTFIT],
        )
    }
}
