package com.platojobs.life.core.ui.view

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import com.platojobs.life.R
import kotlin.math.max

/**
 * 自定义 ViewGroup：流式标签布局。
 * 完整实现测量与换行布局，用于商家标签、搜索结果标签等场景。
 */
class FlowLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : ViewGroup(context, attrs, defStyleAttr) {

    private var horizontalSpacing = dp(6)
    private var verticalSpacing = dp(6)

    init {
        attrs?.let {
            val typed = context.obtainStyledAttributes(it, R.styleable.FlowLayout)
            horizontalSpacing = typed.getDimensionPixelSize(
                R.styleable.FlowLayout_flHorizontalSpacing, horizontalSpacing
            )
            verticalSpacing = typed.getDimensionPixelSize(
                R.styleable.FlowLayout_flVerticalSpacing, verticalSpacing
            )
            typed.recycle()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val widthSize = MeasureSpec.getSize(widthMeasureSpec)
        val widthMode = MeasureSpec.getMode(widthMeasureSpec)
        val availableWidth = if (widthMode == MeasureSpec.UNSPECIFIED) Int.MAX_VALUE else {
            widthSize - paddingLeft - paddingRight
        }

        var lineWidth = 0
        var lineHeight = 0
        var totalHeight = 0
        var maxLineWidth = 0

        for (index in 0 until childCount) {
            val child = getChildAt(index)
            if (child.visibility == GONE) continue
            measureChildWithMargins(child, widthMeasureSpec, 0, heightMeasureSpec, 0)
            val lp = child.layoutParams as MarginLayoutParams
            val childWidth = child.measuredWidth + lp.leftMargin + lp.rightMargin
            val childHeight = child.measuredHeight + lp.topMargin + lp.bottomMargin

            if (lineWidth > 0 && lineWidth + horizontalSpacing + childWidth > availableWidth) {
                maxLineWidth = max(maxLineWidth, lineWidth)
                totalHeight += lineHeight + verticalSpacing
                lineWidth = childWidth
                lineHeight = childHeight
            } else {
                lineWidth = if (lineWidth == 0) childWidth else lineWidth + horizontalSpacing + childWidth
                lineHeight = max(lineHeight, childHeight)
            }
        }
        maxLineWidth = max(maxLineWidth, lineWidth)
        totalHeight += lineHeight

        val measuredWidth = when (widthMode) {
            MeasureSpec.EXACTLY -> widthSize
            MeasureSpec.AT_MOST -> maxLineWidth.coerceAtMost(widthSize)
            else -> maxLineWidth
        }
        val measuredHeight = resolveSize(totalHeight + paddingTop + paddingBottom, heightMeasureSpec)
        setMeasuredDimension(measuredWidth, measuredHeight)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val availableWidth = r - l - paddingLeft - paddingRight
        var x = paddingLeft
        var y = paddingTop
        var lineHeight = 0

        for (index in 0 until childCount) {
            val child = getChildAt(index)
            if (child.visibility == GONE) continue
            val lp = child.layoutParams as MarginLayoutParams
            val childWidth = child.measuredWidth + lp.leftMargin + lp.rightMargin
            if (x > paddingLeft && x + childWidth - paddingLeft > availableWidth) {
                x = paddingLeft
                y += lineHeight + verticalSpacing
                lineHeight = 0
            }
            val childLeft = x + lp.leftMargin
            val childTop = y + lp.topMargin
            child.layout(childLeft, childTop, childLeft + child.measuredWidth, childTop + child.measuredHeight)
            x += childWidth + horizontalSpacing
            lineHeight = max(lineHeight, child.measuredHeight + lp.topMargin + lp.bottomMargin)
        }
    }

    override fun generateDefaultLayoutParams(): LayoutParams =
        MarginLayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)

    override fun generateLayoutParams(attrs: AttributeSet?): LayoutParams =
        MarginLayoutParams(context, attrs)

    override fun checkLayoutParams(p: LayoutParams?): Boolean = p is MarginLayoutParams

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
