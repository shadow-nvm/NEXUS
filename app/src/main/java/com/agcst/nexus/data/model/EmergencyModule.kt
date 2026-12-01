package com.agcst.nexus.data.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.agcst.nexus.R

enum class EmergencyModule(
    val key: String,
    @StringRes val titleRes: Int,
    @StringRes val summaryRes: Int,
    @DrawableRes val iconRes: Int,
    val defaultPriority: RequestPriority,
) {
    SOS(
        "sos",
        R.string.sos_button,
        R.string.module_sos_summary,
        R.drawable.ic_sos,
        RequestPriority.CRITICAL,
    ),
    FIRST_AID_GUIDE(
        "first_aid_guide",
        R.string.first_aid_guide,
        R.string.module_first_aid_summary,
        R.drawable.ic_heart,
        RequestPriority.CRITICAL,
    ),
    COMMUNITY_ALERTS(
        "community_alerts",
        R.string.alerts_title,
        R.string.module_alerts_summary,
        R.drawable.ic_alerts,
        RequestPriority.HIGH,
    ),
    NEARBY_SHELTERS(
        "nearby_shelters",
        R.string.nearby_shelters,
        R.string.module_shelters_summary,
        R.drawable.ic_shelter,
        RequestPriority.HIGH,
    ),
    EMERGENCY_CONTACTS(
        "emergency_contacts",
        R.string.emergency_contacts,
        R.string.module_contacts_summary,
        R.drawable.ic_phone,
        RequestPriority.HIGH,
    ),
    AI_ASSISTANT(
        "ai_assistant",
        R.string.ai_assistant,
        R.string.module_ai_summary,
        R.drawable.ic_spark,
        RequestPriority.MEDIUM,
    ),
    DISASTER_TIPS(
        "disaster_tips",
        R.string.disaster_tips,
        R.string.module_disaster_summary,
        R.drawable.ic_shield,
        RequestPriority.MEDIUM,
    ),
    OFFLINE_GUIDE(
        "offline_guide",
        R.string.offline_guide,
        R.string.module_offline_summary,
        R.drawable.ic_guide,
        RequestPriority.MEDIUM,
    ),
    PROFILE(
        "profile",
        R.string.profile,
        R.string.module_profile_summary,
        R.drawable.ic_profile,
        RequestPriority.LOW,
    );

    companion object {
        fun fromKey(raw: String?): EmergencyModule {
            if (raw.isNullOrBlank()) return SOS
            val normalized = raw.trim()
            return entries.firstOrNull {
                it.key.equals(normalized, ignoreCase = true) ||
                    it.name.equals(normalized, ignoreCase = true)
            } ?: SOS
        }

        /** The six actions shown on the dashboard. */
        val dashboardModules: List<EmergencyModule> = listOf(
            SOS,
            FIRST_AID_GUIDE,
            COMMUNITY_ALERTS,
            NEARBY_SHELTERS,
            EMERGENCY_CONTACTS,
            AI_ASSISTANT,
        )

        /**
         * SOS always stays first. The remaining tiles are reordered for the signed-in
         * person's role so volunteers, hospitals and authorities see their most useful tool
         * first without changing what the app can do.
         */
        fun forRole(role: UserRole): List<EmergencyModule> {
            val rest = when (role) {
                UserRole.VOLUNTEER,
                UserRole.NGO,
                -> listOf(
                    COMMUNITY_ALERTS,
                    NEARBY_SHELTERS,
                    FIRST_AID_GUIDE,
                    EMERGENCY_CONTACTS,
                    AI_ASSISTANT,
                )

                UserRole.HOSPITAL -> listOf(
                    FIRST_AID_GUIDE,
                    EMERGENCY_CONTACTS,
                    NEARBY_SHELTERS,
                    COMMUNITY_ALERTS,
                    AI_ASSISTANT,
                )

                UserRole.AUTHORITY -> listOf(
                    COMMUNITY_ALERTS,
                    NEARBY_SHELTERS,
                    EMERGENCY_CONTACTS,
                    FIRST_AID_GUIDE,
                    AI_ASSISTANT,
                )

                UserRole.CITIZEN,
                UserRole.STUDENT,
                UserRole.TEACHER,
                -> dashboardModules.drop(1)
            }
            return listOf(SOS) + rest
        }
    }
}
