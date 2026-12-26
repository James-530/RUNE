package com.rune.companion.ui.character

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import com.rune.companion.customization.CosmeticSlot
import com.rune.companion.customization.CustomizationCatalog
import com.rune.companion.customization.CustomizationEngine
import com.rune.companion.customization.EquippedCosmetics

/**
 * Cosmetics draw only in production-layered mode, registered to the fixed
 * production body canvas. Per-slot artwork remains absent until approved art exists.
 */
object RuneCosmeticAsset {
    fun pathFor(
        equippedCosmetics: EquippedCosmetics,
        slot: CosmeticSlot,
    ): String? {
        val itemId = equippedCosmetics.idFor(slot)
        if (itemId == CustomizationCatalog.defaultIdFor(slot)) return null
        val item = CustomizationEngine.findItem(itemId) ?: return null
        if (item.slot != slot) return null
        return RuneAssetPaths.cosmetic(item)
    }

    fun shouldLoad(
        path: String?,
        hasCharacter: Boolean,
        renderMode: RuneCharacterRenderMode = RuneCharacterRenderMode.PRODUCTION_LAYERED,
    ): Boolean =
        path != null &&
            hasCharacter &&
            RuneCharacterAssetResolver.isProductionLayered(renderMode)

    fun imageOrNull(state: RuneAssetState): ImageBitmap? =
        (state as? RuneAssetState.Ready)?.image
}

@Composable
fun RuneCosmeticLayer(
    slot: CosmeticSlot,
    equippedCosmetics: EquippedCosmetics,
    renderMode: RuneCharacterRenderMode,
    hasCharacter: Boolean,
    idleTimeMs: State<Long>,
    modifier: Modifier = Modifier,
) {
    val path = RuneCosmeticAsset.pathFor(equippedCosmetics, slot)
    val enabled = RuneCosmeticAsset.shouldLoad(path, hasCharacter, renderMode)
    val asset = rememberRuneAsset(
        path = path.orEmpty(),
        enabled = enabled,
    )

    Canvas(modifier = modifier) {
        if (!enabled) return@Canvas
        val image = RuneCosmeticAsset.imageOrNull(asset) ?: return@Canvas
        val placement = RuneBodyLayout.productionBodyPlacement(idleTimeMs.value)
        drawRuneImage(
            image = image,
            center = Offset(placement.centerX, placement.centerY),
            width = placement.width,
            height = placement.height,
        )
    }
}
