package com.rune.companion.ui.character

enum class RuneExpression(val assetName: String) {
    Neutral("neutral"),
    Happy("happy"),
    Curious("curious"),
    Thinking("thinking"),
    Sleepy("sleepy"),
    Surprised("surprised"),
}

/**
 * Asset base paths under `app/src/main/assets/`, without a file extension.
 * The loader tries `.png` first, then `.webp`.
 */
object RuneAssetPaths {
    const val BODY_IDLE = "rune/character/rune_body_idle"
    const val EYES_BLINK = "rune/expressions/rune_eyes_blink"
    const val HOVER_CORE_STRIP = "rune/animations/rune_hover_core_strip"
    const val RING_VIOLET = "rune/effects/rune_ring_violet"
    const val RING_CYAN = "rune/effects/rune_ring_cyan"
    const val GLYPH_GLOW = "rune/effects/rune_glyph_glow"

    val EXTENSIONS: List<String> = listOf("png", "webp")

    fun expression(expression: RuneExpression): String =
        "rune/expressions/rune_eyes_${expression.assetName}"
}

/**
 * Design-space measurements from `docs/design/RUNE_Design_Notes.md`.
 * One design unit equals one half of a master pixel (2x export).
 */
object RuneStageSpec {
    const val STAGE_WIDTH = 768f
    const val STAGE_HEIGHT = 900f

    const val BODY_LEFT = 128f
    const val BODY_TOP = 24f
    const val BODY_WIDTH = 512f
    const val BODY_HEIGHT = 768f

    const val EXPRESSION_WIDTH = 160f
    const val EXPRESSION_HEIGHT = 80f

    const val HOVER_FRAME_WIDTH = 96f
    const val HOVER_FRAME_HEIGHT = 128f
    const val HOVER_FRAME_COUNT = 6

    const val RING_WIDTH = 384f
    const val RING_HEIGHT = 128f

    const val GLYPH_GLOW_SIZE = 128f

    const val BOB_AMPLITUDE = 10f
    const val BOB_PERIOD_MS = 3600L

    const val BLINK_INTERVAL_MS = 4200L
    const val BLINK_DURATION_MS = 140L

    const val HOVER_FRAME_DURATION_MS = 120L

    const val GLYPH_PULSE_PERIOD_MS = 2400L
    const val GLYPH_MIN_ALPHA = 0.65f
    const val GLYPH_MAX_ALPHA = 1f
}

/** Normalized position (0..1) in the 768 x 900 stage design space. */
data class RuneAnchor(val x: Float, val y: Float)

/**
 * Layer anchors for the approved artwork. All anchors stay unset until the
 * final transparent master is available, so no positions are guessed here.
 */
data class RuneAnchors(
    val faceplate: RuneAnchor? = null,
    val chestGlyph: RuneAnchor? = null,
    val leftHand: RuneAnchor? = null,
    val rightHand: RuneAnchor? = null,
    val headTop: RuneAnchor? = null,
    val hoverCore: RuneAnchor? = null,
    val ringCenter: RuneAnchor? = null,
) {
    companion object {
        val Unset = RuneAnchors()
    }
}
