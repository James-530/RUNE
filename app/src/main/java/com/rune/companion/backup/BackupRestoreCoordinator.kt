package com.rune.companion.backup

import android.content.Context
import com.rune.companion.achievements.AchievementState
import com.rune.companion.achievements.AchievementStateStore
import com.rune.companion.bond.BondState
import com.rune.companion.bond.BondStateStore
import com.rune.companion.customization.CustomizationCatalog
import com.rune.companion.customization.CustomizationStateStore
import com.rune.companion.customization.EquippedCosmetics
import com.rune.companion.memory.EchoArchiveStateStore
import com.rune.companion.memory.MemoryEntry
import com.rune.companion.memory.MemoryEventType
import com.rune.companion.progression.LevelUpEvent
import com.rune.companion.progression.ProgressionState
import com.rune.companion.progression.ProgressionStateStore
import com.rune.companion.quests.DailyQuestCatalog
import com.rune.companion.quests.DailyQuestState
import com.rune.companion.quests.QuestClaimRecord
import com.rune.companion.quests.QuestStateStore
import com.rune.companion.quickball.QuickBallFraction
import com.rune.companion.quickball.QuickBallPositionStore
import com.rune.companion.reminder.ReminderSettings
import com.rune.companion.reminder.ReminderSettingsStore
import com.rune.companion.rituals.DailyRitualId
import com.rune.companion.rituals.DailyRitualState
import com.rune.companion.rituals.DailyRitualStateStore
import com.rune.companion.ui.customization.CustomizationArtwork
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

interface BackupStateStore {
    fun capture(): BackupData

    fun apply(data: BackupData): Boolean

    fun availableItemIds(): Set<String>
}

sealed interface JournalReadResult {
    data object Missing : JournalReadResult
    data class Valid(val journal: BackupJournal) : JournalReadResult
    data object Corrupted : JournalReadResult
}

interface RestoreJournalStore {
    fun write(journal: BackupJournal): Boolean

    fun read(): JournalReadResult

    fun delete(): Boolean
}

class FileRestoreJournalStore(private val directory: File) : RestoreJournalStore {
    private val journalFile = File(directory, JOURNAL_FILE_NAME)
    private val tempFile = File(directory, "$JOURNAL_FILE_NAME.tmp")

    override fun write(journal: BackupJournal): Boolean {
        if (journalFile.exists()) return false
        return try {
            if (!directory.exists() && !directory.mkdirs()) return false
            val encoded = BackupCodec.encodeJournal(journal).toByteArray(Charsets.UTF_8)
            FileOutputStream(tempFile).use { output ->
                output.write(encoded)
                output.flush()
                output.fd.sync()
            }
            if (journalFile.exists()) {
                tempFile.delete()
                return false
            }
            val renamed = tempFile.renameTo(journalFile)
            if (!renamed) {
                tempFile.delete()
                return false
            }
            true
        } catch (_: Exception) {
            tempFile.delete()
            false
        }
    }

    override fun read(): JournalReadResult {
        if (!journalFile.exists()) {
            tempFile.delete()
            return JournalReadResult.Missing
        }
        return try {
            if (journalFile.length() > MAX_JOURNAL_BYTES) {
                return JournalReadResult.Corrupted
            }
            val bytes = readAllBounded(journalFile)
            val text = decodeStrictUtf8(bytes)
            JournalReadResult.Valid(BackupCodec.decodeJournal(text))
        } catch (_: Exception) {
            JournalReadResult.Corrupted
        }
    }

    override fun delete(): Boolean = !journalFile.exists() || journalFile.delete()

    private fun readAllBounded(file: File): ByteArray {
        FileInputStream(file).use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                total += read
                if (total > MAX_JOURNAL_BYTES) {
                    throw BackupFormatException("Recovery journal is too large")
                }
                output.write(buffer, 0, read)
            }
            return output.toByteArray()
        }
    }

    private fun decodeStrictUtf8(bytes: ByteArray): String {
        val decoder = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        return decoder.decode(ByteBuffer.wrap(bytes)).toString()
    }

    companion object {
        const val JOURNAL_FILE_NAME = "restore_journal.json"
        private const val MAX_JOURNAL_BYTES = BackupValidator.MAX_BACKUP_BYTES * 2L + 4096L
    }
}

class AndroidBackupStateStore(context: Context) : BackupStateStore {
    private val appContext = context.applicationContext

    override fun capture(): BackupData {
        val availableItemIds = CustomizationArtwork.availableItemIds(appContext)
        val quests = QuestStateStore(appContext).load(DailyQuestCatalog.quests)
        val progression = ProgressionStateStore(appContext).load()
        val achievements = AchievementStateStore(appContext).load()
        val bond = BondStateStore(appContext).load()
        val reminder = ReminderSettingsStore(appContext).load()
        val quickBall = QuickBallPositionStore(appContext).load()
        val customization = CustomizationStateStore(appContext).load()
        val dailyRituals = DailyRitualStateStore(appContext).load()
        val memories = EchoArchiveStateStore(appContext).load()

        return BackupValidator.canonicalize(
            BackupData(
                quests = BackupQuests(
                    activeDate = quests.activeDate,
                    progress = quests.progressByQuestId,
                    claims = quests.claims.map { claim ->
                        BackupQuestClaim(
                            date = claim.date,
                            questId = claim.questId,
                            rewardXp = claim.rewardXp,
                            claimedAtEpochMillis = claim.claimedAtEpochMillis,
                        )
                    },
                ),
                progression = BackupProgression(
                    totalXp = progression.totalXp,
                    processedClaimKeys = progression.processedClaimKeys,
                    pendingLevelUp = progression.pendingLevelUp?.let { pending ->
                        BackupLevelUp(
                            previousLevel = pending.previousLevel,
                            newLevel = pending.newLevel,
                        )
                    },
                ),
                achievements = BackupAchievements(
                    unlockedIds = achievements.unlockedIds,
                ),
                bond = BackupBond(
                    totalPoints = bond.totalPoints,
                    processedClaimKeys = bond.processedClaimKeys,
                    lastVisitDate = bond.lastVisitDate,
                    interactionDate = bond.interactionDate,
                    interactionsToday = bond.interactionsToday,
                    pendingMilestoneLevel = bond.pendingMilestoneLevel,
                    greetingDate = bond.greetingDate,
                    questInteractionDate = bond.questInteractionDate,
                    processedRitualKeys = bond.processedRitualKeys,
                ),
                reminder = BackupReminder(
                    enabled = reminder.enabled,
                    hour = reminder.hour,
                    minute = reminder.minute,
                ),
                quickBall = BackupQuickBall(
                    xFraction = quickBall.x,
                    yFraction = quickBall.y,
                ),
                customization = BackupCustomization(
                    equippedOutfit = customization.outfitId.takeIf {
                        it != CustomizationCatalog.DEFAULT_OUTFIT_ID &&
                            it in availableItemIds
                    },
                    equippedHeadAccessory = customization.headAccessoryId.takeIf {
                        it != CustomizationCatalog.DEFAULT_HEAD_ACCESSORY_ID &&
                            it in availableItemIds
                    },
                    equippedEffect = customization.effectId.takeIf {
                        it != CustomizationCatalog.DEFAULT_EFFECT_ID &&
                            it in availableItemIds
                    },
                ),
                dailyRituals = BackupDailyRituals(
                    activeDate = dailyRituals.activeDate,
                    completedIds = dailyRituals.completedIds.map { it.key }.toSet(),
                ),
                memories = BackupMemories(
                    entries = memories.map { memory ->
                        BackupMemory(
                            id = memory.id,
                            eventType = memory.eventType.key,
                            title = memory.title,
                            description = memory.description,
                            date = memory.date,
                            milestone = memory.milestone,
                            recordedAtEpochMillis = memory.recordedAtEpochMillis,
                        )
                    },
                ),
            ),
        )
    }

    override fun availableItemIds(): Set<String> =
        CustomizationArtwork.availableItemIds(appContext)

    override fun apply(data: BackupData): Boolean {
        return try {
            val questState = DailyQuestState(
                activeDate = data.quests.activeDate,
                progressByQuestId = data.quests.progress,
                claims = data.quests.claims.map { claim ->
                    QuestClaimRecord(
                        date = claim.date,
                        questId = claim.questId,
                        rewardXp = claim.rewardXp,
                        claimedAtEpochMillis = claim.claimedAtEpochMillis,
                    )
                },
            )
            if (!QuestStateStore(appContext).save(questState, DailyQuestCatalog.quests)) {
                return false
            }

            val progressionState = ProgressionState(
                totalXp = data.progression.totalXp,
                processedClaimKeys = data.progression.processedClaimKeys,
                pendingLevelUp = data.progression.pendingLevelUp?.let { pending ->
                    LevelUpEvent(
                        previousLevel = pending.previousLevel,
                        newLevel = pending.newLevel,
                    )
                },
            )
            if (!ProgressionStateStore(appContext).save(progressionState)) return false

            val achievementState = AchievementState(
                unlockedIds = data.achievements.unlockedIds,
            )
            if (!AchievementStateStore(appContext).save(achievementState)) return false

            val bondState = BondState(
                totalPoints = data.bond.totalPoints,
                processedClaimKeys = data.bond.processedClaimKeys,
                lastVisitDate = data.bond.lastVisitDate,
                interactionDate = data.bond.interactionDate,
                interactionsToday = data.bond.interactionsToday,
                pendingMilestoneLevel = data.bond.pendingMilestoneLevel,
                greetingDate = data.bond.greetingDate,
                questInteractionDate = data.bond.questInteractionDate,
                processedRitualKeys = data.bond.processedRitualKeys,
            )
            if (!BondStateStore(appContext).save(bondState)) return false

            val dailyRitualsState = DailyRitualState(
                activeDate = data.dailyRituals.activeDate,
                completedIds = data.dailyRituals.completedIds
                    .mapNotNull { DailyRitualId.fromKey(it) }
                    .toSet(),
            )
            if (!DailyRitualStateStore(appContext).save(dailyRitualsState)) return false

            val memoryEntries = data.memories.entries.map { memory ->
                val eventType = MemoryEventType.fromKey(memory.eventType) ?: return false
                MemoryEntry(
                    id = memory.id,
                    eventType = eventType,
                    title = memory.title,
                    description = memory.description,
                    date = memory.date,
                    milestone = memory.milestone,
                    recordedAtEpochMillis = memory.recordedAtEpochMillis,
                )
            }
            if (!EchoArchiveStateStore(appContext).save(memoryEntries)) return false

            val availableItemIds = CustomizationArtwork.availableItemIds(appContext)
            val normalizedCustomization = BackupValidator.normalizeCosmeticAvailability(
                data.customization,
                availableItemIds,
            )
            val customizationState = EquippedCosmetics(
                outfitId = normalizedCustomization.equippedOutfit
                    ?: CustomizationCatalog.DEFAULT_OUTFIT_ID,
                headAccessoryId = normalizedCustomization.equippedHeadAccessory
                    ?: CustomizationCatalog.DEFAULT_HEAD_ACCESSORY_ID,
                effectId = normalizedCustomization.equippedEffect
                    ?: CustomizationCatalog.DEFAULT_EFFECT_ID,
            )
            if (!CustomizationStateStore(appContext).save(customizationState)) return false

            val reminderSettings = ReminderSettings(
                enabled = data.reminder.enabled,
                hour = data.reminder.hour,
                minute = data.reminder.minute,
            )
            if (!ReminderSettingsStore(appContext).save(reminderSettings)) return false

            QuickBallPositionStore(appContext).saveForRestore(
                QuickBallFraction(
                    x = data.quickBall.xFraction,
                    y = data.quickBall.yFraction,
                ),
            )
        } catch (_: RuntimeException) {
            false
        }
    }
}

class BackupRestoreCoordinator(
    private val store: BackupStateStore,
    private val journalStore: RestoreJournalStore,
) {
    fun restore(target: BackupData): RestoreResult {
        val journalRead = runCatching { journalStore.read() }
            .getOrDefault(JournalReadResult.Corrupted)
        if (journalRead != JournalReadResult.Missing) {
            return RestoreResult.ABORTED
        }
        val validatedTarget = runCatching { BackupValidator.validateData(target) }
            .getOrNull()
            ?: return RestoreResult.ABORTED
        val canonicalTarget = validatedTarget.copy(
            customization = BackupValidator.normalizeCosmeticAvailability(
                validatedTarget.customization,
                store.availableItemIds(),
            ),
        )
        val previous = runCatching { store.capture() }.getOrNull()
            ?: return RestoreResult.ABORTED
        val canonicalPrevious = BackupValidator.canonicalize(
            previous.copy(
                customization = BackupValidator.normalizeCosmeticAvailability(
                    previous.customization,
                    store.availableItemIds(),
                ),
            ),
        )

        val journalWritten = runCatching {
            journalStore.write(BackupJournal(canonicalPrevious, canonicalTarget))
        }.getOrDefault(false)
        if (!journalWritten) {
            return RestoreResult.ABORTED
        }

        val targetApplied = runCatching { store.apply(canonicalTarget) }.getOrDefault(false)
        val targetVerified = targetApplied && verify(canonicalTarget)
        if (targetVerified) {
            val journalDeleted = runCatching { journalStore.delete() }.getOrDefault(false)
            return if (journalDeleted) {
                RestoreResult.SUCCESS
            } else {
                RestoreResult.FAILED_ROLLBACK_PENDING
            }
        }

        val rollbackApplied = runCatching { store.apply(canonicalPrevious) }.getOrDefault(false)
        val rollbackVerified = rollbackApplied && verify(canonicalPrevious)
        if (rollbackVerified) {
            val journalDeleted = runCatching { journalStore.delete() }.getOrDefault(false)
            return if (journalDeleted) {
                RestoreResult.FAILED_ROLLED_BACK
            } else {
                RestoreResult.FAILED_ROLLBACK_PENDING
            }
        }
        return RestoreResult.FAILED_ROLLBACK_PENDING
    }

    fun recover(): RecoveryResult {
        val journal = when (
            val read = runCatching { journalStore.read() }
                .getOrDefault(JournalReadResult.Corrupted)
        ) {
            JournalReadResult.Missing -> return RecoveryResult.NO_JOURNAL
            JournalReadResult.Corrupted -> return RecoveryResult.BLOCKED
            is JournalReadResult.Valid -> read.journal
        }
        val availableItemIds = store.availableItemIds()
        val previous = runCatching { BackupValidator.validateData(journal.previous) }
            .getOrNull()
            ?.let { validated ->
                validated.copy(
                    customization = BackupValidator.normalizeCosmeticAvailability(
                        validated.customization,
                        availableItemIds,
                    ),
                )
            }
            ?: return RecoveryResult.BLOCKED
        val target = runCatching { BackupValidator.validateData(journal.target) }
            .getOrNull()
            ?.let { validated ->
                validated.copy(
                    customization = BackupValidator.normalizeCosmeticAvailability(
                        validated.customization,
                        availableItemIds,
                    ),
                )
            }
            ?: return RecoveryResult.BLOCKED
        val current = runCatching { store.capture() }.getOrNull()
            ?: return RecoveryResult.BLOCKED
        val canonicalCurrent = BackupValidator.canonicalize(current)

        if (canonicalCurrent == target) {
            return if (deleteJournal()) {
                RecoveryResult.COMPLETED_TARGET
            } else {
                RecoveryResult.BLOCKED
            }
        }
        if (canonicalCurrent == previous) {
            return if (deleteJournal()) {
                RecoveryResult.PREVIOUS_INTACT
            } else {
                RecoveryResult.BLOCKED
            }
        }

        val rollbackApplied = runCatching { store.apply(previous) }.getOrDefault(false)
        val rollbackVerified = rollbackApplied && verify(previous)
        if (!rollbackVerified) {
            return RecoveryResult.BLOCKED
        }
        return if (deleteJournal()) {
            RecoveryResult.ROLLED_BACK
        } else {
            RecoveryResult.BLOCKED
        }
    }

    private fun deleteJournal(): Boolean =
        runCatching { journalStore.delete() }.getOrDefault(false)

    private fun verify(expected: BackupData): Boolean {
        val current = runCatching { store.capture() }.getOrNull() ?: return false
        return BackupValidator.canonicalize(current) == expected
    }
}
