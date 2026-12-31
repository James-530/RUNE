package com.rune.companion.backup

object BackupCodec {
    fun encode(backup: RuneBackup): String {
        if (backup.exportedAtEpochMillis < 0L) {
            throw BackupValidationException("exportedAtEpochMillis must be nonnegative")
        }
        val root = linkedMapOf(
            "format" to JsonString(BACKUP_FORMAT),
            "version" to JsonNumber.of(BACKUP_VERSION),
            "exportedAtEpochMillis" to JsonNumber.of(backup.exportedAtEpochMillis),
            "data" to dataToJson(backup.data),
        )
        return BackupJson.write(JsonObject(root))
    }

    fun decode(text: String): RuneBackup {
        val root = asObject(BackupJson.parse(text), "root")
        val format = asString(requireField(root, "format", "root"), "root.format")
        if (format != BACKUP_FORMAT) {
            throw BackupFormatException("This file is not a RUNE backup")
        }
        val version = asLong(requireField(root, "version", "root"), "root.version")
        if (version != BACKUP_VERSION) {
            throw UnsupportedBackupVersionException(version)
        }
        val exportedAt = asLong(
            requireField(root, "exportedAtEpochMillis", "root"),
            "root.exportedAtEpochMillis",
        )
        if (exportedAt < 0L) {
            throw BackupFormatException("root.exportedAtEpochMillis must be nonnegative")
        }
        val data = parseData(requireField(root, "data", "root"), "root.data")
        return RuneBackup(exportedAtEpochMillis = exportedAt, data = data)
    }

    fun encodeData(data: BackupData): String = BackupJson.write(dataToJson(data))

    fun decodeData(text: String): BackupData {
        val value = BackupJson.parse(text)
        return parseData(value, "data")
    }

    fun encodeJournal(journal: BackupJournal): String {
        val root = linkedMapOf(
            "format" to JsonString(BACKUP_JOURNAL_FORMAT),
            "version" to JsonNumber.of(BACKUP_VERSION),
            "previous" to dataToJson(journal.previous),
            "target" to dataToJson(journal.target),
        )
        return BackupJson.write(JsonObject(root))
    }

    fun decodeJournal(text: String): BackupJournal {
        val root = asObject(BackupJson.parse(text), "journal")
        val format = asString(requireField(root, "format", "journal"), "journal.format")
        if (format != BACKUP_JOURNAL_FORMAT) {
            throw BackupFormatException("Invalid recovery journal format")
        }
        val version = asLong(requireField(root, "version", "journal"), "journal.version")
        if (version != BACKUP_VERSION) {
            throw BackupFormatException("Unsupported recovery journal version")
        }
        val previous = parseData(requireField(root, "previous", "journal"), "journal.previous")
        val target = parseData(requireField(root, "target", "journal"), "journal.target")
        return BackupJournal(
            previous = previous,
            target = target,
        )
    }

    private fun dataToJson(data: BackupData): JsonObject {
        val canonical = BackupValidator.canonicalize(data)
        val progress = LinkedHashMap<String, JsonValue>()
        canonical.quests.progress.forEach { (questId, value) ->
            progress[questId] = JsonNumber.of(value)
        }
        val claims = canonical.quests.claims.map { claim ->
            JsonObject(
                linkedMapOf(
                    "date" to JsonString(claim.date),
                    "questId" to JsonString(claim.questId),
                    "rewardXp" to JsonNumber.of(claim.rewardXp),
                    "claimedAtEpochMillis" to JsonNumber.of(claim.claimedAtEpochMillis),
                ),
            )
        }
        val pendingLevelUp = canonical.progression.pendingLevelUp?.let { pending ->
            JsonObject(
                linkedMapOf(
                    "previousLevel" to JsonNumber.of(pending.previousLevel),
                    "newLevel" to JsonNumber.of(pending.newLevel),
                ),
            )
        } ?: JsonNull
        val pendingMilestone = canonical.bond.pendingMilestoneLevel?.let {
            JsonNumber.of(it)
        } ?: JsonNull

        val quests = JsonObject(
            linkedMapOf(
                "activeDate" to canonical.quests.activeDate.toJsonStringOrNull(),
                "progress" to JsonObject(progress),
                "claims" to JsonArray(claims),
            ),
        )
        val progression = JsonObject(
            linkedMapOf(
                "totalXp" to JsonNumber.of(canonical.progression.totalXp),
                "processedClaimKeys" to canonical.progression.processedClaimKeys.toJsonArray(),
                "pendingLevelUp" to pendingLevelUp,
            ),
        )
        val achievements = JsonObject(
            linkedMapOf(
                "unlockedIds" to canonical.achievements.unlockedIds.toJsonArray(),
            ),
        )
        val bond = JsonObject(
            linkedMapOf(
                "totalPoints" to JsonNumber.of(canonical.bond.totalPoints),
                "processedClaimKeys" to canonical.bond.processedClaimKeys.toJsonArray(),
                "lastVisitDate" to canonical.bond.lastVisitDate.toJsonStringOrNull(),
                "interactionDate" to canonical.bond.interactionDate.toJsonStringOrNull(),
                "interactionsToday" to JsonNumber.of(canonical.bond.interactionsToday),
                "pendingMilestoneLevel" to pendingMilestone,
                "greetingDate" to canonical.bond.greetingDate.toJsonStringOrNull(),
                "questInteractionDate" to canonical.bond.questInteractionDate.toJsonStringOrNull(),
                "processedRitualKeys" to canonical.bond.processedRitualKeys.toJsonArray(),
            ),
        )
        val dailyRituals = JsonObject(
            linkedMapOf(
                "activeDate" to canonical.dailyRituals.activeDate.toJsonStringOrNull(),
                "completedIds" to canonical.dailyRituals.completedIds.toJsonArray(),
            ),
        )
        val memories = canonical.memories.entries.map { memory ->
            JsonObject(
                linkedMapOf(
                    "id" to JsonString(memory.id),
                    "eventType" to JsonString(memory.eventType),
                    "title" to JsonString(memory.title),
                    "description" to JsonString(memory.description),
                    "date" to JsonString(memory.date),
                    "milestone" to memory.milestone.toJsonStringOrNull(),
                    "recordedAtEpochMillis" to JsonNumber.of(memory.recordedAtEpochMillis),
                ),
            )
        }
        val reminder = JsonObject(
            linkedMapOf(
                "enabled" to JsonBoolean(canonical.reminder.enabled),
                "hour" to JsonNumber.of(canonical.reminder.hour),
                "minute" to JsonNumber.of(canonical.reminder.minute),
            ),
        )
        val quickBall = JsonObject(
            linkedMapOf(
                "xFraction" to JsonNumber.of(canonical.quickBall.xFraction),
                "yFraction" to JsonNumber.of(canonical.quickBall.yFraction),
            ),
        )
        val customization = JsonObject(
            linkedMapOf(
                "equippedOutfit" to canonical.customization.equippedOutfit.toJsonStringOrNull(),
                "equippedHeadAccessory" to
                    canonical.customization.equippedHeadAccessory.toJsonStringOrNull(),
                "equippedEffect" to canonical.customization.equippedEffect.toJsonStringOrNull(),
            ),
        )
        return JsonObject(
            linkedMapOf(
                "quests" to quests,
                "progression" to progression,
                "achievements" to achievements,
                "bond" to bond,
                "reminder" to reminder,
                "quickBall" to quickBall,
                "customization" to customization,
                "dailyRituals" to dailyRituals,
                "memories" to JsonObject(
                    linkedMapOf(
                        "entries" to JsonArray(memories),
                    ),
                ),
            ),
        )
    }

    private fun parseData(value: JsonValue, path: String): BackupData {
        val data = asObject(value, path)

        val questsObject = asObject(requireField(data, "quests", path), "$path.quests")
        val activeDate = asNullableString(
            requireField(questsObject, "activeDate", "$path.quests"),
            "$path.quests.activeDate",
        )
        val progressObject = asObject(
            requireField(questsObject, "progress", "$path.quests"),
            "$path.quests.progress",
        )
        val progress = LinkedHashMap<String, Int>()
        for ((questId, progressValue) in progressObject.entries) {
            progress[questId] = asInt(
                progressValue,
                "$path.quests.progress.$questId",
            )
        }
        val claims = asArray(
            requireField(questsObject, "claims", "$path.quests"),
            "$path.quests.claims",
        ).values.mapIndexed { index, claimValue ->
            val claimPath = "$path.quests.claims[$index]"
            val claim = asObject(claimValue, claimPath)
            BackupQuestClaim(
                date = asString(requireField(claim, "date", claimPath), "$claimPath.date"),
                questId = asString(
                    requireField(claim, "questId", claimPath),
                    "$claimPath.questId",
                ),
                rewardXp = asInt(
                    requireField(claim, "rewardXp", claimPath),
                    "$claimPath.rewardXp",
                ),
                claimedAtEpochMillis = asLong(
                    requireField(claim, "claimedAtEpochMillis", claimPath),
                    "$claimPath.claimedAtEpochMillis",
                ),
            )
        }

        val progressionObject = asObject(
            requireField(data, "progression", path),
            "$path.progression",
        )
        val pendingLevelValue = requireField(
            progressionObject,
            "pendingLevelUp",
            "$path.progression",
        )
        val pendingLevelUp = if (pendingLevelValue == JsonNull) {
            null
        } else {
            val pendingPath = "$path.progression.pendingLevelUp"
            val pending = asObject(pendingLevelValue, pendingPath)
            BackupLevelUp(
                previousLevel = asInt(
                    requireField(pending, "previousLevel", pendingPath),
                    "$pendingPath.previousLevel",
                ),
                newLevel = asInt(
                    requireField(pending, "newLevel", pendingPath),
                    "$pendingPath.newLevel",
                ),
            )
        }
        val progression = BackupProgression(
            totalXp = asLong(
                requireField(progressionObject, "totalXp", "$path.progression"),
                "$path.progression.totalXp",
            ),
            processedClaimKeys = asStringSet(
                requireField(progressionObject, "processedClaimKeys", "$path.progression"),
                "$path.progression.processedClaimKeys",
            ),
            pendingLevelUp = pendingLevelUp,
        )

        val achievementsObject = asObject(
            requireField(data, "achievements", path),
            "$path.achievements",
        )
        val achievements = BackupAchievements(
            unlockedIds = asStringSet(
                requireField(achievementsObject, "unlockedIds", "$path.achievements"),
                "$path.achievements.unlockedIds",
            ),
        )

        val bondObject = asObject(requireField(data, "bond", path), "$path.bond")
        val pendingMilestoneValue = requireField(
            bondObject,
            "pendingMilestoneLevel",
            "$path.bond",
        )
        val pendingMilestone = if (pendingMilestoneValue == JsonNull) {
            null
        } else {
            asInt(pendingMilestoneValue, "$path.bond.pendingMilestoneLevel")
        }
        val bond = BackupBond(
            totalPoints = asLong(
                requireField(bondObject, "totalPoints", "$path.bond"),
                "$path.bond.totalPoints",
            ),
            processedClaimKeys = asStringSet(
                requireField(bondObject, "processedClaimKeys", "$path.bond"),
                "$path.bond.processedClaimKeys",
            ),
            lastVisitDate = asNullableString(
                requireField(bondObject, "lastVisitDate", "$path.bond"),
                "$path.bond.lastVisitDate",
            ),
            interactionDate = asNullableString(
                requireField(bondObject, "interactionDate", "$path.bond"),
                "$path.bond.interactionDate",
            ),
            interactionsToday = asInt(
                requireField(bondObject, "interactionsToday", "$path.bond"),
                "$path.bond.interactionsToday",
            ),
            pendingMilestoneLevel = pendingMilestone,
            greetingDate = optionalNullableString(
                bondObject,
                "greetingDate",
                "$path.bond.greetingDate",
            ),
            questInteractionDate = optionalNullableString(
                bondObject,
                "questInteractionDate",
                "$path.bond.questInteractionDate",
            ),
            processedRitualKeys = optionalStringSet(
                bondObject,
                "processedRitualKeys",
                "$path.bond.processedRitualKeys",
            ),
        )

        val reminderObject = asObject(requireField(data, "reminder", path), "$path.reminder")
        val reminder = BackupReminder(
            enabled = asBoolean(
                requireField(reminderObject, "enabled", "$path.reminder"),
                "$path.reminder.enabled",
            ),
            hour = asInt(
                requireField(reminderObject, "hour", "$path.reminder"),
                "$path.reminder.hour",
            ),
            minute = asInt(
                requireField(reminderObject, "minute", "$path.reminder"),
                "$path.reminder.minute",
            ),
        )

        val quickBallObject = asObject(
            requireField(data, "quickBall", path),
            "$path.quickBall",
        )
        val quickBall = BackupQuickBall(
            xFraction = asFloat(
                requireField(quickBallObject, "xFraction", "$path.quickBall"),
                "$path.quickBall.xFraction",
            ),
            yFraction = asFloat(
                requireField(quickBallObject, "yFraction", "$path.quickBall"),
                "$path.quickBall.yFraction",
            ),
        )

        val customization = data.entries["customization"]?.let { customizationValue ->
            val customizationPath = "$path.customization"
            val customizationObject = asObject(customizationValue, customizationPath)
            BackupCustomization(
                equippedOutfit = asNullableString(
                    requireField(customizationObject, "equippedOutfit", customizationPath),
                    "$customizationPath.equippedOutfit",
                ),
                equippedHeadAccessory = asNullableString(
                    requireField(
                        customizationObject,
                        "equippedHeadAccessory",
                        customizationPath,
                    ),
                    "$customizationPath.equippedHeadAccessory",
                ),
                equippedEffect = asNullableString(
                    requireField(customizationObject, "equippedEffect", customizationPath),
                    "$customizationPath.equippedEffect",
                ),
            )
        } ?: BackupCustomization()

        val dailyRituals = data.entries["dailyRituals"]?.let { ritualsValue ->
            val ritualsPath = "$path.dailyRituals"
            val ritualsObject = asObject(ritualsValue, ritualsPath)
            BackupDailyRituals(
                activeDate = asNullableString(
                    requireField(ritualsObject, "activeDate", ritualsPath),
                    "$ritualsPath.activeDate",
                ),
                completedIds = asStringSet(
                    requireField(ritualsObject, "completedIds", ritualsPath),
                    "$ritualsPath.completedIds",
                ),
            )
        } ?: BackupDailyRituals()

        val memories = data.entries["memories"]?.let { memoriesValue ->
            val memoriesPath = "$path.memories"
            val memoriesObject = asObject(memoriesValue, memoriesPath)
            val entries = asArray(
                requireField(memoriesObject, "entries", memoriesPath),
                "$memoriesPath.entries",
            ).values.mapIndexed { index, entryValue ->
                val entryPath = "$memoriesPath.entries[$index]"
                val entry = asObject(entryValue, entryPath)
                BackupMemory(
                    id = asString(requireField(entry, "id", entryPath), "$entryPath.id"),
                    eventType = asString(
                        requireField(entry, "eventType", entryPath),
                        "$entryPath.eventType",
                    ),
                    title = asString(
                        requireField(entry, "title", entryPath),
                        "$entryPath.title",
                    ),
                    description = asString(
                        requireField(entry, "description", entryPath),
                        "$entryPath.description",
                    ),
                    date = asString(
                        requireField(entry, "date", entryPath),
                        "$entryPath.date",
                    ),
                    milestone = optionalNullableString(
                        entry,
                        "milestone",
                        "$entryPath.milestone",
                    ),
                    recordedAtEpochMillis = optionalLong(
                        entry,
                        "recordedAtEpochMillis",
                        "$entryPath.recordedAtEpochMillis",
                    ),
                )
            }
            BackupMemories(entries = entries)
        } ?: BackupMemories()

        return BackupData(
            quests = BackupQuests(
                activeDate = activeDate,
                progress = progress,
                claims = claims,
            ),
            progression = progression,
            achievements = achievements,
            bond = bond,
            reminder = reminder,
            quickBall = quickBall,
            customization = customization,
            dailyRituals = dailyRituals,
            memories = memories,
        )
    }

    private fun requireField(container: JsonObject, name: String, path: String): JsonValue =
        container.entries[name] ?: throw BackupFormatException("Missing $path.$name")

    private fun asObject(value: JsonValue, path: String): JsonObject =
        value as? JsonObject ?: throw BackupFormatException("$path must be an object")

    private fun asArray(value: JsonValue, path: String): JsonArray =
        value as? JsonArray ?: throw BackupFormatException("$path must be an array")

    private fun asString(value: JsonValue, path: String): String =
        (value as? JsonString)?.value ?: throw BackupFormatException("$path must be a string")

    private fun asNullableString(value: JsonValue, path: String): String? = when (value) {
        JsonNull -> null
        is JsonString -> value.value
        else -> throw BackupFormatException("$path must be a string or null")
    }

    private fun optionalNullableString(
        container: JsonObject,
        name: String,
        path: String,
    ): String? {
        val value = container.entries[name] ?: return null
        return asNullableString(value, path)
    }

    private fun optionalStringSet(
        container: JsonObject,
        name: String,
        path: String,
    ): Set<String> {
        val value = container.entries[name] ?: return emptySet()
        return asStringSet(value, path)
    }

    private fun optionalLong(
        container: JsonObject,
        name: String,
        path: String,
    ): Long {
        val value = container.entries[name] ?: return 0L
        return asLong(value, path)
    }

    private fun asBoolean(value: JsonValue, path: String): Boolean =
        (value as? JsonBoolean)?.value ?: throw BackupFormatException("$path must be a boolean")

    private fun asLong(value: JsonValue, path: String): Long {
        val number = value as? JsonNumber
            ?: throw BackupFormatException("$path must be an integer")
        if (!number.integer) {
            throw BackupFormatException("$path must be an integer")
        }
        return number.longValue ?: throw BackupFormatException("$path is out of range")
    }

    private fun asInt(value: JsonValue, path: String): Int {
        val parsed = asLong(value, path)
        if (parsed < Int.MIN_VALUE || parsed > Int.MAX_VALUE) {
            throw BackupFormatException("$path is out of range")
        }
        return parsed.toInt()
    }

    private fun asFloat(value: JsonValue, path: String): Float {
        val number = value as? JsonNumber
            ?: throw BackupFormatException("$path must be a number")
        val asFloat = number.doubleValue.toFloat()
        if (!number.doubleValue.isFinite() || !asFloat.isFinite()) {
            throw BackupFormatException("$path must be a finite number")
        }
        return asFloat
    }

    private fun asStringSet(value: JsonValue, path: String): Set<String> {
        val array = asArray(value, path)
        val result = LinkedHashSet<String>()
        array.values.forEachIndexed { index, item ->
            result.add(asString(item, "$path[$index]"))
        }
        return result
    }

    private fun String?.toJsonStringOrNull(): JsonValue =
        if (this == null) JsonNull else JsonString(this)

    private fun Set<String>.toJsonArray(): JsonArray =
        JsonArray(sorted().map { JsonString(it) })
}
