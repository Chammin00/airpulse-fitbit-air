package com.airpulse.fitbit.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.airpulse.fitbit.MainActivity
import com.airpulse.fitbit.R
import com.airpulse.fitbit.data.ConfigRepository
import com.airpulse.fitbit.data.HealthConnectManager
import com.airpulse.fitbit.data.ScoringEngine
import com.airpulse.fitbit.data.WidgetCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

const val ACTION_REFRESH_WIDGETS = "com.airpulse.fitbit.ACTION_REFRESH_WIDGETS"

object AirPulseWidgetUpdater {

    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val cache = ConfigRepository(context).loadWidgetCache()

        val cmdIds = manager.getAppWidgetIds(ComponentName(context, AirPulseCommandWidgetProvider::class.java))
        for (id in cmdIds) {
            manager.updateAppWidget(id, buildCommandViews(context, cache))
        }

        val compactIds = manager.getAppWidgetIds(ComponentName(context, AirPulseCompactWidgetProvider::class.java))
        for (id in compactIds) {
            manager.updateAppWidget(id, buildCompactViews(context, cache))
        }
    }

    private fun openAppPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context, 100, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun refreshPendingIntent(context: Context, receiverClass: Class<*>): PendingIntent {
        val intent = Intent(context, receiverClass).apply {
            action = ACTION_REFRESH_WIDGETS
        }
        return PendingIntent.getBroadcast(
            context, receiverClass.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun formatSleep(mins: Int): String {
        val h = mins / 60
        val m = mins % 60
        return if (h > 0) "${h}h ${m}m" else "${m}m"
    }

    fun buildCommandViews(context: Context, cache: WidgetCache): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_command_4x2)
        val deltaPrefix = if (cache.hrvDeltaMs >= 0) "+${cache.hrvDeltaMs}" else "${cache.hrvDeltaMs}"

        views.setTextViewText(R.id.w_autonomic_badge, cache.autonomicBadge)
        views.setTextViewText(R.id.w_sync_status, if (cache.isDemo) "DEMO" else cache.syncedLabel)
        views.setTextViewText(R.id.w_recovery_val, "${cache.recoveryScore}%")
        views.setTextViewText(R.id.w_recovery_tier, cache.recoveryTier)
        views.setTextViewText(R.id.w_battery_val, "${cache.bioBattery}%")
        views.setProgressBar(R.id.w_battery_bar, 100, cache.bioBattery.coerceIn(0, 100), false)
        views.setTextViewText(R.id.w_strain_val, "%.1f / %.0f".format(cache.strainScore, cache.strainTarget))
        views.setProgressBar(R.id.w_strain_bar, 210, (cache.strainScore * 10).roundToInt().coerceIn(0, 210), false)
        views.setTextViewText(R.id.w_sleep_val, formatSleep(cache.sleepMinutes))
        views.setTextViewText(R.id.w_sleep_eff, "${cache.sleepEfficiency}% eff.")
        views.setTextViewText(R.id.w_hrv_val, "${cache.hrvMs}ms $deltaPrefix")
        views.setTextViewText(R.id.w_rhr_val, "${cache.restingHr} / ${cache.currentHr}")
        views.setTextViewText(R.id.w_spo2_val, if (cache.spo2Percent > 0) "%.1f%%".format(cache.spo2Percent) else "--")
        views.setTextViewText(R.id.w_steps_val, "%,d".format(cache.steps))

        views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context))
        views.setOnClickPendingIntent(R.id.w_refresh_btn, refreshPendingIntent(context, AirPulseCommandWidgetProvider::class.java))
        return views
    }

    fun buildCompactViews(context: Context, cache: WidgetCache): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_compact_2x2)

        views.setTextViewText(R.id.wc_badge, cache.autonomicBadge)
        views.setTextViewText(R.id.wc_sync, if (cache.isDemo) "DEMO" else "LIVE")
        views.setTextViewText(R.id.wc_recovery_val, "${cache.recoveryScore}%")
        views.setTextViewText(R.id.wc_battery_val, "BAT ${cache.bioBattery}%")
        views.setTextViewText(R.id.wc_hrv, "${cache.hrvMs}ms")
        views.setTextViewText(R.id.wc_rhr, "${cache.restingHr} bpm")
        views.setTextViewText(R.id.wc_strain, "%.1f".format(cache.strainScore))
        views.setTextViewText(R.id.wc_sleep, formatSleep(cache.sleepMinutes))

        views.setOnClickPendingIntent(R.id.widget_compact_root, openAppPendingIntent(context))
        views.setOnClickPendingIntent(R.id.wc_refresh_btn, refreshPendingIntent(context, AirPulseCompactWidgetProvider::class.java))
        return views
    }

    fun handleBackgroundRefresh(context: Context, pendingResult: BroadcastReceiverPending) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = ConfigRepository(context)
                val cfg = repo.load()
                if (!cfg.useDemoMode) {
                    val hc = HealthConnectManager(context)
                    if (hc.hasAllPermissions()) {
                        val snap = hc.readTelemetrySnapshot()
                        if (snap != null) {
                            val scores = ScoringEngine.compute(snap, cfg)
                            repo.saveWidgetCache(ScoringEngine.toWidgetCache(snap, cfg, scores))
                            StepMilestoneEngine.evaluateAndNotify(context, snap.steps, cfg)
                            if (cfg.lockScreenPillEnabled) {
                                TelemetryNotificationManager.showOrUpdate(context, snap, scores)
                            }
                        }
                    }
                }
                updateAll(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

interface BroadcastReceiverPending {
    fun finish()
}

class AirPulseCommandWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        AirPulseWidgetUpdater.updateAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGETS) {
            val pr = goAsync()
            AirPulseWidgetUpdater.handleBackgroundRefresh(context, object : BroadcastReceiverPending {
                override fun finish() = pr.finish()
            })
        }
    }
}

class AirPulseCompactWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        AirPulseWidgetUpdater.updateAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGETS) {
            val pr = goAsync()
            AirPulseWidgetUpdater.handleBackgroundRefresh(context, object : BroadcastReceiverPending {
                override fun finish() = pr.finish()
            })
        }
    }
}
