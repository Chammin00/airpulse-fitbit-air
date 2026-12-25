package com.airpulse.fitbit.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

class HealthConnectManager(private val context: Context) {

    companion object {
        val REQUIRED_PERMISSIONS = setOf(
            HealthPermission.getReadPermission(HeartRateRecord::class),
            HealthPermission.getReadPermission(RestingHeartRateRecord::class),
            HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class),
            HealthPermission.getReadPermission(OxygenSaturationRecord::class),
            HealthPermission.getReadPermission(SleepSessionRecord::class),
            HealthPermission.getReadPermission(StepsRecord::class),
            HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
            HealthPermission.getReadPermission(ExerciseSessionRecord::class)
        )

        val REQUEST_PERMISSIONS_WITH_BACKGROUND = REQUIRED_PERMISSIONS +
            HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND
    }

    fun getStatus(): HealthConnectStatus {
        return when (HealthConnectClient.getSdkStatus(context)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectStatus.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectStatus.UPDATE_REQUIRED
            else -> HealthConnectStatus.UNAVAILABLE
        }
    }

    private fun clientOrNull(): HealthConnectClient? {
        return if (getStatus() == HealthConnectStatus.AVAILABLE) {
            HealthConnectClient.getOrCreate(context)
        } else null
    }

    suspend fun hasAllPermissions(): Boolean {
        val client = clientOrNull() ?: return false
        return try {
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(REQUIRED_PERMISSIONS)
        } catch (_: Exception) {
            false
        }
    }

    suspend fun readTodayStepsOnly(): Long? {
        val client = clientOrNull() ?: return null
        val now = Instant.now()
        val zone = ZoneId.systemDefault()
        val startOfDay = LocalDate.now(zone).atStartOfDay(zone).toInstant()
        return try {
            val records = client.readRecords(
                ReadRecordsRequest(StepsRecord::class, TimeRangeFilter.between(startOfDay, now))
            ).records
            records.sumOf { it.count }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun readTelemetrySnapshot(): TelemetrySnapshot? {
        val client = clientOrNull() ?: return null
        val now = Instant.now()
        val last24h = now.minus(Duration.ofHours(24))
        val last36h = now.minus(Duration.ofHours(36))
        val last7d = now.minus(Duration.ofDays(7))
        val zone = ZoneId.systemDefault()
        val hourFmt = DateTimeFormatter.ofPattern("ha").withZone(zone)
        val timeFmt = DateTimeFormatter.ofPattern("h:mm a").withZone(zone)
        val dayFmt = DateTimeFormatter.ofPattern("EEE")

        return try {
            // 1. Heart Rate (24h)
            val hrRecords = client.readRecords(
                ReadRecordsRequest(HeartRateRecord::class, TimeRangeFilter.between(last24h, now))
            ).records
            val allSamples = hrRecords.flatMap { it.samples }.sortedBy { it.time }
            val currentHr = allSamples.lastOrNull()?.beatsPerMinute?.toInt() ?: 0

            val hrSeries = if (allSamples.isNotEmpty()) {
                val step = (allSamples.size / 12).coerceAtLeast(1)
                allSamples.filterIndexed { index, _ -> index % step == 0 }
                    .takeLast(14)
                    .map { sample ->
                        HrPoint(
                            label = hourFmt.format(sample.time).lowercase(),
                            bpm = sample.beatsPerMinute.toInt()
                        )
                    }
            } else emptyList()

            val zones = IntArray(5)
            for (sample in allSamples) {
                when {
                    sample.beatsPerMinute < 110 -> zones[0]++
                    sample.beatsPerMinute < 130 -> zones[1]++
                    sample.beatsPerMinute < 150 -> zones[2]++
                    sample.beatsPerMinute < 168 -> zones[3]++
                    else -> zones[4]++
                }
            }

            // 2. 7-day Resting HR
            val rhrRecords7d = client.readRecords(
                ReadRecordsRequest(RestingHeartRateRecord::class, TimeRangeFilter.between(last7d, now))
            ).records
            val restingHr = rhrRecords7d.maxByOrNull { it.time }?.beatsPerMinute?.toInt()
                ?: allSamples.minOfOrNull { it.beatsPerMinute.toInt() }
                ?: 58

            // 3. 7-day HRV (RMSSD)
            val hrvRecords7d = client.readRecords(
                ReadRecordsRequest(HeartRateVariabilityRmssdRecord::class, TimeRangeFilter.between(last7d, now))
            ).records
            val hrvMs = hrvRecords7d.maxByOrNull { it.time }?.heartRateVariabilityMillis?.roundToInt() ?: 0

            // 4. SpO2 (36h)
            val spo2Records = client.readRecords(
                ReadRecordsRequest(OxygenSaturationRecord::class, TimeRangeFilter.between(last36h, now))
            ).records
            val spo2 = spo2Records.maxByOrNull { it.time }?.percentage?.value ?: 0.0

            // 5. 7-day Sleep
            val sleepRecords7d = client.readRecords(
                ReadRecordsRequest(SleepSessionRecord::class, TimeRangeFilter.between(last7d, now))
            ).records
            val latestSleep = sleepRecords7d.maxByOrNull { it.endTime }
            var deepMin = 0
            var remMin = 0
            var lightMin = 0
            var awakeMin = 0
            if (latestSleep != null) {
                if (latestSleep.stages.isNotEmpty()) {
                    for (stage in latestSleep.stages) {
                        val mins = Duration.between(stage.startTime, stage.endTime).toMinutes().toInt().coerceAtLeast(0)
                        when (stage.stage) {
                            SleepSessionRecord.STAGE_TYPE_DEEP -> deepMin += mins
                            SleepSessionRecord.STAGE_TYPE_REM -> remMin += mins
                            SleepSessionRecord.STAGE_TYPE_LIGHT,
                            SleepSessionRecord.STAGE_TYPE_SLEEPING -> lightMin += mins
                            SleepSessionRecord.STAGE_TYPE_AWAKE,
                            SleepSessionRecord.STAGE_TYPE_OUT_OF_BED -> awakeMin += mins
                            else -> lightMin += mins
                        }
                    }
                } else {
                    lightMin = Duration.between(latestSleep.startTime, latestSleep.endTime).toMinutes().toInt()
                }
            }
            val sleepTotal = deepMin + remMin + lightMin

            // 6. 7-day Steps
            val stepRecords7d = client.readRecords(
                ReadRecordsRequest(StepsRecord::class, TimeRangeFilter.between(last7d, now))
            ).records
            val todayDate = LocalDate.now(zone)
            val startOfDay = todayDate.atStartOfDay(zone).toInstant()
            val totalSteps = stepRecords7d
                .filter { !it.endTime.isBefore(startOfDay) }
                .sumOf { it.count }

            // 7. Active Calories (today)
            val calRecords = client.readRecords(
                ReadRecordsRequest(ActiveCaloriesBurnedRecord::class, TimeRangeFilter.between(startOfDay, now))
            ).records
            val totalCals = calRecords.sumOf { it.energy.inKilocalories }.roundToInt()

            // 8. Workouts (24h)
            val exerciseRecords = client.readRecords(
                ReadRecordsRequest(ExerciseSessionRecord::class, TimeRangeFilter.between(last24h, now))
            ).records
            val workouts = exerciseRecords.sortedByDescending { it.startTime }.map { ex ->
                val mins = Duration.between(ex.startTime, ex.endTime).toMinutes().toInt().coerceAtLeast(1)
                val label = ex.title?.takeIf { it.isNotBlank() } ?: exerciseTypeName(ex.exerciseType)
                val estStrain = (mins / 15f).coerceIn(0.6f, 6.5f)
                WorkoutEntry(
                    title = label,
                    durationMinutes = mins,
                    avgHr = currentHr.takeIf { it > 0 } ?: 125,
                    strainContribution = estStrain,
                    timeLabel = timeFmt.format(ex.startTime)
                )
            }

            // Build 7-day trend buckets
            val weeklyTrend = (6 downTo 0).map { daysAgo ->
                val date = todayDate.minusDays(daysAgo.toLong())
                val dayStart = date.atStartOfDay(zone).toInstant()
                val dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant()

                val dayHrv = hrvRecords7d
                    .filter { !it.time.isBefore(dayStart) && it.time.isBefore(dayEnd) }
                    .map { it.heartRateVariabilityMillis }
                    .average()
                    .takeIf { !it.isNaN() }?.roundToInt() ?: 0

                val dayRhr = rhrRecords7d
                    .filter { !it.time.isBefore(dayStart) && it.time.isBefore(dayEnd) }
                    .map { it.beatsPerMinute.toDouble() }
                    .average()
                    .takeIf { !it.isNaN() }?.roundToInt() ?: 0

                val daySleep = sleepRecords7d
                    .filter { !it.endTime.isBefore(dayStart) && it.endTime.isBefore(dayEnd) }
                    .sumOf { Duration.between(it.startTime, it.endTime).toMinutes().toInt() }

                val daySteps = stepRecords7d
                    .filter { !it.endTime.isBefore(dayStart) && it.endTime.isBefore(dayEnd) }
                    .sumOf { it.count }

                val estRec = if (dayHrv > 0 || daySleep > 0) {
                    val h = (((dayHrv.takeIf { it > 0 } ?: 60) - 20f) / 75f * 100f).coerceIn(10f, 100f)
                    val s = ((daySleep.takeIf { it > 0 } ?: 420) / 480f * 100f).coerceIn(10f, 100f)
                    (h * 0.55f + s * 0.45f).roundToInt().coerceIn(10, 100)
                } else 0

                DailyTrendPoint(
                    dayLabel = if (daysAgo == 0) "Today" else date.format(dayFmt),
                    hrvMs = dayHrv,
                    restingHr = dayRhr,
                    sleepMinutes = daySleep,
                    steps = daySteps,
                    recoveryScore = estRec
                )
            }

            TelemetrySnapshot(
                currentHr = currentHr,
                restingHr = restingHr,
                hrvMs = hrvMs,
                spo2Percent = spo2,
                sleepTotalMinutes = sleepTotal,
                sleepDeepMinutes = deepMin,
                sleepRemMinutes = remMin,
                sleepLightMinutes = lightMin,
                sleepAwakeMinutes = awakeMin,
                steps = totalSteps,
                activeCalories = totalCals,
                hrSeries = hrSeries,
                hrZoneMinutes = zones.toList(),
                workouts = workouts,
                weeklyTrend = weeklyTrend,
                isDemoData = false,
                lastSyncedLabel = "Synced ${timeFmt.format(now)}"
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun exerciseTypeName(type: Int): String = when (type) {
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING -> "Running"
        ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> "Walking"
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING -> "Cycling"
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL,
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER -> "Swimming"
        ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING,
        ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING -> "Strength Training"
        ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING -> "HIIT"
        ExerciseSessionRecord.EXERCISE_TYPE_YOGA -> "Yoga"
        else -> "Workout"
    }
}
