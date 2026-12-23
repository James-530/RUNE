package com.rune.companion.ui.character

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RuneStageSpecTest {
    @Test
    fun stageAndBodyDimensions_matchApprovedDesignSpace() {
        assertEquals(768f, RuneStageSpec.STAGE_WIDTH, 0f)
        assertEquals(900f, RuneStageSpec.STAGE_HEIGHT, 0f)
        assertEquals(512f, RuneStageSpec.BODY_WIDTH, 0f)
        assertEquals(768f, RuneStageSpec.BODY_HEIGHT, 0f)
        assertEquals(
            (RuneStageSpec.STAGE_WIDTH - RuneStageSpec.BODY_WIDTH) / 2f,
            RuneStageSpec.BODY_LEFT,
            0f,
        )
    }

    @Test
    fun anchors_areUnsetByDefault() {
        val anchors = RuneAnchors()
        assertNull(anchors.faceplate)
        assertNull(anchors.chestGlyph)
        assertNull(anchors.leftHand)
        assertNull(anchors.rightHand)
        assertNull(anchors.headTop)
        assertNull(anchors.hoverCore)
        assertNull(anchors.ringCenter)
    }

    @Test
    fun expressionAssetPaths_matchApprovedNames() {
        assertEquals("rune/expressions/rune_eyes_neutral", RuneAssetPaths.expression(RuneExpression.Neutral))
        assertEquals("rune/expressions/rune_eyes_happy", RuneAssetPaths.expression(RuneExpression.Happy))
        assertEquals("rune/expressions/rune_eyes_curious", RuneAssetPaths.expression(RuneExpression.Curious))
        assertEquals("rune/expressions/rune_eyes_thinking", RuneAssetPaths.expression(RuneExpression.Thinking))
        assertEquals("rune/expressions/rune_eyes_sleepy", RuneAssetPaths.expression(RuneExpression.Sleepy))
        assertEquals("rune/expressions/rune_eyes_surprised", RuneAssetPaths.expression(RuneExpression.Surprised))
        assertEquals(listOf("png", "webp"), RuneAssetPaths.EXTENSIONS)
    }
}
