package com.rune.companion.reminder

import android.content.Context

class ReminderSettingsStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    fun load(): ReminderSettings {
        val enabled = preferences.getBoolean(KEY_ENABLED, false)
        val hour = ReminderSchedule.normalizeHour(
            preferences.getInt(KEY_HOUR, ReminderSchedule.DEFAULT_HOUR),
        )
        val minute = ReminderSchedule.normalizeMinute(
            preferences.getInt(KEY_MINUTE, ReminderSchedule.DEFAULT_MINUTE),
        )
        return ReminderSettings(
            enabled = enabled,
            hour = hour,
            minute = minute,
        )
    }

    fun save(settings: ReminderSettings): Boolean {
        val editor = preferences.edit()
        editor.putBoolean(KEY_ENABLED, settings.enabled)
        editor.putInt(KEY_HOUR, ReminderSchedule.normalizeHour(settings.hour))
        editor.putInt(KEY_MINUTE, ReminderSchedule.normalizeMinute(settings.minute))
        return editor.commit()
    }

    private companion object {
        const val PREFERENCES_NAME = "rune_reminder_settings"
        const val KEY_ENABLED = "enabled"
        const val KEY_HOUR = "hour"
        const val KEY_MINUTE = "minute"
    }
}
