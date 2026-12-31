package com.rune.companion.memory

object MemoryArchiveCodec {
    private const val FIELD_SEPARATOR = '|'
    private const val FIELD_COUNT = 7

    fun encode(memory: MemoryEntry): String = listOf(
        memory.id,
        memory.eventType.key,
        memory.date,
        memory.recordedAtEpochMillis.toString(),
        memory.title,
        memory.description,
        memory.milestone.orEmpty(),
    ).joinToString(FIELD_SEPARATOR.toString()) { escape(it) }

    fun decode(line: String): MemoryEntry? {
        val parts = splitFields(line) ?: return null
        if (parts.size != FIELD_COUNT) return null
        val eventType = MemoryEventType.fromKey(decodeField(parts[1]) ?: return null) ?: return null
        val timestamp = decodeField(parts[3])?.toLongOrNull() ?: return null
        val milestone = decodeField(parts[6])?.takeIf { it.isNotEmpty() }
        val memory = MemoryEntry(
            id = decodeField(parts[0]) ?: return null,
            eventType = eventType,
            date = decodeField(parts[2]) ?: return null,
            title = decodeField(parts[4]) ?: return null,
            description = decodeField(parts[5]) ?: return null,
            milestone = milestone,
            recordedAtEpochMillis = timestamp,
        )
        return memory.takeIf { EchoArchiveEngine.isValidEntry(it) }
    }

    private fun splitFields(line: String): List<String>? {
        val parts = mutableListOf<String>()
        val current = StringBuilder()
        for (character in line) {
            if (character == FIELD_SEPARATOR) {
                parts += current.toString()
                current.clear()
            } else {
                current.append(character)
            }
        }
        parts += current.toString()
        return parts
    }

    private fun escape(value: String): String = buildString(value.length) {
        for (character in value) {
            when (character) {
                '%' -> append("%25")
                '|' -> append("%7C")
                '\n' -> append("%0A")
                '\r' -> append("%0D")
                else -> append(character)
            }
        }
    }

    private fun decodeField(value: String): String? {
        if ('%' !in value) return value
        val output = StringBuilder(value.length)
        var index = 0
        while (index < value.length) {
            val character = value[index]
            if (character != '%') {
                output.append(character)
                index++
                continue
            }
            if (index + 2 >= value.length) return null
            val code = value.substring(index + 1, index + 3).toIntOrNull(16) ?: return null
            output.append(code.toChar())
            index += 3
        }
        return output.toString()
    }
}
