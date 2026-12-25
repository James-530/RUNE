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
 * Overlay artwork is drawn into the active body frame rect. Per-slot anchors
 * remain unset until approved artwork establishes exact placement.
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

    fun shouldLoad(path: String?, hasCharacter: Boolean): Boolean =
        path != null && hasCharacter

    fun imageOrNull(state: RuneAssetState): ImageBitmap? =
        (state as? RuneAssetState.Ready)?.image
}

@Composable
fun RuneCosmeticLayer(
    slot: CosmeticSlot,
    equippedCosmetics: EquippedCosmetics,
    body: ImageBitmap?,
    idleFrames: List<ImageBitmap>,
    idleTimeMs: State<Long>,
    modifier: Modifier = Modifier,
) {
    val path = RuneCosmeticAsset.pathFor(equippedCosmetics, slot)
    val hasCharacter = idleFrames.isNotEmpty() || body != null
    val enabled = RuneCosmeticAsset.shouldLoad(path, hasCharacter)
    val asset = rememberRuneAsset(
        path = path.orEmpty(),
        enabled = enabled,
    )

    Canvas(modifier = modifier) {
        if (!enabled) return@Canvas
        val image = RuneCosmeticAsset.imageOrNull(asset) ?: return@Canvas
        val timeMs = idleTimeMs.value
        val frame = idleFrames.getOrNull(
            RuneIdleMotion.idleFrameIndex(timeMs, idleFrames.size),
        )
        val placement = when {
            frame != null -> RuneBodyLayout.placementForFrame(
                frameWidth = frame.width,
                frameHeight = frame.height,
                idleTimeMs = timeMs,
            )
            body != null -> RuneBodyLayout.fallbackPlacement(timeMs)
            else -> null
        } ?: return@Canvas
        drawRuneImage(
            image = image,
            center = Offset(placement.centerX, placement.centerY),
            width = placement.width,
            height = placement.height,
        )
    }
}
