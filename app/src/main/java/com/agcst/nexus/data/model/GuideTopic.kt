package com.agcst.nexus.data.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.agcst.nexus.R

enum class GuideCategory(@StringRes val labelRes: Int) {
    FIRST_AID(R.string.guide_first_aid),
    DISASTER(R.string.guide_disasters),
    PREPAREDNESS(R.string.guide_preparedness),
}

data class EmergencyNumber(
    @StringRes val labelRes: Int,
    val number: String,
)

data class GuideTopic(
    val id: String,
    val title: String,
    val category: GuideCategory,
    val summary: String,
    @DrawableRes val iconRes: Int,
    val before: List<String>,
    val during: List<String>,
    val after: List<String>,
    val numbers: List<EmergencyNumber> = emptyList(),
) {
    val searchableText: String =
        (listOf(title, summary) + before + during + after).joinToString(" ").lowercase()
}
