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
    private val cursorSize = 56.dp()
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
        val targetX = x - cursorSize / 2f
        val targetY = y - cursorSize / 2f
        cursor.translationX = if (width > 0) {
            targetX.coerceIn(0f, (width - cursorSize).coerceAtLeast(0).toFloat())
        } else {
            targetX
        }
        cursor.translationY = if (height > 0) {
            targetY.coerceIn(0f, (height - cursorSize).coerceAtLeast(0).toFloat())
        } else {
            targetY
        }
    }

    fun hidePointer() {
        hint.removeCallbacks(hideHint)
        visibility = View.GONE
    }

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()

    private class CursorView(context: Context) : View(context) {
        private val density = resources.displayMetrics.density
        private val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            strokeWidth = 7f * density
            style = Paint.Style.STROKE
        }
        private val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(250, 204, 21)
            strokeWidth = 3f * density
            style = Paint.Style.STROKE
        }
        private val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }

        override fun onDraw(canvas: Canvas) {
            val centerX = width / 2f
            val centerY = height / 2f
            val outerRadius = width.coerceAtMost(height) / 2f - outerPaint.strokeWidth / 2f
            val innerRadius = outerRadius - (outerPaint.strokeWidth + innerPaint.strokeWidth) / 2f
            canvas.drawCircle(centerX, centerY, outerRadius, outerPaint)
            canvas.drawCircle(centerX, centerY, innerRadius, innerPaint)
            canvas.drawCircle(centerX, centerY, 2f * density, centerPaint)
        }
    }

    private companion object {
        const val HINT_DURATION_MS = 2_400L
    }
}
