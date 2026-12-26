package com.rune.companion.ui.character

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RuneCharacterAssetsTest {
    @Test
    fun productionBodyValidation_requiresApprovedMasterDimensions() {
        assertTrue(RuneCharacterAssetResolver.isValidProductionBody(1024, 1536))

        assertFalse(RuneCharacterAssetResolver.isValidProductionBody(1024, 1024))
        assertFalse(RuneCharacterAssetResolver.isValidProductionBody(1536, 1024))
        assertFalse(RuneCharacterAssetResolver.isValidProductionBody(512, 768))
        assertFalse(RuneCharacterAssetResolver.isValidProductionBody(1024, 1535))
        assertFalse(RuneCharacterAssetResolver.isValidProductionBody(0, 0))
        assertFalse(RuneCharacterAssetResolver.isValidProductionBody(-1024, 1536))
    }

    @Test
    fun validProductionBody_winsOverDraftAndPreview() {
        val mode = RuneCharacterAssetResolver.resolve(
            RuneCharacterAssetInput(
                bodyStatus = RuneAssetStatus.READY,
                bodyWidth = 1024,
                bodyHeight = 1536,
                idleStatus = RuneAssetStatus.READY,
                previewStatus = RuneAssetStatus.READY,
            ),
        )

        assertEquals(RuneCharacterRenderMode.PRODUCTION_LAYERED, mode)
    }

    @Test
    fun productionLayerGating_allowsOnlyProductionLayeredMode() {
        assertTrue(
            RuneCharacterAssetResolver.isProductionLayered(
                RuneCharacterRenderMode.PRODUCTION_LAYERED,
            ),
        )
        for (mode in listOf(
            RuneCharacterRenderMode.DRAFT_FALLBACK,
            RuneCharacterRenderMode.PREVIEW_FALLBACK,
            RuneCharacterRenderMode.NONE,
        )) {
            assertFalse(
                "Production layers must be gated off in $mode",
                RuneCharacterAssetResolver.isProductionLayered(mode),
            )
        }
    }

    @Test
    fun validProductionBody_ignoresFallbackLoadingStates() {
        val mode = RuneCharacterAssetResolver.resolve(
            RuneCharacterAssetInput(
                bodyStatus = RuneAssetStatus.READY,
                bodyWidth = 1024,
                bodyHeight = 1536,
                idleStatus = RuneAssetStatus.LOADING,
                previewStatus = RuneAssetStatus.LOADING,
            ),
        )

        assertEquals(RuneCharacterRenderMode.PRODUCTION_LAYERED, mode)
    }

    @Test
    fun invalidProductionBodyWithIdleLoading_waitsForDraftDecision() {
        val mode = RuneCharacterAssetResolver.resolve(
            RuneCharacterAssetInput(
                bodyStatus = RuneAssetStatus.READY,
                bodyWidth = 1024,
                bodyHeight = 1024,
                idleStatus = RuneAssetStatus.LOADING,
                previewStatus = RuneAssetStatus.READY,
            ),
        )

        assertEquals(RuneCharacterRenderMode.NONE, mode)
    }

    @Test
    fun bodyLoading_withAllFallbacksUnavailable_resolvesNone() {
        val mode = RuneCharacterAssetResolver.resolve(
            RuneCharacterAssetInput(
                bodyStatus = RuneAssetStatus.LOADING,
                idleStatus = RuneAssetStatus.MISSING,
                previewStatus = RuneAssetStatus.MISSING,
            ),
        )

        assertEquals(RuneCharacterRenderMode.NONE, mode)
    }

    @Test
    fun missingBody_withDraftReadyAndPreviewLoading_usesDraftFallback() {
        val mode = RuneCharacterAssetResolver.resolve(
            RuneCharacterAssetInput(
                bodyStatus = RuneAssetStatus.MISSING,
                idleStatus = RuneAssetStatus.READY,
                previewStatus = RuneAssetStatus.LOADING,
            ),
        )

        assertEquals(RuneCharacterRenderMode.DRAFT_FALLBACK, mode)
    }

    @Test
    fun bodyStillLoading_doesNotFallBackEarly() {
        val mode = RuneCharacterAssetResolver.resolve(
            RuneCharacterAssetInput(
                bodyStatus = RuneAssetStatus.LOADING,
                idleStatus = RuneAssetStatus.READY,
                previewStatus = RuneAssetStatus.READY,
            ),
        )

        assertEquals(RuneCharacterRenderMode.NONE, mode)
    }

    @Test
    fun missingProductionBody_usesDraftFallback() {
        val mode = RuneCharacterAssetResolver.resolve(
            RuneCharacterAssetInput(
                bodyStatus = RuneAssetStatus.MISSING,
                idleStatus = RuneAssetStatus.READY,
                previewStatus = RuneAssetStatus.READY,
            ),
        )

        assertEquals(RuneCharacterRenderMode.DRAFT_FALLBACK, mode)
    }

    @Test
    fun invalidProductionBody_isRejectedAndDraftFallbackIsUsed() {
        for ((width, height) in listOf(1024 to 1024, 512 to 768, 1536 to 1024)) {
            val mode = RuneCharacterAssetResolver.resolve(
                RuneCharacterAssetInput(
                    bodyStatus = RuneAssetStatus.READY,
                    bodyWidth = width,
                    bodyHeight = height,
                    idleStatus = RuneAssetStatus.READY,
                    previewStatus = RuneAssetStatus.READY,
                ),
            )

            assertEquals(
                "Invalid body ${width}x$height must not enter production mode",
                RuneCharacterRenderMode.DRAFT_FALLBACK,
                mode,
            )
        }
    }

    @Test
    fun draftStillLoading_waitsBeforePreviewFallback() {
        val mode = RuneCharacterAssetResolver.resolve(
            RuneCharacterAssetInput(
                bodyStatus = RuneAssetStatus.MISSING,
                idleStatus = RuneAssetStatus.LOADING,
                previewStatus = RuneAssetStatus.READY,
            ),
        )

        assertEquals(RuneCharacterRenderMode.NONE, mode)
    }

    @Test
    fun previewFallback_isUsedOnlyWhenBodyAndDraftAreUnavailable() {
        val missingBodyAndDraft = RuneCharacterAssetResolver.resolve(
            RuneCharacterAssetInput(
                bodyStatus = RuneAssetStatus.MISSING,
                idleStatus = RuneAssetStatus.MISSING,
                previewStatus = RuneAssetStatus.READY,
            ),
        )
        val invalidBodyAndMissingDraft = RuneCharacterAssetResolver.resolve(
            RuneCharacterAssetInput(
                bodyStatus = RuneAssetStatus.READY,
                bodyWidth = 1024,
                bodyHeight = 1024,
                idleStatus = RuneAssetStatus.MISSING,
                previewStatus = RuneAssetStatus.READY,
            ),
        )

        assertEquals(RuneCharacterRenderMode.PREVIEW_FALLBACK, missingBodyAndDraft)
        assertEquals(RuneCharacterRenderMode.PREVIEW_FALLBACK, invalidBodyAndMissingDraft)
    }

    @Test
    fun noAvailableArtwork_resolvesToNone() {
        assertEquals(
            RuneCharacterRenderMode.NONE,
            RuneCharacterAssetResolver.resolve(
                RuneCharacterAssetInput(
                    bodyStatus = RuneAssetStatus.MISSING,
                    idleStatus = RuneAssetStatus.MISSING,
                    previewStatus = RuneAssetStatus.MISSING,
                ),
            ),
        )
        assertEquals(
            RuneCharacterRenderMode.NONE,
            RuneCharacterAssetResolver.resolve(
                RuneCharacterAssetInput(
                    bodyStatus = RuneAssetStatus.MISSING,
                    idleStatus = RuneAssetStatus.MISSING,
                    previewStatus = RuneAssetStatus.LOADING,
                ),
            ),
        )
    }
}
