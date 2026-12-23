package com.rune.companion.quests

object DailyQuestEngine {
    fun ensureCurrentDay(
        state: DailyQuestState,
        today: String,
        catalog: List<DailyQuestDefinition>,
    ): DailyQuestState {
        if (state.activeDate != today) {
            return state.copy(
                activeDate = today,
                progressByQuestId = catalog.associate { it.id to 0 },
            )
        }

        val normalizedProgress = catalog.associate { definition ->
            val progress = (state.progressByQuestId[definition.id] ?: 0)
                .coerceIn(0, definition.target)
            definition.id to progress
        }
        if (normalizedProgress == state.progressByQuestId) return state
        return state.copy(progressByQuestId = normalizedProgress)
    }

    fun recordEvent(
        state: DailyQuestState,
        event: QuestEvent,
        today: String,
        catalog: List<DailyQuestDefinition>,
    ): DailyQuestState {
        val current = ensureCurrentDay(state, today, catalog)
        val definition = catalog.firstOrNull { it.event == event } ?: return current
        if (isClaimed(current, definition.id)) return current

        val previousProgress = current.progressByQuestId[definition.id] ?: 0
        val nextProgress = (previousProgress + 1).coerceAtMost(definition.target)
        if (nextProgress == previousProgress) return current

        return current.copy(
            progressByQuestId = current.progressByQuestId + (definition.id to nextProgress),
        )
    }

    fun claim(
        state: DailyQuestState,
        questId: String,
        today: String,
        claimedAtEpochMillis: Long,
        catalog: List<DailyQuestDefinition>,
    ): ClaimOutcome {
        val current = ensureCurrentDay(state, today, catalog)
        val definition = catalog.firstOrNull { it.id == questId }
            ?: return ClaimOutcome(ClaimResult.NOT_COMPLETE, current)

        if (isClaimed(current, questId)) {
            return ClaimOutcome(ClaimResult.ALREADY_CLAIMED, current)
        }

        val progress = current.progressByQuestId[questId] ?: 0
        if (progress < definition.target) {
            return ClaimOutcome(ClaimResult.NOT_COMPLETE, current)
        }

        val record = QuestClaimRecord(
            date = today,
            questId = questId,
            rewardXp = definition.rewardXp,
            claimedAtEpochMillis = claimedAtEpochMillis,
        )
        return ClaimOutcome(
            result = ClaimResult.CLAIMED,
            state = current.copy(claims = current.claims + record),
        )
    }

    fun items(
        state: DailyQuestState,
        catalog: List<DailyQuestDefinition>,
    ): List<DailyQuestItem> = catalog.map { definition ->
        val claimed = isClaimed(state, definition.id)
        val savedProgress = (state.progressByQuestId[definition.id] ?: 0)
            .coerceIn(0, definition.target)
        val progress = if (claimed) definition.target else savedProgress
        DailyQuestItem(
            definition = definition,
            progress = progress,
            completed = progress >= definition.target,
            claimed = claimed,
        )
    }

    fun isClaimed(state: DailyQuestState, questId: String): Boolean {
        val activeDate = state.activeDate ?: return false
        return state.claims.any { it.date == activeDate && it.questId == questId }
    }
}
