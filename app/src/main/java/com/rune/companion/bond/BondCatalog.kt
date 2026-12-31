package com.rune.companion.bond

object BondCatalog {
    const val INTERACTION_POINTS = 1L
    const val DAILY_INTERACTION_CAP = 5
    const val CLAIM_POINTS = 2L
    const val DAILY_RETURN_POINTS = 2L
    const val GREETING_POINTS = 1L
    const val QUEST_INTERACTION_BONUS_POINTS = 1L
    const val ABSENCE_BONUS_DAYS = 2L
    const val ABSENCE_BONUS_POINTS = 3L
    const val RITUAL_POINTS = 1L

    val levels: List<BondLevelDefinition> = listOf(
        BondLevelDefinition(level = 1, threshold = 0L),
        BondLevelDefinition(level = 2, threshold = 25L),
        BondLevelDefinition(level = 3, threshold = 75L),
        BondLevelDefinition(level = 4, threshold = 150L),
        BondLevelDefinition(level = 5, threshold = 250L),
    )

    fun levelFor(level: Int): BondLevelDefinition? =
        levels.firstOrNull { it.level == level }

    fun nextLevel(level: Int): BondLevelDefinition? =
        levels.firstOrNull { it.level > level }
}
