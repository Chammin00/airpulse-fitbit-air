package com.airpulse.fitbit.widget

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.airpulse.fitbit.MainActivity
import com.airpulse.fitbit.data.ComputedScores
import com.airpulse.fitbit.data.TelemetrySnapshot

object TelemetryNotificationManager {
    private const val CHANNEL_ID = "airpulse_lockscreen_pill"
    private const val NOTIFICATION_ID = 7001

    fun showOrUpdate(context: Context, snapshot: TelemetrySnapshot, scores: ComputedScores) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "AirPulse Live Telemetry Pill",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Silent lock-screen summary of Fitbit Air recovery, battery, and vitals."
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }

        val openIntent = Intent(context, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            context, 200, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "REC ${scores.recoveryScore}% (${scores.autonomic.call.badge}) • BAT ${scores.bioBattery}%"
        val body = "HRV ${snapshot.hrvMs}ms • RHR ${snapshot.restingHr} • HR ${snapshot.currentHr} • Strain ${"%.1f".format(scores.strainScore)} • Bed ${scores.circadian.optimalBedtime}"

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setOngoing(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pending)
            .build()

        runCatching { nm.notify(NOTIFICATION_ID, notif) }
    }

    fun dismiss(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(NOTIFICATION_ID)
    }
}
