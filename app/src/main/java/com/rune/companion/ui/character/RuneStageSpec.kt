package com.rune.companion.ui.character

import com.rune.companion.customization.CosmeticItem
import com.rune.companion.customization.CosmeticSlot
import kotlin.math.min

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
    const val IDLE_ANIMATION_DIRECTORY = "rune/animations/rune_idle"
    const val RING_VIOLET = "rune/effects/rune_ring_violet"
    const val RING_CYAN = "rune/effects/rune_ring_cyan"
    const val GLYPH_GLOW = "rune/effects/rune_glyph_glow"

    val EXTENSIONS: List<String> = listOf("png", "webp")

    fun expression(expression: RuneExpression): String =
        "rune/expressions/rune_eyes_${expression.assetName}"

    fun idleFrame(index: Int): String =
        "$IDLE_ANIMATION_DIRECTORY/idle_${(index + 1).toString().padStart(2, '0')}"

    fun cosmetic(item: CosmeticItem): String = when (item.slot) {
        CosmeticSlot.OUTFIT -> "rune/outfits/rune_${item.id}"
        CosmeticSlot.HEAD_ACCESSORY -> "rune/accessories/rune_${item.id}"
        CosmeticSlot.EFFECT -> "rune/effects/rune_${item.id}"
    }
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

    const val BODY_MASTER_WIDTH_PX = 1024
    const val BODY_MASTER_HEIGHT_PX = 1536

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

    const val AMBIENT_GAZE_AMPLITUDE = 4f
    const val AMBIENT_GAZE_PERIOD_MS = 9000L

    const val HOVER_FRAME_DURATION_MS = 120L

    const val IDLE_FRAME_COUNT = 6

    // Restored to the original 180 ms/frame (5.6 FPS, 1.08 s per cycle); the
    // faster 120 ms pacing read as too fast in use.
    const val IDLE_FRAME_DURATION_MS = 180L

    const val GLYPH_PULSE_PERIOD_MS = 2400L
    const val GLYPH_MIN_ALPHA = 0.65f
    const val GLYPH_MAX_ALPHA = 1f
}

data class RuneStageFit(
    val scale: Float,
    val originX: Float,
    val originY: Float,
)

data class RuneStagePoint(
    val x: Float,
    val y: Float,
)

/** Shared stage-fit math used by both rendering and hit testing. */
object RuneStageGeometry {
    fun fit(canvasWidth: Float, canvasHeight: Float): RuneStageFit? {
        if (!canvasWidth.isFinite() || !canvasHeight.isFinite()) return null
        if (canvasWidth <= 0f || canvasHeight <= 0f) return null
        val scale = min(
            canvasWidth / RuneStageSpec.STAGE_WIDTH,
            canvasHeight / RuneStageSpec.STAGE_HEIGHT,
        )
        if (scale <= 0f) return null
        return RuneStageFit(
            scale = scale,
            originX = (canvasWidth - RuneStageSpec.STAGE_WIDTH * scale) / 2f,
            originY = (canvasHeight - RuneStageSpec.STAGE_HEIGHT * scale) / 2f,
        )
    }

    fun toStagePoint(
        canvasWidth: Float,
        canvasHeight: Float,
        x: Float,
        y: Float,
    ): RuneStagePoint? {
        if (!x.isFinite() || !y.isFinite()) return null
        val fit = fit(canvasWidth, canvasHeight) ?: return null
        return RuneStagePoint(
            x = (x - fit.originX) / fit.scale,
            y = (y - fit.originY) / fit.scale,
        )
    }

    fun containsBody(point: RuneStagePoint): Boolean {
        val minX = RuneStageSpec.BODY_LEFT
        val maxX = RuneStageSpec.BODY_LEFT + RuneStageSpec.BODY_WIDTH
        val minY = RuneStageSpec.BODY_TOP - RuneStageSpec.BOB_AMPLITUDE
        val maxY = RuneStageSpec.BODY_TOP + RuneStageSpec.BODY_HEIGHT +
            RuneStageSpec.BOB_AMPLITUDE
        return point.x in minX..maxX && point.y in minY..maxY
    }

    fun hitsBody(
        canvasWidth: Float,
        canvasHeight: Float,
        x: Float,
        y: Float,
    ): Boolean {
        val stagePoint = toStagePoint(canvasWidth, canvasHeight, x, y) ?: return false
        return containsBody(stagePoint)
    }
}

/** Normalized position (0..1) in the 768 x 900 stage design space. */
data class RuneAnchor(val x: Float, val y: Float)

/** Validation helpers only; they never provide or modify anchor values. */
object RuneAnchorValidation {
    fun isNormalized(value: Float): Boolean = value.isFinite() && value in 0f..1f

    fun isValid(anchor: RuneAnchor): Boolean =
        isNormalized(anchor.x) && isNormalized(anchor.y)
}

/**
 * Layer anchors measured from the approved `rune_body_idle_master.png`.
 */
data class RuneAnchors(
    val faceplate: RuneAnchor? = RuneAnchor(0.5007f, 0.1878f),
    val chestGlyph: RuneAnchor? = RuneAnchor(0.5046f, 0.3300f),
    val leftHand: RuneAnchor? = RuneAnchor(0.7051f, 0.5233f),
    val rightHand: RuneAnchor? = RuneAnchor(0.2949f, 0.5233f),
    val headTop: RuneAnchor? = RuneAnchor(0.5000f, 0.0389f),
    val hoverCore: RuneAnchor? = RuneAnchor(0.5046f, 0.7794f),
    val ringCenter: RuneAnchor? = RuneAnchor(0.5046f, 0.7794f),
) {
    companion object {
        val Unset = RuneAnchors()
    }
}
