package com.rune.companion.ui.character

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

@Composable
fun RuneHoverRingLayer(
    anchors: RuneAnchors,
    modifier: Modifier = Modifier,
) {
    val ringAnchor = anchors.ringCenter
    val ringViolet = rememberRuneAsset(
        path = RuneAssetPaths.RING_VIOLET,
        enabled = ringAnchor != null,
    )
    val ringCyan = rememberRuneAsset(
        path = RuneAssetPaths.RING_CYAN,
        enabled = ringAnchor != null,
    )

    Canvas(modifier = modifier) {
        val center = ringAnchor?.toStagePoint() ?: return@Canvas
        (ringViolet as? RuneAssetState.Ready)?.image
            ?.takeIf { RuneAssetValidation.isValidRing(it.width, it.height) }
            ?.let { image ->
                drawRuneImage(image, center, RuneStageSpec.RING_WIDTH, RuneStageSpec.RING_HEIGHT)
            }
        (ringCyan as? RuneAssetState.Ready)?.image
            ?.takeIf { RuneAssetValidation.isValidRing(it.width, it.height) }
            ?.let { image ->
                drawRuneImage(image, center, RuneStageSpec.RING_WIDTH, RuneStageSpec.RING_HEIGHT)
            }
    }
}

@Composable
fun RuneHoverCoreLayer(
    anchors: RuneAnchors,
    idleTimeMs: State<Long>,
    modifier: Modifier = Modifier,
) {
    val hoverAnchor = anchors.hoverCore
    val hoverStrip = rememberRuneAsset(
        path = RuneAssetPaths.HOVER_CORE_STRIP,
        enabled = hoverAnchor != null,
    )

    Canvas(modifier = modifier) {
        val center = hoverAnchor?.toStagePoint() ?: return@Canvas
        val strip = (hoverStrip as? RuneAssetState.Ready)?.image ?: return@Canvas
        if (!RuneAssetValidation.isValidHoverCoreStrip(strip.width, strip.height)) {
            return@Canvas
        }

        val frameWidth = strip.width / RuneStageSpec.HOVER_FRAME_COUNT
        val frame = RuneIdleMotion.frameIndex(idleTimeMs.value)
        drawRuneImage(
            image = strip,
            center = center,
            width = RuneStageSpec.HOVER_FRAME_WIDTH,
            height = RuneStageSpec.HOVER_FRAME_HEIGHT,
            srcOffset = IntOffset(frame * frameWidth, 0),
            srcSize = IntSize(frameWidth, strip.height),
        )
    }
}
