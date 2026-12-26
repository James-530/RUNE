package com.rune.companion.ui.character

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Fractional-millisecond time accumulation. Sub-millisecond remainder is carried
 * between frames so stage animation keeps its configured timing at any refresh rate.
 */
class RuneIdleClockAccumulator {
    var timeMs: Long = 0L
        private set

    private var remainderNanos: Long = 0L

    fun advanceByNanos(elapsedNanos: Long): Long {
        if (elapsedNanos <= 0L) return timeMs
        val wholeMs = elapsedNanos / NANOS_PER_MILLISECOND
        val extraNanos = elapsedNanos % NANOS_PER_MILLISECOND
        val carriedNanos = remainderNanos + extraNanos
        timeMs += wholeMs + carriedNanos / NANOS_PER_MILLISECOND
        remainderNanos = carriedNanos % NANOS_PER_MILLISECOND
        return timeMs
    }

    private companion object {
        const val NANOS_PER_MILLISECOND = 1_000_000L
    }
}

/**
 * Single idle clock for the stage. It only requests frames while [active] is true,
 * and accumulates time so motion resumes without jumping after a pause.
 */
@Composable
fun rememberRuneIdleTimeMs(active: Boolean): State<Long> {
    val accumulator = remember { RuneIdleClockAccumulator() }
    val timeMs = remember { mutableLongStateOf(accumulator.timeMs) }
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        var previousFrameNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { frameNanos ->
                timeMs.longValue = accumulator.advanceByNanos(
                    frameNanos - previousFrameNanos,
                )
                previousFrameNanos = frameNanos
            }
        }
    }
    return timeMs
}

@Composable
fun rememberRuneLifecycleResumed(): State<Boolean> {
    val lifecycleOwner = LocalLifecycleOwner.current
    val resumed = remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            resumed.value = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    return resumed
}
