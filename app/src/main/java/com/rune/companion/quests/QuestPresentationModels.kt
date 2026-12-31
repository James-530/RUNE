package com.rune.companion.quests

import com.rune.companion.bond.BondCatalog

enum class QuestPresentationStatus {
    NOT_STARTED,
    IN_PROGRESS,
    REWARD_READY,
    CLAIMED,
}

data class QuestPresentationItem(
    val quest: DailyQuestItem,
    val status: QuestPresentationStatus,
    val rewardXp: Int,
    val rewardBond: Long,
) {
    val progress: Int
        get() = quest.progress

    val target: Int
        get() = quest.definition.target

    val completed: Boolean
        get() = quest.completed

    val claimed: Boolean
        get() = quest.claimed

    val progressFraction: Float
        get() = if (target > 0) {
            (progress.toFloat() / target.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

data class DailyQuestProgressOverview(
    val totalCount: Int = 0,
    val completedCount: Int = 0,
    val claimedCount: Int = 0,
    val rewardReadyCount: Int = 0,
    val remainingCount: Int = 0,
    val unclaimedCount: Int = 0,
    val xpEarnedToday: Long = 0L,
    val totalXpEarnedFromQuests: Long = 0L,
    val allDailyQuestsCompleted: Boolean = false,
    val allDailyQuestsClaimed: Boolean = false,
) {
    val completionFraction: Float
        get() = if (totalCount > 0) {
            (completedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

data class DailyQuestPresentation(
    val activeDate: String? = null,
    val items: List<QuestPresentationItem> = emptyList(),
    val overview: DailyQuestProgressOverview = DailyQuestProgressOverview(),
)

data class QuestClaimConfirmation(
    val date: String,
    val questId: String,
    val rewardXp: Int,
    val rewardBond: Long,
    val claimedCountToday: Int,
    val totalQuestsToday: Int,
    val allDailyQuestsClaimed: Boolean,
) {
    val multipleClaimsToday: Boolean
        get() = claimedCountToday >= 2
}

object QuestPresentationEngine {
    val bondRewardPerClaim: Long
        get() = BondCatalog.CLAIM_POINTS

    fun statusFor(item: DailyQuestItem): QuestPresentationStatus = when {
        item.claimed -> QuestPresentationStatus.CLAIMED
        item.completed -> QuestPresentationStatus.REWARD_READY
        item.progress > 0 -> QuestPresentationStatus.IN_PROGRESS
        else -> QuestPresentationStatus.NOT_STARTED
    }

    fun build(
        state: DailyQuestState,
        catalog: List<DailyQuestDefinition>,
        questItems: List<DailyQuestItem> = DailyQuestEngine.items(state, catalog),
    ): DailyQuestPresentation {
        val items = questItems.map { item ->
            QuestPresentationItem(
                quest = item,
                status = statusFor(item),
                rewardXp = item.definition.rewardXp.coerceAtLeast(0),
                rewardBond = bondRewardPerClaim,
            )
        }
        val total = items.size
        val completed = items.count { it.completed }
        val claimed = items.count { it.claimed }
        val rewardReady = items.count { it.status == QuestPresentationStatus.REWARD_READY }
        val remaining = (total - completed).coerceAtLeast(0)
        val unclaimed = (total - claimed).coerceAtLeast(0)
        val activeDate = state.activeDate
        val uniqueClaims = state.claims.distinctBy { "${it.date}|${it.questId}" }
        val xpToday = if (activeDate == null) {
            0L
        } else {
            uniqueClaims
                .filter { it.date == activeDate }
                .sumOf { it.rewardXp.coerceAtLeast(0).toLong() }
        }
        val totalXp = uniqueClaims.sumOf { it.rewardXp.coerceAtLeast(0).toLong() }
        val overview = DailyQuestProgressOverview(
            totalCount = total,
            completedCount = completed,
            claimedCount = claimed,
            rewardReadyCount = rewardReady,
            remainingCount = remaining,
            unclaimedCount = unclaimed,
            xpEarnedToday = xpToday,
            totalXpEarnedFromQuests = totalXp,
            allDailyQuestsCompleted = total > 0 && completed >= total,
            allDailyQuestsClaimed = total > 0 && claimed >= total,
        )
        return DailyQuestPresentation(
            activeDate = activeDate,
            items = items,
            overview = overview,
        )
    }

    fun claimConfirmation(
        result: ClaimResult,
        questId: String,
        presentation: DailyQuestPresentation,
    ): QuestClaimConfirmation? {
        if (result != ClaimResult.CLAIMED) return null
        val item = presentation.items.firstOrNull { it.quest.definition.id == questId }
            ?: return null
        if (!item.claimed) return null
        val date = presentation.activeDate ?: return null
        return QuestClaimConfirmation(
            date = date,
            questId = questId,
            rewardXp = item.rewardXp,
            rewardBond = item.rewardBond,
            claimedCountToday = presentation.overview.claimedCount,
            totalQuestsToday = presentation.overview.totalCount,
            allDailyQuestsClaimed = presentation.overview.allDailyQuestsClaimed,
        )
    }
}
