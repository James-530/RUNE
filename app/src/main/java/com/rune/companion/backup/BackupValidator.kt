package com.rune.companion.backup

import com.rune.companion.achievements.AchievementCatalog
import com.rune.companion.achievements.AchievementState
import com.rune.companion.bond.BondCatalog
import com.rune.companion.bond.BondEngine
import com.rune.companion.customization.CosmeticSlot
import com.rune.companion.customization.CustomizationCatalog
import com.rune.companion.customization.CustomizationEngine
import com.rune.companion.customization.UnlockSnapshot
import com.rune.companion.memory.EchoArchiveEngine
import com.rune.companion.memory.MemoryEventType
import com.rune.companion.progression.ProgressionEngine
import com.rune.companion.quests.DailyQuestCatalog
import com.rune.companion.rituals.DailyRitualId
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

object BackupValidator {
    const val MAX_BACKUP_BYTES = 2 * 1024 * 1024

    private val questIds: Set<String> = DailyQuestCatalog.quests.map { it.id }.toSet()
    private val questTargets: Map<String, Int> =
        DailyQuestCatalog.quests.associate { it.id to it.target }
    private val achievementIds: Set<String> = AchievementCatalog.achievements.map { it.id }.toSet()
    private val bondMilestoneLevels: Set<Int> =
        BondCatalog.levels.map { it.level }.filter { it > 1 }.toSet()
    private val dailyRitualIds: Set<String> =
        DailyRitualId.entries.map { it.key }.toSet()

    fun validate(backup: RuneBackup): BackupData {
        if (backup.exportedAtEpochMillis < 0L) {
            throw BackupValidationException("exportedAtEpochMillis must be nonnegative")
        }
        return validateData(backup.data)
    }

    fun validateData(data: BackupData): BackupData {
        val quests = validateQuests(data.quests)
        val claimKeys = quests.claims
            .map { "${it.date}|${it.questId}" }
            .toSet()
        val progression = validateProgression(
            progression = data.progression,
            claimKeys = claimKeys,
        )
        val achievements = validateAchievements(data.achievements)
        val bond = validateBond(
            bond = data.bond,
            claimKeys = claimKeys,
        )
        validateReminder(data.reminder)
        validateQuickBall(data.quickBall)
        val dailyRituals = validateDailyRituals(data.dailyRituals)
        val customization = validateCustomization(
            customization = data.customization,
            progression = progression,
            bond = bond,
            achievements = achievements,
        )
        val memories = validateMemories(data.memories)

        return canonicalize(
            BackupData(
                quests = quests,
                progression = progression,
                achievements = achievements,
                bond = bond,
                reminder = data.reminder,
                quickBall = data.quickBall,
                customization = customization,
                dailyRituals = dailyRituals,
                memories = memories,
            ),
        )
    }

    fun summarize(data: BackupData): BackupSummary {
        val canonical = validateData(data)
        val level = ProgressionEngine.levelForXp(canonical.progression.totalXp)
        return BackupSummary(
            claimCount = canonical.quests.claims.size,
            totalXp = canonical.progression.totalXp,
            level = level,
            unlockedAchievementCount = canonical.achievements.unlockedIds.size,
            bondPoints = canonical.bond.totalPoints,
            reminderEnabled = canonical.reminder.enabled,
            reminderHour = canonical.reminder.hour,
            reminderMinute = canonical.reminder.minute,
            equippedCosmeticCount = listOf(
                canonical.customization.equippedOutfit,
                canonical.customization.equippedHeadAccessory,
                canonical.customization.equippedEffect,
            ).count { it != null },
            memoryCount = canonical.memories.entries.size,
        )
    }

    fun canonicalize(data: BackupData): BackupData {
        val orderedProgress = LinkedHashMap<String, Int>()
        DailyQuestCatalog.quests.forEach { definition ->
            data.quests.progress[definition.id]?.let { value ->
                orderedProgress[definition.id] = value
            }
        }
        data.quests.progress.keys
            .filter { it !in orderedProgress }
            .sorted()
            .forEach { questId ->
                orderedProgress[questId] = data.quests.progress.getValue(questId)
            }
        val sortedClaims = data.quests.claims.sortedWith(
            compareBy<BackupQuestClaim> { it.date }
                .thenBy { it.questId }
                .thenBy { it.claimedAtEpochMillis }
                .thenBy { it.rewardXp },
        )
        return data.copy(
            quests = data.quests.copy(
                progress = orderedProgress,
                claims = sortedClaims,
            ),
            progression = data.progression.copy(
                processedClaimKeys = data.progression.processedClaimKeys.sorted().toSet(),
            ),
            achievements = data.achievements.copy(
                unlockedIds = data.achievements.unlockedIds.sorted().toSet(),
            ),
            bond = data.bond.copy(
                processedClaimKeys = data.bond.processedClaimKeys.sorted().toSet(),
                processedRitualKeys = data.bond.processedRitualKeys.sorted().toSet(),
            ),
            dailyRituals = data.dailyRituals.copy(
                completedIds = data.dailyRituals.completedIds.sorted().toSet(),
            ),
            customization = validateCustomization(
                customization = data.customization,
                progression = data.progression,
                bond = data.bond,
                achievements = data.achievements,
            ),
            memories = data.memories.copy(
                entries = data.memories.entries.sortedWith(memoryOrder),
            ),
        )
    }

    private val memoryOrder = compareByDescending<BackupMemory> { it.date }
        .thenByDescending { it.recordedAtEpochMillis }
        .thenBy { it.id }

    private fun validateQuests(quests: BackupQuests): BackupQuests {
        quests.activeDate?.let { validateDate(it, "quests.activeDate") }
        if (quests.progress.keys != questIds) {
            throw BackupValidationException(
                "quests.progress must contain exactly the current quest IDs",
            )
        }
        for ((questId, value) in quests.progress) {
            val target = questTargets.getValue(questId)
            if (value !in 0..target) {
                throw BackupValidationException(
                    "quests.progress.$questId must be between 0 and $target",
                )
            }
        }
        val seenClaimKeys = HashSet<String>()
        val claims = quests.claims.mapIndexed { index, claim ->
            val path = "quests.claims[$index]"
            validateDate(claim.date, "$path.date")
            if (claim.questId !in questIds) {
                throw BackupValidationException("$path.questId is not a known quest")
            }
            if (claim.rewardXp < 0) {
                throw BackupValidationException("$path.rewardXp must be nonnegative")
            }
            if (claim.claimedAtEpochMillis < 0L) {
                throw BackupValidationException("$path.claimedAtEpochMillis must be nonnegative")
            }
            val key = "${claim.date}|${claim.questId}"
            if (!seenClaimKeys.add(key)) {
                throw BackupValidationException("Duplicate quest claim for $key")
            }
            claim
        }
        return quests.copy(claims = claims)
    }

    private fun validateProgression(
        progression: BackupProgression,
        claimKeys: Set<String>,
    ): BackupProgression {
        if (progression.totalXp < 0L) {
            throw BackupValidationException("progression.totalXp must be nonnegative")
        }
        validateClaimKeySet(
            keys = progression.processedClaimKeys,
            claimKeys = claimKeys,
            path = "progression.processedClaimKeys",
        )
        progression.pendingLevelUp?.let { pending ->
            if (pending.previousLevel < 1) {
                throw BackupValidationException(
                    "progression.pendingLevelUp.previousLevel must be at least 1",
                )
            }
            if (pending.newLevel <= pending.previousLevel) {
                throw BackupValidationException(
                    "progression.pendingLevelUp.newLevel must be greater than previousLevel",
                )
            }
            val currentLevel = ProgressionEngine.levelForXp(progression.totalXp)
            if (pending.newLevel > currentLevel) {
                throw BackupValidationException(
                    "progression.pendingLevelUp exceeds the level implied by totalXp",
                )
            }
        }
        return progression
    }

    private fun validateAchievements(achievements: BackupAchievements): BackupAchievements {
        achievements.unlockedIds.forEach { achievementId ->
            if (achievementId !in achievementIds) {
                throw BackupValidationException(
                    "achievements.unlockedIds contains unknown ID \"$achievementId\"",
                )
            }
        }
        return achievements
    }

    private fun validateBond(
        bond: BackupBond,
        claimKeys: Set<String>,
    ): BackupBond {
        if (bond.totalPoints < 0L) {
            throw BackupValidationException("bond.totalPoints must be nonnegative")
        }
        validateClaimKeySet(
            keys = bond.processedClaimKeys,
            claimKeys = claimKeys,
            path = "bond.processedClaimKeys",
        )
        bond.lastVisitDate?.let { validateDate(it, "bond.lastVisitDate") }
        bond.interactionDate?.let { validateDate(it, "bond.interactionDate") }
        bond.greetingDate?.let { validateDate(it, "bond.greetingDate") }
        bond.questInteractionDate?.let { validateDate(it, "bond.questInteractionDate") }
        bond.processedRitualKeys.forEach { key ->
            val parts = key.split('|')
            if (parts.size != 2) {
                throw BackupValidationException(
                    "bond.processedRitualKeys contains a malformed ritual key",
                )
            }
            validateDate(parts[0], "bond.processedRitualKeys")
            if (parts[1] !in dailyRitualIds) {
                throw BackupValidationException(
                    "bond.processedRitualKeys contains an unknown ritual ID",
                )
            }
        }
        if (bond.interactionsToday !in 0..BondCatalog.DAILY_INTERACTION_CAP) {
            throw BackupValidationException(
                "bond.interactionsToday must be between 0 and ${BondCatalog.DAILY_INTERACTION_CAP}",
            )
        }
        bond.pendingMilestoneLevel?.let { level ->
            if (level !in bondMilestoneLevels) {
                throw BackupValidationException(
                    "bond.pendingMilestoneLevel must be a valid milestone level",
                )
            }
            if (level > BondEngine.progressFor(bond.totalPoints).level) {
                throw BackupValidationException(
                    "bond.pendingMilestoneLevel exceeds the level implied by totalPoints",
                )
            }
        }
        return bond
    }

    private fun validateDailyRituals(dailyRituals: BackupDailyRituals): BackupDailyRituals {
        dailyRituals.activeDate?.let { validateDate(it, "dailyRituals.activeDate") }
        dailyRituals.completedIds.forEach { ritualId ->
            if (ritualId !in dailyRitualIds) {
                throw BackupValidationException(
                    "dailyRituals.completedIds contains unknown ID \"$ritualId\"",
                )
            }
        }
        if (dailyRituals.activeDate == null && dailyRituals.completedIds.isNotEmpty()) {
            throw BackupValidationException(
                "dailyRituals.completedIds must be empty when activeDate is null",
            )
        }
        return dailyRituals
    }

    private fun validateMemories(memories: BackupMemories): BackupMemories {
        if (memories.entries.size > EchoArchiveEngine.MAX_MEMORIES) {
            throw BackupValidationException(
                "memories.entries cannot contain more than ${EchoArchiveEngine.MAX_MEMORIES} records",
            )
        }
        val seenIds = HashSet<String>()
        memories.entries.forEachIndexed { index, memory ->
            val path = "memories.entries[$index]"
            val eventType = MemoryEventType.fromKey(memory.eventType)
                ?: throw BackupValidationException("$path.eventType is not a known memory event type")
            if (memory.id.isBlank() || memory.id.length > EchoArchiveEngine.MAX_ID_LENGTH) {
                throw BackupValidationException("$path.id has an invalid length")
            }
            if (!memory.id.matches(memoryIdPattern)) {
                throw BackupValidationException("$path.id contains invalid characters")
            }
            if (!memory.id.startsWith("${eventType.key}|")) {
                throw BackupValidationException("$path.id must start with the event type key")
            }
            if (!seenIds.add(memory.id)) {
                throw BackupValidationException("$path.id duplicates an earlier memory ID")
            }
            if (memory.title.isBlank() || memory.title.length > EchoArchiveEngine.MAX_TITLE_LENGTH) {
                throw BackupValidationException("$path.title has an invalid length")
            }
            if (memory.description.isBlank() ||
                memory.description.length > EchoArchiveEngine.MAX_DESCRIPTION_LENGTH
            ) {
                throw BackupValidationException("$path.description has an invalid length")
            }
            memory.milestone?.let { milestone ->
                if (milestone.isBlank() ||
                    milestone.length > EchoArchiveEngine.MAX_MILESTONE_LENGTH
                ) {
                    throw BackupValidationException("$path.milestone has an invalid length")
                }
            }
            validateDate(memory.date, "$path.date")
            if (memory.recordedAtEpochMillis < 0L) {
                throw BackupValidationException("$path.recordedAtEpochMillis must be nonnegative")
            }
        }
        return memories
    }

    private fun validateCustomization(
        customization: BackupCustomization,
        progression: BackupProgression,
        bond: BackupBond,
        achievements: BackupAchievements,
    ): BackupCustomization {
        val snapshot = CustomizationEngine.buildSnapshot(
            bondProgress = BondEngine.progressFor(bond.totalPoints),
            levelProgress = ProgressionEngine.levelProgress(progression.totalXp),
            achievementState = AchievementState(unlockedIds = achievements.unlockedIds),
        )
        return BackupCustomization(
            equippedOutfit = sanitizeCosmeticId(
                itemId = customization.equippedOutfit,
                slot = CosmeticSlot.OUTFIT,
                snapshot = snapshot,
            ),
            equippedHeadAccessory = sanitizeCosmeticId(
                itemId = customization.equippedHeadAccessory,
                slot = CosmeticSlot.HEAD_ACCESSORY,
                snapshot = snapshot,
            ),
            equippedEffect = sanitizeCosmeticId(
                itemId = customization.equippedEffect,
                slot = CosmeticSlot.EFFECT,
                snapshot = snapshot,
            ),
        )
    }

    private fun sanitizeCosmeticId(
        itemId: String?,
        slot: CosmeticSlot,
        snapshot: UnlockSnapshot,
    ): String? {
        if (itemId.isNullOrBlank()) return null
        val item = CustomizationEngine.findItem(itemId) ?: return null
        if (item.slot != slot) return null
        if (!CustomizationEngine.isUnlocked(item, snapshot)) return null
        if (item.id == CustomizationCatalog.defaultIdFor(slot)) return null
        return item.id
    }

    fun normalizeCosmeticAvailability(
        customization: BackupCustomization,
        availableItemIds: Set<String>,
    ): BackupCustomization {
        fun normalize(id: String?): String? =
            if (id != null && id !in availableItemIds) null else id
        return BackupCustomization(
            equippedOutfit = normalize(customization.equippedOutfit),
            equippedHeadAccessory = normalize(customization.equippedHeadAccessory),
            equippedEffect = normalize(customization.equippedEffect),
        )
    }

    private fun validateReminder(reminder: BackupReminder) {
        if (reminder.hour !in 0..23) {
            throw BackupValidationException("reminder.hour must be between 0 and 23")
        }
        if (reminder.minute !in 0..59) {
            throw BackupValidationException("reminder.minute must be between 0 and 59")
        }
    }

    private fun validateQuickBall(quickBall: BackupQuickBall) {
        if (!quickBall.xFraction.isFinite() || quickBall.xFraction !in 0f..1f) {
            throw BackupValidationException("quickBall.xFraction must be between 0 and 1")
        }
        if (!quickBall.yFraction.isFinite() || quickBall.yFraction !in 0f..1f) {
            throw BackupValidationException("quickBall.yFraction must be between 0 and 1")
        }
    }

    private fun validateClaimKeySet(
        keys: Set<String>,
        claimKeys: Set<String>,
        path: String,
    ) {
        keys.forEach { key ->
            val parts = key.split('|')
            if (parts.size != 2) {
                throw BackupValidationException("$path contains a malformed claim key")
            }
            validateDate(parts[0], path)
            if (parts[1] !in questIds) {
                throw BackupValidationException("$path contains an unknown quest ID")
            }
            if (key !in claimKeys) {
                throw BackupValidationException("$path must reference only recorded claims")
            }
        }
    }

    private val memoryIdPattern = Regex("[A-Za-z0-9_|.\\-:]+")

    private fun validateDate(value: String, path: String) {
        val parsed = try {
            LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE)
        } catch (_: DateTimeParseException) {
            throw BackupValidationException("$path must be a valid YYYY-MM-DD date")
        }
        if (parsed.toString() != value) {
            throw BackupValidationException("$path must use canonical YYYY-MM-DD formatting")
        }
    }
}
