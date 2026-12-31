package com.rune.companion.memory

import android.content.Context
import android.util.Log
import com.rune.companion.quests.DailyQuestCatalog
import com.rune.companion.quests.QuestStateStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EchoArchiveUiState(
    val loaded: Boolean = false,
    val archive: MemoryArchive = MemoryArchive(),
)

object EchoArchiveController {
    private const val TAG = "EchoArchiveController"

    private val _uiState = MutableStateFlow(EchoArchiveUiState())
    val uiState: StateFlow<EchoArchiveUiState> = _uiState.asStateFlow()

    private var memories: List<MemoryEntry>? = null

    fun refresh(context: Context) {
        val appContext = context.applicationContext
        val store = EchoArchiveStateStore(appContext)
        memories = loadOrMigrateLegacyClaims(appContext, store)
        publish(memories.orEmpty())
    }

    fun reload(context: Context) {
        memories = null
        refresh(context)
    }

    fun record(context: Context, memory: MemoryEntry) {
        recordAll(context, listOf(memory))
    }

    fun recordAll(context: Context, newMemories: List<MemoryEntry>) {
        if (newMemories.isEmpty()) return
        val appContext = context.applicationContext
        val store = EchoArchiveStateStore(appContext)
        val current = memories ?: loadOrMigrateLegacyClaims(appContext, store)
        val normalizedCurrent = EchoArchiveEngine.normalize(current)
        val existingIds = normalizedCurrent.mapTo(HashSet()) { it.id }
        val additions = newMemories.filter { it.id !in existingIds }
        if (additions.isEmpty()) {
            memories = normalizedCurrent
            return
        }
        val merged = EchoArchiveEngine.normalize(normalizedCurrent + additions)
        if (merged == normalizedCurrent) {
            memories = normalizedCurrent
            return
        }
        if (store.save(merged)) {
            memories = merged
            publish(merged)
        } else {
            Log.w(TAG, "Unable to save Echo Archive memories; keeping last saved archive")
        }
    }

    private fun loadOrMigrateLegacyClaims(
        appContext: Context,
        store: EchoArchiveStateStore,
    ): List<MemoryEntry> {
        val saved = store.load()
        if (saved.isNotEmpty()) return saved
        val claims = QuestStateStore(appContext)
            .load(DailyQuestCatalog.quests)
            .claims
        if (claims.isEmpty()) return emptyList()
        val migrated = EchoArchiveEngine.normalize(MemoryCatalog.fromQuestClaims(claims))
        if (migrated.isEmpty()) return emptyList()
        return if (store.save(migrated)) migrated else emptyList()
    }

    private fun publish(entries: List<MemoryEntry>) {
        _uiState.value = EchoArchiveUiState(
            loaded = true,
            archive = EchoArchiveEngine.buildArchive(entries),
        )
    }
}
