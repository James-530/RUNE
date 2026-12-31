package com.rune.companion.rituals

import com.rune.companion.behavior.RuneBehaviorEvent
import com.rune.companion.behavior.RuneBehaviorEventType
import com.rune.companion.behavior.RuneDialogue
import com.rune.companion.ui.character.RuneExpression

internal fun dailyRitualDialogue(ritualId: DailyRitualId): RuneDialogue = when (ritualId) {
    DailyRitualId.MORNING_GREETING -> RuneDialogue.RitualMorningGreeting
    DailyRitualId.MOMENT_TOGETHER -> RuneDialogue.RitualMomentTogether
    DailyRitualId.DAILY_REFLECTION -> RuneDialogue.RitualReflection
}

internal fun dailyRitualExpression(ritualId: DailyRitualId): RuneExpression = when (ritualId) {
    DailyRitualId.MORNING_GREETING -> RuneExpression.Happy
    DailyRitualId.MOMENT_TOGETHER -> RuneExpression.Happy
    DailyRitualId.DAILY_REFLECTION -> RuneExpression.Thinking
}

internal fun dailyRitualBehaviorEvents(
    saved: Boolean,
    date: String,
    ritualId: DailyRitualId,
): List<RuneBehaviorEvent> {
    if (!saved || date.isBlank()) return emptyList()
    return listOf(
        RuneBehaviorEvent(
            type = RuneBehaviorEventType.DailyRitualCompleted,
            identity = "daily-ritual:$date|${ritualId.key}",
            expression = dailyRitualExpression(ritualId),
            dialogue = dailyRitualDialogue(ritualId),
        ),
    )
}
