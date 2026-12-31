package com.rune.companion.backup

import com.rune.companion.achievements.AchievementCatalog
import com.rune.companion.customization.CustomizationCatalog
import com.rune.companion.memory.EchoArchiveEngine
import com.rune.companion.memory.MemoryCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class MemoryBackupTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun backupMemory(
        date: String = "2026-12-31",
        timestamp: Long = 1_000L,
    ): BackupMemory {
        val entry = MemoryCatalog.questClaimed(
            date = date,
            questId = "daily_check_in",
            rewardXp = 10,
            recordedAtEpochMillis = timestamp,
        )
        return BackupMemory(
            id = entry.id,
            eventType = entry.eventType.key,
            title = entry.title,
            description = entry.description,
            date = entry.date,
            milestone = entry.milestone,
            recordedAtEpochMillis = entry.recordedAtEpochMillis,
        )
    }

    private fun dataWith(memories: BackupMemories): BackupData =
        BackupTestFixtures.dataA().copy(
            customization = BackupCustomization(),
            memories = memories,
        )

    private fun assertInvalid(data: BackupData) {
        assertThrows(BackupValidationException::class.java) {
            BackupValidator.validateData(data)
        }
    }

    @Test
    fun memorySectionRoundTripsAndCanonicalizes() {
        val entries = listOf(
            backupMemory(date = "2026-12-30", timestamp = 10L),
            backupMemory(date = "2026-12-31", timestamp = 20L),
            BackupMemory(
                id = MemoryCatalog.achievementUnlocked(
                    "2026-12-31",
                    AchievementCatalog.FIRST_STEPS_ID,
                ).id,
                eventType = "achievement_unlocked",
                title = "First Steps",
                description = "Achievement unlocked: Claim your first quest reward.",
                date = "2026-12-31",
                milestone = "Achievement unlocked",
                recordedAtEpochMillis = 30L,
            ),
        )
        val original = RuneBackup(
            exportedAtEpochMillis = 5_000L,
            data = dataWith(BackupMemories(entries = entries)),
        )

        val encoded = BackupCodec.encode(original)
        val decoded = BackupCodec.decode(encoded)
        val validated = BackupValidator.validate(decoded)
        val summary = BackupValidator.summarize(validated)

        assertTrue(encoded.contains("\"memories\""))
        assertEquals(3, decoded.data.memories.entries.size)
        assertEquals(
            listOf(
                "achievement_unlocked|first_steps",
                "quest_claimed|2026-12-31|daily_check_in",
                "quest_claimed|2026-12-30|daily_check_in",
            ),
            validated.memories.entries.map { it.id },
        )
        assertEquals(3, summary.memoryCount)
        assertEquals(validated, BackupValidator.validateData(validated))
    }

    @Test
    fun legacyBackupWithoutMemoriesDecodesToEmptySection() {
        val encoded = BackupCodec.encode(BackupTestFixtures.backupA())
        val root = BackupJson.parse(encoded) as JsonObject
        val data = root.entries.getValue("data") as JsonObject
        val oldData = JsonObject(data.entries - "memories")
        val oldRoot = JsonObject(root.entries + ("data" to oldData))

        val decoded = BackupCodec.decode(BackupJson.write(oldRoot))
        val validated = BackupValidator.validateData(decoded.data)

        assertEquals(BackupMemories(), decoded.data.memories)
        assertEquals(BackupMemories(), validated.memories)
        assertEquals(0, BackupValidator.summarize(validated).memoryCount)
    }

    @Test
    fun memoryEntryWithoutTimestampDefaultsToZero() {
        val encoded = BackupCodec.encode(
            RuneBackup(
                exportedAtEpochMillis = 1_000L,
                data = dataWith(BackupMemories(entries = listOf(backupMemory()))),
            ),
        )
        val root = BackupJson.parse(encoded) as JsonObject
        val data = root.entries.getValue("data") as JsonObject
        val memories = data.entries.getValue("memories") as JsonObject
        val entries = memories.entries.getValue("entries") as JsonArray
        val entry = entries.values.single() as JsonObject
        val strippedEntry = JsonObject(entry.entries - "recordedAtEpochMillis")
        val strippedMemories = JsonObject(memories.entries + ("entries" to JsonArray(listOf(strippedEntry))))
        val strippedData = JsonObject(data.entries + ("memories" to strippedMemories))
        val strippedRoot = JsonObject(root.entries + ("data" to strippedData))

        val decoded = BackupCodec.decode(BackupJson.write(strippedRoot))

        assertEquals(0L, decoded.data.memories.entries.single().recordedAtEpochMillis)
        assertEquals(1, BackupValidator.validateData(decoded.data).memories.entries.size)
    }

    @Test
    fun invalidMemoryRecordsAreRejected() {
        val valid = backupMemory()

        assertInvalid(
            dataWith(
                BackupMemories(
                    entries = listOf(valid.copy(eventType = "unknown_event")),
                ),
            ),
        )
        assertInvalid(dataWith(BackupMemories(entries = listOf(valid.copy(date = "2026-02-30")))))
        assertInvalid(dataWith(BackupMemories(entries = listOf(valid.copy(id = "bad id")))))
        assertInvalid(
            dataWith(
                BackupMemories(
                    entries = listOf(valid.copy(id = valid.id, eventType = "achievement_unlocked")),
                ),
            ),
        )
        assertInvalid(dataWith(BackupMemories(entries = listOf(valid, valid))))
        assertInvalid(dataWith(BackupMemories(entries = listOf(valid.copy(title = " ")))))
        assertInvalid(dataWith(BackupMemories(entries = listOf(valid.copy(description = "")))))
        assertInvalid(dataWith(BackupMemories(entries = listOf(valid.copy(milestone = " ")))))
        assertInvalid(
            dataWith(
                BackupMemories(
                    entries = listOf(valid.copy(recordedAtEpochMillis = -1L)),
                ),
            ),
        )
        val tooMany = (0..EchoArchiveEngine.MAX_MEMORIES).map { index ->
            val catalogEntry = MemoryCatalog.questClaimed(
                date = "2026-12-31",
                questId = "quest_$index",
                rewardXp = 10,
                recordedAtEpochMillis = index.toLong(),
            )
            BackupMemory(
                id = catalogEntry.id,
                eventType = catalogEntry.eventType.key,
                title = catalogEntry.title,
                description = catalogEntry.description,
                date = catalogEntry.date,
                milestone = catalogEntry.milestone,
                recordedAtEpochMillis = catalogEntry.recordedAtEpochMillis,
            )
        }
        assertInvalid(dataWith(BackupMemories(entries = tooMany)))
    }

    @Test
    fun restorePreservesMemoriesAndLegacyTargetClearsThem() {
        val previous = dataWith(BackupMemories(entries = listOf(backupMemory(timestamp = 1L))))
        val target = dataWith(BackupMemories(entries = listOf(backupMemory(timestamp = 2L))))
        val journal = FileRestoreJournalStore(temporaryFolder.root)

        val successStore = MemoryFakeStateStore(previous)
        val success = BackupRestoreCoordinator(successStore, journal).restore(target)
        assertEquals(RestoreResult.SUCCESS, success)
        assertEquals(target, successStore.current)
        assertEquals(1, successStore.current.memories.entries.size)
        assertFalse(java.io.File(temporaryFolder.root, FileRestoreJournalStore.JOURNAL_FILE_NAME).exists())

        val legacyStore = MemoryFakeStateStore(previous)
        val legacyTarget = target.copy(memories = BackupMemories())
        val legacyResult = BackupRestoreCoordinator(legacyStore, journal).restore(legacyTarget)
        assertEquals(RestoreResult.SUCCESS, legacyResult)
        assertEquals(BackupMemories(), legacyStore.current.memories)
    }

    @Test
    fun failedRestoreRollsBackMemoriesWithoutDuplicatingTarget() {
        val previous = dataWith(BackupMemories(entries = listOf(backupMemory(timestamp = 1L))))
        val target = dataWith(BackupMemories(entries = listOf(backupMemory(timestamp = 2L))))
        val store = MemoryFakeStateStore(previous)
        store.applyBehavior = { fake, call, data ->
            if (call == 1) {
                fake.current = data
                false
            } else {
                fake.current = data
                true
            }
        }
        val journal = FileRestoreJournalStore(temporaryFolder.root)

        val result = BackupRestoreCoordinator(store, journal).restore(target)

        assertEquals(RestoreResult.FAILED_ROLLED_BACK, result)
        assertEquals(previous, store.current)
        assertEquals(1, store.current.memories.entries.size)
        assertEquals(
            previous.memories.entries.single().id,
            store.current.memories.entries.single().id,
        )
        assertFalse(java.io.File(temporaryFolder.root, FileRestoreJournalStore.JOURNAL_FILE_NAME).exists())
    }

    @Test
    fun restoreRejectsDuplicateTargetMemoriesBeforeTouchingStores() {
        val previous = dataWith(BackupMemories(entries = listOf(backupMemory(timestamp = 1L))))
        val duplicate = backupMemory(timestamp = 2L)
        val invalidTarget = dataWith(BackupMemories(entries = listOf(duplicate, duplicate)))
        val store = MemoryFakeStateStore(previous)

        val result = BackupRestoreCoordinator(
            store,
            FileRestoreJournalStore(temporaryFolder.root),
        ).restore(invalidTarget)

        assertEquals(RestoreResult.ABORTED, result)
        assertEquals(previous, store.current)
        assertTrue(store.applied.isEmpty())
    }

    private class MemoryFakeStateStore(var current: BackupData) : BackupStateStore {
        val applied = mutableListOf<BackupData>()
        var applyBehavior: (MemoryFakeStateStore, Int, BackupData) -> Boolean =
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
}
