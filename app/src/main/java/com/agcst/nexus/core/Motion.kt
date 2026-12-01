package com.agcst.nexus.core

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.RecyclerView
import com.agcst.nexus.R

/** Respect the user's "remove animations" accessibility setting. */
fun Context.animationsEnabled(): Boolean = try {
    Settings.Global.getFloat(
        contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    ) > 0f
} catch (_: Exception) {
    true
}

/**
 * A light Apple/One UI style press response for clickable glass tiles. It only scales the
 * view and never consumes touch events, so ripples, clicks and RecyclerView scrolling keep
 * working exactly as before.
 */
@SuppressLint("ClickableViewAccessibility")
fun View.applyPressScale(pressedScale: Float = 0.965f) {
    if (!context.animationsEnabled()) return
    if (getTag(R.id.press_scale_tag) != null) return
    setTag(R.id.press_scale_tag, true)
    setOnTouchListener { view, event ->
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                view.animate().cancel()
                view.animate()
                    .scaleX(pressedScale)
                    .scaleY(pressedScale)
                    .setDuration(100L)
                    .setInterpolator(DecelerateInterpolator())
                    .start()
            }

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL,
            -> {
                view.animate().cancel()
                view.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(240L)
                    .setInterpolator(OvershootInterpolator(1.1f))
                    .start()
            }
        }
        false
    }
}

/** Gives every RecyclerView a consistent, slightly softer list animation. */
fun RecyclerView.tuneItemAnimations() {
    (itemAnimator as? DefaultItemAnimator)?.apply {
        addDuration = 220L
        removeDuration = 160L
        moveDuration = 240L
        changeDuration = 180L
    }
}
