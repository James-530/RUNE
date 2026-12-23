package com.rune.companion.ui.character

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Draws an image centered on a point in design space. The whole 768 x 900 stage
 * is scaled uniformly and centered inside the available draw area, so the
 * character keeps its proportions on any screen size.
 */
internal fun DrawScope.drawRuneImage(
    image: ImageBitmap,
    center: Offset,
    width: Float,
    height: Float,
    alpha: Float = 1f,
    srcOffset: IntOffset = IntOffset.Zero,
    srcSize: IntSize = IntSize(image.width, image.height),
) {
    if (alpha <= 0f) return
    val scale = min(
        size.width / RuneStageSpec.STAGE_WIDTH,
        size.height / RuneStageSpec.STAGE_HEIGHT,
    )
    if (scale <= 0f) return

    val originX = (size.width - RuneStageSpec.STAGE_WIDTH * scale) / 2f
    val originY = (size.height - RuneStageSpec.STAGE_HEIGHT * scale) / 2f
    val dstWidth = (width * scale).roundToInt().coerceAtLeast(1)
    val dstHeight = (height * scale).roundToInt().coerceAtLeast(1)
    val left = (originX + center.x * scale - dstWidth / 2f).roundToInt()
    val top = (originY + center.y * scale - dstHeight / 2f).roundToInt()

    drawImage(
        image = image,
        srcOffset = srcOffset,
        srcSize = srcSize,
        dstOffset = IntOffset(left, top),
        dstSize = IntSize(dstWidth, dstHeight),
        alpha = alpha.coerceIn(0f, 1f),
        filterQuality = FilterQuality.High,
    )
}

internal fun RuneAnchor.toStagePoint(): Offset =
    Offset(x * RuneStageSpec.STAGE_WIDTH, y * RuneStageSpec.STAGE_HEIGHT)
