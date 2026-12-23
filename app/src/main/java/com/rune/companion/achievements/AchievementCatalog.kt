package com.rune.companion.achievements

object AchievementCatalog {
    const val FIRST_STEPS_ID = "first_steps"
    const val DEDICATED_ID = "dedicated"
    const val RISING_STAR_ID = "rising_star"
    const val QUEST_MASTER_ID = "quest_master"
    const val CONSISTENT_ID = "consistent"

    val achievements: List<AchievementDefinition> = listOf(
        AchievementDefinition(
            id = FIRST_STEPS_ID,
            metric = AchievementMetric.CLAIMED_QUESTS,
            target = 1,
        ),
        AchievementDefinition(
            id = DEDICATED_ID,
            metric = AchievementMetric.DAILY_CHECK_IN_DAYS,
            target = 7,
        ),
        AchievementDefinition(
            id = RISING_STAR_ID,
            metric = AchievementMetric.PLAYER_LEVEL,
            target = 5,
        ),
        AchievementDefinition(
            id = QUEST_MASTER_ID,
            metric = AchievementMetric.CLAIMED_QUESTS,
            target = 25,
        ),
        AchievementDefinition(
            id = CONSISTENT_ID,
            metric = AchievementMetric.ACTIVE_QUEST_DAYS,
            target = 30,
        ),
    )
}
