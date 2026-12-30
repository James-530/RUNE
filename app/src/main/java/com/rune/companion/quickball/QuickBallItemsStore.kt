package com.rune.companion.quickball

import android.content.Context

class QuickBallItemsStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    fun load(): List<List<QuickBallAction>> {
        if (preferences.contains(KEY_SLOT_ITEMS)) {
            return QuickBallSlotRules.decodeSlots(
                preferences.getString(KEY_SLOT_ITEMS, "").orEmpty(),
            )
        }

        if (preferences.contains(KEY_LEGACY_SLOTS)) {
            val legacyNames = preferences.getStringSet(KEY_LEGACY_SLOTS, null)
            val migrated = QuickBallSlotRules.migrateFromLegacySlotNames(
                legacyNames?.filterNotNull()?.toSet(),
            )
            persistMigration(
                migrated = migrated,
                legacyKey = KEY_LEGACY_SLOTS,
            )
            return migrated
        }

        if (preferences.contains(KEY_ENABLED)) {
            val legacyNames = preferences.getStringSet(KEY_ENABLED, null)
            val migrated = QuickBallSlotRules.migrateFromEnabledNames(
                legacyNames?.filterNotNull()?.toSet(),
            )
            persistMigration(
                migrated = migrated,
                legacyKey = KEY_ENABLED,
            )
            return migrated
        }

        return QuickBallSlotRules.defaultSlots()
    }

    fun save(slots: List<List<QuickBallAction>>): Boolean {
        val sanitized = QuickBallSlotRules.sanitizeSlots(slots)
        val encoded = QuickBallSlotRules.encodeSlots(sanitized)
        return preferences.edit()
            .putString(KEY_SLOT_ITEMS, encoded)
            .commit()
    }

    private fun persistMigration(
        migrated: List<List<QuickBallAction>>,
        legacyKey: String,
    ) {
        val encoded = QuickBallSlotRules.encodeSlots(migrated)
        preferences.edit()
            .putString(KEY_SLOT_ITEMS, encoded)
            .remove(legacyKey)
            .commit()
    }

    private companion object {
        const val PREFERENCES_NAME = "quick_ball_items"
        const val KEY_SLOT_ITEMS = "slot_items"
        const val KEY_LEGACY_SLOTS = "slots" // rejected single-action slot preference
        const val KEY_ENABLED = "enabled_items" // legacy enabled-action preference
    }
}
