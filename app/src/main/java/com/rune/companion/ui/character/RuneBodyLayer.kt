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
    renderMode: RuneCharacterRenderMode,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val timeMs = idleTimeMs.value
        when (renderMode) {
            RuneCharacterRenderMode.PRODUCTION_LAYERED,
            RuneCharacterRenderMode.PREVIEW_FALLBACK -> {
                val image = body ?: return@Canvas
                val placement = RuneBodyLayout.productionBodyPlacement(timeMs)
                drawRuneImage(
                    image = image,
                    center = Offset(placement.centerX, placement.centerY),
                    width = placement.width,
                    height = placement.height,
                )
            }
            RuneCharacterRenderMode.DRAFT_FALLBACK -> {
                val frame = idleFrames.getOrNull(
                    RuneIdleMotion.idleFrameIndex(timeMs, idleFrames.size),
                ) ?: return@Canvas
                if (!RuneAssetValidation.isValidIdleFrame(frame.width, frame.height)) {
                    return@Canvas
                }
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
            }
            RuneCharacterRenderMode.NONE -> Unit
        }
    }
}
