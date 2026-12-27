package com.rune.companion.ui.character

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RuneBodyLayoutTest {
    @Test
    fun invalidFrameDimensions_useProductionFallbackPlacement() {
        val invalidSizes = listOf(
            0 to 0,
            0 to 512,
            512 to 0,
            -1 to 512,
            512 to -1,
        )
        val times = listOf(0L, 450L, 900L, 1800L, 3600L)

        for ((width, height) in invalidSizes) {
            for (timeMs in times) {
                assertEquals(
                    "Invalid frame ${width}x$height must use fallback placement",
                    RuneBodyLayout.fallbackPlacement(timeMs),
                    RuneBodyLayout.placementForFrame(width, height, timeMs),
                )
            }
        }
    }

    @Test
    fun nonUniformFrameDimensions_aspectFitInsideBodyRect() {
        val wide = RuneBodyLayout.placementForFrame(
            frameWidth = 1024,
            frameHeight = 512,
            idleTimeMs = 900L,
        )
        val tall = RuneBodyLayout.placementForFrame(
            frameWidth = 512,
            frameHeight = 1024,
            idleTimeMs = 900L,
        )
        val expectedBob = RuneIdleMotion.bobOffset(900L)

        assertEquals(384f, wide.centerX, 0f)
        assertEquals(408f + expectedBob, wide.centerY, 0.001f)
        assertEquals(512f, wide.width, 0.001f)
        assertEquals(256f, wide.height, 0.001f)

        assertEquals(384f, tall.centerX, 0f)
        assertEquals(408f + expectedBob, tall.centerY, 0.001f)
        assertEquals(384f, tall.width, 0.001f)
        assertEquals(768f, tall.height, 0.001f)

        assertTrue(wide.width <= RuneStageSpec.BODY_WIDTH)
        assertTrue(wide.height <= RuneStageSpec.BODY_HEIGHT)
        assertTrue(tall.width <= RuneStageSpec.BODY_WIDTH)
        assertTrue(tall.height <= RuneStageSpec.BODY_HEIGHT)
    }

    @Test
    fun productionBodyPlacement_isIndependentOfDraftFrameCanvas() {
        val production = RuneBodyLayout.productionBodyPlacement(900L)
        val draftSquare = RuneBodyLayout.placementForFrame(512, 512, 900L)
        val expectedBob = RuneIdleMotion.bobOffset(900L)

        assertEquals(384f, production.centerX, 0f)
        assertEquals(408f + expectedBob, production.centerY, 0.001f)
        assertEquals(RuneStageSpec.BODY_WIDTH, production.width, 0f)
        assertEquals(RuneStageSpec.BODY_HEIGHT, production.height, 0f)
        assertEquals(production, RuneBodyLayout.productionBodyPlacement(900L))

        assertEquals(512f, draftSquare.width, 0f)
        assertEquals(512f, draftSquare.height, 0f)
    }

    @Test
    fun eyeAndGlyphOverlays_trackBodyBobAtMinimumMidpointAndMaximum() {
        val anchors = RuneAnchors()
        val faceplate = requireNotNull(anchors.faceplate)
        val chestGlyph = requireNotNull(anchors.chestGlyph)
        val samples = listOf(
            Triple(900L, -RuneStageSpec.BOB_AMPLITUDE, "minimum"),
            Triple(1800L, 0f, "midpoint"),
            Triple(2700L, RuneStageSpec.BOB_AMPLITUDE, "maximum"),
        )

        for ((timeMs, expectedBob, label) in samples) {
            val bob = RuneIdleMotion.bobOffset(timeMs)
            assertEquals("$label bob", expectedBob, bob, 0.001f)

            val body = RuneBodyLayout.productionBodyPlacement(timeMs)
            val eyeCenter = faceplate.toStagePoint(verticalOffset = bob)
            val glyphCenter = chestGlyph.toStagePoint(verticalOffset = bob)

            assertEquals(faceplate.x * RuneStageSpec.STAGE_WIDTH, eyeCenter.x, 0.001f)
            assertEquals(chestGlyph.x * RuneStageSpec.STAGE_WIDTH, glyphCenter.x, 0.001f)
            assertEquals(
                faceplate.y * RuneStageSpec.STAGE_HEIGHT -
                    (RuneStageSpec.BODY_TOP + RuneStageSpec.BODY_HEIGHT / 2f),
                eyeCenter.y - body.centerY,
                0.001f,
            )
            assertEquals(
                chestGlyph.y * RuneStageSpec.STAGE_HEIGHT -
                    (RuneStageSpec.BODY_TOP + RuneStageSpec.BODY_HEIGHT / 2f),
                glyphCenter.y - body.centerY,
                0.001f,
            )
        }
    }
}
