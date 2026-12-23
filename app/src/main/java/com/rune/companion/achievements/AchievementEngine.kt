package com.rune.companion.achievements

import com.rune.companion.progression.ProgressionEngine
import com.rune.companion.quests.DailyQuestCatalog
import com.rune.companion.quests.QuestClaimRecord

object AchievementEngine {
    fun buildSnapshot(
        claims: List<QuestClaimRecord>,
        level: Int,
    ): AchievementSnapshot {
        val uniqueClaims = claims.distinctBy { ProgressionEngine.claimKey(it) }
        return AchievementSnapshot(
            claimedQuestCount = uniqueClaims.size,
            dailyCheckInDays = uniqueClaims
                .asSequence()
                .filter { it.questId == DailyQuestCatalog.DAILY_CHECK_IN_ID }
                .map { it.date }
                .toSet()
                .size,
            activeQuestDays = uniqueClaims
                .asSequence()
                .map { it.date }
                .toSet()
                .size,
            level = level.coerceAtLeast(1),
        )
    }

    fun synchronizeAndSave(
        currentState: AchievementState,
        snapshot: AchievementSnapshot,
        catalog: List<AchievementDefinition> = AchievementCatalog.achievements,
        save: (AchievementState) -> Boolean,
    ): AchievementSaveResult {
        val newlyUnlockedIds = LinkedHashSet<String>()
        for (definition in catalog) {
            if (definition.id !in currentState.unlockedIds &&
                progressFor(definition, snapshot) >= definition.target
            ) {
                newlyUnlockedIds.add(definition.id)
            }
        }
        if (newlyUnlockedIds.isEmpty()) {
            return AchievementSaveResult(
                state = currentState,
                saved = true,
                changed = false,
            )
        }

        val updated = currentState.copy(
            unlockedIds = currentState.unlockedIds.toSet() + newlyUnlockedIds,
        )
        return if (save(updated)) {
            AchievementSaveResult(
                state = updated,
                saved = true,
                changed = true,
                newlyUnlockedIds = newlyUnlockedIds.toSet(),
            )
        } else {
            AchievementSaveResult(
                state = currentState,
                saved = false,
                changed = true,
            )
        }
    }

    fun buildItems(
        state: AchievementState,
        snapshot: AchievementSnapshot,
        catalog: List<AchievementDefinition> = AchievementCatalog.achievements,
    ): List<AchievementItem> = catalog.map { definition ->
        AchievementItem(
            definition = definition,
            current = progressFor(definition, snapshot).coerceIn(0, definition.target),
            unlocked = definition.id in state.unlockedIds,
        )
    }

    private fun progressFor(
        definition: AchievementDefinition,
        snapshot: AchievementSnapshot,
    ): Int = when (definition.metric) {
        AchievementMetric.CLAIMED_QUESTS -> snapshot.claimedQuestCount
        AchievementMetric.DAILY_CHECK_IN_DAYS -> snapshot.dailyCheckInDays
        AchievementMetric.ACTIVE_QUEST_DAYS -> snapshot.activeQuestDays
        AchievementMetric.PLAYER_LEVEL -> snapshot.level
    }
}
