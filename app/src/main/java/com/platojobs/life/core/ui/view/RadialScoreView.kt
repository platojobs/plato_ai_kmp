package com.platojobs.life.core.ui.view

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.SweepGradient
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.core.content.ContextCompat
import com.platojobs.life.R
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * 自定义 View：生活指数环形评分。
 * 完整实现 onMeasure / onDraw，支持属性配置与数值动画。
 */
class RadialScoreView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var score = 4.8f
    private var maxScore = 5f
    private var label = context.getString(R.string.merchant_score_title)
    private var ringWidth = dp(10f)

    private var trackColor = ContextCompat.getColor(context, R.color.outline)
    private var ringColor = ContextCompat.getColor(context, R.color.primary)
    private var textColor = ContextCompat.getColor(context, R.color.on_surface)
    private var labelColor = ContextCompat.getColor(context, R.color.on_surface_variant)

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    private val arcRect = RectF()
    private var progress = 0f
    private var animator: ValueAnimator? = null

    init {
        attrs?.let { set ->
            val typed = context.obtainStyledAttributes(set, R.styleable.RadialScoreView)
            score = typed.getFloat(R.styleable.RadialScoreView_rsvScore, score)
            maxScore = typed.getFloat(R.styleable.RadialScoreView_rsvMaxScore, maxScore)
            typed.getString(R.styleable.RadialScoreView_rsvLabel)?.let { label = it }
            ringWidth = typed.getDimension(R.styleable.RadialScoreView_rsvRingWidth, ringWidth)
            trackColor = typed.getColor(R.styleable.RadialScoreView_rsvTrackColor, trackColor)
            ringColor = typed.getColor(R.styleable.RadialScoreView_rsvRingColor, ringColor)
            textColor = typed.getColor(R.styleable.RadialScoreView_rsvTextColor, textColor)
            typed.recycle()
        }
        trackPaint.color = trackColor
        trackPaint.strokeWidth = ringWidth
        ringPaint.strokeWidth = ringWidth
        ringPaint.color = ringColor
        scorePaint.color = textColor
        labelPaint.color = labelColor
        labelPaint.textSize = sp(11f)
        dotPaint.color = ringColor
        progress = (score / maxScore).coerceIn(0f, 1f)
    }

    fun setScore(value: Float, animate: Boolean = true) {
        val target = (value / maxScore).coerceIn(0f, 1f)
        animator?.cancel()
        if (!animate || !isAttachedToWindow) {
            progress = target
            invalidate()
            return
        }
        animator = ValueAnimator.ofFloat(progress, target).apply {
            duration = 780L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                progress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    fun setScoreValue(value: Float) {
        score = value
        setScore(value, animate = true)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        setScore(score, animate = true)
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        animator = null
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val defaultSize = dp(148f).toInt()
        val desiredWidth = defaultSize + paddingLeft + paddingRight
        val desiredHeight = defaultSize + paddingTop + paddingBottom
        val width = resolveSize(desiredWidth, widthMeasureSpec)
        val height = resolveSize(desiredHeight, heightMeasureSpec)
        val size = min(width, height)
        setMeasuredDimension(
            if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED) size else width,
            if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.UNSPECIFIED) size else height
        )
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val size = min(w - paddingLeft - paddingRight, h - paddingTop - paddingBottom).toFloat()
        val radius = (size - ringWidth) / 2f
        val cx = paddingLeft + (w - paddingLeft - paddingRight) / 2f
        val cy = paddingTop + (h - paddingTop - paddingBottom) / 2f
        arcRect.set(cx - radius, cy - radius, cx + radius, cy + radius)
        scorePaint.textSize = size * 0.24f
        ringPaint.shader = SweepGradient(
            cx,
            cy,
            intArrayOf(ringColor, ContextCompat.getColor(context, R.color.gold), ringColor),
            floatArrayOf(0f, 0.55f, 1f)
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (arcRect.isEmpty) return
        val startAngle = 135f
        val fullSweep = 270f
        canvas.drawArc(arcRect, startAngle, fullSweep, false, trackPaint)
        val sweep = fullSweep * progress
        if (sweep > 0.5f) {
            canvas.drawArc(arcRect, startAngle, sweep, false, ringPaint)
            val endAngle = Math.toRadians((startAngle + sweep).toDouble())
            val cx = arcRect.centerX()
            val cy = arcRect.centerY()
            val radius = arcRect.width() / 2f
            canvas.drawCircle(
                cx + radius * cos(endAngle).toFloat(),
                cy + radius * sin(endAngle).toFloat(),
                ringWidth * 0.62f,
                dotPaint
            )
        }

        val cx = arcRect.centerX()
        val cy = arcRect.centerY()
        val displayed = (progress * maxScore * 10).toInt() / 10f
        val scoreText = String.format("%.1f", displayed)
        val scoreBaseline = cy - (labelPaint.textSize * 0.1f)
        canvas.drawText(scoreText, cx, scoreBaseline, scorePaint)

        val labelBaseline = cy + scorePaint.textSize * 0.78f
        canvas.drawText(label, cx, labelBaseline, labelPaint)
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density

    private fun sp(value: Float): Float = value * resources.displayMetrics.scaledDensity
}
