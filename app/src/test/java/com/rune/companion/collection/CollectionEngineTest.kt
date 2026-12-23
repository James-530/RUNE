package com.rune.companion.collection

import com.rune.companion.quests.DailyQuestCatalog
import com.rune.companion.quests.QuestClaimRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CollectionEngineTest {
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

    @Test
    fun emptyClaims_produceEmptyArchive() {
        val archive = CollectionEngine.buildArchive(emptyList())

        assertTrue(archive.days.isEmpty())
        assertEquals(0, archive.totalEchoes)
        assertEquals(0, archive.activeDays)
    }

    @Test
    fun claimsAreGroupedByDate() {
        val archive = CollectionEngine.buildArchive(
            listOf(
                claim(
                    date = "2026-12-23",
                    questId = DailyQuestCatalog.DAILY_CHECK_IN_ID,
                    claimedAtEpochMillis = 1_000L,
                ),
                claim(
                    date = "2026-12-23",
                    questId = DailyQuestCatalog.VISIT_QUESTS_ID,
                    rewardXp = 10,
                    claimedAtEpochMillis = 2_000L,
                ),
                claim(
                    date = "2026-12-22",
                    questId = DailyQuestCatalog.QUICK_BALL_READY_ID,
                    rewardXp = 15,
                    claimedAtEpochMillis = 500L,
                ),
            ),
        )

        assertEquals(2, archive.days.size)
        assertEquals("2026-12-23", archive.days[0].date)
        assertEquals(2, archive.days[0].echoes.size)
        assertEquals("2026-12-22", archive.days[1].date)
        assertEquals(1, archive.days[1].echoes.size)
    }

    @Test
    fun dayGroups_areOrderedNewestFirst() {
        val archive = CollectionEngine.buildArchive(
            listOf(
                claim(date = "2026-12-21", questId = "quest_a", claimedAtEpochMillis = 100L),
                claim(date = "2026-12-23", questId = "quest_a", claimedAtEpochMillis = 300L),
                claim(date = "2026-12-22", questId = "quest_a", claimedAtEpochMillis = 200L),
            ),
        )

        assertEquals(
            listOf("2026-12-23", "2026-12-22", "2026-12-21"),
            archive.days.map { it.date },
        )
    }

    @Test
    fun echoesWithinDay_areOrderedNewestFirstWithStableTieBreak() {
        val archive = CollectionEngine.buildArchive(
            listOf(
                claim(
                    date = "2026-12-23",
                    questId = "quest_b",
                    claimedAtEpochMillis = 2_000L,
                ),
                claim(
                    date = "2026-12-23",
                    questId = "quest_c",
                    claimedAtEpochMillis = 1_000L,
                ),
                claim(
                    date = "2026-12-23",
                    questId = "quest_a",
                    claimedAtEpochMillis = 1_000L,
                ),
                claim(
                    date = "2026-12-23",
                    questId = "quest_d",
                    claimedAtEpochMillis = 3_000L,
                ),
            ),
        )

        assertEquals(
            listOf("quest_d", "quest_b", "quest_a", "quest_c"),
            archive.days.single().echoes.map { it.questId },
        )
    }

    @Test
    fun summaryCountsTotalEchoesAndActiveDays() {
        val archive = CollectionEngine.buildArchive(
            listOf(
                claim(date = "2026-12-21", questId = "quest_a", claimedAtEpochMillis = 100L),
                claim(date = "2026-12-22", questId = "quest_a", claimedAtEpochMillis = 200L),
                claim(date = "2026-12-22", questId = "quest_b", claimedAtEpochMillis = 300L),
                claim(date = "2026-12-23", questId = "quest_a", claimedAtEpochMillis = 400L),
            ),
        )

        assertEquals(4, archive.totalEchoes)
        assertEquals(3, archive.activeDays)
    }

    @Test
    fun duplicateClaimsWithSameDateAndQuestId_areCountedOnce() {
        val archive = CollectionEngine.buildArchive(
            listOf(
                claim(
                    date = "2026-12-23",
                    questId = DailyQuestCatalog.DAILY_CHECK_IN_ID,
                    rewardXp = 10,
                    claimedAtEpochMillis = 2_000L,
                ),
                claim(
                    date = "2026-12-23",
                    questId = DailyQuestCatalog.DAILY_CHECK_IN_ID,
                    rewardXp = 99,
                    claimedAtEpochMillis = 1_000L,
                ),
                claim(
                    date = "2026-12-22",
                    questId = DailyQuestCatalog.DAILY_CHECK_IN_ID,
                    rewardXp = 10,
                    claimedAtEpochMillis = 500L,
                ),
            ),
        )

        assertEquals(2, archive.totalEchoes)
        assertEquals(2, archive.activeDays)
        val retained = archive.days.first { it.date == "2026-12-23" }.echoes.single()
        assertEquals(1_000L, retained.claimedAtEpochMillis)
        assertEquals(99, retained.rewardXp)
    }

    @Test
    fun unknownQuestIds_arePreserved() {
        val archive = CollectionEngine.buildArchive(
            listOf(
                claim(
                    date = "2026-12-23",
                    questId = "future_quest_id",
                    rewardXp = 25,
                    claimedAtEpochMillis = 5_000L,
                ),
            ),
        )

        val echo = archive.days.single().echoes.single()
        assertEquals("future_quest_id", echo.questId)
        assertEquals(25, echo.rewardXp)
        assertEquals(5_000L, echo.claimedAtEpochMillis)
    }

    @Test
    fun echoFields_matchSourceClaim() {
        val archive = CollectionEngine.buildArchive(
            listOf(
                claim(
                    date = "2026-12-23",
                    questId = DailyQuestCatalog.QUICK_BALL_READY_ID,
                    rewardXp = 15,
                    claimedAtEpochMillis = 123_456L,
                ),
            ),
        )

        val echo = archive.days.single().echoes.single()
        assertEquals("2026-12-23", echo.date)
        assertEquals(DailyQuestCatalog.QUICK_BALL_READY_ID, echo.questId)
        assertEquals(15, echo.rewardXp)
        assertEquals(123_456L, echo.claimedAtEpochMillis)
    }

    @Test
    fun zeroAndLargeTimestamps_areHandledSafely() {
        val archive = CollectionEngine.buildArchive(
            listOf(
                claim(date = "2026-12-23", questId = "quest_a", claimedAtEpochMillis = 0L),
                claim(
                    date = "2026-12-23",
                    questId = "quest_b",
                    claimedAtEpochMillis = Long.MAX_VALUE,
                ),
            ),
        )

        assertEquals(2, archive.totalEchoes)
        assertEquals(
            listOf("quest_b", "quest_a"),
            archive.days.single().echoes.map { it.questId },
        )
        assertEquals(Long.MAX_VALUE, archive.days.single().echoes.first().claimedAtEpochMillis)
    }

    @Test
    fun sameQuestOnDifferentDates_remainsSeparateEchoes() {
        val archive = CollectionEngine.buildArchive(
            listOf(
                claim(date = "2026-12-22", questId = "quest_a", claimedAtEpochMillis = 100L),
                claim(date = "2026-12-23", questId = "quest_a", claimedAtEpochMillis = 200L),
            ),
        )

        assertEquals(2, archive.totalEchoes)
        assertEquals(2, archive.activeDays)
        assertEquals(
            listOf("2026-12-23", "2026-12-22"),
            archive.days.map { it.date },
        )
    }
}
