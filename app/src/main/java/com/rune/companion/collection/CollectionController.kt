package com.rune.companion.collection

import android.content.Context
import com.rune.companion.quests.DailyQuestCatalog
import com.rune.companion.quests.QuestStateStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CollectionUiState(
    val loaded: Boolean = false,
    val archive: CollectionArchive = CollectionArchive(),
)

object CollectionController {
    private val _uiState = MutableStateFlow(CollectionUiState())
    val uiState: StateFlow<CollectionUiState> = _uiState.asStateFlow()

    fun refresh(context: Context) {
        val claims = QuestStateStore(context.applicationContext)
            .load(DailyQuestCatalog.quests)
            .claims
        _uiState.value = CollectionUiState(
            loaded = true,
            archive = CollectionEngine.buildArchive(claims),
        )
    }
}
