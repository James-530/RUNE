package com.rune.companion.quickball

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.rune.companion.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class QuickBallWheelViewAccessibilityViewTest {
    private class DummyActions : QuickBallWheelView.Actions {
        override fun onActionSelected(action: QuickBallAction) {}
        override fun onActionUnavailable(action: QuickBallAction) {}
        override fun onCloseRequested() {}
        override fun onOutsideTouch(downTime: Long) {}
        override fun onMenuDragStart() {}
        override fun onMenuDrag(dx: Float, dy: Float) {}
        override fun onMenuDragEnd(dx: Float, dy: Float) {}
        override fun onMenuDragCancelled() {}
        override fun onTransitionProgress(progress: Float) {}
        override fun onRevealFinished() {}
        override fun onCollapseFinished() {}
    }

    @Test
    fun wheelViewSetsAccessibilityLabel() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val view = QuickBallWheelView(
            context = context,
            orbSizePx = 96f,
            side = QuickBallDockSide.RIGHT,
            actions = DummyActions(),
        )
        assertEquals(
            context.getString(R.string.quick_ball_wheel_accessibility_label),
            view.contentDescription,
        )
    }

    @Test
    fun quickBallActionLabelsResolveToStrings() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        for (action in QuickBallAction.wheelOrder) {
            assertNotNull(context.getString(action.labelRes))
        }
    }
}
