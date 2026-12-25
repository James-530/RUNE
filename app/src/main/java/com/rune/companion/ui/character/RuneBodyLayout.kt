package com.rune.companion.ui.character

import kotlin.math.min

data class RuneBodyPlacement(
    val centerX: Float,
    val centerY: Float,
    val width: Float,
    val height: Float,
)

/**
 * Shared placement math for the active body frame and cosmetic overlays.
 * Overlays are registered to the same canvas as the active frame, so they use
 * the exact same center, bob offset, and display size.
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

    fun fallbackPlacement(idleTimeMs: Long): RuneBodyPlacement {
        val bob = RuneIdleMotion.bobOffset(idleTimeMs)
        return RuneBodyPlacement(
            centerX = RuneStageSpec.BODY_LEFT + RuneStageSpec.BODY_WIDTH / 2f,
            centerY = RuneStageSpec.BODY_TOP + RuneStageSpec.BODY_HEIGHT / 2f + bob,
            width = RuneStageSpec.BODY_WIDTH,
            height = RuneStageSpec.BODY_HEIGHT,
        )
    }
}
