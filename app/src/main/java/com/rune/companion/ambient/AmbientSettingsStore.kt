package com.rune.companion.ambient

import android.content.Context

interface AmbientPreferences {
    fun getBoolean(key: String, defaultValue: Boolean): Boolean
    fun putBooleans(values: Map<String, Boolean>): Boolean
}

private class SharedPreferencesAmbientPreferences(context: Context) : AmbientPreferences {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    override fun getBoolean(key: String, defaultValue: Boolean): Boolean =
        preferences.getBoolean(key, defaultValue)

    override fun putBooleans(values: Map<String, Boolean>): Boolean {
        val editor = preferences.edit()
        for ((key, value) in values) {
            editor.putBoolean(key, value)
        }
        return editor.commit()
    }

    private companion object {
        const val PREFERENCES_NAME = "rune_ambient_settings"
    }
}

class AmbientSettingsStore(private val preferences: AmbientPreferences) {
    constructor(context: Context) : this(SharedPreferencesAmbientPreferences(context))

    fun load(): AmbientSettings = AmbientSettings(
        enabled = preferences.getBoolean(KEY_ENABLED, true),
        reducedActivity = preferences.getBoolean(KEY_REDUCED_ACTIVITY, false),
    )

    fun save(settings: AmbientSettings): Boolean = preferences.putBooleans(
        mapOf(
            KEY_ENABLED to settings.enabled,
            KEY_REDUCED_ACTIVITY to settings.reducedActivity,
        ),
    )

    private companion object {
        const val KEY_ENABLED = "enabled"
        const val KEY_REDUCED_ACTIVITY = "reduced_activity"
    }
}
