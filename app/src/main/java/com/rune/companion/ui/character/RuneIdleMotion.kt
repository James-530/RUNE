package com.rune.companion.ui.character

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Pure idle-animation math, kept separate from Compose so it can be unit tested. */
object RuneIdleMotion {
    /** Sinusoidal ease-in-out float; velocity is zero at both turnarounds. */
    fun bobOffset(
        timeMs: Long,
        amplitude: Float = RuneStageSpec.BOB_AMPLITUDE,
        periodMs: Long = RuneStageSpec.BOB_PERIOD_MS,
    ): Float {
        if (amplitude == 0f || periodMs <= 0L) return 0f
        val phase = floorMod(timeMs, periodMs).toDouble() / periodMs.toDouble()
        return (-amplitude * sin(2.0 * PI * phase)).toFloat()
    }

    fun shouldAnimate(
        isVisible: Boolean,
        isResumed: Boolean,
        hasCharacter: Boolean,
    ): Boolean = isVisible && isResumed && hasCharacter

    /** Returns 0 when eyes are open and 1 at the middle of a blink. */
    fun blinkAmount(
        timeMs: Long,
        intervalMs: Long = RuneStageSpec.BLINK_INTERVAL_MS,
        durationMs: Long = RuneStageSpec.BLINK_DURATION_MS,
    ): Float {
        if (intervalMs <= 0L || durationMs <= 0L) return 0f
        val blinkDuration = durationMs.coerceAtMost(intervalMs)
        val position = floorMod(timeMs, intervalMs)
        val start = intervalMs - blinkDuration
        if (position < start) return 0f
        val progress = (position - start).toFloat() / blinkDuration.toFloat()
        return 1f - abs(progress * 2f - 1f)
    }

    fun frameIndex(
        timeMs: Long,
        frameCount: Int = RuneStageSpec.HOVER_FRAME_COUNT,
        frameDurationMs: Long = RuneStageSpec.HOVER_FRAME_DURATION_MS,
    ): Int {
        if (frameCount <= 1 || frameDurationMs <= 0L) return 0
        val frame = floorMod(timeMs / frameDurationMs, frameCount.toLong())
        return frame.toInt()
    }

    fun idleFrameIndex(
        timeMs: Long,
        frameCount: Int = RuneStageSpec.IDLE_FRAME_COUNT,
    ): Int = frameIndex(
        timeMs = timeMs,
        frameCount = frameCount,
        frameDurationMs = RuneStageSpec.IDLE_FRAME_DURATION_MS,
    )

    fun pulseAlpha(
        timeMs: Long,
        periodMs: Long = RuneStageSpec.GLYPH_PULSE_PERIOD_MS,
        minAlpha: Float = RuneStageSpec.GLYPH_MIN_ALPHA,
        maxAlpha: Float = RuneStageSpec.GLYPH_MAX_ALPHA,
    ): Float {
        if (periodMs <= 0L) return maxAlpha
        val phase = floorMod(timeMs, periodMs).toDouble() / periodMs.toDouble()
        val wave = (sin(2.0 * PI * phase) + 1.0) / 2.0
        return (minAlpha + (maxAlpha - minAlpha) * wave).toFloat()
    }

    /** Slow, subtle horizontal gaze drift used only while ambient mode is active. */
    fun gazeOffsetX(
        timeMs: Long,
        amplitude: Float = RuneStageSpec.AMBIENT_GAZE_AMPLITUDE,
        periodMs: Long = RuneStageSpec.AMBIENT_GAZE_PERIOD_MS,
        motionScale: Float = 1f,
    ): Float {
        if (amplitude == 0f || periodMs <= 0L || motionScale <= 0f) return 0f
        val phase = floorMod(timeMs, periodMs).toDouble() / periodMs.toDouble()
        return (amplitude * motionScale * sin(2.0 * PI * phase)).toFloat()
    }

    private fun floorMod(value: Long, mod: Long): Long = ((value % mod) + mod) % mod
}
