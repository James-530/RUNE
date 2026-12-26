package com.rune.companion.ui.character

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RuneAssetValidationTest {
    @Test
    fun idleFrameValidation_requires512By512() {
        assertTrue(RuneAssetValidation.isValidIdleFrame(512, 512))

        assertFalse(RuneAssetValidation.isValidIdleFrame(511, 512))
        assertFalse(RuneAssetValidation.isValidIdleFrame(512, 511))
        assertFalse(RuneAssetValidation.isValidIdleFrame(1024, 1024))
        assertFalse(RuneAssetValidation.isValidIdleFrame(0, 0))
        assertFalse(RuneAssetValidation.isValidIdleFrame(-512, 512))
    }

    @Test
    fun expressionValidation_requires320By160() {
        assertTrue(RuneAssetValidation.isValidExpression(320, 160))

        assertFalse(RuneAssetValidation.isValidExpression(320, 161))
        assertFalse(RuneAssetValidation.isValidExpression(319, 160))
        assertFalse(RuneAssetValidation.isValidExpression(160, 80))
        assertFalse(RuneAssetValidation.isValidExpression(0, 0))
        assertFalse(RuneAssetValidation.isValidExpression(-320, 160))
    }

    @Test
    fun glyphGlowValidation_requires256Square() {
        assertTrue(RuneAssetValidation.isValidGlyphGlow(256, 256))

        assertFalse(RuneAssetValidation.isValidGlyphGlow(255, 256))
        assertFalse(RuneAssetValidation.isValidGlyphGlow(256, 255))
        assertFalse(RuneAssetValidation.isValidGlyphGlow(256, 512))
        assertFalse(RuneAssetValidation.isValidGlyphGlow(0, 0))
    }

    @Test
    fun ringValidation_requires768By256() {
        assertTrue(RuneAssetValidation.isValidRing(768, 256))

        assertFalse(RuneAssetValidation.isValidRing(767, 256))
        assertFalse(RuneAssetValidation.isValidRing(768, 255))
        assertFalse(RuneAssetValidation.isValidRing(384, 128))
        assertFalse(RuneAssetValidation.isValidRing(-768, 256))
    }

    @Test
    fun hoverCoreStripValidation_requiresSixEqual192By256Frames() {
        assertTrue(RuneAssetValidation.isValidHoverCoreStrip(1152, 256))
        assertEquals(192, RuneAssetValidation.hoverCoreFrameWidth(1152))

        assertFalse(RuneAssetValidation.isValidHoverCoreStrip(1152, 255))
        assertFalse(RuneAssetValidation.isValidHoverCoreStrip(1151, 256))
        assertFalse(RuneAssetValidation.isValidHoverCoreStrip(1150, 256))
        assertFalse(RuneAssetValidation.isValidHoverCoreStrip(1158, 256))
        assertFalse(RuneAssetValidation.isValidHoverCoreStrip(6, 256))
        assertFalse(RuneAssetValidation.isValidHoverCoreStrip(0, 0))
        assertFalse(RuneAssetValidation.isValidHoverCoreStrip(-1152, 256))
        assertNull(RuneAssetValidation.hoverCoreFrameWidth(1150))
        assertNull(RuneAssetValidation.hoverCoreFrameWidth(0))
    }

    @Test
    fun anchorValidation_acceptsOnlyFiniteNormalizedValues() {
        assertTrue(RuneAnchorValidation.isNormalized(0f))
        assertTrue(RuneAnchorValidation.isNormalized(0.5f))
        assertTrue(RuneAnchorValidation.isNormalized(1f))

        assertFalse(RuneAnchorValidation.isNormalized(-0.0001f))
        assertFalse(RuneAnchorValidation.isNormalized(1.0001f))
        assertFalse(RuneAnchorValidation.isNormalized(Float.NaN))
        assertFalse(RuneAnchorValidation.isNormalized(Float.POSITIVE_INFINITY))
        assertFalse(RuneAnchorValidation.isNormalized(Float.NEGATIVE_INFINITY))

        assertTrue(RuneAnchorValidation.isValid(RuneAnchor(0.25f, 0.75f)))
        assertFalse(RuneAnchorValidation.isValid(RuneAnchor(-0.1f, 0.5f)))
        assertFalse(RuneAnchorValidation.isValid(RuneAnchor(0.5f, 1.1f)))
        assertFalse(RuneAnchorValidation.isValid(RuneAnchor(Float.NaN, 0.5f)))
    }
}
