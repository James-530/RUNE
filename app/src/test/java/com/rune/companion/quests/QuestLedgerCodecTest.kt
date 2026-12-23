package com.rune.companion.quests

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestLedgerCodecTest {
    @Test
    fun encodeAndDecode_roundTripsClaimRecords() {
        val first = QuestClaimRecord(
            date = "2026-12-23",
            questId = "daily_check_in",
            rewardXp = 10,
            claimedAtEpochMillis = 1_766_500_000_000L,
        )
        val second = QuestClaimRecord(
            date = "2026-12-23",
            questId = "quick_ball_ready",
            rewardXp = 15,
            claimedAtEpochMillis = 1_766_500_100_000L,
        )

        assertEquals(
            "2026-12-23|daily_check_in|10|1766500000000",
            QuestLedgerCodec.encode(first),
        )
        assertEquals(first, QuestLedgerCodec.decodeEntry(QuestLedgerCodec.encode(first)))

        val encoded = QuestLedgerCodec.encodeAll(listOf(first, second))
        val decoded = QuestLedgerCodec.decode(encoded)
        assertEquals(setOf(first, second), decoded.toSet())
    }

    @Test
    fun decode_emptyCollection_returnsEmptyList() {
        assertTrue(QuestLedgerCodec.decode(emptyList()).isEmpty())
        assertTrue(QuestLedgerCodec.decode(listOf("")).isEmpty())
    }

    @Test
    fun decode_skipsMalformedEntries() {
        val valid = QuestClaimRecord(
            date = "2026-12-23",
            questId = "visit_quests",
            rewardXp = 10,
            claimedAtEpochMillis = 123L,
        )
        val entries = listOf(
            "too|few",
            "2026-12-23||10|123",
            "|visit_quests|10|123",
            "2026-12-23|visit_quests|ten|123",
            "2026-12-23|visit_quests|10|not-a-time",
            "2026-12-23|visit_quests|-1|123",
            "2026-12-23|visit_quests|10|-1",
            "2026-12-23|visit_quests|10|123",
            "2026-12-23|visit_quests|10|123|extra",
        )

        assertEquals(listOf(valid), QuestLedgerCodec.decode(entries))
    }

    @Test
    fun encodeAll_deduplicatesIdenticalRecords() {
        val record = QuestClaimRecord(
            date = "2026-12-23",
            questId = "daily_check_in",
            rewardXp = 10,
            claimedAtEpochMillis = 999L,
        )

        assertEquals(1, QuestLedgerCodec.encodeAll(listOf(record, record)).size)
    }
}
