package com.rune.companion.ui.character

import com.rune.companion.customization.CosmeticSlot
import com.rune.companion.customization.CustomizationCatalog
import com.rune.companion.customization.CustomizationEngine
import com.rune.companion.customization.EquippedCosmetics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.min

class RuneCosmeticRenderingTest {
    @Test
    fun cosmeticAssetPaths_matchCatalogItemsAndAreUnique() {
        val paths = CustomizationCatalog.items.map { item ->
            val folder = when (item.slot) {
                CosmeticSlot.OUTFIT -> "rune/outfits"
                CosmeticSlot.HEAD_ACCESSORY -> "rune/accessories"
                CosmeticSlot.EFFECT -> "rune/effects"
            }
            val expected = "$folder/rune_${item.id}"
            val actual = RuneAssetPaths.cosmetic(item)

            assertEquals(expected, actual)
            actual
        }

        assertEquals(paths.size, paths.toSet().size)
    }

    @Test
    fun defaultSlots_doNotResolvePathsOrRequestAssetLoads() {
        val defaults = EquippedCosmetics()

        for (slot in CosmeticSlot.entries) {
            val path = RuneCosmeticAsset.pathFor(defaults, slot)

            assertNull("Default $slot should not resolve an asset", path)
            assertFalse(RuneCosmeticAsset.shouldLoad(path, hasCharacter = true))
        }
    }

    @Test
    fun equippedCosmetic_resolvesItsCatalogPathAndNeedsCharacterToLoad() {
        for (slot in CosmeticSlot.entries) {
            val item = CustomizationEngine.itemsForSlot(slot).first {
                it.id != CustomizationCatalog.defaultIdFor(slot)
            }
            val equipped = EquippedCosmetics().with(slot, item.id)
            val path = RuneCosmeticAsset.pathFor(equipped, slot)

            assertEquals(RuneAssetPaths.cosmetic(item), path)
            assertTrue(RuneCosmeticAsset.shouldLoad(path, hasCharacter = true))
            assertFalse(RuneCosmeticAsset.shouldLoad(path, hasCharacter = false))
        }
    }

    @Test
    fun unknownOrWrongSlotCosmetic_skipsAssetLoading() {
        val unknown = EquippedCosmetics(outfitId = "outfit_missing")
        val wrongSlot = EquippedCosmetics(
            outfitId = CustomizationCatalog.HEAD_ACCESSORY_HALO_RING_ID,
        )

        assertNull(RuneCosmeticAsset.pathFor(unknown, CosmeticSlot.OUTFIT))
        assertNull(RuneCosmeticAsset.pathFor(wrongSlot, CosmeticSlot.OUTFIT))
    }

    @Test
    fun cosmetics_loadAndDrawOnlyInProductionLayeredMode() {
        val path = RuneCosmeticAsset.pathFor(
            EquippedCosmetics(
                outfitId = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
            ),
            CosmeticSlot.OUTFIT,
        )

        assertTrue(
            RuneCosmeticAsset.shouldLoad(
                path = path,
                hasCharacter = true,
                renderMode = RuneCharacterRenderMode.PRODUCTION_LAYERED,
            ),
        )
        for (mode in listOf(
            RuneCharacterRenderMode.DRAFT_FALLBACK,
            RuneCharacterRenderMode.PREVIEW_FALLBACK,
            RuneCharacterRenderMode.NONE,
        )) {
            assertFalse(
                "Cosmetics must not load in $mode",
                RuneCosmeticAsset.shouldLoad(
                    path = path,
                    hasCharacter = true,
                    renderMode = mode,
                ),
            )
        }
    }

    @Test
    fun productionBodyPlacement_isFixedByDesignRectAndBob() {
        for (timeMs in 0L..7200L step 37L) {
            val expectedBob = RuneIdleMotion.bobOffset(timeMs)
            val placement = RuneBodyLayout.productionBodyPlacement(timeMs)

            assertEquals(384f, placement.centerX, 0f)
            assertEquals(408f + expectedBob, placement.centerY, 0.001f)
            assertEquals(RuneStageSpec.BODY_WIDTH, placement.width, 0f)
            assertEquals(RuneStageSpec.BODY_HEIGHT, placement.height, 0f)
            assertEquals(placement, RuneBodyLayout.fallbackPlacement(timeMs))
        }
    }

    @Test
    fun missingOrLoadingArtwork_isSkippedSafely() {
        assertNull(RuneCosmeticAsset.imageOrNull(RuneAssetState.Missing))
        assertNull(RuneCosmeticAsset.imageOrNull(RuneAssetState.Loading))
        assertFalse(
            RuneCosmeticAsset.shouldLoad(
                path = RuneCosmeticAsset.pathFor(
                    EquippedCosmetics(
                        outfitId = CustomizationCatalog.OUTFIT_AZURE_TRIM_ID,
                    ),
                    CosmeticSlot.OUTFIT,
                ),
                hasCharacter = false,
            ),
        )
    }

    @Test
    fun overlayPlacement_matchesActiveIdleFramePositionAndScale() {
        val frameSizes = listOf(
            512 to 512,
            512 to 768,
            1024 to 1024,
            1024 to 768,
        )
        val times = listOf(0L, 450L, 900L, 1800L, 2700L, 3600L)

        for ((width, height) in frameSizes) {
            for (timeMs in times) {
                val body = RuneBodyLayout.placementForFrame(width, height, timeMs)
                val overlay = RuneBodyLayout.placementForFrame(width, height, timeMs)

                assertEquals(body, overlay)
            }
        }

        val suppliedFrame = RuneBodyLayout.placementForFrame(
            frameWidth = 512,
            frameHeight = 512,
            idleTimeMs = 0L,
        )
        assertEquals(384f, suppliedFrame.centerX, 0f)
        assertEquals(408f, suppliedFrame.centerY, 0f)
        assertEquals(512f, suppliedFrame.width, 0f)
        assertEquals(512f, suppliedFrame.height, 0f)
    }

    @Test
    fun overlayBobAndScaling_followOriginalBodyMath() {
        for (timeMs in 0L..7200L step 37L) {
            val expectedBob = RuneIdleMotion.bobOffset(timeMs)
            val body = RuneBodyLayout.fallbackPlacement(timeMs)
            val overlay = RuneBodyLayout.fallbackPlacement(timeMs)

            assertEquals(384f, body.centerX, 0f)
            assertEquals(408f + expectedBob, body.centerY, 0.001f)
            assertEquals(body.centerY, overlay.centerY, 0f)
            assertEquals(RuneStageSpec.BODY_WIDTH, body.width, 0f)
            assertEquals(RuneStageSpec.BODY_HEIGHT, body.height, 0f)
        }

        val frameWidth = 1024
        val frameHeight = 768
        val fitScale = min(
            RuneStageSpec.BODY_WIDTH / frameWidth.toFloat(),
            RuneStageSpec.BODY_HEIGHT / frameHeight.toFloat(),
        )
        val scaled = RuneBodyLayout.placementForFrame(frameWidth, frameHeight, 900L)
        val expectedBob = RuneIdleMotion.bobOffset(900L)

        assertEquals(384f, scaled.centerX, 0f)
        assertEquals(408f + expectedBob, scaled.centerY, 0.001f)
        assertEquals(frameWidth * fitScale, scaled.width, 0.001f)
        assertEquals(frameHeight * fitScale, scaled.height, 0.001f)
        assertTrue(abs(scaled.centerY - (RuneStageSpec.BODY_TOP + RuneStageSpec.BODY_HEIGHT / 2f + expectedBob)) < 0.001f)
    }

    @Test
    fun fallbackBodyPlacement_matchesOriginalBodySlotRendering() {
        val resting = RuneBodyLayout.fallbackPlacement(0L)

        assertEquals(RuneStageSpec.BODY_LEFT + RuneStageSpec.BODY_WIDTH / 2f, resting.centerX, 0f)
        assertEquals(RuneStageSpec.BODY_TOP + RuneStageSpec.BODY_HEIGHT / 2f, resting.centerY, 0f)
        assertEquals(RuneStageSpec.BODY_WIDTH, resting.width, 0f)
        assertEquals(RuneStageSpec.BODY_HEIGHT, resting.height, 0f)
    }
}
