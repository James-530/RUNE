package com.rune.companion.ui.character

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap

@Composable
fun RuneBodyLayer(
    body: ImageBitmap?,
    idleFrames: List<ImageBitmap>,
    idleTimeMs: State<Long>,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val timeMs = idleTimeMs.value
        val frame = idleFrames.getOrNull(
            RuneIdleMotion.idleFrameIndex(timeMs, idleFrames.size),
        )
        if (frame != null) {
            val placement = RuneBodyLayout.placementForFrame(
                frameWidth = frame.width,
                frameHeight = frame.height,
                idleTimeMs = timeMs,
            )
            drawRuneImage(
                image = frame,
                center = Offset(placement.centerX, placement.centerY),
                width = placement.width,
                height = placement.height,
            )
        } else if (body != null) {
            val placement = RuneBodyLayout.fallbackPlacement(timeMs)
            drawRuneImage(
                image = body,
                center = Offset(placement.centerX, placement.centerY),
                width = placement.width,
                height = placement.height,
            )
        }
    }
}
