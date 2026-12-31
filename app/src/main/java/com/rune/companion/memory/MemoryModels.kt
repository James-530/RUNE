package com.rune.companion.memory

enum class MemoryCategory(val key: String) {
    COMPANION_MOMENTS("companion_moments"),
    BOND_MILESTONES("bond_milestones"),
    ACHIEVEMENTS("achievements"),
    QUEST_MEMORIES("quest_memories"),
    DAILY_RITUALS("daily_rituals"),
    ;

    companion object {
        fun fromKey(key: String): MemoryCategory? =
            entries.firstOrNull { it.key == key }
    }
}

enum class MemoryEventType(
    val key: String,
    val category: MemoryCategory,
    val important: Boolean,
) {
    FIRST_INTERACTION(
        key = "first_interaction",
        category = MemoryCategory.COMPANION_MOMENTS,
        important = true,
    ),
    COMPANION_MILESTONE(
        key = "companion_milestone",
        category = MemoryCategory.COMPANION_MOMENTS,
        important = false,
    ),
    BOND_MILESTONE(
        key = "bond_milestone",
        category = MemoryCategory.BOND_MILESTONES,
        important = true,
    ),
    ACHIEVEMENT_UNLOCK(
        key = "achievement_unlocked",
        category = MemoryCategory.ACHIEVEMENTS,
        important = true,
    ),
    PLAYER_LEVEL_UP(
        key = "player_level_up",
        category = MemoryCategory.ACHIEVEMENTS,
        important = true,
    ),
    QUEST_CLAIMED(
        key = "quest_claimed",
        category = MemoryCategory.QUEST_MEMORIES,
        important = false,
    ),
    QUEST_MILESTONE(
        key = "quest_milestone",
        category = MemoryCategory.QUEST_MEMORIES,
        important = true,
    ),
    DAILY_RITUAL_COMPLETED(
        key = "daily_ritual_completed",
        category = MemoryCategory.DAILY_RITUALS,
        important = false,
    ),
    DAILY_RITUALS_COMPLETE(
        key = "daily_rituals_complete",
        category = MemoryCategory.DAILY_RITUALS,
        important = true,
    ),
    ;

    companion object {
        fun fromKey(key: String): MemoryEventType? =
            entries.firstOrNull { it.key == key }
    }
}

data class MemoryEntry(
    val id: String,
    val eventType: MemoryEventType,
    val title: String,
    val description: String,
    val date: String,
    val milestone: String? = null,
    val recordedAtEpochMillis: Long = 0L,
) {
    val category: MemoryCategory
        get() = eventType.category

    val important: Boolean
        get() = eventType.important
}

data class MemoryDay(
    val date: String,
    val memories: List<MemoryEntry>,
)

data class MemoryArchive(
    val entries: List<MemoryEntry> = emptyList(),
    val days: List<MemoryDay> = emptyList(),
    val totalCount: Int = 0,
    val importantCount: Int = 0,
    val activeDays: Int = 0,
    val countByCategory: Map<MemoryCategory, Int> = emptyMap(),
)
