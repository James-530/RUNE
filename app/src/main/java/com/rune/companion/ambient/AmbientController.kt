package com.rune.companion.ambient

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AmbientController {
    private val _uiState = MutableStateFlow(AmbientUiState())
    val uiState: StateFlow<AmbientUiState> = _uiState.asStateFlow()

    private var state = AmbientSettings()
    private var loaded = false

    @Synchronized
    fun refresh(context: Context) {
        val current = loadStateIfNeeded(AmbientSettingsStore(context.applicationContext))
        publish(current, saveFailed = false)
    }

    @Synchronized
    fun setEnabled(context: Context, enabled: Boolean): Boolean {
        val store = AmbientSettingsStore(context.applicationContext)
        val current = loadStateIfNeeded(store)
        if (current.enabled == enabled) {
            publish(current, saveFailed = false)
            return true
        }
        return save(store, current, current.copy(enabled = enabled))
    }

    @Synchronized
    fun setReducedActivity(context: Context, reducedActivity: Boolean): Boolean {
        val store = AmbientSettingsStore(context.applicationContext)
        val current = loadStateIfNeeded(store)
        if (current.reducedActivity == reducedActivity) {
            publish(current, saveFailed = false)
            return true
        }
        return save(store, current, current.copy(reducedActivity = reducedActivity))
    }

    private fun save(
        store: AmbientSettingsStore,
        current: AmbientSettings,
        updated: AmbientSettings,
    ): Boolean {
        if (!store.save(updated)) {
            publish(current, saveFailed = true)
            return false
        }
        state = updated
        publish(updated, saveFailed = false)
        return true
    }

    private fun loadStateIfNeeded(store: AmbientSettingsStore): AmbientSettings {
        if (!loaded) {
            state = store.load()
            loaded = true
        }
        return state
    }

    private fun publish(settings: AmbientSettings, saveFailed: Boolean) {
        _uiState.value = AmbientUiState(
            loaded = true,
            settings = settings,
            saveFailed = saveFailed,
        )
    }
}
