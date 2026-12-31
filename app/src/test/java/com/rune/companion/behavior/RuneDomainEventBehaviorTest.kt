package com.rune.companion.behavior

import com.rune.companion.ui.character.RuneCharacterBehaviorRules
import com.rune.companion.ui.character.RuneExpression
import com.rune.companion.ui.character.RuneInteractionEngine
import com.rune.companion.ui.character.RuneInteractionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RuneDomainEventBehaviorTest {
    private class FakeClock(var nowMs: Long = 1_000L) {
        fun advanceBy(deltaMs: Long) {
            nowMs += deltaMs
        }
    }

    private fun controller(clock: FakeClock): RuneBehaviorController =
        RuneBehaviorController(nowMs = { clock.nowMs })

    private fun startCold(controller: RuneBehaviorController) {
        assertEquals(
            RuneForegroundOutput.COLD_START,
            controller.onForegroundInput(RuneForegroundInput.STARTED),
        )
    }

    private fun returnToForeground(controller: RuneBehaviorController) {
        assertEquals(
            RuneForegroundOutput.BACKGROUNDED,
            controller.onForegroundInput(RuneForegroundInput.STOPPED),
        )
        assertEquals(
            RuneForegroundOutput.FOREGROUND_RETURN,
            controller.onForegroundInput(RuneForegroundInput.STARTED),
        )
    }

    private fun questEvent(
        identity: String = "quest-claimed:2026-12-23|daily_check_in",
    ): RuneBehaviorEvent = RuneBehaviorEvent(
        type = RuneBehaviorEventType.QuestClaimed,
        identity = identity,
    )

    private fun levelUpEvent(identity: String = "level-up:2"): RuneBehaviorEvent =
        RuneBehaviorEvent(
            type = RuneBehaviorEventType.LevelUp,
            identity = identity,
        )

    @Test
    fun domainEventDoesNotChangePendingGreetingState() {
        val clock = FakeClock(nowMs = 1_000L)
        val controller = controller(clock)
        startCold(controller)
        returnToForeground(controller)
        val pending = controller.state.value.pendingGreeting
        assertNotNull(pending)

        assertTrue(controller.publishEvent(questEvent()))

        assertEquals(pending, controller.state.value.pendingGreeting)
        val reaction = controller.state.value.activeReaction
        assertEquals(RuneBehaviorEventType.QuestClaimed, reaction?.type)
        assertEquals(RuneExpression.Surprised, reaction?.expression)
        assertEquals(1_000L, reaction?.startedAtMs)
        assertEquals(2_400L, reaction?.endsAtMs)
    }

    @Test
    fun greetingStillOutranksActiveDomainReaction() {
        val clock = FakeClock(nowMs = 1_000L)
        val controller = controller(clock)
        startCold(controller)
        assertTrue(controller.publishEvent(questEvent()))
        assertEquals(
            RuneBehaviorEventType.QuestClaimed,
            controller.state.value.activeReaction?.type,
        )

        returnToForeground(controller)
        assertTrue(controller.consumePendingGreeting(isCharacterStageEligible = true))

        val reaction = controller.state.value.activeReaction
        assertEquals(RuneBehaviorEventType.ForegroundGreeting, reaction?.type)
        assertEquals(RuneExpression.Curious, reaction?.expression)
        assertEquals(6, reaction?.priority)
        assertNull(controller.state.value.pendingGreeting)
    }

    @Test
    fun domainEventDuringActiveGreeting_isRejectedByPriorityRules() {
        val clock = FakeClock(nowMs = 1_000L)
        val controller = controller(clock)
        startCold(controller)
        returnToForeground(controller)
        assertTrue(controller.consumePendingGreeting(isCharacterStageEligible = true))
        val greetingReaction = controller.state.value.activeReaction
        assertNotNull(greetingReaction)

        clock.advanceBy(100L)
        assertFalse(controller.publishEvent(questEvent()))
        assertFalse(controller.publishEvent(levelUpEvent()))

        assertEquals(greetingReaction, controller.state.value.activeReaction)
        assertNull(controller.state.value.pendingGreeting)
    }

    @Test
    fun refreshDoesNotReplayDomainEventOrForgetDeduplication() {
        val clock = FakeClock(nowMs = 1_000L)
        val controller = controller(clock)
        val event = levelUpEvent()

        assertTrue(controller.publishEvent(event))
        assertEquals(
            RuneBehaviorEventType.LevelUp,
            controller.state.value.activeReaction?.type,
        )

        clock.advanceBy(2_000L)
        assertNull(controller.refresh().activeReaction)
        assertNull(controller.refresh().activeReaction)
        assertFalse(controller.publishEvent(event))
        assertNull(controller.refresh().activeReaction)
    }

    @Test
    fun tapExpressionPrecedenceAndInteractionCooldownRemainUnchanged() {
        val clock = FakeClock(nowMs = 1_000L)
        val controller = controller(clock)
        assertTrue(controller.publishEvent(levelUpEvent()))
        val behaviorExpression = controller.state.value.activeReaction?.expression
        assertEquals(RuneExpression.Surprised, behaviorExpression)

        val interactionState = RuneInteractionState()
        assertEquals(
            RuneExpression.Surprised,
            RuneCharacterBehaviorRules.displayedExpression(
                baseExpression = RuneExpression.Neutral,
                behaviorExpression = behaviorExpression,
                interactionState = interactionState,
                nowMs = 1_000L,
            ),
        )

        val tap = RuneInteractionEngine.onTap(interactionState, nowMs = 1_000L)
        assertTrue(tap.accepted)
        assertEquals(
            RuneExpression.Happy,
            RuneCharacterBehaviorRules.displayedExpression(
                baseExpression = RuneExpression.Neutral,
                behaviorExpression = behaviorExpression,
                interactionState = tap.state,
                nowMs = 1_500L,
            ),
        )

        val rejectedTap = RuneInteractionEngine.onTap(tap.state, nowMs = 1_200L)
        assertFalse(rejectedTap.accepted)
        assertEquals(tap.state, rejectedTap.state)
        assertEquals(
            RuneExpression.Surprised,
            RuneCharacterBehaviorRules.displayedExpression(
                baseExpression = RuneExpression.Neutral,
                behaviorExpression = behaviorExpression,
                interactionState = tap.state,
                nowMs = 2_800L,
            ),
        )
        assertEquals(
            600L,
            RuneInteractionEngine.cooldownRemainingMs(tap.state, nowMs = 1_200L),
        )

        clock.advanceBy(3_000L)
        assertTrue(
            controller.publishEvent(
                RuneBehaviorEvent(
                    type = RuneBehaviorEventType.AchievementUnlocked,
                    identity = "achievement-unlocked:first_steps",
                ),
            ),
        )
        assertEquals(
            600L,
            RuneInteractionEngine.cooldownRemainingMs(tap.state, nowMs = 1_200L),
        )
    }

    @Test
    fun higherPriorityDomainEventReplacesLowerPriorityReaction() {
        val clock = FakeClock(nowMs = 1_000L)
        val controller = controller(clock)
        assertTrue(controller.publishEvent(questEvent()))

        assertTrue(controller.publishEvent(levelUpEvent()))
        val reaction = controller.state.value.activeReaction
        assertEquals(RuneBehaviorEventType.LevelUp, reaction?.type)
        assertEquals(RuneExpression.Surprised, reaction?.expression)
        assertEquals(1_000L, reaction?.startedAtMs)
        assertEquals(3_000L, reaction?.endsAtMs)
    }

    @Test
    fun coldStartAndUnchangedRefresh_doNotCreateDomainReactions() {
        val clock = FakeClock(nowMs = 1_000L)
        val controller = controller(clock)
        startCold(controller)

        assertNull(controller.refresh().pendingGreeting)
        assertNull(controller.refresh().activeReaction)
        assertNull(controller.refresh().activeReaction)
    }
}
