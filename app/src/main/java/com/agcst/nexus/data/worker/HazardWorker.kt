package com.agcst.nexus.data.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.agcst.nexus.core.HazardNotifications
import com.agcst.nexus.core.ServiceLocator
import com.agcst.nexus.data.model.HazardAlert
import com.google.firebase.auth.FirebaseAuth

/**
 * Checks official hazard feeds for the saved area and posts one summary notification when
 * something new and significant is nearby. Runs at most every six hours with a network
 * constraint, so it stays battery friendly.
 */
class HazardWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = ServiceLocator.prefs
        val latitude = prefs.lastLatitude ?: return Result.success()
        val longitude = prefs.lastLongitude ?: return Result.success()
        val radiusKm = prefs.emergencyRadiusKm
        val startedAt = System.currentTimeMillis()

        val alerts = runCatching {
            ServiceLocator.hazardRepository.fetchNearby(
                latitude = latitude.toDouble(),
                longitude = longitude.toDouble(),
                radiusKm = radiusKm,
            )
        }.getOrNull() ?: return Result.success()
        // The area may have changed while the feeds were loading; never cache stale results.
        if (prefs.lastLatitude != latitude ||
            prefs.lastLongitude != longitude ||
            prefs.emergencyRadiusKm != radiusKm
        ) {
            return Result.success()
        }
        // A newer cache may have been written while the feeds were loading.
        if (prefs.hazardCacheAt > startedAt) return Result.success()

        val now = System.currentTimeMillis()
        prefs.hazardCacheJson = HazardAlert.encode(alerts)
        prefs.hazardCacheAt = now

        // Include severity in the key so an escalating event can alert again.
        val seen = prefs.seenHazardIds
        val fresh = alerts
            .filter { "${it.id}@${it.severityRank}" !in seen && it.severityRank >= 1 }
            .take(4)
        prefs.setSeenHazardIds(alerts.map { "${it.id}@${it.severityRank}" })

        if (fresh.isNotEmpty() && prefs.notificationsEnabled) {
            val user = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
            val name = user?.displayName?.takeIf { it.isNotBlank() }
                ?: user?.email?.substringBefore("@").orEmpty()
            HazardNotifications.show(applicationContext, fresh, name)
        }
        return Result.success()
    }
}
