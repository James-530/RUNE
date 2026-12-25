package com.rune.companion.quickball

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickBallDockingGeometryTest {
    private val orbSize = 56f
    private val area = QuickBallRect(left = 20f, top = 100f, right = 1060f, bottom = 2260f)
    private val expanded = QuickBallSize(width = 552f, height = 552f)

    @Test
    fun sideForFraction_treatsLowXAsLeftAndOneAsRight() {
        assertEquals(
            QuickBallDockSide.LEFT,
            QuickBallDockingGeometry.sideForFraction(QuickBallFraction(0f, 0.5f)),
        )
        assertEquals(
            QuickBallDockSide.LEFT,
            QuickBallDockingGeometry.sideForFraction(QuickBallFraction(0.49f, 0.5f)),
        )
        assertEquals(
            QuickBallDockSide.RIGHT,
            QuickBallDockingGeometry.sideForFraction(QuickBallFraction(0.5f, 0.5f)),
        )
        assertEquals(
            QuickBallDockSide.RIGHT,
            QuickBallDockingGeometry.sideForFraction(QuickBallFraction(1f, 0.5f)),
        )
    }

    @Test
    fun restoreDocked_legacyFractionSnapsToNearestSideAndKeepsY() {
        val legacyLeft = QuickBallDockingGeometry.restoreDocked(
            QuickBallFraction(0.2f, 0.5f),
            orbSize,
            area,
        )
        assertEquals(QuickBallDockSide.LEFT, legacyLeft.side)
        assertEquals(0f, legacyLeft.fraction.x, 0f)
        assertEquals(0.5f, legacyLeft.fraction.y, 0.001f)
        assertEquals(20f, legacyLeft.position.x, 0f)
        assertEquals(1152f, legacyLeft.position.y, 0.01f)

        val legacyRight = QuickBallDockingGeometry.restoreDocked(
            QuickBallFraction(0.8f, 0.25f),
            orbSize,
            area,
        )
        assertEquals(QuickBallDockSide.RIGHT, legacyRight.side)
        assertEquals(1f, legacyRight.fraction.x, 0f)
        assertEquals(0.25f, legacyRight.fraction.y, 0.001f)
        assertEquals(1004f, legacyRight.position.x, 0f)
        assertEquals(626f, legacyRight.position.y, 0.01f)
    }

    @Test
    fun restoreDocked_doesNotCreateFreeXPosition() {
        for (x in listOf(0f, 0.1f, 0.5f, 0.9f, 1f)) {
            val restored = QuickBallDockingGeometry.restoreDocked(
                QuickBallFraction(x, 0.5f),
                orbSize,
                area,
            )
            assertTrue(restored.fraction.x == 0f || restored.fraction.x == 1f)
            assertTrue(restored.position.x == area.left || restored.position.x == area.right - orbSize)
        }
    }

    @Test
    fun nearestDockTarget_choosesClosestEdgeAndClampsVerticalRange() {
        val left = QuickBallDockingGeometry.nearestDockTarget(
            QuickBallPoint(200f, 900f),
            orbSize,
            area,
        )
        assertEquals(QuickBallDockSide.LEFT, left.side)
        assertEquals(20f, left.position.x, 0f)
        assertEquals(0f, left.fraction.x, 0f)

        val right = QuickBallDockingGeometry.nearestDockTarget(
            QuickBallPoint(900f, 900f),
            orbSize,
            area,
        )
        assertEquals(QuickBallDockSide.RIGHT, right.side)
        assertEquals(1004f, right.position.x, 0f)
        assertEquals(1f, right.fraction.x, 0f)

        val aboveTop = QuickBallDockingGeometry.nearestDockTarget(
            QuickBallPoint(900f, -300f),
            orbSize,
            area,
        )
        assertEquals(100f, aboveTop.position.y, 0f)
        assertEquals(0f, aboveTop.fraction.y, 0f)

        val belowBottom = QuickBallDockingGeometry.nearestDockTarget(
            QuickBallPoint(900f, 9000f),
            orbSize,
            area,
        )
        assertEquals(2204f, belowBottom.position.y, 0f)
        assertEquals(1f, belowBottom.fraction.y, 0f)
    }

    @Test
    fun nearestDockTarget_midpointHadNoLeftBias() {
        val rangeX = (area.right - area.left) - orbSize
        val midpointX = area.left + rangeX / 2f
        val target = QuickBallDockingGeometry.nearestDockTarget(
            QuickBallPoint(midpointX, 900f),
            orbSize,
            area,
        )
        assertEquals(QuickBallDockSide.RIGHT, target.side)
    }

    @Test
    fun dockedFraction_clampsYAndUsesZeroOrOneForX() {
        val top = QuickBallDockingGeometry.dockedFraction(QuickBallDockSide.LEFT, -50f, orbSize, area)
        assertEquals(0f, top.x, 0f)
        assertEquals(0f, top.y, 0f)

        val bottom = QuickBallDockingGeometry.dockedFraction(QuickBallDockSide.RIGHT, 9999f, orbSize, area)
        assertEquals(1f, bottom.x, 0f)
        assertEquals(1f, bottom.y, 0f)

        val middle = QuickBallDockingGeometry.dockedFraction(QuickBallDockSide.LEFT, 1152f, orbSize, area)
        assertEquals(0f, middle.x, 0f)
        assertEquals(0.5f, middle.y, 0.001f)
    }

    @Test
    fun fitExpandedWindow_hugsPreferredSideAndClampsVertically() {
        val left = QuickBallDockingGeometry.fitExpandedWindow(
            maxSize = expanded,
            safeArea = area,
            preferredSide = QuickBallDockSide.LEFT,
            anchorCenterY = 1000f,
        )
        assertEquals(1f, left.scale, 0f)
        assertEquals(area.left, left.windowX, 0f)
        assertEquals(1000f - expanded.height / 2f, left.windowY, 0f)

        val right = QuickBallDockingGeometry.fitExpandedWindow(
            maxSize = expanded,
            safeArea = area,
            preferredSide = QuickBallDockSide.RIGHT,
            anchorCenterY = 1000f,
        )
        assertEquals(area.right - expanded.width, right.windowX, 0f)

        val nearTop = QuickBallDockingGeometry.fitExpandedWindow(
            maxSize = expanded,
            safeArea = area,
            preferredSide = QuickBallDockSide.LEFT,
            anchorCenterY = 120f,
        )
        assertEquals(area.top, nearTop.windowY, 0f)

        val nearBottom = QuickBallDockingGeometry.fitExpandedWindow(
            maxSize = expanded,
            safeArea = area,
            preferredSide = QuickBallDockSide.LEFT,
            anchorCenterY = 2250f,
        )
        assertEquals(area.bottom - expanded.height, nearBottom.windowY, 0f)
    }

    @Test
    fun fitExpandedWindow_scalesDownForSmallSafeArea() {
        val small = QuickBallRect(left = 0f, top = 0f, right = 300f, bottom = 240f)
        val placement = QuickBallDockingGeometry.fitExpandedWindow(
            maxSize = QuickBallSize(276f, 276f),
            safeArea = small,
            preferredSide = QuickBallDockSide.RIGHT,
            anchorCenterY = 120f,
        )
        assertTrue(placement.scale < 1f)
        assertTrue(placement.width <= small.width + 0.001f)
        assertTrue(placement.height <= small.height + 0.001f)
        assertEquals(small.right - placement.width, placement.windowX, 0.001f)
        assertEquals(0f, placement.windowY, 0.001f)
    }

    @Test
    fun fitExpandedWindow_semicircleWindowHugsDockedEdgeAndKeepsAspectRatio() {
        val semicircle = QuickBallSize(
            width = QuickBallWheelGeometry.BASE_WIDTH_DP,
            height = QuickBallWheelGeometry.BASE_HEIGHT_DP,
        )
        val right = QuickBallDockingGeometry.fitExpandedWindow(
            maxSize = semicircle,
            safeArea = area,
            preferredSide = QuickBallDockSide.RIGHT,
            anchorCenterY = 1200f,
        )
        assertEquals(semicircle.width, right.width, 0.001f)
        assertEquals(semicircle.height, right.height, 0.001f)
        assertEquals(area.right - semicircle.width, right.windowX, 0.001f)
        assertEquals(1200f - semicircle.height / 2f, right.windowY, 0.001f)

        val left = QuickBallDockingGeometry.fitExpandedWindow(
            maxSize = semicircle,
            safeArea = area,
            preferredSide = QuickBallDockSide.LEFT,
            anchorCenterY = 1200f,
        )
        assertEquals(area.left, left.windowX, 0.001f)
        assertEquals(right.windowY, left.windowY, 0.001f)

        val shortArea = QuickBallRect(left = 0f, top = 0f, right = 500f, bottom = 138f)
        val scaled = QuickBallDockingGeometry.fitExpandedWindow(
            maxSize = semicircle,
            safeArea = shortArea,
            preferredSide = QuickBallDockSide.LEFT,
            anchorCenterY = 69f,
        )
        assertEquals(0.5f, scaled.scale, 0.001f)
        assertEquals(semicircle.width * 0.5f, scaled.width, 0.001f)
        assertEquals(semicircle.height * 0.5f, scaled.height, 0.001f)
        assertEquals(shortArea.left, scaled.windowX, 0.001f)
    }

    @Test
    fun clampExpandedWindow_keepsWholeWindowInsideSafeArea() {
        val size = QuickBallSize(552f, 552f)
        val clampedLeftTop = QuickBallDockingGeometry.clampExpandedWindow(
            QuickBallPoint(-500f, -500f),
            size,
            area,
        )
        assertEquals(area.left, clampedLeftTop.x, 0f)
        assertEquals(area.top, clampedLeftTop.y, 0f)

        val clampedRightBottom = QuickBallDockingGeometry.clampExpandedWindow(
            QuickBallPoint(9000f, 9000f),
            size,
            area,
        )
        assertEquals(area.right - size.width, clampedRightBottom.x, 0f)
        assertEquals(area.bottom - size.height, clampedRightBottom.y, 0f)
    }

    @Test
    fun edgeSwipeDirection_mapsTowardAndAwayFromEdgeForEachSide() {
        assertEquals(
            QuickBallSwipeDirection.RIGHT,
            QuickBallDockingGeometry.edgeSwipeDirection(QuickBallDockSide.RIGHT, towardEdge = true),
        )
        assertEquals(
            QuickBallSwipeDirection.LEFT,
            QuickBallDockingGeometry.edgeSwipeDirection(QuickBallDockSide.RIGHT, towardEdge = false),
        )
        assertEquals(
            QuickBallSwipeDirection.LEFT,
            QuickBallDockingGeometry.edgeSwipeDirection(QuickBallDockSide.LEFT, towardEdge = true),
        )
        assertEquals(
            QuickBallSwipeDirection.RIGHT,
            QuickBallDockingGeometry.edgeSwipeDirection(QuickBallDockSide.LEFT, towardEdge = false),
        )
    }

    @Test
    fun orbTapRules_detectsDoubleTapWithinTimeoutAndSlop() {
        assertTrue(
            QuickBallOrbTapRules.isDoubleTap(
                firstUpTimeMs = 1000L,
                secondDownTimeMs = 1200L,
                firstX = 540f,
                firstY = 1200f,
                secondX = 552f,
                secondY = 1212f,
                timeoutMs = 300L,
                slop = 20f,
            ),
        )
        assertTrue(
            QuickBallOrbTapRules.isDoubleTap(
                firstUpTimeMs = 1000L,
                secondDownTimeMs = 1300L,
                firstX = 540f,
                firstY = 1200f,
                secondX = 540f,
                secondY = 1200f,
                timeoutMs = 300L,
                slop = 20f,
            ),
        )
        assertFalse(
            QuickBallOrbTapRules.isDoubleTap(
                firstUpTimeMs = 1000L,
                secondDownTimeMs = 1301L,
                firstX = 540f,
                firstY = 1200f,
                secondX = 540f,
                secondY = 1200f,
                timeoutMs = 300L,
                slop = 20f,
            ),
        )
        assertFalse(
            QuickBallOrbTapRules.isDoubleTap(
                firstUpTimeMs = 1000L,
                secondDownTimeMs = 999L,
                firstX = 540f,
                firstY = 1200f,
                secondX = 540f,
                secondY = 1200f,
                timeoutMs = 300L,
                slop = 20f,
            ),
        )
        assertFalse(
            QuickBallOrbTapRules.isDoubleTap(
                firstUpTimeMs = 1000L,
                secondDownTimeMs = 1100L,
                firstX = 540f,
                firstY = 1200f,
                secondX = 561f,
                secondY = 1200f,
                timeoutMs = 300L,
                slop = 20f,
            ),
        )
    }

    @Test
    fun minimizedTabPlacement_hugsEdgeAndPreservesVerticalPosition() {
        val tabWidth = 24f
        val edgeMargin = 20f
        for (side in QuickBallDockSide.entries) {
            val orbY = 800f
            val orbX = if (side == QuickBallDockSide.LEFT) {
                area.left
            } else {
                area.right - orbSize
            }
            val placement = QuickBallDockingGeometry.minimizedTabPlacement(
                orbPosition = QuickBallPoint(orbX, orbY),
                orbSize = orbSize,
                tabWidth = tabWidth,
                side = side,
                safeArea = area,
                edgeMargin = edgeMargin,
            )
            assertEquals(side, placement.side)
            assertEquals(tabWidth, placement.width, 0f)
            assertEquals(orbSize, placement.height, 0f)
            assertEquals(orbY, placement.windowY, 0f)
            assertEquals(
                if (side == QuickBallDockSide.LEFT) {
                    area.left - edgeMargin
                } else {
                    area.right + edgeMargin - tabWidth
                },
                placement.windowX,
                0f,
            )
        }

        val nearTop = QuickBallDockingGeometry.minimizedTabPlacement(
            orbPosition = QuickBallPoint(area.left, -200f),
            orbSize = orbSize,
            tabWidth = tabWidth,
            side = QuickBallDockSide.LEFT,
            safeArea = area,
            edgeMargin = edgeMargin,
        )
        assertEquals(area.top, nearTop.windowY, 0f)

        val nearBottom = QuickBallDockingGeometry.minimizedTabPlacement(
            orbPosition = QuickBallPoint(area.right - orbSize, 4000f),
            orbSize = orbSize,
            tabWidth = tabWidth,
            side = QuickBallDockSide.RIGHT,
            safeArea = area,
            edgeMargin = edgeMargin,
        )
        assertEquals(area.bottom - orbSize, nearBottom.windowY, 0f)
    }

    @Test
    fun edgeSwipeRecognizer_confirmsRequestedHorizontalDirectionWithPeakAndSequence() {
        for (direction in QuickBallSwipeDirection.entries) {
            val sign = if (direction == QuickBallSwipeDirection.RIGHT) 1f else -1f
            val recognizer = QuickBallEdgeSwipeRecognizer(touchSlop = 12f)
            recognizer.onDown(pointerId = 1, rawX = 540f, rawY = 1200f)
            assertFalse(
                recognizer.onMove(
                    pointerId = 1,
                    rawX = 540f + sign * 10f,
                    rawY = 1202f,
                    direction = direction,
                ),
            )
            assertTrue(
                recognizer.onMove(
                    pointerId = 1,
                    rawX = 540f + sign * 80f,
                    rawY = 1206f,
                    direction = direction,
                ),
            )
            assertTrue(recognizer.isRecognized)
            assertEquals(80f, recognizer.peakDirectionalDx, 0.001f)
            assertEquals(6f, recognizer.peakDy, 0.001f)
            assertTrue(
                recognizer.onMove(
                    pointerId = 1,
                    rawX = 540f + sign * 30f,
                    rawY = 1204f,
                    direction = direction,
                ),
            )
            assertEquals(4, recognizer.touchSequence.size)
            assertTrue(recognizer.touchSequence.all { it.pointerId == 1 })

            val result = recognizer.onUp(
                pointerId = 1,
                rawX = 540f + sign * 25f,
                rawY = 1203f,
                direction = direction,
            )
            assertTrue(result.confirmed)
            assertEquals(sign * 80f, result.dx, 0.001f)
            assertEquals(6f, result.dy, 0.001f)
            assertTrue(result.movedBeyondTouchSlop)
            assertFalse(recognizer.isTracking)
            assertTrue(recognizer.touchSequence.isEmpty())
        }
    }

    @Test
    fun edgeSwipeRecognizer_ignoresOppositeVerticalAndDiagonalTravel() {
        val cases = listOf(
            listOf(-70f to 0f, -40f to 2f),
            listOf(20f to 80f, 30f to 90f),
            listOf(30f to -30f, 45f to -45f),
        )
        for (direction in QuickBallSwipeDirection.entries) {
            for (path in cases) {
                val recognizer = QuickBallEdgeSwipeRecognizer(touchSlop = 12f)
                recognizer.onDown(1, 540f, 1200f)
                for ((dx, dy) in path) {
                    val signedDx = if (direction == QuickBallSwipeDirection.RIGHT) dx else -dx
                    recognizer.onMove(1, 540f + signedDx, 1200f + dy, direction)
                }
                assertFalse(recognizer.isRecognized)
                val last = path.last()
                val lastDx = if (direction == QuickBallSwipeDirection.RIGHT) last.first else -last.first
                val result = recognizer.onUp(1, 540f + lastDx, 1200f + last.second, direction)
                assertFalse(result.confirmed)
                assertEquals(0f, result.dx, 0.001f)
                assertEquals(0f, result.dy, 0.001f)
                assertEquals(0f, recognizer.peakDirectionalDx, 0.001f)
            }
        }
    }

    @Test
    fun edgeSwipeRecognizer_requiresMoreThanTouchSlopAndSupportsQuickSwipes() {
        val exactSlop = QuickBallEdgeSwipeRecognizer(touchSlop = 12f)
        exactSlop.onDown(1, 540f, 1200f)
        assertFalse(exactSlop.onMove(1, 552f, 1200f, QuickBallSwipeDirection.RIGHT))
        val exactResult = exactSlop.onUp(1, 552f, 1200f, QuickBallSwipeDirection.RIGHT)
        assertFalse(exactResult.confirmed)
        assertFalse(exactResult.movedBeyondTouchSlop)

        val overSlop = QuickBallEdgeSwipeRecognizer(touchSlop = 12f)
        overSlop.onDown(1, 540f, 1200f)
        assertTrue(overSlop.onMove(1, 552.1f, 1200f, QuickBallSwipeDirection.RIGHT))
        assertTrue(overSlop.onUp(1, 552.1f, 1200f, QuickBallSwipeDirection.RIGHT).confirmed)

        val quick = QuickBallEdgeSwipeRecognizer(touchSlop = 12f)
        quick.onDown(1, 540f, 1200f)
        val quickResult = quick.onUp(1, 600f, 1204f, QuickBallSwipeDirection.RIGHT)
        assertTrue(quickResult.confirmed)
        assertEquals(60f, quickResult.dx, 0.001f)
        assertEquals(4f, quickResult.dy, 0.001f)

        val incremental = QuickBallEdgeSwipeRecognizer(touchSlop = 12f)
        incremental.onDown(1, 540f, 1200f)
        assertFalse(incremental.onMove(1, 545f, 1200f, QuickBallSwipeDirection.RIGHT))
        assertFalse(incremental.onMove(1, 550f, 1200f, QuickBallSwipeDirection.RIGHT))
        assertTrue(incremental.onMove(1, 555f, 1200f, QuickBallSwipeDirection.RIGHT))
    }

    @Test
    fun edgeSwipeRecognizer_tracksActivePointerAndCancelsOnPointerLoss() {
        val recognizer = QuickBallEdgeSwipeRecognizer(touchSlop = 12f)
        recognizer.onDown(pointerId = 4, rawX = 500f, rawY = 1000f)
        assertFalse(recognizer.onMove(7, 600f, 1000f, QuickBallSwipeDirection.RIGHT))
        assertFalse(recognizer.isRecognized)
        assertEquals(1, recognizer.touchSequence.size)
        assertTrue(recognizer.onMove(4, 580f, 1000f, QuickBallSwipeDirection.RIGHT))
        assertTrue(recognizer.isRecognized)
        assertFalse(recognizer.cancel(pointerId = 7))
        assertTrue(recognizer.isTracking)
        assertTrue(recognizer.cancel(pointerId = 4))
        assertFalse(recognizer.isTracking)
        assertFalse(recognizer.isRecognized)
        assertTrue(recognizer.touchSequence.isEmpty())
        assertFalse(recognizer.onUp(4, 560f, 1000f, QuickBallSwipeDirection.RIGHT).confirmed)

        val mismatch = QuickBallEdgeSwipeRecognizer(touchSlop = 12f)
        mismatch.onDown(3, 500f, 1000f)
        mismatch.onMove(3, 570f, 1000f, QuickBallSwipeDirection.RIGHT)
        val mismatchResult = mismatch.onUp(9, 600f, 1000f, QuickBallSwipeDirection.RIGHT)
        assertFalse(mismatchResult.confirmed)
        assertFalse(mismatch.isTracking)
    }

    @Test
    fun edgeSwipeRecognizer_cancelResetsAndProtectsTaps() {
        val cleanTap = QuickBallEdgeSwipeRecognizer(touchSlop = 12f)
        cleanTap.onDown(1, 540f, 1200f)
        cleanTap.onMove(1, 545f, 1200f, QuickBallSwipeDirection.RIGHT)
        cleanTap.onMove(1, 540f, 1200f, QuickBallSwipeDirection.RIGHT)
        val cleanResult = cleanTap.onUp(1, 540f, 1200f, QuickBallSwipeDirection.RIGHT)
        assertFalse(cleanResult.confirmed)
        assertFalse(cleanResult.movedBeyondTouchSlop)

        val movedAwayAndBack = QuickBallEdgeSwipeRecognizer(touchSlop = 12f)
        movedAwayAndBack.onDown(1, 540f, 1200f)
        movedAwayAndBack.onMove(1, 520f, 1200f, QuickBallSwipeDirection.RIGHT)
        movedAwayAndBack.onMove(1, 540f, 1200f, QuickBallSwipeDirection.RIGHT)
        val movedResult = movedAwayAndBack.onUp(1, 540f, 1200f, QuickBallSwipeDirection.RIGHT)
        assertFalse(movedResult.confirmed)
        assertTrue(movedResult.movedBeyondTouchSlop)

        val cancelled = QuickBallEdgeSwipeRecognizer(touchSlop = 12f)
        cancelled.onDown(1, 540f, 1200f)
        cancelled.onMove(1, 620f, 1200f, QuickBallSwipeDirection.RIGHT)
        assertTrue(cancelled.isRecognized)
        assertTrue(cancelled.cancel())
        assertFalse(cancelled.isTracking)
        assertFalse(cancelled.isRecognized)
        assertTrue(cancelled.touchSequence.isEmpty())
        assertFalse(cancelled.onUp(1, 620f, 1200f, QuickBallSwipeDirection.RIGHT).confirmed)
    }

    @Test
    fun orbDoubleTapMinimize_placesEdgeTabAndRestoresSameVerticalPosition() {
        val tabWidth = 24f
        val edgeMargin = 20f
        for (side in QuickBallDockSide.entries) {
            val orbY = 800f
            val startX = if (side == QuickBallDockSide.LEFT) {
                area.left
            } else {
                area.right - orbSize
            }
            assertTrue(
                QuickBallOrbTapRules.isDoubleTap(
                    firstUpTimeMs = 1000L,
                    secondDownTimeMs = 1180L,
                    firstX = startX + orbSize / 2f,
                    firstY = orbY + orbSize / 2f,
                    secondX = startX + orbSize / 2f + 4f,
                    secondY = orbY + orbSize / 2f - 3f,
                    timeoutMs = 300L,
                    slop = 24f,
                ),
            )

            val tab = QuickBallDockingGeometry.minimizedTabPlacement(
                orbPosition = QuickBallPoint(startX, orbY),
                orbSize = orbSize,
                tabWidth = tabWidth,
                side = side,
                safeArea = area,
                edgeMargin = edgeMargin,
            )
            assertEquals(
                if (side == QuickBallDockSide.LEFT) {
                    area.left - edgeMargin
                } else {
                    area.right + edgeMargin - tabWidth
                },
                tab.windowX,
                0f,
            )
            assertEquals(orbY, tab.windowY, 0f)
            assertEquals(tabWidth, tab.width, 0f)
            assertEquals(orbSize, tab.height, 0f)

            val saved = QuickBallDockingGeometry.dockedFraction(
                side = side,
                positionY = orbY,
                orbSize = orbSize,
                safeArea = area,
            )
            val restored = QuickBallDockingGeometry.restoreDocked(
                fraction = saved,
                orbSize = orbSize,
                safeArea = area,
            )
            assertEquals(side, restored.side)
            assertEquals(orbY, restored.position.y, 0f)
            assertEquals(
                if (side == QuickBallDockSide.LEFT) area.left else area.right - orbSize,
                restored.position.x,
                0f,
            )
        }
    }
}
