package com.rune.companion.quickball

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickBallGeometryTest {
    private val orbSize = 56f
    private val menuSize = QuickBallSize(width = 160f, height = 96f)
    private val gap = 8f

    @Test
    fun safeArea_subtractsInsetsAndMargin() {
        val area = QuickBallGeometry.safeArea(
            displayWidth = 1080f,
            displayHeight = 2400f,
            insets = QuickBallInsets(left = 0f, top = 80f, right = 0f, bottom = 120f),
            margin = 20f,
        )

        assertEquals(20f, area.left, 0f)
        assertEquals(100f, area.top, 0f)
        assertEquals(1060f, area.right, 0f)
        assertEquals(2260f, area.bottom, 0f)
        assertEquals(1040f, area.width, 0f)
        assertEquals(2160f, area.height, 0f)
    }

    @Test
    fun clampOrb_keepsOrbInsideSafeArea() {
        val area = QuickBallRect(left = 20f, top = 100f, right = 1060f, bottom = 2260f)

        val tooFarLeft = QuickBallGeometry.clampOrb(QuickBallPoint(-200f, -500f), orbSize, area)
        assertEquals(20f, tooFarLeft.x, 0f)
        assertEquals(100f, tooFarLeft.y, 0f)

        val tooFarRight = QuickBallGeometry.clampOrb(QuickBallPoint(5000f, 9000f), orbSize, area)
        assertEquals(1004f, tooFarRight.x, 0f)
        assertEquals(2204f, tooFarRight.y, 0f)
    }

    @Test
    fun fraction_roundTripsWithinSafeArea() {
        val area = QuickBallRect(left = 20f, top = 100f, right = 1060f, bottom = 2260f)
        val original = QuickBallPoint(x = 512f, y = 888f)

        val fraction = QuickBallGeometry.toFraction(original, orbSize, area)
        val restored = QuickBallGeometry.fromFraction(fraction, orbSize, area)

        assertEquals(original.x, restored.x, 0.01f)
        assertEquals(original.y, restored.y, 0.01f)
    }

    @Test
    fun fractionEdgeValues_mapToTravelLimits() {
        val area = QuickBallRect(left = 20f, top = 100f, right = 1060f, bottom = 2260f)

        val topLeft = QuickBallGeometry.fromFraction(QuickBallFraction(0f, 0f), orbSize, area)
        assertEquals(20f, topLeft.x, 0f)
        assertEquals(100f, topLeft.y, 0f)

        val bottomRight = QuickBallGeometry.fromFraction(QuickBallFraction(1f, 1f), orbSize, area)
        assertEquals(1004f, bottomRight.x, 0f)
        assertEquals(2204f, bottomRight.y, 0f)
    }

    @Test
    fun rotation_remapsSavedPositionProportionally() {
        val portrait = QuickBallRect(left = 20f, top = 100f, right = 1060f, bottom = 2260f)
        val landscape = QuickBallRect(left = 100f, top = 20f, right = 2260f, bottom = 1060f)

        val portraitPosition = QuickBallGeometry.fromFraction(QuickBallFraction(0.25f, 0.5f), orbSize, portrait)
        val saved = QuickBallGeometry.toFraction(portraitPosition, orbSize, portrait)
        val landscapePosition = QuickBallGeometry.fromFraction(saved, orbSize, landscape)

        assertEquals(266f, portraitPosition.x, 0.01f)
        assertEquals(1152f, portraitPosition.y, 0.01f)
        assertEquals(626f, landscapePosition.x, 0.01f)
        assertEquals(512f, landscapePosition.y, 0.01f)
        assertTrue(landscapePosition.x + orbSize <= landscape.right)
        assertTrue(landscapePosition.y + orbSize <= landscape.bottom)
    }

    @Test
    fun placeMenu_prefersRightSideWhenThereIsRoom() {
        val area = QuickBallRect(left = 0f, top = 0f, right = 1000f, bottom = 2000f)
        val orb = QuickBallPoint(x = 100f, y = 300f)

        val menu = QuickBallGeometry.placeMenu(orb, orbSize, menuSize, gap, area)

        assertEquals(164f, menu.x, 0f)
        assertEquals(300f, menu.y, 0f)
    }

    @Test
    fun placeMenu_flipsLeftNearRightEdge() {
        val area = QuickBallRect(left = 0f, top = 0f, right = 1000f, bottom = 2000f)
        val orb = QuickBallPoint(x = 944f, y = 1900f)

        val menu = QuickBallGeometry.placeMenu(orb, orbSize, menuSize, gap, area)

        assertEquals(776f, menu.x, 0f)
        assertEquals(1900f, menu.y, 0f)
        assertTrue(menu.x + menuSize.width <= orb.x)
    }

    @Test
    fun placeMenu_placesBelowOrAboveWhenSidesDoNotFit() {
        val narrow = QuickBallRect(left = 0f, top = 0f, right = 240f, bottom = 600f)
        val topOrb = QuickBallPoint(x = 92f, y = 20f)
        val below = QuickBallGeometry.placeMenu(topOrb, orbSize, menuSize, gap, narrow)
        assertEquals(40f, below.x, 0f)
        assertEquals(84f, below.y, 0f)

        val bottomOrb = QuickBallPoint(x = 92f, y = 500f)
        val above = QuickBallGeometry.placeMenu(bottomOrb, orbSize, menuSize, gap, narrow)
        assertEquals(40f, above.x, 0f)
        assertEquals(396f, above.y, 0f)
    }

    @Test
    fun windowLayout_collapsedWrapsOrbTightly() {
        val orb = QuickBallPoint(x = 300f, y = 400f)
        val layout = QuickBallGeometry.windowLayout(orb, orbSize)

        assertEquals(300f, layout.windowX, 0f)
        assertEquals(400f, layout.windowY, 0f)
        assertEquals(orbSize, layout.windowWidth, 0f)
        assertEquals(orbSize, layout.windowHeight, 0f)
        assertEquals(0f, layout.orbX, 0f)
        assertEquals(0f, layout.orbY, 0f)
    }

    @Test
    fun windowLayout_expandedWrapsUnionOfOrbAndMenu() {
        val orb = QuickBallPoint(x = 944f, y = 1900f)
        val menu = QuickBallPoint(x = 776f, y = 1900f)
        val layout = QuickBallGeometry.windowLayout(orb, orbSize, menu, menuSize)

        assertEquals(776f, layout.windowX, 0f)
        assertEquals(1900f, layout.windowY, 0f)
        assertEquals(224f, layout.windowWidth, 0f)
        assertEquals(96f, layout.windowHeight, 0f)
        assertEquals(168f, layout.orbX, 0f)
        assertEquals(0f, layout.orbY, 0f)
        assertEquals(0f, layout.menuX, 0f)
        assertEquals(0f, layout.menuY, 0f)
    }
}
