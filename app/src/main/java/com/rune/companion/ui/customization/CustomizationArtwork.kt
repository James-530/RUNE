package com.rune.companion.ui.customization

import android.content.Context
import com.rune.companion.customization.CosmeticItem
import com.rune.companion.customization.CustomizationCatalog
import com.rune.companion.ui.character.RuneAssetPaths
import java.io.IOException

/**
 * Only catalog items with approved artwork, plus the always-available
 * default/no-item choices, may appear on the customization screen.
 */
object CustomizationArtwork {
    fun isDefaultItem(item: CosmeticItem): Boolean =
        item.id == CustomizationCatalog.defaultIdFor(item.slot)

    fun isVisible(item: CosmeticItem, assetExists: (String) -> Boolean): Boolean =
        isDefaultItem(item) || assetExists(RuneAssetPaths.cosmetic(item))

    fun visibleItemIds(
        catalog: List<CosmeticItem> = CustomizationCatalog.items,
        assetExists: (String) -> Boolean,
    ): Set<String> = catalog
        .filter { isVisible(it, assetExists) }
        .map { it.id }
        .toSet()

    fun availableItemIds(context: Context): Set<String> {
        val assets = context.applicationContext.assets
        return visibleItemIds { path ->
            RuneAssetPaths.EXTENSIONS.any { extension ->
                try {
                    assets.open("$path.$extension").use { true }
                } catch (_: IOException) {
                    false
                }
            }
        }
    }
}
