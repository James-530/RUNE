package com.rune.companion.quickball

import com.rune.companion.ui.character.RuneStageSpec
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickBallCharacterLoaderTest {
    @Test
    fun validProductionBody_selectsProductionLayeredWithoutLoadingDraftFallback() {
        var draftCalled = false
        val selection = selectQuickBallCharacter(
            loadProduction = { "production" },
            loadDraft = {
                draftCalled = true
                "draft"
            },
            loadStaticBody = { "static" },
            loadPreview = { "preview" },
        )

        assertEquals(QuickBallCharacterKind.PRODUCTION_LAYERED, selection?.kind)
        assertEquals("production", selection?.value)
        assertFalse(draftCalled)
    }

    @Test
    fun missingOrInvalidProductionBody_selectsDraftFallback() {
        var staticCalled = false
        val selection = selectQuickBallCharacter(
            loadProduction = { null },
            loadDraft = { "draft" },
            loadStaticBody = {
                staticCalled = true
                "static"
            },
            loadPreview = { "preview" },
        )

        assertEquals(QuickBallCharacterKind.DRAFT_FALLBACK, selection?.kind)
        assertEquals("draft", selection?.value)
        assertFalse(staticCalled)
    }

    @Test
    fun missingDraftFrames_selectsStaticBodyBeforePreview() {
        var previewCalled = false
        val selection = selectQuickBallCharacter(
            loadProduction = { null },
            loadDraft = { null },
            loadStaticBody = { "static" },
            loadPreview = {
                previewCalled = true
                "preview"
            },
        )

        assertEquals(QuickBallCharacterKind.STATIC_BODY_FALLBACK, selection?.kind)
        assertEquals("static", selection?.value)
        assertFalse(previewCalled)
    }

    @Test
    fun missingStaticBody_selectsPreviewFallback() {
        val selection = selectQuickBallCharacter(
            loadProduction = { null },
            loadDraft = { null },
            loadStaticBody = { null },
            loadPreview = { "preview" },
        )

        assertEquals(QuickBallCharacterKind.PREVIEW_FALLBACK, selection?.kind)
        assertEquals("preview", selection?.value)
    }

    @Test
    fun noArtwork_selectsNothing() {
        assertNull(
            selectQuickBallCharacter(
                loadProduction = { null },
                loadDraft = { null },
                loadStaticBody = { null },
                loadPreview = { null },
            ),
        )
    }

    @Test
    fun missingOptionalOverlays_keepProductionSetWithBody() {
        val set = loadProductionSet(
            loadBody = { "body" },
            loadNeutralEyes = { null },
            loadBlinkEyes = { null },
            loadGlyphGlow = { null },
            loadHoverStrip = { null },
            loadRingViolet = { null },
            loadRingCyan = { null },
        )

        assertEquals("body", set?.body)
        assertNull(set?.neutralEyes)
        assertNull(set?.blinkEyes)
        assertNull(set?.glyphGlow)
        assertNull(set?.hoverStrip)
        assertNull(set?.ringViolet)
        assertNull(set?.ringCyan)
    }

    @Test
    fun invalidProductionBody_skipsOptionalOverlayDecodes() {
        var overlayCalled = false
        val set = loadProductionSet(
            loadBody = { null },
            loadNeutralEyes = {
                overlayCalled = true
                "eyes"
            },
            loadBlinkEyes = {
                overlayCalled = true
                "blink"
            },
            loadGlyphGlow = {
                overlayCalled = true
                "glyph"
            },
            loadHoverStrip = {
                overlayCalled = true
                "hover"
            },
            loadRingViolet = {
                overlayCalled = true
                "violet"
            },
            loadRingCyan = {
                overlayCalled = true
                "cyan"
            },
        )

        assertNull(set)
        assertFalse(overlayCalled)
    }

    @Test
    fun perAssetSamplingTargetsMatchDesignRatiosAtBaseQuickBallSize() {
        val characterTarget = (
            QuickBallWheelGeometry.CHARACTER_HEIGHT_DP * 3f * 1.5f
            ).roundToInt()

        assertEquals(
            432,
            quickBallAssetTargetDimension(
                characterTarget,
                RuneStageSpec.BODY_WIDTH,
                RuneStageSpec.BODY_HEIGHT,
            ),
        )
        assertEquals(
            90,
            quickBallAssetTargetDimension(
                characterTarget,
                RuneStageSpec.EXPRESSION_WIDTH,
                RuneStageSpec.EXPRESSION_HEIGHT,
            ),
        )
        assertEquals(
            72,
            quickBallAssetTargetDimension(
                characterTarget,
                RuneStageSpec.GLYPH_GLOW_SIZE,
                RuneStageSpec.GLYPH_GLOW_SIZE,
            ),
        )
        assertEquals(
            324,
            quickBallAssetTargetDimension(
                characterTarget,
                RuneStageSpec.HOVER_FRAME_WIDTH * RuneStageSpec.HOVER_FRAME_COUNT,
                RuneStageSpec.HOVER_FRAME_HEIGHT,
            ),
        )
        assertEquals(
            216,
            quickBallAssetTargetDimension(
                characterTarget,
                RuneStageSpec.RING_WIDTH,
                RuneStageSpec.RING_HEIGHT,
            ),
        )
    }

    @Test
    fun sampleSize_halvesUntilWithinTargetAndHandlesInvalidDimensions() {
        assertEquals(4, quickBallSampleSize(1024, 1536, 432))
        assertEquals(4, quickBallSampleSize(320, 160, 90))
        assertEquals(4, quickBallSampleSize(256, 256, 72))
        assertEquals(4, quickBallSampleSize(1152, 256, 324))
        assertEquals(4, quickBallSampleSize(768, 256, 216))
        assertEquals(1, quickBallSampleSize(512, 512, 512))
        assertEquals(2, quickBallSampleSize(512, 512, 511))
        assertEquals(1, quickBallSampleSize(0, 512, 100))
        assertEquals(1, quickBallSampleSize(512, 512, 0))
    }

    @Test
    fun recycleBag_recyclesEachIdentityOnceAndSkipsAlreadyRecycled() {
        class FakeBitmap(
            var recycled: Boolean = false,
            var recycleCalls: Int = 0,
        )

        val bag = QuickBallRecycleBag<FakeBitmap>(
            isRecycled = { it.recycled },
            recycleValue = {
                it.recycleCalls += 1
                it.recycled = true
            },
        )
        val bitmap = FakeBitmap()
        val alreadyRecycled = FakeBitmap(recycled = true)

        bag.recycle(bitmap)
        bag.recycle(bitmap)
        bag.recycle(alreadyRecycled)
        bag.recycle(null)

        assertEquals(1, bitmap.recycleCalls)
        assertTrue(bitmap.recycled)
        assertEquals(0, alreadyRecycled.recycleCalls)
    }

    @Test
    fun deliveryGate_replacesPreviousValueAndRecyclesAfterRelease() {
        val recycled = ArrayList<String>()
        val delivered = ArrayList<String?>()
        val gate = QuickBallDeliveryGate<String> { recycled += it }

        gate.deliver("first") { delivered += it }
        gate.deliver("second") { delivered += it }
        assertEquals(listOf("first"), recycled)
        assertEquals(listOf("first", "second"), delivered)

        gate.release()
        gate.release()
        assertEquals(listOf("first", "second"), recycled)

        var calledAfterRelease = false
        gate.deliver("late") {
            calledAfterRelease = true
            delivered += it
        }
        assertEquals(listOf("first", "second", "late"), recycled)
        assertFalse(calledAfterRelease)
        assertEquals(listOf("first", "second"), delivered)
    }
}
