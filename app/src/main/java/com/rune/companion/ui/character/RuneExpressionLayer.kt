package com.rune.companion.ui.character

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap

internal fun expressionAlphaForBlink(
    blinkAmount: Float,
    hasBlinkImage: Boolean,
): Float = if (hasBlinkImage) {
    1f - blinkAmount.coerceIn(0f, 1f)
} else {
    1f
}

private fun validExpressionImage(state: RuneAssetState): ImageBitmap? {
    val image = (state as? RuneAssetState.Ready)?.image ?: return null
    return image.takeIf {
        RuneAssetValidation.isValidExpression(it.width, it.height)
    }
}

@Composable
fun RuneExpressionLayer(
    expression: RuneExpression,
    anchor: RuneAnchor?,
    idleTimeMs: State<Long>,
    modifier: Modifier = Modifier,
    ambientMotionScale: Float = 0f,
) {
    val isNeutral = expression == RuneExpression.Neutral
    val expressionAsset = rememberRuneAsset(
        path = RuneAssetPaths.expression(expression),
        enabled = anchor != null,
    )
    val neutralAsset = rememberRuneAsset(
        path = RuneAssetPaths.expression(RuneExpression.Neutral),
        enabled = anchor != null && !isNeutral,
    )
    val blinkAsset = rememberRuneAsset(
        path = RuneAssetPaths.EYES_BLINK,
        enabled = anchor != null,
    )

    Canvas(modifier = modifier) {
        val timeMs = idleTimeMs.value
        val center = anchor?.toStagePoint(
            verticalOffset = RuneIdleMotion.bobOffset(timeMs),
            horizontalOffset = RuneIdleMotion.gazeOffsetX(
                timeMs = timeMs,
                motionScale = ambientMotionScale,
            ),
        ) ?: return@Canvas
        val blink = RuneIdleMotion.blinkAmount(timeMs)
        val selectedImage = validExpressionImage(expressionAsset)
        val fallbackImage = if (isNeutral) {
            selectedImage
        } else {
            validExpressionImage(neutralAsset)
        }
        val expressionImage = selectedImage ?: fallbackImage
        val blinkImage = validExpressionImage(blinkAsset)

        if (expressionImage != null) {
            drawRuneImage(
                image = expressionImage,
                center = center,
                width = RuneStageSpec.EXPRESSION_WIDTH,
                height = RuneStageSpec.EXPRESSION_HEIGHT,
                alpha = expressionAlphaForBlink(
                    blinkAmount = blink,
                    hasBlinkImage = blinkImage != null,
                ),
            )
        }
        if (blinkImage != null) {
            drawRuneImage(
                image = blinkImage,
                center = center,
                width = RuneStageSpec.EXPRESSION_WIDTH,
                height = RuneStageSpec.EXPRESSION_HEIGHT,
                alpha = blink.coerceIn(0f, 1f),
            )
        }
    }
}
