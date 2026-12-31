package com.rune.companion.ui.character

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class RuneIdleMotionTest {
    @Test
    fun bobOffset_isZeroAtRestAndPeaksUpAtQuarterPeriod() {
        assertEquals(0f, RuneIdleMotion.bobOffset(0L, amplitude = 10f, periodMs = 4000L), 0.001f)
        assertEquals(-10f, RuneIdleMotion.bobOffset(1000L, amplitude = 10f, periodMs = 4000L), 0.001f)
        assertEquals(0f, RuneIdleMotion.bobOffset(2000L, amplitude = 10f, periodMs = 4000L), 0.001f)
        assertEquals(10f, RuneIdleMotion.bobOffset(3000L, amplitude = 10f, periodMs = 4000L), 0.001f)
        assertEquals(0f, RuneIdleMotion.bobOffset(4000L, amplitude = 10f, periodMs = 4000L), 0.001f)
    }

    @Test
    fun bobOffset_staysWithinAmplitude() {
        val amplitude = 10f
        for (timeMs in 0L..8000L step 37L) {
            assertTrue(abs(RuneIdleMotion.bobOffset(timeMs, amplitude, 4000L)) <= amplitude + 0.001f)
        }
    }

    @Test
    fun blinkAmount_isClosedAtMidpointAndOpenElsewhere() {
        assertEquals(0f, RuneIdleMotion.blinkAmount(0L, intervalMs = 4000L, durationMs = 200L), 0.001f)
        assertEquals(0f, RuneIdleMotion.blinkAmount(3800L, intervalMs = 4000L, durationMs = 200L), 0.001f)
        assertEquals(1f, RuneIdleMotion.blinkAmount(3900L, intervalMs = 4000L, durationMs = 200L), 0.001f)
        assertEquals(0f, RuneIdleMotion.blinkAmount(4000L, intervalMs = 4000L, durationMs = 200L), 0.001f)
        assertEquals(0f, RuneIdleMotion.blinkAmount(2000L, intervalMs = 4000L, durationMs = 200L), 0.001f)
    }

    @Test
    fun frameIndex_wrapsThroughStripFrames() {
        assertEquals(0, RuneIdleMotion.frameIndex(0L, frameCount = 6, frameDurationMs = 100L))
        assertEquals(2, RuneIdleMotion.frameIndex(250L, frameCount = 6, frameDurationMs = 100L))
        assertEquals(5, RuneIdleMotion.frameIndex(599L, frameCount = 6, frameDurationMs = 100L))
        assertEquals(0, RuneIdleMotion.frameIndex(600L, frameCount = 6, frameDurationMs = 100L))
    }

    @Test
    fun idleFrameIndex_playsSixFramesAtSharedTimingAndLoopsSeamlessly() {
        val frameMs = RuneStageSpec.IDLE_FRAME_DURATION_MS
        val expected = listOf(0, 1, 2, 3, 4, 5)
        for (frame in expected) {
            val startMs = frame * frameMs
            assertEquals(frame, RuneIdleMotion.idleFrameIndex(startMs))
            assertEquals(frame, RuneIdleMotion.idleFrameIndex(startMs + frameMs - 1L))
        }
        val cycleMs = frameMs * RuneStageSpec.IDLE_FRAME_COUNT
        assertEquals(0, RuneIdleMotion.idleFrameIndex(cycleMs))
        assertEquals(0, RuneIdleMotion.idleFrameIndex(cycleMs * 2L))
        assertEquals(1, RuneIdleMotion.idleFrameIndex(cycleMs + frameMs))
        assertEquals(5, RuneIdleMotion.idleFrameIndex(cycleMs - 1L))
    }

    @Test
    fun idleFrameIndex_supportsFallbackFrameCounts() {
        assertEquals(0, RuneIdleMotion.idleFrameIndex(500L, frameCount = 1))
        assertEquals(0, RuneIdleMotion.idleFrameIndex(500L, frameCount = 0))
        for (timeMs in 0L..5000L step 17L) {
            val index = RuneIdleMotion.idleFrameIndex(timeMs)
            assertTrue(index in 0 until RuneStageSpec.IDLE_FRAME_COUNT)
        }
    }

    @Test
    fun shouldAnimate_requiresVisibleResumedCharacter() {
        assertTrue(RuneIdleMotion.shouldAnimate(isVisible = true, isResumed = true, hasCharacter = true))
        assertTrue(!RuneIdleMotion.shouldAnimate(isVisible = false, isResumed = true, hasCharacter = true))
        assertTrue(!RuneIdleMotion.shouldAnimate(isVisible = true, isResumed = false, hasCharacter = true))
        assertTrue(!RuneIdleMotion.shouldAnimate(isVisible = true, isResumed = true, hasCharacter = false))
    }

    @Test
    fun bobOffset_isContinuousAndEasedAcrossItsPeriod() {
        val periodMs = RuneStageSpec.BOB_PERIOD_MS
        val amplitude = RuneStageSpec.BOB_AMPLITUDE
        var previous = RuneIdleMotion.bobOffset(0L, amplitude, periodMs)
        for (timeMs in 16L..periodMs step 16L) {
            val current = RuneIdleMotion.bobOffset(timeMs, amplitude, periodMs)
            assertTrue(abs(current - previous) < amplitude * 0.05f)
            previous = current
        }
        assertEquals(
            RuneIdleMotion.bobOffset(0L, amplitude, periodMs),
            RuneIdleMotion.bobOffset(periodMs, amplitude, periodMs),
            0.001f,
        )
    }

    @Test
    fun pulseAlpha_staysWithinConfiguredBounds() {
        for (timeMs in 0L..5000L step 41L) {
            val alpha = RuneIdleMotion.pulseAlpha(timeMs, periodMs = 2400L, minAlpha = 0.65f, maxAlpha = 1f)
            assertTrue(alpha >= 0.65f && alpha <= 1f)
        }
    }

    @Test
    fun gazeOffsetX_isDisabledAtZeroScaleAndStaysWithinAmplitude() {
        assertEquals(0f, RuneIdleMotion.gazeOffsetX(0L, motionScale = 0f), 0.001f)
        assertEquals(0f, RuneIdleMotion.gazeOffsetX(1234L, motionScale = 0f), 0.001f)
        assertEquals(0f, RuneIdleMotion.gazeOffsetX(0L, motionScale = 1f), 0.001f)
        for (timeMs in 0L..18_000L step 53L) {
            val normal = RuneIdleMotion.gazeOffsetX(timeMs, amplitude = 4f, periodMs = 9000L, motionScale = 1f)
            val reduced = RuneIdleMotion.gazeOffsetX(timeMs, amplitude = 4f, periodMs = 9000L, motionScale = 0.5f)
            assertTrue(abs(normal) <= 4f + 0.001f)
            assertTrue(abs(reduced) <= 2f + 0.001f)
            assertEquals(normal * 0.5f, reduced, 0.001f)
        }
    }
}
