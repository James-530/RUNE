package com.rune.companion.ui.character

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RuneInteractionTest {
    private val config = RuneInteractionConfig.Default

    @Test
    fun acceptedTap_selectsHappyWithExpectedReactionInterval() {
        val result = RuneInteractionEngine.onTap(
            state = RuneInteractionState(),
            nowMs = 1_000L,
            config = config,
        )

        assertTrue(result.accepted)
        val reaction = result.state.reaction
        assertNotNull(reaction)
        assertEquals(RuneExpression.Happy, reaction?.expression)
        assertEquals(1_000L, reaction?.startedAtMs)
        assertEquals(2_800L, reaction?.endsAtMs)
        assertEquals(1_000L, result.state.lastAcceptedAtMs)
    }

    @Test
    fun tapBeforeCooldown_isRejectedWithoutChangingState() {
        val first = RuneInteractionEngine.onTap(RuneInteractionState(), 1_000L, config)

        val second = RuneInteractionEngine.onTap(first.state, 1_799L, config)

        assertFalse(second.accepted)
        assertEquals(first.state, second.state)
        assertEquals(1_000L, second.state.lastAcceptedAtMs)
        assertEquals(2_800L, second.state.reaction?.endsAtMs)
    }

    @Test
    fun tapAtExactCooldownBoundary_isAccepted() {
        val first = RuneInteractionEngine.onTap(RuneInteractionState(), 1_000L, config)

        val second = RuneInteractionEngine.onTap(first.state, 1_800L, config)

        assertTrue(second.accepted)
        assertEquals(1_800L, second.state.reaction?.startedAtMs)
        assertEquals(3_600L, second.state.reaction?.endsAtMs)
        assertEquals(1_800L, second.state.lastAcceptedAtMs)
    }

    @Test
    fun rejectedTaps_doNotResetOrExtendCooldown() {
        val first = RuneInteractionEngine.onTap(RuneInteractionState(), 1_000L, config)
        val rejected1 = RuneInteractionEngine.onTap(first.state, 1_200L, config)
        val rejected2 = RuneInteractionEngine.onTap(rejected1.state, 1_700L, config)
        assertFalse(rejected1.accepted)
        assertFalse(rejected2.accepted)

        val accepted = RuneInteractionEngine.onTap(rejected2.state, 1_800L, config)

        assertTrue(accepted.accepted)
        assertEquals(1_800L, accepted.state.lastAcceptedAtMs)
    }

    @Test
    fun tapAfterCooldown_refreshesAndExtendsActiveReaction() {
        val first = RuneInteractionEngine.onTap(RuneInteractionState(), 1_000L, config)
        assertEquals(2_800L, first.state.reaction?.endsAtMs)

        val second = RuneInteractionEngine.onTap(first.state, 1_900L, config)

        assertTrue(second.accepted)
        assertEquals(1_900L, second.state.reaction?.startedAtMs)
        assertEquals(3_700L, second.state.reaction?.endsAtMs)
        val feedback = RuneInteractionEngine.feedbackAt(second.state, 3_000L)
        assertNotNull(feedback)
        assertEquals(RuneExpression.Happy, feedback?.expression)
    }

    @Test
    fun feedback_isActiveBeforeExpiryAndNullAtOrAfterExpiry() {
        val state = RuneInteractionEngine.onTap(
            RuneInteractionState(),
            1_000L,
            config,
        ).state

        assertNotNull(RuneInteractionEngine.feedbackAt(state, 1_000L))
        assertNotNull(RuneInteractionEngine.feedbackAt(state, 2_799L))
        assertNull(RuneInteractionEngine.feedbackAt(state, 2_800L))
        assertNull(RuneInteractionEngine.feedbackAt(state, 5_000L))
    }

    @Test
    fun displayedExpression_restoresBaseExpressionAfterExpiry() {
        val state = RuneInteractionEngine.onTap(
            RuneInteractionState(),
            1_000L,
            config,
        ).state

        assertEquals(
            RuneExpression.Happy,
            RuneInteractionEngine.displayedExpression(state, 2_799L, RuneExpression.Neutral),
        )
        assertEquals(
            RuneExpression.Neutral,
            RuneInteractionEngine.displayedExpression(state, 2_800L, RuneExpression.Neutral),
        )
        assertEquals(
            RuneExpression.Curious,
            RuneInteractionEngine.displayedExpression(state, 2_800L, RuneExpression.Curious),
        )
        assertEquals(
            RuneExpression.Curious,
            RuneInteractionEngine.displayedExpression(
                RuneInteractionState(),
                1_000L,
                RuneExpression.Curious,
            ),
        )
    }

    @Test
    fun customConfig_honorsExpressionCooldownAndDuration() {
        val custom = RuneInteractionConfig(
            cooldownMs = 250L,
            reactionDurationMs = 500L,
            tapExpression = RuneExpression.Surprised,
        )
        val first = RuneInteractionEngine.onTap(RuneInteractionState(), 100L, custom)

        assertTrue(first.accepted)
        assertEquals(RuneExpression.Surprised, first.state.reaction?.expression)
        assertEquals(600L, first.state.reaction?.endsAtMs)

        val tooSoon = RuneInteractionEngine.onTap(first.state, 349L, custom)
        assertFalse(tooSoon.accepted)

        val accepted = RuneInteractionEngine.onTap(tooSoon.state, 350L, custom)
        assertTrue(accepted.accepted)
        assertEquals(850L, accepted.state.reaction?.endsAtMs)
        assertEquals(
            RuneExpression.Surprised,
            RuneInteractionEngine.displayedExpression(accepted.state, 849L),
        )
        assertEquals(
            RuneExpression.Neutral,
            RuneInteractionEngine.displayedExpression(accepted.state, 850L),
        )
    }

    @Test
    fun allRequestedLogicalExpressions_canDriveReactions() {
        val expressions = listOf(
            RuneExpression.Neutral,
            RuneExpression.Happy,
            RuneExpression.Curious,
            RuneExpression.Surprised,
            RuneExpression.Sleepy,
        )
        for (expression in expressions) {
            val result = RuneInteractionEngine.onTap(
                state = RuneInteractionState(),
                nowMs = 1_000L,
                config = RuneInteractionConfig(tapExpression = expression),
            )
            assertTrue(result.accepted)
            assertEquals(expression, result.state.reaction?.expression)
            assertEquals(
                expression,
                RuneInteractionEngine.feedbackAt(result.state, 1_000L)?.expression,
            )
        }
    }

    @Test
    fun cooldownRemaining_isCorrectInsideAndAfterWindow() {
        val initial = RuneInteractionState()
        assertEquals(
            0L,
            RuneInteractionEngine.cooldownRemainingMs(initial, 1_000L, config),
        )

        val state = RuneInteractionEngine.onTap(initial, 1_000L, config).state

        assertEquals(800L, RuneInteractionEngine.cooldownRemainingMs(state, 1_000L, config))
        assertEquals(400L, RuneInteractionEngine.cooldownRemainingMs(state, 1_400L, config))
        assertEquals(1L, RuneInteractionEngine.cooldownRemainingMs(state, 1_799L, config))
        assertEquals(0L, RuneInteractionEngine.cooldownRemainingMs(state, 1_800L, config))
        assertEquals(0L, RuneInteractionEngine.cooldownRemainingMs(state, 5_000L, config))
    }

    @Test
    fun reactionProgress_startsAtZeroAndStaysWithinBounds() {
        val state = RuneInteractionEngine.onTap(
            RuneInteractionState(),
            1_000L,
            config,
        ).state

        val startFeedback = requireNotNull(RuneInteractionEngine.feedbackAt(state, 1_000L))
        val midFeedback = requireNotNull(RuneInteractionEngine.feedbackAt(state, 1_900L))
        assertEquals(0f, startFeedback.progress, 0.0001f)
        assertEquals(0.5f, midFeedback.progress, 0.0001f)
        for (nowMs in 1_000L..2_799L step 37L) {
            val feedback = RuneInteractionEngine.feedbackAt(state, nowMs)
            assertNotNull(feedback)
            val progress = feedback?.progress ?: error("Expected active feedback")
            assertTrue(progress >= 0f && progress <= 1f)
        }
        assertNull(RuneInteractionEngine.feedbackAt(state, 2_800L))
    }

    @Test
    fun frozenTimestamp_leavesReactionAndCooldownUnchangedUntilTimeAdvances() {
        val state = RuneInteractionEngine.onTap(
            RuneInteractionState(),
            1_000L,
            config,
        ).state

        val firstFeedback = RuneInteractionEngine.feedbackAt(state, 1_500L)
        val secondFeedback = RuneInteractionEngine.feedbackAt(state, 1_500L)
        assertEquals(firstFeedback, secondFeedback)
        assertEquals(
            300L,
            RuneInteractionEngine.cooldownRemainingMs(state, 1_500L, config),
        )
        val frozenTap = RuneInteractionEngine.onTap(state, 1_500L, config)
        assertFalse(frozenTap.accepted)
        assertEquals(state, frozenTap.state)

        val laterTap = RuneInteractionEngine.onTap(frozenTap.state, 1_800L, config)
        assertTrue(laterTap.accepted)
        assertEquals(3_600L, laterTap.state.reaction?.endsAtMs)
    }

    @Test
    fun zeroAndNegativeConfigValues_areHandledSafely() {
        val zeroCooldown = RuneInteractionConfig(
            cooldownMs = 0L,
            reactionDurationMs = 1_800L,
        )
        val first = RuneInteractionEngine.onTap(RuneInteractionState(), 1_000L, zeroCooldown)
        val second = RuneInteractionEngine.onTap(first.state, 1_000L, zeroCooldown)
        assertTrue(first.accepted)
        assertTrue(second.accepted)
        assertNotNull(RuneInteractionEngine.feedbackAt(second.state, 1_000L))

        val zeroDuration = RuneInteractionConfig(
            cooldownMs = 800L,
            reactionDurationMs = 0L,
        )
        val zeroTap = RuneInteractionEngine.onTap(RuneInteractionState(), 1_000L, zeroDuration)
        assertTrue(zeroTap.accepted)
        assertNull(RuneInteractionEngine.feedbackAt(zeroTap.state, 1_000L))
        assertFalse(RuneInteractionEngine.onTap(zeroTap.state, 1_500L, zeroDuration).accepted)

        val negative = RuneInteractionConfig(
            cooldownMs = -10L,
            reactionDurationMs = -5L,
        )
        val negativeTap = RuneInteractionEngine.onTap(RuneInteractionState(), 1_000L, negative)
        assertTrue(negativeTap.accepted)
        assertNull(RuneInteractionEngine.feedbackAt(negativeTap.state, 1_000L))
        assertEquals(
            0L,
            RuneInteractionEngine.cooldownRemainingMs(negativeTap.state, 1_000L, negative),
        )
        assertTrue(
            RuneInteractionEngine.onTap(negativeTap.state, 1_000L, negative).accepted,
        )
    }

    @Test
    fun extremeTimestamps_doNotOverflow() {
        val nearMax = Long.MAX_VALUE - 100L
        val result = RuneInteractionEngine.onTap(
            RuneInteractionState(),
            nearMax,
            config,
        )

        assertTrue(result.accepted)
        assertEquals(Long.MAX_VALUE, result.state.reaction?.endsAtMs)
        assertNotNull(RuneInteractionEngine.feedbackAt(result.state, nearMax))
        assertNull(RuneInteractionEngine.feedbackAt(result.state, Long.MAX_VALUE))
        assertTrue(
            RuneInteractionEngine.cooldownRemainingMs(result.state, nearMax, config) >= 0L,
        )
        assertEquals(
            0L,
            RuneInteractionEngine.cooldownRemainingMs(
                result.state,
                Long.MAX_VALUE,
                config,
            ),
        )
    }
}
