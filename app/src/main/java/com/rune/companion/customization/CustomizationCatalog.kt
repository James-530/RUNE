package com.rune.companion.customization

import com.rune.companion.achievements.AchievementCatalog

object CustomizationCatalog {
    const val DEFAULT_OUTFIT_ID = "outfit_default"
    const val DEFAULT_HEAD_ACCESSORY_ID = "head_accessory_default"
    const val DEFAULT_EFFECT_ID = "effect_default"

    const val OUTFIT_AZURE_TRIM_ID = "outfit_azure_trim"
    const val OUTFIT_STARLIGHT_SHELL_ID = "outfit_starlight_shell"
    const val HEAD_ACCESSORY_HALO_RING_ID = "head_accessory_halo_ring"
    const val HEAD_ACCESSORY_SIGNAL_CREST_ID = "head_accessory_signal_crest"
    const val EFFECT_SOFT_GLOW_ID = "effect_soft_glow"
    const val EFFECT_QUEST_SPARK_ID = "effect_quest_spark"

    val items: List<CosmeticItem> = listOf(
        CosmeticItem(
            id = DEFAULT_OUTFIT_ID,
            slot = CosmeticSlot.OUTFIT,
            name = "Default Outfit",
            description = "RUNE's standard armor.",
            unlockRule = UnlockRule.Always,
        ),
        CosmeticItem(
            id = DEFAULT_HEAD_ACCESSORY_ID,
            slot = CosmeticSlot.HEAD_ACCESSORY,
            name = "No Head Accessory",
            description = "Keep RUNE's helmet clear.",
            unlockRule = UnlockRule.Always,
        ),
        CosmeticItem(
            id = DEFAULT_EFFECT_ID,
            slot = CosmeticSlot.EFFECT,
            name = "No Effect",
            description = "No decorative effect.",
            unlockRule = UnlockRule.Always,
        ),
        CosmeticItem(
            id = OUTFIT_AZURE_TRIM_ID,
            slot = CosmeticSlot.OUTFIT,
            name = "Azure Trim",
            description = "A cool blue accent trim for RUNE's armor.",
            unlockRule = UnlockRule.BondLevel(2),
        ),
        CosmeticItem(
            id = OUTFIT_STARLIGHT_SHELL_ID,
            slot = CosmeticSlot.OUTFIT,
            name = "Starlight Shell",
            description = "A bright ceremonial shell earned through progression.",
            unlockRule = UnlockRule.PlayerLevel(5),
        ),
        CosmeticItem(
            id = HEAD_ACCESSORY_HALO_RING_ID,
            slot = CosmeticSlot.HEAD_ACCESSORY,
            name = "Halo Ring",
            description = "A simple floating ring above the helmet.",
            unlockRule = UnlockRule.Achievement(AchievementCatalog.FIRST_STEPS_ID),
        ),
        CosmeticItem(
            id = HEAD_ACCESSORY_SIGNAL_CREST_ID,
            slot = CosmeticSlot.HEAD_ACCESSORY,
            name = "Signal Crest",
            description = "A small crest for the helmet.",
            unlockRule = UnlockRule.BondLevel(3),
        ),
        CosmeticItem(
            id = EFFECT_SOFT_GLOW_ID,
            slot = CosmeticSlot.EFFECT,
            name = "Soft Glow",
            description = "A gentle aura behind RUNE.",
            unlockRule = UnlockRule.PlayerLevel(3),
        ),
        CosmeticItem(
            id = EFFECT_QUEST_SPARK_ID,
            slot = CosmeticSlot.EFFECT,
            name = "Quest Spark",
            description = "A subtle sparkle for dedicated questers.",
            unlockRule = UnlockRule.Achievement(AchievementCatalog.DEDICATED_ID),
        ),
    )

    fun defaultIdFor(slot: CosmeticSlot): String = when (slot) {
        CosmeticSlot.OUTFIT -> DEFAULT_OUTFIT_ID
        CosmeticSlot.HEAD_ACCESSORY -> DEFAULT_HEAD_ACCESSORY_ID
        CosmeticSlot.EFFECT -> DEFAULT_EFFECT_ID
    }
}
