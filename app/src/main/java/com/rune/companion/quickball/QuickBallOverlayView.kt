package com.rune.companion.quickball

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import com.rune.companion.R
import kotlin.math.roundToInt

class QuickBallOverlayView(
    context: Context,
    private val actions: Actions,
) : FrameLayout(context) {
    interface Actions {
        fun onOrbPressed(downTime: Long)
        fun onOrbDragStart()
        fun onOrbDrag(dx: Float, dy: Float)
        fun onOrbDragEnd()
        fun onOrbTap()
    }

    private val density = resources.displayMetrics.density

    val orbSizePx: Float = OrbSizeDp * density
    val menuGapPx: Float = MenuGapDp * density

    private val abyssColor = ContextCompat.getColor(context, R.color.rune_abyss)
    private val midnightColor = ContextCompat.getColor(context, R.color.rune_midnight)
    private val violetColor = ContextCompat.getColor(context, R.color.rune_violet)
    private val cyanColor = ContextCompat.getColor(context, R.color.rune_cyan)

    private val orbView = OrbView(context)

    init {
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        addView(
            orbView,
            FrameLayout.LayoutParams(
                orbSizePx.roundToInt(),
                orbSizePx.roundToInt(),
            ),
        )
    }

    fun setMenuOpen(menuOpen: Boolean) {
        orbView.contentDescription = context.getString(
            if (menuOpen) {
                R.string.quick_ball_accessibility_menu_open
            } else {
                R.string.quick_ball_accessibility_label
            },
        )
    }

    private inner class OrbView(context: Context) : View(context) {
        private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
        private val ringWidth = 2f * density
        private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = ringWidth
            color = violetColor
        }
        private val glowRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f * density
            color = Color.argb(
                0x88,
                Color.red(cyanColor),
                Color.green(cyanColor),
                Color.blue(cyanColor),
            )
        }
        private val diamondPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = cyanColor
        }
        private val innerDiamondPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = abyssColor
        }
        private val pressedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(0x30, 0xFF, 0xFF, 0xFF)
        }
        private val diamondPath = Path()
        private val innerDiamondPath = Path()

        private var downRawX = 0f
        private var downRawY = 0f
        private var dragging = false
        private var pressed = false

        init {
            isClickable = true
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            contentDescription = context.getString(R.string.quick_ball_accessibility_label)
        }

        override fun onDraw(canvas: Canvas) {
            val centerX = width / 2f
            val centerY = height / 2f
            val radius = minOf(width, height) / 2f - ringWidth / 2f
            if (radius <= 0f) return

            corePaint.shader = RadialGradient(
                centerX,
                centerY,
                radius,
                intArrayOf(midnightColor, abyssColor),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(centerX, centerY, radius, corePaint)
            if (pressed) {
                canvas.drawCircle(centerX, centerY, radius, pressedPaint)
            }
            canvas.drawCircle(centerX, centerY, radius, ringPaint)
            canvas.drawCircle(centerX, centerY, radius * 0.68f, glowRingPaint)

            val diamondRadius = radius * 0.36f
            buildDiamond(diamondPath, centerX, centerY, diamondRadius)
            canvas.drawPath(diamondPath, diamondPaint)

            buildDiamond(innerDiamondPath, centerX, centerY, diamondRadius * 0.42f)
            canvas.drawPath(innerDiamondPath, innerDiamondPaint)
        }

        private fun buildDiamond(
            path: Path,
            centerX: Float,
            centerY: Float,
            radius: Float,
        ) {
            path.reset()
            path.moveTo(centerX, centerY - radius)
            path.lineTo(centerX + radius, centerY)
            path.lineTo(centerX, centerY + radius)
            path.lineTo(centerX - radius, centerY)
            path.close()
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    dragging = false
                    pressed = true
                    invalidate()
                    actions.onOrbPressed(event.downTime)
                    return true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!dragging && dx * dx + dy * dy > touchSlop * touchSlop) {
                        dragging = true
                        pressed = false
                        invalidate()
                        actions.onOrbDragStart()
                    }
                    if (dragging) {
                        actions.onOrbDrag(dx, dy)
                    }
                    return true
                }

                MotionEvent.ACTION_UP -> {
                    pressed = false
                    invalidate()
                    if (dragging) {
                        dragging = false
                        actions.onOrbDragEnd()
                    } else {
                        performClick()
                    }
                    return true
                }

                MotionEvent.ACTION_CANCEL -> {
                    pressed = false
                    invalidate()
                    if (dragging) {
                        dragging = false
                        actions.onOrbDragEnd()
                    }
                    return true
                }
            }
            return super.onTouchEvent(event)
        }

        override fun performClick(): Boolean {
            super.performClick()
            actions.onOrbTap()
            return true
        }
    }

    private companion object {
        const val OrbSizeDp = 56f
        const val MenuGapDp = 8f
    }
}
