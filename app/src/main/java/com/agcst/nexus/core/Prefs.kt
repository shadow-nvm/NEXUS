package com.agcst.nexus.core

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Small synchronous preference store. Kept deliberately simple so the app can apply the
 * theme before the first frame and read guide progress without a database round trip.
 */
class Prefs(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    var themeMode: Int
        get() {
            // Migrate the v1 boolean setting.
            if (prefs.contains(KEY_THEME_MODE)) return prefs.getInt(KEY_THEME_MODE, THEME_SYSTEM)
            return if (prefs.getBoolean(KEY_LEGACY_DARK, false)) THEME_DARK else THEME_SYSTEM
        }
        set(value) = prefs.edit { putInt(KEY_THEME_MODE, value) }

    var rememberMe: Boolean
        get() = prefs.getBoolean(KEY_REMEMBER_ME, true)
        set(value) = prefs.edit { putBoolean(KEY_REMEMBER_ME, value) }

    var notificationsEnabled: Boolean
        get() = prefs.getBoolean(KEY_NOTIFICATIONS, true)
        set(value) = prefs.edit { putBoolean(KEY_NOTIFICATIONS, value) }

    /** Off by default: shaking is a convenience, never an accidental trigger. */
    var shakeToSosEnabled: Boolean
        get() = prefs.getBoolean(KEY_SHAKE_SOS, false)
        set(value) = prefs.edit { putBoolean(KEY_SHAKE_SOS, value) }

    var hazardCacheJson: String?
        get() = prefs.getString(KEY_HAZARD_CACHE, null)
        set(value) = prefs.edit { putString(KEY_HAZARD_CACHE, value) }

    var hazardCacheAt: Long
        get() = prefs.getLong(KEY_HAZARD_CACHE_AT, 0L)
        set(value) = prefs.edit { putLong(KEY_HAZARD_CACHE_AT, value) }

    val seenHazardIds: Set<String>
        get() = prefs.getStringSet(KEY_SEEN_HAZARDS, emptySet())?.toSet().orEmpty()

    fun setSeenHazardIds(ids: Collection<String>) {
        prefs.edit { putStringSet(KEY_SEEN_HAZARDS, ids.toSet()) }
    }

    var emergencyRadiusKm: Int
        get() = prefs.getInt(KEY_RADIUS, DEFAULT_RADIUS_KM).coerceIn(MIN_RADIUS_KM, MAX_RADIUS_KM)
        set(value) = prefs.edit {
            putInt(KEY_RADIUS, value.coerceIn(MIN_RADIUS_KM, MAX_RADIUS_KM))
        }

    var lastLocationLabel: String?
        get() = prefs.getString(KEY_LAST_LOCATION, null)
        set(value) = prefs.edit { putString(KEY_LAST_LOCATION, value) }

    /** Saves a new watched area and invalidates any list cached for the previous area. */
    fun saveArea(label: String, latitude: Double, longitude: Double) {
        prefs.edit {
            putString(KEY_LAST_LOCATION, label)
            putFloat(KEY_LATITUDE, latitude.toFloat())
            putFloat(KEY_LONGITUDE, longitude.toFloat())
            remove(KEY_HAZARD_CACHE)
            remove(KEY_HAZARD_CACHE_AT)
        }
    }

    var lastLatitude: Float?
        get() = if (prefs.contains(KEY_LATITUDE)) prefs.getFloat(KEY_LATITUDE, 0f) else null
        set(value) = prefs.edit {
            if (value == null) {
                remove(KEY_LATITUDE)
            } else {
                putFloat(KEY_LATITUDE, value)
            }
        }

    var lastLongitude: Float?
        get() = if (prefs.contains(KEY_LONGITUDE)) prefs.getFloat(KEY_LONGITUDE, 0f) else null
        set(value) = prefs.edit {
            if (value == null) {
                remove(KEY_LONGITUDE)
            } else {
                putFloat(KEY_LONGITUDE, value)
            }
        }

    fun readGuides(): Set<String> =
        prefs.getStringSet(KEY_READ_GUIDES, emptySet())?.toSet().orEmpty()

    fun isGuideRead(id: String): Boolean = readGuides().contains(id)

    fun markGuideRead(id: String): Boolean {
        val current = readGuides()
        if (current.contains(id)) return false
        prefs.edit { putStringSet(KEY_READ_GUIDES, current + id) }
        return true
    }

    fun clearGuideProgress() = prefs.edit { remove(KEY_READ_GUIDES) }

    fun clearSessionPreferences() = prefs.edit {
        remove(KEY_READ_GUIDES)
        remove(KEY_LAST_LOCATION)
        remove(KEY_LATITUDE)
        remove(KEY_LONGITUDE)
        remove(KEY_HAZARD_CACHE)
        remove(KEY_HAZARD_CACHE_AT)
        remove(KEY_SEEN_HAZARDS)
    }

    companion object {
        private const val NAME = "nexus_prefs"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_LEGACY_DARK = "dark_mode"
        const val KEY_REMEMBER_ME = "remember_me"
        const val KEY_NOTIFICATIONS = "notifications_enabled"
        const val KEY_SHAKE_SOS = "shake_to_sos_enabled"
        const val KEY_HAZARD_CACHE = "hazard_cache_json"
        const val KEY_HAZARD_CACHE_AT = "hazard_cache_at"
        const val KEY_SEEN_HAZARDS = "seen_hazard_ids"
        const val KEY_RADIUS = "emergency_radius_km"
        const val KEY_READ_GUIDES = "read_guides"
        const val KEY_LAST_LOCATION = "last_location_label"
        const val KEY_LATITUDE = "last_latitude"
        const val KEY_LONGITUDE = "last_longitude"

        private const val DEFAULT_RADIUS_KM = 10
        private const val MIN_RADIUS_KM = 1
        private const val MAX_RADIUS_KM = 50

        const val THEME_SYSTEM = 0
        const val THEME_LIGHT = 1
        const val THEME_DARK = 2
    }
}
