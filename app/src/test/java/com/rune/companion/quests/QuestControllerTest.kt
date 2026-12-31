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
    fun completingDailyActivity_emitsOneBehaviorEvent() {
        val before = DailyQuestEngine.ensureCurrentDay(
            state = DailyQuestState(),
            today = date,
            catalog = DailyQuestCatalog.quests,
        )
        val after = DailyQuestEngine.recordEvent(
            state = before,
            event = QuestEvent.APP_OPENED,
            today = date,
            catalog = DailyQuestCatalog.quests,
        )

        val events = dailyActivityCompletedBehaviorEvents(
            saved = true,
            date = date,
            event = QuestEvent.APP_OPENED,
            previousState = before,
            updatedState = after,
            catalog = DailyQuestCatalog.quests,
        )

        assertEquals(1, events.size)
        assertEquals(RuneBehaviorEventType.DailyActivityCompleted, events.single().type)
        assertEquals(
            "daily-completed:$date|${DailyQuestCatalog.DAILY_CHECK_IN_ID}",
            events.single().identity,
        )
    }

    @Test
    fun repeatedCompletionSaveFailureAndIncompleteProgress_emitNone() {
        val before = DailyQuestEngine.ensureCurrentDay(
            state = DailyQuestState(),
            today = date,
            catalog = DailyQuestCatalog.quests,
        )
        val after = DailyQuestEngine.recordEvent(
            state = before,
            event = QuestEvent.APP_OPENED,
            today = date,
            catalog = DailyQuestCatalog.quests,
        )

        assertTrue(
            dailyActivityCompletedBehaviorEvents(
                saved = false,
                date = date,
                event = QuestEvent.APP_OPENED,
                previousState = before,
                updatedState = after,
                catalog = DailyQuestCatalog.quests,
            ).isEmpty(),
        )
        assertTrue(
            dailyActivityCompletedBehaviorEvents(
                saved = true,
                date = date,
                event = QuestEvent.APP_OPENED,
                previousState = after,
                updatedState = after,
                catalog = DailyQuestCatalog.quests,
            ).isEmpty(),
        )

        val multiStepCatalog = listOf(
            DailyQuestDefinition(
                id = "two_steps",
                event = QuestEvent.APP_OPENED,
                target = 2,
                rewardXp = 10,
            ),
        )
        val fresh = DailyQuestState(activeDate = date, progressByQuestId = mapOf("two_steps" to 0))
        val half = DailyQuestState(activeDate = date, progressByQuestId = mapOf("two_steps" to 1))
        assertTrue(
            dailyActivityCompletedBehaviorEvents(
                saved = true,
                date = date,
                event = QuestEvent.APP_OPENED,
                previousState = fresh,
                updatedState = half,
                catalog = multiStepCatalog,
            ).isEmpty(),
        )
    }

    @Test
    fun dayRolloverCompletion_emitsEventUsingFreshDayProgress() {
        val previousDay = DailyQuestState(
            activeDate = "2026-12-22",
            progressByQuestId = mapOf(DailyQuestCatalog.DAILY_CHECK_IN_ID to 1),
        )
        val before = DailyQuestEngine.ensureCurrentDay(
            state = previousDay,
            today = date,
            catalog = DailyQuestCatalog.quests,
        )
        val after = DailyQuestEngine.recordEvent(
            state = before,
            event = QuestEvent.APP_OPENED,
            today = date,
            catalog = DailyQuestCatalog.quests,
        )

        val events = dailyActivityCompletedBehaviorEvents(
            saved = true,
            date = date,
            event = QuestEvent.APP_OPENED,
            previousState = previousDay,
            updatedState = after,
            catalog = DailyQuestCatalog.quests,
        )

        assertEquals(1, events.size)
        assertEquals(
            "daily-completed:$date|${DailyQuestCatalog.DAILY_CHECK_IN_ID}",
            events.single().identity,
        )
    }

    @Test
    fun allDailyQuestsClaimed_emitsSpecialCelebrationEvent() {
        val events = questClaimedBehaviorEvents(
            result = ClaimResult.CLAIMED,
            saved = true,
            date = date,
            questId = DailyQuestCatalog.QUICK_BALL_READY_ID,
            allDailyQuestsClaimed = true,
        )

        assertEquals(1, events.size)
        assertEquals(RuneBehaviorEventType.AllDailyQuestsCompleted, events.single().type)
        assertEquals("all-daily-quests-completed:$date", events.single().identity)
    }

    @Test
    fun incompleteDailyQuestClaim_doesNotEmitAllDailyEvent() {
        assertTrue(
            questClaimedBehaviorEvents(
                result = ClaimResult.ALREADY_CLAIMED,
                saved = true,
                date = date,
                questId = DailyQuestCatalog.QUICK_BALL_READY_ID,
                allDailyQuestsClaimed = true,
            ).isEmpty(),
        )
        assertTrue(
            questClaimedBehaviorEvents(
                result = ClaimResult.CLAIMED,
                saved = false,
                date = date,
                questId = DailyQuestCatalog.QUICK_BALL_READY_ID,
                allDailyQuestsClaimed = true,
            ).isEmpty(),
        )
    }

    @Test
    fun partialQuestProgress_emitsCuriousProgressEvent() {
        val multiStepCatalog = listOf(
            DailyQuestDefinition(
                id = "two_steps",
                event = QuestEvent.APP_OPENED,
                target = 2,
                rewardXp = 10,
            ),
        )
        val before = DailyQuestEngine.ensureCurrentDay(
            state = DailyQuestState(),
            today = date,
            catalog = multiStepCatalog,
        )
        val half = DailyQuestEngine.recordEvent(
            state = before,
            event = QuestEvent.APP_OPENED,
            today = date,
            catalog = multiStepCatalog,
        )

        val events = questProgressBehaviorEvents(
            saved = true,
            date = date,
            event = QuestEvent.APP_OPENED,
            previousState = before,
            updatedState = half,
            catalog = multiStepCatalog,
        )

        assertEquals(1, events.size)
        assertEquals(RuneBehaviorEventType.QuestProgress, events.single().type)
        assertEquals("quest-progress:$date|two_steps|1", events.single().identity)
    }

    @Test
    fun completedOrUnchangedOrUnsavedProgress_emitsNoProgressEvent() {
        val multiStepCatalog = listOf(
            DailyQuestDefinition(
                id = "two_steps",
                event = QuestEvent.APP_OPENED,
                target = 2,
                rewardXp = 10,
            ),
        )
        val fresh = DailyQuestEngine.ensureCurrentDay(DailyQuestState(), date, multiStepCatalog)
        val half = DailyQuestEngine.recordEvent(fresh, QuestEvent.APP_OPENED, date, multiStepCatalog)
        val complete = DailyQuestEngine.recordEvent(half, QuestEvent.APP_OPENED, date, multiStepCatalog)

        assertTrue(
            questProgressBehaviorEvents(
                saved = true,
                date = date,
                event = QuestEvent.APP_OPENED,
                previousState = half,
                updatedState = complete,
                catalog = multiStepCatalog,
            ).isEmpty(),
        )
        assertTrue(
            questProgressBehaviorEvents(
                saved = true,
                date = date,
                event = QuestEvent.APP_OPENED,
                previousState = fresh,
                updatedState = fresh,
                catalog = multiStepCatalog,
            ).isEmpty(),
        )
        assertTrue(
            questProgressBehaviorEvents(
                saved = false,
                date = date,
                event = QuestEvent.APP_OPENED,
                previousState = fresh,
                updatedState = half,
                catalog = multiStepCatalog,
            ).isEmpty(),
        )
    }

    @Test
    fun questProgressionArchiveRecordsAllCompletedMilestoneOnlyOnTransition() {
        val catalog = DailyQuestCatalog.quests
        val fresh = DailyQuestEngine.ensureCurrentDay(DailyQuestState(), date, catalog)
        val partial = DailyQuestEngine.recordEvent(fresh, QuestEvent.APP_OPENED, date, catalog)
        assertTrue(
            questProgressionArchiveMemories(
                saved = true,
                date = date,
                previousState = fresh,
                updatedState = partial,
                catalog = catalog,
                recordedAtEpochMillis = 1L,
            ).isEmpty(),
        )

        val allCompleted = DailyQuestEngine.recordEvent(partial, QuestEvent.QUESTS_OPENED, date, catalog)
            .let { DailyQuestEngine.recordEvent(it, QuestEvent.QUICK_BALL_ACTIVE, date, catalog) }
        val memories = questProgressionArchiveMemories(
            saved = true,
            date = date,
            previousState = partial,
            updatedState = allCompleted,
            catalog = catalog,
            recordedAtEpochMillis = 2L,
        )
        assertEquals(1, memories.size)
        assertEquals("quest_milestone|$date", memories.single().id)
        assertEquals("All daily quests completed", memories.single().milestone)

        assertTrue(
            questProgressionArchiveMemories(
                saved = true,
                date = date,
                previousState = allCompleted,
                updatedState = allCompleted,
                catalog = catalog,
                recordedAtEpochMillis = 3L,
            ).isEmpty(),
        )
        assertTrue(
            questProgressionArchiveMemories(
                saved = false,
                date = date,
                previousState = partial,
                updatedState = allCompleted,
                catalog = catalog,
                recordedAtEpochMillis = 4L,
            ).isEmpty(),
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
