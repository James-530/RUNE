package com.rune.companion.ui.character

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier

/**
 * Simple asset-driven energy layer: the chest glyph glow pulses when its anchor
 * and image are available. Motes/particles stay deferred until their artwork exists.
 */
@Composable
fun RuneEnergyEffectLayer(
    anchor: RuneAnchor?,
    idleTimeMs: State<Long>,
    modifier: Modifier = Modifier,
) {
    val glyphGlow = rememberRuneAsset(
        path = RuneAssetPaths.GLYPH_GLOW,
        enabled = anchor != null,
    )

    Canvas(modifier = modifier) {
        val timeMs = idleTimeMs.value
        val center = anchor?.toStagePoint(
            verticalOffset = RuneIdleMotion.bobOffset(timeMs),
        ) ?: return@Canvas
        val image = (glyphGlow as? RuneAssetState.Ready)?.image
            ?.takeIf { RuneAssetValidation.isValidGlyphGlow(it.width, it.height) }
            ?: return@Canvas
        val alpha = RuneIdleMotion.pulseAlpha(timeMs)
        drawRuneImage(
            image = image,
            center = center,
            width = RuneStageSpec.GLYPH_GLOW_SIZE,
            height = RuneStageSpec.GLYPH_GLOW_SIZE,
            alpha = alpha,
        )
    }
}
