package com.rune.companion.quests

import com.rune.companion.behavior.RuneBehaviorEventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestControllerTest {
    private val date = "2026-12-23"

    private fun completedCheckInState(): DailyQuestState {
        val fresh = DailyQuestEngine.ensureCurrentDay(
            state = DailyQuestState(),
            today = date,
            catalog = DailyQuestCatalog.quests,
        )
        return DailyQuestEngine.recordEvent(
            state = fresh,
            event = QuestEvent.APP_OPENED,
            today = date,
            catalog = DailyQuestCatalog.quests,
        )
    }

    private fun claim(
        state: DailyQuestState,
        questId: String,
        claimDate: String = date,
    ): ClaimOutcome = DailyQuestEngine.claim(
        state = state,
        questId = questId,
        today = claimDate,
        claimedAtEpochMillis = 1_000L,
        catalog = DailyQuestCatalog.quests,
    )

    @Test
    fun successfulClaimAndSave_emitsExactlyOneEvent() {
        val outcome = claim(completedCheckInState(), DailyQuestCatalog.DAILY_CHECK_IN_ID)

        assertEquals(ClaimResult.CLAIMED, outcome.result)
        val events = questClaimedBehaviorEvents(
            result = outcome.result,
            saved = true,
            date = date,
            questId = DailyQuestCatalog.DAILY_CHECK_IN_ID,
        )

        assertEquals(1, events.size)
        assertEquals(RuneBehaviorEventType.QuestClaimed, events.single().type)
        assertEquals(
            "quest-claimed:$date|${DailyQuestCatalog.DAILY_CHECK_IN_ID}",
            events.single().identity,
        )
    }

    @Test
    fun incompleteClaim_emitsNone() {
        val fresh = DailyQuestEngine.ensureCurrentDay(
            state = DailyQuestState(),
            today = date,
            catalog = DailyQuestCatalog.quests,
        )
        val outcome = claim(fresh, DailyQuestCatalog.VISIT_QUESTS_ID)

        assertEquals(ClaimResult.NOT_COMPLETE, outcome.result)
        assertTrue(
            questClaimedBehaviorEvents(
                result = outcome.result,
                saved = true,
                date = date,
                questId = DailyQuestCatalog.VISIT_QUESTS_ID,
            ).isEmpty(),
        )
    }

    @Test
    fun unknownQuest_emitsNone() {
        val outcome = claim(completedCheckInState(), "missing_quest")

        assertEquals(ClaimResult.NOT_COMPLETE, outcome.result)
        assertTrue(
            questClaimedBehaviorEvents(
                result = outcome.result,
                saved = true,
                date = date,
                questId = "missing_quest",
            ).isEmpty(),
        )
    }

    @Test
    fun duplicateClaim_emitsNone() {
        val first = claim(completedCheckInState(), DailyQuestCatalog.DAILY_CHECK_IN_ID)
        val second = claim(first.state, DailyQuestCatalog.DAILY_CHECK_IN_ID)

        assertEquals(ClaimResult.ALREADY_CLAIMED, second.result)
        assertTrue(
            questClaimedBehaviorEvents(
                result = second.result,
                saved = true,
                date = date,
                questId = DailyQuestCatalog.DAILY_CHECK_IN_ID,
            ).isEmpty(),
        )
    }

    @Test
    fun saveFailure_emitsNoneAndPreservesClaimSemantics_thenRetryEmitsOnce() {
        val outcome = claim(completedCheckInState(), DailyQuestCatalog.DAILY_CHECK_IN_ID)
        assertEquals(ClaimResult.CLAIMED, outcome.result)
        assertEquals(1, outcome.state.claims.size)

        assertTrue(
            questClaimedBehaviorEvents(
                result = outcome.result,
                saved = false,
                date = date,
                questId = DailyQuestCatalog.DAILY_CHECK_IN_ID,
            ).isEmpty(),
        )

        val retryEvents = questClaimedBehaviorEvents(
            result = outcome.result,
            saved = true,
            date = date,
            questId = DailyQuestCatalog.DAILY_CHECK_IN_ID,
        )
        assertEquals(1, retryEvents.size)
        assertEquals(
            "quest-claimed:$date|${DailyQuestCatalog.DAILY_CHECK_IN_ID}",
            retryEvents.single().identity,
        )
    }

    @Test
    fun differentQuestIdsAndDates_produceDistinctIdentities() {
        val sameDateOtherQuest = questClaimedBehaviorEvents(
            result = ClaimResult.CLAIMED,
            saved = true,
            date = date,
            questId = DailyQuestCatalog.VISIT_QUESTS_ID,
        ).single()
        val otherDateSameQuest = questClaimedBehaviorEvents(
            result = ClaimResult.CLAIMED,
            saved = true,
            date = "2026-12-24",
            questId = DailyQuestCatalog.DAILY_CHECK_IN_ID,
        ).single()

        assertEquals(
            "quest-claimed:$date|${DailyQuestCatalog.VISIT_QUESTS_ID}",
            sameDateOtherQuest.identity,
        )
        assertEquals(
            "quest-claimed:2026-12-24|${DailyQuestCatalog.DAILY_CHECK_IN_ID}",
            otherDateSameQuest.identity,
        )
        assertTrue(sameDateOtherQuest.identity != otherDateSameQuest.identity)
    }
}
