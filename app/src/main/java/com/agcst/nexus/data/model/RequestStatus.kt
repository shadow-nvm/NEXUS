package com.agcst.nexus.data.model

import android.content.Context
import androidx.annotation.StringRes
import com.agcst.nexus.R

enum class RequestStatus(
    val key: String,
    @StringRes val labelRes: Int,
) {
    OPEN("open", R.string.status_open),
    IN_PROGRESS("in_progress", R.string.status_in_progress),
    RESOLVED("resolved", R.string.status_resolved);

    fun label(context: Context): String = context.getString(labelRes)

    companion object {
        fun fromKey(raw: String?): RequestStatus {
            if (raw.isNullOrBlank()) return OPEN
            val normalized = raw.trim()
            return entries.firstOrNull {
                it.key.equals(normalized, ignoreCase = true) ||
                    it.name.equals(normalized, ignoreCase = true)
            } ?: OPEN
        }
    }
}
