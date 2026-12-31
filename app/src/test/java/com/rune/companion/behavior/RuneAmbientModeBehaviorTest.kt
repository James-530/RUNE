package com.rune.companion.behavior

import com.rune.companion.ambient.AmbientAction
import com.rune.companion.ambient.AmbientEngine
import com.rune.companion.ambient.AmbientSettings
import com.rune.companion.ui.character.RuneCharacterBehaviorRules
import com.rune.companion.ui.character.RuneExpression
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RuneAmbientModeBehaviorTest {
    private class FakeClock(var nowMs: Long = 1_000L) {
        fun advanceBy(deltaMs: Long) {
            nowMs += deltaMs
        }
    }

    private fun controller(
        clock: FakeClock,
        settings: () -> AmbientSettings,
    ): RuneBehaviorController = RuneBehaviorController(
        nowMs = { clock.nowMs },
        ambientSettings = settings,
    )

    private fun startCold(controller: RuneBehaviorController) {
        assertEquals(
            RuneForegroundOutput.COLD_START,
            controller.onForegroundInput(RuneForegroundInput.STARTED),
        )
    }

    @Test
    fun disabledAmbient_neverSchedulesOrPublishesAMoment() {
        val clock = FakeClock()
        var settings = AmbientSettings(enabled = false, reducedActivity = false)
        val controller = controller(clock) { settings }
        startCold(controller)

        assertNull(controller.idleMomentDelayRemainingMs(isEligible = true))
        clock.advanceBy(100_000L)
        assertFalse(controller.publishIdleMoment(isEligible = true))
        assertNull(controller.state.value.activeReaction)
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

        settings = AmbientSettings(enabled = true, reducedActivity = false)
        assertEquals(
            AmbientEngine.DEFAULT_IDLE_DELAY_MS,
            controller.idleMomentDelayRemainingMs(isEligible = true),
        )
    }

    @Test
    fun normalAmbient_usesDefaultDelayAndRotatesActionsAndDialogue() {
        val clock = FakeClock()
        val controller = controller(clock) { AmbientSettings() }
        startCold(controller)

        for (index in 0 until 24) {
            assertEquals(
                AmbientEngine.DEFAULT_IDLE_DELAY_MS,
                controller.idleMomentDelayRemainingMs(isEligible = true),
            )
            clock.advanceBy(AmbientEngine.DEFAULT_IDLE_DELAY_MS)
            assertTrue(controller.publishIdleMoment(isEligible = true))
            val reaction = controller.state.value.activeReaction
            assertNotNull(reaction)
            assertEquals(RuneBehaviorEventType.SubtleIdleMoment, reaction?.type)
            assertEquals(0, reaction?.priority)
            assertEquals(
                AmbientEngine.nextMoment(index.toLong(), AmbientSettings())?.expression,
                reaction?.expression,
            )
            when (index) {
                5 -> assertEquals(RuneDialogue.AmbientQuietPresence, reaction?.dialogue)
                11 -> assertEquals(RuneDialogue.AmbientGentleCheckIn, reaction?.dialogue)
                17 -> assertEquals(RuneDialogue.AmbientQuietCompanion, reaction?.dialogue)
                23 -> assertEquals(RuneDialogue.AmbientTakeYourTime, reaction?.dialogue)
                else -> assertNull(reaction?.dialogue)
            }
            assertEquals(
                AmbientEngine.nextMoment(index.toLong(), AmbientSettings())?.expression ==
                    RuneExpression.Thinking,
                reaction?.expression == RuneExpression.Thinking,
            )
        }
    }

    @Test
    fun reducedAmbient_usesLongerDelayAndReducedActionSet() {
        val clock = FakeClock()
        val settings = AmbientSettings(enabled = true, reducedActivity = true)
        val controller = controller(clock) { settings }
        startCold(controller)

        assertEquals(
            AmbientEngine.REDUCED_IDLE_DELAY_MS,
            controller.idleMomentDelayRemainingMs(isEligible = true),
        )
        clock.advanceBy(AmbientEngine.DEFAULT_IDLE_DELAY_MS)
        assertEquals(
            AmbientEngine.REDUCED_IDLE_DELAY_MS - AmbientEngine.DEFAULT_IDLE_DELAY_MS,
            controller.idleMomentDelayRemainingMs(isEligible = true),
        )
        assertFalse(controller.publishIdleMoment(isEligible = true))
        clock.advanceBy(AmbientEngine.REDUCED_IDLE_DELAY_MS - AmbientEngine.DEFAULT_IDLE_DELAY_MS)
        assertTrue(controller.publishIdleMoment(isEligible = true))
        assertEquals(
            AmbientAction.HEAD_SWAY.expression,
            controller.state.value.activeReaction?.expression,
        )

        assertEquals(
            AmbientEngine.REDUCED_IDLE_DELAY_MS,
            controller.idleMomentDelayRemainingMs(isEligible = true),
        )
        clock.advanceBy(AmbientEngine.REDUCED_IDLE_DELAY_MS)
        assertTrue(controller.publishIdleMoment(isEligible = true))
        assertEquals(
            AmbientAction.HEAD_SWAY.expression,
            controller.state.value.activeReaction?.expression,
        )
    }

    @Test
    fun ambientMoment_isSuppressedByActiveHigherPriorityReactionWithoutAdvancingRotation() {
        val clock = FakeClock()
        val controller = controller(clock) { AmbientSettings() }
        startCold(controller)
        assertEquals(
            AmbientEngine.DEFAULT_IDLE_DELAY_MS,
            controller.idleMomentDelayRemainingMs(isEligible = true),
        )
        clock.advanceBy(5_000L)
        assertTrue(
            controller.publishEvent(
                RuneBehaviorEvent(RuneBehaviorEventType.LevelUp, "level-ambient-check"),
            ),
        )
        val levelUp = controller.state.value.activeReaction
        assertNotNull(levelUp)
        assertFalse(controller.publishIdleMoment(isEligible = false))
        assertEquals(levelUp, controller.state.value.activeReaction)
        assertFalse(
            RuneCharacterBehaviorRules.isIdleMomentEligible(
                isVisible = true,
                isResumed = true,
                hasCharacter = true,
                hasActiveReaction = true,
                hasPendingGreeting = false,
            ),
        )

        clock.advanceBy(AmbientEngine.DEFAULT_IDLE_DELAY_MS)
        assertEquals(
            AmbientEngine.DEFAULT_IDLE_DELAY_MS,
            controller.idleMomentDelayRemainingMs(isEligible = true),
        )
        clock.advanceBy(AmbientEngine.DEFAULT_IDLE_DELAY_MS)
        assertTrue(controller.publishIdleMoment(isEligible = true))
        assertEquals(
            AmbientAction.HEAD_SWAY.expression,
            controller.state.value.activeReaction?.expression,
        )
    }

    @Test
    fun ambientMoment_doesNotRepeatWithinOneEligibleInterval() {
        val clock = FakeClock()
        val controller = controller(clock) { AmbientSettings() }
        startCold(controller)
        controller.idleMomentDelayRemainingMs(isEligible = true)
        clock.advanceBy(AmbientEngine.DEFAULT_IDLE_DELAY_MS)
        assertTrue(controller.publishIdleMoment(isEligible = true))
        val first = controller.state.value.activeReaction
        assertNotNull(first)

        assertFalse(controller.publishIdleMoment(isEligible = true))
        clock.advanceBy(100L)
        assertFalse(controller.publishIdleMoment(isEligible = true))
        assertEquals(first, controller.state.value.activeReaction)
    }

    @Test
    fun ambientPausesWhileBackgroundedAndRestartsDelayOnReturn() {
        val clock = FakeClock()
        val controller = controller(clock) { AmbientSettings() }
        startCold(controller)
        assertEquals(
            AmbientEngine.DEFAULT_IDLE_DELAY_MS,
            controller.idleMomentDelayRemainingMs(isEligible = true),
        )
        clock.advanceBy(5_000L)
        assertEquals(
            RuneForegroundOutput.BACKGROUNDED,
            controller.onForegroundInput(RuneForegroundInput.STOPPED),
        )
        assertNull(controller.idleMomentDelayRemainingMs(isEligible = true))
        clock.advanceBy(AmbientEngine.DEFAULT_IDLE_DELAY_MS)
        assertFalse(controller.publishIdleMoment(isEligible = true))
        assertNull(controller.state.value.activeReaction)

        assertEquals(
            RuneForegroundOutput.FOREGROUND_RETURN,
            controller.onForegroundInput(RuneForegroundInput.STARTED),
        )
        assertEquals(
            AmbientEngine.DEFAULT_IDLE_DELAY_MS,
            controller.idleMomentDelayRemainingMs(isEligible = true),
        )
        clock.advanceBy(AmbientEngine.DEFAULT_IDLE_DELAY_MS)
        assertTrue(controller.publishIdleMoment(isEligible = true))
    }
}
