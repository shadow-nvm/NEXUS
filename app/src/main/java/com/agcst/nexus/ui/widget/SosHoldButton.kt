package com.agcst.nexus.ui.widget

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.SystemClock
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import com.agcst.nexus.R
import com.agcst.nexus.core.animationsEnabled
import com.agcst.nexus.core.dpf
import com.agcst.nexus.core.vibrate
import kotlin.math.ceil
import kotlin.math.min

/**
 * The core SOS interaction: press and hold for three seconds. Releasing early animates the
 * progress away and cancels the alert. Rings pulse continuously while armed.
 */
class SosHoldButton @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    var onTriggered: (() -> Unit)? = null
    var onHoldStarted: (() -> Unit)? = null
    var onCancelled: (() -> Unit)? = null

    private val holdDurationMs = 3000L
    private val mainPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = context.dpf(1.5f)
        color = Color.parseColor("#66FFFFFF")
    }
    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = context.dpf(7f)
        strokeCap = Paint.Cap.ROUND
        color = Color.WHITE
    }
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        color = Color.WHITE
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        color = Color.parseColor("#E6FFFFFF")
    }
    private val arcRect = RectF()

    private var holding = false
    private var triggered = false
    private var holdStartedAt = 0L
    private var progress = 0f
    private var pulsePhase = 0f
    private var pulseAnimator: ValueAnimator? = null
    private var settleAnimator: ValueAnimator? = null

    init {
        isClickable = true
        isFocusable = true
        contentDescription = context.getString(R.string.sos_hold_hint)
        setOnTouchListener { _, _ -> false }
    }

    fun reset() {
        removeCallbacks(tick)
        settleAnimator?.cancel()
        holding = false
        triggered = false
        progress = 0f
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startPulse()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(tick)
        holding = false
        triggered = false
        progress = 0f
        pulseAnimator?.cancel()
        settleAnimator?.cancel()
        super.onDetachedFromWindow()
    }

    private fun startPulse() {
        if (!context.animationsEnabled()) {
            pulsePhase = 0.2f
            invalidate()
            return
        }
        pulseAnimator?.cancel()
        pulseAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1900L
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener {
                pulsePhase = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val radius = min(w, h) / 2f
        val inset = context.dpf(10f)
        arcRect.set(
            radius - min(w, h) / 2f + inset,
            radius - min(w, h) / 2f + inset,
            radius + min(w, h) / 2f - inset,
            radius + min(w, h) / 2f - inset,
        )
        mainPaint.shader = RadialGradient(
            w / 2f,
            h * 0.38f,
            radius * 1.2f,
            intArrayOf(
                Color.parseColor("#FF5A4E"),
                Color.parseColor("#D32F2F"),
                Color.parseColor("#8E0000"),
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val radius = min(width, height) / 2f

        // Expanding pulse rings behind the button.
        if (context.animationsEnabled()) {
            for (offset in listOf(0f, 0.5f)) {
                val phase = (pulsePhase + offset) % 1f
                ringPaint.alpha = ((1f - phase) * 70).toInt()
                canvas.drawCircle(cx, cy, radius * (0.94f + 0.22f * phase), ringPaint)
            }
        }

        mainPaint.alpha = if (isEnabled) 255 else 110
        canvas.drawCircle(cx, cy, radius * 0.86f, mainPaint)
        // The pulse loop above leaves this paint mostly transparent; reset it so the rim of
        // the button stays visible instead of fading out with the rings.
        ringPaint.alpha = 96
        canvas.drawCircle(cx, cy, radius * 0.86f, ringPaint)

        if (progress > 0f) {
            progressPaint.alpha = 255
            canvas.drawArc(arcRect, -90f, 360f * progress, false, progressPaint)
        }

        val titleSize = radius * 0.38f
        titlePaint.textSize = titleSize
        labelPaint.textSize = radius * 0.105f

        if (holding || progress > 0.01f) {
            val remaining = ceil(((holdDurationMs * (1f - progress)) / 1000f).toDouble())
                .toInt().coerceAtLeast(1)
            canvas.drawText(remaining.toString(), cx, cy + titleSize * 0.34f, titlePaint)
            canvas.drawText(
                if (remaining <= 1) "SENDING" else "RELEASE TO CANCEL",
                cx,
                cy + radius * 0.34f,
                labelPaint,
            )
        } else {
            canvas.drawText("SOS", cx, cy + titleSize * 0.34f, titlePaint)
            canvas.drawText(
                context.getString(R.string.sos_hold_label),
                cx,
                cy + radius * 0.34f,
                labelPaint,
            )
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isEnabled) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                // A retry during the release animation must not fight the new hold.
                settleAnimator?.cancel()
                holding = true
                triggered = false
                holdStartedAt = SystemClock.elapsedRealtime()
                animate().scaleX(0.97f).scaleY(0.97f).setDuration(110L).start()
                context.vibrate(longArrayOf(0, 30))
                onHoldStarted?.invoke()
                postOnAnimation(tick)
                invalidate()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val margin = 32f
                if (event.x < -margin || event.y < -margin ||
                    event.x > width + margin || event.y > height + margin
                ) {
                    cancelHold()
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                if (!triggered) {
                    cancelHold()
                    onCancelled?.invoke()
                }
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                if (!triggered) cancelHold()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private val tick = object : Runnable {
        override fun run() {
            if (!holding) return
            val elapsed = SystemClock.elapsedRealtime() - holdStartedAt
            progress = (elapsed.toFloat() / holdDurationMs).coerceIn(0f, 1f)
            invalidate()
            if (progress >= 1f) {
                triggered = true
                holding = false
                context.vibrate(longArrayOf(0, 60, 40, 60, 40, 180))
                animate().scaleX(1f).scaleY(1f).setDuration(120L).start()
                performClick()
                onTriggered?.invoke()
            } else {
                postOnAnimation(this)
            }
        }
    }

    private fun cancelHold() {
        if (!holding) return
        holding = false
        triggered = false
        animate().scaleX(1f).scaleY(1f).setDuration(120L).start()
        if (!context.animationsEnabled()) {
            progress = 0f
            invalidate()
            return
        }
        settleAnimator?.cancel()
        settleAnimator = ValueAnimator.ofFloat(progress, 0f).apply {
            duration = 260L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                progress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    /** Accessibility services activate the control directly with a click. */
    override fun performClick(): Boolean {
        super.performClick()
        if (isEnabled && !triggered) {
            triggered = true
            progress = 1f
            invalidate()
            onTriggered?.invoke()
        }
        return true
    }
}
