package com.rune.companion.progression

import com.rune.companion.behavior.RuneBehaviorEventType
import com.rune.companion.quests.QuestClaimRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionControllerTest {
    private fun claim(
        date: String = "2026-12-23",
        questId: String = "daily_check_in",
        rewardXp: Int = 100,
    ) = QuestClaimRecord(
        date = date,
        questId = questId,
        rewardXp = rewardXp,
        claimedAtEpochMillis = 1_000L,
    )

    @Test
    fun successfulNewLevel_emitsOnce() {
        val current = ProgressionState()
        val claims = listOf(claim(rewardXp = 100))
        val previousLevel = ProgressionEngine.levelForXp(current.totalXp)
        val result = ProgressionEngine.synchronizeAndSave(current, claims) { true }

        assertTrue(result.saved)
        val events = progressionLevelUpBehaviorEvents(
            saved = result.saved,
            previousLevel = previousLevel,
            newLevel = ProgressionEngine.levelForXp(result.state.totalXp),
        )

        assertEquals(1, events.size)
        assertEquals(RuneBehaviorEventType.LevelUp, events.single().type)
        assertEquals("level-up:2", events.single().identity)
    }

    @Test
    fun existingPendingLevelUpAndUnchangedRefresh_emitNone() {
        val claim = claim(rewardXp = 100)
        val state = ProgressionState(
            totalXp = 100L,
            processedClaimKeys = setOf("2026-12-23|daily_check_in"),
            pendingLevelUp = LevelUpEvent(previousLevel = 1, newLevel = 2),
        )
        val previousLevel = ProgressionEngine.levelForXp(state.totalXp)
        val result = ProgressionEngine.synchronizeAndSave(state, listOf(claim)) { true }

        assertTrue(result.saved)
        assertFalse(result.changed)
        assertTrue(
            progressionLevelUpBehaviorEvents(
                saved = result.saved,
                previousLevel = previousLevel,
                newLevel = ProgressionEngine.levelForXp(result.state.totalXp),
            ).isEmpty(),
        )
    }

    @Test
    fun dismissalAndReload_emitNone() {
        val state = ProgressionState(
            totalXp = 100L,
            pendingLevelUp = LevelUpEvent(previousLevel = 1, newLevel = 2),
        )
        val dismissed = ProgressionEngine.dismissPendingLevelUpAndSave(state) { true }
        assertTrue(dismissed.saved)
        assertTrue(
            progressionLevelUpBehaviorEvents(
                saved = dismissed.saved,
                previousLevel = ProgressionEngine.levelForXp(dismissed.state.totalXp),
                newLevel = ProgressionEngine.levelForXp(dismissed.state.totalXp),
            ).isEmpty(),
        )

        val reloaded = ProgressionEngine.synchronizeAndSave(
            currentState = state,
            claims = emptyList(),
            save = { true },
        )
        assertTrue(reloaded.saved)
        assertFalse(reloaded.changed)
        assertTrue(
            progressionLevelUpBehaviorEvents(
                saved = reloaded.saved,
                previousLevel = ProgressionEngine.levelForXp(state.totalXp),
                newLevel = ProgressionEngine.levelForXp(reloaded.state.totalXp),
            ).isEmpty(),
        )
    }

    @Test
    fun saveFailure_emitsNone_andSuccessfulRetryEmitsOnce() {
        val current = ProgressionState()
        val claims = listOf(claim(rewardXp = 100))
        val previousLevel = ProgressionEngine.levelForXp(current.totalXp)

        val failed = ProgressionEngine.synchronizeAndSave(current, claims) { false }
        assertFalse(failed.saved)
        assertTrue(
            progressionLevelUpBehaviorEvents(
                saved = failed.saved,
                previousLevel = previousLevel,
                newLevel = ProgressionEngine.levelForXp(failed.state.totalXp),
            ).isEmpty(),
        )
        assertTrue(
            progressionLevelUpBehaviorEvents(
                saved = false,
                previousLevel = 1,
                newLevel = 2,
            ).isEmpty(),
        )

        val retried = ProgressionEngine.synchronizeAndSave(current, claims) { true }
        val events = progressionLevelUpBehaviorEvents(
            saved = retried.saved,
            previousLevel = previousLevel,
            newLevel = ProgressionEngine.levelForXp(retried.state.totalXp),
        )
        assertEquals(1, events.size)
        assertEquals("level-up:2", events.single().identity)
    }

    @Test
    fun multipleCrossedLevels_emitOnlyHighestResultingLevel() {
        val current = ProgressionState()
        val claims = listOf(claim(rewardXp = 650))
        val previousLevel = ProgressionEngine.levelForXp(current.totalXp)
        val result = ProgressionEngine.synchronizeAndSave(current, claims) { true }
        val newLevel = ProgressionEngine.levelForXp(result.state.totalXp)
        val events = progressionLevelUpBehaviorEvents(
            saved = result.saved,
            previousLevel = previousLevel,
            newLevel = newLevel,
        )

        assertEquals(4, newLevel)
        assertEquals(1, events.size)
        assertEquals("level-up:4", events.single().identity)
    }

    @Test
    fun repeatedRefresh_doesNotReplay() {
        val current = ProgressionState()
        val claims = listOf(claim(rewardXp = 650))
        val first = ProgressionEngine.synchronizeAndSave(current, claims) { true }
        val firstEvents = progressionLevelUpBehaviorEvents(
            saved = first.saved,
            previousLevel = ProgressionEngine.levelForXp(current.totalXp),
            newLevel = ProgressionEngine.levelForXp(first.state.totalXp),
        )
        assertEquals(1, firstEvents.size)

        val repeated = ProgressionEngine.synchronizeAndSave(first.state, claims) { true }
        assertTrue(repeated.saved)
        assertFalse(repeated.changed)
        assertTrue(
            progressionLevelUpBehaviorEvents(
                saved = repeated.saved,
                previousLevel = ProgressionEngine.levelForXp(first.state.totalXp),
                newLevel = ProgressionEngine.levelForXp(repeated.state.totalXp),
            ).isEmpty(),
        )
    }
}
