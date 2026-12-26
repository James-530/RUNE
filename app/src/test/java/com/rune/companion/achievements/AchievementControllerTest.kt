package com.rune.companion.achievements

import com.rune.companion.behavior.RuneBehaviorController
import com.rune.companion.behavior.RuneBehaviorEventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementControllerTest {
    private class FakeClock(var nowMs: Long = 1_000L)

    @Test
    fun newlyUnlockedIds_emitOneEventEachInCatalogOrder() {
        val snapshot = AchievementSnapshot(
            claimedQuestCount = 1,
            dailyCheckInDays = 0,
            activeQuestDays = 30,
            level = 5,
        )
        val result = AchievementEngine.synchronizeAndSave(
            currentState = AchievementState(),
            snapshot = snapshot,
            save = { true },
        )

        assertTrue(result.saved)
        val events = achievementUnlockedBehaviorEvents(
            saved = result.saved,
            newlyUnlockedIds = result.newlyUnlockedIds,
        )

        assertEquals(3, events.size)
        assertEquals(
            listOf(
                AchievementCatalog.FIRST_STEPS_ID,
                AchievementCatalog.RISING_STAR_ID,
                AchievementCatalog.CONSISTENT_ID,
            ),
            events.map { it.identity.removePrefix("achievement-unlocked:") },
        )
        assertTrue(events.all { it.type == RuneBehaviorEventType.AchievementUnlocked })
    }

    @Test
    fun repeatedRefreshAndExistingUnlocks_doNotReplay() {
        val snapshot = AchievementSnapshot(claimedQuestCount = 1)
        val first = AchievementEngine.synchronizeAndSave(
            currentState = AchievementState(),
            snapshot = snapshot,
            save = { true },
        )
        assertEquals(
            1,
            achievementUnlockedBehaviorEvents(first.saved, first.newlyUnlockedIds).size,
        )

        val repeated = AchievementEngine.synchronizeAndSave(
            currentState = first.state,
            snapshot = snapshot,
            save = { true },
        )

        assertTrue(repeated.saved)
        assertFalse(repeated.changed)
        assertTrue(repeated.newlyUnlockedIds.isEmpty())
        assertTrue(
            achievementUnlockedBehaviorEvents(
                repeated.saved,
                repeated.newlyUnlockedIds,
            ).isEmpty(),
        )
    }

    @Test
    fun saveFailure_emitsNone_andSuccessfulRetryEmitsOnce() {
        val snapshot = AchievementSnapshot(claimedQuestCount = 1)
        val failed = AchievementEngine.synchronizeAndSave(
            currentState = AchievementState(),
            snapshot = snapshot,
            save = { false },
        )

        assertFalse(failed.saved)
        assertTrue(failed.newlyUnlockedIds.isEmpty())
        assertTrue(
            achievementUnlockedBehaviorEvents(
                saved = failed.saved,
                newlyUnlockedIds = failed.newlyUnlockedIds,
            ).isEmpty(),
        )
        assertTrue(
            achievementUnlockedBehaviorEvents(
                saved = false,
                newlyUnlockedIds = setOf(AchievementCatalog.FIRST_STEPS_ID),
            ).isEmpty(),
        )

        val retried = AchievementEngine.synchronizeAndSave(
            currentState = failed.state,
            snapshot = snapshot,
            save = { true },
        )
        val events = achievementUnlockedBehaviorEvents(
            saved = retried.saved,
            newlyUnlockedIds = retried.newlyUnlockedIds,
        )
        assertEquals(1, events.size)
        assertEquals(
            "achievement-unlocked:${AchievementCatalog.FIRST_STEPS_ID}",
            events.single().identity,
        )
    }

    @Test
    fun backupReloadWithAlreadyPersistedUnlocks_remainsSilent() {
        val snapshot = AchievementSnapshot(claimedQuestCount = 1)
        val persisted = AchievementState(
            unlockedIds = setOf(AchievementCatalog.FIRST_STEPS_ID),
        )

        val reloaded = AchievementEngine.synchronizeAndSave(
            currentState = persisted,
            snapshot = snapshot,
            save = { true },
        )

        assertTrue(reloaded.saved)
        assertFalse(reloaded.changed)
        assertTrue(reloaded.newlyUnlockedIds.isEmpty())
        assertTrue(
            achievementUnlockedBehaviorEvents(
                reloaded.saved,
                reloaded.newlyUnlockedIds,
            ).isEmpty(),
        )
    }

    @Test
    fun sameTypeCooldownSuppression_isPreservedForSimultaneousUnlocks() {
        val clock = FakeClock(nowMs = 1_000L)
        val controller = RuneBehaviorController(nowMs = { clock.nowMs })
        val result = AchievementEngine.synchronizeAndSave(
            currentState = AchievementState(),
            snapshot = AchievementSnapshot(claimedQuestCount = 1, level = 5),
            save = { true },
        )
        val events = achievementUnlockedBehaviorEvents(result.saved, result.newlyUnlockedIds)
        assertEquals(2, events.size)

        assertTrue(controller.publishEvent(events[0]))
        assertFalse(controller.publishEvent(events[1]))
        val reaction = controller.state.value.activeReaction
        assertEquals(RuneBehaviorEventType.AchievementUnlocked, reaction?.type)
        assertEquals(1_000L, reaction?.startedAtMs)
        assertEquals(2_800L, reaction?.endsAtMs)
    }
}
