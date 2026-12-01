package com.agcst.nexus.data.model

import com.google.firebase.Timestamp
import java.util.Date

/**
 * Mirrors `support_requests/{id}` documents from v1. Parsing is tolerant so alerts created by
 * either version (and slight key/casing differences) remain readable.
 */
data class SupportRequest(
    val id: String,
    val title: String,
    val details: String,
    val module: EmergencyModule,
    val priority: RequestPriority,
    val status: RequestStatus,
    val location: String,
    val contact: String,
    val createdByUid: String,
    val createdByName: String,
    val createdAt: Long,
    val reportCount: Int,
    val reportedBy: List<String>,
) {
    fun toMap(includeId: Boolean = true): Map<String, Any> = buildMap {
        if (includeId) put("id", id)
        put("title", title)
        put("details", details)
        put("module", module.name)
        put("priority", priority.name)
        put("status", status.name)
        put("location", location)
        put("contact", contact)
        put("createdByUid", createdByUid)
        put("createdByName", createdByName)
        put("createdAt", createdAt)
        put("reportCount", reportCount)
        put("reportedBy", reportedBy)
    }

    fun isReportedBy(uid: String?): Boolean = uid != null && reportedBy.contains(uid)

    companion object {
        fun fromMap(id: String, map: Map<String, Any?>): SupportRequest {
            val createdAt = when (val raw = map["createdAt"]) {
                is Long -> raw
                is Double -> raw.toLong()
                is Number -> raw.toLong()
                is Timestamp -> raw.toDate().time
                is Date -> raw.time
                else -> 0L
            }
            val reportedBy = (map["reportedBy"] as? List<*>)
                ?.mapNotNull { it as? String }
                .orEmpty()
            return SupportRequest(
                id = (map["id"] as? String)?.takeIf { it.isNotBlank() } ?: id,
                title = (map["title"] as? String).orEmpty().ifBlank { "SOS" },
                details = (map["details"] as? String).orEmpty(),
                module = EmergencyModule.fromKey(map["module"] as? String),
                priority = RequestPriority.fromKey(map["priority"] as? String),
                status = RequestStatus.fromKey(map["status"] as? String),
                location = (map["location"] as? String).orEmpty(),
                contact = (map["contact"] as? String).orEmpty(),
                createdByUid = (map["createdByUid"] as? String).orEmpty(),
                createdByName = (map["createdByName"] as? String).orEmpty(),
                createdAt = createdAt,
                reportCount = (map["reportCount"] as? Number)?.toInt() ?: 0,
                reportedBy = reportedBy,
            )
        }
    }
}
