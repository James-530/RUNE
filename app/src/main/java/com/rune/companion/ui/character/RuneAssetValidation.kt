package com.rune.companion.ui.character

/** Pure dimension checks for approved runtime artwork. Invalid assets are skipped. */
object RuneAssetValidation {
    const val IDLE_FRAME_WIDTH_PX = 512
    const val IDLE_FRAME_HEIGHT_PX = 512

    const val EXPRESSION_WIDTH_PX = 320
    const val EXPRESSION_HEIGHT_PX = 160

    const val GLYPH_GLOW_SIZE_PX = 256

    const val RING_WIDTH_PX = 768
    const val RING_HEIGHT_PX = 256

    const val HOVER_STRIP_WIDTH_PX = 1152
    const val HOVER_STRIP_HEIGHT_PX = 256
    const val HOVER_FRAME_WIDTH_PX = 192

    fun isValidIdleFrame(width: Int, height: Int): Boolean =
        width == IDLE_FRAME_WIDTH_PX && height == IDLE_FRAME_HEIGHT_PX

    fun isValidExpression(width: Int, height: Int): Boolean =
        width == EXPRESSION_WIDTH_PX && height == EXPRESSION_HEIGHT_PX

    fun isValidGlyphGlow(width: Int, height: Int): Boolean =
        width == GLYPH_GLOW_SIZE_PX && height == GLYPH_GLOW_SIZE_PX

    fun isValidRing(width: Int, height: Int): Boolean =
        width == RING_WIDTH_PX && height == RING_HEIGHT_PX

    fun hoverCoreFrameWidth(width: Int): Int? {
        if (width <= 0 || width % RuneStageSpec.HOVER_FRAME_COUNT != 0) return null
        val frameWidth = width / RuneStageSpec.HOVER_FRAME_COUNT
        return frameWidth.takeIf { it == HOVER_FRAME_WIDTH_PX }
    }

    fun isValidHoverCoreStrip(width: Int, height: Int): Boolean =
        width == HOVER_STRIP_WIDTH_PX &&
            height == HOVER_STRIP_HEIGHT_PX &&
            hoverCoreFrameWidth(width) != null
}
