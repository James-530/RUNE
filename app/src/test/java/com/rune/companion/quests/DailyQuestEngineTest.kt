package com.rune.companion.quests

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyQuestEngineTest {
    private val catalog = DailyQuestCatalog.quests
    private val dayOne = "2026-12-22"
    private val dayTwo = "2026-12-23"

    private fun freshState(date: String = dayTwo): DailyQuestState =
        DailyQuestEngine.ensureCurrentDay(DailyQuestState(), date, catalog)

    private fun item(state: DailyQuestState, questId: String): DailyQuestItem =
        DailyQuestEngine.items(state, catalog).first { it.definition.id == questId }

    @Test
    fun freshDay_startsAllQuestsIncompleteAndUnclaimed() {
        val state = freshState()

        assertEquals(dayTwo, state.activeDate)
        val items = DailyQuestEngine.items(state, catalog)
        assertEquals(3, items.size)
        assertTrue(items.all { it.progress == 0 && !it.completed && !it.claimed })
        assertTrue(state.claims.isEmpty())
    }

    @Test
    fun recordEvent_incrementsOnlyMatchingQuestAndCapsAtTarget() {
        val afterOpen = DailyQuestEngine.recordEvent(
            freshState(),
            QuestEvent.APP_OPENED,
            dayTwo,
            catalog,
        )

        val checkIn = item(afterOpen, DailyQuestCatalog.DAILY_CHECK_IN_ID)
        assertEquals(1, checkIn.progress)
        assertTrue(checkIn.completed)
        assertFalse(checkIn.claimed)

        val visitBoard = item(afterOpen, DailyQuestCatalog.VISIT_QUESTS_ID)
        assertEquals(0, visitBoard.progress)
        assertFalse(visitBoard.completed)

        val repeatedOpen = DailyQuestEngine.recordEvent(
            afterOpen,
            QuestEvent.APP_OPENED,
            dayTwo,
            catalog,
        )
        assertEquals(afterOpen, repeatedOpen)
    }

    @Test
    fun recordEvent_supportsMultiStepTarget() {
        val twoStepCatalog = listOf(
            DailyQuestDefinition(
                id = "two_step",
                event = QuestEvent.APP_OPENED,
                target = 2,
                rewardXp = 5,
            ),
        )
        var state = DailyQuestEngine.ensureCurrentDay(DailyQuestState(), dayTwo, twoStepCatalog)

        state = DailyQuestEngine.recordEvent(state, QuestEvent.APP_OPENED, dayTwo, twoStepCatalog)
        assertEquals(1, state.progressByQuestId["two_step"])
        assertFalse(DailyQuestEngine.items(state, twoStepCatalog).single().completed)

        state = DailyQuestEngine.recordEvent(state, QuestEvent.APP_OPENED, dayTwo, twoStepCatalog)
        assertEquals(2, state.progressByQuestId["two_step"])
        assertTrue(DailyQuestEngine.items(state, twoStepCatalog).single().completed)

        val capped = DailyQuestEngine.recordEvent(state, QuestEvent.APP_OPENED, dayTwo, twoStepCatalog)
        assertEquals(state, capped)
    }

    @Test
    fun completingQuest_doesNotAutomaticallyClaimReward() {
        val completed = DailyQuestEngine.recordEvent(
            freshState(),
            QuestEvent.APP_OPENED,
            dayTwo,
            catalog,
        )

        val checkIn = item(completed, DailyQuestCatalog.DAILY_CHECK_IN_ID)
        assertTrue(checkIn.completed)
        assertFalse(checkIn.claimed)
        assertTrue(completed.claims.isEmpty())
    }

    @Test
    fun claim_incompleteQuest_isRejected() {
        val state = freshState()

        val outcome = DailyQuestEngine.claim(
            state = state,
            questId = DailyQuestCatalog.DAILY_CHECK_IN_ID,
            today = dayTwo,
            claimedAtEpochMillis = 1_000L,
            catalog = catalog,
        )

        assertEquals(ClaimResult.NOT_COMPLETE, outcome.result)
        assertTrue(outcome.state.claims.isEmpty())
        assertFalse(item(outcome.state, DailyQuestCatalog.DAILY_CHECK_IN_ID).claimed)
    }

    @Test
    fun claim_completedQuest_recordsRewardOnce() {
        val completed = DailyQuestEngine.recordEvent(
            freshState(),
            QuestEvent.APP_OPENED,
            dayTwo,
            catalog,
        )

        val outcome = DailyQuestEngine.claim(
            state = completed,
            questId = DailyQuestCatalog.DAILY_CHECK_IN_ID,
            today = dayTwo,
            claimedAtEpochMillis = 123_456L,
            catalog = catalog,
        )

        assertEquals(ClaimResult.CLAIMED, outcome.result)
        val claimedItem = item(outcome.state, DailyQuestCatalog.DAILY_CHECK_IN_ID)
        assertTrue(claimedItem.completed)
        assertTrue(claimedItem.claimed)
        assertEquals(1, outcome.state.claims.size)

        val record = outcome.state.claims.single()
        assertEquals(dayTwo, record.date)
        assertEquals(DailyQuestCatalog.DAILY_CHECK_IN_ID, record.questId)
        assertEquals(10, record.rewardXp)
        assertEquals(123_456L, record.claimedAtEpochMillis)
    }

    @Test
    fun claim_twice_isRejectedAndDoesNotDuplicateReward() {
        val completed = DailyQuestEngine.recordEvent(
            freshState(),
            QuestEvent.APP_OPENED,
            dayTwo,
            catalog,
        )
        val firstClaim = DailyQuestEngine.claim(
            completed,
            DailyQuestCatalog.DAILY_CHECK_IN_ID,
            dayTwo,
            1_000L,
            catalog,
        )

        val secondClaim = DailyQuestEngine.claim(
            firstClaim.state,
            DailyQuestCatalog.DAILY_CHECK_IN_ID,
            dayTwo,
            2_000L,
            catalog,
        )

        assertEquals(ClaimResult.ALREADY_CLAIMED, secondClaim.result)
        assertEquals(firstClaim.state, secondClaim.state)
        assertEquals(1, secondClaim.state.claims.size)
    }

    @Test
    fun multipleQuests_claimIndependentlyWithOwnRewards() {
        var state = freshState()
        state = DailyQuestEngine.recordEvent(state, QuestEvent.APP_OPENED, dayTwo, catalog)
        state = DailyQuestEngine.recordEvent(state, QuestEvent.QUICK_BALL_ACTIVE, dayTwo, catalog)
        state = DailyQuestEngine.claim(
            state,
            DailyQuestCatalog.DAILY_CHECK_IN_ID,
            dayTwo,
            1_000L,
            catalog,
        ).state
        state = DailyQuestEngine.claim(
            state,
            DailyQuestCatalog.QUICK_BALL_READY_ID,
            dayTwo,
            2_000L,
            catalog,
        ).state

        assertEquals(2, state.claims.size)
        assertEquals(
            10,
            state.claims.first { it.questId == DailyQuestCatalog.DAILY_CHECK_IN_ID }.rewardXp,
        )
        assertEquals(
            15,
            state.claims.first { it.questId == DailyQuestCatalog.QUICK_BALL_READY_ID }.rewardXp,
        )
        assertTrue(item(state, DailyQuestCatalog.DAILY_CHECK_IN_ID).claimed)
        assertFalse(item(state, DailyQuestCatalog.VISIT_QUESTS_ID).claimed)
    }

    @Test
    fun dateChange_resetsProgressButKeepsClaims() {
        var dayOneState = freshState(dayOne)
        dayOneState = DailyQuestEngine.recordEvent(dayOneState, QuestEvent.APP_OPENED, dayOne, catalog)
        dayOneState = DailyQuestEngine.claim(
            dayOneState,
            DailyQuestCatalog.DAILY_CHECK_IN_ID,
            dayOne,
            1_000L,
            catalog,
        ).state
        dayOneState = DailyQuestEngine.recordEvent(dayOneState, QuestEvent.QUESTS_OPENED, dayOne, catalog)

        val dayTwoState = DailyQuestEngine.ensureCurrentDay(dayOneState, dayTwo, catalog)

        assertEquals(dayTwo, dayTwoState.activeDate)
        val items = DailyQuestEngine.items(dayTwoState, catalog)
        assertTrue(items.all { it.progress == 0 && !it.completed && !it.claimed })
        assertEquals(dayOneState.claims, dayTwoState.claims)
    }

    @Test
    fun sameDate_keepsExistingProgress() {
        val progressed = DailyQuestEngine.recordEvent(
            freshState(),
            QuestEvent.QUESTS_OPENED,
            dayTwo,
            catalog,
        )

        val refreshed = DailyQuestEngine.ensureCurrentDay(progressed, dayTwo, catalog)

        assertEquals(progressed, refreshed)
        assertEquals(1, item(refreshed, DailyQuestCatalog.VISIT_QUESTS_ID).progress)
    }

    @Test
    fun returningToPreviouslyClaimedDate_keepsClaimAndBlocksDuplicate() {
        var dayOneState = freshState(dayOne)
        dayOneState = DailyQuestEngine.recordEvent(dayOneState, QuestEvent.APP_OPENED, dayOne, catalog)
        dayOneState = DailyQuestEngine.claim(
            dayOneState,
            DailyQuestCatalog.DAILY_CHECK_IN_ID,
            dayOne,
            1_000L,
            catalog,
        ).state
        val dayTwoState = DailyQuestEngine.ensureCurrentDay(dayOneState, dayTwo, catalog)

        val backOnDayOne = DailyQuestEngine.ensureCurrentDay(dayTwoState, dayOne, catalog)
        val checkIn = item(backOnDayOne, DailyQuestCatalog.DAILY_CHECK_IN_ID)
        assertTrue(checkIn.completed)
        assertTrue(checkIn.claimed)
        assertEquals(1, checkIn.progress)

        val retry = DailyQuestEngine.claim(
            backOnDayOne,
            DailyQuestCatalog.DAILY_CHECK_IN_ID,
            dayOne,
            2_000L,
            catalog,
        )
        assertEquals(ClaimResult.ALREADY_CLAIMED, retry.result)
        assertEquals(1, retry.state.claims.size)
    }

    @Test
    fun eventOnPreviousDayState_rollsOverBeforeApplying() {
        val oldState = freshState(dayOne)

        val updated = DailyQuestEngine.recordEvent(
            oldState,
            QuestEvent.QUESTS_OPENED,
            dayTwo,
            catalog,
        )

        assertEquals(dayTwo, updated.activeDate)
        assertEquals(0, item(updated, DailyQuestCatalog.DAILY_CHECK_IN_ID).progress)
        assertEquals(1, item(updated, DailyQuestCatalog.VISIT_QUESTS_ID).progress)
    }

    @Test
    fun claimOnPreviousDayState_rollsOverAndRejectsIncompleteQuest() {
        val dayOneCompleted = DailyQuestEngine.recordEvent(
            freshState(dayOne),
            QuestEvent.APP_OPENED,
            dayOne,
            catalog,
        )

        val outcome = DailyQuestEngine.claim(
            state = dayOneCompleted,
            questId = DailyQuestCatalog.DAILY_CHECK_IN_ID,
            today = dayTwo,
            claimedAtEpochMillis = 1_000L,
            catalog = catalog,
        )

        assertEquals(ClaimResult.NOT_COMPLETE, outcome.result)
        assertEquals(dayTwo, outcome.state.activeDate)
        assertTrue(outcome.state.claims.isEmpty())
    }
}
