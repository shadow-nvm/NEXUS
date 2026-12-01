package com.agcst.nexus.core

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.agcst.nexus.MainActivity
import com.agcst.nexus.R
import com.agcst.nexus.data.model.HazardAlert
import kotlin.math.roundToInt

object HazardNotifications {

    const val CHANNEL_ID = "nexus_hazard_alerts"
    private const val NOTIFICATION_ID = 4201

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.channel_hazard_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.channel_hazard_desc)
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun cancel(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }

    fun show(context: Context, alerts: List<HazardAlert>, userName: String) {
        if (alerts.isEmpty()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val top = alerts.take(4)
        val title = context.resources.getQuantityString(
            R.plurals.hazard_notification_title,
            alerts.size,
            alerts.size,
        )
        val body = top.joinToString("\n") { alert ->
            val distance = alert.distanceKm.roundToInt().coerceAtLeast(0)
            "• ${alert.severityLabel} · $distance km · ${alert.title}"
        }

        val launch = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pending = PendingIntent.getActivity(
            context,
            4201,
            launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_alerts)
            .setContentTitle(title)
            .setContentText(top.first().title)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setSubText(
                if (userName.isBlank()) {
                    context.getString(R.string.channel_hazard_name)
                } else {
                    context.getString(R.string.hazard_notification_for, userName)
                },
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }
}
