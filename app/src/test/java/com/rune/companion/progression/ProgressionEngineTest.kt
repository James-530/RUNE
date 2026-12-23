package com.rune.companion.progression

import com.rune.companion.quests.QuestClaimRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionEngineTest {
    private fun claim(
        date: String = "2026-12-23",
        questId: String = "daily_check_in",
        rewardXp: Int = 10,
        claimedAtEpochMillis: Long = 1_000L,
    ) = QuestClaimRecord(
        date = date,
        questId = questId,
        rewardXp = rewardXp,
        claimedAtEpochMillis = claimedAtEpochMillis,
    )

    private fun assertLevelProgress(
        totalXp: Long,
        expectedLevel: Int,
        expectedIntoLevel: Long,
        expectedForNextLevel: Long,
    ) {
        val progress = ProgressionEngine.levelProgress(totalXp)
        assertEquals(expectedLevel, progress.level)
        assertEquals(totalXp, progress.totalXp)
        assertEquals(expectedIntoLevel, progress.xpIntoLevel)
        assertEquals(expectedForNextLevel, progress.xpForNextLevel)
    }

    @Test
    fun levelProgress_freshXpStartsAtLevelOne() {
        assertLevelProgress(
            totalXp = 0L,
            expectedLevel = 1,
            expectedIntoLevel = 0L,
            expectedForNextLevel = 100L,
        )
    }

    @Test
    fun levelProgress_matchesLevelThresholds() {
        assertLevelProgress(99L, 1, 99L, 100L)
        assertLevelProgress(100L, 2, 0L, 200L)
        assertLevelProgress(299L, 2, 199L, 200L)
        assertLevelProgress(300L, 3, 0L, 300L)
        assertLevelProgress(599L, 3, 299L, 300L)
        assertLevelProgress(600L, 4, 0L, 400L)
        assertLevelProgress(1000L, 5, 0L, 500L)
    }

    @Test
    fun levelProgress_negativeXpIsClampedToZero() {
        val progress = ProgressionEngine.levelProgress(-500L)

        assertEquals(1, progress.level)
        assertEquals(0L, progress.totalXp)
        assertEquals(0L, progress.xpIntoLevel)
        assertEquals(100L, progress.xpForNextLevel)
    }

    @Test
    fun levelFormulas_haveExpectedSmallValues() {
        assertEquals(100L, ProgressionEngine.xpRequiredForNextLevel(1))
        assertEquals(500L, ProgressionEngine.xpRequiredForNextLevel(5))
        assertEquals(0L, ProgressionEngine.cumulativeXpForLevel(1))
        assertEquals(100L, ProgressionEngine.cumulativeXpForLevel(2))
        assertEquals(300L, ProgressionEngine.cumulativeXpForLevel(3))
        assertEquals(600L, ProgressionEngine.cumulativeXpForLevel(4))
    }

    @Test
    fun levelProgress_largeXpUsesSafeLongArithmetic() {
        assertLevelProgress(
            totalXp = 2_147_483_647L,
            expectedLevel = 6554,
            expectedIntoLevel = 65_547L,
            expectedForNextLevel = 655_400L,
        )
        assertEquals(
            Long.MAX_VALUE,
            ProgressionEngine.cumulativeXpForLevel(Int.MAX_VALUE),
        )
        val maxProgress = ProgressionEngine.levelProgress(Long.MAX_VALUE)
        assertTrue(maxProgress.level >= 6554)
        assertTrue(maxProgress.xpIntoLevel >= 0L)
        assertTrue(maxProgress.xpForNextLevel > 0L)
    }

    @Test
    fun syncClaims_emptyListLeavesStateUnchanged() {
        val pending = LevelUpEvent(previousLevel = 1, newLevel = 2)
        val state = ProgressionState(
            totalXp = 100L,
            processedClaimKeys = setOf("2026-12-22|daily_check_in"),
            pendingLevelUp = pending,
        )

        val result = ProgressionEngine.syncClaims(state, emptyList())

        assertEquals(state, result.state)
        assertNull(result.newLevelUp)
    }

    @Test
    fun syncClaims_processesNewClaimsAndStoresProcessedKeys() {
        val state = ProgressionState()
        val claims = listOf(
            claim(date = "2026-12-23", questId = "daily_check_in", rewardXp = 10),
            claim(date = "2026-12-23", questId = "quick_ball_ready", rewardXp = 15),
        )

        val first = ProgressionEngine.syncClaims(state, claims)

        assertEquals(25L, first.state.totalXp)
        assertEquals(
            setOf(
                "2026-12-23|daily_check_in",
                "2026-12-23|quick_ball_ready",
            ),
            first.state.processedClaimKeys,
        )
        assertNull(first.newLevelUp)
        assertNull(first.state.pendingLevelUp)

        val repeated = ProgressionEngine.syncClaims(first.state, claims)

        assertEquals(first.state, repeated.state)
        assertNull(repeated.newLevelUp)
    }

    @Test
    fun syncClaims_duplicateLedgerKeysAwardOnlyOnce() {
        val state = ProgressionState()
        val claims = listOf(
            claim(questId = "daily_check_in", rewardXp = 15, claimedAtEpochMillis = 2_000L),
            claim(questId = "daily_check_in", rewardXp = 10, claimedAtEpochMillis = 1_000L),
        )

        val result = ProgressionEngine.syncClaims(state, claims)

        assertEquals(10L, result.state.totalXp)
        assertEquals(setOf("2026-12-23|daily_check_in"), result.state.processedClaimKeys)
    }

    @Test
    fun syncClaims_sameQuestOnDifferentDatesAwardsBoth() {
        val state = ProgressionState()
        val claims = listOf(
            claim(date = "2026-12-22", questId = "daily_check_in", rewardXp = 10),
            claim(date = "2026-12-23", questId = "daily_check_in", rewardXp = 10),
        )

        val result = ProgressionEngine.syncClaims(state, claims)

        assertEquals(20L, result.state.totalXp)
        assertEquals(
            setOf(
                "2026-12-22|daily_check_in",
                "2026-12-23|daily_check_in",
            ),
            result.state.processedClaimKeys,
        )
    }

    @Test
    fun syncClaims_detectsLevelUpAndKeepsPendingEvent() {
        val state = ProgressionState(totalXp = 95L)

        val result = ProgressionEngine.syncClaims(
            state,
            listOf(claim(questId = "daily_check_in", rewardXp = 10)),
        )

        assertEquals(105L, result.state.totalXp)
        assertEquals(LevelUpEvent(previousLevel = 1, newLevel = 2), result.newLevelUp)
        assertEquals(LevelUpEvent(previousLevel = 1, newLevel = 2), result.state.pendingLevelUp)
    }

    @Test
    fun syncClaims_doesNotCreateLevelUpWithinSameLevel() {
        val result = ProgressionEngine.syncClaims(
            ProgressionState(),
            listOf(claim(questId = "daily_check_in", rewardXp = 10)),
        )

        assertEquals(10L, result.state.totalXp)
        assertNull(result.newLevelUp)
        assertNull(result.state.pendingLevelUp)
    }

    @Test
    fun syncClaims_mergesNewLevelUpWithUndismissedPendingEvent() {
        val firstClaim = claim(questId = "first", rewardXp = 100, claimedAtEpochMillis = 1_000L)
        val first = ProgressionEngine.syncClaims(ProgressionState(), listOf(firstClaim))
        assertEquals(LevelUpEvent(previousLevel = 1, newLevel = 2), first.state.pendingLevelUp)

        val secondClaim = claim(
            date = "2026-12-24",
            questId = "second",
            rewardXp = 200,
            claimedAtEpochMillis = 2_000L,
        )
        val second = ProgressionEngine.syncClaims(first.state, listOf(secondClaim))

        assertEquals(300L, second.state.totalXp)
        assertEquals(LevelUpEvent(previousLevel = 2, newLevel = 3), second.newLevelUp)
        assertEquals(LevelUpEvent(previousLevel = 1, newLevel = 3), second.state.pendingLevelUp)
    }

    @Test
    fun syncClaims_keepsPendingEventWhenNoNewClaimsExist() {
        val pending = LevelUpEvent(previousLevel = 1, newLevel = 2)
        val state = ProgressionState(
            totalXp = 100L,
            processedClaimKeys = setOf("2026-12-23|daily_check_in"),
            pendingLevelUp = pending,
        )

        val result = ProgressionEngine.syncClaims(
            state,
            listOf(claim(questId = "daily_check_in", rewardXp = 10)),
        )

        assertEquals(state, result.state)
        assertEquals(pending, result.state.pendingLevelUp)
        assertNull(result.newLevelUp)
    }

    @Test
    fun syncClaims_zeroRewardClaimIsProcessedWithoutLevelUp() {
        val result = ProgressionEngine.syncClaims(
            ProgressionState(),
            listOf(claim(questId = "zero_reward", rewardXp = 0)),
        )

        assertEquals(0L, result.state.totalXp)
        assertEquals(setOf("2026-12-23|zero_reward"), result.state.processedClaimKeys)
        assertNull(result.newLevelUp)
    }

    @Test
    fun syncClaims_negativeRewardIsTreatedAsZero() {
        val result = ProgressionEngine.syncClaims(
            ProgressionState(),
            listOf(claim(questId = "negative_reward", rewardXp = -5)),
        )

        assertEquals(0L, result.state.totalXp)
        assertEquals(setOf("2026-12-23|negative_reward"), result.state.processedClaimKeys)
    }

    @Test
    fun syncClaims_backfillsHistoricalClaims() {
        val claims = listOf(
            claim(date = "2026-12-21", questId = "daily_check_in", rewardXp = 10),
            claim(date = "2026-12-22", questId = "visit_quests", rewardXp = 10),
            claim(date = "2026-12-23", questId = "quick_ball_ready", rewardXp = 15),
        )

        val result = ProgressionEngine.syncClaims(ProgressionState(), claims)

        assertEquals(35L, result.state.totalXp)
        assertEquals(3, result.state.processedClaimKeys.size)
        assertNull(result.state.pendingLevelUp)
    }

    @Test
    fun syncClaims_saturatesXpWithoutOverflow() {
        val result = ProgressionEngine.syncClaims(
            ProgressionState(totalXp = Long.MAX_VALUE - 5L),
            listOf(claim(questId = "huge_reward", rewardXp = 10)),
        )

        assertEquals(Long.MAX_VALUE, result.state.totalXp)
        assertEquals(setOf("2026-12-23|huge_reward"), result.state.processedClaimKeys)
    }

    @Test
    fun synchronizeAndSave_commitFailureDoesNotPublishUnsavedProgressAndAllowsRetry() {
        val current = ProgressionState(totalXp = 50L)
        val claims = listOf(
            claim(questId = "daily_check_in", rewardXp = 100, claimedAtEpochMillis = 1_000L),
        )
        var saveCalls = 0

        val failed = ProgressionEngine.synchronizeAndSave(current, claims) {
            saveCalls++
            false
        }

        assertFalse(failed.saved)
        assertTrue(failed.changed)
        assertEquals(current, failed.state)
        assertEquals(50L, failed.state.totalXp)
        assertTrue(failed.state.processedClaimKeys.isEmpty())
        assertNull(failed.state.pendingLevelUp)

        val retried = ProgressionEngine.synchronizeAndSave(failed.state, claims) {
            saveCalls++
            true
        }

        assertTrue(retried.saved)
        assertTrue(retried.changed)
        assertEquals(150L, retried.state.totalXp)
        assertEquals(
            setOf("2026-12-23|daily_check_in"),
            retried.state.processedClaimKeys,
        )
        assertEquals(LevelUpEvent(previousLevel = 1, newLevel = 2), retried.state.pendingLevelUp)
        assertEquals(2, saveCalls)

        val repeated = ProgressionEngine.synchronizeAndSave(retried.state, claims) {
            saveCalls++
            error("Successful state should not be saved again")
        }

        assertTrue(repeated.saved)
        assertFalse(repeated.changed)
        assertEquals(retried.state, repeated.state)
        assertEquals(2, saveCalls)
    }

    @Test
    fun dismissPendingLevelUp_savesClearedState() {
        val pending = LevelUpEvent(previousLevel = 1, newLevel = 2)
        val state = ProgressionState(
            totalXp = 100L,
            processedClaimKeys = setOf("2026-12-23|daily_check_in"),
            pendingLevelUp = pending,
        )
        var persisted: ProgressionState? = null

        val result = ProgressionEngine.dismissPendingLevelUpAndSave(state) {
            persisted = it
            true
        }

        assertTrue(result.saved)
        assertTrue(result.changed)
        assertNull(result.state.pendingLevelUp)
        assertEquals(100L, result.state.totalXp)
        assertEquals(setOf("2026-12-23|daily_check_in"), result.state.processedClaimKeys)
        assertEquals(result.state, persisted)
    }

    @Test
    fun dismissPendingLevelUp_commitFailureKeepsPendingUntilRetrySucceeds() {
        val pending = LevelUpEvent(previousLevel = 1, newLevel = 2)
        val state = ProgressionState(totalXp = 100L, pendingLevelUp = pending)

        val failed = ProgressionEngine.dismissPendingLevelUpAndSave(state) { false }

        assertFalse(failed.saved)
        assertTrue(failed.changed)
        assertEquals(state, failed.state)
        assertEquals(pending, failed.state.pendingLevelUp)

        val retried = ProgressionEngine.dismissPendingLevelUpAndSave(failed.state) { true }

        assertTrue(retried.saved)
        assertTrue(retried.changed)
        assertNull(retried.state.pendingLevelUp)
    }

    @Test
    fun dismissPendingLevelUp_withoutPendingEventSkipsSave() {
        val state = ProgressionState(totalXp = 10L)

        val result = ProgressionEngine.dismissPendingLevelUpAndSave(state) {
            error("No save expected when nothing is pending")
        }

        assertTrue(result.saved)
        assertFalse(result.changed)
        assertEquals(state, result.state)
    }
}
