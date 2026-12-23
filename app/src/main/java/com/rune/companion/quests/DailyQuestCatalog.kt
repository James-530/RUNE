package com.rune.companion.quests

object DailyQuestCatalog {
    const val DAILY_CHECK_IN_ID = "daily_check_in"
    const val VISIT_QUESTS_ID = "visit_quests"
    const val QUICK_BALL_READY_ID = "quick_ball_ready"

    val quests: List<DailyQuestDefinition> = listOf(
        DailyQuestDefinition(
            id = DAILY_CHECK_IN_ID,
            event = QuestEvent.APP_OPENED,
            target = 1,
            rewardXp = 10,
        ),
        DailyQuestDefinition(
            id = VISIT_QUESTS_ID,
            event = QuestEvent.QUESTS_OPENED,
            target = 1,
            rewardXp = 10,
        ),
        DailyQuestDefinition(
            id = QUICK_BALL_READY_ID,
            event = QuestEvent.QUICK_BALL_ACTIVE,
            target = 1,
            rewardXp = 15,
        ),
    )
}
