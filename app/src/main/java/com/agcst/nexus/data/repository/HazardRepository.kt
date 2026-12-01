package com.agcst.nexus.data.repository

import android.util.Xml
import com.agcst.nexus.data.model.HazardAlert
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.IOException
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Reads official, key-less hazard feeds and keeps only events close to the user:
 *  - GDACS (run by the UN and the European Commission) for floods, cyclones, earthquakes,
 *    volcanoes, wildfires and droughts.
 *  - USGS for global earthquakes.
 *
 * There is no official way for a third-party Android app to inject cell-broadcast Wireless
 * Emergency Alerts, so this uses the same public feeds those systems are based on and posts
 * local notifications instead.
 */
class HazardRepository {

    suspend fun fetchNearby(
        latitude: Double,
        longitude: Double,
        radiusKm: Int,
    ): List<HazardAlert> = withContext(Dispatchers.IO) {
        // Fetch both feeds at the same time so a slow or blocked source cannot double the
        // wait. A failure of one source still leaves the other usable.
        val (gdacs, usgs) = coroutineScope {
            val gdacsRequest = async {
                runCatching { fetchGdacs() }.getOrNull()
            }
            val usgsRequest = async {
                runCatching { fetchUsgs() }.getOrNull()
            }
            gdacsRequest.await() to usgsRequest.await()
        }
        // Null means a source failed; an empty list means the source responded with no
        // events. Do not turn a total outage into "no hazards nearby".
        if (gdacs == null && usgs == null) throw IOException("Hazard feeds unavailable")

        (gdacs.orEmpty() + usgs.orEmpty())
            .filter { it.latitude != 0.0 || it.longitude != 0.0 }
            .map { alert ->
                alert.copy(
                    distanceKm = distanceKm(
                        latitude,
                        longitude,
                        alert.latitude,
                        alert.longitude,
                    ),
                )
            }
            .filter { it.distanceKm <= radiusKm.coerceAtLeast(1) }
            .distinctBy { it.id }
            .let(::deduplicateEarthquakes)
            .sortedWith(
                compareByDescending<HazardAlert> { it.severityRank }
                    .thenBy { it.distanceKm },
            )
            .take(MAX_ALERTS)
    }

    /**
     * GDACS and USGS both publish the same earthquakes. Keep the higher-severity record when
     * two sources describe an event at almost the same place and time, so the list never
     * shows the same quake twice.
     */
    private fun deduplicateEarthquakes(alerts: List<HazardAlert>): List<HazardAlert> {
        val kept = mutableListOf<HazardAlert>()
        for (alert in alerts.sortedByDescending { it.severityRank }) {
            val duplicate = kept.any { existing ->
                existing.source != alert.source &&
                    existing.severityLabel.contains("earthquake", ignoreCase = true) &&
                    alert.severityLabel.contains("earthquake", ignoreCase = true) &&
                    abs(existing.occurredAt - alert.occurredAt) <= DUPLICATE_WINDOW_MS &&
                    distanceKm(
                        existing.latitude,
                        existing.longitude,
                        alert.latitude,
                        alert.longitude,
                    ) <= DUPLICATE_DISTANCE_KM
            }
            if (!duplicate) kept += alert
        }
        return kept
    }

    private fun fetchGdacs(): List<HazardAlert>? {
        val xml = readText(GDACS_URL, "application/rss+xml, application/xml") ?: return null
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xml))

        val alerts = mutableListOf<HazardAlert>()
        var inItem = false
        var title = ""
        var link = ""
        var guid = ""
        var latitude: Double? = null
        var longitude: Double? = null
        var point = ""
        var eventType = ""
        var alertLevel = ""
        var country = ""
        var pubDate = ""

        fun resetItem() {
            title = ""
            link = ""
            guid = ""
            latitude = null
            longitude = null
            point = ""
            eventType = ""
            alertLevel = ""
            country = ""
            pubDate = ""
        }

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val name = localName(parser.name)
                    if (name == "item") {
                        resetItem()
                        inItem = true
                    } else if (inItem) {
                        when (name) {
                            "title" -> title = parser.nextText().trim()
                            "link" -> link = parser.nextText().trim()
                            "guid" -> guid = parser.nextText().trim()
                            "lat" -> latitude = parser.nextText().trim().toDoubleOrNull()
                            "long" -> longitude = parser.nextText().trim().toDoubleOrNull()
                            "point" -> point = parser.nextText().trim()
                            "eventtype" -> eventType = parser.nextText().trim()
                            "alertlevel" -> alertLevel = parser.nextText().trim()
                            "country" -> country = parser.nextText().trim()
                            "pubDate" -> pubDate = parser.nextText().trim()
                        }
                    }
                }

                XmlPullParser.END_TAG -> {
                    if (inItem && localName(parser.name) == "item") {
                        inItem = false
                        if (point.isNotBlank()) {
                            val parts = point.split(Regex("\\s+"))
                            if (latitude == null) latitude = parts.getOrNull(0)?.toDoubleOrNull()
                            if (longitude == null) longitude = parts.getOrNull(1)?.toDoubleOrNull()
                        }
                        val lat = latitude
                        val lon = longitude
                        if (title.isNotBlank() && lat != null && lon != null) {
                            val level = alertLevel.ifBlank { "Green" }
                            val type = eventType.ifBlank { "Alert" }
                            val safeLink = normalizeLink(link)
                            alerts += HazardAlert(
                                id = guid.ifBlank { "gdacs-$type-$lat-$lon-$title" },
                                title = title,
                                source = SOURCE_GDACS,
                                severityLabel = "$level ${eventLabel(type)}",
                                severityRank = when (level.lowercase(Locale.US)) {
                                    "red" -> RANK_RED
                                    "orange" -> RANK_ORANGE
                                    else -> RANK_GREEN
                                },
                                latitude = lat,
                                longitude = lon,
                                occurredAt = parseRssDate(pubDate),
                                url = safeLink,
                                country = country,
                            )
                        }
                    }
                }
            }
            event = parser.next()
        }
        return alerts
    }

    private fun fetchUsgs(): List<HazardAlert>? {
        val body = readText(USGS_URL, "application/geo+json, application/json")
            ?: return null
        val features = JSONObject(body).optJSONArray("features") ?: return null
        val alerts = mutableListOf<HazardAlert>()
        for (index in 0 until features.length()) {
            val feature = features.optJSONObject(index) ?: continue
            val properties = feature.optJSONObject("properties") ?: continue
            val coordinates = feature.optJSONObject("geometry")
                ?.optJSONArray("coordinates")
                ?: continue
            val longitude = coordinates.optDouble(0, Double.NaN)
            val latitude = coordinates.optDouble(1, Double.NaN)
            if (latitude.isNaN() || longitude.isNaN()) continue
            val magnitude = properties.optDouble("mag", Double.NaN)
            if (magnitude.isNaN()) continue
            val rank = when {
                magnitude >= 6.0 -> RANK_RED
                magnitude >= 4.5 -> RANK_ORANGE
                magnitude >= 3.0 -> RANK_GREEN
                else -> continue
            }
            val title = properties.optString("title").ifBlank {
                properties.optString("place").ifBlank { "Earthquake" }
            }
            alerts += HazardAlert(
                id = "usgs-${feature.optString("id").ifBlank {
                    "$latitude-$longitude-${properties.optLong("time", 0L)}"
                }}",
                title = title,
                source = SOURCE_USGS,
                severityLabel = String.format(Locale.US, "M%.1f earthquake", magnitude),
                severityRank = rank,
                latitude = latitude,
                longitude = longitude,
                occurredAt = properties.optLong("time", System.currentTimeMillis()),
                url = properties.optString("url"),
            )
        }
        return alerts
    }

    private fun readText(url: String, accept: String): String? {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", accept)
            setRequestProperty("User-Agent", USER_AGENT)
        }
        return try {
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    /** Upgrades GDACS' older http://www links to the host that works on mobile networks. */
    private fun normalizeLink(raw: String): String {
        val trimmed = raw.trim()
        val absolute = when {
            trimmed.isBlank() -> "https://gdacs.org"
            trimmed.startsWith("//") -> "https:$trimmed"
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.startsWith("/") -> "https://gdacs.org$trimmed"
            else -> "https://gdacs.org/$trimmed"
        }
        return absolute
            .replace("://www.gdacs.org", "://gdacs.org")
            .replace("http://gdacs.org", "https://gdacs.org")
    }

    private fun localName(raw: String?): String = raw?.substringAfter(':') ?: ""

    private fun parseRssDate(raw: String): Long {
        if (raw.isBlank()) return System.currentTimeMillis()
        val formats = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss z",
        )
        for (pattern in formats) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).parse(raw)?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return System.currentTimeMillis()
    }

    private fun eventLabel(code: String): String = when (code.uppercase(Locale.US)) {
        "EQ" -> "earthquake"
        "TC" -> "tropical cyclone"
        "FL" -> "flood"
        "VO" -> "volcano"
        "WF" -> "wildfire"
        "DR" -> "drought"
        "TS" -> "tsunami"
        else -> "hazard"
    }

    private fun distanceKm(
        fromLat: Double,
        fromLon: Double,
        toLat: Double,
        toLon: Double,
    ): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(toLat - fromLat)
        val dLon = Math.toRadians(toLon - fromLon)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(fromLat)) * cos(Math.toRadians(toLat)) *
            sin(dLon / 2) * sin(dLon / 2)
        val clamped = a.coerceIn(0.0, 1.0)
        val c = 2 * atan2(sqrt(clamped), sqrt(1 - clamped))
        return earthRadiusKm * c
    }

    companion object {
        // The `www` host is reset by some networks; the apex domain serves the same feed.
        private const val GDACS_URL = "https://gdacs.org/xml/rss.xml"
        private const val USGS_URL =
            "https://earthquake.usgs.gov/earthquakes/feed/v1.0/summary/all_day.geojson"
        private const val USER_AGENT = "NEXUS/2.1 (Android emergency preparedness app)"

        const val SOURCE_GDACS = "GDACS"
        const val SOURCE_USGS = "USGS"

        const val RANK_GREEN = 0
        const val RANK_ORANGE = 1
        const val RANK_RED = 2

        private const val MAX_ALERTS = 30
        private const val DUPLICATE_WINDOW_MS = 2 * 60 * 60 * 1000L
        private const val DUPLICATE_DISTANCE_KM = 75.0
    }
}
