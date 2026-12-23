package com.rune.companion.ui.character

data class RuneInteractionConfig(
    val cooldownMs: Long = 800L,
    val reactionDurationMs: Long = 1_800L,
    val tapExpression: RuneExpression = RuneExpression.Happy,
) {
    companion object {
        val Default = RuneInteractionConfig()
    }
}

data class RuneReaction(
    val expression: RuneExpression,
    val startedAtMs: Long,
    val endsAtMs: Long,
)

data class RuneInteractionState(
    val reaction: RuneReaction? = null,
    val lastAcceptedAtMs: Long? = null,
)

data class RuneInteractionFeedback(
    val expression: RuneExpression,
    val progress: Float,
)

data class RuneTapResult(
    val state: RuneInteractionState,
    val accepted: Boolean,
)

/** Pure interaction rules; callers supply monotonic active-time milliseconds. */
object RuneInteractionEngine {
    fun onTap(
        state: RuneInteractionState,
        nowMs: Long,
        config: RuneInteractionConfig = RuneInteractionConfig.Default,
    ): RuneTapResult {
        val safeNow = nowMs.coerceAtLeast(0L)
        if (cooldownRemainingMs(state, safeNow, config) > 0L) {
            return RuneTapResult(state = state, accepted = false)
        }

        val durationMs = config.reactionDurationMs.coerceAtLeast(0L)
        val reaction = RuneReaction(
            expression = config.tapExpression,
            startedAtMs = safeNow,
            endsAtMs = saturatingAdd(safeNow, durationMs),
        )
        return RuneTapResult(
            state = RuneInteractionState(
                reaction = reaction,
                lastAcceptedAtMs = safeNow,
            ),
            accepted = true,
        )
    }

    fun feedbackAt(
        state: RuneInteractionState,
        nowMs: Long,
    ): RuneInteractionFeedback? {
        val reaction = state.reaction ?: return null
        val safeNow = nowMs.coerceAtLeast(0L)
        if (safeNow < reaction.startedAtMs || safeNow >= reaction.endsAtMs) {
            return null
        }
        val durationMs = reaction.endsAtMs - reaction.startedAtMs
        if (durationMs <= 0L) return null
        val elapsedMs = safeNow - reaction.startedAtMs
        val progress = (elapsedMs.toDouble() / durationMs.toDouble())
            .coerceIn(0.0, 1.0)
            .toFloat()
        return RuneInteractionFeedback(
            expression = reaction.expression,
            progress = progress,
        )
    }

    fun displayedExpression(
        state: RuneInteractionState,
        nowMs: Long,
        baseExpression: RuneExpression = RuneExpression.Neutral,
    ): RuneExpression =
        feedbackAt(state, nowMs)?.expression ?: baseExpression

    fun cooldownRemainingMs(
        state: RuneInteractionState,
        nowMs: Long,
        config: RuneInteractionConfig = RuneInteractionConfig.Default,
    ): Long {
        val lastAcceptedAtMs = state.lastAcceptedAtMs ?: return 0L
        val cooldownMs = config.cooldownMs.coerceAtLeast(0L)
        if (cooldownMs == 0L) return 0L
        val safeNow = nowMs.coerceAtLeast(0L)
        val nextAllowedAtMs = saturatingAdd(lastAcceptedAtMs, cooldownMs)
        if (safeNow >= nextAllowedAtMs) return 0L
        return nextAllowedAtMs - safeNow
    }

    private fun saturatingAdd(value: Long, delta: Long): Long {
        if (delta <= 0L) return value
        if (value > Long.MAX_VALUE - delta) return Long.MAX_VALUE
        return value + delta
    }
}
