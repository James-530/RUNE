package com.rune.companion.achievements

import com.rune.companion.quests.DailyQuestCatalog
import com.rune.companion.quests.QuestClaimRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementEngineTest {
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

    private fun snapshot(
        claims: Int = 0,
        checkInDays: Int = 0,
        activeDays: Int = 0,
        level: Int = 1,
    ) = AchievementSnapshot(
        claimedQuestCount = claims,
        dailyCheckInDays = checkInDays,
        activeQuestDays = activeDays,
        level = level,
    )

    private fun sync(
        state: AchievementState,
        snapshot: AchievementSnapshot,
        save: (AchievementState) -> Boolean = { true },
    ) = AchievementEngine.synchronizeAndSave(
        currentState = state,
        snapshot = snapshot,
        catalog = AchievementCatalog.achievements,
        save = save,
    )

    @Test
    fun buildSnapshot_countsDistinctClaimsAndIgnoresDuplicates() {
        val claims = listOf(
            claim(date = "2026-12-22", questId = DailyQuestCatalog.DAILY_CHECK_IN_ID),
            claim(date = "2026-12-22", questId = DailyQuestCatalog.DAILY_CHECK_IN_ID, rewardXp = 99),
            claim(date = "2026-12-23", questId = DailyQuestCatalog.DAILY_CHECK_IN_ID),
            claim(date = "2026-12-23", questId = DailyQuestCatalog.VISIT_QUESTS_ID),
            claim(date = "2026-12-23", questId = DailyQuestCatalog.QUICK_BALL_READY_ID),
        )

        val result = AchievementEngine.buildSnapshot(claims, level = 3)

        assertEquals(4, result.claimedQuestCount)
        assertEquals(2, result.dailyCheckInDays)
        assertEquals(2, result.activeQuestDays)
        assertEquals(3, result.level)
    }

    @Test
    fun buildSnapshot_dedicatedCountsDistinctCheckInDatesOnly() {
        val claims = listOf(
            claim(date = "2026-12-21", questId = DailyQuestCatalog.DAILY_CHECK_IN_ID),
            claim(date = "2026-12-21", questId = DailyQuestCatalog.DAILY_CHECK_IN_ID, rewardXp = 15),
            claim(date = "2026-12-22", questId = DailyQuestCatalog.DAILY_CHECK_IN_ID),
            claim(date = "2026-12-22", questId = DailyQuestCatalog.VISIT_QUESTS_ID),
        )

        val result = AchievementEngine.buildSnapshot(claims, level = 1)

        assertEquals(2, result.dailyCheckInDays)
        assertEquals(3, result.claimedQuestCount)
    }

    @Test
    fun buildSnapshot_consistentCountsDistinctDatesAcrossAllQuests() {
        val claims = listOf(
            claim(date = "2026-12-23", questId = DailyQuestCatalog.DAILY_CHECK_IN_ID),
            claim(date = "2026-12-23", questId = DailyQuestCatalog.VISIT_QUESTS_ID),
            claim(date = "2026-12-23", questId = DailyQuestCatalog.QUICK_BALL_READY_ID),
            claim(date = "2026-12-24", questId = DailyQuestCatalog.DAILY_CHECK_IN_ID),
        )

        val result = AchievementEngine.buildSnapshot(claims, level = 1)

        assertEquals(2, result.activeQuestDays)
        assertEquals(4, result.claimedQuestCount)
    }

    @Test
    fun buildSnapshot_levelBelowOneIsClampedToOne() {
        val result = AchievementEngine.buildSnapshot(emptyList(), level = 0)

        assertEquals(1, result.level)
        assertEquals(0, result.claimedQuestCount)
    }

    @Test
    fun firstSteps_doesNotUnlockAtZeroAndUnlocksAtOneClaim() {
        val locked = sync(AchievementState(), snapshot(claims = 0))
        assertTrue(locked.saved)
        assertFalse(locked.changed)
        assertFalse(AchievementCatalog.FIRST_STEPS_ID in locked.state.unlockedIds)

        val unlocked = sync(AchievementState(), snapshot(claims = 1))
        assertTrue(unlocked.saved)
        assertTrue(unlocked.changed)
        assertEquals(
            setOf(AchievementCatalog.FIRST_STEPS_ID),
            unlocked.state.unlockedIds,
        )
    }

    @Test
    fun questMaster_staysLockedAt24AndUnlocksAt25() {
        val locked = sync(AchievementState(), snapshot(claims = 24))
        assertFalse(AchievementCatalog.QUEST_MASTER_ID in locked.state.unlockedIds)

        val unlocked = sync(locked.state, snapshot(claims = 25))
        assertTrue(AchievementCatalog.QUEST_MASTER_ID in unlocked.state.unlockedIds)
    }

    @Test
    fun dedicated_staysLockedAt6DaysAndUnlocksAt7() {
        val locked = sync(AchievementState(), snapshot(checkInDays = 6))
        assertFalse(AchievementCatalog.DEDICATED_ID in locked.state.unlockedIds)

        val unlocked = sync(locked.state, snapshot(checkInDays = 7))
        assertTrue(AchievementCatalog.DEDICATED_ID in unlocked.state.unlockedIds)
    }

    @Test
    fun consistent_staysLockedAt29DaysAndUnlocksAt30() {
        val locked = sync(AchievementState(), snapshot(activeDays = 29))
        assertFalse(AchievementCatalog.CONSISTENT_ID in locked.state.unlockedIds)

        val unlocked = sync(locked.state, snapshot(activeDays = 30))
        assertTrue(AchievementCatalog.CONSISTENT_ID in unlocked.state.unlockedIds)
    }

    @Test
    fun risingStar_staysLockedAtLevel4AndUnlocksAtLevel5() {
        val locked = sync(AchievementState(), snapshot(level = 4))
        assertFalse(AchievementCatalog.RISING_STAR_ID in locked.state.unlockedIds)

        val unlocked = sync(locked.state, snapshot(level = 5))
        assertTrue(AchievementCatalog.RISING_STAR_ID in unlocked.state.unlockedIds)
    }

    @Test
    fun allSatisfiedAchievements_unlockTogetherInOneUpdate() {
        val original = AchievementState(
            unlockedIds = setOf("legacy_achievement"),
        )
        val originalCopy = original.unlockedIds.toSet()
        var saveCount = 0

        val result = sync(
            state = original,
            snapshot = snapshot(claims = 25, checkInDays = 7, activeDays = 30, level = 5),
        ) {
            saveCount++
            true
        }

        assertTrue(result.saved)
        assertTrue(result.changed)
        assertEquals(1, saveCount)
        assertEquals(
            setOf(
                "legacy_achievement",
                AchievementCatalog.FIRST_STEPS_ID,
                AchievementCatalog.DEDICATED_ID,
                AchievementCatalog.RISING_STAR_ID,
                AchievementCatalog.QUEST_MASTER_ID,
                AchievementCatalog.CONSISTENT_ID,
            ),
            result.state.unlockedIds,
        )
        assertEquals(originalCopy, original.unlockedIds)
        assertEquals(
            setOf(
                AchievementCatalog.FIRST_STEPS_ID,
                AchievementCatalog.DEDICATED_ID,
                AchievementCatalog.RISING_STAR_ID,
                AchievementCatalog.QUEST_MASTER_ID,
                AchievementCatalog.CONSISTENT_ID,
            ),
            result.newlyUnlockedIds,
        )
    }

    @Test
    fun repeatedSync_doesNotDuplicateUnlocksOrSaveAgain() {
        val first = sync(AchievementState(), snapshot(claims = 1))
        assertEquals(
            setOf(AchievementCatalog.FIRST_STEPS_ID),
            first.state.unlockedIds,
        )
        var saveCalls = 0

        val repeated = sync(first.state, snapshot(claims = 1)) {
            saveCalls++
            true
        }

        assertTrue(repeated.saved)
        assertFalse(repeated.changed)
        assertEquals(0, saveCalls)
        assertEquals(first.state, repeated.state)
        assertTrue(repeated.newlyUnlockedIds.isEmpty())
    }

    @Test
    fun unlockedAchievements_remainUnlockedWhenSnapshotProgressDecreases() {
        val unlockedState = AchievementState(
            unlockedIds = setOf(
                AchievementCatalog.FIRST_STEPS_ID,
                AchievementCatalog.QUEST_MASTER_ID,
            ),
        )
        var saveCalls = 0

        val result = sync(
            state = unlockedState,
            snapshot = snapshot(claims = 0, checkInDays = 0, activeDays = 0, level = 1),
        ) {
            saveCalls++
            true
        }

        assertTrue(result.saved)
        assertFalse(result.changed)
        assertEquals(0, saveCalls)
        assertEquals(unlockedState, result.state)

        val items = AchievementEngine.buildItems(result.state, snapshot(claims = 0))
        assertTrue(items.first { it.definition.id == AchievementCatalog.FIRST_STEPS_ID }.unlocked)
        assertTrue(items.first { it.definition.id == AchievementCatalog.QUEST_MASTER_ID }.unlocked)
    }

    @Test
    fun noNewUnlocks_doesNotCallSaveCallback() {
        val state = AchievementState(
            unlockedIds = setOf(AchievementCatalog.FIRST_STEPS_ID),
        )

        val result = sync(state, snapshot(claims = 5)) {
            error("Save should not be called when nothing new unlocks")
        }

        assertTrue(result.saved)
        assertFalse(result.changed)
        assertEquals(state, result.state)
        assertTrue(result.newlyUnlockedIds.isEmpty())
    }

    @Test
    fun failedSave_keepsPreviousStateAndRetryUnlocksOnce() {
        val original = AchievementState()
        var saveCalls = 0

        val failed = sync(original, snapshot(claims = 1)) {
            saveCalls++
            false
        }

        assertFalse(failed.saved)
        assertTrue(failed.changed)
        assertEquals(1, saveCalls)
        assertEquals(original, failed.state)
        assertTrue(failed.state.unlockedIds.isEmpty())
        assertTrue(failed.newlyUnlockedIds.isEmpty())

        val retried = sync(failed.state, snapshot(claims = 1)) {
            saveCalls++
            true
        }

        assertTrue(retried.saved)
        assertTrue(retried.changed)
        assertEquals(2, saveCalls)
        assertEquals(
            setOf(AchievementCatalog.FIRST_STEPS_ID),
            retried.state.unlockedIds,
        )
        assertEquals(
            setOf(AchievementCatalog.FIRST_STEPS_ID),
            retried.newlyUnlockedIds,
        )

        val repeated = sync(retried.state, snapshot(claims = 1)) {
            saveCalls++
            error("Already-unlocked achievement should not be saved again")
        }

        assertTrue(repeated.saved)
        assertFalse(repeated.changed)
        assertEquals(retried.state, repeated.state)
        assertEquals(2, saveCalls)
    }

    @Test
    fun unknownPersistedIds_arePreservedButNotShownAsCatalogItems() {
        val legacyId = "retired_achievement"
        var persisted: AchievementState? = null

        val result = sync(
            state = AchievementState(unlockedIds = setOf(legacyId)),
            snapshot = snapshot(claims = 1),
        ) { updated ->
            persisted = updated
            true
        }

        assertTrue(result.saved)
        assertEquals(
            setOf(legacyId, AchievementCatalog.FIRST_STEPS_ID),
            result.state.unlockedIds,
        )
        assertEquals(result.state, persisted)

        val items = AchievementEngine.buildItems(
            state = result.state,
            snapshot = snapshot(claims = 1),
        )
        assertEquals(
            AchievementCatalog.achievements.map { it.id },
            items.map { it.definition.id },
        )
        assertFalse(items.any { it.definition.id == legacyId })
    }

    @Test
    fun buildItems_followsCatalogOrderAndReportsCappedProgress() {
        val state = AchievementState(
            unlockedIds = setOf(AchievementCatalog.FIRST_STEPS_ID),
        )

        val items = AchievementEngine.buildItems(
            state = state,
            snapshot = snapshot(claims = 30, checkInDays = 2, activeDays = 4, level = 2),
        )

        assertEquals(
            listOf(
                AchievementCatalog.FIRST_STEPS_ID,
                AchievementCatalog.DEDICATED_ID,
                AchievementCatalog.RISING_STAR_ID,
                AchievementCatalog.QUEST_MASTER_ID,
                AchievementCatalog.CONSISTENT_ID,
            ),
            items.map { it.definition.id },
        )
        assertEquals(listOf(1, 2, 2, 25, 4), items.map { it.current })
        assertEquals(listOf(1, 7, 5, 25, 30), items.map { it.definition.target })
        assertTrue(items[0].unlocked)
        assertFalse(items[1].unlocked)
        assertFalse(items[2].unlocked)
        assertFalse(items[3].unlocked)
        assertFalse(items[4].unlocked)
    }
}
