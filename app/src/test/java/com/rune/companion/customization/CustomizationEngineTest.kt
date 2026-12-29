package com.rune.companion.customization

import com.rune.companion.achievements.AchievementCatalog
import com.rune.companion.achievements.AchievementState
import com.rune.companion.bond.BondEngine
import com.rune.companion.progression.ProgressionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomizationEngineTest {
    private fun snapshot(
        bondLevel: Int = 1,
        playerLevel: Int = 1,
        achievements: Set<String> = emptySet(),
    ) = UnlockSnapshot(
        bondLevel = bondLevel,
        playerLevel = playerLevel,
        unlockedAchievementIds = achievements,
    )

    private fun item(
        id: String = "test_item",
        slot: CosmeticSlot = CosmeticSlot.OUTFIT,
        rule: UnlockRule = UnlockRule.Always,
    ) = CosmeticItem(
        id = id,
        slot = slot,
        name = "Test Item",
        description = "Test description",
        unlockRule = rule,
    )

    @Test
    fun alwaysRule_isUnlockedWithFullProgress() {
        val status = CustomizationEngine.evaluateUnlock(
            item(rule = UnlockRule.Always),
            snapshot(),
        )

        assertTrue(status.unlocked)
        assertEquals(1, status.current)
        assertEquals(1, status.target)
        assertEquals(0, status.remaining)
    }

    @Test
    fun bondLevelRule_unlocksAtBoundaryAndReportsProgress() {
        val bondItem = item(rule = UnlockRule.BondLevel(2))

        val below = CustomizationEngine.evaluateUnlock(bondItem, snapshot(bondLevel = 1))
        val atBoundary = CustomizationEngine.evaluateUnlock(bondItem, snapshot(bondLevel = 2))
        val above = CustomizationEngine.evaluateUnlock(bondItem, snapshot(bondLevel = 5))

        assertFalse(below.unlocked)
        assertEquals(1, below.current)
        assertEquals(2, below.target)
        assertEquals(1, below.remaining)

        assertTrue(atBoundary.unlocked)
        assertEquals(2, atBoundary.current)
        assertEquals(2, atBoundary.target)
        assertEquals(0, atBoundary.remaining)

        assertTrue(above.unlocked)
        assertEquals(2, above.current)
        assertEquals(2, above.target)
    }

    @Test
    fun bondLevelRule_handlesNonPositiveThresholdsSafely() {
        val zeroRule = item(rule = UnlockRule.BondLevel(0))
        val negativeRule = item(rule = UnlockRule.BondLevel(-5))

        val zeroStatus = CustomizationEngine.evaluateUnlock(zeroRule, snapshot(bondLevel = 1))
        val negativeStatus = CustomizationEngine.evaluateUnlock(
            negativeRule,
            snapshot(bondLevel = Int.MIN_VALUE),
        )

        assertTrue(zeroStatus.unlocked)
        assertEquals(1, zeroStatus.target)
        assertTrue(negativeStatus.unlocked)
        assertEquals(1, negativeStatus.current)
        assertEquals(1, negativeStatus.target)
    }

    @Test
    fun playerLevelRule_unlocksAtBoundaryAndReportsProgress() {
        val levelItem = item(rule = UnlockRule.PlayerLevel(5))

        val below = CustomizationEngine.evaluateUnlock(levelItem, snapshot(playerLevel = 4))
        val atBoundary = CustomizationEngine.evaluateUnlock(levelItem, snapshot(playerLevel = 5))
        val above = CustomizationEngine.evaluateUnlock(levelItem, snapshot(playerLevel = 10))

        assertFalse(below.unlocked)
        assertEquals(4, below.current)
        assertEquals(5, below.target)
        assertEquals(1, below.remaining)

        assertTrue(atBoundary.unlocked)
        assertEquals(5, atBoundary.current)
        assertEquals(5, atBoundary.target)

        assertTrue(above.unlocked)
        assertEquals(5, above.current)
        assertEquals(5, above.target)
    }

    @Test
    fun playerLevelRule_handlesNonPositiveThresholdsSafely() {
        val zeroRule = item(rule = UnlockRule.PlayerLevel(0))
        val negativeRule = item(rule = UnlockRule.PlayerLevel(-3))

        val zeroStatus = CustomizationEngine.evaluateUnlock(zeroRule, snapshot(playerLevel = 1))
        val negativeStatus = CustomizationEngine.evaluateUnlock(
            negativeRule,
            snapshot(playerLevel = Int.MIN_VALUE),
        )

        assertTrue(zeroStatus.unlocked)
        assertEquals(1, zeroStatus.target)
        assertTrue(negativeStatus.unlocked)
        assertEquals(1, negativeStatus.current)
        assertEquals(1, negativeStatus.target)
    }

    @Test
    fun achievementRule_unlocksOnlyWhenAchievementIdIsPresent() {
        val achievementItem = item(
            rule = UnlockRule.Achievement(AchievementCatalog.FIRST_STEPS_ID),
        )

        val locked = CustomizationEngine.evaluateUnlock(achievementItem, snapshot())
        val unlocked = CustomizationEngine.evaluateUnlock(
            achievementItem,
            snapshot(achievements = setOf(AchievementCatalog.FIRST_STEPS_ID)),
        )

        assertFalse(locked.unlocked)
        assertEquals(0, locked.current)
        assertEquals(1, locked.target)
        assertEquals(1, locked.remaining)

        assertTrue(unlocked.unlocked)
        assertEquals(1, unlocked.current)
        assertEquals(1, unlocked.target)
        assertEquals(0, unlocked.remaining)
    }

    @Test
    fun achievementRule_blankIdIsNeverUnlocked() {
        val blankItem = item(rule = UnlockRule.Achievement("   "))

        val status = CustomizationEngine.evaluateUnlock(
            blankItem,
            snapshot(achievements = setOf("   ")),
        )

        assertFalse(status.unlocked)
        assertEquals(0, status.current)
    }

    @Test
    fun buildSnapshot_usesExistingBondProgressionAndAchievementState() {
        val bondProgress = BondEngine.progressFor(25L)
        val levelProgress = ProgressionEngine.levelProgress(300L)
        val achievementState = AchievementState(
            unlockedIds = setOf(AchievementCatalog.FIRST_STEPS_ID),
        )

        val result = CustomizationEngine.buildSnapshot(
            bondProgress = bondProgress,
            levelProgress = levelProgress,
            achievementState = achievementState,
        )

        assertEquals(2, result.bondLevel)
        assertEquals(3, result.playerLevel)
        assertEquals(setOf(AchievementCatalog.FIRST_STEPS_ID), result.unlockedAchievementIds)
    }

    @Test
    fun equip_knownUnlockedItem_updatesOnlyTargetSlot() {
        val state = CustomizationState()
        val snapshot = snapshot(bondLevel = 2)

        val outcome = CustomizationEngine.equip(
            state = state,
            slot = CosmeticSlot.OUTFIT,
            itemId = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            snapshot = snapshot,
        )

        assertEquals(EquipResult.EQUIPPED, outcome.result)
        assertEquals(
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            outcome.state.equipped.outfitId,
        )
        assertEquals(
            CustomizationCatalog.DEFAULT_HEAD_ACCESSORY_ID,
            outcome.state.equipped.headAccessoryId,
        )
        assertEquals(
            CustomizationCatalog.DEFAULT_EFFECT_ID,
            outcome.state.equipped.effectId,
        )
    }

    @Test
    fun equip_unknownItem_returnsUnknownAndKeepsState() {
        val state = CustomizationState()

        val outcome = CustomizationEngine.equip(
            state = state,
            slot = CosmeticSlot.OUTFIT,
            itemId = "missing_item",
            snapshot = snapshot(),
        )

        assertEquals(EquipResult.UNKNOWN_ITEM, outcome.result)
        assertEquals(state, outcome.state)
    }

    @Test
    fun equip_wrongSlot_returnsWrongSlotAndKeepsState() {
        val state = CustomizationState()

        val outcome = CustomizationEngine.equip(
            state = state,
            slot = CosmeticSlot.HEAD_ACCESSORY,
            itemId = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            snapshot = snapshot(bondLevel = 2),
        )

        assertEquals(EquipResult.WRONG_SLOT, outcome.result)
        assertEquals(state, outcome.state)
    }

    @Test
    fun equip_lockedItem_returnsLockedAndKeepsState() {
        val state = CustomizationState()

        val outcome = CustomizationEngine.equip(
            state = state,
            slot = CosmeticSlot.OUTFIT,
            itemId = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            snapshot = snapshot(bondLevel = 1),
        )

        assertEquals(EquipResult.LOCKED, outcome.result)
        assertEquals(state, outcome.state)
    }

    @Test
    fun equip_defaultItem_isAllowed() {
        val state = CustomizationState(
            equipped = EquippedCosmetics(
                outfitId = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            ),
        )

        val outcome = CustomizationEngine.equip(
            state = state,
            slot = CosmeticSlot.OUTFIT,
            itemId = CustomizationCatalog.DEFAULT_OUTFIT_ID,
            snapshot = snapshot(),
        )

        assertEquals(EquipResult.EQUIPPED, outcome.result)
        assertEquals(CustomizationCatalog.DEFAULT_OUTFIT_ID, outcome.state.equipped.outfitId)
    }

    @Test
    fun sanitize_unknownWrongSlotAndLockedIds_fallBackToDefaults() {
        val state = CustomizationState(
            equipped = EquippedCosmetics(
                outfitId = "unknown_outfit",
                headAccessoryId = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
                effectId = CustomizationCatalog.EFFECT_SOFT_GLOW_ID,
            ),
        )

        val sanitized = CustomizationEngine.sanitize(
            state = state,
            snapshot = snapshot(playerLevel = 1),
        )

        assertEquals(
            EquippedCosmetics(
                outfitId = CustomizationCatalog.DEFAULT_OUTFIT_ID,
                headAccessoryId = CustomizationCatalog.DEFAULT_HEAD_ACCESSORY_ID,
                effectId = CustomizationCatalog.DEFAULT_EFFECT_ID,
            ),
            sanitized.equipped,
        )
    }

    @Test
    fun sanitize_keepsValidUnlockedEquipment() {
        val state = CustomizationState(
            equipped = EquippedCosmetics(
                outfitId = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
                headAccessoryId = CustomizationCatalog.HEAD_ACCESSORY_HALO_RING_ID,
                effectId = CustomizationCatalog.EFFECT_SOFT_GLOW_ID,
            ),
        )
        val snapshot = snapshot(
            bondLevel = 2,
            playerLevel = 3,
            achievements = setOf(AchievementCatalog.FIRST_STEPS_ID),
        )

        val sanitized = CustomizationEngine.sanitize(state, snapshot)

        assertEquals(state, sanitized)
    }

    @Test
    fun sanitize_replacesItemThatBecameLocked() {
        val state = CustomizationState(
            equipped = EquippedCosmetics(
                outfitId = CustomizationCatalog.OUTFIT_STARLIGHT_SHELL_ID,
            ),
        )

        val sanitized = CustomizationEngine.sanitize(
            state = state,
            snapshot = snapshot(playerLevel = 4),
        )

        assertEquals(CustomizationCatalog.DEFAULT_OUTFIT_ID, sanitized.equipped.outfitId)
    }

    @Test
    fun emptyState_usesDefaultEquipmentAndSanitizesUnchanged() {
        val state = CustomizationState()

        val sanitized = CustomizationEngine.sanitize(state, snapshot())

        assertEquals(
            EquippedCosmetics(
                outfitId = CustomizationCatalog.DEFAULT_OUTFIT_ID,
                headAccessoryId = CustomizationCatalog.DEFAULT_HEAD_ACCESSORY_ID,
                effectId = CustomizationCatalog.DEFAULT_EFFECT_ID,
            ),
            state.equipped,
        )
        assertEquals(state, sanitized)
    }

    @Test
    fun catalogLookups_returnItemsForSlotAndEquippedItem() {
        val state = CustomizationState(
            equipped = EquippedCosmetics(
                outfitId = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            ),
        )

        val outfitItems = CustomizationEngine.itemsForSlot(CosmeticSlot.OUTFIT)
        val equipped = CustomizationEngine.equippedItem(state, CosmeticSlot.OUTFIT)
        val missing = CustomizationEngine.findItem("missing_item")

        assertTrue(outfitItems.all { it.slot == CosmeticSlot.OUTFIT })
        assertTrue(outfitItems.any { it.id == CustomizationCatalog.OUTFIT_AZURE_TRIM_ID })
        assertEquals(CustomizationCatalog.OUTFIT_AZURE_TRIM_ID, equipped?.id)
        assertNull(missing)
    }

    @Test
    fun normalizeEquippedForAvailability_resetsItemsWithoutAvailableArtwork() {
        val equipped = EquippedCosmetics(
            outfitId = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
        )

        val normalized = CustomizationEngine.normalizeEquippedForAvailability(
            equipped = equipped,
            availableItemIds = setOf(CustomizationCatalog.DEFAULT_OUTFIT_ID),
        )

        assertEquals(CustomizationCatalog.DEFAULT_OUTFIT_ID, normalized.outfitId)
    }

    @Test
    fun normalizeEquippedForAvailability_keepsAvailableAndDefaultItems() {
        val equipped = EquippedCosmetics(
            outfitId = CustomizationCatalog.DEFAULT_OUTFIT_ID,
            headAccessoryId = CustomizationCatalog.HEAD_ACCESSORY_HALO_RING_ID,
        )
        val availableItemIds = setOf(
            CustomizationCatalog.DEFAULT_OUTFIT_ID,
            CustomizationCatalog.HEAD_ACCESSORY_HALO_RING_ID,
        )

        val normalized = CustomizationEngine.normalizeEquippedForAvailability(
            equipped = equipped,
            availableItemIds = availableItemIds,
        )

        assertEquals(equipped, normalized)
    }
}
