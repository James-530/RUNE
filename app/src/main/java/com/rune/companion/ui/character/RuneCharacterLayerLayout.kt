package com.rune.companion.ui.character

enum class RuneProductionLayer {
    RING_VIOLET,
    RING_CYAN,
    BODY,
    EXPRESSION,
    GLYPH_GLOW,
    HOVER_CORE,
}

/**
 * Compose-free production layer geometry. Offsets are in design units
 * relative to the body's rest center, matching the 768 x 900 Home stage.
 */
object RuneCharacterLayerLayout {
    private val restBody = RuneBodyLayout.productionBodyPlacement(0L)
    private val restCenterX = restBody.centerX
    private val restCenterY = restBody.centerY

    val productionDrawOrder: List<RuneProductionLayer> = listOf(
        RuneProductionLayer.RING_VIOLET,
        RuneProductionLayer.RING_CYAN,
        RuneProductionLayer.BODY,
        RuneProductionLayer.EXPRESSION,
        RuneProductionLayer.GLYPH_GLOW,
        RuneProductionLayer.HOVER_CORE,
    )

    fun bobOffset(timeMs: Long): Float = RuneIdleMotion.bobOffset(timeMs)

    fun anchorOffsetX(anchor: RuneAnchor): Float =
        anchor.x * RuneStageSpec.STAGE_WIDTH - restCenterX

    fun anchorOffsetY(anchor: RuneAnchor, verticalOffset: Float = 0f): Float =
        anchor.y * RuneStageSpec.STAGE_HEIGHT + verticalOffset - restCenterY
}
