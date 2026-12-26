package com.rune.companion.bond

import com.rune.companion.behavior.RuneBehaviorEventType
import com.rune.companion.quests.DailyQuestCatalog
import com.rune.companion.quests.QuestClaimRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BondControllerTest {
    private fun claim(index: Int): QuestClaimRecord = QuestClaimRecord(
        date = "2026-12-23",
        questId = "quest_$index",
        rewardXp = 10,
        claimedAtEpochMillis = 1_000L + index,
    )

    private fun claims(count: Int): List<QuestClaimRecord> = (1..count).map(::claim)

    @Test
    fun newMilestoneFromClaims_emitsOnce() {
        val current = BondState()
        val updated = BondEngine.synchronizeClaims(current, claims(13))

        assertEquals(2, updated.pendingMilestoneLevel)
        val events = bondMilestoneBehaviorEvents(
            saved = true,
            previousPendingMilestoneLevel = current.pendingMilestoneLevel,
            newPendingMilestoneLevel = updated.pendingMilestoneLevel,
        )

        assertEquals(1, events.size)
        assertEquals(RuneBehaviorEventType.BondMilestone, events.single().type)
        assertEquals("bond-milestone:2", events.single().identity)
    }

    @Test
    fun newMilestoneFromInteraction_emitsOnce() {
        val current = BondState(totalPoints = 24L)
        val updated = BondEngine.recordInteraction(current, "2026-12-23")

        assertEquals(2, updated.pendingMilestoneLevel)
        val events = bondMilestoneBehaviorEvents(
            saved = true,
            previousPendingMilestoneLevel = current.pendingMilestoneLevel,
            newPendingMilestoneLevel = updated.pendingMilestoneLevel,
        )

        assertEquals(1, events.size)
        assertEquals("bond-milestone:2", events.single().identity)
    }

    @Test
    fun newMilestoneFromDailyVisit_emitsOnce() {
        val current = BondState(totalPoints = 24L, lastVisitDate = "2026-12-22")
        val updated = BondEngine.recordDailyVisit(current, "2026-12-23")

        assertEquals(2, updated.pendingMilestoneLevel)
        val events = bondMilestoneBehaviorEvents(
            saved = true,
            previousPendingMilestoneLevel = current.pendingMilestoneLevel,
            newPendingMilestoneLevel = updated.pendingMilestoneLevel,
        )

        assertEquals(1, events.size)
        assertEquals("bond-milestone:2", events.single().identity)
    }

    @Test
    fun firstDailyVisitBaseline_emitsNone() {
        val current = BondState()
        val updated = BondEngine.recordDailyVisit(current, "2026-12-23")

        assertNull(updated.pendingMilestoneLevel)
        assertTrue(
            bondMilestoneBehaviorEvents(
                saved = true,
                previousPendingMilestoneLevel = current.pendingMilestoneLevel,
                newPendingMilestoneLevel = updated.pendingMilestoneLevel,
            ).isEmpty(),
        )
    }

    @Test
    fun existingPendingMilestoneAndRepeatedRefresh_emitNone() {
        val emptied = BondEngine.synchronizeClaims(BondState(), claims(13))
        val repeated = BondEngine.synchronizeClaims(emptied, claims(13))

        assertEquals(2, repeated.pendingMilestoneLevel)
        assertTrue(
            bondMilestoneBehaviorEvents(
                saved = true,
                previousPendingMilestoneLevel = emptied.pendingMilestoneLevel,
                newPendingMilestoneLevel = repeated.pendingMilestoneLevel,
            ).isEmpty(),
        )
    }

    @Test
    fun dismissalAndRefreshAfterDismissal_emitNone() {
        val state = BondState(totalPoints = 26L, pendingMilestoneLevel = 2)
        val dismissed = BondEngine.dismissMilestone(state)

        assertNull(dismissed.pendingMilestoneLevel)
        assertTrue(
            bondMilestoneBehaviorEvents(
                saved = true,
                previousPendingMilestoneLevel = state.pendingMilestoneLevel,
                newPendingMilestoneLevel = dismissed.pendingMilestoneLevel,
            ).isEmpty(),
        )

        val refreshed = BondEngine.synchronizeClaims(dismissed, emptyList())
        assertTrue(
            bondMilestoneBehaviorEvents(
                saved = true,
                previousPendingMilestoneLevel = dismissed.pendingMilestoneLevel,
                newPendingMilestoneLevel = refreshed.pendingMilestoneLevel,
            ).isEmpty(),
        )
    }

    @Test
    fun nonMilestonePointAddition_emitsNone() {
        val current = BondState(totalPoints = 10L)
        val updated = BondEngine.recordInteraction(current, "2026-12-23")

        assertEquals(11L, updated.totalPoints)
        assertNull(updated.pendingMilestoneLevel)
        assertTrue(
            bondMilestoneBehaviorEvents(
                saved = true,
                previousPendingMilestoneLevel = current.pendingMilestoneLevel,
                newPendingMilestoneLevel = updated.pendingMilestoneLevel,
            ).isEmpty(),
        )
    }

    @Test
    fun saveFailure_emitsNone_andSuccessfulRetryEmitsOnce() {
        val current = BondState()
        val updated = BondEngine.synchronizeClaims(current, claims(13))

        assertTrue(
            bondMilestoneBehaviorEvents(
                saved = false,
                previousPendingMilestoneLevel = current.pendingMilestoneLevel,
                newPendingMilestoneLevel = updated.pendingMilestoneLevel,
            ).isEmpty(),
        )

        val retryEvents = bondMilestoneBehaviorEvents(
            saved = true,
            previousPendingMilestoneLevel = current.pendingMilestoneLevel,
            newPendingMilestoneLevel = updated.pendingMilestoneLevel,
        )
        assertEquals(1, retryEvents.size)
        assertEquals("bond-milestone:2", retryEvents.single().identity)
    }

    @Test
    fun multipleCrossedThresholds_emitOnlyHighestMilestone() {
        val current = BondState()
        val updated = BondEngine.synchronizeClaims(current, claims(80))

        assertEquals(4, updated.pendingMilestoneLevel)
        val events = bondMilestoneBehaviorEvents(
            saved = true,
            previousPendingMilestoneLevel = current.pendingMilestoneLevel,
            newPendingMilestoneLevel = updated.pendingMilestoneLevel,
        )

        assertEquals(1, events.size)
        assertEquals("bond-milestone:4", events.single().identity)
    }

    @Test
    fun reloadWithExistingPendingMilestone_remainsSilent() {
        val state = BondState(
            totalPoints = 26L,
            processedClaimKeys = claims(13).map { "${it.date}|${it.questId}" }.toSet(),
            pendingMilestoneLevel = 2,
        )
        val reloaded = BondEngine.synchronizeClaims(state, claims(13))

        assertEquals(state, reloaded)
        assertTrue(
            bondMilestoneBehaviorEvents(
                saved = true,
                previousPendingMilestoneLevel = state.pendingMilestoneLevel,
                newPendingMilestoneLevel = reloaded.pendingMilestoneLevel,
            ).isEmpty(),
        )
    }

    @Test
    fun differentMilestoneLevels_haveDistinctIdentities() {
        val levelTwo = bondMilestoneBehaviorEvents(
            saved = true,
            previousPendingMilestoneLevel = null,
            newPendingMilestoneLevel = 2,
        ).single()
        val levelThree = bondMilestoneBehaviorEvents(
            saved = true,
            previousPendingMilestoneLevel = 2,
            newPendingMilestoneLevel = 3,
        ).single()

        assertEquals("bond-milestone:2", levelTwo.identity)
        assertEquals("bond-milestone:3", levelThree.identity)
        assertTrue(levelTwo.identity != levelThree.identity)
    }

    @Test
    fun realDefaultCatalogClaim_doesNotCreateMilestoneAtLevelOne() {
        val current = BondState()
        val claim = QuestClaimRecord(
            date = "2026-12-23",
            questId = DailyQuestCatalog.DAILY_CHECK_IN_ID,
            rewardXp = 10,
            claimedAtEpochMillis = 1_000L,
        )
        val updated = BondEngine.synchronizeClaims(current, listOf(claim))

        assertEquals(2L, updated.totalPoints)
        assertNull(updated.pendingMilestoneLevel)
        assertTrue(
            bondMilestoneBehaviorEvents(true, null, updated.pendingMilestoneLevel).isEmpty(),
        )
    }
}
