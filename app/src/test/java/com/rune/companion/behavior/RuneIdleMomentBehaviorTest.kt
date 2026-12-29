package com.rune.companion.behavior

import com.rune.companion.ui.character.RuneCharacterBehaviorRules
import com.rune.companion.ui.character.RuneExpression
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RuneIdleMomentBehaviorTest {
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

    @Test
    fun idleMoment_doesNotTriggerBeforeIdleDelayAndTriggersOnceDue() {
        val clock = FakeClock()
        val controller = controller(clock)
        startCold(controller)

        assertEquals(
            RuneBehaviorController.IDLE_MOMENT_DELAY_MS,
            controller.idleMomentDelayRemainingMs(isEligible = true),
        )
        clock.advanceBy(RuneBehaviorController.IDLE_MOMENT_DELAY_MS - 1L)
        assertEquals(1L, controller.idleMomentDelayRemainingMs(isEligible = true))
        assertFalse(controller.publishIdleMoment(isEligible = true))
        assertNull(controller.state.value.activeReaction)

        clock.advanceBy(1L)
        assertTrue(controller.publishIdleMoment(isEligible = true))
        val reaction = controller.state.value.activeReaction
        assertNotNull(reaction)
        assertEquals(RuneBehaviorEventType.SubtleIdleMoment, reaction?.type)
        assertEquals(RuneExpression.Thinking, reaction?.expression)
        assertEquals(0, reaction?.priority)
        assertEquals(13_000L, reaction?.startedAtMs)
        assertEquals(14_600L, reaction?.endsAtMs)
    }

    @Test
    fun idleMoment_doesNotTriggerWhenIneligibleOrBackgrounded() {
        val clock = FakeClock()
        val controller = controller(clock)
        startCold(controller)

        assertNull(controller.idleMomentDelayRemainingMs(isEligible = false))
        assertFalse(controller.publishIdleMoment(isEligible = false))
        assertNull(controller.state.value.activeReaction)

        assertEquals(
            RuneBehaviorController.IDLE_MOMENT_DELAY_MS,
            controller.idleMomentDelayRemainingMs(isEligible = true),
        )
        clock.advanceBy(5_000L)
        assertNull(controller.idleMomentDelayRemainingMs(isEligible = false))
        assertEquals(
            RuneBehaviorController.IDLE_MOMENT_DELAY_MS,
            controller.idleMomentDelayRemainingMs(isEligible = true),
        )

        clock.advanceBy(RuneBehaviorController.IDLE_MOMENT_DELAY_MS)
        assertEquals(
            RuneForegroundOutput.BACKGROUNDED,
            controller.onForegroundInput(RuneForegroundInput.STOPPED),
        )
        assertNull(controller.idleMomentDelayRemainingMs(isEligible = true))
        assertFalse(controller.publishIdleMoment(isEligible = true))
        assertNull(controller.state.value.activeReaction)

        assertEquals(
            RuneForegroundOutput.FOREGROUND_RETURN,
            controller.onForegroundInput(RuneForegroundInput.STARTED),
        )
        assertEquals(
            RuneBehaviorController.IDLE_MOMENT_DELAY_MS,
            controller.idleMomentDelayRemainingMs(isEligible = true),
        )
    }

    @Test
    fun interaction_resetsIdleEligibility() {
        val clock = FakeClock()
        val controller = controller(clock)
        startCold(controller)

        assertEquals(
            RuneBehaviorController.IDLE_MOMENT_DELAY_MS,
            controller.idleMomentDelayRemainingMs(isEligible = true),
        )
        clock.advanceBy(5_000L)
        controller.resetIdleMomentEligibility()
        assertEquals(
            RuneBehaviorController.IDLE_MOMENT_DELAY_MS,
            controller.idleMomentDelayRemainingMs(isEligible = true),
        )
        clock.advanceBy(RuneBehaviorController.IDLE_MOMENT_DELAY_MS - 1L)
        assertFalse(controller.publishIdleMoment(isEligible = true))
        clock.advanceBy(1L)
        assertTrue(controller.publishIdleMoment(isEligible = true))
    }

    @Test
    fun activeHigherPriorityReaction_preventsIdleMoment() {
        val clock = FakeClock()
        val controller = controller(clock)
        startCold(controller)
        controller.idleMomentDelayRemainingMs(isEligible = true)

        clock.advanceBy(5_000L)
        val levelUp = RuneBehaviorEvent(
            type = RuneBehaviorEventType.LevelUp,
            identity = "level-up:2",
        )
        assertTrue(controller.publishEvent(levelUp))
        val levelUpReaction = controller.state.value.activeReaction
        assertNotNull(levelUpReaction)
        assertFalse(
            RuneCharacterBehaviorRules.isIdleMomentEligible(
                isVisible = true,
                isResumed = true,
                hasCharacter = true,
                hasActiveReaction = true,
                hasPendingGreeting = false,
            ),
        )
        assertFalse(controller.publishIdleMoment(isEligible = false))
        assertEquals(levelUpReaction, controller.state.value.activeReaction)

        val engineState = RuneBehaviorState()
        val acceptedLevelUp = RuneBehaviorEngine.onEvent(engineState, levelUp, 1_000L).state
        val rejectedIdle = RuneBehaviorEngine.onEvent(
            state = acceptedLevelUp,
            event = RuneBehaviorEvent(RuneBehaviorEventType.SubtleIdleMoment, "idle-check"),
            nowMs = 1_100L,
        )
        assertFalse(rejectedIdle.accepted)
        assertEquals(
            RuneBehaviorRejectionReason.LOWER_OR_EQUAL_PRIORITY,
            rejectedIdle.rejectionReason,
        )
        assertEquals(acceptedLevelUp, rejectedIdle.state)

        clock.advanceBy(RuneBehaviorController.IDLE_MOMENT_DELAY_MS)
        assertEquals(
            RuneBehaviorController.IDLE_MOMENT_DELAY_MS,
            controller.idleMomentDelayRemainingMs(isEligible = true),
        )
        assertFalse(controller.publishIdleMoment(isEligible = true))
    }

    @Test
    fun idleMoment_doesNotDuplicateDuringOneEligibleInterval() {
        val clock = FakeClock()
        val controller = controller(clock)
        startCold(controller)
        controller.idleMomentDelayRemainingMs(isEligible = true)
        clock.advanceBy(RuneBehaviorController.IDLE_MOMENT_DELAY_MS)

        assertTrue(controller.publishIdleMoment(isEligible = true))
        val reaction = controller.state.value.activeReaction
        assertNotNull(reaction)

        assertEquals(
            RuneBehaviorController.IDLE_MOMENT_DELAY_MS,
            controller.idleMomentDelayRemainingMs(isEligible = true),
        )
        assertFalse(controller.publishIdleMoment(isEligible = true))
        clock.advanceBy(100L)
        assertFalse(controller.publishIdleMoment(isEligible = true))
        assertEquals(reaction, controller.state.value.activeReaction)

        clock.advanceBy(RuneBehaviorController.IDLE_MOMENT_DELAY_MS - 100L)
        assertTrue(controller.publishIdleMoment(isEligible = true))
        assertEquals(
            RuneBehaviorEventType.SubtleIdleMoment,
            controller.state.value.activeReaction?.type,
        )
    }

    @Test
    fun higherPriorityEventsStillReplaceActiveIdleMoment() {
        val clock = FakeClock()
        val controller = controller(clock)
        startCold(controller)
        controller.idleMomentDelayRemainingMs(isEligible = true)
        clock.advanceBy(RuneBehaviorController.IDLE_MOMENT_DELAY_MS)
        assertTrue(controller.publishIdleMoment(isEligible = true))

        clock.advanceBy(100L)
        assertTrue(
            controller.publishEvent(
                RuneBehaviorEvent(
                    type = RuneBehaviorEventType.LevelUp,
                    identity = "level-up:2",
                ),
            ),
        )
        val reaction = controller.state.value.activeReaction
        assertEquals(RuneBehaviorEventType.LevelUp, reaction?.type)
        assertEquals(RuneExpression.Surprised, reaction?.expression)
        assertEquals(5, reaction?.priority)
        assertEquals(13_100L, reaction?.startedAtMs)
        assertEquals(15_100L, reaction?.endsAtMs)
    }
}
