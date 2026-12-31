package com.rune.companion.bond

import com.rune.companion.behavior.RuneBehaviorEngine
import com.rune.companion.behavior.RuneBehaviorEvent
import com.rune.companion.behavior.RuneBehaviorEventType
import com.rune.companion.behavior.RuneBehaviorRejectionReason
import com.rune.companion.behavior.RuneBehaviorState
import com.rune.companion.behavior.RuneDialogue
import com.rune.companion.quests.QuestClaimRecord
import com.rune.companion.ui.character.RuneExpression
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BondRelationshipExpansionTest {
    @Test
    fun existingLevelsAndThresholds_remainCompatible() {
        assertEquals(
            listOf(0L, 25L, 75L, 150L, 250L),
            BondCatalog.levels.map { it.threshold },
        )
        assertEquals(1, BondEngine.progressFor(24L).level)
        assertEquals(2, BondEngine.progressFor(25L).level)
        assertEquals(3, BondEngine.progressFor(75L).level)
        assertEquals(4, BondEngine.progressFor(150L).level)
        assertEquals(5, BondEngine.progressFor(250L).level)
        assertEquals(5, BondCatalog.levelFor(5)?.level)
        assertEquals(2, BondCatalog.nextLevel(1)?.level)
        assertNull(BondCatalog.nextLevel(5))
    }

    @Test
    fun existingBondStateRetainsProgressAndProcessedRewards() {
        val legacy = BondState(
            totalPoints = 76L,
            processedClaimKeys = setOf("2026-12-22|daily_check_in"),
            lastVisitDate = "2026-12-23",
            interactionDate = "2026-12-23",
            interactionsToday = 2,
            pendingMilestoneLevel = 3,
        )

        val greeted = BondEngine.recordGreeting(legacy, "2026-12-24")
        val interacted = BondEngine.recordInteraction(
            state = greeted,
            today = "2026-12-24",
            hasCompletedQuestToday = true,
        )

        assertEquals(76L, legacy.totalPoints)
        assertEquals(3, BondEngine.progressFor(legacy.totalPoints).level)
        assertEquals(79L, interacted.totalPoints)
        assertEquals(setOf("2026-12-22|daily_check_in"), interacted.processedClaimKeys)
        assertEquals(3, interacted.pendingMilestoneLevel)
        assertEquals("2026-12-24", interacted.greetingDate)
        assertEquals("2026-12-24", interacted.questInteractionDate)
    }

    @Test
    fun greeting_awardsOncePerDayAndIgnoresSameOrBackwardDate() {
        val first = BondEngine.recordGreeting(BondState(), "2026-12-23")

        assertEquals(BondCatalog.GREETING_POINTS, first.totalPoints)
        assertEquals("2026-12-23", first.greetingDate)
        assertEquals(first, BondEngine.recordGreeting(first, "2026-12-23"))
        assertEquals(first, BondEngine.recordGreeting(first, "2026-12-22"))
        assertEquals(BondState(), BondEngine.recordGreeting(BondState(), " "))

        val nextDay = BondEngine.recordGreeting(first, "2026-12-24")
        assertEquals(2L, nextDay.totalPoints)
        assertEquals("2026-12-24", nextDay.greetingDate)
    }

    @Test
    fun greeting_respectsDailyInteractionCap() {
        val capped = BondState(
            totalPoints = 5L,
            interactionDate = "2026-12-23",
            interactionsToday = BondCatalog.DAILY_INTERACTION_CAP,
        )

        assertEquals(capped, BondEngine.recordGreeting(capped, "2026-12-23"))

        val nextDay = BondEngine.recordGreeting(capped, "2026-12-24")
        assertEquals(6L, nextDay.totalPoints)
        assertEquals("2026-12-24", nextDay.greetingDate)
    }

    @Test
    fun questInteractionBonus_awardsOncePerDayAndRequiresCompletion() {
        val plain = BondEngine.recordInteraction(
            state = BondState(),
            today = "2026-12-23",
            hasCompletedQuestToday = false,
        )
        assertEquals(1L, plain.totalPoints)
        assertNull(plain.questInteractionDate)

        val withBonus = BondEngine.recordInteraction(
            state = BondState(),
            today = "2026-12-23",
            hasCompletedQuestToday = true,
        )
        assertEquals(2L, withBonus.totalPoints)
        assertEquals("2026-12-23", withBonus.questInteractionDate)

        val repeatSameDay = BondEngine.recordInteraction(
            state = withBonus,
            today = "2026-12-23",
            hasCompletedQuestToday = true,
        )
        assertEquals(3L, repeatSameDay.totalPoints)
        assertEquals(2, repeatSameDay.interactionsToday)

        val nextDay = BondEngine.recordInteraction(
            state = repeatSameDay,
            today = "2026-12-24",
            hasCompletedQuestToday = true,
        )
        assertEquals(5L, nextDay.totalPoints)
        assertEquals("2026-12-24", nextDay.questInteractionDate)
        assertEquals(1, nextDay.interactionsToday)
    }

    @Test
    fun questBonus_respectsDailyInteractionCap() {
        val capped = BondState(
            totalPoints = 5L,
            interactionDate = "2026-12-23",
            interactionsToday = BondCatalog.DAILY_INTERACTION_CAP,
        )

        val result = BondEngine.recordInteraction(
            state = capped,
            today = "2026-12-23",
            hasCompletedQuestToday = true,
        )

        assertEquals(capped, result)
        assertNull(result.questInteractionDate)
    }

    @Test
    fun extendedAbsence_awardsBonusOncePerReturn() {
        val baseline = BondEngine.recordDailyVisit(BondState(), "2026-12-20")
        val oneDayLater = BondEngine.recordDailyVisit(baseline, "2026-12-21")
        assertEquals(BondCatalog.DAILY_RETURN_POINTS, oneDayLater.totalPoints)

        val returned = BondEngine.recordDailyVisit(baseline, "2026-12-22")
        assertEquals(
            BondCatalog.DAILY_RETURN_POINTS + BondCatalog.ABSENCE_BONUS_POINTS,
            returned.totalPoints,
        )
        assertEquals("2026-12-22", returned.lastVisitDate)
        assertEquals(returned, BondEngine.recordDailyVisit(returned, "2026-12-22"))
    }

    @Test
    fun extendedAbsence_invalidStoredDateStillAwardsRegularReturnOnly() {
        val state = BondState(lastVisitDate = "2026-12-00")

        val result = BondEngine.recordDailyVisit(state, "2026-12-23")

        assertEquals("2026-12-23", result.lastVisitDate)
        assertEquals(BondCatalog.DAILY_RETURN_POINTS, result.totalPoints)
    }

    @Test
    fun newBondMoments_detectLevelMilestones() {
        val returned = BondEngine.recordDailyVisit(
            BondState(totalPoints = 24L, lastVisitDate = "2026-12-20"),
            "2026-12-22",
        )
        assertEquals(29L, returned.totalPoints)
        assertEquals(2, returned.pendingMilestoneLevel)

        val greeted = BondEngine.recordGreeting(
            BondState(totalPoints = 24L, interactionDate = "2026-12-23", interactionsToday = 2),
            "2026-12-23",
        )
        assertEquals(25L, greeted.totalPoints)
        assertEquals(2, greeted.pendingMilestoneLevel)
    }

    @Test
    fun milestoneDialoguesAndExpressions_mapEveryBondLevel() {
        val expectedDialogues = mapOf(
            1 to RuneDialogue.BondFirstSignal,
            2 to RuneDialogue.BondEcho,
            3 to RuneDialogue.BondResonance,
            4 to RuneDialogue.BondHarmony,
            5 to RuneDialogue.BondMystic,
        )
        expectedDialogues.forEach { (level, expected) ->
            assertEquals(expected, bondMilestoneDialogue(level))
        }
        assertNull(bondMilestoneExpression(1))
        assertEquals(RuneExpression.Curious, bondMilestoneExpression(2))
        assertEquals(RuneExpression.Happy, bondMilestoneExpression(3))
        assertEquals(RuneExpression.Happy, bondMilestoneExpression(4))
        assertEquals(RuneExpression.Surprised, bondMilestoneExpression(5))
        assertEquals(RuneDialogue.GrowingCloser, bondMilestoneDialogue(99))
    }

    @Test
    fun milestoneReward_isIdempotentAndCarriesLevelDialogue() {
        val event = bondMilestoneBehaviorEvents(
            saved = true,
            previousPendingMilestoneLevel = null,
            newPendingMilestoneLevel = 2,
        ).single()

        assertEquals(RuneBehaviorEventType.BondMilestone, event.type)
        assertEquals("bond-milestone:2", event.identity)
        assertEquals(RuneDialogue.BondEcho, event.dialogue)
        assertEquals(RuneExpression.Curious, event.expression)
        assertTrue(
            bondMilestoneBehaviorEvents(
                saved = true,
                previousPendingMilestoneLevel = 2,
                newPendingMilestoneLevel = 2,
            ).isEmpty(),
        )
        assertTrue(
            bondMilestoneBehaviorEvents(
                saved = false,
                previousPendingMilestoneLevel = null,
                newPendingMilestoneLevel = 2,
            ).isEmpty(),
        )
        assertTrue(
            bondMilestoneBehaviorEvents(
                saved = true,
                previousPendingMilestoneLevel = 2,
                newPendingMilestoneLevel = null,
            ).isEmpty(),
        )

        val accepted = RuneBehaviorEngine.onEvent(
            state = RuneBehaviorState(),
            event = event,
            nowMs = 1_000L,
        )
        assertTrue(accepted.accepted)
        assertEquals(RuneExpression.Curious, accepted.state.reaction?.expression)
        assertEquals(RuneDialogue.BondEcho, accepted.state.reaction?.dialogue)
        assertEquals(RuneBehaviorEventType.BondMilestone.priority, 3)
        assertEquals(2_800L, accepted.state.reaction?.endsAtMs)
    }

    @Test
    fun milestoneReaction_doesNotConflictWithHigherPriorityEvents() {
        val milestone = bondMilestoneBehaviorEvents(
            saved = true,
            previousPendingMilestoneLevel = null,
            newPendingMilestoneLevel = 3,
        ).single()
        val higherPriorityTypes = listOf(
            RuneBehaviorEventType.ForegroundGreeting,
            RuneBehaviorEventType.LevelUp,
            RuneBehaviorEventType.AchievementUnlocked,
        )

        higherPriorityTypes.forEach { type ->
            val higher = RuneBehaviorEngine.onEvent(
                state = RuneBehaviorState(),
                event = RuneBehaviorEvent(type = type, identity = "high-${type.name}"),
                nowMs = 1_000L,
            )
            assertTrue(higher.accepted)

            val rejected = RuneBehaviorEngine.onEvent(
                state = higher.state,
                event = milestone,
                nowMs = 1_100L,
            )
            assertFalse(rejected.accepted)
            assertEquals(RuneBehaviorRejectionReason.LOWER_OR_EQUAL_PRIORITY, rejected.rejectionReason)
            assertEquals(higher.state, rejected.state)

            val accepted = RuneBehaviorEngine.onEvent(
                state = higher.state,
                event = milestone,
                nowMs = 4_000L,
            )
            assertTrue(accepted.accepted)
            assertEquals(RuneDialogue.BondResonance, accepted.state.reaction?.dialogue)
            assertEquals(RuneExpression.Happy, accepted.state.reaction?.expression)
        }
    }

    @Test
    fun duplicateClaimSynchronizationAndRepeatedInteractions_doNotGrantExtraBond() {
        val claim = QuestClaimRecord(
            date = "2026-12-23",
            questId = "daily_check_in",
            rewardXp = 10,
            claimedAtEpochMillis = 1_000L,
        )
        val synced = BondEngine.synchronizeClaims(BondState(), listOf(claim, claim))
        val repeatedSync = BondEngine.synchronizeClaims(synced, listOf(claim))
        assertEquals(2L, synced.totalPoints)
        assertEquals(synced, repeatedSync)

        val tapped = BondEngine.recordInteraction(synced, "2026-12-23", true)
        val repeatedTap = BondEngine.recordInteraction(tapped, "2026-12-23", true)
        assertEquals(BondCatalog.INTERACTION_POINTS, repeatedTap.totalPoints - tapped.totalPoints)
    }
}
