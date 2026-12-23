package com.rune.companion.ui.character

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap

/**
 * Layers RUNE back to front using design-space coordinates:
 * rings, body, eyes, chest glyph glow, hover core.
 *
 * [body] must already be loaded, so the idle clock can only run while the
 * character is actually present, [isVisible] is true, and the lifecycle is RESUMED.
 */
@Composable
fun RuneCharacterStage(
    body: ImageBitmap,
    modifier: Modifier = Modifier,
    expression: RuneExpression = RuneExpression.Neutral,
    anchors: RuneAnchors = RuneAnchors.Unset,
    isVisible: Boolean = true,
) {
    val isResumed = rememberRuneLifecycleResumed()
    val idleTimeMs = rememberRuneIdleTimeMs(active = isVisible && isResumed.value)

    Box(modifier = modifier) {
        RuneHoverRingLayer(anchors = anchors, modifier = Modifier.matchParentSize())
        RuneBodyLayer(body = body, idleTimeMs = idleTimeMs, modifier = Modifier.matchParentSize())
        RuneExpressionLayer(
            expression = expression,
            anchor = anchors.faceplate,
            idleTimeMs = idleTimeMs,
            modifier = Modifier.matchParentSize(),
        )
        RuneEnergyEffectLayer(
            anchor = anchors.chestGlyph,
            idleTimeMs = idleTimeMs,
            modifier = Modifier.matchParentSize(),
        )
        RuneHoverCoreLayer(
            anchors = anchors,
            idleTimeMs = idleTimeMs,
            modifier = Modifier.matchParentSize(),
        )
    }
}
