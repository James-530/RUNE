package com.rune.companion.ui.character

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.abs
import kotlin.math.floor

class RuneIdleClockTest {
    @Test
    fun fractionalNanosecondsCarryBetweenFrames() {
        val clock = RuneIdleClockAccumulator()

        assertEquals(0L, clock.advanceByNanos(600_000L))
        assertEquals(1L, clock.advanceByNanos(600_000L))
        assertEquals(1L, clock.advanceByNanos(0L))
        assertEquals(1L, clock.advanceByNanos(-5L))
    }

    @Test
    fun timingStaysAccurateAt60HzFrameIntervals() {
        assertTimingMatchesRealTime(frameIntervalNanos = 16_666_667L, frameCount = 600)
    }

    @Test
    fun timingStaysAccurateAt90HzFrameIntervals() {
        assertTimingMatchesRealTime(frameIntervalNanos = 11_111_111L, frameCount = 900)
    }

    @Test
    fun timingStaysAccurateAt120HzFrameIntervals() {
        assertTimingMatchesRealTime(frameIntervalNanos = 8_333_333L, frameCount = 1200)
    }

    @Test
    fun pauseResume_preservesTimeAndFractionalRemainderWithoutJump() {
        val clock = RuneIdleClockAccumulator()
        val frameNanos = 16_666_667L

        repeat(3) { clock.advanceByNanos(frameNanos) }
        val pausedAtMs = clock.timeMs
        assertEquals(50L, pausedAtMs)

        // No frame deltas arrive while paused.
        assertEquals(pausedAtMs, clock.timeMs)

        repeat(3) { clock.advanceByNanos(frameNanos) }
        assertEquals(100L, clock.timeMs)
        assertEquals(100L, clock.advanceByNanos(0L))
    }

    private fun assertTimingMatchesRealTime(
        frameIntervalNanos: Long,
        frameCount: Int,
    ) {
        val clock = RuneIdleClockAccumulator()
        repeat(frameCount) { clock.advanceByNanos(frameIntervalNanos) }

        val expectedMs = frameCount.toDouble() * frameIntervalNanos / 1_000_000.0
        assertEquals(floor(expectedMs).toLong(), clock.timeMs)
        assertEquals(0.0, abs(clock.timeMs - expectedMs), 1.0)
    }
}
