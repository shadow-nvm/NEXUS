package com.agcst.nexus.ui.widget

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import com.agcst.nexus.R
import com.agcst.nexus.core.animationsEnabled
import com.agcst.nexus.core.dpf
import kotlin.math.min
import kotlin.math.roundToInt

/** Animated 270° readiness arc with a spring-free, reduced-motion-aware sweep. */
class ReadinessGaugeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = context.dpf(11f)
        strokeCap = Paint.Cap.ROUND
        color = themeColor(com.google.android.material.R.attr.colorSurfaceVariant)
    }
    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = context.dpf(11f)
        strokeCap = Paint.Cap.ROUND
        color = context.getColor(R.color.nexus_primary)
    }
    private val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        textSize = context.dpf(30f)
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        textSize = context.dpf(9f)
        letterSpacing = 0.12f
    }
    private val arcRect = RectF()
    private var score = 0
    private var animatedScore = 0f
    private var animator: ValueAnimator? = null

    private val startAngle = 135f
    private val sweepAngle = 270f

    init {
        trackPaint.color = themeColor(com.google.android.material.R.attr.colorSurfaceVariant)
        scorePaint.color = themeColor(com.google.android.material.R.attr.colorOnSurface)
        labelPaint.color = themeColor(com.google.android.material.R.attr.colorOnSurfaceVariant)
        contentDescription = context.getString(R.string.readiness_label)
    }

    fun setScore(value: Int, animate: Boolean = true) {
        val target = value.coerceIn(0, 100)
        if (!animate || !context.animationsEnabled()) {
            animator?.cancel()
            score = target
            animatedScore = target.toFloat()
            updateDescription()
            invalidate()
            return
        }
        // Home re-renders on every Firestore/network event. Do not restart a running sweep
        // toward the same target, or the gauge can keep stuttering and never settle.
        if (target == score) {
            updateDescription()
            if (animator?.isRunning != true) {
                animatedScore = target.toFloat()
                invalidate()
            }
            return
        }
        animator?.cancel()
        animator = ValueAnimator.ofFloat(animatedScore, target.toFloat()).apply {
            duration = 900L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                animatedScore = it.animatedValue as Float
                invalidate()
            }
            start()
        }
        score = target
        updateDescription()
    }

    private fun updateDescription() {
        contentDescription = context.getString(R.string.readiness_label) + ": " + score + "%"
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val inset = context.dpf(9f)
        arcRect.set(inset, inset, w - inset, h - inset)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val diameter = min(width, height).toFloat()
        val centerX = width / 2f
        val centerY = height / 2f

        canvas.drawArc(arcRect, startAngle, sweepAngle, false, trackPaint)
        canvas.drawArc(
            arcRect,
            startAngle,
            sweepAngle * (animatedScore / 100f),
            false,
            progressPaint,
        )

        scorePaint.textSize = diameter * 0.26f
        labelPaint.textSize = diameter * 0.082f
        val scoreY = centerY + scorePaint.textSize * 0.22f
        canvas.drawText(animatedScore.roundToInt().toString(), centerX, scoreY, scorePaint)
        canvas.drawText(
            context.getString(R.string.readiness_label).uppercase(),
            centerX,
            centerY + diameter * 0.22f,
            labelPaint,
        )
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        super.onDetachedFromWindow()
    }

    private fun themeColor(attr: Int): Int {
        val typed = context.theme.obtainStyledAttributes(intArrayOf(attr))
        return try {
            typed.getColor(0, Color.GRAY)
        } finally {
            typed.recycle()
        }
    }
}
