package com.rune.companion.behavior

import com.rune.companion.ui.character.RuneExpression
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestBehaviorFeedbackTest {
    private val config = RuneBehaviorConfig.Default

    private fun event(type: RuneBehaviorEventType, identity: String): RuneBehaviorEvent =
        RuneBehaviorEvent(type = type, identity = identity)

    @Test
    fun rewardClaimUsesExcitedMoodWithBoundedTiming() {
        val result = RuneBehaviorEngine.onEvent(
            state = RuneBehaviorState(),
            event = event(RuneBehaviorEventType.QuestClaimed, "quest-1"),
            nowMs = 1_000L,
            config = config,
        )

        assertTrue(result.accepted)
        val reaction = result.state.reaction
        assertEquals(RuneMood.Excited, reaction?.type?.mood)
        assertEquals(RuneExpression.Surprised, reaction?.expression)
        assertEquals(2, reaction?.priority)
        assertEquals(1_400L, reaction?.endsAtMs?.minus(reaction.startedAtMs))
        assertEquals(RuneDialogue.AnotherStepForward, reaction?.dialogue)
        assertEquals(
            RuneBehaviorTiming(durationMs = 1_400L, cooldownMs = 2_000L),
            config.timingFor(RuneBehaviorEventType.QuestClaimed),
        )
    }

    @Test
    fun questProgressUsesCuriousMoodAndRotatesDialogue() {
        val first = RuneBehaviorEngine.onEvent(
            state = RuneBehaviorState(),
            event = event(RuneBehaviorEventType.QuestProgress, "progress-1"),
            nowMs = 1_000L,
            config = config,
        )
        assertTrue(first.accepted)
        assertEquals(RuneMood.Curious, first.state.reaction?.type?.mood)
        assertEquals(RuneExpression.Curious, first.state.reaction?.expression)
        assertEquals(2, first.state.reaction?.priority)
        assertEquals(RuneDialogue.QuestProgressStarted, first.state.reaction?.dialogue)
        assertEquals(
            RuneBehaviorTiming(durationMs = 1_300L, cooldownMs = 2_500L),
            config.timingFor(RuneBehaviorEventType.QuestProgress),
        )

        val second = RuneBehaviorEngine.onEvent(
            state = first.state,
            event = event(RuneBehaviorEventType.QuestProgress, "progress-2"),
            nowMs = 3_600L,
            config = config,
        )
        assertTrue(second.accepted)
        assertEquals(RuneDialogue.QuestProgressSteady, second.state.reaction?.dialogue)
        assertEquals(RuneDialogue.QuestProgressStarted, RuneDialogueCatalog.select(RuneBehaviorEventType.QuestProgress, 0))
        assertEquals(RuneDialogue.QuestProgressSteady, RuneDialogueCatalog.select(RuneBehaviorEventType.QuestProgress, 1))
    }

    @Test
    fun allDailyQuestsCompletedUsesSpecialCelebrationDialogue() {
        val first = RuneBehaviorEngine.onEvent(
            state = RuneBehaviorState(),
            event = event(RuneBehaviorEventType.AllDailyQuestsCompleted, "all-1"),
            nowMs = 1_000L,
            config = config,
        )
        assertTrue(first.accepted)
        assertEquals(RuneExpression.Surprised, first.state.reaction?.expression)
        assertEquals(2, first.state.reaction?.priority)
        assertEquals(RuneDialogue.AllDailyComplete, first.state.reaction?.dialogue)
        assertEquals(
            RuneBehaviorTiming(durationMs = 1_800L, cooldownMs = 3_000L),
            config.timingFor(RuneBehaviorEventType.AllDailyQuestsCompleted),
        )

        val second = RuneBehaviorEngine.onEvent(
            state = first.state,
            event = event(RuneBehaviorEventType.AllDailyQuestsCompleted, "all-2"),
            nowMs = 4_000L,
            config = config,
        )
        assertTrue(second.accepted)
        assertEquals(RuneDialogue.AllDailyCelebrate, second.state.reaction?.dialogue)
        assertEquals(
            RuneDialogue.AllDailyComplete,
            RuneDialogueCatalog.select(RuneBehaviorEventType.AllDailyQuestsCompleted, 0),
        )
        assertEquals(
            RuneDialogue.AllDailyCelebrate,
            RuneDialogueCatalog.select(RuneBehaviorEventType.AllDailyQuestsCompleted, 1),
        )
    }

    @Test
    fun questFeedbackNeverOverridesHigherPriorityReactions() {
        val higherPriorityTypes = listOf(
            RuneBehaviorEventType.ForegroundGreeting,
            RuneBehaviorEventType.LevelUp,
            RuneBehaviorEventType.AchievementUnlocked,
            RuneBehaviorEventType.BondMilestone,
        )
        val questTypes = listOf(
            RuneBehaviorEventType.QuestProgress,
            RuneBehaviorEventType.QuestClaimed,
            RuneBehaviorEventType.AllDailyQuestsCompleted,
            RuneBehaviorEventType.DailyActivityCompleted,
        )

        for (highType in higherPriorityTypes) {
            val high = RuneBehaviorEngine.onEvent(
                state = RuneBehaviorState(),
                event = event(highType, "high-${highType.name}"),
                nowMs = 1_000L,
                config = config,
            )
            assertTrue(high.accepted)
            val activeReaction = high.state.reaction
            for (questType in questTypes) {
                val result = RuneBehaviorEngine.onEvent(
                    state = high.state,
                    event = event(questType, "quest-${questType.name}"),
                    nowMs = 1_000L,
                    config = config,
                )
                assertFalse("${questType.name} should not override ${highType.name}", result.accepted)
                assertEquals(
                    RuneBehaviorRejectionReason.LOWER_OR_EQUAL_PRIORITY,
                    result.rejectionReason,
                )
                assertEquals(activeReaction, result.state.reaction)
            }
        }
    }

    @Test
    fun higherPriorityReactionsReplaceActiveQuestReaction() {
        val quest = RuneBehaviorEngine.onEvent(
            state = RuneBehaviorState(),
            event = event(RuneBehaviorEventType.AllDailyQuestsCompleted, "all-1"),
            nowMs = 1_000L,
            config = config,
        )
        assertTrue(quest.accepted)

        val achievement = RuneBehaviorEngine.onEvent(
            state = quest.state,
            event = event(RuneBehaviorEventType.AchievementUnlocked, "achievement-1"),
            nowMs = 1_000L,
            config = config,
        )
        assertTrue(achievement.accepted)
        assertEquals(RuneBehaviorEventType.AchievementUnlocked, achievement.state.reaction?.type)

        val bond = RuneBehaviorEngine.onEvent(
            state = achievement.state,
            event = event(RuneBehaviorEventType.BondMilestone, "bond-1"),
            nowMs = 1_000L,
            config = config,
        )
        assertFalse(bond.accepted)
        assertEquals(
            RuneBehaviorRejectionReason.LOWER_OR_EQUAL_PRIORITY,
            bond.rejectionReason,
        )

        val levelUp = RuneBehaviorEngine.onEvent(
            state = achievement.state,
            event = event(RuneBehaviorEventType.LevelUp, "level-1"),
            nowMs = 1_000L,
            config = config,
        )
        assertTrue(levelUp.accepted)
        assertEquals(RuneBehaviorEventType.LevelUp, levelUp.state.reaction?.type)

        val greeting = RuneBehaviorEngine.onEvent(
            state = levelUp.state,
            event = event(RuneBehaviorEventType.ForegroundGreeting, "greeting-1"),
            nowMs = 1_000L,
            config = config,
        )
        assertTrue(greeting.accepted)
        assertEquals(RuneBehaviorEventType.ForegroundGreeting, greeting.state.reaction?.type)
    }

    @Test
    fun questClaimAndAllDailyFeedbackRespectExistingCooldowns() {
        val first = RuneBehaviorEngine.onEvent(
            state = RuneBehaviorState(),
            event = event(RuneBehaviorEventType.QuestClaimed, "claim-1"),
            nowMs = 1_000L,
            config = config,
        )
        assertTrue(first.accepted)
        val tooSoon = RuneBehaviorEngine.onEvent(
            state = first.state,
            event = event(RuneBehaviorEventType.QuestClaimed, "claim-2"),
            nowMs = 2_500L,
            config = config,
        )
        assertFalse(tooSoon.accepted)
        assertEquals(RuneBehaviorRejectionReason.COOLDOWN_ACTIVE, tooSoon.rejectionReason)
        val allowed = RuneBehaviorEngine.onEvent(
            state = first.state,
            event = event(RuneBehaviorEventType.QuestClaimed, "claim-2"),
            nowMs = 3_000L,
            config = config,
        )
        assertTrue(allowed.accepted)

        val allFirst = RuneBehaviorEngine.onEvent(
            state = RuneBehaviorState(),
            event = event(RuneBehaviorEventType.AllDailyQuestsCompleted, "all-1"),
            nowMs = 1_000L,
            config = config,
        )
        assertTrue(allFirst.accepted)
        val allTooSoon = RuneBehaviorEngine.onEvent(
            state = allFirst.state,
            event = event(RuneBehaviorEventType.AllDailyQuestsCompleted, "all-2"),
            nowMs = 3_999L,
            config = config,
        )
        assertFalse(allTooSoon.accepted)
        assertEquals(RuneBehaviorRejectionReason.COOLDOWN_ACTIVE, allTooSoon.rejectionReason)
        val allAllowed = RuneBehaviorEngine.onEvent(
            state = allFirst.state,
            event = event(RuneBehaviorEventType.AllDailyQuestsCompleted, "all-2"),
            nowMs = 4_000L,
            config = config,
        )
        assertTrue(allAllowed.accepted)
    }
}
