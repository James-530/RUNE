package com.rune.companion.bond

data class BondLevelDefinition(
    val level: Int,
    val threshold: Long,
)

data class BondState(
    val totalPoints: Long = 0L,
    val processedClaimKeys: Set<String> = emptySet(),
    val lastVisitDate: String? = null,
    val interactionDate: String? = null,
    val interactionsToday: Int = 0,
    val pendingMilestoneLevel: Int? = null,
    val greetingDate: String? = null,
    val questInteractionDate: String? = null,
    val processedRitualKeys: Set<String> = emptySet(),
)

data class BondProgress(
    val level: Int,
    val totalPoints: Long,
    val levelThreshold: Long,
    val nextThreshold: Long?,
    val pointsIntoLevel: Long,
    val pointsForNextLevel: Long,
)
