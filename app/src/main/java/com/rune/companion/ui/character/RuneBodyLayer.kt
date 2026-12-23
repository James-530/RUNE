package com.rune.companion.ui.character

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap

@Composable
fun RuneBodyLayer(
    body: ImageBitmap,
    idleTimeMs: State<Long>,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val bob = RuneIdleMotion.bobOffset(idleTimeMs.value)
        val center = Offset(
            x = RuneStageSpec.BODY_LEFT + RuneStageSpec.BODY_WIDTH / 2f,
            y = RuneStageSpec.BODY_TOP + RuneStageSpec.BODY_HEIGHT / 2f + bob,
        )
        drawRuneImage(
            image = body,
            center = center,
            width = RuneStageSpec.BODY_WIDTH,
            height = RuneStageSpec.BODY_HEIGHT,
        )
    }
}
