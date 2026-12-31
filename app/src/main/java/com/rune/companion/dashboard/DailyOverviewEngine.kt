package com.rune.companion.dashboard

import com.rune.companion.bond.BondUiState
import com.rune.companion.progression.ProgressionUiState
import com.rune.companion.quests.DailyQuestsUiState
import com.rune.companion.rituals.DailyRitualUiState

object DailyOverviewEngine {
    fun build(
        quests: DailyQuestsUiState,
        rituals: DailyRitualUiState,
        bond: BondUiState,
        progression: ProgressionUiState,
    ): DailyOverview {
        val questItems = quests.quests
        val questsLoaded = quests.loaded
        val questsTotal = questItems.size
        val questsCompleted = questItems.count { it.completed }
        val questsClaimed = questItems.count { it.claimed }
        val questsReadyToClaim = questItems.count { it.completed && !it.claimed }

        val ritualsLoaded = rituals.loaded
        val ritualsTotal = if (ritualsLoaded) rituals.totalCount.coerceAtLeast(0) else 0
        val ritualsCompleted = if (ritualsLoaded) {
            rituals.completedCount.coerceIn(0, ritualsTotal)
        } else {
            0
        }

        val bondLoaded = bond.loaded
        val bondLevel = if (bondLoaded) bond.progress.level.coerceAtLeast(1) else 1
        val bondTotalPoints = if (bondLoaded) bond.progress.totalPoints.coerceAtLeast(0L) else 0L

        val progressionLoaded = progression.loaded
        val playerLevel = if (progressionLoaded) {
            progression.progress.level.coerceAtLeast(1)
        } else {
            1
        }
        val xpIntoLevel = if (progressionLoaded) {
            progression.progress.xpIntoLevel.coerceAtLeast(0L)
        } else {
            0L
        }
        val xpForNextLevel = if (progressionLoaded) {
            progression.progress.xpForNextLevel.coerceAtLeast(0L)
        } else {
            0L
        }
        val totalXp = if (progressionLoaded) progression.progress.totalXp.coerceAtLeast(0L) else 0L
        val levelUpAvailable = progressionLoaded && progression.pendingLevelUp != null

        val pending = buildPendingActivities(
            questsLoaded = questsLoaded,
            questsReadyToClaim = questsReadyToClaim,
            questsRemaining = (questsTotal - questsCompleted).coerceAtLeast(0),
            ritualsLoaded = ritualsLoaded,
            ritualsRemaining = (ritualsTotal - ritualsCompleted).coerceAtLeast(0),
            levelUpAvailable = levelUpAvailable,
        )

        return DailyOverview(
            questsLoaded = questsLoaded,
            questsCompleted = questsCompleted,
            questsClaimed = questsClaimed,
            questsTotal = questsTotal,
            questsReadyToClaim = questsReadyToClaim,
            ritualsLoaded = ritualsLoaded,
            ritualsCompleted = ritualsCompleted,
            ritualsTotal = ritualsTotal,
            bondLoaded = bondLoaded,
            bondLevel = bondLevel,
            bondTotalPoints = bondTotalPoints,
            progressionLoaded = progressionLoaded,
            playerLevel = playerLevel,
            xpIntoLevel = xpIntoLevel,
            xpForNextLevel = xpForNextLevel,
            totalXp = totalXp,
            levelUpAvailable = levelUpAvailable,
            pendingActivities = pending,
        )
    }

    private fun buildPendingActivities(
        questsLoaded: Boolean,
        questsReadyToClaim: Int,
        questsRemaining: Int,
        ritualsLoaded: Boolean,
        ritualsRemaining: Int,
        levelUpAvailable: Boolean,
    ): List<PendingActivity> {
        val pending = mutableListOf<PendingActivity>()
        if (levelUpAvailable) {
            pending += PendingActivity(PendingActivityType.LEVEL_UP_AVAILABLE)
        }
        if (questsLoaded && questsReadyToClaim > 0) {
            pending += PendingActivity(PendingActivityType.QUEST_REWARDS_READY, questsReadyToClaim)
        }
        if (questsLoaded && questsRemaining > 0) {
            pending += PendingActivity(PendingActivityType.QUESTS_REMAINING, questsRemaining)
        }
        if (ritualsLoaded && ritualsRemaining > 0) {
            pending += PendingActivity(PendingActivityType.RITUALS_REMAINING, ritualsRemaining)
        }
        return pending
    }
}
