package com.rune.companion.dashboard

enum class PendingActivityType {
    LEVEL_UP_AVAILABLE,
    QUEST_REWARDS_READY,
    QUESTS_REMAINING,
    RITUALS_REMAINING,
}

data class PendingActivity(
    val type: PendingActivityType,
    val count: Int = 1,
)

data class DailyOverview(
    val questsLoaded: Boolean = false,
    val questsCompleted: Int = 0,
    val questsClaimed: Int = 0,
    val questsTotal: Int = 0,
    val questsReadyToClaim: Int = 0,
    val ritualsLoaded: Boolean = false,
    val ritualsCompleted: Int = 0,
    val ritualsTotal: Int = 0,
    val bondLoaded: Boolean = false,
    val bondLevel: Int = 1,
    val bondTotalPoints: Long = 0L,
    val progressionLoaded: Boolean = false,
    val playerLevel: Int = 1,
    val xpIntoLevel: Long = 0L,
    val xpForNextLevel: Long = 100L,
    val totalXp: Long = 0L,
    val levelUpAvailable: Boolean = false,
    val pendingActivities: List<PendingActivity> = emptyList(),
) {
    val anyLoaded: Boolean
        get() = questsLoaded || ritualsLoaded || bondLoaded || progressionLoaded

    val questsRemaining: Int
        get() = (questsTotal - questsCompleted).coerceAtLeast(0)

    val ritualsRemaining: Int
        get() = (ritualsTotal - ritualsCompleted).coerceAtLeast(0)

    val completedActivities: Int
        get() = questsCompleted.coerceAtLeast(0) + ritualsCompleted.coerceAtLeast(0)

    val totalActivities: Int
        get() = questsTotal.coerceAtLeast(0) + ritualsTotal.coerceAtLeast(0)

    val allQuestsComplete: Boolean
        get() = questsLoaded && questsTotal > 0 && questsCompleted >= questsTotal

    val allRitualsComplete: Boolean
        get() = ritualsLoaded && ritualsTotal > 0 && ritualsCompleted >= ritualsTotal

    val overallFraction: Float
        get() = if (totalActivities <= 0) {
            0f
        } else {
            (completedActivities.toFloat() / totalActivities.toFloat()).coerceIn(0f, 1f)
        }

    val overallPercent: Int
        get() = (overallFraction * 100f + 0.5f).toInt().coerceIn(0, 100)

    val xpFraction: Float
        get() = if (xpForNextLevel <= 0L) {
            0f
        } else {
            (xpIntoLevel.toFloat() / xpForNextLevel.toFloat()).coerceIn(0f, 1f)
        }
}
