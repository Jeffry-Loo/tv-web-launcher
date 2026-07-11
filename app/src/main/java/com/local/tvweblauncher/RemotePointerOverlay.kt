package com.local.tvweblauncher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView

class RemotePointerOverlay(context: Context) : FrameLayout(context) {
    private val cursorSize = 32.dp()
    private val cursor = CursorView(context)
    private val hint = TextView(context).apply {
        text = "长按确认开启光标；方向键移动；确认点击；返回关闭"
        textSize = 16f
        setTextColor(Color.WHITE)
        setBackgroundColor(Color.argb(210, 0, 0, 0))
        setPadding(16.dp(), 10.dp(), 16.dp(), 10.dp())
    }
    private val hideHint = Runnable { hint.visibility = View.GONE }

    init {
        isFocusable = false
        isFocusableInTouchMode = false
        isClickable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        visibility = View.GONE
        addView(
            cursor,
            LayoutParams(cursorSize, cursorSize).apply {
                gravity = Gravity.TOP or Gravity.START
            },
        )
        addView(
            hint,
            LayoutParams(
                LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL,
            ).apply {
                bottomMargin = 32.dp()
            },
        )
    }

    fun showPointer(x: Float, y: Float) {
        visibility = View.VISIBLE
        movePointer(x, y)
        hint.visibility = View.VISIBLE
        hint.removeCallbacks(hideHint)
        hint.postDelayed(hideHint, HINT_DURATION_MS)
    }

    fun movePointer(x: Float, y: Float) {
        cursor.translationX = x - cursorSize / 2f
        cursor.translationY = y - cursorSize / 2f
    }

    fun hidePointer() {
        hint.removeCallbacks(hideHint)
        visibility = View.GONE
    }

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()

    private class CursorView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(250, 204, 21)
            strokeWidth = 3f * resources.displayMetrics.density
            style = Paint.Style.STROKE
        }

        override fun onDraw(canvas: Canvas) {
            val centerX = width / 2f
            val centerY = height / 2f
            val radius = width.coerceAtMost(height) / 2f - paint.strokeWidth
            canvas.drawCircle(centerX, centerY, radius, paint)
            canvas.drawLine(0f, centerY, width.toFloat(), centerY, paint)
            canvas.drawLine(centerX, 0f, centerX, height.toFloat(), paint)
        }
    }

    private companion object {
        const val HINT_DURATION_MS = 2_400L
    }
}
