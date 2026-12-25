package com.airpulse.fitbit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.airpulse.fitbit.ui.components.BioBatteryAndAutonomicCard
import com.airpulse.fitbit.ui.components.CircadianRibbonCard
import com.airpulse.fitbit.ui.components.HapticBreathingDialog
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airpulse.fitbit.data.HealthConnectStatus
import com.airpulse.fitbit.data.ThemeAccent
import com.airpulse.fitbit.data.UserConfig
import com.airpulse.fitbit.ui.AirPulseUiState
import com.airpulse.fitbit.ui.components.HrSparklineChart
import com.airpulse.fitbit.ui.components.MiniMetricRing
import com.airpulse.fitbit.ui.components.RecoveryRingGauge
import com.airpulse.fitbit.ui.components.SleepStageBar
import com.airpulse.fitbit.ui.components.TelemetryCard
import com.airpulse.fitbit.ui.components.VitalTile
import com.airpulse.fitbit.ui.components.formatMinutes
import com.airpulse.fitbit.ui.theme.AirColors
import kotlin.math.roundToInt

@Composable
fun TodayScreen(
    state: AirPulseUiState,
    onSync: () -> Unit,
    onRequestPermissions: () -> Unit,
    onOpenCustomize: () -> Unit
) {
    val accent = state.config.accent
    val snap = state.snapshot
    val scores = state.scores
    var showBreathingPacer by remember { mutableStateOf(false) }

    if (showBreathingPacer) {
        HapticBreathingDialog(
            accent = accent.primary,
            onDismiss = { showBreathingPacer = false }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AirColors.Black),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(accent.primary)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "AIRPULSE",
                            color = AirColors.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.sp
                        )
                    }
                    Text(
                        text = "${snap.lastSyncedLabel} • ${state.config.wristPreference} Wrist",
                        color = AirColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (snap.isDemoData) AirColors.SurfaceElevated
                                else accent.primary.copy(alpha = 0.16f)
                            )
                            .border(
                                1.dp,
                                if (snap.isDemoData) AirColors.Border else accent.primary.copy(alpha = 0.5f),
                                RoundedCornerShape(50)
                            )
                            .clickable {
                                if (snap.isDemoData && !state.hasPermissions) onRequestPermissions() else onOpenCustomize()
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (snap.isDemoData) "DEMO" else "LIVE",
                            color = if (snap.isDemoData) AirColors.TextSecondary else accent.primary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    IconButton(onClick = onSync, enabled = !state.isSyncing) {
                        if (state.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = accent.primary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Sync",
                                tint = AirColors.TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Optional status notification
        state.statusNote?.let { note ->
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AirColors.SurfaceElevated)
                        .border(1.dp, accent.primary.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Text(text = note, color = AirColors.TextPrimary, fontSize = 12.sp)
                }
            }
        }

        // Hero Recovery + Strain + Sleep Card
        item {
            TelemetryCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RecoveryRingGauge(
                        score = scores.recoveryScore,
                        tier = scores.recoveryTier,
                        accent = accent.primary
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MiniMetricRing(
                            label = "Strain",
                            valueText = "%.1f".format(scores.strainScore),
                            subText = "Target %.0f".format(state.config.strainTarget),
                            progress = scores.strainScore / 21f,
                            color = accent.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        MiniMetricRing(
                            label = "Sleep",
                            valueText = "${scores.sleepPerformance}%",
                            subText = formatMinutes(snap.sleepTotalMinutes),
                            progress = scores.sleepPerformance / 100f,
                            color = accent.tertiary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Bio-Battery & Autonomic Traffic Light
        item {
            BioBatteryAndAutonomicCard(
                bioBattery = scores.bioBattery,
                autonomic = scores.autonomic,
                accent = accent.primary
            )
        }

        // Circadian Engine + Quick Haptic Breathing Pacer Button
        item {
            CircadianRibbonCard(
                circadian = scores.circadian,
                accent = accent.primary
            )
        }

        item {
            OutlinedButton(
                onClick = { showBreathingPacer = true },
                border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.SelfImprovement, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Launch Haptic HRV Breathing Pacer (4-4-4-4 / 4-7-8)", color = accent.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Coach Brief Banner
        if (state.config.showCoachBanner) {
            item {
                TelemetryCard {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = accent.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "DAILY BRIEF",
                                color = accent.primary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = scores.coachBrief,
                            color = AirColors.TextPrimary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
        }

        // 2x2 Vitals Grid
        if (state.config.showVitalsGrid) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        VitalTile(
                            icon = Icons.Rounded.Favorite,
                            label = "Heart Rate",
                            value = if (snap.currentHr > 0) "${snap.currentHr}" else "--",
                            unit = "bpm",
                            accent = accent.primary,
                            modifier = Modifier.weight(1f)
                        )
                        VitalTile(
                            icon = Icons.Rounded.GraphicEq,
                            label = "HRV (RMSSD)",
                            value = if (snap.hrvMs > 0) "${snap.hrvMs}" else "--",
                            unit = "ms",
                            accent = accent.secondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        VitalTile(
                            icon = Icons.Rounded.MonitorHeart,
                            label = "Resting HR",
                            value = if (snap.restingHr > 0) "${snap.restingHr}" else "--",
                            unit = "bpm",
                            accent = accent.tertiary,
                            modifier = Modifier.weight(1f)
                        )
                        VitalTile(
                            icon = Icons.Rounded.Air,
                            label = "Blood Oxygen",
                            value = if (snap.spo2Percent > 0) "%.1f".format(snap.spo2Percent) else "--",
                            unit = "%",
                            accent = accent.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 24h Heart Rate Sparkline
        if (state.config.showHrChart) {
            item {
                TelemetryCard {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "24H HEART RATE",
                                color = AirColors.TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "Alerts: ${state.config.lowHrAlert}–${state.config.highHrAlert} bpm",
                                color = AirColors.TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        HrSparklineChart(
                            points = snap.hrSeries,
                            accent = accent.primary,
                            highAlertBpm = state.config.highHrAlert,
                            lowAlertBpm = state.config.lowHrAlert
                        )
                    }
                }
            }
        }

        // Quick Sleep Summary
        if (state.config.showSleepCard) {
            item {
                TelemetryCard {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SLEEP STAGES",
                                color = AirColors.TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "${formatMinutes(snap.sleepTotalMinutes)} • ${scores.sleepEfficiency}% eff.",
                                color = AirColors.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        SleepStageBar(
                            deepMin = snap.sleepDeepMinutes,
                            remMin = snap.sleepRemMinutes,
                            lightMin = snap.sleepLightMinutes,
                            awakeMin = snap.sleepAwakeMinutes
                        )
                    }
                }
            }
        }

        // Quick Workouts Card
        if (state.config.showWorkoutsCard && snap.workouts.isNotEmpty()) {
            item {
                TelemetryCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "RECENT SESSIONS",
                            color = AirColors.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        snap.workouts.forEach { w ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(AirColors.SurfaceElevated)
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(w.title, color = AirColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${w.timeLabel} • ${w.durationMinutes} min • Avg ${w.avgHr} bpm", color = AirColors.TextSecondary, fontSize = 11.sp)
                                }
                                Text(
                                    text = "+%.1f".format(w.strainContribution),
                                    color = accent.secondary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SleepScreen(state: AirPulseUiState) {
    val accent = state.config.accent
    val snap = state.snapshot
    val scores = state.scores
    var showBreathingPacer by remember { mutableStateOf(false) }

    if (showBreathingPacer) {
        HapticBreathingDialog(
            accent = accent.primary,
            onDismiss = { showBreathingPacer = false }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AirColors.Black),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "SLEEP & RECOVERY",
                color = AirColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.5.sp
            )
            Text(
                text = "Target: ${"%.1f".format(state.config.sleepTargetHours)} hours",
                color = AirColors.TextSecondary,
                fontSize = 12.sp
            )
        }

        item {
            TelemetryCard {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text("TOTAL SLEEP", color = AirColors.TextSecondary, fontSize = 10.sp, letterSpacing = 1.sp)
                            Text(
                                text = formatMinutes(snap.sleepTotalMinutes),
                                color = AirColors.TextPrimary,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("PERFORMANCE", color = AirColors.TextSecondary, fontSize = 10.sp, letterSpacing = 1.sp)
                            Text(
                                text = "${scores.sleepPerformance}%",
                                color = accent.tertiary,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    SleepStageBar(
                        deepMin = snap.sleepDeepMinutes,
                        remMin = snap.sleepRemMinutes,
                        lightMin = snap.sleepLightMinutes,
                        awakeMin = snap.sleepAwakeMinutes
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("EFFICIENCY", color = AirColors.TextSecondary, fontSize = 10.sp)
                            Text("${scores.sleepEfficiency}%", color = AirColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("SLEEP DEBT", color = AirColors.TextSecondary, fontSize = 10.sp)
                            Text(
                                text = if (scores.sleepDebtMinutes == 0) "None" else formatMinutes(scores.sleepDebtMinutes),
                                color = if (scores.sleepDebtMinutes > 45) AirColors.Danger else accent.primary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        item {
            TelemetryCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "RECOVERY FORMULA BREAKDOWN",
                        color = AirColors.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    ComponentProgressRow("HRV Score", scores.hrvComponent, accent.primary)
                    ComponentProgressRow("Sleep Score", scores.sleepComponent, accent.tertiary)
                    ComponentProgressRow("Resting HR Score", scores.rhrComponent, accent.secondary)
                    ComponentProgressRow("SpO2 Score", scores.spo2Component, Color(0xFF34D399))
                }
            }
        }
    }
}

@Composable
private fun ComponentProgressRow(label: String, score: Int, color: Color) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = AirColors.TextPrimary, fontSize = 13.sp)
            Text("$score / 100", color = AirColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(modifier = Modifier.height(5.dp))
        LinearProgressIndicator(
            progress = { (score / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = AirColors.SurfaceElevated
        )
    }
}

@Composable
fun ActivityScreen(state: AirPulseUiState) {
    val accent = state.config.accent
    val snap = state.snapshot
    val scores = state.scores
    var showBreathingPacer by remember { mutableStateOf(false) }

    if (showBreathingPacer) {
        HapticBreathingDialog(
            accent = accent.primary,
            onDismiss = { showBreathingPacer = false }
        )
    }
    val stepProgress = (snap.steps.toFloat() / state.config.stepGoal.coerceAtLeast(1)).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AirColors.Black),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "ACTIVITY & STRAIN",
                color = AirColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.5.sp
            )
            Text(
                text = "Auto-detected Fitbit Air movement & cardiovascular load",
                color = AirColors.TextSecondary,
                fontSize = 12.sp
            )
        }

        item {
            TelemetryCard {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text("DAY STRAIN", color = AirColors.TextSecondary, fontSize = 10.sp, letterSpacing = 1.sp)
                            Text(
                                text = "%.1f".format(scores.strainScore),
                                color = accent.secondary,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Target %.1f / 21.0".format(state.config.strainTarget),
                            color = AirColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (scores.strainScore / 21f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        color = accent.secondary,
                        trackColor = AirColors.SurfaceElevated
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        VitalTile(
                            icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                            label = "Steps",
                            value = "%,d".format(snap.steps),
                            unit = "/ %,d".format(state.config.stepGoal),
                            accent = accent.primary,
                            modifier = Modifier.weight(1f)
                        )
                        VitalTile(
                            icon = Icons.Rounded.LocalFireDepartment,
                            label = "Active Burn",
                            value = "${snap.activeCalories}",
                            unit = "kcal",
                            accent = accent.secondary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    LinearProgressIndicator(
                        progress = { stepProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = accent.primary,
                        trackColor = AirColors.SurfaceElevated
                    )
                }
            }
        }

        // HR Zones
        item {
            val totalZoneMin = snap.hrZoneMinutes.sum().coerceAtLeast(1)
            val zoneLabels = listOf("Z1 Warmup", "Z2 Fat Burn", "Z3 Aerobic", "Z4 Threshold", "Z5 Peak")
            val zoneColors = listOf(
                Color(0xFF64748B),
                Color(0xFF38BDF8),
                accent.primary,
                Color(0xFFF59E0B),
                Color(0xFFFF4D6D)
            )

            TelemetryCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "HEART RATE ZONES (24H)",
                        color = AirColors.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    zoneLabels.forEachIndexed { idx, label ->
                        val mins = snap.hrZoneMinutes.getOrElse(idx) { 0 }
                        val frac = (mins.toFloat() / totalZoneMin).coerceIn(0f, 1f)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, color = AirColors.TextSecondary, fontSize = 11.sp, modifier = Modifier.width(86.dp))
                            LinearProgressIndicator(
                                progress = { frac },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = zoneColors[idx],
                                trackColor = AirColors.SurfaceElevated
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("${mins}m", color = AirColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(34.dp))
                        }
                    }
                }
            }
        }

        // Workouts list
        item {
            Text(
                text = "WORKOUT LOG",
                color = AirColors.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }

        if (snap.workouts.isEmpty()) {
            item {
                TelemetryCard {
                    Text(
                        text = "No workouts recorded in the last 24 hours.",
                        color = AirColors.TextSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            items(snap.workouts) { w ->
                TelemetryCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(w.title, color = AirColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("${w.timeLabel} • ${w.durationMinutes} min • Avg ${w.avgHr} bpm", color = AirColors.TextSecondary, fontSize = 12.sp)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(accent.secondary.copy(alpha = 0.16f))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Strain +%.1f".format(w.strainContribution),
                                color = accent.secondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomizeScreen(
    state: AirPulseUiState,
    onUpdateConfig: (UserConfig.() -> UserConfig) -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onToggleLockScreenPill: (Boolean) -> Unit,
    onToggleStepMilestones: (Boolean) -> Unit,
    onToggleLiveWalkWatch: (Boolean) -> Unit,
    onTestStepAlert: () -> Unit,
    onForceRefreshWidgets: () -> Unit,
    onRequestPermissions: () -> Unit,
    onSyncNow: () -> Unit,
    onExportJson: () -> Unit,
    onResetDefaults: () -> Unit
) {
    val cfg = state.config
    val accent = cfg.accent
    val totalWeight = (cfg.hrvWeight + cfg.sleepWeight + cfg.rhrWeight + cfg.spo2Weight).coerceAtLeast(0.01f)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AirColors.Black),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "CUSTOMIZE STUDIO",
                color = AirColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.5.sp
            )
            Text(
                text = "Tune your Fitbit Air theme, recovery math, targets, and HUD",
                color = AirColors.TextSecondary,
                fontSize = 12.sp
            )
        }

        // 1. Health Connect & Data Source
        item {
            TelemetryCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("FITBIT AIR DATA BRIDGE", color = accent.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text(
                        text = when (state.hcStatus) {
                            HealthConnectStatus.AVAILABLE ->
                                if (state.hasPermissions) "Health Connect linked. Reads Fitbit Air data synced via Google Health."
                                else "Health Connect available. Grant permissions to read live Fitbit Air telemetry."
                            HealthConnectStatus.UPDATE_REQUIRED -> "Health Connect needs an update from the Play Store."
                            HealthConnectStatus.UNAVAILABLE -> "Health Connect not available on this device. Demo Mode is active."
                        },
                        color = AirColors.TextSecondary,
                        fontSize = 12.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = if (state.hasPermissions) onSyncNow else onRequestPermissions,
                            colors = ButtonDefaults.buttonColors(containerColor = accent.primary, contentColor = Color.Black),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (state.hasPermissions) "Sync Live Data" else "Connect Health Connect",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Demo Telemetry Mode", color = AirColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text("Preview & test custom formulas without waiting for a sync", color = AirColors.TextSecondary, fontSize = 11.sp)
                        }
                        Switch(
                            checked = cfg.useDemoMode,
                            onCheckedChange = onToggleDemoMode,
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accent.primary)
                        )
                    }
                }
            }
        }

        // 1.4 Step Milestone Notifications (Every 300 Steps)
        item {
            TelemetryCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("STEP MILESTONE ALERTS", color = accent.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Notify Every ${cfg.stepMilestoneInterval} Steps", color = AirColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text("Background Health Connect check every 15 min + instant on sync", color = AirColors.TextSecondary, fontSize = 11.sp)
                        }
                        Switch(
                            checked = cfg.stepMilestoneEnabled,
                            onCheckedChange = onToggleStepMilestones,
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accent.primary)
                        )
                    }

                    LabeledSlider(
                        label = "Milestone Interval",
                        valueLabel = "Every ${cfg.stepMilestoneInterval} steps",
                        value = cfg.stepMilestoneInterval.toFloat(),
                        range = 100f..2000f,
                        accent = accent.primary,
                        onChange = { v ->
                            val snapped = ((v / 100f).roundToInt() * 100).coerceIn(100, 2000)
                            onUpdateConfig { copy(stepMilestoneInterval = snapped) }
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Live Walk Watcher (60s Check)", color = AirColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text("Keeps a lightweight service running to alert faster during walks", color = AirColors.TextSecondary, fontSize = 11.sp)
                        }
                        Switch(
                            checked = cfg.stepMilestoneLiveWatch,
                            onCheckedChange = onToggleLiveWalkWatch,
                            enabled = cfg.stepMilestoneEnabled,
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accent.secondary)
                        )
                    }

                    OutlinedButton(
                        onClick = onTestStepAlert,
                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Send Test ${cfg.stepMilestoneInterval}-Step Notification", color = accent.primary, fontSize = 12.sp)
                    }
                }
            }
        }

        // 1.5 Widgets, Lock-Screen Pill & Gemini AI Coach Key
        item {
            TelemetryCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("WIDGETS, LOCK-SCREEN & GEMINI AI", color = accent.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Lock-Screen Telemetry Pill", color = AirColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text("Silent pinned card showing Recovery, Bio-Battery & Vitals", color = AirColors.TextSecondary, fontSize = 11.sp)
                        }
                        Switch(
                            checked = cfg.lockScreenPillEnabled,
                            onCheckedChange = onToggleLockScreenPill,
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accent.primary)
                        )
                    }

                    OutlinedButton(
                        onClick = onForceRefreshWidgets,
                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Widgets, contentDescription = null, tint = accent.primary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Push Latest Data to 4x2 & 2x2 Home Widgets", color = accent.primary, fontSize = 12.sp)
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent.secondary, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gemini API Key (Stored Locally on Phone)", color = AirColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedTextField(
                        value = cfg.geminiApiKey,
                        onValueChange = { key -> onUpdateConfig { copy(geminiApiKey = key) } },
                        placeholder = { Text("Paste AIza... key from aistudio.google.com", fontSize = 11.sp, color = AirColors.TextSecondary) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent.primary,
                            unfocusedBorderColor = AirColors.Border,
                            focusedTextColor = AirColors.TextPrimary,
                            unfocusedTextColor = AirColors.TextPrimary
                        )
                    )
                }
            }
        }

        // 2. Theme Accent Swatches
        item {
            TelemetryCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("AMOLED ACCENT PALETTE", color = accent.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ThemeAccent.entries.forEach { preset ->
                            val selected = preset == cfg.accent
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable { onUpdateConfig { copy(accent = preset) } }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(preset.primary)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) Color.White else AirColors.Border,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = preset.displayName.split(" ").first(),
                                    color = if (selected) AirColors.TextPrimary else AirColors.TextSecondary,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Recovery Formula Studio
        item {
            TelemetryCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("RECOVERY FORMULA WEIGHTS", color = accent.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(accent.primary.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "Live Score: ${state.scores.recoveryScore}%",
                                color = accent.primary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    WeightSlider(
                        label = "HRV Weight",
                        normalizedPct = ((cfg.hrvWeight / totalWeight) * 100).roundToInt(),
                        value = cfg.hrvWeight,
                        accent = accent.primary,
                        onChange = { v -> onUpdateConfig { copy(hrvWeight = v) } }
                    )
                    WeightSlider(
                        label = "Sleep Weight",
                        normalizedPct = ((cfg.sleepWeight / totalWeight) * 100).roundToInt(),
                        value = cfg.sleepWeight,
                        accent = accent.tertiary,
                        onChange = { v -> onUpdateConfig { copy(sleepWeight = v) } }
                    )
                    WeightSlider(
                        label = "Resting HR Weight",
                        normalizedPct = ((cfg.rhrWeight / totalWeight) * 100).roundToInt(),
                        value = cfg.rhrWeight,
                        accent = accent.secondary,
                        onChange = { v -> onUpdateConfig { copy(rhrWeight = v) } }
                    )
                    WeightSlider(
                        label = "SpO2 Weight",
                        normalizedPct = ((cfg.spo2Weight / totalWeight) * 100).roundToInt(),
                        value = cfg.spo2Weight,
                        accent = Color(0xFF34D399),
                        onChange = { v -> onUpdateConfig { copy(spo2Weight = v) } }
                    )
                }
            }
        }

        // 4. Personal Goals & Alerts
        item {
            TelemetryCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("GOALS & SENSOR THRESHOLDS", color = accent.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)

                    LabeledSlider(
                        label = "Sleep Target",
                        valueLabel = "%.1f hrs".format(cfg.sleepTargetHours),
                        value = cfg.sleepTargetHours,
                        range = 5.5f..10.0f,
                        accent = accent.tertiary,
                        onChange = { v -> onUpdateConfig { copy(sleepTargetHours = (v * 2).roundToInt() / 2f) } }
                    )
                    LabeledSlider(
                        label = "Daily Step Goal",
                        valueLabel = "%,d".format(cfg.stepGoal),
                        value = cfg.stepGoal.toFloat(),
                        range = 4000f..20000f,
                        accent = accent.primary,
                        onChange = { v -> onUpdateConfig { copy(stepGoal = (v / 500f).roundToInt() * 500) } }
                    )
                    LabeledSlider(
                        label = "Daily Strain Target",
                        valueLabel = "%.1f / 21".format(cfg.strainTarget),
                        value = cfg.strainTarget,
                        range = 6f..20f,
                        accent = accent.secondary,
                        onChange = { v -> onUpdateConfig { copy(strainTarget = (v * 2).roundToInt() / 2f) } }
                    )
                    LabeledSlider(
                        label = "High HR Alert Line",
                        valueLabel = "${cfg.highHrAlert} bpm",
                        value = cfg.highHrAlert.toFloat(),
                        range = 130f..200f,
                        accent = AirColors.Danger,
                        onChange = { v -> onUpdateConfig { copy(highHrAlert = v.roundToInt()) } }
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Wrist Wear Side", color = AirColors.TextSecondary, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("Non-Dominant", "Dominant").forEach { side ->
                            FilterChip(
                                selected = cfg.wristPreference == side,
                                onClick = { onUpdateConfig { copy(wristPreference = side) } },
                                label = { Text(side) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.primary.copy(alpha = 0.2f),
                                    selectedLabelColor = accent.primary
                                )
                            )
                        }
                    }
                }
            }
        }

        // 5. Home HUD Cards
        item {
            TelemetryCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("HOME HUD MODULES", color = accent.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    HudToggleRow("Daily Coach Brief", cfg.showCoachBanner, accent.primary) { onUpdateConfig { copy(showCoachBanner = it) } }
                    HudToggleRow("2x2 Vitals Grid", cfg.showVitalsGrid, accent.primary) { onUpdateConfig { copy(showVitalsGrid = it) } }
                    HudToggleRow("24h Heart Rate Chart", cfg.showHrChart, accent.primary) { onUpdateConfig { copy(showHrChart = it) } }
                    HudToggleRow("Sleep Stages Summary", cfg.showSleepCard, accent.primary) { onUpdateConfig { copy(showSleepCard = it) } }
                    HudToggleRow("Recent Sessions", cfg.showWorkoutsCard, accent.primary) { onUpdateConfig { copy(showWorkoutsCard = it) } }
                }
            }
        }

        // 6. Export & Reset
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onExportJson,
                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = accent.primary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export JSON", color = accent.primary, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onResetDefaults,
                    border = BorderStroke(1.dp, AirColors.Border),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Reset Defaults", color = AirColors.TextSecondary, fontSize = 12.sp)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun WeightSlider(
    label: String,
    normalizedPct: Int,
    value: Float,
    accent: Color,
    onChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = AirColors.TextPrimary, fontSize = 13.sp)
            Text("$normalizedPct%", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = AirColors.SurfaceElevated)
        )
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = AirColors.TextPrimary, fontSize = 13.sp)
            Text(valueLabel, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = AirColors.SurfaceElevated)
        )
    }
}

@Composable
private fun HudToggleRow(
    label: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = AirColors.TextPrimary, fontSize = 13.sp)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accent)
        )
    }
}
