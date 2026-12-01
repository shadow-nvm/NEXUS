package com.agcst.nexus.data.model

import org.json.JSONArray
import org.json.JSONObject

/**
 * An official hazard alert pulled from a public feed (GDACS or USGS). Kept separate from
 * community [SupportRequest] alerts so the two sources never get mixed up.
 */
data class HazardAlert(
    val id: String,
    val title: String,
    val source: String,
    val severityLabel: String,
    val severityRank: Int,
    val latitude: Double,
    val longitude: Double,
    val distanceKm: Double = 0.0,
    val occurredAt: Long = 0L,
    val url: String = "",
    val country: String = "",
) {

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("source", source)
        put("severityLabel", severityLabel)
        put("severityRank", severityRank)
        put("latitude", latitude)
        put("longitude", longitude)
        put("distanceKm", distanceKm)
        put("occurredAt", occurredAt)
        put("url", url)
        put("country", country)
    }

    companion object {
        fun encode(alerts: List<HazardAlert>): String {
            val array = JSONArray()
            alerts.forEach { array.put(it.toJson()) }
            return array.toString()
        }

        fun decode(raw: String?): List<HazardAlert> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(raw)
                buildList {
                    for (index in 0 until array.length()) {
                        val item = array.optJSONObject(index) ?: continue
                        val id = item.optString("id")
                        if (id.isBlank()) continue
                        add(
                            HazardAlert(
                                id = id,
                                title = item.optString("title"),
                                source = item.optString("source"),
                                severityLabel = item.optString("severityLabel"),
                                severityRank = item.optInt("severityRank", 0),
                                latitude = item.optDouble("latitude", 0.0),
                                longitude = item.optDouble("longitude", 0.0),
                                distanceKm = item.optDouble("distanceKm", 0.0),
                                occurredAt = item.optLong("occurredAt", 0L),
                                url = item.optString("url"),
                                country = item.optString("country"),
                            ),
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}
