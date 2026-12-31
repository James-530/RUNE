package com.rune.companion.rituals

enum class DailyRitualId(val key: String) {
    MORNING_GREETING("morning_greeting"),
    MOMENT_TOGETHER("moment_together"),
    DAILY_REFLECTION("daily_reflection"),
    ;

    companion object {
        fun fromKey(key: String): DailyRitualId? =
            entries.firstOrNull { it.key == key }
    }
}

data class DailyRitualState(
    val activeDate: String? = null,
    val completedIds: Set<DailyRitualId> = emptySet(),
)

data class DailyRitualItem(
    val definition: DailyRitualId,
    val completed: Boolean,
)

enum class DailyRitualCompletionResult {
    COMPLETED,
    ALREADY_COMPLETED,
    INVALID_DATE,
}

data class DailyRitualCompletionOutcome(
    val result: DailyRitualCompletionResult,
    val state: DailyRitualState,
)
