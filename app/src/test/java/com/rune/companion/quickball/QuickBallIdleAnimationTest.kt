package com.rune.companion.quickball

import com.rune.companion.ui.character.RuneIdleMotion
import com.rune.companion.ui.character.RuneStageSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickBallIdleAnimationTest {
    private fun shouldRun(
        revealed: Boolean = true,
        interactive: Boolean = true,
        transitionInProgress: Boolean = false,
        windowVisible: Boolean = true,
        attached: Boolean = true,
    ): Boolean = QuickBallIdleAnimation.shouldRun(
        revealed = revealed,
        interactive = interactive,
        transitionInProgress = transitionInProgress,
        windowVisible = windowVisible,
        attached = attached,
    )

    @Test
    fun gate_runsOnlyWhileExpandedInteractiveVisibleAndAttached() {
        assertTrue(shouldRun())
        assertFalse(shouldRun(revealed = false))
        assertFalse(shouldRun(interactive = false))
        assertFalse(shouldRun(transitionInProgress = true))
        assertFalse(shouldRun(windowVisible = false))
        assertFalse(shouldRun(attached = false))
    }

    @Test
    fun gate_stopsDuringExpandAndCollapseTransitions() {
        assertFalse(shouldRun(interactive = false, transitionInProgress = true))
        assertFalse(shouldRun(revealed = false, interactive = false, transitionInProgress = true))
        assertTrue(shouldRun(revealed = true, interactive = true, transitionInProgress = false))
    }

    @Test
    fun frameIndex_matchesHomeSequenceAndLoops() {
        val frameMs = RuneStageSpec.IDLE_FRAME_DURATION_MS
        val frameCount = RuneStageSpec.IDLE_FRAME_COUNT
        for (timeMs in 0L..(frameMs * frameCount * 3L) step 37L) {
            assertEquals(
                RuneIdleMotion.idleFrameIndex(timeMs, frameCount),
                QuickBallIdleAnimation.frameIndex(timeMs, frameCount),
            )
        }
        assertEquals(0, QuickBallIdleAnimation.frameIndex(0L, frameCount))
        assertEquals(5, QuickBallIdleAnimation.frameIndex(frameMs * 5L, frameCount))
        assertEquals(0, QuickBallIdleAnimation.frameIndex(frameMs * frameCount, frameCount))
    }

    @Test
    fun frameIndex_keepsSingleFallbackFrameStatic() {
        assertEquals(0, QuickBallIdleAnimation.frameIndex(0L, frameCount = 1))
        assertEquals(0, QuickBallIdleAnimation.frameIndex(10_000L, frameCount = 1))
        assertEquals(0, QuickBallIdleAnimation.frameIndex(10_000L, frameCount = 0))
    }

    @Test
    fun elapsedTime_startsAtZeroAndAdvancesOnlyWhileRunning() {
        assertEquals(0L, QuickBallIdleAnimation.START_ELAPSED_MS)
        assertEquals(
            16L,
            QuickBallIdleAnimation.advanceElapsedMs(
                elapsedMs = QuickBallIdleAnimation.START_ELAPSED_MS,
                deltaMs = 16L,
                active = true,
            ),
        )
        assertEquals(
            16L,
            QuickBallIdleAnimation.advanceElapsedMs(elapsedMs = 16L, deltaMs = 250L, active = false),
        )
        assertEquals(
            266L,
            QuickBallIdleAnimation.advanceElapsedMs(elapsedMs = 16L, deltaMs = 250L, active = true),
        )
    }
}
