package com.rune.companion.bond

import com.rune.companion.quests.DailyQuestCatalog
import com.rune.companion.quests.QuestClaimRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BondEngineTest {
    private fun claim(
        date: String = "2026-12-23",
        questId: String = DailyQuestCatalog.DAILY_CHECK_IN_ID,
        rewardXp: Int = 10,
        claimedAtEpochMillis: Long = 1_000L,
    ) = QuestClaimRecord(
        date = date,
        questId = questId,
        rewardXp = rewardXp,
        claimedAtEpochMillis = claimedAtEpochMillis,
    )

    @Test
    fun emptyState_startsAtLevelOneWithZeroPoints() {
        val progress = BondEngine.progressFor(0L)

        assertEquals(1, progress.level)
        assertEquals(0L, progress.totalPoints)
        assertEquals(0L, progress.levelThreshold)
        assertEquals(25L, progress.nextThreshold)
        assertEquals(0L, progress.pointsIntoLevel)
        assertEquals(25L, progress.pointsForNextLevel)
    }

    @Test
    fun firstInteraction_addsOneBondAndRecordsDate() {
        val state = BondEngine.recordInteraction(BondState(), "2026-12-23")

        assertEquals(1L, state.totalPoints)
        assertEquals("2026-12-23", state.interactionDate)
        assertEquals(1, state.interactionsToday)
    }

    @Test
    fun sameDayInteractions_incrementUpToDailyCap() {
        var state = BondState()
        repeat(BondCatalog.DAILY_INTERACTION_CAP) {
            state = BondEngine.recordInteraction(state, "2026-12-23")
        }

        assertEquals(5L, state.totalPoints)
        assertEquals(5, state.interactionsToday)
        assertEquals("2026-12-23", state.interactionDate)
    }

    @Test
    fun sixthInteraction_sameDayAddsNothing() {
        var state = BondState()
        repeat(BondCatalog.DAILY_INTERACTION_CAP) {
            state = BondEngine.recordInteraction(state, "2026-12-23")
        }
        val capped = state

        val result = BondEngine.recordInteraction(capped, "2026-12-23")

        assertEquals(capped, result)
        assertEquals(5L, result.totalPoints)
        assertEquals(5, result.interactionsToday)
    }

    @Test
    fun laterDate_resetsInteractionCount() {
        val state = BondState(
            totalPoints = 5L,
            interactionDate = "2026-12-23",
            interactionsToday = 5,
        )

        val result = BondEngine.recordInteraction(state, "2026-12-24")

        assertEquals(6L, result.totalPoints)
        assertEquals("2026-12-24", result.interactionDate)
        assertEquals(1, result.interactionsToday)
    }

    @Test
    fun backwardDate_interactionsAreIgnored() {
        val state = BondState(
            totalPoints = 1L,
            interactionDate = "2026-12-23",
            interactionsToday = 1,
        )

        val result = BondEngine.recordInteraction(state, "2026-12-22")

        assertEquals(state, result)
    }

    @Test
    fun firstDailyVisit_establishesBaselineWithoutBond() {
        val result = BondEngine.recordDailyVisit(BondState(), "2026-12-23")

        assertEquals("2026-12-23", result.lastVisitDate)
        assertEquals(0L, result.totalPoints)
    }

    @Test
    fun repeatedSameDayDailyVisit_addsNothing() {
        val baseline = BondEngine.recordDailyVisit(BondState(), "2026-12-23")

        val result = BondEngine.recordDailyVisit(baseline, "2026-12-23")

        assertEquals(baseline, result)
        assertEquals(0L, result.totalPoints)
    }

    @Test
    fun strictlyLaterDate_awardsDailyReturnBond() {
        val baseline = BondEngine.recordDailyVisit(BondState(), "2026-12-23")

        val result = BondEngine.recordDailyVisit(baseline, "2026-12-24")

        assertEquals("2026-12-24", result.lastVisitDate)
        assertEquals(2L, result.totalPoints)
    }

    @Test
    fun backwardVisitDate_isIgnored() {
        val state = BondState(totalPoints = 2L, lastVisitDate = "2026-12-23")

        val result = BondEngine.recordDailyVisit(state, "2026-12-22")

        assertEquals(state, result)
    }

    @Test
    fun firstClaimSynchronization_awardsTwoPerUniqueClaim() {
        val claims = listOf(
            claim(date = "2026-12-21", questId = "quest_a"),
            claim(date = "2026-12-22", questId = "quest_a"),
            claim(date = "2026-12-23", questId = "quest_b"),
        )

        val result = BondEngine.synchronizeClaims(BondState(), claims)

        assertEquals(6L, result.totalPoints)
        assertEquals(
            setOf("2026-12-21|quest_a", "2026-12-22|quest_a", "2026-12-23|quest_b"),
            result.processedClaimKeys,
        )
    }

    @Test
    fun duplicateClaimsWithSameDateAndQuestId_countOnce() {
        val claims = listOf(
            claim(
                date = "2026-12-23",
                questId = DailyQuestCatalog.DAILY_CHECK_IN_ID,
                claimedAtEpochMillis = 2_000L,
            ),
            claim(
                date = "2026-12-23",
                questId = DailyQuestCatalog.DAILY_CHECK_IN_ID,
                claimedAtEpochMillis = 1_000L,
            ),
        )

        val result = BondEngine.synchronizeClaims(BondState(), claims)

        assertEquals(2L, result.totalPoints)
        assertEquals(setOf("2026-12-23|${DailyQuestCatalog.DAILY_CHECK_IN_ID}"), result.processedClaimKeys)
    }

    @Test
    fun repeatedClaimSynchronization_addsNothing() {
        val claims = listOf(claim())
        val synced = BondEngine.synchronizeClaims(BondState(), claims)

        val result = BondEngine.synchronizeClaims(synced, claims)

        assertEquals(synced, result)
        assertEquals(2L, result.totalPoints)
    }

    @Test
    fun newClaimsAfterSync_addOnlyNewBond() {
        val first = claim(date = "2026-12-22", questId = "quest_a")
        val second = claim(date = "2026-12-23", questId = "quest_b")
        val synced = BondEngine.synchronizeClaims(BondState(), listOf(first))

        val result = BondEngine.synchronizeClaims(synced, listOf(first, second))

        assertEquals(4L, result.totalPoints)
        assertEquals(2, result.processedClaimKeys.size)
    }

    @Test
    fun unknownQuestIds_contributeAsClaims() {
        val result = BondEngine.synchronizeClaims(
            BondState(),
            listOf(claim(questId = "future_quest_id")),
        )

        assertEquals(2L, result.totalPoints)
        assertTrue("2026-12-23|future_quest_id" in result.processedClaimKeys)
    }

    @Test
    fun interactionClaimAndDailyReturn_combineAdditively() {
        val baseline = BondEngine.recordDailyVisit(BondState(), "2026-12-22")
        val nextVisit = BondEngine.recordDailyVisit(baseline, "2026-12-23")
        val afterInteraction = BondEngine.recordInteraction(nextVisit, "2026-12-23")
        val afterClaim = BondEngine.synchronizeClaims(afterInteraction, listOf(claim()))

        assertEquals(5L, afterClaim.totalPoints)
    }

    @Test
    fun levelLookupAndProgress_areCorrectAcrossThresholds() {
        val cases = listOf(
            Triple(0L, 1, 25L),
            Triple(24L, 1, 25L),
            Triple(25L, 2, 75L),
            Triple(74L, 2, 75L),
            Triple(75L, 3, 150L),
            Triple(149L, 3, 150L),
            Triple(150L, 4, 250L),
            Triple(249L, 4, 250L),
            Triple(250L, 5, null),
            Triple(999L, 5, null),
        )

        cases.forEach { (points, expectedLevel, expectedNext) ->
            val progress = BondEngine.progressFor(points)
            assertEquals(expectedLevel, progress.level)
            assertEquals(points, progress.totalPoints)
            assertEquals(expectedNext, progress.nextThreshold)
        }
    }

    @Test
    fun crossingThreshold_setsPendingMilestone() {
        val state = BondState(totalPoints = 24L)

        val result = BondEngine.synchronizeClaims(state, listOf(claim()))

        assertEquals(26L, result.totalPoints)
        assertEquals(2, result.pendingMilestoneLevel)
        assertEquals(2, BondEngine.progressFor(result.totalPoints).level)
    }

    @Test
    fun crossingMultipleThresholds_recordsHighestLevel() {
        val claims = (1..40).map { index ->
            claim(questId = "quest_$index")
        }

        val result = BondEngine.synchronizeClaims(BondState(), claims)

        assertEquals(80L, result.totalPoints)
        assertEquals(3, BondEngine.progressFor(result.totalPoints).level)
        assertEquals(3, result.pendingMilestoneLevel)
    }

    @Test
    fun nonMilestonePointChanges_leavePendingMilestoneUnchanged() {
        val state = BondState(
            totalPoints = 30L,
            pendingMilestoneLevel = 2,
        )

        val result = BondEngine.recordInteraction(state, "2026-12-23")

        assertEquals(31L, result.totalPoints)
        assertEquals(2, result.pendingMilestoneLevel)
    }

    @Test
    fun dismissMilestone_clearsOnlyPendingMilestone() {
        val state = BondState(totalPoints = 26L, pendingMilestoneLevel = 2)

        val dismissed = BondEngine.dismissMilestone(state)

        assertNull(dismissed.pendingMilestoneLevel)
        assertEquals(26L, dismissed.totalPoints)
        assertEquals(dismissed, BondEngine.dismissMilestone(dismissed))
    }

    @Test
    fun bondIgnoresQuestRewardXpAndRemainsSeparateFromProgression() {
        val result = BondEngine.synchronizeClaims(
            BondState(),
            listOf(claim(rewardXp = 9_999)),
        )
        val progress = BondEngine.progressFor(result.totalPoints)

        assertEquals(2L, result.totalPoints)
        assertEquals(1, progress.level)
        assertEquals(2L, progress.pointsIntoLevel)
        assertEquals(23L, progress.pointsForNextLevel)
    }

    @Test
    fun largePointInputs_areHandledWithoutOverflow() {
        val progress = BondEngine.progressFor(Long.MAX_VALUE)
        val state = BondState(totalPoints = Long.MAX_VALUE)

        val interacted = BondEngine.recordInteraction(state, "2026-12-23")
        val claimed = BondEngine.synchronizeClaims(interacted, listOf(claim()))

        assertEquals(5, progress.level)
        assertNull(progress.nextThreshold)
        assertEquals(0L, progress.pointsForNextLevel)
        assertEquals(Long.MAX_VALUE, interacted.totalPoints)
        assertEquals(Long.MAX_VALUE, claimed.totalPoints)
        assertEquals(1, claimed.processedClaimKeys.size)
    }
}
