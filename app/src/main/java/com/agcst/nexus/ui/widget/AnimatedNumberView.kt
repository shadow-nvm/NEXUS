package com.agcst.nexus.ui.widget

import android.animation.ValueAnimator
import android.content.Context
import android.util.AttributeSet
import android.view.animation.DecelerateInterpolator
import androidx.appcompat.widget.AppCompatTextView
import com.agcst.nexus.core.animationsEnabled
import java.text.NumberFormat

/** A TextView that counts up to a value instead of snapping. */
class AnimatedNumberView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.textViewStyle,
) : AppCompatTextView(context, attrs, defStyleAttr) {

    private var current = 0f
    private var target = 0
    private var animator: ValueAnimator? = null
    private val formatter = NumberFormat.getIntegerInstance()

    fun setValue(value: Int, animate: Boolean = true) {
        if (!animate || !context.animationsEnabled()) {
            animator?.cancel()
            current = value.toFloat()
            target = value
            text = formatter.format(value)
            return
        }
        // Avoid restarting the count-up on every state emission with the same number.
        if (value == target) {
            if (animator?.isRunning != true) {
                current = value.toFloat()
                text = formatter.format(value)
            }
            return
        }
        animator?.cancel()
        target = value
        animator = ValueAnimator.ofFloat(current, value.toFloat()).apply {
            duration = 620L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                current = it.animatedValue as Float
                text = formatter.format(current.toInt())
            }
            start()
        }
    }

    fun clear() {
        animator?.cancel()
        current = 0f
        target = 0
        text = formatter.format(0)
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        super.onDetachedFromWindow()
    }
}
