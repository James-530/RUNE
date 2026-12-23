package com.rune.companion.collection

data class CollectionEcho(
    val date: String,
    val questId: String,
    val rewardXp: Int,
    val claimedAtEpochMillis: Long,
)

data class CollectionDay(
    val date: String,
    val echoes: List<CollectionEcho>,
)

data class CollectionArchive(
    val days: List<CollectionDay> = emptyList(),
    val totalEchoes: Int = 0,
    val activeDays: Int = 0,
)
