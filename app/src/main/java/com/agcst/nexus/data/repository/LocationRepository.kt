package com.agcst.nexus.data.repository

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

data class PlaceFix(
    val label: String,
    val latitude: Double,
    val longitude: Double,
)

class LocationRepository(private val context: Context) {

    private companion object {
        const val LOCATION_TIMEOUT_MS = 12_000L
        const val GEOCODE_TIMEOUT_MS = 5_000L
    }

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun lastLocation(): Location? {
        if (!hasPermission()) return null
        return try {
            LocationServices.getFusedLocationProviderClient(context).lastLocation.await()
        } catch (_: Throwable) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun freshLocation(): Location? {
        if (!hasPermission()) return null
        return try {
            LocationServices.getFusedLocationProviderClient(context)
                .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                .await()
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun currentPlace(): PlaceFix? {
        // Prefer a fresh fix, then fall back to the last known one. A slow reverse geocoder
        // must never discard coordinates we already have.
        val fresh = withTimeoutOrNull(LOCATION_TIMEOUT_MS) { freshLocation() }
        val location = fresh ?: lastLocation() ?: return null
        val label = withTimeoutOrNull(GEOCODE_TIMEOUT_MS) {
            labelFor(location.latitude, location.longitude)
        } ?: String.format(Locale.US, "%.4f, %.4f", location.latitude, location.longitude)
        return PlaceFix(label, location.latitude, location.longitude)
    }

    private suspend fun labelFor(latitude: Double, longitude: Double): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!Geocoder.isPresent()) return@runCatching null
                @Suppress("DEPRECATION")
                val address = Geocoder(context, Locale.getDefault())
                    .getFromLocation(latitude, longitude, 1)
                    ?.firstOrNull()
                address?.let {
                    listOfNotNull(
                        it.locality ?: it.subAdminArea,
                        it.subLocality,
                        it.adminArea,
                    ).distinct().joinToString(", ").ifBlank { null }
                }
            }.getOrNull()
        }
}
