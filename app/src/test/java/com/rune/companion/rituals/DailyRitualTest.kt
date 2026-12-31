package com.rune.companion.rituals

import com.rune.companion.behavior.RuneBehaviorEngine
import com.rune.companion.behavior.RuneBehaviorEvent
import com.rune.companion.behavior.RuneBehaviorEventType
import com.rune.companion.behavior.RuneBehaviorRejectionReason
import com.rune.companion.behavior.RuneBehaviorState
import com.rune.companion.behavior.RuneBehaviorTiming
import com.rune.companion.behavior.RuneBehaviorConfig
import com.rune.companion.behavior.RuneDialogue
import com.rune.companion.behavior.RuneDialogueCatalog
import com.rune.companion.bond.BondCatalog
import com.rune.companion.bond.BondEngine
import com.rune.companion.bond.BondState
import com.rune.companion.quests.QuestClaimRecord
import com.rune.companion.ui.character.RuneExpression
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyRitualTest {
    private val today = "2026-12-30"

    @Test
    fun newDay_offersUpToThreeOptionalRitualsAllAvailable() {
        val state = DailyRitualState()

        val items = DailyRitualEngine.items(state, today)

        assertEquals(3, items.size)
        assertEquals(
            listOf(
                DailyRitualId.MORNING_GREETING,
                DailyRitualId.MOMENT_TOGETHER,
                DailyRitualId.DAILY_REFLECTION,
            ),
            items.map { it.definition },
        )
        assertTrue(items.none { it.completed })
        assertEquals(0, DailyRitualEngine.completedCount(state, today))
    }

    @Test
    fun completion_persistsAcrossReloadsOnTheSameDay() {
        val first = DailyRitualEngine.complete(
            DailyRitualState(),
            today,
            DailyRitualId.MORNING_GREETING,
        )
        val second = DailyRitualEngine.complete(
            first.state,
            today,
            DailyRitualId.MOMENT_TOGETHER,
        )

        val reloaded = DailyRitualEngine.ensureCurrentDay(second.state, today)

        assertEquals(second.state, reloaded)
        assertEquals(setOf(DailyRitualId.MORNING_GREETING, DailyRitualId.MOMENT_TOGETHER), reloaded.completedIds)
        val items = DailyRitualEngine.items(reloaded, today)
        assertTrue(items.first { it.definition == DailyRitualId.MORNING_GREETING }.completed)
        assertTrue(items.first { it.definition == DailyRitualId.MOMENT_TOGETHER }.completed)
        assertFalse(items.first { it.definition == DailyRitualId.DAILY_REFLECTION }.completed)
    }

    @Test
    fun localCalendarDateChange_resetsRitualsWithoutPenalty() {
        var state = DailyRitualState()
        DailyRitualId.entries.forEach { ritualId ->
            val outcome = DailyRitualEngine.complete(state, today, ritualId)
            assertEquals(DailyRitualCompletionResult.COMPLETED, outcome.result)
            state = outcome.state
        }
        assertEquals(3, DailyRitualEngine.completedCount(state, today))

        val nextDay = "2026-12-31"
        val reset = DailyRitualEngine.ensureCurrentDay(state, nextDay)

        assertEquals(nextDay, reset.activeDate)
        assertTrue(reset.completedIds.isEmpty())
        assertEquals(0, DailyRitualEngine.completedCount(reset, nextDay))
        val outcome = DailyRitualEngine.complete(
            reset,
            nextDay,
            DailyRitualId.MORNING_GREETING,
        )
        assertEquals(DailyRitualCompletionResult.COMPLETED, outcome.result)
        assertEquals(setOf(DailyRitualId.MORNING_GREETING), outcome.state.completedIds)
    }

    @Test
    fun duplicateCompletion_isRejectedAndNeverGrantsDuplicateBond() {
        val ritualId = DailyRitualId.MORNING_GREETING
        val first = DailyRitualEngine.complete(DailyRitualState(), today, ritualId)
        val duplicate = DailyRitualEngine.complete(first.state, today, ritualId)

        assertEquals(DailyRitualCompletionResult.COMPLETED, first.result)
        assertEquals(DailyRitualCompletionResult.ALREADY_COMPLETED, duplicate.result)
        assertEquals(first.state, duplicate.state)

        val afterFirstReward = BondEngine.recordRitualCompletion(
            state = BondState(),
            today = today,
            ritualKey = ritualId.key,
        )
        val afterDuplicateReward = BondEngine.recordRitualCompletion(
            state = afterFirstReward,
            today = today,
            ritualKey = ritualId.key,
        )

        assertEquals(BondCatalog.RITUAL_POINTS, afterFirstReward.totalPoints)
        assertEquals(1, afterFirstReward.interactionsToday)
        assertEquals(afterFirstReward, afterDuplicateReward)
    }

    @Test
    fun ritualBondRewards_respectDailyInteractionCap() {
        var bond = BondState(totalPoints = 10L)
        DailyRitualId.entries.forEach { ritualId ->
            bond = BondEngine.recordRitualCompletion(bond, today, ritualId.key)
        }

        assertEquals(13L, bond.totalPoints)
        assertEquals(3, bond.interactionsToday)
        assertEquals(today, bond.interactionDate)

        bond = BondEngine.recordInteraction(bond, today)
        bond = BondEngine.recordInteraction(bond, today)
        assertEquals(15L, bond.totalPoints)
        assertEquals(BondCatalog.DAILY_INTERACTION_CAP, bond.interactionsToday)

        val cappedInteraction = BondEngine.recordInteraction(bond, today)
        assertEquals(bond, cappedInteraction)

        val cappedRitual = BondEngine.recordRitualCompletion(
            state = bond,
            today = today,
            ritualKey = "daily_reflection",
        )
        assertEquals(15L, cappedRitual.totalPoints)
        assertEquals(BondCatalog.DAILY_INTERACTION_CAP, cappedRitual.interactionsToday)
        assertTrue("$today|daily_reflection" in cappedRitual.processedRitualKeys)

        val nextDayRitual = BondEngine.recordRitualCompletion(
            state = cappedRitual,
            today = "2026-12-31",
            ritualKey = "daily_reflection",
        )
        assertEquals(16L, nextDayRitual.totalPoints)
        assertEquals(1, nextDayRitual.interactionsToday)
    }

    @Test
    fun missedDays_doNotAccumulateOrPenalize() {
        val completedYesterday = DailyRitualState(
            activeDate = "2026-12-28",
            completedIds = setOf(
                DailyRitualId.MORNING_GREETING,
                DailyRitualId.MOMENT_TOGETHER,
            ),
        )

        val twoDaysLater = DailyRitualEngine.ensureCurrentDay(completedYesterday, today)

        assertEquals(today, twoDaysLater.activeDate)
        assertTrue(twoDaysLater.completedIds.isEmpty())
        assertEquals(0, DailyRitualEngine.completedCount(twoDaysLater, today))
        assertEquals(
            DailyRitualId.entries.size,
            DailyRitualEngine.items(twoDaysLater, today).size,
        )
        assertEquals(BondState(), BondEngine.recordRitualCompletion(BondState(), "", "x"))
        val outcome = DailyRitualEngine.complete(
            completedYesterday,
            today,
            DailyRitualId.MORNING_GREETING,
        )
        assertEquals(DailyRitualCompletionResult.COMPLETED, outcome.result)
        assertEquals(setOf(DailyRitualId.MORNING_GREETING), outcome.state.completedIds)
    }

    @Test
    fun blankDate_doesNotCompleteOrEmitBehaviorEvent() {
        val outcome = DailyRitualEngine.complete(
            DailyRitualState(),
            " ",
            DailyRitualId.MORNING_GREETING,
        )
        assertEquals(DailyRitualCompletionResult.INVALID_DATE, outcome.result)
        assertEquals(DailyRitualState(), outcome.state)
        assertTrue(
            dailyRitualBehaviorEvents(
                saved = true,
                date = " ",
                ritualId = DailyRitualId.MORNING_GREETING,
            ).isEmpty(),
        )
        assertTrue(
            dailyRitualBehaviorEvents(
                saved = false,
                date = today,
                ritualId = DailyRitualId.MORNING_GREETING,
            ).isEmpty(),
        )
    }

    @Test
    fun ritualDialoguesAndExpressions_useExistingAssetsAndPersonality() {
        assertEquals(
            RuneDialogue.RitualMorningGreeting,
            dailyRitualDialogue(DailyRitualId.MORNING_GREETING),
        )
        assertEquals(
            RuneDialogue.RitualMomentTogether,
            dailyRitualDialogue(DailyRitualId.MOMENT_TOGETHER),
        )
        assertEquals(
            RuneDialogue.RitualReflection,
            dailyRitualDialogue(DailyRitualId.DAILY_REFLECTION),
        )
        assertEquals(
            RuneExpression.Happy,
            dailyRitualExpression(DailyRitualId.MORNING_GREETING),
        )
        assertEquals(
            RuneExpression.Happy,
            dailyRitualExpression(DailyRitualId.MOMENT_TOGETHER),
        )
        assertEquals(
            RuneExpression.Thinking,
            dailyRitualExpression(DailyRitualId.DAILY_REFLECTION),
        )
        assertEquals(
            RuneDialogueCatalog.select(RuneBehaviorEventType.DailyRitualCompleted, 0),
            RuneDialogue.RitualMorningGreeting,
        )
        assertEquals(
            RuneDialogueCatalog.select(RuneBehaviorEventType.DailyRitualCompleted, 2),
            RuneDialogue.RitualReflection,
        )
        assertEquals(RuneBehaviorEventType.DailyRitualCompleted.priority, 2)
        assertEquals(RuneBehaviorConfig.Default.timingFor(
            RuneBehaviorEventType.DailyRitualCompleted,
        ), RuneBehaviorTiming(durationMs = 1_600L, cooldownMs = 2_500L))
    }

    @Test
    fun ritualBehaviorEvent_usesPriorityAndCooldownAndDeduplicatesOncePerDay() {
        val event = dailyRitualBehaviorEvents(
            saved = true,
            date = today,
            ritualId = DailyRitualId.DAILY_REFLECTION,
        ).single()
        assertEquals(RuneBehaviorEventType.DailyRitualCompleted, event.type)
        assertEquals("daily-ritual:$today|daily_reflection", event.identity)
        assertEquals(RuneExpression.Thinking, event.expression)
        assertEquals(RuneDialogue.RitualReflection, event.dialogue)

        val accepted = RuneBehaviorEngine.onEvent(
            state = RuneBehaviorState(),
            event = event,
            nowMs = 1_000L,
        )
        assertTrue(accepted.accepted)
        assertEquals(RuneExpression.Thinking, accepted.state.reaction?.expression)
        assertEquals(RuneDialogue.RitualReflection, accepted.state.reaction?.dialogue)
        assertEquals(2_600L, accepted.state.reaction?.endsAtMs)

        val duplicate = RuneBehaviorEngine.onEvent(
            state = accepted.state,
            event = event,
            nowMs = 3_600L,
        )
        assertFalse(duplicate.accepted)
        assertEquals(RuneBehaviorRejectionReason.DUPLICATE_EVENT, duplicate.rejectionReason)

        val nextEvent = dailyRitualBehaviorEvents(
            saved = true,
            date = today,
            ritualId = DailyRitualId.MORNING_GREETING,
        ).single()
        val tooEarly = RuneBehaviorEngine.onEvent(
            state = accepted.state,
            event = nextEvent,
            nowMs = 3_499L,
        )
        assertFalse(tooEarly.accepted)
        assertEquals(RuneBehaviorRejectionReason.COOLDOWN_ACTIVE, tooEarly.rejectionReason)
        val allowed = RuneBehaviorEngine.onEvent(
            state = accepted.state,
            event = nextEvent,
            nowMs = 3_500L,
        )
        assertTrue(allowed.accepted)
        assertEquals(RuneExpression.Happy, allowed.state.reaction?.expression)
        assertEquals(RuneDialogue.RitualMorningGreeting, allowed.state.reaction?.dialogue)
    }

    @Test
    fun ritualReaction_doesNotOverrideHigherPriorityReactions() {
        val ritualEvent = dailyRitualBehaviorEvents(
            saved = true,
            date = today,
            ritualId = DailyRitualId.MOMENT_TOGETHER,
        ).single()
        val higherPriorityTypes = listOf(
            RuneBehaviorEventType.ForegroundGreeting,
            RuneBehaviorEventType.LevelUp,
            RuneBehaviorEventType.AchievementUnlocked,
            RuneBehaviorEventType.BondMilestone,
        )

        higherPriorityTypes.forEach { type ->
            val higher = RuneBehaviorEngine.onEvent(
                state = RuneBehaviorState(),
                event = RuneBehaviorEvent(type = type, identity = "higher-${type.name}"),
                nowMs = 1_000L,
            )
            assertTrue(higher.accepted)
            val rejected = RuneBehaviorEngine.onEvent(
                state = higher.state,
                event = ritualEvent,
                nowMs = 1_100L,
            )
            assertFalse(rejected.accepted)
            assertEquals(
                RuneBehaviorRejectionReason.LOWER_OR_EQUAL_PRIORITY,
                rejected.rejectionReason,
            )
            assertEquals(higher.state, rejected.state)
        }

        val activeRitual = RuneBehaviorEngine.onEvent(
            state = RuneBehaviorState(),
            event = ritualEvent,
            nowMs = 1_000L,
        )
        val higherDuringRitual = RuneBehaviorEngine.onEvent(
            state = activeRitual.state,
            event = RuneBehaviorEvent(
                type = RuneBehaviorEventType.ForegroundGreeting,
                identity = "greeting",
            ),
            nowMs = 1_100L,
        )
        assertTrue(higherDuringRitual.accepted)
        assertEquals(
            RuneBehaviorEventType.ForegroundGreeting,
            higherDuringRitual.state.reaction?.type,
        )
    }

    @Test
    fun existingQuestAndBondRegressionBehavior_isPreserved() {
        assertEquals(
            listOf(0L, 25L, 75L, 150L, 250L),
            BondCatalog.levels.map { it.threshold },
        )
        val claim = QuestClaimRecord(
            date = today,
            questId = "daily_check_in",
            rewardXp = 10,
            claimedAtEpochMillis = 1_000L,
        )
        val synced = BondEngine.synchronizeClaims(BondState(), listOf(claim, claim))
        assertEquals(2L, synced.totalPoints)
        assertEquals(synced, BondEngine.synchronizeClaims(synced, listOf(claim)))

        val visited = BondEngine.recordDailyVisit(BondState(), today)
        val sameDayVisit = BondEngine.recordDailyVisit(visited, today)
        assertEquals(BondState(lastVisitDate = today), visited)
        assertEquals(visited, sameDayVisit)

        val interacted = BondEngine.recordInteraction(
            state = synced,
            today = today,
            hasCompletedQuestToday = true,
        )
        assertEquals(4L, interacted.totalPoints)
        assertEquals(1, interacted.interactionsToday)
        assertNull(interacted.pendingMilestoneLevel)

        val ritual = BondEngine.recordRitualCompletion(interacted, today, "moment_together")
        assertEquals(5L, ritual.totalPoints)
        assertEquals(synced.processedClaimKeys, ritual.processedClaimKeys)
        assertEquals(2, ritual.interactionsToday)
    }
}
