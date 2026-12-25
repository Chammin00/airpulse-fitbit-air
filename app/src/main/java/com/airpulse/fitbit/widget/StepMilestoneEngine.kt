package com.airpulse.fitbit.widget

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.airpulse.fitbit.MainActivity
import com.airpulse.fitbit.data.ConfigRepository
import com.airpulse.fitbit.data.HealthConnectManager
import com.airpulse.fitbit.data.ScoringEngine
import com.airpulse.fitbit.data.UserConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

object StepMilestoneEngine {
    private const val CHANNEL_ID = "airpulse_step_milestones"
    private const val LIVE_CHANNEL_ID = "airpulse_live_walk_watcher"
    private const val MILESTONE_NOTIF_ID = 7100
    const val LIVE_SERVICE_NOTIF_ID = 7105
    private const val WORK_NAME = "airpulse_step_milestone_periodic"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val milestoneChannel = NotificationChannel(
                CHANNEL_ID,
                "Step Milestone Alerts (Every 300 Steps)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Buzzes when your Fitbit Air steps cross each configured milestone."
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 140, 80, 140)
            }
            val liveChannel = NotificationChannel(
                LIVE_CHANNEL_ID,
                "Live Walk Step Watcher",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Checks Fitbit Air steps every 60 seconds during active walks."
                setShowBadge(false)
            }
            nm.createNotificationChannel(milestoneChannel)
            nm.createNotificationChannel(liveChannel)
        }
    }

    fun evaluateAndNotify(
        context: Context,
        currentSteps: Long,
        config: UserConfig,
        forceTest: Boolean = false
    ) {
        if (!config.stepMilestoneEnabled && !forceTest) return
        val interval = config.stepMilestoneInterval.coerceAtLeast(100).toLong()
        val repo = ConfigRepository(context)
        val today = LocalDate.now().toString()
        val lastNotified = repo.getLastNotifiedMilestone(today)
        val currentMilestone = (currentSteps / interval) * interval

        if (forceTest) {
            val displayMilestone = if (currentMilestone > 0) currentMilestone else interval
            sendMilestoneNotification(context, displayMilestone, currentSteps, interval, config.stepGoal, isTest = true)
            return
        }

        if (currentMilestone >= interval && currentMilestone > lastNotified) {
            repo.saveLastNotifiedMilestone(today, currentMilestone)
            sendMilestoneNotification(context, currentMilestone, currentSteps, interval, config.stepGoal, isTest = false)
        }
    }

    private fun sendMilestoneNotification(
        context: Context,
        milestoneSteps: Long,
        totalSteps: Long,
        interval: Long,
        stepGoal: Int,
        isTest: Boolean
    ) {
        ensureChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context, 210, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pctGoal = ((totalSteps.toFloat() / stepGoal.coerceAtLeast(1)) * 100f).roundToInt().coerceAtMost(999)
        val nextMilestone = milestoneSteps + interval
        val title = if (isTest) {
            "Test: %,d Steps Reached! (+%,d)".format(milestoneSteps, interval)
        } else {
            "%,d Steps Reached! (+%,d)".format(milestoneSteps, interval)
        }
        val body = "$pctGoal% of %,d goal • Total: %,d • Next alert at %,d steps"
            .format(stepGoal, totalSteps, nextMilestone)

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pending)
            .build()

        runCatching { nm.notify(MILESTONE_NOTIF_ID, notif) }
    }

    fun syncBackgroundSchedules(context: Context, config: UserConfig) {
        val wm = WorkManager.getInstance(context)
        if (config.stepMilestoneEnabled) {
            val request = PeriodicWorkRequestBuilder<StepMilestoneWorker>(15, TimeUnit.MINUTES)
                .build()
            wm.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        } else {
            wm.cancelUniqueWork(WORK_NAME)
        }

        // Start or stop optional 60-second Live Walk Watcher
        val svcIntent = Intent(context, StepMilestoneLiveService::class.java)
        if (config.stepMilestoneEnabled && config.stepMilestoneLiveWatch) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(svcIntent)
                } else {
                    context.startService(svcIntent)
                }
            }
        } else {
            runCatching { context.stopService(svcIntent) }
        }
    }

    fun buildLiveWatcherNotification(context: Context, interval: Int, latestSteps: Long): android.app.Notification {
        ensureChannels(context)
        val openIntent = Intent(context, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            context, 215, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, LIVE_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_directions)
            .setContentTitle("AirPulse Live Step Watcher Active")
            .setContentText("Alerting every %,d steps • Current: %,d steps".format(interval, latestSteps))
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(pending)
            .build()
    }
}

class StepMilestoneWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repo = ConfigRepository(applicationContext)
        val cfg = repo.load()
        if (!cfg.stepMilestoneEnabled || cfg.useDemoMode) return Result.success()

        val hc = HealthConnectManager(applicationContext)
        if (!hc.hasAllPermissions()) return Result.success()

        val steps = hc.readTodayStepsOnly()
        if (steps != null) {
            StepMilestoneEngine.evaluateAndNotify(applicationContext, steps, cfg)
        }

        // Also keep widgets & lock-screen pill fresh in the background
        val snap = hc.readTelemetrySnapshot()
        if (snap != null) {
            val scores = ScoringEngine.compute(snap, cfg)
            repo.saveWidgetCache(ScoringEngine.toWidgetCache(snap, cfg, scores))
            AirPulseWidgetUpdater.updateAll(applicationContext)
            if (cfg.lockScreenPillEnabled) {
                TelemetryNotificationManager.showOrUpdate(applicationContext, snap, scores)
            }
        }
        return Result.success()
    }
}

class StepMilestoneLiveService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pollJob: Job? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val repo = ConfigRepository(this)
        val cfg = repo.load()
        val notif = StepMilestoneEngine.buildLiveWatcherNotification(
            this,
            cfg.stepMilestoneInterval,
            repo.loadWidgetCache().steps
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                StepMilestoneEngine.LIVE_SERVICE_NOTIF_ID,
                notif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(StepMilestoneEngine.LIVE_SERVICE_NOTIF_ID, notif)
        }

        pollJob?.cancel()
        pollJob = scope.launch {
            val hc = HealthConnectManager(this@StepMilestoneLiveService)
            while (isActive) {
                val latestCfg = repo.load()
                if (!latestCfg.stepMilestoneEnabled || !latestCfg.stepMilestoneLiveWatch) {
                    stopSelf()
                    break
                }
                if (!latestCfg.useDemoMode && hc.hasAllPermissions()) {
                    val steps = hc.readTodayStepsOnly()
                    if (steps != null) {
                        StepMilestoneEngine.evaluateAndNotify(this@StepMilestoneLiveService, steps, latestCfg)
                        val updatedNotif = StepMilestoneEngine.buildLiveWatcherNotification(
                            this@StepMilestoneLiveService,
                            latestCfg.stepMilestoneInterval,
                            steps
                        )
                        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                        runCatching { nm.notify(StepMilestoneEngine.LIVE_SERVICE_NOTIF_ID, updatedNotif) }
                    }
                }
                delay(60_000L) // Poll Health Connect every 60 seconds during live walk mode
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        pollJob?.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
