package com.rune.companion.ui.character

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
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
    val fit = RuneStageGeometry.fit(size.width, size.height) ?: return
    val scale = fit.scale
    val dstWidth = (width * scale).roundToInt().coerceAtLeast(1)
    val dstHeight = (height * scale).roundToInt().coerceAtLeast(1)
    val left = (fit.originX + center.x * scale - dstWidth / 2f).roundToInt()
    val top = (fit.originY + center.y * scale - dstHeight / 2f).roundToInt()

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

internal fun RuneAnchor.toStagePoint(
    verticalOffset: Float = 0f,
    horizontalOffset: Float = 0f,
): Offset =
    Offset(
        x = x * RuneStageSpec.STAGE_WIDTH + horizontalOffset,
        y = y * RuneStageSpec.STAGE_HEIGHT + verticalOffset,
    )
