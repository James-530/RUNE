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

class RunePersonalityExpansionTest {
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

    @Test
    fun homeOpen_triggersCuriousReactionAndIsSuppressedByCooldown() {
        val clock = FakeClock()
        val controller = controller(clock)
        startCold(controller)

        assertTrue(controller.onHomeOpened())
        val reaction = controller.state.value.activeReaction
        assertEquals(RuneBehaviorEventType.HomeOpened, reaction?.type)
        assertEquals(RuneExpression.Curious, reaction?.expression)
        assertEquals(1, reaction?.priority)
        assertEquals(RuneDialogue.HomeFeelsQuiet, reaction?.dialogue)
        assertEquals(1_000L, reaction?.startedAtMs)
        assertEquals(2_500L, reaction?.endsAtMs)

        clock.advanceBy(500L)
        val firstSnapshot = controller.state.value
        assertFalse(controller.onHomeOpened())
        assertEquals(firstSnapshot, controller.state.value)

        clock.advanceBy(4_500L)
        assertTrue(controller.onHomeOpened())
        assertEquals(
            RuneDialogue.SettleIn,
            controller.state.value.activeReaction?.dialogue,
        )
    }

    @Test
    fun collectionAndProgressionVisits_triggerContextualReactionsAndDialogueRotation() {
        val clock = FakeClock()
        val controller = controller(clock)
        startCold(controller)

        assertTrue(controller.onCollectionOpened())
        assertEquals(
            RuneExpression.Curious,
            controller.state.value.activeReaction?.expression,
        )
        assertEquals(
            RuneDialogue.LetsSeeDiscovered,
            controller.state.value.activeDialogue,
        )

        clock.advanceBy(5_000L)
        assertTrue(controller.onCollectionOpened())
        assertEquals(RuneDialogue.EchoesWaiting, controller.state.value.activeDialogue)

        clock.advanceBy(1_500L)
        assertTrue(controller.onProgressionVisited())
        val progression = controller.state.value.activeReaction
        assertEquals(RuneBehaviorEventType.ProgressionVisited, progression?.type)
        assertEquals(RuneExpression.Thinking, progression?.expression)
        assertEquals(RuneMood.Thoughtful, progression?.type?.mood)
        assertEquals(RuneDialogue.CheckingProgress, progression?.dialogue)
    }

    @Test
    fun tapReaction_rotatesPersonalityLinesAndSuppressesRapidRepeats() {
        val clock = FakeClock()
        val controller = controller(clock)
        startCold(controller)

        assertTrue(controller.onRuneTapped())
        assertEquals(RuneExpression.Happy, controller.state.value.activeReaction?.expression)
        assertEquals(RuneMood.Affectionate, controller.state.value.activeReaction?.type?.mood)
        assertEquals(RuneDialogue.TapRightHere, controller.state.value.activeDialogue)
        assertEquals(1_000L, controller.state.value.activeReaction?.startedAtMs)
        assertEquals(2_400L, controller.state.value.activeReaction?.endsAtMs)

        clock.advanceBy(1_000L)
        assertFalse(controller.onRuneTapped())

        clock.advanceBy(2_000L)
        assertTrue(controller.onRuneTapped())
        assertEquals(RuneDialogue.TapThatsMe, controller.state.value.activeDialogue)
        assertEquals(4_000L, controller.state.value.activeReaction?.startedAtMs)

        clock.advanceBy(3_000L)
        assertTrue(controller.onRuneTapped())
        assertEquals(RuneDialogue.TapGladYouStopped, controller.state.value.activeDialogue)

        clock.advanceBy(3_000L)
        assertTrue(controller.onRuneTapped())
        assertEquals(RuneDialogue.TapFocusCalm, controller.state.value.activeDialogue)

        clock.advanceBy(3_000L)
        assertTrue(controller.onRuneTapped())
        assertEquals(RuneDialogue.TapRightHere, controller.state.value.activeDialogue)
    }

    @Test
    fun dialogueCatalog_hasRequiredPromptLinesAndDeterministicRotation() {
        assertEquals(
            RuneDialogue.AnotherStepForward,
            RuneDialogueCatalog.select(RuneBehaviorEventType.QuestClaimed, 0),
        )
        assertEquals(
            RuneDialogue.LookHowFarWeveCome,
            RuneDialogueCatalog.select(RuneBehaviorEventType.LevelUp, 0),
        )
        assertEquals(
            RuneDialogue.LetsSeeDiscovered,
            RuneDialogueCatalog.select(RuneBehaviorEventType.CollectionOpened, 0),
        )
        assertEquals(
            RuneDialogue.ThereYouAre,
            RuneDialogueCatalog.select(RuneBehaviorEventType.ForegroundGreeting, 0),
        )
        assertNull(RuneDialogueCatalog.select(RuneBehaviorEventType.AwarenessMoment, 0))
        assertNull(RuneDialogueCatalog.select(RuneBehaviorEventType.SubtleIdleMoment, 0))

        val greetingLines = RuneDialogueCatalog.linesFor(RuneBehaviorEventType.ForegroundGreeting)
        assertEquals(greetingLines.size, greetingLines.toSet().size)
        for (index in 0 until greetingLines.size * 2) {
            assertEquals(
                greetingLines[index % greetingLines.size],
                RuneDialogueCatalog.select(RuneBehaviorEventType.ForegroundGreeting, index),
            )
        }
        assertEquals(
            greetingLines.last(),
            RuneDialogueCatalog.select(RuneBehaviorEventType.ForegroundGreeting, -1),
        )
    }

    @Test
    fun dialogueRotation_isPerTypeAndIgnoresRejectedEvents() {
        val clock = FakeClock()
        val controller = controller(clock)
        startCold(controller)

        assertTrue(
            controller.publishEvent(
                RuneBehaviorEvent(RuneBehaviorEventType.QuestClaimed, "quest-1"),
            ),
        )
        assertEquals(RuneDialogue.AnotherStepForward, controller.state.value.activeDialogue)

        clock.advanceBy(2_000L)
        assertTrue(
            controller.publishEvent(
                RuneBehaviorEvent(RuneBehaviorEventType.QuestClaimed, "quest-2"),
            ),
        )
        assertEquals(RuneDialogue.RewardSecured, controller.state.value.activeDialogue)

        clock.advanceBy(2_000L)
        assertTrue(
            controller.publishEvent(
                RuneBehaviorEvent(RuneBehaviorEventType.QuestClaimed, "quest-3"),
            ),
        )
        assertEquals(RuneDialogue.AnotherStepForward, controller.state.value.activeDialogue)

        clock.advanceBy(2_000L)
        assertTrue(
            controller.publishEvent(
                RuneBehaviorEvent(RuneBehaviorEventType.LevelUp, "level-1"),
            ),
        )
        assertEquals(RuneDialogue.LookHowFarWeveCome, controller.state.value.activeDialogue)

        clock.advanceBy(100L)
        assertFalse(
            controller.publishEvent(
                RuneBehaviorEvent(RuneBehaviorEventType.CollectionOpened, "collection-1"),
            ),
        )
        clock.advanceBy(2_000L)
        assertTrue(
            controller.publishEvent(
                RuneBehaviorEvent(RuneBehaviorEventType.CollectionOpened, "collection-1"),
            ),
        )
        assertEquals(
            RuneDialogue.LetsSeeDiscovered,
            controller.state.value.activeDialogue,
        )
    }

    @Test
    fun higherPriorityReactionReplacesExpressionAndDialogueAtomically() {
        val clock = FakeClock()
        val controller = controller(clock)
        startCold(controller)

        assertTrue(controller.onHomeOpened())
        assertEquals(RuneExpression.Curious, controller.state.value.activeReaction?.expression)
        assertEquals(RuneDialogue.HomeFeelsQuiet, controller.state.value.activeDialogue)

        assertTrue(
            controller.publishEvent(
                RuneBehaviorEvent(RuneBehaviorEventType.LevelUp, "level-2"),
            ),
        )
        val levelUp = controller.state.value.activeReaction
        assertEquals(RuneBehaviorEventType.LevelUp, levelUp?.type)
        assertEquals(RuneExpression.Surprised, levelUp?.expression)
        assertEquals(RuneDialogue.LookHowFarWeveCome, levelUp?.dialogue)

        assertFalse(
            controller.publishEvent(
                RuneBehaviorEvent(RuneBehaviorEventType.QuestClaimed, "quest-1"),
            ),
        )
        assertFalse(
            controller.publishEvent(
                RuneBehaviorEvent(RuneBehaviorEventType.AwarenessMoment, "awareness-1"),
            ),
        )

        assertTrue(
            controller.publishEvent(
                RuneBehaviorEvent(RuneBehaviorEventType.ForegroundGreeting, "greeting-1"),
            ),
        )
        val greeting = controller.state.value.activeReaction
        assertEquals(RuneBehaviorEventType.ForegroundGreeting, greeting?.type)
        assertEquals(RuneExpression.Curious, greeting?.expression)
        assertEquals(RuneDialogue.ThereYouAre, greeting?.dialogue)
    }

    @Test
    fun behaviorExpressionOutranksTapExpressionByPriorityWithoutOverlap() {
        val clock = FakeClock()
        val controller = controller(clock)
        startCold(controller)
        assertTrue(
            controller.publishEvent(
                RuneBehaviorEvent(RuneBehaviorEventType.LevelUp, "level-1"),
            ),
        )
        val behavior = controller.state.value.activeReaction
        assertNotNull(behavior)

        val tap = RuneInteractionEngine.onTap(RuneInteractionState(), nowMs = 1_000L)
        assertTrue(tap.accepted)
        assertEquals(
            RuneExpression.Surprised,
            RuneCharacterBehaviorRules.displayedExpression(
                baseExpression = RuneExpression.Neutral,
                behaviorExpression = behavior?.expression,
                interactionState = tap.state,
                nowMs = 1_000L,
                behaviorPriority = behavior?.priority,
            ),
        )
        assertEquals(
            RuneExpression.Curious,
            RuneCharacterBehaviorRules.displayedExpression(
                baseExpression = RuneExpression.Neutral,
                behaviorExpression = RuneExpression.Curious,
                interactionState = tap.state,
                nowMs = 1_000L,
                behaviorPriority = RuneBehaviorEventType.TapRune.priority,
            ),
        )
        assertEquals(
            RuneExpression.Happy,
            RuneCharacterBehaviorRules.displayedExpression(
                baseExpression = RuneExpression.Neutral,
                behaviorExpression = RuneExpression.Thinking,
                interactionState = tap.state,
                nowMs = 1_000L,
                behaviorPriority = RuneBehaviorEventType.SubtleIdleMoment.priority,
            ),
        )
    }

    @Test
    fun newEventTimings_defineBoundedDurationsAndCooldowns() {
        val config = RuneBehaviorConfig.Default
        assertEquals(
            RuneBehaviorTiming(durationMs = 1_600L, cooldownMs = 2_500L),
            config.timingFor(RuneBehaviorEventType.DailyActivityCompleted),
        )
        assertEquals(
            RuneBehaviorTiming(durationMs = 1_500L, cooldownMs = 5_000L),
            config.timingFor(RuneBehaviorEventType.HomeOpened),
        )
        assertEquals(
            RuneBehaviorTiming(durationMs = 1_500L, cooldownMs = 5_000L),
            config.timingFor(RuneBehaviorEventType.CollectionOpened),
        )
        assertEquals(
            RuneBehaviorTiming(durationMs = 1_500L, cooldownMs = 5_000L),
            config.timingFor(RuneBehaviorEventType.ProgressionVisited),
        )
        assertEquals(
            RuneBehaviorTiming(durationMs = 1_400L, cooldownMs = 3_000L),
            config.timingFor(RuneBehaviorEventType.TapRune),
        )
    }

    @Test
    fun dailyActivityCooldown_enforcesExactExpiryBoundary() {
        val first = RuneBehaviorEngine.onEvent(
            state = RuneBehaviorState(),
            event = RuneBehaviorEvent(
                type = RuneBehaviorEventType.DailyActivityCompleted,
                identity = "daily-1",
            ),
            nowMs = 1_000L,
            config = RuneBehaviorConfig.Default,
        )
        assertTrue(first.accepted)
        assertEquals(
            2_500L,
            RuneBehaviorEngine.cooldownRemainingMs(
                first.state,
                RuneBehaviorEventType.DailyActivityCompleted,
                1_000L,
            ),
        )

        val tooEarly = RuneBehaviorEngine.onEvent(
            state = first.state,
            event = RuneBehaviorEvent(
                type = RuneBehaviorEventType.DailyActivityCompleted,
                identity = "daily-2",
            ),
            nowMs = 3_499L,
            config = RuneBehaviorConfig.Default,
        )
        assertFalse(tooEarly.accepted)
        assertEquals(RuneBehaviorRejectionReason.COOLDOWN_ACTIVE, tooEarly.rejectionReason)
        assertEquals(first.state, tooEarly.state)

        val allowed = RuneBehaviorEngine.onEvent(
            state = first.state,
            event = RuneBehaviorEvent(
                type = RuneBehaviorEventType.DailyActivityCompleted,
                identity = "daily-2",
            ),
            nowMs = 3_500L,
            config = RuneBehaviorConfig.Default,
        )
        assertTrue(allowed.accepted)
        assertEquals(
            RuneDialogue.SmallStepsAddUp,
            allowed.state.reaction?.dialogue,
        )
    }

    @Test
    fun foregroundReturn_greetsWithRotatingDialogueAndColdStartStaysSilent() {
        val clock = FakeClock()
        val controller = controller(clock)
        startCold(controller)
        assertNull(controller.state.value.pendingGreeting)
        assertNull(controller.state.value.activeReaction)
        assertNull(controller.state.value.activeDialogue)

        returnToForeground(controller)
        val pending = controller.state.value.pendingGreeting
        assertNotNull(pending)
        assertNull(controller.state.value.activeDialogue)

        assertTrue(controller.consumePendingGreeting(isCharacterStageEligible = true))
        val firstGreeting = controller.state.value.activeReaction
        assertEquals(RuneBehaviorEventType.ForegroundGreeting, firstGreeting?.type)
        assertEquals(RuneDialogue.ThereYouAre, firstGreeting?.dialogue)
        assertEquals(1_800L, firstGreeting?.endsAtMs?.minus(firstGreeting.startedAtMs))
        assertFalse(controller.consumePendingGreeting(isCharacterStageEligible = true))

        clock.advanceBy(2_000L)
        returnToForeground(controller)
        assertTrue(controller.consumePendingGreeting(isCharacterStageEligible = true))
        assertEquals(
            RuneDialogue.WelcomeBack,
            controller.state.value.activeReaction?.dialogue,
        )
    }

    @Test
    fun configurationChange_doesNotGreetOrCreateDialogue() {
        val clock = FakeClock()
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
        assertNull(controller.state.value.activeDialogue)
    }

    @Test
    fun screenReactionEligibility_requiresResumedWithoutPendingGreeting() {
        assertTrue(
            RuneCharacterBehaviorRules.shouldTriggerScreenReaction(
                isResumed = true,
                hasPendingGreeting = false,
            ),
        )
        assertFalse(
            RuneCharacterBehaviorRules.shouldTriggerScreenReaction(
                isResumed = false,
                hasPendingGreeting = false,
            ),
        )
        assertFalse(
            RuneCharacterBehaviorRules.shouldTriggerScreenReaction(
                isResumed = true,
                hasPendingGreeting = true,
            ),
        )
    }
}
