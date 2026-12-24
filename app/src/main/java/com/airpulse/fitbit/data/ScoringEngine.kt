package com.airpulse.fitbit.data

import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

object ScoringEngine {

    fun compute(snapshot: TelemetrySnapshot, config: UserConfig): ComputedScores {
        val totalWeight = (config.hrvWeight + config.sleepWeight + config.rhrWeight + config.spo2Weight)
            .coerceAtLeast(0.01f)

        val wHrv = config.hrvWeight / totalWeight
        val wSleep = config.sleepWeight / totalWeight
        val wRhr = config.rhrWeight / totalWeight
        val wSpo2 = config.spo2Weight / totalWeight

        // 7-day rolling personal baselines
        val validHrv = snapshot.weeklyTrend.map { it.hrvMs }.filter { it > 0 }
        val validRhr = snapshot.weeklyTrend.map { it.restingHr }.filter { it > 0 }

        val baselineHrv = if (validHrv.isNotEmpty()) validHrv.average().toFloat() else 65f
        val baselineRhr = if (validRhr.isNotEmpty()) validRhr.average().toFloat() else 56f

        val hrvStd = if (validHrv.size >= 2) {
            val mean = validHrv.average()
            sqrt(validHrv.map { (it - mean).pow(2) }.average()).toFloat().coerceAtLeast(4f)
        } else {
            8f
        }

        val effectiveHrv = if (snapshot.hrvMs > 0) snapshot.hrvMs.toFloat() else baselineHrv
        val effectiveRhr = if (snapshot.restingHr > 0) snapshot.restingHr.toFloat() else baselineRhr

        val hrvZ = ((effectiveHrv - baselineHrv) / hrvStd).coerceIn(-3f, 3f)
        val hrvDelta = (effectiveHrv - baselineHrv).roundToInt()
        val rhrDelta = (effectiveRhr - baselineRhr).roundToInt()

        // Component scores (0..100), blending absolute physiology with personal 7d baseline
        val hrvAbs = (((effectiveHrv - 20f) / 75f) * 100f).coerceIn(0f, 100f)
        val hrvRel = (70f + hrvZ * 18f).coerceIn(10f, 100f)
        val hrvScore = (hrvAbs * 0.55f + hrvRel * 0.45f).coerceIn(0f, 100f)

        val targetSleepMin = (config.sleepTargetHours * 60f).coerceAtLeast(240f)
        val sleepDurationScore = ((snapshot.sleepTotalMinutes / targetSleepMin) * 100f).coerceIn(0f, 100f)
        val timeInBed = (snapshot.sleepTotalMinutes + snapshot.sleepAwakeMinutes).coerceAtLeast(1)
        val sleepEfficiency = ((snapshot.sleepTotalMinutes.toFloat() / timeInBed) * 100f)
            .roundToInt()
            .coerceIn(0, 100)
        val sleepScore = (sleepDurationScore * 0.78f + sleepEfficiency * 0.22f).coerceIn(0f, 100f)

        val rhrAbs = (((85f - effectiveRhr) / 40f) * 100f).coerceIn(0f, 100f)
        val rhrRel = (75f - (effectiveRhr - baselineRhr) * 5f).coerceIn(10f, 100f)
        val rhrScore = (rhrAbs * 0.60f + rhrRel * 0.40f).coerceIn(0f, 100f)

        val spo2Score = if (snapshot.spo2Percent > 0) {
            (((snapshot.spo2Percent.toFloat() - 92f) / 8f) * 100f).coerceIn(0f, 100f)
        } else 85f

        val recovery = (hrvScore * wHrv + sleepScore * wSleep + rhrScore * wRhr + spo2Score * wSpo2)
            .roundToInt()
            .coerceIn(1, 100)

        val tier = when {
            recovery >= 75 -> "PEAK"
            recovery >= 55 -> "READY"
            recovery >= 35 -> "MODERATE"
            else -> "RECOVER"
        }

        // Strain (0..21 scale)
        val stepFactor = (snapshot.steps / config.stepGoal.coerceAtLeast(1000).toFloat()).coerceIn(0f, 1.5f) * 5.5f
        val calFactor = (snapshot.activeCalories / 850f).coerceIn(0f, 1.6f) * 8.0f
        val workoutFactor = snapshot.workouts.sumOf { it.strainContribution.toDouble() }.toFloat().coerceAtMost(7.5f)
        val strain = (stepFactor + calFactor + workoutFactor).coerceIn(0f, 21f)

        // Bio-Battery ("Body Charge" 0..100): charges from Deep/REM + Recovery, drains from Strain + high HR zones
        val deepRemBonus = ((snapshot.sleepDeepMinutes + snapshot.sleepRemMinutes) / 210f).coerceIn(0f, 1.15f) * 22f
        val morningCharge = (recovery * 0.80f + deepRemBonus).coerceIn(30f, 100f)
        val highHrDrain = (snapshot.hrZoneMinutes.getOrElse(3) { 0 } * 0.45f + snapshot.hrZoneMinutes.getOrElse(4) { 0 } * 0.9f)
        val strainDrain = strain * 1.65f
        val bioBattery = (morningCharge - strainDrain - highHrDrain).roundToInt().coerceIn(5, 100)

        // Autonomic Traffic Light (Z-score + recovery)
        val call = when {
            hrvZ >= -0.25f && rhrDelta <= 2 && recovery >= 72 -> AutonomicCall.PUSH
            hrvZ >= -1.0f && recovery >= 48 -> AutonomicCall.BUILD
            else -> AutonomicCall.RESTORE
        }
        val autonomic = AutonomicSignal(
            call = call,
            hrvZScore = hrvZ,
            hrvDeltaMs = hrvDelta,
            rhrDeltaBpm = rhrDelta,
            baselineHrvMs = baselineHrv.roundToInt(),
            baselineRhrBpm = baselineRhr.roundToInt()
        )

        val sleepDebt = (targetSleepMin.roundToInt() - snapshot.sleepTotalMinutes).coerceAtLeast(0)

        // Circadian schedule based on sleep target + debt adjustment
        val circadian = computeCircadian(config.sleepTargetHours, sleepDebt)

        val deltaSign = if (hrvDelta >= 0) "+$hrvDelta" else "$hrvDelta"
        val brief = when (call) {
            AutonomicCall.PUSH ->
                "PUSH DAY: HRV ${snapshot.hrvMs}ms ($deltaSign ms vs 7d baseline) & Bio-Battery $bioBattery%. Cleared for high-output strain up to ${"%.1f".format(config.strainTarget)}."
            AutonomicCall.BUILD ->
                "BUILD DAY: Recovery $recovery% ($deltaSign ms HRV vs 7d). Ideal for Zone 2–3 aerobic work; protect your ${circadian.optimalBedtime} bedtime."
            AutonomicCall.RESTORE ->
                "RESTORE DAY: Elevated autonomic load ($deltaSign ms HRV, ${if (rhrDelta >= 0) "+$rhrDelta" else "$rhrDelta"} bpm RHR). Prioritize mobility, breathing cooldown, and cutting ${sleepDebt}m sleep debt."
        }

        return ComputedScores(
            recoveryScore = recovery,
            recoveryTier = tier,
            bioBattery = bioBattery,
            strainScore = strain,
            sleepPerformance = sleepDurationScore.roundToInt().coerceIn(0, 100),
            sleepEfficiency = sleepEfficiency,
            sleepDebtMinutes = sleepDebt,
            hrvComponent = hrvScore.roundToInt(),
            sleepComponent = sleepScore.roundToInt(),
            rhrComponent = rhrScore.roundToInt(),
            spo2Component = spo2Score.roundToInt(),
            autonomic = autonomic,
            circadian = circadian,
            coachBrief = brief
        )
    }

    private fun computeCircadian(sleepTargetHours: Float, sleepDebtMin: Int): CircadianSchedule {
        val fmt = DateTimeFormatter.ofPattern("h:mm a")
        // Assume typical 6:45 AM wake anchor, shift bedtime earlier by up to 45m to pay back sleep debt
        val wakeAnchor = LocalTime.of(6, 45)
        val totalSleepNeededMin = (sleepTargetHours * 60f).roundToInt() + (sleepDebtMin / 2).coerceAtMost(45)
        val bedtime = wakeAnchor.minusMinutes(totalSleepNeededMin.toLong())
        val caffeineCutoff = bedtime.minusHours(9)
        val focusStart = wakeAnchor.plusHours(2).plusMinutes(15)
        val focusEnd = focusStart.plusHours(3)

        return CircadianSchedule(
            peakFocusWindow = "${focusStart.format(fmt)} – ${focusEnd.format(fmt)}",
            caffeineCutoff = caffeineCutoff.format(fmt),
            optimalBedtime = bedtime.format(fmt)
        )
    }

    fun toWidgetCache(
        snapshot: TelemetrySnapshot,
        config: UserConfig,
        scores: ComputedScores
    ): WidgetCache = WidgetCache(
        recoveryScore = scores.recoveryScore,
        recoveryTier = scores.recoveryTier,
        bioBattery = scores.bioBattery,
        strainScore = scores.strainScore,
        strainTarget = config.strainTarget,
        sleepMinutes = snapshot.sleepTotalMinutes,
        sleepEfficiency = scores.sleepEfficiency,
        hrvMs = snapshot.hrvMs,
        hrvDeltaMs = scores.autonomic.hrvDeltaMs,
        restingHr = snapshot.restingHr,
        currentHr = snapshot.currentHr,
        spo2Percent = snapshot.spo2Percent,
        steps = snapshot.steps,
        stepGoal = config.stepGoal,
        autonomicBadge = scores.autonomic.call.badge,
        isDemo = snapshot.isDemoData,
        syncedLabel = snapshot.lastSyncedLabel
    )

    fun exportSnapshotJson(
        snapshot: TelemetrySnapshot,
        config: UserConfig,
        scores: ComputedScores
    ): String {
        return """
            {
              "app": "AirPulse v1.1 (Fitbit Air Companion)",
              "mode": "${if (snapshot.isDemoData) "demo" else "health_connect_live"}",
              "synced": "${snapshot.lastSyncedLabel}",
              "scores": {
                "recovery": ${scores.recoveryScore},
                "tier": "${scores.recoveryTier}",
                "bioBattery": ${scores.bioBattery},
                "autonomicCall": "${scores.autonomic.call.badge}",
                "hrvZScore": ${"%.2f".format(scores.autonomic.hrvZScore)},
                "strain": ${"%.1f".format(scores.strainScore)},
                "sleepPerformance": ${scores.sleepPerformance},
                "sleepEfficiency": ${scores.sleepEfficiency},
                "sleepDebtMinutes": ${scores.sleepDebtMinutes}
              },
              "circadian": {
                "peakFocus": "${scores.circadian.peakFocusWindow}",
                "caffeineCutoff": "${scores.circadian.caffeineCutoff}",
                "optimalBedtime": "${scores.circadian.optimalBedtime}"
              },
              "vitals": {
                "currentHrBpm": ${snapshot.currentHr},
                "restingHrBpm": ${snapshot.restingHr},
                "hrvRmssdMs": ${snapshot.hrvMs},
                "baselineHrv7dMs": ${scores.autonomic.baselineHrvMs},
                "spo2Percent": ${"%.1f".format(snapshot.spo2Percent)},
                "steps": ${snapshot.steps},
                "activeCalories": ${snapshot.activeCalories}
              }
            }
        """.trimIndent()
    }
}

object DemoTelemetryProvider {
    fun createSnapshot(): TelemetrySnapshot {
        val series = listOf(
            HrPoint("12a", 55), HrPoint("2a", 52), HrPoint("4a", 50), HrPoint("6a", 54),
            HrPoint("8a", 68), HrPoint("10a", 76), HrPoint("12p", 138), HrPoint("1p", 149),
            HrPoint("2p", 82), HrPoint("4p", 74), HrPoint("6p", 118), HrPoint("8p", 69),
            HrPoint("Now", 63)
        )
        val weekly = listOf(
            DailyTrendPoint("Thu", 62, 56, 418, 8120, 68),
            DailyTrendPoint("Fri", 66, 55, 445, 10840, 75),
            DailyTrendPoint("Sat", 58, 57, 392, 13400, 61),
            DailyTrendPoint("Sun", 71, 54, 495, 7650, 82),
            DailyTrendPoint("Mon", 69, 54, 450, 9910, 79),
            DailyTrendPoint("Tue", 70, 53, 456, 11200, 81),
            DailyTrendPoint("Today", 74, 53, 462, 9420, 86)
        )
        return TelemetrySnapshot(
            currentHr = 63,
            restingHr = 53,
            hrvMs = 74,
            spo2Percent = 98.2,
            sleepTotalMinutes = 462,
            sleepDeepMinutes = 104,
            sleepRemMinutes = 112,
            sleepLightMinutes = 246,
            sleepAwakeMinutes = 26,
            steps = 9420,
            activeCalories = 645,
            hrSeries = series,
            hrZoneMinutes = listOf(42, 34, 21, 12, 4),
            workouts = listOf(
                WorkoutEntry("Strength Training", 48, 134, 3.8f, "12:10 PM"),
                WorkoutEntry("Outdoor Walk", 32, 108, 1.9f, "5:45 PM")
            ),
            weeklyTrend = weekly,
            isDemoData = true,
            lastSyncedLabel = "Demo Telemetry"
        )
    }
}
