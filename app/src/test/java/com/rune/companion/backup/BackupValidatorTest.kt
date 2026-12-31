package com.rune.companion.backup

import com.rune.companion.customization.CustomizationCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupValidatorTest {
    private fun dataA(): BackupData = BackupTestFixtures.dataA()

    private fun dataB(): BackupData = BackupTestFixtures.dataB()

    private fun assertInvalid(data: BackupData) {
        assertThrows(BackupValidationException::class.java) {
            BackupValidator.validateData(data)
        }
    }

    @Test
    fun validBackup_passesAndBuildsSummary() {
        val validated = BackupValidator.validate(
            RuneBackup(
                exportedAtEpochMillis = 1000L,
                data = dataA(),
            ),
        )
        val summary = BackupValidator.summarize(validated)

        assertEquals(dataA(), validated)
        assertEquals(2, summary.claimCount)
        assertEquals(120L, summary.totalXp)
        assertEquals(2, summary.level)
        assertEquals(2, summary.unlockedAchievementCount)
        assertEquals(30L, summary.bondPoints)
        assertEquals(true, summary.reminderEnabled)
        assertEquals(8, summary.reminderHour)
        assertEquals(30, summary.reminderMinute)
        assertEquals(3, summary.equippedCosmeticCount)
    }

    @Test
    fun unknownCosmeticId_fallsBackToDefault() {
        val validated = BackupValidator.validateData(
            dataA().copy(
                customization = dataA().customization.copy(
                    equippedOutfit = "unknown_outfit",
                ),
            ),
        )

        assertEquals(null, validated.customization.equippedOutfit)
        assertEquals(
            dataA().customization.equippedHeadAccessory,
            validated.customization.equippedHeadAccessory,
        )
        assertEquals(
            dataA().customization.equippedEffect,
            validated.customization.equippedEffect,
        )
    }

    @Test
    fun wrongSlotCosmeticId_fallsBackToDefault() {
        val validated = BackupValidator.validateData(
            dataA().copy(
                customization = BackupCustomization(
                    equippedOutfit = CustomizationCatalog.HEAD_ACCESSORY_HALO_RING_ID,
                    equippedHeadAccessory = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
                    equippedEffect = CustomizationCatalog.EFFECT_QUEST_SPARK_ID,
                ),
            ),
        )

        assertEquals(null, validated.customization.equippedOutfit)
        assertEquals(null, validated.customization.equippedHeadAccessory)
        assertEquals(
            CustomizationCatalog.EFFECT_QUEST_SPARK_ID,
            validated.customization.equippedEffect,
        )
    }

    @Test
    fun lockedCosmeticId_fallsBackToDefault() {
        val validated = BackupValidator.validateData(
            dataA().copy(
                customization = BackupCustomization(
                    equippedOutfit = CustomizationCatalog.OUTFIT_STARLIGHT_SHELL_ID,
                    equippedHeadAccessory = CustomizationCatalog.HEAD_ACCESSORY_HALO_RING_ID,
                    equippedEffect = CustomizationCatalog.EFFECT_SOFT_GLOW_ID,
                ),
            ),
        )

        assertEquals(null, validated.customization.equippedOutfit)
        assertEquals(
            CustomizationCatalog.HEAD_ACCESSORY_HALO_RING_ID,
            validated.customization.equippedHeadAccessory,
        )
        assertEquals(null, validated.customization.equippedEffect)
    }

    @Test
    fun cosmeticUnlocksUseBackupOwnProgressionBondAndAchievements() {
        val validated = BackupValidator.validateData(
            dataB().copy(
                customization = BackupCustomization(
                    equippedOutfit = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
                    equippedHeadAccessory = CustomizationCatalog.HEAD_ACCESSORY_HALO_RING_ID,
                    equippedEffect = CustomizationCatalog.EFFECT_SOFT_GLOW_ID,
                ),
            ),
        )

        assertEquals(BackupCustomization(), validated.customization)
        assertEquals(0, BackupValidator.summarize(validated).equippedCosmeticCount)
    }

    @Test
    fun defaultCosmeticIds_canonicalizeToNull() {
        val validated = BackupValidator.validateData(
            dataA().copy(
                customization = BackupCustomization(
                    equippedOutfit = CustomizationCatalog.DEFAULT_OUTFIT_ID,
                    equippedHeadAccessory = CustomizationCatalog.DEFAULT_HEAD_ACCESSORY_ID,
                    equippedEffect = CustomizationCatalog.DEFAULT_EFFECT_ID,
                ),
            ),
        )

        assertEquals(BackupCustomization(), validated.customization)
    }

    @Test
    fun negativeExportTimestamp_isRejected() {
        assertThrows(BackupValidationException::class.java) {
            BackupValidator.validate(
                RuneBackup(
                    exportedAtEpochMillis = -1L,
                    data = dataA(),
                ),
            )
        }
    }

    @Test
    fun canonicalize_ordersClaimsProgressAndSetsDeterministically() {
        val reordered = dataA().let { data ->
            data.copy(
                quests = data.quests.copy(
                    progress = linkedMapOf(
                        "quick_ball_ready" to 1,
                        "visit_quests" to 1,
                        "daily_check_in" to 1,
                    ),
                    claims = data.quests.claims.reversed(),
                ),
                progression = data.progression.copy(
                    processedClaimKeys = linkedSetOf(
                        "2026-12-24|visit_quests",
                        "2026-12-24|daily_check_in",
                    ),
                ),
                achievements = data.achievements.copy(
                    unlockedIds = linkedSetOf("first_steps", "dedicated"),
                ),
            )
        }

        val canonical = BackupValidator.canonicalize(reordered)

        assertEquals(
            listOf("daily_check_in", "visit_quests", "quick_ball_ready"),
            canonical.quests.progress.keys.toList(),
        )
        assertEquals(
            listOf("2026-12-24|daily_check_in", "2026-12-24|visit_quests"),
            canonical.progression.processedClaimKeys.toList(),
        )
        assertEquals(
            listOf("dedicated", "first_steps"),
            canonical.achievements.unlockedIds.toList(),
        )
        assertEquals(
            listOf("daily_check_in", "visit_quests"),
            canonical.quests.claims.map { it.questId },
        )
    }

    @Test
    fun invalidDates_areRejected() {
        assertInvalid(
            dataA().copy(
                quests = dataA().quests.copy(activeDate = "2026-02-30"),
            ),
        )
        assertInvalid(
            dataA().copy(
                quests = dataA().quests.copy(activeDate = "2026-1-1"),
            ),
        )
        val invalidClaimDate = dataA().let { data ->
            data.copy(
                quests = data.quests.copy(
                    claims = data.quests.claims.mapIndexed { index, claim ->
                        if (index == 0) claim.copy(date = "2026-13-01") else claim
                    },
                ),
            )
        }
        assertInvalid(invalidClaimDate)
        assertInvalid(
            dataA().copy(
                bond = dataA().bond.copy(lastVisitDate = "not-a-date"),
            ),
        )
        assertInvalid(
            dataA().copy(
                bond = dataA().bond.copy(interactionDate = "2026-04-31"),
            ),
        )
    }

    @Test
    fun questProgressMustMatchCatalogAndTargets() {
        assertInvalid(
            dataA().copy(
                quests = dataA().quests.copy(
                    progress = dataA().quests.progress - "visit_quests",
                ),
            ),
        )
        assertInvalid(
            dataA().copy(
                quests = dataA().quests.copy(
                    progress = dataA().quests.progress + ("unknown_quest" to 0),
                ),
            ),
        )
        assertInvalid(
            dataA().copy(
                quests = dataA().quests.copy(
                    progress = dataA().quests.progress + ("visit_quests" to 2),
                ),
            ),
        )
        assertInvalid(
            dataA().copy(
                quests = dataA().quests.copy(
                    progress = dataA().quests.progress + ("visit_quests" to -1),
                ),
            ),
        )
    }

    @Test
    fun duplicateAndUnknownClaims_areRejected() {
        val duplicate = dataA().let { data ->
            data.copy(
                quests = data.quests.copy(
                    claims = data.quests.claims + data.quests.claims.first().copy(
                        claimedAtEpochMillis = 9999L,
                    ),
                ),
            )
        }
        assertInvalid(duplicate)

        val unknownQuest = dataA().let { data ->
            data.copy(
                quests = data.quests.copy(
                    claims = data.quests.claims + BackupQuestClaim(
                        date = "2026-12-24",
                        questId = "unknown_quest",
                        rewardXp = 5,
                        claimedAtEpochMillis = 3000L,
                    ),
                ),
            )
        }
        assertInvalid(unknownQuest)

        val negativeReward = dataA().let { data ->
            data.copy(
                quests = data.quests.copy(
                    claims = listOf(data.quests.claims.first().copy(rewardXp = -1)),
                ),
            )
        }
        assertInvalid(negativeReward)

        val negativeTimestamp = dataA().let { data ->
            data.copy(
                quests = data.quests.copy(
                    claims = listOf(
                        data.quests.claims.first().copy(claimedAtEpochMillis = -1L),
                    ),
                ),
            )
        }
        assertInvalid(negativeTimestamp)
    }

    @Test
    fun progressionRules_areEnforced() {
        assertInvalid(
            dataA().copy(
                progression = dataA().progression.copy(totalXp = -1L),
            ),
        )
        assertInvalid(
            dataA().copy(
                progression = dataA().progression.copy(
                    processedClaimKeys = dataA().progression.processedClaimKeys + "malformed",
                ),
            ),
        )
        assertInvalid(
            dataA().copy(
                progression = dataA().progression.copy(
                    processedClaimKeys = dataA().progression.processedClaimKeys +
                        "2026-02-30|daily_check_in",
                ),
            ),
        )
        assertInvalid(
            dataB().copy(
                progression = dataB().progression.copy(
                    processedClaimKeys = dataB().progression.processedClaimKeys +
                        "2026-12-25|daily_check_in",
                ),
            ),
        )
        assertInvalid(
            dataA().copy(
                progression = dataA().progression.copy(
                    processedClaimKeys = dataA().progression.processedClaimKeys +
                        "2026-12-24|unknown_quest",
                ),
            ),
        )
    }

    @Test
    fun pendingLevelUpRules_areEnforced() {
        assertInvalid(
            dataA().copy(
                progression = dataA().progression.copy(
                    pendingLevelUp = BackupLevelUp(previousLevel = 0, newLevel = 2),
                ),
            ),
        )
        assertInvalid(
            dataA().copy(
                progression = dataA().progression.copy(
                    pendingLevelUp = BackupLevelUp(previousLevel = 2, newLevel = 2),
                ),
            ),
        )
        assertInvalid(
            dataA().copy(
                progression = dataA().progression.copy(
                    pendingLevelUp = BackupLevelUp(previousLevel = 1, newLevel = 3),
                ),
            ),
        )
    }

    @Test
    fun unknownAchievementId_isRejected() {
        assertInvalid(
            dataA().copy(
                achievements = BackupAchievements(
                    unlockedIds = dataA().achievements.unlockedIds + "unknown_achievement",
                ),
            ),
        )
    }

    @Test
    fun bondRules_areEnforced() {
        assertInvalid(
            dataA().copy(
                bond = dataA().bond.copy(totalPoints = -1L),
            ),
        )
        assertInvalid(
            dataA().copy(
                bond = dataA().bond.copy(interactionsToday = 6),
            ),
        )
        assertInvalid(
            dataA().copy(
                bond = dataA().bond.copy(pendingMilestoneLevel = 1),
            ),
        )
        assertInvalid(
            dataA().copy(
                bond = dataA().bond.copy(pendingMilestoneLevel = 99),
            ),
        )
        assertInvalid(
            dataA().copy(
                bond = dataA().bond.copy(
                    totalPoints = 0L,
                    pendingMilestoneLevel = 2,
                ),
            ),
        )
        assertInvalid(
            dataB().copy(
                bond = dataB().bond.copy(
                    processedClaimKeys = dataB().bond.processedClaimKeys +
                        "2026-12-25|daily_check_in",
                ),
            ),
        )
        assertInvalid(
            dataA().copy(
                bond = dataA().bond.copy(greetingDate = "not-a-date"),
            ),
        )
        assertInvalid(
            dataA().copy(
                bond = dataA().bond.copy(questInteractionDate = "2026-04-31"),
            ),
        )
        val validated = BackupValidator.validateData(
            dataA().copy(
                bond = dataA().bond.copy(
                    greetingDate = "2026-12-23",
                    questInteractionDate = "2026-12-24",
                ),
            ),
        )
        assertEquals("2026-12-23", validated.bond.greetingDate)
        assertEquals("2026-12-24", validated.bond.questInteractionDate)
    }

    @Test
    fun dailyRitualRules_areEnforced() {
        assertInvalid(
            dataA().copy(
                dailyRituals = BackupDailyRituals(activeDate = "not-a-date"),
            ),
        )
        assertInvalid(
            dataA().copy(
                dailyRituals = BackupDailyRituals(activeDate = "2026-12-24", completedIds = setOf("unknown")),
            ),
        )
        assertInvalid(
            dataA().copy(
                dailyRituals = BackupDailyRituals(
                    activeDate = null,
                    completedIds = setOf("morning_greeting"),
                ),
            ),
        )
        assertInvalid(
            dataA().copy(
                bond = dataA().bond.copy(
                    processedRitualKeys = setOf("2026-12-24|unknown"),
                ),
            ),
        )
        assertInvalid(
            dataA().copy(
                bond = dataA().bond.copy(
                    processedRitualKeys = setOf("not-a-date|morning_greeting"),
                ),
            ),
        )
        assertInvalid(
            dataA().copy(
                bond = dataA().bond.copy(
                    processedRitualKeys = setOf("malformed"),
                ),
            ),
        )

        val validated = BackupValidator.validateData(
            dataA().copy(
                bond = dataA().bond.copy(
                    processedRitualKeys = setOf(
                        "2026-12-24|moment_together",
                        "2026-12-24|morning_greeting",
                    ),
                ),
                dailyRituals = BackupDailyRituals(
                    activeDate = "2026-12-24",
                    completedIds = setOf("moment_together", "morning_greeting"),
                ),
            ),
        )
        assertEquals(
            listOf("2026-12-24|moment_together", "2026-12-24|morning_greeting"),
            validated.bond.processedRitualKeys.toList(),
        )
        assertEquals(
            listOf("moment_together", "morning_greeting"),
            validated.dailyRituals.completedIds.toList(),
        )
    }

    @Test
    fun reminderRules_areEnforced() {
        assertInvalid(
            dataA().copy(
                reminder = dataA().reminder.copy(hour = 24),
            ),
        )
        assertInvalid(
            dataA().copy(
                reminder = dataA().reminder.copy(hour = -1),
            ),
        )
        assertInvalid(
            dataA().copy(
                reminder = dataA().reminder.copy(minute = 60),
            ),
        )
    }

    @Test
    fun quickBallRules_areEnforced() {
        assertInvalid(
            dataA().copy(
                quickBall = BackupQuickBall(xFraction = 1.01f, yFraction = 0.5f),
            ),
        )
        assertInvalid(
            dataA().copy(
                quickBall = BackupQuickBall(xFraction = 0.5f, yFraction = -0.01f),
            ),
        )
        assertInvalid(
            dataA().copy(
                quickBall = BackupQuickBall(xFraction = Float.NaN, yFraction = 0.5f),
            ),
        )
        assertInvalid(
            dataA().copy(
                quickBall = BackupQuickBall(xFraction = 0.5f, yFraction = Float.POSITIVE_INFINITY),
            ),
        )
    }

    @Test
    fun normalizeCosmeticAvailability_dropsIdsWithoutAvailableArtwork() {
        val customization = BackupCustomization(
            equippedOutfit = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            equippedHeadAccessory = CustomizationCatalog.HEAD_ACCESSORY_HALO_RING_ID,
            equippedEffect = CustomizationCatalog.EFFECT_QUEST_SPARK_ID,
        )

        val normalized = BackupValidator.normalizeCosmeticAvailability(
            customization = customization,
            availableItemIds = setOf(
                CustomizationCatalog.DEFAULT_OUTFIT_ID,
                CustomizationCatalog.DEFAULT_HEAD_ACCESSORY_ID,
                CustomizationCatalog.DEFAULT_EFFECT_ID,
            ),
        )

        assertEquals(BackupCustomization(), normalized)
    }

    @Test
    fun normalizeCosmeticAvailability_keepsAvailableIds() {
        val customization = BackupCustomization(
            equippedOutfit = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            equippedHeadAccessory = CustomizationCatalog.HEAD_ACCESSORY_HALO_RING_ID,
            equippedEffect = CustomizationCatalog.EFFECT_QUEST_SPARK_ID,
        )
        val availableItemIds = setOf(
            CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            CustomizationCatalog.HEAD_ACCESSORY_HALO_RING_ID,
            CustomizationCatalog.EFFECT_QUEST_SPARK_ID,
        )

        val normalized = BackupValidator.normalizeCosmeticAvailability(
            customization = customization,
            availableItemIds = availableItemIds,
        )

        assertEquals(customization, normalized)
    }
}
