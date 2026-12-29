package com.rune.companion.behavior

import com.rune.companion.ui.character.RuneExpression

/** Maps awareness cues to existing RUNE expressions; no new artwork required. */
object RuneAwarenessExpressions {
    fun expressionFor(type: RuneAwarenessCueType): RuneExpression? = when (type) {
        RuneAwarenessCueType.LONG_ABSENCE -> RuneExpression.Happy
        RuneAwarenessCueType.LATE_NIGHT -> RuneExpression.Sleepy
        RuneAwarenessCueType.PENDING_QUESTS -> RuneExpression.Curious
    }
}
