package com.rune.companion.quests

import com.rune.companion.bond.BondCatalog
import com.rune.companion.bond.BondEngine
import com.rune.companion.bond.BondState
import com.rune.companion.progression.ProgressionEngine
import com.rune.companion.progression.ProgressionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestPresentationTest {
    private val date = "2026-12-31"
    private val catalog = DailyQuestCatalog.quests

    private fun freshState(): DailyQuestState =
        DailyQuestEngine.ensureCurrentDay(DailyQuestState(), date, catalog)

    private fun completedDefaultState(): DailyQuestState {
        var state = freshState()
        state = DailyQuestEngine.recordEvent(state, QuestEvent.APP_OPENED, date, catalog)
        state = DailyQuestEngine.recordEvent(state, QuestEvent.QUESTS_OPENED, date, catalog)
        state = DailyQuestEngine.recordEvent(state, QuestEvent.QUICK_BALL_ACTIVE, date, catalog)
        return state
    }

    private fun claim(state: DailyQuestState, questId: String, at: Long = 1_000L): DailyQuestState =
        DailyQuestEngine.claim(
            state = state,
            questId = questId,
            today = date,
            claimedAtEpochMillis = at,
            catalog = catalog,
        ).state

    @Test
    fun presentationDistinguishesEveryQuestStatusAndExposesRewards() {
        val fresh = QuestPresentationEngine.build(freshState(), catalog)
        assertTrue(fresh.items.all { it.status == QuestPresentationStatus.NOT_STARTED })
        assertTrue(fresh.items.all { !it.completed && !it.claimed })
        assertTrue(fresh.items.all { it.rewardBond == BondCatalog.CLAIM_POINTS })

        val completed = QuestPresentationEngine.build(completedDefaultState(), catalog)
        assertTrue(completed.items.all { it.status == QuestPresentationStatus.REWARD_READY })
        assertEquals(10, completed.items.first { it.quest.definition.id == DailyQuestCatalog.DAILY_CHECK_IN_ID }.rewardXp)
        assertEquals(15, completed.items.first { it.quest.definition.id == DailyQuestCatalog.QUICK_BALL_READY_ID }.rewardXp)

        val claimed = QuestPresentationEngine.build(
            claim(completedDefaultState(), DailyQuestCatalog.DAILY_CHECK_IN_ID),
            catalog,
        )
        val checkIn = claimed.items.first { it.quest.definition.id == DailyQuestCatalog.DAILY_CHECK_IN_ID }
        assertEquals(QuestPresentationStatus.CLAIMED, checkIn.status)
        assertTrue(checkIn.claimed)
        assertEquals(1f, checkIn.progressFraction, 0.0001f)
        val visit = claimed.items.first { it.quest.definition.id == DailyQuestCatalog.VISIT_QUESTS_ID }
        assertEquals(QuestPresentationStatus.REWARD_READY, visit.status)
    }

    @Test
    fun multiStepQuestReportsInProgressStateUntilTargetIsReached() {
        val multiCatalog = listOf(
            DailyQuestDefinition(
                id = "two_steps",
                event = QuestEvent.APP_OPENED,
                target = 2,
                rewardXp = 20,
            ),
        )
        val initial = DailyQuestEngine.ensureCurrentDay(DailyQuestState(), date, multiCatalog)
        val half = DailyQuestEngine.recordEvent(initial, QuestEvent.APP_OPENED, date, multiCatalog)
        val inProgress = QuestPresentationEngine.build(half, multiCatalog).items.single()
        assertEquals(QuestPresentationStatus.IN_PROGRESS, inProgress.status)
        assertEquals(1, inProgress.progress)
        assertEquals(0.5f, inProgress.progressFraction, 0.0001f)
        assertFalse(inProgress.completed)

        val done = DailyQuestEngine.recordEvent(half, QuestEvent.APP_OPENED, date, multiCatalog)
        val ready = QuestPresentationEngine.build(done, multiCatalog).items.single()
        assertEquals(QuestPresentationStatus.REWARD_READY, ready.status)
        assertTrue(ready.completed)
    }

    @Test
    fun overviewTracksDailyProgressAndUniqueQuestXp() {
        val completed = completedDefaultState()
        val readyOverview = QuestPresentationEngine.build(completed, catalog).overview
        assertEquals(3, readyOverview.totalCount)
        assertEquals(3, readyOverview.completedCount)
        assertEquals(0, readyOverview.claimedCount)
        assertEquals(3, readyOverview.rewardReadyCount)
        assertEquals(0, readyOverview.remainingCount)
        assertEquals(3, readyOverview.unclaimedCount)
        assertTrue(readyOverview.allDailyQuestsCompleted)
        assertFalse(readyOverview.allDailyQuestsClaimed)
        assertEquals(0L, readyOverview.totalXpEarnedFromQuests)

        var claimed = completed
        claimed = claim(claimed, DailyQuestCatalog.DAILY_CHECK_IN_ID, at = 1_000L)
        claimed = claim(claimed, DailyQuestCatalog.VISIT_QUESTS_ID, at = 2_000L)
        claimed = claim(claimed, DailyQuestCatalog.QUICK_BALL_READY_ID, at = 3_000L)
        val overview = QuestPresentationEngine.build(claimed, catalog).overview

        assertEquals(3, overview.claimedCount)
        assertEquals(0, overview.rewardReadyCount)
        assertEquals(0, overview.unclaimedCount)
        assertTrue(overview.allDailyQuestsCompleted)
        assertTrue(overview.allDailyQuestsClaimed)
        assertEquals(35L, overview.xpEarnedToday)
        assertEquals(35L, overview.totalXpEarnedFromQuests)
        assertEquals(1f, overview.completionFraction, 0.0001f)

        val previousDate = "2026-12-30"
        val previousDayCompleted = DailyQuestEngine.recordEvent(
            DailyQuestEngine.ensureCurrentDay(DailyQuestState(), previousDate, catalog),
            QuestEvent.APP_OPENED,
            previousDate,
            catalog,
        )
        val previousDay = DailyQuestEngine.claim(
            state = previousDayCompleted,
            questId = DailyQuestCatalog.DAILY_CHECK_IN_ID,
            today = previousDate,
            claimedAtEpochMillis = 500L,
            catalog = catalog,
        ).state
        var withHistory = claimed.copy(claims = claimed.claims + previousDay.claims)
        withHistory = withHistory.copy(claims = withHistory.claims + withHistory.claims.first())
        val withHistoryOverview = QuestPresentationEngine.build(withHistory, catalog).overview
        assertEquals(35L, withHistoryOverview.xpEarnedToday)
        assertEquals(45L, withHistoryOverview.totalXpEarnedFromQuests)
    }

    @Test
    fun claimConfirmationReportsRewardsMultipleClaimsAndDailyCompletion() {
        var state = completedDefaultState()
        state = claim(state, DailyQuestCatalog.DAILY_CHECK_IN_ID, at = 1_000L)
        val firstPresentation = QuestPresentationEngine.build(state, catalog)
        val first = QuestPresentationEngine.claimConfirmation(
            result = ClaimResult.CLAIMED,
            questId = DailyQuestCatalog.DAILY_CHECK_IN_ID,
            presentation = firstPresentation,
        )
        assertEquals(10, first?.rewardXp)
        assertEquals(BondCatalog.CLAIM_POINTS, first?.rewardBond)
        assertEquals(1, first?.claimedCountToday)
        assertEquals(3, first?.totalQuestsToday)
        assertFalse(first?.multipleClaimsToday ?: true)
        assertFalse(first?.allDailyQuestsClaimed ?: true)

        state = claim(state, DailyQuestCatalog.VISIT_QUESTS_ID, at = 2_000L)
        val secondPresentation = QuestPresentationEngine.build(state, catalog)
        val second = QuestPresentationEngine.claimConfirmation(
            result = ClaimResult.CLAIMED,
            questId = DailyQuestCatalog.VISIT_QUESTS_ID,
            presentation = secondPresentation,
        )
        assertTrue(second?.multipleClaimsToday ?: false)
        assertFalse(second?.allDailyQuestsClaimed ?: true)
        assertEquals(2, second?.claimedCountToday)

        state = claim(state, DailyQuestCatalog.QUICK_BALL_READY_ID, at = 3_000L)
        val finalPresentation = QuestPresentationEngine.build(state, catalog)
        val finalConfirmation = QuestPresentationEngine.claimConfirmation(
            result = ClaimResult.CLAIMED,
            questId = DailyQuestCatalog.QUICK_BALL_READY_ID,
            presentation = finalPresentation,
        )
        assertTrue(finalConfirmation?.allDailyQuestsClaimed ?: false)
        assertTrue(finalConfirmation?.multipleClaimsToday ?: false)
        assertEquals(15, finalConfirmation?.rewardXp)
        assertEquals(3, finalConfirmation?.claimedCountToday)
    }

    @Test
    fun claimConfirmationIsNullWithoutASuccessfulClaim() {
        val presentation = QuestPresentationEngine.build(completedDefaultState(), catalog)
        assertNull(
            QuestPresentationEngine.claimConfirmation(
                result = ClaimResult.NOT_COMPLETE,
                questId = DailyQuestCatalog.DAILY_CHECK_IN_ID,
                presentation = presentation,
            ),
        )
        assertNull(
            QuestPresentationEngine.claimConfirmation(
                result = ClaimResult.ALREADY_CLAIMED,
                questId = DailyQuestCatalog.DAILY_CHECK_IN_ID,
                presentation = presentation,
            ),
        )
        assertNull(
            QuestPresentationEngine.claimConfirmation(
                result = ClaimResult.CLAIMED,
                questId = "missing_quest",
                presentation = presentation,
            ),
        )
    }

    @Test
    fun duplicateClaimsGrantXpAndBondOnceWithoutChangingThresholds() {
        val claimRecord = QuestClaimRecord(
            date = date,
            questId = DailyQuestCatalog.DAILY_CHECK_IN_ID,
            rewardXp = 10,
            claimedAtEpochMillis = 1_000L,
        )
        val duplicateClaims = listOf(claimRecord, claimRecord.copy(claimedAtEpochMillis = 2_000L))

        val progression = ProgressionEngine.syncClaims(ProgressionState(), duplicateClaims)
        assertEquals(10L, progression.state.totalXp)
        assertEquals(setOf("$date|${DailyQuestCatalog.DAILY_CHECK_IN_ID}"), progression.state.processedClaimKeys)
        val progressionAgain = ProgressionEngine.syncClaims(progression.state, duplicateClaims)
        assertEquals(progression.state, progressionAgain.state)
        assertNull(progressionAgain.newLevelUp)

        val bond = BondEngine.synchronizeClaims(BondState(), duplicateClaims)
        assertEquals(BondCatalog.CLAIM_POINTS, bond.totalPoints)
        assertEquals(setOf("$date|${DailyQuestCatalog.DAILY_CHECK_IN_ID}"), bond.processedClaimKeys)
        val bondAgain = BondEngine.synchronizeClaims(bond, duplicateClaims)
        assertEquals(bond, bondAgain)
        assertEquals(BondCatalog.CLAIM_POINTS, QuestPresentationEngine.bondRewardPerClaim)
        assertEquals(100L, ProgressionEngine.XP_PER_LEVEL_STEP)
        assertEquals(listOf(0L, 25L, 75L, 150L, 250L), BondCatalog.levels.map { it.threshold })
    }

    @Test
    fun duplicateClaimRejectionPreservesStateAndRewardTotals() {
        val completed = completedDefaultState()
        val first = DailyQuestEngine.claim(
            completed,
            DailyQuestCatalog.DAILY_CHECK_IN_ID,
            date,
            1_000L,
            catalog,
        )
        val second = DailyQuestEngine.claim(
            first.state,
            DailyQuestCatalog.DAILY_CHECK_IN_ID,
            date,
            2_000L,
            catalog,
        )

        assertEquals(ClaimResult.CLAIMED, first.result)
        assertEquals(ClaimResult.ALREADY_CLAIMED, second.result)
        assertEquals(first.state, second.state)
        assertEquals(1, second.state.claims.size)
        assertEquals(
            10L,
            QuestPresentationEngine.build(second.state, catalog).overview.totalXpEarnedFromQuests,
        )
    }
}
