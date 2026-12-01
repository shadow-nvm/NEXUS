package com.agcst.nexus.data.model

import android.content.Context
import androidx.annotation.StringRes
import com.agcst.nexus.R

enum class UserRole(
    val key: String,
    @StringRes val labelRes: Int,
) {
    CITIZEN("citizen", R.string.role_citizen),
    VOLUNTEER("volunteer", R.string.role_volunteer),
    NGO("ngo", R.string.role_ngo),
    HOSPITAL("hospital", R.string.role_hospital),
    AUTHORITY("authority", R.string.role_authority),
    STUDENT("student", R.string.role_student),
    TEACHER("teacher", R.string.role_teacher);

    fun label(context: Context): String = context.getString(labelRes)

    companion object {
        fun fromKey(raw: String?): UserRole {
            if (raw.isNullOrBlank()) return CITIZEN
            val normalized = raw.trim().replace(" ", "_").replace("-", "_")
            return entries.firstOrNull {
                it.key.equals(normalized, ignoreCase = true) ||
                    it.name.equals(normalized, ignoreCase = true)
            } ?: CITIZEN
        }

        fun fromLabel(context: Context, label: String?): UserRole =
            entries.firstOrNull { it.label(context).equals(label, ignoreCase = true) } ?: CITIZEN

        fun labels(context: Context): List<String> = entries.map { it.label(context) }
    }
}
