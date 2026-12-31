package com.rune.companion.memory

import com.rune.companion.achievements.AchievementCatalog
import com.rune.companion.quests.DailyQuestCatalog
import com.rune.companion.quests.QuestClaimRecord
import com.rune.companion.rituals.DailyRitualId

object MemoryCatalog {
    fun firstInteraction(
        date: String,
        recordedAtEpochMillis: Long = 0L,
    ): MemoryEntry = MemoryEntry(
        id = "${MemoryEventType.FIRST_INTERACTION.key}|$date",
        eventType = MemoryEventType.FIRST_INTERACTION,
        title = "First Signal",
        description = "Your first interaction with RUNE opened a new connection.",
        date = date,
        milestone = "First interaction",
        recordedAtEpochMillis = recordedAtEpochMillis,
    )

    fun companionMilestone(
        date: String,
        interactionCount: Int,
        recordedAtEpochMillis: Long = 0L,
    ): MemoryEntry = MemoryEntry(
        id = "${MemoryEventType.COMPANION_MILESTONE.key}|$date|daily_interaction_cap",
        eventType = MemoryEventType.COMPANION_MILESTONE,
        title = "A Day of Connection",
        description = "You shared $interactionCount interactions with RUNE today.",
        date = date,
        milestone = "$interactionCount interactions in one day",
        recordedAtEpochMillis = recordedAtEpochMillis,
    )

    fun bondMilestone(
        date: String,
        level: Int,
        recordedAtEpochMillis: Long = 0L,
    ): MemoryEntry {
        val name = bondLevelName(level)
        return MemoryEntry(
            id = "${MemoryEventType.BOND_MILESTONE.key}|$date|$level",
            eventType = MemoryEventType.BOND_MILESTONE,
            title = "Bond Level $level Reached",
            description = "Your bond with RUNE deepened to $name.",
            date = date,
            milestone = "Bond Level $level · $name",
            recordedAtEpochMillis = recordedAtEpochMillis,
        )
    }

    fun playerLevelUp(
        date: String,
        level: Int,
        recordedAtEpochMillis: Long = 0L,
    ): MemoryEntry = MemoryEntry(
        id = "${MemoryEventType.PLAYER_LEVEL_UP.key}|$level",
        eventType = MemoryEventType.PLAYER_LEVEL_UP,
        title = "Player Level $level",
        description = "You reached Player Level $level on your journey.",
        date = date,
        milestone = "Level $level",
        recordedAtEpochMillis = recordedAtEpochMillis,
    )

    fun achievementUnlocked(
        date: String,
        achievementId: String,
        recordedAtEpochMillis: Long = 0L,
    ): MemoryEntry {
        val name = achievementTitle(achievementId)
        return MemoryEntry(
            id = "${MemoryEventType.ACHIEVEMENT_UNLOCK.key}|$achievementId",
            eventType = MemoryEventType.ACHIEVEMENT_UNLOCK,
            title = name,
            description = "Achievement unlocked: ${achievementDescription(achievementId)}",
            date = date,
            milestone = "Achievement unlocked",
            recordedAtEpochMillis = recordedAtEpochMillis,
        )
    }

    fun questClaimed(
        date: String,
        questId: String,
        rewardXp: Int,
        recordedAtEpochMillis: Long = 0L,
    ): MemoryEntry = MemoryEntry(
        id = "${MemoryEventType.QUEST_CLAIMED.key}|$date|$questId",
        eventType = MemoryEventType.QUEST_CLAIMED,
        title = questTitle(questId),
        description = "Daily quest reward claimed: +$rewardXp XP.",
        date = date,
        milestone = "+$rewardXp XP",
        recordedAtEpochMillis = recordedAtEpochMillis,
    )

    fun questMilestone(
        date: String,
        recordedAtEpochMillis: Long = 0L,
    ): MemoryEntry = MemoryEntry(
        id = "${MemoryEventType.QUEST_MILESTONE.key}|$date",
        eventType = MemoryEventType.QUEST_MILESTONE,
        title = "Quest Board Cleared",
        description = "Every daily quest on today's board is complete. A full page of effort.",
        date = date,
        milestone = "All daily quests completed",
        recordedAtEpochMillis = recordedAtEpochMillis,
    )

    fun dailyRitualCompleted(
        date: String,
        ritualKey: String,
        recordedAtEpochMillis: Long = 0L,
    ): MemoryEntry {
        val name = ritualTitle(ritualKey)
        return MemoryEntry(
            id = "${MemoryEventType.DAILY_RITUAL_COMPLETED.key}|$date|$ritualKey",
            eventType = MemoryEventType.DAILY_RITUAL_COMPLETED,
            title = name,
            description = "You completed the $name ritual with RUNE today.",
            date = date,
            milestone = "Daily ritual complete",
            recordedAtEpochMillis = recordedAtEpochMillis,
        )
    }

    fun dailyRitualsComplete(
        date: String,
        recordedAtEpochMillis: Long = 0L,
    ): MemoryEntry = MemoryEntry(
        id = "${MemoryEventType.DAILY_RITUALS_COMPLETE.key}|$date",
        eventType = MemoryEventType.DAILY_RITUALS_COMPLETE,
        title = "All Rituals Complete",
        description = "You shared every daily ritual with RUNE today.",
        date = date,
        milestone = "All daily rituals complete",
        recordedAtEpochMillis = recordedAtEpochMillis,
    )

    fun fromQuestClaims(claims: List<QuestClaimRecord>): List<MemoryEntry> =
        claims.map { claim ->
            questClaimed(
                date = claim.date,
                questId = claim.questId,
                rewardXp = claim.rewardXp,
                recordedAtEpochMillis = claim.claimedAtEpochMillis,
            )
        }

    fun questTitle(questId: String): String = when (questId) {
        DailyQuestCatalog.DAILY_CHECK_IN_ID -> "Daily Check-in"
        DailyQuestCatalog.VISIT_QUESTS_ID -> "Visit the Quest Board"
        DailyQuestCatalog.QUICK_BALL_READY_ID -> "Quick Ball Ready"
        else -> "Unknown Quest"
    }

    private fun bondLevelName(level: Int): String = when (level) {
        1 -> "First Signal"
        2 -> "Echo"
        3 -> "Resonance"
        4 -> "Harmony"
        5 -> "Mystic Bond"
        else -> "Bond Level $level"
    }

    private fun ritualTitle(key: String): String = when (key) {
        DailyRitualId.MORNING_GREETING.key -> "Morning Greeting"
        DailyRitualId.MOMENT_TOGETHER.key -> "Moment Together"
        DailyRitualId.DAILY_REFLECTION.key -> "Daily Reflection"
        else -> "Daily Ritual"
    }

    private fun achievementTitle(id: String): String = when (id) {
        AchievementCatalog.FIRST_STEPS_ID -> "First Steps"
        AchievementCatalog.DEDICATED_ID -> "Dedicated"
        AchievementCatalog.RISING_STAR_ID -> "Rising Star"
        AchievementCatalog.QUEST_MASTER_ID -> "Quest Master"
        AchievementCatalog.CONSISTENT_ID -> "Consistent"
        else -> "Achievement Unlocked"
    }

    private fun achievementDescription(id: String): String = when (id) {
        AchievementCatalog.FIRST_STEPS_ID -> "Claim your first quest reward."
        AchievementCatalog.DEDICATED_ID -> "Claim Daily Check-in on 7 different days."
        AchievementCatalog.RISING_STAR_ID -> "Reach Level 5."
        AchievementCatalog.QUEST_MASTER_ID -> "Claim 25 quest rewards."
        AchievementCatalog.CONSISTENT_ID -> "Claim quest rewards on 30 different days."
        else -> "A new achievement was recorded in your journey."
    }
}
