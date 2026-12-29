package com.rune.companion.customization

enum class CosmeticSlot {
    OUTFIT,
    HEAD_ACCESSORY,
    EFFECT,
}

sealed interface UnlockRule {
    data object Always : UnlockRule

    data class BondLevel(val level: Int) : UnlockRule

    data class PlayerLevel(val level: Int) : UnlockRule

    data class Achievement(val achievementId: String) : UnlockRule
}

data class CosmeticItem(
    val id: String,
    val slot: CosmeticSlot,
    val name: String,
    val description: String,
    val unlockRule: UnlockRule,
)

data class EquippedCosmetics(
    val outfitId: String = CustomizationCatalog.DEFAULT_OUTFIT_ID,
    val headAccessoryId: String = CustomizationCatalog.DEFAULT_HEAD_ACCESSORY_ID,
    val effectId: String = CustomizationCatalog.DEFAULT_EFFECT_ID,
) {
    fun idFor(slot: CosmeticSlot): String = when (slot) {
        CosmeticSlot.OUTFIT -> outfitId
        CosmeticSlot.HEAD_ACCESSORY -> headAccessoryId
        CosmeticSlot.EFFECT -> effectId
    }

    fun with(slot: CosmeticSlot, itemId: String): EquippedCosmetics = when (slot) {
        CosmeticSlot.OUTFIT -> copy(outfitId = itemId)
        CosmeticSlot.HEAD_ACCESSORY -> copy(headAccessoryId = itemId)
        CosmeticSlot.EFFECT -> copy(effectId = itemId)
    }
}

data class CustomizationState(
    val equipped: EquippedCosmetics = EquippedCosmetics(),
)

data class UnlockSnapshot(
    val bondLevel: Int = 1,
    val playerLevel: Int = 1,
    val unlockedAchievementIds: Set<String> = emptySet(),
)

data class UnlockStatus(
    val unlocked: Boolean,
    val current: Int,
    val target: Int,
) {
    val remaining: Int get() = (target - current).coerceAtLeast(0)
}

enum class EquipResult {
    EQUIPPED,
    UNKNOWN_ITEM,
    WRONG_SLOT,
    LOCKED,
    NOT_AVAILABLE,
    SAVE_FAILED,
}

data class EquipOutcome(
    val result: EquipResult,
    val state: CustomizationState,
)
