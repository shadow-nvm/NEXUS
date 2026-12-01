package com.agcst.nexus.ui.widget

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.core.animation.doOnEnd
import com.agcst.nexus.core.animationsEnabled
import com.agcst.nexus.core.dpf
import kotlin.math.sin

class TypingDotsView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.GRAY
        style = Paint.Style.FILL
    }
    private var phase = 0f
    private var animator: ValueAnimator? = null

    init {
        val typed = context.theme.obtainStyledAttributes(
            intArrayOf(androidx.appcompat.R.attr.colorPrimary),
        )
        paint.color = typed.getColor(0, Color.GRAY)
        typed.recycle()
    }

    fun start() {
        if (!context.animationsEnabled()) {
            phase = 0.2f
            invalidate()
            return
        }
        animator?.cancel()
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1050L
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener {
                phase = it.animatedValue as Float
                invalidate()
            }
            doOnEnd { }
            start()
        }
    }

    fun stop() {
        animator?.cancel()
        animator = null
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val radius = height * 0.14f
        val gap = radius * 3.1f
        val centerX = width / 2f
        val centerY = height / 2f
        for (index in 0..2) {
            val offset = (phase + index * 0.18f) % 1f
            val lift = (sin(offset * Math.PI * 2).toFloat()).coerceAtLeast(0f) * radius * 0.9f
            paint.alpha = (110 + 145 * (lift / (radius * 0.9f).coerceAtLeast(1f))).toInt()
            canvas.drawCircle(
                centerX + (index - 1) * gap,
                centerY - lift,
                radius,
                paint,
            )
        }
    }
}
