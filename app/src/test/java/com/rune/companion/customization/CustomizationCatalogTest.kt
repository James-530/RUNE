package com.rune.companion.customization

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomizationCatalogTest {
    @Test
    fun catalogIds_areUnique() {
        val ids = CustomizationCatalog.items.map { it.id }

        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun catalog_hasDefaultItemForEverySlot() {
        for (slot in CosmeticSlot.entries) {
            val defaultId = CustomizationCatalog.defaultIdFor(slot)
            val defaultItem = CustomizationCatalog.items.firstOrNull { it.id == defaultId }

            assertNotNull("Missing default item for $slot", defaultItem)
            assertEquals(slot, defaultItem?.slot)
            assertEquals(UnlockRule.Always, defaultItem?.unlockRule)
        }
    }

    @Test
    fun catalogItems_haveNonBlankTextAndPermanentIds() {
        for (item in CustomizationCatalog.items) {
            assertTrue(item.id.isNotBlank())
            assertTrue(item.name.isNotBlank())
            assertTrue(item.description.isNotBlank())
        }
    }

    @Test
    fun catalog_includesExamplesForEveryUnlockRuleType() {
        val rules = CustomizationCatalog.items.map { it.unlockRule }

        assertTrue(rules.any { it is UnlockRule.Always })
        assertTrue(rules.any { it is UnlockRule.BondLevel })
        assertTrue(rules.any { it is UnlockRule.PlayerLevel })
        assertTrue(rules.any { it is UnlockRule.Achievement })
    }

    @Test
    fun catalog_includesExamplesForEverySlot() {
        for (slot in CosmeticSlot.entries) {
            val nonDefaultItems = CustomizationCatalog.items.filter {
                it.slot == slot && it.id != CustomizationCatalog.defaultIdFor(slot)
            }

            assertTrue("Missing example item for $slot", nonDefaultItems.isNotEmpty())
        }
    }
}
