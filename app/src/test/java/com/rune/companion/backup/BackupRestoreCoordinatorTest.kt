package com.rune.companion.backup

import com.rune.companion.customization.CustomizationCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class BackupRestoreCoordinatorTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val previous: BackupData = BackupTestFixtures.dataA().copy(
        customization = BackupCustomization(),
    )
    private val target: BackupData = BackupTestFixtures.dataB()
    private val mixed: BackupData = target.copy(
        bond = target.bond.copy(totalPoints = 999L),
    )

    private fun journalStore(): FileRestoreJournalStore =
        FileRestoreJournalStore(temporaryFolder.root)

    private fun journalFile(): File =
        File(temporaryFolder.root, FileRestoreJournalStore.JOURNAL_FILE_NAME)

    @Test
    fun successfulRestore_appliesTargetVerifiesAndRemovesJournal() {
        val store = FakeStateStore(previous)
        val journal = journalStore()

        val result = BackupRestoreCoordinator(store, journal).restore(target)

        assertEquals(RestoreResult.SUCCESS, result)
        assertEquals(target, store.current)
        assertEquals(listOf(target), store.applied)
        assertFalse(journalFile().exists())
    }

    @Test
    fun successfulRestore_preservesBondMomentDates() {
        val targetWithMoments = target.copy(
            bond = target.bond.copy(
                greetingDate = "2026-12-25",
                questInteractionDate = "2026-12-24",
            ),
        )
        val store = FakeStateStore(previous)
        val journal = journalStore()

        val result = BackupRestoreCoordinator(store, journal).restore(targetWithMoments)

        assertEquals(RestoreResult.SUCCESS, result)
        assertEquals(targetWithMoments, store.current)
        assertEquals("2026-12-25", store.current.bond.greetingDate)
        assertEquals("2026-12-24", store.current.bond.questInteractionDate)
    }

    @Test
    fun successfulRestore_preservesDailyRitualsAndProcessedRitualKeys() {
        val targetWithRituals = target.copy(
            bond = target.bond.copy(
                processedRitualKeys = linkedSetOf("2026-12-25|morning_greeting"),
            ),
            dailyRituals = BackupDailyRituals(
                activeDate = "2026-12-25",
                completedIds = linkedSetOf("morning_greeting", "daily_reflection"),
            ),
        )
        val store = FakeStateStore(previous)
        val journal = journalStore()

        val result = BackupRestoreCoordinator(store, journal).restore(targetWithRituals)

        assertEquals(RestoreResult.SUCCESS, result)
        assertEquals(targetWithRituals, store.current)
        assertEquals("2026-12-25", store.current.dailyRituals.activeDate)
        assertEquals(
            setOf("morning_greeting", "daily_reflection"),
            store.current.dailyRituals.completedIds,
        )
        assertEquals(
            setOf("2026-12-25|morning_greeting"),
            store.current.bond.processedRitualKeys,
        )
    }

    @Test
    fun successfulRestore_ofOldBackupDefaultsRitualStateToEmpty() {
        val oldTarget = target.copy(
            bond = target.bond.copy(processedRitualKeys = emptySet()),
            dailyRituals = BackupDailyRituals(),
        )
        val previousWithRituals = previous.copy(
            dailyRituals = BackupDailyRituals(
                activeDate = "2026-12-24",
                completedIds = linkedSetOf("morning_greeting"),
            ),
        )
        val store = FakeStateStore(previousWithRituals)
        val journal = journalStore()

        val result = BackupRestoreCoordinator(store, journal).restore(oldTarget)

        assertEquals(RestoreResult.SUCCESS, result)
        assertEquals(oldTarget, store.current)
        assertEquals(BackupDailyRituals(), store.current.dailyRituals)
    }

    @Test
    fun failureMidway_rollsBackAllStoresAndRemovesJournal() {
        val store = FakeStateStore(previous)
        store.applyBehavior = { fake, call, data ->
            if (call == 1) {
                fake.current = mixed
                false
            } else {
                fake.current = data
                true
            }
        }
        val journal = journalStore()

        val result = BackupRestoreCoordinator(store, journal).restore(target)

        assertEquals(RestoreResult.FAILED_ROLLED_BACK, result)
        assertEquals(previous, store.current)
        assertEquals(listOf(target, previous), store.applied)
        assertFalse(journalFile().exists())
    }

    @Test
    fun verificationFailure_rollsBackToPreviousState() {
        val store = FakeStateStore(previous)
        store.applyBehavior = { fake, call, data ->
            if (call == 1) {
                fake.current = mixed
                true
            } else {
                fake.current = data
                true
            }
        }
        val journal = journalStore()

        val result = BackupRestoreCoordinator(store, journal).restore(target)

        assertEquals(RestoreResult.FAILED_ROLLED_BACK, result)
        assertEquals(previous, store.current)
        assertEquals(listOf(target, previous), store.applied)
        assertFalse(journalFile().exists())
    }

    @Test
    fun failedRollback_retainsJournalAndReportsPendingRecovery() {
        val store = FakeStateStore(previous)
        store.applyBehavior = { fake, call, _ ->
            if (call == 1) {
                fake.current = target
                false
            } else {
                fake.current = mixed
                false
            }
        }
        val journal = journalStore()

        val result = BackupRestoreCoordinator(store, journal).restore(target)

        assertEquals(RestoreResult.FAILED_ROLLBACK_PENDING, result)
        assertEquals(mixed, store.current)
        assertTrue(journalFile().exists())
        assertTrue(journal.read() is JournalReadResult.Valid)
    }

    @Test
    fun restoreAbortsBeforeTouchingStoresIfJournalCannotBeWritten() {
        val store = FakeStateStore(previous)
        val failingJournal = object : RestoreJournalStore {
            override fun write(journal: BackupJournal): Boolean = false
            override fun read(): JournalReadResult = JournalReadResult.Missing
            override fun delete(): Boolean = true
        }

        val result = BackupRestoreCoordinator(store, failingJournal).restore(target)

        assertEquals(RestoreResult.ABORTED, result)
        assertEquals(previous, store.current)
        assertTrue(store.applied.isEmpty())
    }

    @Test
    fun crashRecoveryAfterPartialApplication_restoresPreviousState() {
        val store = FakeStateStore(mixed)
        val journal = journalStore()
        assertTrue(journal.write(BackupJournal(previous, target)))

        val result = BackupRestoreCoordinator(store, journal).recover()

        assertEquals(RecoveryResult.ROLLED_BACK, result)
        assertEquals(previous, store.current)
        assertEquals(listOf(previous), store.applied)
        assertFalse(journalFile().exists())
    }

    @Test
    fun recover_normalizesJournalCosmeticIdsWithoutAvailableArtwork() {
        val store = FakeStateStore(mixed)
        val journal = journalStore()
        assertTrue(journal.write(BackupJournal(BackupTestFixtures.dataA(), target)))

        val result = BackupRestoreCoordinator(store, journal).recover()

        assertEquals(RecoveryResult.ROLLED_BACK, result)
        assertEquals(previous, store.current)
        assertFalse(journalFile().exists())
    }

    @Test
    fun recover_preservesAvailableCosmeticIds() {
        val store = AvailableIdsStateStore(mixed)
        val journal = journalStore()
        assertTrue(journal.write(BackupJournal(BackupTestFixtures.dataA(), target)))

        val result = BackupRestoreCoordinator(store, journal).recover()

        assertEquals(RecoveryResult.ROLLED_BACK, result)
        assertEquals(BackupTestFixtures.dataA(), store.current)
        assertFalse(journalFile().exists())
    }

    @Test
    fun crashRecoveryAfterAllWrites_keepsTargetAndRemovesJournal() {
        val store = FakeStateStore(target)
        val journal = journalStore()
        assertTrue(journal.write(BackupJournal(previous, target)))

        val result = BackupRestoreCoordinator(store, journal).recover()

        assertEquals(RecoveryResult.COMPLETED_TARGET, result)
        assertEquals(target, store.current)
        assertTrue(store.applied.isEmpty())
        assertFalse(journalFile().exists())
    }

    @Test
    fun crashRecoveryWithPreviousStateIntact_removesJournal() {
        val store = FakeStateStore(previous)
        val journal = journalStore()
        assertTrue(journal.write(BackupJournal(previous, target)))

        val result = BackupRestoreCoordinator(store, journal).recover()

        assertEquals(RecoveryResult.PREVIOUS_INTACT, result)
        assertEquals(previous, store.current)
        assertTrue(store.applied.isEmpty())
        assertFalse(journalFile().exists())
    }

    @Test
    fun crashRecoveryWhenRollbackFails_retainsJournal() {
        val store = FakeStateStore(mixed)
        store.applyBehavior = { fake, _, _ ->
            fake.current = mixed
            false
        }
        val journal = journalStore()
        assertTrue(journal.write(BackupJournal(previous, target)))

        val result = BackupRestoreCoordinator(store, journal).recover()

        assertEquals(RecoveryResult.BLOCKED, result)
        assertEquals(mixed, store.current)
        assertTrue(journalFile().exists())
    }

    @Test
    fun corruptedJournalNeverModifiesStoresAndIsRetained() {
        val store = FakeStateStore(mixed)
        val journal = journalStore()
        journalFile().writeText("{not valid json")

        val result = BackupRestoreCoordinator(store, journal).recover()

        assertEquals(RecoveryResult.BLOCKED, result)
        assertEquals(mixed, store.current)
        assertTrue(store.applied.isEmpty())
        assertTrue(journalFile().exists())
        assertEquals(JournalReadResult.Corrupted, journal.read())
    }

    @Test
    fun recoveryWithoutJournal_isNoOp() {
        val store = FakeStateStore(previous)

        val result = BackupRestoreCoordinator(store, journalStore()).recover()

        assertEquals(RecoveryResult.NO_JOURNAL, result)
        assertEquals(previous, store.current)
        assertTrue(store.applied.isEmpty())
    }

    @Test
    fun restoreAbortsIfJournalAlreadyExists() {
        val store = FakeStateStore(previous)
        val journal = journalStore()
        assertTrue(journal.write(BackupJournal(previous, target)))

        val result = BackupRestoreCoordinator(store, journal).restore(target)

        assertEquals(RestoreResult.ABORTED, result)
        assertEquals(previous, store.current)
        assertTrue(store.applied.isEmpty())
    }

    @Test
    fun restoreRejectsInvalidTargetBeforeWritingJournal() {
        val store = FakeStateStore(previous)
        val invalidTarget = target.copy(
            reminder = target.reminder.copy(hour = 25),
        )

        val result = BackupRestoreCoordinator(store, journalStore()).restore(invalidTarget)

        assertEquals(RestoreResult.ABORTED, result)
        assertEquals(previous, store.current)
        assertTrue(store.applied.isEmpty())
        assertFalse(journalFile().exists())
    }

    @Test
    fun recoveryWithSemanticallyInvalidJournalBlocksAndRetainsIt() {
        val store = FakeStateStore(mixed)
        val journal = journalStore()
        val invalidTarget = target.copy(
            quickBall = target.quickBall.copy(xFraction = 2f),
        )
        journalFile().writeText(
            BackupCodec.encodeJournal(BackupJournal(previous, invalidTarget)),
        )

        val result = BackupRestoreCoordinator(store, journal).recover()

        assertEquals(RecoveryResult.BLOCKED, result)
        assertEquals(mixed, store.current)
        assertTrue(store.applied.isEmpty())
        assertTrue(journalFile().exists())
    }

    @Test
    fun restoreAppliesAndVerifiesCustomization() {
        val store = FakeStateStore(target)

        val result = BackupRestoreCoordinator(store, journalStore()).restore(previous)

        assertEquals(RestoreResult.SUCCESS, result)
        assertEquals(BackupCustomization(), store.current.customization)
    }

    @Test
    fun restoreSanitizesInvalidCustomizationBeforeApply() {
        val store = FakeStateStore(previous)
        val targetWithInvalidCustomization = target.copy(
            customization = BackupCustomization(
                equippedOutfit = "unknown_outfit",
                equippedHeadAccessory = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
                equippedEffect = CustomizationCatalog.EFFECT_SOFT_GLOW_ID,
            ),
        )

        val result = BackupRestoreCoordinator(store, journalStore())
            .restore(targetWithInvalidCustomization)

        assertEquals(RestoreResult.SUCCESS, result)
        assertEquals(BackupCustomization(), store.current.customization)
    }

    @Test
    fun restoreFailure_rollsBackCustomizationState() {
        val store = FakeStateStore(previous)
        val partiallyApplied = target.copy(
            customization = BackupCustomization(
                equippedOutfit = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            ),
        )
        store.applyBehavior = { fake, call, data ->
            if (call == 1) {
                fake.current = partiallyApplied
                false
            } else {
                fake.current = data
                true
            }
        }

        val result = BackupRestoreCoordinator(store, journalStore()).restore(target)

        assertEquals(RestoreResult.FAILED_ROLLED_BACK, result)
        assertEquals(previous.customization, store.current.customization)
        assertEquals(previous, store.current)
    }

    @Test
    fun restoreReportsRecoveryRequiredIfJournalCannotBeDeleted() {
        val store = FakeStateStore(previous)
        val realJournal = journalStore()
        val undeletableJournal = object : RestoreJournalStore {
            override fun write(journal: BackupJournal): Boolean = realJournal.write(journal)
            override fun read(): JournalReadResult = realJournal.read()
            override fun delete(): Boolean = false
        }

        val result = BackupRestoreCoordinator(store, undeletableJournal).restore(target)

        assertEquals(RestoreResult.FAILED_ROLLBACK_PENDING, result)
        assertEquals(target, store.current)
        assertTrue(journalFile().exists())
    }

    private open class FakeStateStore(var current: BackupData) : BackupStateStore {
        val applied = mutableListOf<BackupData>()
        var applyBehavior: (FakeStateStore, Int, BackupData) -> Boolean =
            { fake, _, data ->
                fake.current = data
                true
            }

        override fun capture(): BackupData = current

        override fun availableItemIds(): Set<String> = setOf(
            CustomizationCatalog.DEFAULT_OUTFIT_ID,
            CustomizationCatalog.DEFAULT_HEAD_ACCESSORY_ID,
            CustomizationCatalog.DEFAULT_EFFECT_ID,
        )

        override fun apply(data: BackupData): Boolean {
            applied.add(data)
            return applyBehavior(this, applied.size, data)
        }
    }

    private class AvailableIdsStateStore(current: BackupData) : FakeStateStore(current) {
        override fun availableItemIds(): Set<String> = setOf(
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            CustomizationCatalog.HEAD_ACCESSORY_HALO_RING_ID,
            CustomizationCatalog.EFFECT_QUEST_SPARK_ID,
        )
    }
}
