package com.rune.companion.quests

enum class QuestEvent {
    APP_OPENED,
    QUESTS_OPENED,
    QUICK_BALL_ACTIVE,
}

enum class ClaimResult {
    CLAIMED,
    NOT_COMPLETE,
    ALREADY_CLAIMED,
}

data class DailyQuestDefinition(
    val id: String,
    val event: QuestEvent,
    val target: Int,
    val rewardXp: Int,
)

data class QuestClaimRecord(
    val date: String,
    val questId: String,
    val rewardXp: Int,
    val claimedAtEpochMillis: Long,
)

data class DailyQuestState(
    val activeDate: String? = null,
    val progressByQuestId: Map<String, Int> = emptyMap(),
    val claims: List<QuestClaimRecord> = emptyList(),
)

data class DailyQuestItem(
    val definition: DailyQuestDefinition,
    val progress: Int,
    val completed: Boolean,
    val claimed: Boolean,
)

data class ClaimOutcome(
    val result: ClaimResult,
    val state: DailyQuestState,
)
