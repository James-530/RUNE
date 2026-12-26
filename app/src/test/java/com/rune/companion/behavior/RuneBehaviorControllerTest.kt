package com.rune.companion.behavior

import com.rune.companion.ui.character.RuneExpression
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RuneBehaviorControllerTest {
    private class FakeClock(var nowMs: Long = 0L) {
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

    @Test
    fun initialColdStart_producesNoGreeting() {
        val clock = FakeClock(nowMs = 1_000L)
        val controller = controller(clock)

        startCold(controller)

        assertNull(controller.state.value.pendingGreeting)
        assertNull(controller.state.value.activeReaction)
        assertFalse(controller.consumePendingGreeting(isCharacterStageEligible = true))
        assertNull(controller.state.value.activeReaction)
    }

    @Test
    fun genuineForegroundReturn_producesOnePendingGreeting() {
        val clock = FakeClock(nowMs = 1_000L)
        val controller = controller(clock)
        startCold(controller)

        returnToForeground(controller)

        val pending = controller.state.value.pendingGreeting
        assertNotNull(pending)
        assertEquals(1_000L, pending?.createdAtMs)
        assertNull(controller.state.value.activeReaction)

        assertTrue(controller.consumePendingGreeting(isCharacterStageEligible = true))
        assertNull(controller.state.value.pendingGreeting)
        val reaction = controller.state.value.activeReaction
        assertNotNull(reaction)
        assertEquals(RuneBehaviorEventType.ForegroundGreeting, reaction?.type)
        assertEquals(RuneExpression.Curious, reaction?.expression)
        assertEquals(6, reaction?.priority)
        assertEquals(1_000L, reaction?.startedAtMs)
        assertEquals(2_800L, reaction?.endsAtMs)
    }

    @Test
    fun eachGenuineReturn_receivesUniqueGreetingIdentity() {
        val clock = FakeClock(nowMs = 1_000L)
        val controller = controller(clock)
        startCold(controller)

        returnToForeground(controller)
        val firstIdentity = controller.state.value.pendingGreeting?.identity
        assertNotNull(firstIdentity)
        assertTrue(controller.consumePendingGreeting(isCharacterStageEligible = true))

        clock.advanceBy(2_000L)
        assertNull(controller.refresh().activeReaction)

        returnToForeground(controller)
        val secondIdentity = controller.state.value.pendingGreeting?.identity
        assertNotNull(secondIdentity)
        assertNotEquals(firstIdentity, secondIdentity)
        assertTrue(controller.consumePendingGreeting(isCharacterStageEligible = true))
        assertEquals(
            RuneBehaviorEventType.ForegroundGreeting,
            controller.state.value.activeReaction?.type,
        )
        assertEquals(3_000L, controller.state.value.activeReaction?.startedAtMs)
    }

    @Test
    fun duplicateForegroundNotifications_doNotDuplicateGreeting() {
        val clock = FakeClock(nowMs = 1_000L)
        val controller = controller(clock)
        startCold(controller)

        assertEquals(
            RuneForegroundOutput.IGNORED,
            controller.onForegroundInput(RuneForegroundInput.STARTED),
        )
        assertEquals(
            RuneForegroundOutput.BACKGROUNDED,
            controller.onForegroundInput(RuneForegroundInput.STOPPED),
        )
        assertEquals(
            RuneForegroundOutput.IGNORED,
            controller.onForegroundInput(RuneForegroundInput.STOPPED),
        )
        assertEquals(
            RuneForegroundOutput.FOREGROUND_RETURN,
            controller.onForegroundInput(RuneForegroundInput.STARTED),
        )
        val pending = controller.state.value.pendingGreeting
        assertNotNull(pending)

        assertEquals(
            RuneForegroundOutput.IGNORED,
            controller.onForegroundInput(RuneForegroundInput.STARTED),
        )
        assertEquals(pending, controller.state.value.pendingGreeting)

        assertTrue(controller.consumePendingGreeting(isCharacterStageEligible = true))
        val reaction = controller.state.value.activeReaction
        assertFalse(controller.consumePendingGreeting(isCharacterStageEligible = true))
        assertNull(controller.state.value.pendingGreeting)
        assertEquals(reaction, controller.state.value.activeReaction)
    }

    @Test
    fun reactionExpiresAtExactEndBoundary() {
        val clock = FakeClock(nowMs = 1_000L)
        val controller = controller(clock)
        startCold(controller)
        returnToForeground(controller)
        assertTrue(controller.consumePendingGreeting(isCharacterStageEligible = true))

        clock.nowMs = 2_799L
        assertNotNull(controller.refresh().activeReaction)
        assertEquals(1L, controller.reactionRemainingMs())

        clock.nowMs = 2_800L
        assertNull(controller.refresh().activeReaction)
        assertEquals(0L, controller.reactionRemainingMs())
        assertNull(controller.state.value.pendingGreeting)
    }

    @Test
    fun publishEvent_updatesReactionStateAndRejectsDuplicateIdentity() {
        val clock = FakeClock(nowMs = 1_000L)
        val controller = controller(clock)
        val event = RuneBehaviorEvent(
            type = RuneBehaviorEventType.ForegroundGreeting,
            identity = "manual-greeting",
        )

        assertTrue(controller.publishEvent(event))
        assertEquals(1_800L, controller.reactionRemainingMs())
        val reaction = controller.state.value.activeReaction
        assertEquals(RuneExpression.Curious, reaction?.expression)

        assertFalse(controller.publishEvent(event))
        assertEquals(reaction, controller.state.value.activeReaction)

        clock.advanceBy(1_800L)
        assertNull(controller.refresh().activeReaction)
    }

    @Test
    fun pendingGreeting_remainsPendingUntilConsumed() {
        val clock = FakeClock(nowMs = 1_000L)
        val controller = controller(clock)
        startCold(controller)
        returnToForeground(controller)
        val pending = controller.state.value.pendingGreeting
        assertNotNull(pending)

        clock.advanceBy(60_000L)
        assertEquals(pending, controller.refresh().pendingGreeting)
        assertNull(controller.state.value.activeReaction)

        assertFalse(controller.consumePendingGreeting(isCharacterStageEligible = false))
        assertEquals(pending, controller.state.value.pendingGreeting)

        assertTrue(controller.consumePendingGreeting(isCharacterStageEligible = true))
        assertNull(controller.state.value.pendingGreeting)
        assertEquals(61_000L, controller.state.value.activeReaction?.startedAtMs)
        assertEquals(62_800L, controller.state.value.activeReaction?.endsAtMs)
    }

    @Test
    fun consumingGreetingTwice_isPrevented() {
        val clock = FakeClock(nowMs = 1_000L)
        val controller = controller(clock)
        startCold(controller)
        returnToForeground(controller)

        assertTrue(controller.consumePendingGreeting(isCharacterStageEligible = true))
        val firstSnapshot = controller.state.value
        clock.advanceBy(500L)

        assertFalse(controller.consumePendingGreeting(isCharacterStageEligible = true))
        assertEquals(firstSnapshot, controller.state.value)
        assertEquals(1_000L, controller.state.value.activeReaction?.startedAtMs)
        assertEquals(2_800L, controller.state.value.activeReaction?.endsAtMs)
    }

    @Test
    fun unavailableCharacterStage_doesNotConsumePendingGreeting() {
        val clock = FakeClock(nowMs = 1_000L)
        val controller = controller(clock)
        startCold(controller)
        returnToForeground(controller)
        val pending = controller.state.value.pendingGreeting
        assertNotNull(pending)

        assertFalse(controller.consumePendingGreeting(isCharacterStageEligible = false))
        assertEquals(pending, controller.state.value.pendingGreeting)
        assertNull(controller.state.value.activeReaction)

        assertTrue(controller.consumePendingGreeting(isCharacterStageEligible = true))
        assertNull(controller.state.value.pendingGreeting)
        assertNotNull(controller.state.value.activeReaction)
    }

    @Test
    fun pendingGreeting_survivesNavigationUntilEligibleStageAppears() {
        val clock = FakeClock(nowMs = 1_000L)
        val controller = controller(clock)
        startCold(controller)
        returnToForeground(controller)
        val pending = controller.state.value.pendingGreeting
        assertNotNull(pending)

        clock.advanceBy(5_000L)
        assertFalse(controller.consumePendingGreeting(isCharacterStageEligible = false))
        assertEquals(pending, controller.refresh().pendingGreeting)

        assertTrue(controller.consumePendingGreeting(isCharacterStageEligible = true))
        assertNull(controller.state.value.pendingGreeting)
        assertEquals(6_000L, controller.state.value.activeReaction?.startedAtMs)
    }

    @Test
    fun sharedController_allowsOnlyOneCharacterStageToConsumeGreeting() {
        val clock = FakeClock(nowMs = 1_000L)
        val controller = controller(clock)
        startCold(controller)
        returnToForeground(controller)

        val homeAccepted = controller.consumePendingGreeting(isCharacterStageEligible = true)
        val customizationAccepted = controller.consumePendingGreeting(isCharacterStageEligible = true)

        assertTrue(homeAccepted)
        assertFalse(customizationAccepted)
        assertNull(controller.state.value.pendingGreeting)
        assertEquals(
            RuneBehaviorEventType.ForegroundGreeting,
            controller.state.value.activeReaction?.type,
        )
    }

    @Test
    fun freshControllerAfterProcessRecreation_startsFromColdState() {
        val oldClock = FakeClock(nowMs = 5_000L)
        val oldController = controller(oldClock)
        startCold(oldController)
        returnToForeground(oldController)
        assertTrue(oldController.consumePendingGreeting(isCharacterStageEligible = true))
        assertNotNull(oldController.state.value.activeReaction)

        val recreated = controller(FakeClock(nowMs = 0L))
        startCold(recreated)

        assertNull(recreated.state.value.pendingGreeting)
        assertNull(recreated.state.value.activeReaction)
        assertFalse(recreated.consumePendingGreeting(isCharacterStageEligible = true))
    }

    @Test
    fun configurationChangeStopThenStart_doesNotGreet() {
        val clock = FakeClock(nowMs = 1_000L)
        val controller = controller(clock)
        startCold(controller)

        assertEquals(
            RuneForegroundOutput.CONFIGURATION_CHANGE_STOPPED,
            controller.onForegroundInput(RuneForegroundInput.CONFIGURATION_CHANGE_STOPPED),
        )
        assertEquals(
            RuneForegroundOutput.IGNORED,
            controller.onForegroundInput(RuneForegroundInput.STARTED),
        )

        assertNull(controller.state.value.pendingGreeting)
        assertNull(controller.state.value.activeReaction)
        assertFalse(controller.consumePendingGreeting(isCharacterStageEligible = true))
    }

    @Test
    fun activityRecreation_doesNotDuplicateOrReplayGreeting() {
        val clock = FakeClock(nowMs = 1_000L)
        val controller = controller(clock)
        startCold(controller)
        returnToForeground(controller)
        assertTrue(controller.consumePendingGreeting(isCharacterStageEligible = true))
        val reaction = controller.state.value.activeReaction

        assertEquals(
            RuneForegroundOutput.CONFIGURATION_CHANGE_STOPPED,
            controller.onForegroundInput(RuneForegroundInput.CONFIGURATION_CHANGE_STOPPED),
        )
        assertEquals(
            RuneForegroundOutput.IGNORED,
            controller.onForegroundInput(RuneForegroundInput.STARTED),
        )

        assertNull(controller.state.value.pendingGreeting)
        assertFalse(controller.consumePendingGreeting(isCharacterStageEligible = true))
        assertEquals(reaction, controller.state.value.activeReaction)
    }

    @Test
    fun genuineForegroundReturn_afterConfigurationRecreationStillGreets() {
        val clock = FakeClock(nowMs = 1_000L)
        val controller = controller(clock)
        startCold(controller)
        assertEquals(
            RuneForegroundOutput.CONFIGURATION_CHANGE_STOPPED,
            controller.onForegroundInput(RuneForegroundInput.CONFIGURATION_CHANGE_STOPPED),
        )
        assertEquals(
            RuneForegroundOutput.IGNORED,
            controller.onForegroundInput(RuneForegroundInput.STARTED),
        )

        returnToForeground(controller)

        val pending = controller.state.value.pendingGreeting
        assertNotNull(pending)
        assertTrue(controller.consumePendingGreeting(isCharacterStageEligible = true))
        assertEquals(
            RuneBehaviorEventType.ForegroundGreeting,
            controller.state.value.activeReaction?.type,
        )
    }

    @Test
    fun duplicateStartAndStopNotifications_areHarmless() {
        val clock = FakeClock(nowMs = 1_000L)
        val controller = controller(clock)

        assertEquals(
            RuneForegroundOutput.COLD_START,
            controller.onForegroundInput(RuneForegroundInput.STARTED),
        )
        assertEquals(
            RuneForegroundOutput.IGNORED,
            controller.onForegroundInput(RuneForegroundInput.STARTED),
        )
        assertEquals(
            RuneForegroundOutput.BACKGROUNDED,
            controller.onForegroundInput(RuneForegroundInput.STOPPED),
        )
        assertEquals(
            RuneForegroundOutput.IGNORED,
            controller.onForegroundInput(RuneForegroundInput.STOPPED),
        )
        assertEquals(
            RuneForegroundOutput.FOREGROUND_RETURN,
            controller.onForegroundInput(RuneForegroundInput.STARTED),
        )
        val pending = controller.state.value.pendingGreeting
        assertNotNull(pending)

        assertEquals(
            RuneForegroundOutput.IGNORED,
            controller.onForegroundInput(RuneForegroundInput.STARTED),
        )
        assertEquals(pending, controller.state.value.pendingGreeting)
        assertTrue(controller.consumePendingGreeting(isCharacterStageEligible = true))
    }
}
