package com.rune.companion.ui.character

import kotlin.math.min

data class RuneBodyPlacement(
    val centerX: Float,
    val centerY: Float,
    val width: Float,
    val height: Float,
)

/**
 * Shared placement math for the body and production overlays. Draft frames
 * aspect-fit their own canvas; the production body and cosmetics use the fixed
 * design rect with the shared bob offset.
 */
object RuneBodyLayout {
    fun placementForFrame(
        frameWidth: Int,
        frameHeight: Int,
        idleTimeMs: Long,
    ): RuneBodyPlacement {
        if (frameWidth <= 0 || frameHeight <= 0) {
            return fallbackPlacement(idleTimeMs)
        }
        val bob = RuneIdleMotion.bobOffset(idleTimeMs)
        val centerX = RuneStageSpec.BODY_LEFT + RuneStageSpec.BODY_WIDTH / 2f
        val centerY = RuneStageSpec.BODY_TOP + RuneStageSpec.BODY_HEIGHT / 2f + bob
        val fitScale = min(
            RuneStageSpec.BODY_WIDTH / frameWidth.toFloat(),
            RuneStageSpec.BODY_HEIGHT / frameHeight.toFloat(),
        )
        return RuneBodyPlacement(
            centerX = centerX,
            centerY = centerY,
            width = frameWidth * fitScale,
            height = frameHeight * fitScale,
        )
    }

    /** Production body placement is fixed by the design rect, not by draft frame dimensions. */
    fun productionBodyPlacement(idleTimeMs: Long): RuneBodyPlacement {
        val bob = RuneIdleMotion.bobOffset(idleTimeMs)
        return RuneBodyPlacement(
            centerX = RuneStageSpec.BODY_LEFT + RuneStageSpec.BODY_WIDTH / 2f,
            centerY = RuneStageSpec.BODY_TOP + RuneStageSpec.BODY_HEIGHT / 2f + bob,
            width = RuneStageSpec.BODY_WIDTH,
            height = RuneStageSpec.BODY_HEIGHT,
        )
    }

    fun fallbackPlacement(idleTimeMs: Long): RuneBodyPlacement =
        productionBodyPlacement(idleTimeMs)
}
