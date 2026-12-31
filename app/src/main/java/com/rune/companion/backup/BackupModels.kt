package com.rune.companion.backup

const val BACKUP_FORMAT = "rune-backup"
const val BACKUP_JOURNAL_FORMAT = "rune-backup-journal"
const val BACKUP_VERSION = 1L

class BackupFormatException(message: String, cause: Throwable? = null) :
    Exception(message, cause)

class BackupValidationException(message: String) : Exception(message)

class UnsupportedBackupVersionException(val version: Long) :
    Exception("Unsupported backup version: $version")

data class RuneBackup(
    val exportedAtEpochMillis: Long,
    val data: BackupData,
)

data class BackupData(
    val quests: BackupQuests,
    val progression: BackupProgression,
    val achievements: BackupAchievements,
    val bond: BackupBond,
    val reminder: BackupReminder,
    val quickBall: BackupQuickBall,
    val customization: BackupCustomization = BackupCustomization(),
    val dailyRituals: BackupDailyRituals = BackupDailyRituals(),
    val memories: BackupMemories = BackupMemories(),
)

data class BackupMemories(
    val entries: List<BackupMemory> = emptyList(),
)

data class BackupMemory(
    val id: String,
    val eventType: String,
    val title: String,
    val description: String,
    val date: String,
    val milestone: String? = null,
    val recordedAtEpochMillis: Long = 0L,
)

data class BackupDailyRituals(
    val activeDate: String? = null,
    val completedIds: Set<String> = emptySet(),
)

data class BackupQuests(
    val activeDate: String?,
    val progress: Map<String, Int>,
    val claims: List<BackupQuestClaim>,
)

data class BackupQuestClaim(
    val date: String,
    val questId: String,
    val rewardXp: Int,
    val claimedAtEpochMillis: Long,
)

data class BackupProgression(
    val totalXp: Long,
    val processedClaimKeys: Set<String>,
    val pendingLevelUp: BackupLevelUp?,
)

data class BackupLevelUp(
    val previousLevel: Int,
    val newLevel: Int,
)

data class BackupAchievements(
    val unlockedIds: Set<String>,
)

data class BackupBond(
    val totalPoints: Long,
    val processedClaimKeys: Set<String>,
    val lastVisitDate: String?,
    val interactionDate: String?,
    val interactionsToday: Int,
    val pendingMilestoneLevel: Int?,
    val greetingDate: String? = null,
    val questInteractionDate: String? = null,
    val processedRitualKeys: Set<String> = emptySet(),
)

data class BackupReminder(
    val enabled: Boolean,
    val hour: Int,
    val minute: Int,
)

data class BackupQuickBall(
    val xFraction: Float,
    val yFraction: Float,
)

data class BackupCustomization(
    val equippedOutfit: String? = null,
    val equippedHeadAccessory: String? = null,
    val equippedEffect: String? = null,
)

data class BackupJournal(
    val previous: BackupData,
    val target: BackupData,
)

data class BackupSummary(
    val claimCount: Int,
    val totalXp: Long,
    val level: Int,
    val unlockedAchievementCount: Int,
    val bondPoints: Long,
    val reminderEnabled: Boolean,
    val reminderHour: Int,
    val reminderMinute: Int,
    val equippedCosmeticCount: Int,
    val memoryCount: Int = 0,
)

enum class RestoreResult {
    SUCCESS,
    ABORTED,
    FAILED_ROLLED_BACK,
    FAILED_ROLLBACK_PENDING,
}

enum class RecoveryResult {
    NO_JOURNAL,
    COMPLETED_TARGET,
    PREVIOUS_INTACT,
    ROLLED_BACK,
    BLOCKED,
}
