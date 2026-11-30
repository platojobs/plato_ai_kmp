package com.platojobs.life.core.ui.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.platojobs.life.R

/**
 * 自定义 View：订单进度时间轴。
 * 用于纯代码构建的订单详情页，演示基于 Canvas 的测量与绘制。
 */
class OrderTimelineView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var steps: List<String> = emptyList()
    private var currentIndex = 0

    private val activeColor = ContextCompat.getColor(context, R.color.primary)
    private val inactiveColor = ContextCompat.getColor(context, R.color.outline)
    private val textActiveColor = ContextCompat.getColor(context, R.color.on_surface)
    private val textInactiveColor = ContextCompat.getColor(context, R.color.on_surface_muted)

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(2f)
        strokeCap = Paint.Cap.ROUND
    }
    private val nodePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(2f)
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = sp(14f)
        color = textActiveColor
    }
    private val indexPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = sp(10f)
        color = ContextCompat.getColor(context, R.color.on_primary)
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
    }

    private val stepHeight = dp(48f)
    private val nodeRadius = dp(7f)

    fun setSteps(steps: List<String>, currentIndex: Int) {
        this.steps = steps
        this.currentIndex = currentIndex.coerceIn(0, (steps.size - 1).coerceAtLeast(0))
        requestLayout()
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = resolveSize(dp(240f).toInt(), widthMeasureSpec)
        val desiredHeight = (paddingTop + paddingBottom + stepHeight * steps.size).toInt()
        val height = resolveSize(desiredHeight, heightMeasureSpec)
        setMeasuredDimension(width, height)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (steps.isEmpty()) return
        val centerX = paddingLeft + nodeRadius
        val firstCenterY = paddingTop + stepHeight / 2f
        val lastCenterY = paddingTop + stepHeight * (steps.size - 1) + stepHeight / 2f

        linePaint.color = inactiveColor
        canvas.drawLine(centerX, firstCenterY, centerX, lastCenterY, linePaint)

        if (currentIndex > 0) {
            val activeEndY = paddingTop + stepHeight * currentIndex + stepHeight / 2f
            linePaint.color = activeColor
            canvas.drawLine(centerX, firstCenterY, centerX, activeEndY, linePaint)
        }

        steps.forEachIndexed { index, title ->
            val centerY = paddingTop + stepHeight * index + stepHeight / 2f
            val active = index <= currentIndex
            if (active) {
                nodePaint.color = activeColor
                canvas.drawCircle(centerX, centerY, nodeRadius, nodePaint)
                indexPaint.color = ContextCompat.getColor(context, R.color.on_primary)
                val baseline = centerY - (indexPaint.descent() + indexPaint.ascent()) / 2f
                canvas.drawText((index + 1).toString(), centerX, baseline, indexPaint)
            } else {
                nodePaint.color = ContextCompat.getColor(context, R.color.surface)
                canvas.drawCircle(centerX, centerY, nodeRadius, nodePaint)
                ringPaint.color = inactiveColor
                canvas.drawCircle(centerX, centerY, nodeRadius, ringPaint)
            }

            textPaint.color = if (active) textActiveColor else textInactiveColor
            val textX = centerX + nodeRadius + dp(14f)
            val textBaseline = centerY - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(title, textX, textBaseline, textPaint)
        }
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density

    private fun sp(value: Float): Float = value * resources.displayMetrics.scaledDensity
}
