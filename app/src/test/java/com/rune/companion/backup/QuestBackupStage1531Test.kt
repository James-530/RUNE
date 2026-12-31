package com.rune.companion.backup

import com.rune.companion.bond.BondEngine
import com.rune.companion.bond.BondState
import com.rune.companion.progression.ProgressionEngine
import com.rune.companion.progression.ProgressionState
import com.rune.companion.quests.DailyQuestCatalog
import com.rune.companion.quests.DailyQuestState
import com.rune.companion.quests.QuestClaimRecord
import com.rune.companion.quests.QuestPresentationEngine
import com.rune.companion.quests.QuestPresentationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestBackupStage1531Test {
    private fun restoredQuests(data: BackupData): Pair<BackupData, DailyQuestState> {
        val encoded = BackupCodec.encode(
            RuneBackup(exportedAtEpochMillis = 5_000L, data = data),
        )
        val decoded = BackupCodec.decode(encoded)
        val validated = BackupValidator.validate(decoded)
        val quests = validated.quests
        val state = DailyQuestState(
            activeDate = quests.activeDate,
            progressByQuestId = quests.progress,
            claims = quests.claims.map { claim ->
                QuestClaimRecord(
                    date = claim.date,
                    questId = claim.questId,
                    rewardXp = claim.rewardXp,
                    claimedAtEpochMillis = claim.claimedAtEpochMillis,
                )
            },
        )
        return validated to state
    }

    @Test
    fun backupRoundTripPreservesQuestProgressClaimsAndPresentationStates() {
        val (validated, state) = restoredQuests(BackupTestFixtures.dataA())
        val quests = validated.quests

        assertEquals("2026-12-24", quests.activeDate)
        assertEquals(1, quests.progress["daily_check_in"])
        assertEquals(1, quests.progress["visit_quests"])
        assertEquals(1, quests.progress["quick_ball_ready"])
        assertEquals(2, quests.claims.size)

        val presentation = QuestPresentationEngine.build(state, DailyQuestCatalog.quests)
        assertEquals(3, presentation.overview.completedCount)
        assertEquals(2, presentation.overview.claimedCount)
        assertEquals(1, presentation.overview.rewardReadyCount)
        assertEquals(0, presentation.overview.remainingCount)
        assertTrue(presentation.overview.allDailyQuestsCompleted)
        assertFalse(presentation.overview.allDailyQuestsClaimed)
        assertEquals(20L, presentation.overview.totalXpEarnedFromQuests)

        val ready = presentation.items.single {
            it.quest.definition.id == DailyQuestCatalog.QUICK_BALL_READY_ID
        }
        assertEquals(QuestPresentationStatus.REWARD_READY, ready.status)
        assertEquals(15, ready.rewardXp)
        val claimed = presentation.items.first {
            it.quest.definition.id == DailyQuestCatalog.DAILY_CHECK_IN_ID
        }
        assertEquals(QuestPresentationStatus.CLAIMED, claimed.status)
    }

    @Test
    fun restoredClaimsDoNotDuplicateXpOrBondOnSynchronization() {
        val (validated, state) = restoredQuests(BackupTestFixtures.dataA())
        val restoredClaims = state.claims

        val progression = ProgressionEngine.syncClaims(
            ProgressionState(
                totalXp = validated.progression.totalXp,
                processedClaimKeys = validated.progression.processedClaimKeys,
                pendingLevelUp = null,
            ),
            restoredClaims,
        )
        assertEquals(120L, progression.state.totalXp)
        assertEquals(validated.progression.processedClaimKeys, progression.state.processedClaimKeys)

        val bond = BondEngine.synchronizeClaims(
            BondState(
                totalPoints = validated.bond.totalPoints,
                processedClaimKeys = validated.bond.processedClaimKeys,
            ),
            restoredClaims,
        )
        assertEquals(30L, bond.totalPoints)
        assertEquals(validated.bond.processedClaimKeys, bond.processedClaimKeys)
    }
}
