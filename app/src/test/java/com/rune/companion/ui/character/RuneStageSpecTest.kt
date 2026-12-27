package com.rune.companion.ui.character

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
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
    fun productionBodyMasterDimensions_matchApprovedSpec() {
        assertEquals(1024, RuneStageSpec.BODY_MASTER_WIDTH_PX)
        assertEquals(1536, RuneStageSpec.BODY_MASTER_HEIGHT_PX)
    }

    @Test
    fun anchors_matchApprovedProductionMasterMeasurements() {
        val anchors = RuneAnchors()
        assertApprovedAnchor(anchors.faceplate, 0.5007f, 0.1878f)
        assertApprovedAnchor(anchors.chestGlyph, 0.5046f, 0.3300f)
        assertApprovedAnchor(anchors.leftHand, 0.7051f, 0.5233f)
        assertApprovedAnchor(anchors.rightHand, 0.2949f, 0.5233f)
        assertApprovedAnchor(anchors.headTop, 0.5000f, 0.0389f)
        assertApprovedAnchor(anchors.hoverCore, 0.5046f, 0.7794f)
        assertApprovedAnchor(anchors.ringCenter, 0.5046f, 0.7794f)
    }

    @Test
    fun anchors_unsetCompanionRemainsAvailable() {
        assertEquals(RuneAnchors(), RuneAnchors.Unset)
    }

    private fun assertApprovedAnchor(anchor: RuneAnchor?, expectedX: Float, expectedY: Float) {
        assertNotNull(anchor)
        val actual = requireNotNull(anchor)
        assertEquals(expectedX, actual.x, 0.0001f)
        assertEquals(expectedY, actual.y, 0.0001f)
        assertTrue(RuneAnchorValidation.isValid(actual))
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

    @Test
    fun idleAnimationSpec_andFramePaths_matchSuppliedFrames() {
        assertEquals(6, RuneStageSpec.IDLE_FRAME_COUNT)
        assertEquals(180L, RuneStageSpec.IDLE_FRAME_DURATION_MS)
        assertEquals(
            listOf(
                "rune/animations/rune_idle/idle_01",
                "rune/animations/rune_idle/idle_02",
                "rune/animations/rune_idle/idle_03",
                "rune/animations/rune_idle/idle_04",
                "rune/animations/rune_idle/idle_05",
                "rune/animations/rune_idle/idle_06",
            ),
            (0 until RuneStageSpec.IDLE_FRAME_COUNT).map(RuneAssetPaths::idleFrame),
        )
    }

    @Test
    fun idleAnimationTiming_matchesHomeAndQuickBallSharedSpec() {
        val frameDuration = RuneStageSpec.IDLE_FRAME_DURATION_MS
        val cycleDuration = frameDuration * RuneStageSpec.IDLE_FRAME_COUNT
        assertEquals(1080L, cycleDuration)
        assertEquals(3600L, RuneStageSpec.BOB_PERIOD_MS)
        assertEquals(10f, RuneStageSpec.BOB_AMPLITUDE, 0f)
    }
}
