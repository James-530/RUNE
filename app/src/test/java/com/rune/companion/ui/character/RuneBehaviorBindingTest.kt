package com.rune.companion.ui.character

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RuneBehaviorBindingTest {
    @Test
    fun greetingEligibility_requiresVisibleResumedAndCharacterAssets() {
        assertTrue(
            RuneCharacterBehaviorRules.isGreetingEligible(
                isVisible = true,
                isResumed = true,
                hasCharacter = true,
            ),
        )
        assertFalse(
            RuneCharacterBehaviorRules.isGreetingEligible(
                isVisible = false,
                isResumed = true,
                hasCharacter = true,
            ),
        )
        assertFalse(
            RuneCharacterBehaviorRules.isGreetingEligible(
                isVisible = true,
                isResumed = false,
                hasCharacter = true,
            ),
        )
        assertFalse(
            RuneCharacterBehaviorRules.isGreetingEligible(
                isVisible = true,
                isResumed = true,
                hasCharacter = false,
            ),
        )
    }

    @Test
    fun idleMomentEligibility_requiresVisibleResumedCharacterWithoutCompetingBehavior() {
        assertTrue(
            RuneCharacterBehaviorRules.isIdleMomentEligible(
                isVisible = true,
                isResumed = true,
                hasCharacter = true,
                hasActiveReaction = false,
                hasPendingGreeting = false,
            ),
        )
        assertFalse(
            RuneCharacterBehaviorRules.isIdleMomentEligible(
                isVisible = false,
                isResumed = true,
                hasCharacter = true,
                hasActiveReaction = false,
                hasPendingGreeting = false,
            ),
        )
        assertFalse(
            RuneCharacterBehaviorRules.isIdleMomentEligible(
                isVisible = true,
                isResumed = false,
                hasCharacter = true,
                hasActiveReaction = false,
                hasPendingGreeting = false,
            ),
        )
        assertFalse(
            RuneCharacterBehaviorRules.isIdleMomentEligible(
                isVisible = true,
                isResumed = true,
                hasCharacter = false,
                hasActiveReaction = false,
                hasPendingGreeting = false,
            ),
        )
        assertFalse(
            RuneCharacterBehaviorRules.isIdleMomentEligible(
                isVisible = true,
                isResumed = true,
                hasCharacter = true,
                hasActiveReaction = true,
                hasPendingGreeting = false,
            ),
        )
        assertFalse(
            RuneCharacterBehaviorRules.isIdleMomentEligible(
                isVisible = true,
                isResumed = true,
                hasCharacter = true,
                hasActiveReaction = false,
                hasPendingGreeting = true,
            ),
        )
        assertFalse(
            RuneCharacterBehaviorRules.isIdleMomentEligible(
                isVisible = true,
                isResumed = true,
                hasCharacter = true,
                hasActiveReaction = false,
                hasPendingGreeting = false,
                ambientEnabled = false,
            ),
        )
        assertTrue(
            RuneCharacterBehaviorRules.isIdleMomentEligible(
                isVisible = true,
                isResumed = true,
                hasCharacter = true,
                hasActiveReaction = false,
                hasPendingGreeting = false,
                ambientEnabled = true,
            ),
        )
    }

    @Test
    fun activeTapReaction_takesPrecedenceOverGreetingExpression() {
        val tap = RuneInteractionEngine.onTap(
            state = RuneInteractionState(),
            nowMs = 1_000L,
        )
        assertTrue(tap.accepted)

        val expression = RuneCharacterBehaviorRules.displayedExpression(
            baseExpression = RuneExpression.Neutral,
            behaviorExpression = RuneExpression.Curious,
            interactionState = tap.state,
            nowMs = 1_500L,
        )

        assertEquals(RuneExpression.Happy, expression)
        assertEquals(1_000L, tap.state.lastAcceptedAtMs)
        assertEquals(2_800L, tap.state.reaction?.endsAtMs)
    }

    @Test
    fun afterTapExpires_behaviorExpressionTakesPrecedenceOverBase() {
        val tap = RuneInteractionEngine.onTap(
            state = RuneInteractionState(),
            nowMs = 1_000L,
        )

        val expression = RuneCharacterBehaviorRules.displayedExpression(
            baseExpression = RuneExpression.Sleepy,
            behaviorExpression = RuneExpression.Curious,
            interactionState = tap.state,
            nowMs = 2_800L,
        )

        assertEquals(RuneExpression.Curious, expression)
        assertEquals(2_800L, tap.state.reaction?.endsAtMs)
    }

    @Test
    fun withoutBehaviorReaction_baseExpressionAppliesAndTapStillWins() {
        val idleExpression = RuneCharacterBehaviorRules.displayedExpression(
            baseExpression = RuneExpression.Sleepy,
            behaviorExpression = null,
            interactionState = RuneInteractionState(),
            nowMs = 1_000L,
        )
        assertEquals(RuneExpression.Sleepy, idleExpression)

        val tap = RuneInteractionEngine.onTap(
            state = RuneInteractionState(),
            nowMs = 1_000L,
        )
        val tapExpression = RuneCharacterBehaviorRules.displayedExpression(
            baseExpression = RuneExpression.Sleepy,
            behaviorExpression = null,
            interactionState = tap.state,
            nowMs = 1_200L,
        )
        assertEquals(RuneExpression.Happy, tapExpression)

        val expiredTapExpression = RuneCharacterBehaviorRules.displayedExpression(
            baseExpression = RuneExpression.Sleepy,
            behaviorExpression = null,
            interactionState = tap.state,
            nowMs = 2_800L,
        )
        assertEquals(RuneExpression.Sleepy, expiredTapExpression)
    }
}
