package com.rune.companion.achievements

enum class AchievementMetric {
    CLAIMED_QUESTS,
    DAILY_CHECK_IN_DAYS,
    ACTIVE_QUEST_DAYS,
    PLAYER_LEVEL,
}

data class AchievementDefinition(
    val id: String,
    val metric: AchievementMetric,
    val target: Int,
)

data class AchievementSnapshot(
    val claimedQuestCount: Int = 0,
    val dailyCheckInDays: Int = 0,
    val activeQuestDays: Int = 0,
    val level: Int = 1,
)

data class AchievementState(
    val unlockedIds: Set<String> = emptySet(),
)

data class AchievementItem(
    val definition: AchievementDefinition,
    val current: Int,
    val unlocked: Boolean,
)

data class AchievementSaveResult(
    val state: AchievementState,
    val saved: Boolean,
    val changed: Boolean,
    val newlyUnlockedIds: Set<String> = emptySet(),
)
