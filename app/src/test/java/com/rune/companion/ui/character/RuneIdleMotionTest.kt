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
    fun pulseAlpha_staysWithinConfiguredBounds() {
        for (timeMs in 0L..5000L step 41L) {
            val alpha = RuneIdleMotion.pulseAlpha(timeMs, periodMs = 2400L, minAlpha = 0.65f, maxAlpha = 1f)
            assertTrue(alpha >= 0.65f && alpha <= 1f)
        }
    }
}
