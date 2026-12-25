package com.rune.companion.backup

import com.rune.companion.customization.CustomizationCatalog

internal object BackupTestFixtures {
    fun dataA(): BackupData = BackupData(
        quests = BackupQuests(
            activeDate = "2026-12-24",
            progress = linkedMapOf(
                "daily_check_in" to 1,
                "visit_quests" to 1,
                "quick_ball_ready" to 1,
            ),
            claims = listOf(
                BackupQuestClaim(
                    date = "2026-12-24",
                    questId = "daily_check_in",
                    rewardXp = 10,
                    claimedAtEpochMillis = 1000L,
                ),
                BackupQuestClaim(
                    date = "2026-12-24",
                    questId = "visit_quests",
                    rewardXp = 10,
                    claimedAtEpochMillis = 2000L,
                ),
            ),
        ),
        progression = BackupProgression(
            totalXp = 120L,
            processedClaimKeys = linkedSetOf(
                "2026-12-24|daily_check_in",
                "2026-12-24|visit_quests",
            ),
            pendingLevelUp = BackupLevelUp(previousLevel = 1, newLevel = 2),
        ),
        achievements = BackupAchievements(
            unlockedIds = linkedSetOf("first_steps", "dedicated"),
        ),
        bond = BackupBond(
            totalPoints = 30L,
            processedClaimKeys = linkedSetOf(
                "2026-12-24|daily_check_in",
                "2026-12-24|visit_quests",
            ),
            lastVisitDate = "2026-12-24",
            interactionDate = "2026-12-24",
            interactionsToday = 3,
            pendingMilestoneLevel = 2,
        ),
        reminder = BackupReminder(
            enabled = true,
            hour = 8,
            minute = 30,
        ),
        quickBall = BackupQuickBall(
            xFraction = 0.25f,
            yFraction = 0.75f,
        ),
        customization = BackupCustomization(
            equippedOutfit = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            equippedHeadAccessory = CustomizationCatalog.HEAD_ACCESSORY_HALO_RING_ID,
            equippedEffect = CustomizationCatalog.EFFECT_QUEST_SPARK_ID,
        ),
    )

    fun dataB(): BackupData = BackupData(
        quests = BackupQuests(
            activeDate = "2026-12-25",
            progress = linkedMapOf(
                "daily_check_in" to 0,
                "visit_quests" to 1,
                "quick_ball_ready" to 0,
            ),
            claims = listOf(
                BackupQuestClaim(
                    date = "2026-12-25",
                    questId = "quick_ball_ready",
                    rewardXp = 15,
                    claimedAtEpochMillis = 3000L,
                ),
            ),
        ),
        progression = BackupProgression(
            totalXp = 15L,
            processedClaimKeys = linkedSetOf("2026-12-25|quick_ball_ready"),
            pendingLevelUp = null,
        ),
        achievements = BackupAchievements(unlockedIds = emptySet()),
        bond = BackupBond(
            totalPoints = 2L,
            processedClaimKeys = linkedSetOf("2026-12-25|quick_ball_ready"),
            lastVisitDate = "2026-12-25",
            interactionDate = "2026-12-25",
            interactionsToday = 1,
            pendingMilestoneLevel = null,
        ),
        reminder = BackupReminder(
            enabled = false,
            hour = 8,
            minute = 0,
        ),
        quickBall = BackupQuickBall(
            xFraction = 1.0f,
            yFraction = 0.33f,
        ),
    )

    fun backupA(): RuneBackup = RuneBackup(
        exportedAtEpochMillis = 1766534400000L,
        data = dataA(),
    )
}
