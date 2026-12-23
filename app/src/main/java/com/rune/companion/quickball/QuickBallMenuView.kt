package com.rune.companion.quickball

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.rune.companion.R
import kotlin.math.roundToInt

class QuickBallMenuView(
    context: Context,
    private val actions: Actions,
) : LinearLayout(context) {
    interface Actions {
        fun onOpenRune()
        fun onHideQuickBall()
        fun onOutsideTouch(downTime: Long)
    }

    private val density = resources.displayMetrics.density
    private val menuWidthPx = MenuWidthDp * density
    private val menuItemHeightPx = MenuItemHeightDp * density
    private val menuPaddingPx = MenuPaddingDp * density
    val menuSize = QuickBallSize(
        width = menuWidthPx,
        height = menuPaddingPx * 2f + menuItemHeightPx * 2f,
    )

    private val abyssColor = ContextCompat.getColor(context, R.color.rune_abyss)
    private val violetColor = ContextCompat.getColor(context, R.color.rune_violet)
    private val cyanColor = ContextCompat.getColor(context, R.color.rune_cyan)
    private val silverColor = ContextCompat.getColor(context, R.color.rune_silver)

    init {
        orientation = LinearLayout.VERTICAL
        val paddingPx = menuPaddingPx.roundToInt()
        setPadding(paddingPx, paddingPx, paddingPx, paddingPx)
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 14f * density
            setColor(
                Color.argb(
                    0xF2,
                    Color.red(abyssColor),
                    Color.green(abyssColor),
                    Color.blue(abyssColor),
                ),
            )
            setStroke((1f * density).roundToInt().coerceAtLeast(1), violetColor)
        }
        elevation = 6f * density

        addView(
            createMenuButton(
                label = context.getString(R.string.quick_ball_open_rune),
                textColor = cyanColor,
                onClick = { actions.onOpenRune() },
            ),
        )
        addView(
            createMenuButton(
                label = context.getString(R.string.quick_ball_hide),
                textColor = silverColor,
                onClick = { actions.onHideQuickBall() },
            ),
        )
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_OUTSIDE) {
            actions.onOutsideTouch(event.downTime)
            return true
        }
        return super.dispatchTouchEvent(event)
    }

    private fun createMenuButton(
        label: String,
        textColor: Int,
        onClick: () -> Unit,
    ): TextView {
        val highlight = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 10f * density
            setColor(
                Color.argb(
                    0x33,
                    Color.red(cyanColor),
                    Color.green(cyanColor),
                    Color.blue(cyanColor),
                ),
            )
        }
        val normal = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 10f * density
            setColor(Color.TRANSPARENT)
        }
        val background = StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), highlight)
            addState(intArrayOf(android.R.attr.state_focused), highlight)
            addState(intArrayOf(), normal)
        }
        return TextView(context).apply {
            text = label
            textSize = 14f
            maxLines = 1
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(textColor)
            setBackground(background)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                menuItemHeightPx.roundToInt(),
            )
            setOnClickListener { onClick() }
        }
    }

    private companion object {
        const val MenuWidthDp = 160f
        const val MenuItemHeightDp = 44f
        const val MenuPaddingDp = 4f
    }
}
