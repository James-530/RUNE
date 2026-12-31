package com.rune.companion.memory

import com.rune.companion.achievements.AchievementCatalog
import com.rune.companion.achievements.achievementArchiveMemories
import com.rune.companion.bond.BondCatalog
import com.rune.companion.bond.BondState
import com.rune.companion.bond.bondArchiveMemories
import com.rune.companion.progression.progressionArchiveMemories
import com.rune.companion.quests.ClaimResult
import com.rune.companion.quests.DailyQuestCatalog
import com.rune.companion.quests.QuestClaimRecord
import com.rune.companion.quests.questClaimArchiveMemories
import com.rune.companion.rituals.DailyRitualCompletionResult
import com.rune.companion.rituals.DailyRitualId
import com.rune.companion.rituals.dailyRitualArchiveMemories
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EchoArchiveTest {
    private val date = "2026-12-31"

    private fun allEventMemories(): List<MemoryEntry> = listOf(
        MemoryCatalog.firstInteraction(date, 1_000L),
        MemoryCatalog.companionMilestone(date, BondCatalog.DAILY_INTERACTION_CAP, 2_000L),
        MemoryCatalog.bondMilestone(date, 2, 3_000L),
        MemoryCatalog.achievementUnlocked(date, AchievementCatalog.FIRST_STEPS_ID, 4_000L),
        MemoryCatalog.playerLevelUp(date, 2, 5_000L),
        MemoryCatalog.questClaimed(date, DailyQuestCatalog.DAILY_CHECK_IN_ID, 10, 6_000L),
        MemoryCatalog.questMilestone(date, 7_000L),
        MemoryCatalog.dailyRitualCompleted(date, DailyRitualId.MORNING_GREETING.key, 8_000L),
        MemoryCatalog.dailyRitualsComplete(date, 9_000L),
    )

    @Test
    fun catalogCreatesDeterministicMemoriesForEveryEventType() {
        val memories = allEventMemories()

        assertEquals(MemoryEventType.entries.size, memories.size)
        assertEquals(
            MemoryEventType.entries.map { it.key }.toSet(),
            memories.map { it.eventType.key }.toSet(),
        )
        memories.forEach { memory ->
            assertTrue(memory.id.startsWith("${memory.eventType.key}|"))
            assertEquals(date, memory.date)
            assertTrue(memory.title.isNotBlank())
            assertTrue(memory.description.isNotBlank())
            assertNotNull(memory.milestone)
            assertEquals(memory.eventType.category, memory.category)
            assertEquals(memory.eventType.important, memory.important)
            assertTrue(EchoArchiveEngine.isValidEntry(memory))
        }
        assertEquals(MemoryCatalog.firstInteraction(date), MemoryCatalog.firstInteraction(date))
        assertEquals(
            MemoryCategory.COMPANION_MOMENTS,
            MemoryCatalog.firstInteraction(date).category,
        )
        assertEquals(MemoryCategory.BOND_MILESTONES, MemoryCatalog.bondMilestone(date, 2).category)
        assertEquals(MemoryCategory.ACHIEVEMENTS, MemoryCatalog.playerLevelUp(date, 2).category)
        assertEquals(MemoryCategory.QUEST_MEMORIES, MemoryCatalog.questClaimed(date, "quest", 5).category)
        assertEquals(
            MemoryCategory.DAILY_RITUALS,
            MemoryCatalog.dailyRitualCompleted(date, DailyRitualId.DAILY_REFLECTION.key).category,
        )
    }

    @Test
    fun duplicateEventsAreIgnored() {
        val memory = MemoryCatalog.firstInteraction(date, 1_000L)

        val once = EchoArchiveEngine.append(emptyList(), memory)
        val twice = EchoArchiveEngine.append(once, memory)
        val normalized = EchoArchiveEngine.normalize(listOf(memory, memory, memory))

        assertEquals(1, once.size)
        assertEquals(1, twice.size)
        assertEquals(1, normalized.size)
        assertEquals(memory.id, twice.single().id)
    }

    @Test
    fun duplicateQuestMilestoneIsArchivedOnlyOnce() {
        val milestone = MemoryCatalog.questMilestone(date, 1_000L)
        val once = EchoArchiveEngine.append(emptyList(), milestone)
        val twice = EchoArchiveEngine.append(once, milestone.copy(recordedAtEpochMillis = 2_000L))
        val normalized = EchoArchiveEngine.normalize(
            listOf(milestone, milestone.copy(recordedAtEpochMillis = 2_000L)),
        )

        assertEquals(1, once.size)
        assertEquals(1, twice.size)
        assertEquals(milestone.id, twice.single().id)
        assertEquals(1, normalized.size)
        assertEquals(2_000L, normalized.single().recordedAtEpochMillis)
        assertEquals("All daily quests completed", normalized.single().milestone)
    }

    @Test
    fun archiveOrdersChronologicallyNewestFirst() {
        val archive = EchoArchiveEngine.buildArchive(
            listOf(
                MemoryCatalog.questClaimed("2026-12-29", "a", 10, 100L),
                MemoryCatalog.bondMilestone("2026-12-31", 2, 50L),
                MemoryCatalog.questClaimed("2026-12-30", "a", 10, 100L),
                MemoryCatalog.firstInteraction("2026-12-31", 200L),
                MemoryCatalog.playerLevelUp("2026-12-31", 2, 200L),
            ),
        )

        assertEquals(listOf("2026-12-31", "2026-12-30", "2026-12-29"), archive.days.map { it.date })
        val newestDay = archive.days.first().memories
        assertEquals(
            listOf(
                MemoryCatalog.firstInteraction("2026-12-31", 200L).id,
                MemoryCatalog.playerLevelUp("2026-12-31", 2, 200L).id,
                MemoryCatalog.bondMilestone("2026-12-31", 2, 50L).id,
            ),
            newestDay.map { it.id },
        )
        assertEquals(5, archive.totalCount)
        assertEquals(3, archive.activeDays)
        assertEquals(3, archive.importantCount)
    }

    @Test
    fun categoryFilteringReturnsMatchingEntriesAndEmptyStates() {
        val archive = EchoArchiveEngine.buildArchive(allEventMemories())

        assertEquals(2, archive.countByCategory[MemoryCategory.COMPANION_MOMENTS])
        assertEquals(1, archive.countByCategory[MemoryCategory.BOND_MILESTONES])
        assertEquals(2, archive.countByCategory[MemoryCategory.ACHIEVEMENTS])
        assertEquals(2, archive.countByCategory[MemoryCategory.QUEST_MEMORIES])
        assertEquals(2, archive.countByCategory[MemoryCategory.DAILY_RITUALS])

        val bondOnly = EchoArchiveEngine.filterArchive(archive, MemoryCategory.BOND_MILESTONES)
        assertEquals(1, bondOnly.totalCount)
        assertEquals(MemoryCategory.BOND_MILESTONES, bondOnly.entries.single().category)
        assertEquals(archive.countByCategory, bondOnly.countByCategory)

        val emptyArchive = EchoArchiveEngine.buildArchive(
            listOf(MemoryCatalog.firstInteraction(date, 1_000L)),
        )
        val emptyAchievements = EchoArchiveEngine.filterArchive(
            emptyArchive,
            MemoryCategory.ACHIEVEMENTS,
        )
        assertEquals(0, emptyAchievements.totalCount)
        assertTrue(emptyAchievements.entries.isEmpty())
        assertTrue(emptyAchievements.days.isEmpty())
        assertEquals(1, emptyAchievements.countByCategory[MemoryCategory.COMPANION_MOMENTS])

        val builtFiltered = EchoArchiveEngine.buildArchive(
            allEventMemories(),
            MemoryCategory.QUEST_MEMORIES,
        )
        assertEquals(2, builtFiltered.totalCount)
        assertTrue(builtFiltered.entries.all { it.category == MemoryCategory.QUEST_MEMORIES })
    }

    @Test
    fun retentionLimitPreservesImportantMilestones() {
        val important = listOf(
            MemoryCatalog.firstInteraction("2026-01-01", 1L),
            MemoryCatalog.bondMilestone("2026-01-02", 2, 2L),
            MemoryCatalog.achievementUnlocked("2026-01-03", AchievementCatalog.FIRST_STEPS_ID, 3L),
            MemoryCatalog.playerLevelUp("2026-01-04", 2, 4L),
            MemoryCatalog.dailyRitualsComplete("2026-01-05", 5L),
        )
        val ordinary = (1..EchoArchiveEngine.MAX_MEMORIES).map { index ->
            MemoryCatalog.questClaimed(
                date = "2026-02-01",
                questId = "quest_$index",
                rewardXp = index,
                recordedAtEpochMillis = index.toLong(),
            )
        }

        val normalized = EchoArchiveEngine.normalize(important + ordinary)
        val ids = normalized.map { it.id }.toSet()

        assertEquals(EchoArchiveEngine.MAX_MEMORIES, normalized.size)
        important.forEach { memory -> assertTrue(memory.id in ids) }
        assertEquals(5, normalized.count { it.important })
        assertTrue(ordinary.last().id in ids)
        assertFalse(ordinary.first().id in ids)
        assertEquals(normalized, EchoArchiveEngine.sortChronologically(normalized))
    }

    @Test
    fun malformedEntriesAreDroppedSafely() {
        val valid = MemoryCatalog.questClaimed(date, DailyQuestCatalog.DAILY_CHECK_IN_ID, 10, 1_000L)
        val malformed = listOf(
            valid.copy(id = " "),
            valid.copy(id = "wrong_prefix|abc"),
            valid.copy(title = " "),
            valid.copy(description = ""),
            valid.copy(date = "2026-02-30"),
            valid.copy(date = "2026-2-3"),
            valid.copy(recordedAtEpochMillis = -1L),
            valid.copy(title = "x".repeat(EchoArchiveEngine.MAX_TITLE_LENGTH + 1)),
            valid.copy(milestone = " "),
        )

        val normalized = EchoArchiveEngine.normalize(listOf(valid) + malformed)

        assertEquals(listOf(valid.id), normalized.map { it.id })
        assertNull(MemoryArchiveCodec.decode("not|a|valid|record"))
        assertNull(MemoryArchiveCodec.decode(""))
    }

    @Test
    fun archiveCodecRoundTripsSpecialCharactersAndRejectsCorruption() {
        val memory = MemoryCatalog.achievementUnlocked(date, AchievementCatalog.FIRST_STEPS_ID, 1L)
            .copy(
                title = "100% | Ready",
                description = "Line one\nLine two | percent %25",
                milestone = "A|B%C",
            )

        val encoded = MemoryArchiveCodec.encode(memory)
        val decoded = MemoryArchiveCodec.decode(encoded)

        assertEquals(memory, decoded)
        assertNull(MemoryArchiveCodec.decode(encoded.replace("%25", "%2")))
        assertNull(MemoryArchiveCodec.decode(encoded.substringBeforeLast('|')))
    }

    @Test
    fun legacyQuestClaimsBecomeDeterministicQuestMemories() {
        val claims = listOf(
            QuestClaimRecord(
                date = "2026-12-24",
                questId = DailyQuestCatalog.DAILY_CHECK_IN_ID,
                rewardXp = 10,
                claimedAtEpochMillis = 1_000L,
            ),
            QuestClaimRecord(
                date = "2026-12-24",
                questId = DailyQuestCatalog.VISIT_QUESTS_ID,
                rewardXp = 10,
                claimedAtEpochMillis = 2_000L,
            ),
        )

        val memories = EchoArchiveEngine.normalize(MemoryCatalog.fromQuestClaims(claims))

        assertEquals(2, memories.size)
        assertEquals(
            setOf(
                MemoryCatalog.questClaimed("2026-12-24", DailyQuestCatalog.DAILY_CHECK_IN_ID, 10).id,
                MemoryCatalog.questClaimed("2026-12-24", DailyQuestCatalog.VISIT_QUESTS_ID, 10).id,
            ),
            memories.map { it.id }.toSet(),
        )
        assertTrue(memories.all { it.eventType == MemoryEventType.QUEST_CLAIMED })
    }

    @Test
    fun bondArchiveMemoriesRecordsOnlySignificantChanges() {
        val initial = BondState()
        val firstInteraction = BondState(
            totalPoints = 1L,
            interactionDate = date,
            interactionsToday = 1,
            greetingDate = date,
        )

        assertTrue(
            bondArchiveMemories(
                saved = false,
                previous = initial,
                updated = firstInteraction,
                today = date,
                recordedAtEpochMillis = 1L,
            ).isEmpty(),
        )
        assertEquals(
            listOf(MemoryEventType.FIRST_INTERACTION),
            bondArchiveMemories(
                saved = true,
                previous = initial,
                updated = firstInteraction,
                today = date,
                recordedAtEpochMillis = 1L,
            ).map { it.eventType },
        )

        val repeatInteraction = firstInteraction.copy(interactionsToday = 2)
        assertTrue(
            bondArchiveMemories(
                saved = true,
                previous = firstInteraction,
                updated = repeatInteraction,
                today = date,
                recordedAtEpochMillis = 2L,
            ).isEmpty(),
        )

        val levelUp = BondState(totalPoints = 25L)
        assertEquals(
            listOf(MemoryEventType.BOND_MILESTONE),
            bondArchiveMemories(
                saved = true,
                previous = BondState(totalPoints = 24L),
                updated = levelUp,
                today = date,
                recordedAtEpochMillis = 3L,
            ).map { it.eventType },
        )

        val nearCap = BondState(
            totalPoints = 10L,
            interactionDate = date,
            interactionsToday = BondCatalog.DAILY_INTERACTION_CAP - 1,
        )
        val capped = nearCap.copy(interactionsToday = BondCatalog.DAILY_INTERACTION_CAP)
        assertEquals(
            listOf(MemoryEventType.COMPANION_MILESTONE),
            bondArchiveMemories(
                saved = true,
                previous = nearCap,
                updated = capped,
                today = date,
                recordedAtEpochMillis = 4L,
            ).map { it.eventType },
        )
        assertTrue(
            bondArchiveMemories(
                saved = true,
                previous = capped,
                updated = capped,
                today = date,
                recordedAtEpochMillis = 5L,
            ).isEmpty(),
        )
    }

    @Test
    fun questClaimArchiveMemoriesRecordsOnlySuccessfulClaims() {
        assertTrue(
            questClaimArchiveMemories(
                result = ClaimResult.ALREADY_CLAIMED,
                saved = true,
                date = date,
                questId = DailyQuestCatalog.DAILY_CHECK_IN_ID,
                rewardXp = 10,
                allDailyQuestsClaimed = false,
                recordedAtEpochMillis = 1L,
            ).isEmpty(),
        )
        assertTrue(
            questClaimArchiveMemories(
                result = ClaimResult.CLAIMED,
                saved = false,
                date = date,
                questId = DailyQuestCatalog.DAILY_CHECK_IN_ID,
                rewardXp = 10,
                allDailyQuestsClaimed = false,
                recordedAtEpochMillis = 1L,
            ).isEmpty(),
        )

        val claimOnly = questClaimArchiveMemories(
            result = ClaimResult.CLAIMED,
            saved = true,
            date = date,
            questId = DailyQuestCatalog.DAILY_CHECK_IN_ID,
            rewardXp = 10,
            allDailyQuestsClaimed = false,
            recordedAtEpochMillis = 1L,
        )
        assertEquals(listOf(MemoryEventType.QUEST_CLAIMED), claimOnly.map { it.eventType })
        assertEquals("+10 XP", claimOnly.single().milestone)

        val allClaimed = questClaimArchiveMemories(
            result = ClaimResult.CLAIMED,
            saved = true,
            date = date,
            questId = DailyQuestCatalog.QUICK_BALL_READY_ID,
            rewardXp = 15,
            allDailyQuestsClaimed = true,
            recordedAtEpochMillis = 1L,
        )
        assertEquals(
            listOf(MemoryEventType.QUEST_CLAIMED, MemoryEventType.QUEST_MILESTONE),
            allClaimed.map { it.eventType },
        )
        assertTrue(allClaimed.last().important)
    }

    @Test
    fun achievementArchiveMemoriesRecordsNewlyUnlockedInCatalogOrder() {
        assertTrue(
            achievementArchiveMemories(
                saved = false,
                newlyUnlockedIds = setOf(AchievementCatalog.FIRST_STEPS_ID),
                date = date,
                recordedAtEpochMillis = 1L,
            ).isEmpty(),
        )

        val memories = achievementArchiveMemories(
            saved = true,
            newlyUnlockedIds = linkedSetOf(
                AchievementCatalog.RISING_STAR_ID,
                AchievementCatalog.FIRST_STEPS_ID,
            ),
            date = date,
            recordedAtEpochMillis = 1L,
        )

        assertEquals(
            listOf(
                AchievementCatalog.FIRST_STEPS_ID,
                AchievementCatalog.RISING_STAR_ID,
            ),
            memories.map { it.id.substringAfterLast('|') },
        )
        assertTrue(memories.all { it.eventType == MemoryEventType.ACHIEVEMENT_UNLOCK })
        assertTrue(memories.all { it.important })
    }

    @Test
    fun progressionArchiveMemoriesRecordsEveryCrossedLevel() {
        assertTrue(
            progressionArchiveMemories(
                saved = false,
                previousLevel = 1,
                newLevel = 2,
                date = date,
                recordedAtEpochMillis = 1L,
            ).isEmpty(),
        )
        assertTrue(
            progressionArchiveMemories(
                saved = true,
                previousLevel = 1,
                newLevel = 1,
                date = date,
                recordedAtEpochMillis = 1L,
            ).isEmpty(),
        )

        val memories = progressionArchiveMemories(
            saved = true,
            previousLevel = 1,
            newLevel = 3,
            date = date,
            recordedAtEpochMillis = 1L,
        )

        assertEquals(listOf("player_level_up|2", "player_level_up|3"), memories.map { it.id })
        assertEquals(listOf("Level 2", "Level 3"), memories.map { it.milestone })
    }

    @Test
    fun dailyRitualArchiveMemoriesRecordsCompletionsAndAllCompleteMilestone() {
        assertTrue(
            dailyRitualArchiveMemories(
                saved = true,
                result = DailyRitualCompletionResult.ALREADY_COMPLETED,
                date = date,
                ritualId = DailyRitualId.MORNING_GREETING,
                allRitualsComplete = false,
                recordedAtEpochMillis = 1L,
            ).isEmpty(),
        )
        assertTrue(
            dailyRitualArchiveMemories(
                saved = false,
                result = DailyRitualCompletionResult.COMPLETED,
                date = date,
                ritualId = DailyRitualId.MORNING_GREETING,
                allRitualsComplete = false,
                recordedAtEpochMillis = 1L,
            ).isEmpty(),
        )

        val oneRitual = dailyRitualArchiveMemories(
            saved = true,
            result = DailyRitualCompletionResult.COMPLETED,
            date = date,
            ritualId = DailyRitualId.MORNING_GREETING,
            allRitualsComplete = false,
            recordedAtEpochMillis = 1L,
        )
        assertEquals(listOf(MemoryEventType.DAILY_RITUAL_COMPLETED), oneRitual.map { it.eventType })

        val allRituals = dailyRitualArchiveMemories(
            saved = true,
            result = DailyRitualCompletionResult.COMPLETED,
            date = date,
            ritualId = DailyRitualId.DAILY_REFLECTION,
            allRitualsComplete = true,
            recordedAtEpochMillis = 1L,
        )
        assertEquals(
            listOf(
                MemoryEventType.DAILY_RITUAL_COMPLETED,
                MemoryEventType.DAILY_RITUALS_COMPLETE,
            ),
            allRituals.map { it.eventType },
        )
        assertTrue(allRituals.last().important)
    }
}
