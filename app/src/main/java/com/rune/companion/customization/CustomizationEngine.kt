package com.rune.companion.customization

import com.rune.companion.achievements.AchievementState
import com.rune.companion.bond.BondProgress
import com.rune.companion.progression.LevelProgress

object CustomizationEngine {
    fun buildSnapshot(
        bondProgress: BondProgress,
        levelProgress: LevelProgress,
        achievementState: AchievementState,
    ): UnlockSnapshot = UnlockSnapshot(
        bondLevel = bondProgress.level,
        playerLevel = levelProgress.level,
        unlockedAchievementIds = achievementState.unlockedIds,
    )

    fun evaluateUnlock(
        item: CosmeticItem,
        snapshot: UnlockSnapshot,
    ): UnlockStatus = when (val rule = item.unlockRule) {
        UnlockRule.Always -> UnlockStatus(unlocked = true, current = 1, target = 1)
        is UnlockRule.BondLevel -> levelStatus(
            currentLevel = snapshot.bondLevel,
            requiredLevel = rule.level,
        )
        is UnlockRule.PlayerLevel -> levelStatus(
            currentLevel = snapshot.playerLevel,
            requiredLevel = rule.level,
        )
        is UnlockRule.Achievement -> {
            val unlocked = rule.achievementId.isNotBlank() &&
                rule.achievementId in snapshot.unlockedAchievementIds
            UnlockStatus(
                unlocked = unlocked,
                current = if (unlocked) 1 else 0,
                target = 1,
            )
        }
    }

    fun isUnlocked(
        item: CosmeticItem,
        snapshot: UnlockSnapshot,
    ): Boolean = evaluateUnlock(item, snapshot).unlocked

    fun findItem(
        itemId: String,
        catalog: List<CosmeticItem> = CustomizationCatalog.items,
    ): CosmeticItem? = catalog.firstOrNull { it.id == itemId }

    fun itemsForSlot(
        slot: CosmeticSlot,
        catalog: List<CosmeticItem> = CustomizationCatalog.items,
    ): List<CosmeticItem> = catalog.filter { it.slot == slot }

    fun equippedItem(
        state: CustomizationState,
        slot: CosmeticSlot,
        catalog: List<CosmeticItem> = CustomizationCatalog.items,
    ): CosmeticItem? = findItem(state.equipped.idFor(slot), catalog)

    fun equip(
        state: CustomizationState,
        slot: CosmeticSlot,
        itemId: String,
        snapshot: UnlockSnapshot,
        catalog: List<CosmeticItem> = CustomizationCatalog.items,
    ): EquipOutcome {
        val item = findItem(itemId, catalog)
            ?: return EquipOutcome(EquipResult.UNKNOWN_ITEM, state)
        if (item.slot != slot) {
            return EquipOutcome(EquipResult.WRONG_SLOT, state)
        }
        if (!isUnlocked(item, snapshot)) {
            return EquipOutcome(EquipResult.LOCKED, state)
        }
        val updated = state.copy(
            equipped = state.equipped.with(slot, item.id),
        )
        return EquipOutcome(EquipResult.EQUIPPED, updated)
    }

    fun sanitize(
        state: CustomizationState,
        snapshot: UnlockSnapshot,
        catalog: List<CosmeticItem> = CustomizationCatalog.items,
    ): CustomizationState {
        val sanitized = CosmeticSlot.entries.fold(state.equipped) { equipped, slot ->
            val candidate = findItem(equipped.idFor(slot), catalog)
            val valid = candidate != null &&
                candidate.slot == slot &&
                isUnlocked(candidate, snapshot)
            if (valid) {
                equipped
            } else {
                equipped.with(slot, CustomizationCatalog.defaultIdFor(slot))
            }
        }
        return state.copy(equipped = sanitized)
    }

    fun normalizeEquippedForAvailability(
        equipped: EquippedCosmetics,
        availableItemIds: Set<String>,
    ): EquippedCosmetics {
        val sanitized = CosmeticSlot.entries.fold(equipped) { acc, slot ->
            val id = acc.idFor(slot)
            val valid = id in availableItemIds || id == CustomizationCatalog.defaultIdFor(slot)
            if (valid) {
                acc
            } else {
                acc.with(slot, CustomizationCatalog.defaultIdFor(slot))
            }
        }
        return sanitized
    }

    private fun levelStatus(
        currentLevel: Int,
        requiredLevel: Int,
    ): UnlockStatus {
        val safeCurrent = currentLevel.coerceAtLeast(1)
        val safeTarget = requiredLevel.coerceAtLeast(1)
        return UnlockStatus(
            unlocked = safeCurrent >= safeTarget,
            current = safeCurrent.coerceAtMost(safeTarget),
            target = safeTarget,
        )
    }
}
