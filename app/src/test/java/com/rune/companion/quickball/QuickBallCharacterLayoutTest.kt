package com.rune.companion.quickball

import com.rune.companion.ui.character.RuneAnchors
import com.rune.companion.ui.character.RuneCharacterLayerLayout
import com.rune.companion.ui.character.RuneIdleMotion
import com.rune.companion.ui.character.RuneProductionLayer
import com.rune.companion.ui.character.RuneStageSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickBallCharacterLayoutTest {
    private val anchors = RuneAnchors()
    private val characterHeight = QuickBallWheelGeometry.CHARACTER_HEIGHT_DP
    private val designScale = characterHeight / RuneStageSpec.BODY_HEIGHT

    @Test
    fun layerPositionsAndSizes_matchHomeAnchorsScaledToQuickBallCharacter() {
        val faceplate = requireNotNull(anchors.faceplate)
        val chestGlyph = requireNotNull(anchors.chestGlyph)
        val hoverCore = requireNotNull(anchors.hoverCore)
        val ringCenter = requireNotNull(anchors.ringCenter)
        val restCenterX = RuneStageSpec.BODY_LEFT + RuneStageSpec.BODY_WIDTH / 2f
        val restCenterY = RuneStageSpec.BODY_TOP + RuneStageSpec.BODY_HEIGHT / 2f

        assertEquals(
            (0.5007f * RuneStageSpec.STAGE_WIDTH - restCenterX) * designScale,
            RuneCharacterLayerLayout.anchorOffsetX(faceplate) * designScale,
            0.0001f,
        )
        assertEquals(
            (0.1878f * RuneStageSpec.STAGE_HEIGHT - restCenterY) * designScale,
            RuneCharacterLayerLayout.anchorOffsetY(faceplate) * designScale,
            0.0001f,
        )
        assertEquals(
            (0.5046f * RuneStageSpec.STAGE_WIDTH - restCenterX) * designScale,
            RuneCharacterLayerLayout.anchorOffsetX(chestGlyph) * designScale,
            0.0001f,
        )
        assertEquals(
            (0.3300f * RuneStageSpec.STAGE_HEIGHT - restCenterY) * designScale,
            RuneCharacterLayerLayout.anchorOffsetY(chestGlyph) * designScale,
            0.0001f,
        )
        assertEquals(
            (0.5046f * RuneStageSpec.STAGE_WIDTH - restCenterX) * designScale,
            RuneCharacterLayerLayout.anchorOffsetX(hoverCore) * designScale,
            0.0001f,
        )
        assertEquals(
            (0.7794f * RuneStageSpec.STAGE_HEIGHT - restCenterY) * designScale,
            RuneCharacterLayerLayout.anchorOffsetY(hoverCore) * designScale,
            0.0001f,
        )
        assertEquals(
            RuneCharacterLayerLayout.anchorOffsetX(hoverCore),
            RuneCharacterLayerLayout.anchorOffsetX(ringCenter),
            0f,
        )
        assertEquals(
            RuneCharacterLayerLayout.anchorOffsetY(hoverCore),
            RuneCharacterLayerLayout.anchorOffsetY(ringCenter),
            0f,
        )

        assertEquals(64f, RuneStageSpec.BODY_WIDTH * designScale, 0.001f)
        assertEquals(96f, RuneStageSpec.BODY_HEIGHT * designScale, 0.001f)
        assertEquals(20f, RuneStageSpec.EXPRESSION_WIDTH * designScale, 0.001f)
        assertEquals(10f, RuneStageSpec.EXPRESSION_HEIGHT * designScale, 0.001f)
        assertEquals(16f, RuneStageSpec.GLYPH_GLOW_SIZE * designScale, 0.001f)
        assertEquals(12f, RuneStageSpec.HOVER_FRAME_WIDTH * designScale, 0.001f)
        assertEquals(16f, RuneStageSpec.HOVER_FRAME_HEIGHT * designScale, 0.001f)
        assertEquals(48f, RuneStageSpec.RING_WIDTH * designScale, 0.001f)
        assertEquals(16f, RuneStageSpec.RING_HEIGHT * designScale, 0.001f)
    }

    @Test
    fun eyesAndGlyphFollowBodyBobWhileHoverAndRingsStayFixed() {
        val faceplate = requireNotNull(anchors.faceplate)
        val chestGlyph = requireNotNull(anchors.chestGlyph)
        val hoverCore = requireNotNull(anchors.hoverCore)
        val ringCenter = requireNotNull(anchors.ringCenter)
        val restFaceplateY = RuneCharacterLayerLayout.anchorOffsetY(faceplate)
        val restGlyphY = RuneCharacterLayerLayout.anchorOffsetY(chestGlyph)
        val fixedHoverY = RuneCharacterLayerLayout.anchorOffsetY(hoverCore)
        val fixedRingY = RuneCharacterLayerLayout.anchorOffsetY(ringCenter)

        val samples = listOf(
            Triple(900L, -RuneStageSpec.BOB_AMPLITUDE, "minimum"),
            Triple(1800L, 0f, "midpoint"),
            Triple(2700L, RuneStageSpec.BOB_AMPLITUDE, "maximum"),
        )
        for ((timeMs, expectedBob, label) in samples) {
            val bob = RuneCharacterLayerLayout.bobOffset(timeMs)
            assertEquals("$label bob", expectedBob, bob, 0.001f)
            assertEquals(restFaceplateY + bob, RuneCharacterLayerLayout.anchorOffsetY(faceplate, bob), 0.001f)
            assertEquals(restGlyphY + bob, RuneCharacterLayerLayout.anchorOffsetY(chestGlyph, bob), 0.001f)
            assertEquals(fixedHoverY, RuneCharacterLayerLayout.anchorOffsetY(hoverCore), 0f)
            assertEquals(fixedRingY, RuneCharacterLayerLayout.anchorOffsetY(ringCenter), 0f)
            assertEquals(RuneIdleMotion.bobOffset(timeMs), bob, 0f)
        }
    }

    @Test
    fun productionDrawOrder_isRingsThenBodyEyesGlyphAndHoverCore() {
        assertEquals(
            listOf(
                RuneProductionLayer.RING_VIOLET,
                RuneProductionLayer.RING_CYAN,
                RuneProductionLayer.BODY,
                RuneProductionLayer.EXPRESSION,
                RuneProductionLayer.GLYPH_GLOW,
                RuneProductionLayer.HOVER_CORE,
            ),
            RuneCharacterLayerLayout.productionDrawOrder,
        )
    }

    @Test
    fun productionTiming_matchesHomeSharedValues() {
        assertEquals(3600L, RuneStageSpec.BOB_PERIOD_MS)
        assertEquals(10f, RuneStageSpec.BOB_AMPLITUDE, 0f)
        assertEquals(4200L, RuneStageSpec.BLINK_INTERVAL_MS)
        assertEquals(140L, RuneStageSpec.BLINK_DURATION_MS)
        assertEquals(2400L, RuneStageSpec.GLYPH_PULSE_PERIOD_MS)
        assertEquals(0.65f, RuneStageSpec.GLYPH_MIN_ALPHA, 0f)
        assertEquals(1f, RuneStageSpec.GLYPH_MAX_ALPHA, 0f)
        assertEquals(6, RuneStageSpec.HOVER_FRAME_COUNT)
        assertEquals(120L, RuneStageSpec.HOVER_FRAME_DURATION_MS)

        assertEquals(0f, RuneIdleMotion.blinkAmount(0L), 0f)
        assertEquals(1f, RuneIdleMotion.blinkAmount(4130L), 0.001f)
        assertEquals(0f, RuneIdleMotion.blinkAmount(4060L), 0.001f)
        assertEquals(0f, RuneIdleMotion.blinkAmount(4200L), 0.001f)

        assertEquals(1f, RuneIdleMotion.pulseAlpha(600L), 0.001f)
        assertEquals(0.65f, RuneIdleMotion.pulseAlpha(1800L), 0.001f)
        for (timeMs in 0L..4800L step 73L) {
            val alpha = RuneIdleMotion.pulseAlpha(timeMs)
            assertTrue(alpha >= 0.65f && alpha <= 1f)
        }

        assertEquals(0, RuneIdleMotion.frameIndex(0L))
        assertEquals(1, RuneIdleMotion.frameIndex(120L))
        assertEquals(5, RuneIdleMotion.frameIndex(600L))
        assertEquals(0, RuneIdleMotion.frameIndex(720L))

        assertEquals(180L, RuneStageSpec.IDLE_FRAME_DURATION_MS)
        assertEquals(1, RuneIdleMotion.idleFrameIndex(180L))
        assertEquals(0, RuneIdleMotion.idleFrameIndex(1080L))
    }
}
