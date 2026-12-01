package com.agcst.nexus.core

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.agcst.nexus.data.worker.HazardWorker
import java.util.concurrent.TimeUnit

/** Schedules the background check of official hazard feeds. */
object HazardScheduler {

    private const val PERIODIC_WORK = "nexus_hazard_watch_periodic"
    private const val IMMEDIATE_WORK = "nexus_hazard_watch_now"

    fun schedule(context: Context, runNow: Boolean = false) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val workManager = WorkManager.getInstance(context)
        val periodic = PeriodicWorkRequestBuilder<HazardWorker>(6, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        // The spec never changes, so keep an existing schedule instead of canceling a
        // check that may already be running when the app opens.
        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            periodic,
        )
        if (runNow) {
            val immediate = OneTimeWorkRequestBuilder<HazardWorker>()
                .setConstraints(constraints)
                .build()
            workManager.enqueueUniqueWork(IMMEDIATE_WORK, ExistingWorkPolicy.REPLACE, immediate)
        }
    }

    fun cancel(context: Context) {
        val workManager = WorkManager.getInstance(context)
        workManager.cancelUniqueWork(PERIODIC_WORK)
        workManager.cancelUniqueWork(IMMEDIATE_WORK)
    }
}
