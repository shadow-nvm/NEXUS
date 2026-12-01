package com.agcst.nexus.data.model

import android.content.Context
import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import com.agcst.nexus.R

enum class RequestPriority(
    val key: String,
    val severity: Int,
    @StringRes val labelRes: Int,
    @ColorRes val backgroundRes: Int,
    @ColorRes val foregroundRes: Int,
) {
    CRITICAL(
        "critical",
        4,
        R.string.priority_critical,
        R.color.nexus_priority_critical_bg,
        R.color.nexus_priority_critical_fg,
    ),
    HIGH(
        "high",
        3,
        R.string.priority_high,
        R.color.nexus_priority_high_bg,
        R.color.nexus_priority_high_fg,
    ),
    MEDIUM(
        "medium",
        2,
        R.string.priority_medium,
        R.color.nexus_priority_medium_bg,
        R.color.nexus_priority_medium_fg,
    ),
    LOW(
        "low",
        1,
        R.string.priority_low,
        R.color.nexus_priority_low_bg,
        R.color.nexus_priority_low_fg,
    );

    fun label(context: Context): String = context.getString(labelRes)

    companion object {
        fun fromKey(raw: String?): RequestPriority {
            if (raw.isNullOrBlank()) return MEDIUM
            val normalized = raw.trim()
            return entries.firstOrNull {
                it.key.equals(normalized, ignoreCase = true) ||
                    it.name.equals(normalized, ignoreCase = true)
            } ?: MEDIUM
        }

        fun fromLabel(context: Context, label: String?): RequestPriority =
            entries.firstOrNull {
                it.label(context).equals(label, ignoreCase = true)
            } ?: MEDIUM
    }
}
