package com.rune.companion.memory

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

object EchoArchiveEngine {
    const val MAX_MEMORIES = 200
    const val MAX_ID_LENGTH = 160
    const val MAX_TITLE_LENGTH = 160
    const val MAX_DESCRIPTION_LENGTH = 500
    const val MAX_MILESTONE_LENGTH = 160

    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    private val chronologicalOrder = compareByDescending<MemoryEntry> { it.date }
        .thenByDescending { it.recordedAtEpochMillis }
        .thenBy { it.id }

    fun buildArchive(
        memories: List<MemoryEntry>,
        category: MemoryCategory? = null,
    ): MemoryArchive {
        val normalized = normalize(memories)
        val filtered = if (category == null) {
            normalized
        } else {
            normalized.filter { it.category == category }
        }
        return archiveFromNormalized(filtered, countByCategory = countCategories(normalized))
    }

    fun filterArchive(
        archive: MemoryArchive,
        category: MemoryCategory?,
    ): MemoryArchive {
        if (category == null) return archive
        val filtered = archive.entries.filter { it.category == category }
        return archiveFromNormalized(
            entries = filtered,
            countByCategory = archive.countByCategory,
        )
    }

    fun normalize(memories: List<MemoryEntry>): List<MemoryEntry> {
        val unique = LinkedHashMap<String, MemoryEntry>()
        for (memory in memories) {
            if (!isValidEntry(memory)) continue
            val existing = unique[memory.id]
            if (existing == null || memory.recordedAtEpochMillis > existing.recordedAtEpochMillis) {
                unique[memory.id] = memory
            }
        }
        val sorted = unique.values.sortedWith(chronologicalOrder)
        return trimToLimit(sorted)
    }

    fun append(
        current: List<MemoryEntry>,
        memory: MemoryEntry,
    ): List<MemoryEntry> {
        if (!isValidEntry(memory)) return normalize(current)
        if (current.any { it.id == memory.id }) return normalize(current)
        return normalize(current + memory)
    }

    fun sortChronologically(entries: List<MemoryEntry>): List<MemoryEntry> =
        entries.sortedWith(chronologicalOrder)

    fun isValidEntry(entry: MemoryEntry): Boolean =
        entry.id.isNotBlank() &&
            entry.id.length <= MAX_ID_LENGTH &&
            entry.id.startsWith("${entry.eventType.key}|") &&
            entry.title.isNotBlank() &&
            entry.title.length <= MAX_TITLE_LENGTH &&
            entry.description.isNotBlank() &&
            entry.description.length <= MAX_DESCRIPTION_LENGTH &&
            (entry.milestone == null ||
                (entry.milestone.isNotBlank() && entry.milestone.length <= MAX_MILESTONE_LENGTH)) &&
            entry.recordedAtEpochMillis >= 0L &&
            isValidDate(entry.date)

    fun isValidDate(value: String): Boolean = try {
        LocalDate.parse(value, dateFormatter).toString() == value
    } catch (_: DateTimeParseException) {
        false
    }

    private fun archiveFromNormalized(
        entries: List<MemoryEntry>,
        countByCategory: Map<MemoryCategory, Int>,
    ): MemoryArchive {
        val days = entries
            .groupBy { it.date }
            .entries
            .sortedByDescending { it.key }
            .map { (date, dayEntries) ->
                MemoryDay(date = date, memories = dayEntries)
            }
        return MemoryArchive(
            entries = entries,
            days = days,
            totalCount = entries.size,
            importantCount = entries.count { it.important },
            activeDays = days.size,
            countByCategory = countByCategory,
        )
    }

    private fun countCategories(entries: List<MemoryEntry>): Map<MemoryCategory, Int> {
        val counts = MemoryCategory.entries.associateWith { 0 }.toMutableMap()
        for (entry in entries) {
            counts[entry.category] = (counts[entry.category] ?: 0) + 1
        }
        return counts
    }

    private fun trimToLimit(sorted: List<MemoryEntry>): List<MemoryEntry> {
        if (sorted.size <= MAX_MEMORIES) return sorted
        val important = sorted.filter { it.important }.take(MAX_MEMORIES)
        val remainingSlots = MAX_MEMORIES - important.size
        val ordinary = if (remainingSlots > 0) {
            sorted.filterNot { it.important }.take(remainingSlots)
        } else {
            emptyList()
        }
        return (important + ordinary).sortedWith(chronologicalOrder)
    }
}
