package com.rune.companion.progression

data class LevelUpEvent(
    val previousLevel: Int,
    val newLevel: Int,
)

data class ProgressionState(
    val totalXp: Long = 0L,
    val processedClaimKeys: Set<String> = emptySet(),
    val pendingLevelUp: LevelUpEvent? = null,
)

data class LevelProgress(
    val level: Int = 1,
    val totalXp: Long = 0L,
    val xpIntoLevel: Long = 0L,
    val xpForNextLevel: Long = 100L,
)

data class ProgressionSyncResult(
    val state: ProgressionState,
    val newLevelUp: LevelUpEvent? = null,
)

data class ProgressionSaveResult(
    val state: ProgressionState,
    val saved: Boolean,
    val changed: Boolean,
)
