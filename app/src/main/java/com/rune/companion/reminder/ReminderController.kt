package com.rune.companion.reminder

import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object ReminderController {
    private const val TAG = "ReminderController"

    private val _uiState = MutableStateFlow(ReminderUiState())
    val uiState: StateFlow<ReminderUiState> = _uiState.asStateFlow()

    private var state = ReminderSettings()
    private var loaded = false

    fun refresh(context: Context) {
        val appContext = context.applicationContext
        val store = ReminderSettingsStore(appContext)
        val current = loadStateIfNeeded(store)
        DailyReminderNotifier.ensureChannel(appContext)
        publish(current, error = null)
    }

    fun reload(context: Context) {
        val appContext = context.applicationContext
        loaded = false
        val current = loadStateIfNeeded(ReminderSettingsStore(appContext))
        DailyReminderNotifier.ensureChannel(appContext)
        val scheduler = DailyReminderScheduler(appContext)
        val scheduled = if (current.enabled) {
            scheduler.schedule(current)
        } else {
            scheduler.cancel()
            true
        }
        publish(current, error = if (scheduled) null else ReminderError.SCHEDULE_FAILED)
    }

    fun setEnabled(context: Context, enabled: Boolean): Boolean {
        val appContext = context.applicationContext
        val store = ReminderSettingsStore(appContext)
        val current = loadStateIfNeeded(store)
        if (current.enabled == enabled) {
            publish(current, error = null)
            return true
        }

        val updated = current.copy(
            enabled = enabled,
            hour = ReminderSchedule.normalizeHour(current.hour),
            minute = ReminderSchedule.normalizeMinute(current.minute),
        )
        val scheduler = DailyReminderScheduler(appContext)
        if (enabled && !scheduler.schedule(updated)) {
            publish(current, ReminderError.SCHEDULE_FAILED)
            return false
        }
        if (!enabled) {
            scheduler.cancel()
        }
        if (!store.save(updated)) {
            if (enabled) {
                scheduler.cancel()
            } else {
                scheduler.schedule(current)
            }
            Log.w(TAG, "Unable to save reminder settings; keeping previous state")
            publish(current, ReminderError.SAVE_FAILED)
            return false
        }

        state = updated
        publish(updated, error = null)
        return true
    }

    fun setTime(context: Context, hour: Int, minute: Int): Boolean {
        val appContext = context.applicationContext
        val store = ReminderSettingsStore(appContext)
        val current = loadStateIfNeeded(store)
        val updated = current.copy(
            hour = ReminderSchedule.normalizeHour(hour),
            minute = ReminderSchedule.normalizeMinute(minute),
        )
        if (updated == current) {
            publish(current, error = null)
            return true
        }

        val scheduler = DailyReminderScheduler(appContext)
        if (updated.enabled && !scheduler.schedule(updated)) {
            publish(current, ReminderError.SCHEDULE_FAILED)
            return false
        }
        if (!store.save(updated)) {
            if (updated.enabled) {
                scheduler.schedule(current)
            }
            Log.w(TAG, "Unable to save reminder settings; keeping previous state")
            publish(current, ReminderError.SAVE_FAILED)
            return false
        }

        state = updated
        publish(updated, error = null)
        return true
    }

    private fun loadStateIfNeeded(store: ReminderSettingsStore): ReminderSettings {
        if (!loaded) {
            state = store.load()
            loaded = true
        }
        return state
    }

    private fun publish(settings: ReminderSettings, error: ReminderError?) {
        _uiState.value = ReminderUiState(
            loaded = true,
            settings = settings,
            error = error,
        )
    }
}
