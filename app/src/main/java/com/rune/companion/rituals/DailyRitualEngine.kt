package com.rune.companion.rituals

object DailyRitualEngine {
    val rituals: List<DailyRitualId> = DailyRitualId.entries

    fun ensureCurrentDay(state: DailyRitualState, today: String): DailyRitualState {
        if (today.isBlank()) return state
        if (state.activeDate != today) {
            return DailyRitualState(activeDate = today, completedIds = emptySet())
        }
        return state
    }

    fun complete(
        state: DailyRitualState,
        today: String,
        ritualId: DailyRitualId,
    ): DailyRitualCompletionOutcome {
        if (today.isBlank()) {
            return DailyRitualCompletionOutcome(
                result = DailyRitualCompletionResult.INVALID_DATE,
                state = state,
            )
        }
        val current = ensureCurrentDay(state, today)
        if (ritualId in current.completedIds) {
            return DailyRitualCompletionOutcome(
                result = DailyRitualCompletionResult.ALREADY_COMPLETED,
                state = current,
            )
        }
        return DailyRitualCompletionOutcome(
            result = DailyRitualCompletionResult.COMPLETED,
            state = current.copy(completedIds = current.completedIds + ritualId),
        )
    }

    fun items(state: DailyRitualState, today: String): List<DailyRitualItem> {
        val current = ensureCurrentDay(state, today)
        return rituals.map { ritualId ->
            DailyRitualItem(
                definition = ritualId,
                completed = ritualId in current.completedIds,
            )
        }
    }

    fun completedIds(state: DailyRitualState, today: String): Set<DailyRitualId> =
        ensureCurrentDay(state, today).completedIds

    fun completedCount(state: DailyRitualState, today: String): Int =
        completedIds(state, today).size
}
