package com.agcst.nexus.core

import android.content.res.Configuration
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment

/**
 * Applies status-bar and cutout insets to a fragment root while preserving its XML padding.
 * Top-level tabs skip the bottom inset because the bottom navigation already consumes it.
 */
fun Fragment.applySystemBars(
    root: View,
    applyBottomInset: Boolean = true,
    lightStatusBar: Boolean = true,
) {
    ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
        )
        val bottom = if (applyBottomInset) bars.bottom else 0
        view.setPadding(bars.left, bars.top, bars.right, bottom)
        insets
    }

    val dark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
    val window = requireActivity().window
    WindowCompat.getInsetsController(window, root).apply {
        isAppearanceLightStatusBars = lightStatusBar && !dark
        isAppearanceLightNavigationBars = !dark
    }
}
