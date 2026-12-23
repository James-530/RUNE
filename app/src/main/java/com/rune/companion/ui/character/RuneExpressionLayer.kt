package com.rune.companion.ui.character

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier

@Composable
fun RuneExpressionLayer(
    expression: RuneExpression,
    anchor: RuneAnchor?,
    idleTimeMs: State<Long>,
    modifier: Modifier = Modifier,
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
        val center = anchor?.toStagePoint() ?: return@Canvas
        val blink = RuneIdleMotion.blinkAmount(idleTimeMs.value)
        val selectedImage = (expressionAsset as? RuneAssetState.Ready)?.image
        val fallbackImage = if (isNeutral) {
            selectedImage
        } else {
            (neutralAsset as? RuneAssetState.Ready)?.image
        }
        val expressionImage = selectedImage ?: fallbackImage
        val blinkImage = (blinkAsset as? RuneAssetState.Ready)?.image

        if (expressionImage != null) {
            drawRuneImage(
                image = expressionImage,
                center = center,
                width = RuneStageSpec.EXPRESSION_WIDTH,
                height = RuneStageSpec.EXPRESSION_HEIGHT,
                alpha = 1f - blink,
            )
        }
        if (blinkImage != null) {
            drawRuneImage(
                image = blinkImage,
                center = center,
                width = RuneStageSpec.EXPRESSION_WIDTH,
                height = RuneStageSpec.EXPRESSION_HEIGHT,
                alpha = blink,
            )
        }
    }
}
