package com.rune.companion.behavior

import com.rune.companion.ui.character.RuneExpression
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RuneAwarenessBehaviorTest {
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

    private fun awarenessEvent(
        cueType: RuneAwarenessCueType,
        identity: String,
    ): RuneBehaviorEvent {
        val expression = RuneAwarenessExpressions.expressionFor(cueType)
        return RuneBehaviorEvent(
            type = RuneBehaviorEventType.AwarenessMoment,
            identity = identity,
            expression = expression,
        )
    }

    @Test
    fun awarenessMoment_isLowestPriorityWithoutChangingExistingPriorities() {
        assertEquals(-1, RuneBehaviorEventType.AwarenessMoment.priority)
        val otherPriorities = RuneBehaviorEventType.entries
            .filter { it != RuneBehaviorEventType.AwarenessMoment }
            .map { it.priority }
        assertTrue(otherPriorities.all { it > RuneBehaviorEventType.AwarenessMoment.priority })
        assertEquals(
            listOf(6, 5, 4, 3, 2, 2, 2, 2, 2, 1, 1, 1, 1, 1, 0),
            otherPriorities,
        )
    }

    @Test
    fun cueMappings_useExistingExpressions() {
        assertEquals(
            RuneExpression.Happy,
            RuneAwarenessExpressions.expressionFor(RuneAwarenessCueType.LONG_ABSENCE),
        )
        assertEquals(
            RuneExpression.Sleepy,
            RuneAwarenessExpressions.expressionFor(RuneAwarenessCueType.LATE_NIGHT),
        )
        assertEquals(
            RuneExpression.Curious,
            RuneAwarenessExpressions.expressionFor(RuneAwarenessCueType.PENDING_QUESTS),
        )
    }

    @Test
    fun eachMappedCue_publishesMatchingExpression() {
        for (cueType in RuneAwarenessCueType.entries) {
            val clock = FakeClock()
            val controller = controller(clock)
            startCold(controller)
            assertTrue(controller.publishEvent(awarenessEvent(cueType, "awareness-$cueType")))
            assertEquals(
                RuneAwarenessExpressions.expressionFor(cueType),
                controller.state.value.activeReaction?.expression,
            )
        }
    }

    @Test
    fun higherPriorityEvent_winsOverAwarenessMoment() {
        val clock = FakeClock()
        val controller = controller(clock)
        startCold(controller)

        assertTrue(controller.publishEvent(awarenessEvent(RuneAwarenessCueType.LATE_NIGHT, "a1")))
        assertEquals(
            RuneExpression.Sleepy,
            controller.state.value.activeReaction?.expression,
        )
        assertTrue(
            controller.publishEvent(
                RuneBehaviorEvent(
                    type = RuneBehaviorEventType.ForegroundGreeting,
                    identity = "greeting-1",
                ),
            ),
        )
        assertEquals(
            RuneBehaviorEventType.ForegroundGreeting,
            controller.state.value.activeReaction?.type,
        )
    }

    @Test
    fun awareness_doesNotInterruptActiveHigherPriorityReaction() {
        val clock = FakeClock()
        val controller = controller(clock)
        startCold(controller)
        assertTrue(
            controller.publishEvent(
                RuneBehaviorEvent(
                    type = RuneBehaviorEventType.LevelUp,
                    identity = "level-up:2",
                ),
            ),
        )
        val active = controller.state.value.activeReaction

        assertFalse(controller.publishEvent(awarenessEvent(RuneAwarenessCueType.LONG_ABSENCE, "a2")))
        assertEquals(active, controller.state.value.activeReaction)

        clock.advanceBy(2_000L)
        controller.refresh()
        assertNull(controller.state.value.activeReaction)
        assertTrue(controller.publishEvent(awarenessEvent(RuneAwarenessCueType.LONG_ABSENCE, "a2")))
        assertEquals(
            RuneExpression.Happy,
            controller.state.value.activeReaction?.expression,
        )
    }

    @Test
    fun duplicateAwarenessEvent_isRejected() {
        val clock = FakeClock()
        val controller = controller(clock)
        startCold(controller)
        val event = awarenessEvent(RuneAwarenessCueType.PENDING_QUESTS, "awareness-pending-2026-12-29")

        assertTrue(controller.publishEvent(event))
        assertFalse(controller.publishEvent(event))
    }

    @Test
    fun repeatedSameDayResume_cueIdentityIsDeduplicatedEvenAfterCooldown() {
        val clock = FakeClock()
        val controller = controller(clock)
        startCold(controller)
        val event = awarenessEvent(RuneAwarenessCueType.LONG_ABSENCE, "awareness-LONG_ABSENCE-2026-12-29")

        assertTrue(controller.publishEvent(event))
        clock.advanceBy(60_000L)
        assertFalse(controller.publishEvent(event))
    }

    @Test
    fun awarenessCooldown_preventsImmediateRepublishWithDifferentIdentity() {
        val clock = FakeClock()
        val controller = controller(clock)
        startCold(controller)
        assertTrue(controller.publishEvent(awarenessEvent(RuneAwarenessCueType.PENDING_QUESTS, "a1")))

        clock.advanceBy(1_000L)
        assertFalse(controller.publishEvent(awarenessEvent(RuneAwarenessCueType.LATE_NIGHT, "a2")))

        clock.advanceBy(7_000L)
        assertTrue(controller.publishEvent(awarenessEvent(RuneAwarenessCueType.LATE_NIGHT, "a2")))
    }

    @Test
    fun foregroundAndIdleRules_remainUnchangedWithAwarenessPublished() {
        val clock = FakeClock()
        val controller = controller(clock)
        startCold(controller)
        assertEquals(
            RuneForegroundOutput.BACKGROUNDED,
            controller.onForegroundInput(RuneForegroundInput.STOPPED),
        )
        assertNull(controller.idleMomentDelayRemainingMs(isEligible = true))

        assertEquals(
            RuneForegroundOutput.FOREGROUND_RETURN,
            controller.onForegroundInput(RuneForegroundInput.STARTED),
        )
        assertTrue(controller.consumePendingGreeting(isCharacterStageEligible = true))
        assertEquals(
            RuneBehaviorEventType.ForegroundGreeting,
            controller.state.value.activeReaction?.type,
        )
        assertFalse(controller.publishEvent(awarenessEvent(RuneAwarenessCueType.LATE_NIGHT, "a1")))

        clock.advanceBy(RuneBehaviorController.IDLE_MOMENT_DELAY_MS)
        assertFalse(controller.publishIdleMoment(isEligible = true))
        clock.advanceBy(RuneBehaviorController.IDLE_MOMENT_DELAY_MS)
        assertTrue(controller.publishIdleMoment(isEligible = true))
        assertEquals(
            RuneBehaviorEventType.SubtleIdleMoment,
            controller.state.value.activeReaction?.type,
        )
    }
}
