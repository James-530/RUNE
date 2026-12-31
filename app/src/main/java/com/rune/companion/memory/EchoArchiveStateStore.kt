package com.rune.companion.memory

import android.content.Context

class EchoArchiveStateStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    fun load(): List<MemoryEntry> {
        val encoded = preferences.getStringSet(KEY_MEMORIES, emptySet()).orEmpty()
        val decoded = encoded.mapNotNull { line -> MemoryArchiveCodec.decode(line) }
        return EchoArchiveEngine.normalize(decoded)
    }

    fun save(memories: List<MemoryEntry>): Boolean {
        val normalized = EchoArchiveEngine.normalize(memories)
        val encoded = LinkedHashSet<String>()
        normalized.forEach { memory ->
            MemoryArchiveCodec.encode(memory).takeIf { it.isNotEmpty() }?.let(encoded::add)
        }
        return preferences.edit()
            .putStringSet(KEY_MEMORIES, encoded)
            .commit()
    }

    private companion object {
        const val PREFERENCES_NAME = "rune_echo_archive"
        const val KEY_MEMORIES = "memories"
    }
}
