package com.rune.companion.quickball

import com.rune.companion.ui.character.RuneIdleMotion

/** Pure gating and timing shared by the expanded Quick Ball character. */
object QuickBallIdleAnimation {
    fun shouldRun(
        revealed: Boolean,
        interactive: Boolean,
        transitionInProgress: Boolean,
        windowVisible: Boolean,
        attached: Boolean,
    ): Boolean =
        revealed &&
            interactive &&
            !transitionInProgress &&
            windowVisible &&
            attached

    fun frameIndex(elapsedMs: Long, frameCount: Int): Int =
        RuneIdleMotion.idleFrameIndex(timeMs = elapsedMs, frameCount = frameCount)
}
