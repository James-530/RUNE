package com.rune.companion.customization

import android.content.Context

interface CustomizationPreferences {
    fun getString(key: String): String?

    fun putStrings(values: Map<String, String?>): Boolean
}

private class SharedPreferencesCustomizationPreferences(context: Context) : CustomizationPreferences {
    private val preferences = context.applicationContext.getSharedPreferences(
        CustomizationStateStore.PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    override fun getString(key: String): String? = preferences.getString(key, null)

    override fun putStrings(values: Map<String, String?>): Boolean {
        val editor = preferences.edit()
        for ((key, value) in values) {
            if (value == null) {
                editor.remove(key)
            } else {
                editor.putString(key, value)
            }
        }
        return editor.commit()
    }
}

class CustomizationStateStore(
    private val preferences: CustomizationPreferences,
) {
    constructor(context: Context) : this(SharedPreferencesCustomizationPreferences(context))

    fun load(): EquippedCosmetics = EquippedCosmetics(
        outfitId = loadId(KEY_EQUIPPED_OUTFIT, CosmeticSlot.OUTFIT),
        headAccessoryId = loadId(KEY_EQUIPPED_HEAD_ACCESSORY, CosmeticSlot.HEAD_ACCESSORY),
        effectId = loadId(KEY_EQUIPPED_EFFECT, CosmeticSlot.EFFECT),
    )

    fun save(equipped: EquippedCosmetics): Boolean {
        val values = linkedMapOf(
            KEY_EQUIPPED_OUTFIT to storedId(equipped.outfitId, CosmeticSlot.OUTFIT),
            KEY_EQUIPPED_HEAD_ACCESSORY to storedId(
                equipped.headAccessoryId,
                CosmeticSlot.HEAD_ACCESSORY,
            ),
            KEY_EQUIPPED_EFFECT to storedId(equipped.effectId, CosmeticSlot.EFFECT),
        )
        return preferences.putStrings(values)
    }

    private fun loadId(key: String, slot: CosmeticSlot): String =
        preferences.getString(key)?.takeIf { it.isNotBlank() }
            ?: CustomizationCatalog.defaultIdFor(slot)

    private fun storedId(itemId: String, slot: CosmeticSlot): String? =
        itemId.takeIf {
            it.isNotBlank() && it != CustomizationCatalog.defaultIdFor(slot)
        }

    companion object {
        const val PREFERENCES_NAME = "rune_customization_state"
        const val KEY_EQUIPPED_OUTFIT = "equipped_outfit"
        const val KEY_EQUIPPED_HEAD_ACCESSORY = "equipped_head_accessory"
        const val KEY_EQUIPPED_EFFECT = "equipped_effect"
    }
}
