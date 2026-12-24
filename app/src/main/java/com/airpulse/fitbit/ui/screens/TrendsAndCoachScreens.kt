package com.airpulse.fitbit.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airpulse.fitbit.ui.AirPulseUiState
import com.airpulse.fitbit.ui.components.SevenDayBarChart
import com.airpulse.fitbit.ui.components.TelemetryCard
import com.airpulse.fitbit.ui.theme.AirColors
import kotlin.math.roundToInt

@Composable
fun TrendsScreen(state: AirPulseUiState) {
    val accent = state.config.accent
    val snap = state.snapshot
    val scores = state.scores
    var selectedMetric by remember { mutableStateOf("HRV") }

    val trend = snap.weeklyTrend
    val labels = trend.map { it.dayLabel }

    val (values, baseline, unit, title, color) = when (selectedMetric) {
        "HRV" -> Quint(
            trend.map { it.hrvMs.toFloat() },
            scores.autonomic.baselineHrvMs.toFloat(),
            "ms",
            "7-DAY HRV BASELINE (${scores.autonomic.baselineHrvMs} ms avg)",
            accent.primary
        )
        "REC" -> Quint(
            trend.map { it.recoveryScore.toFloat() },
            trend.map { it.recoveryScore }.filter { it > 0 }.average().takeIf { !it.isNaN() }?.toFloat() ?: 70f,
            "%",
            "7-DAY RECOVERY SCORE",
            accent.secondary
        )
        "RHR" -> Quint(
            trend.map { it.restingHr.toFloat() },
            scores.autonomic.baselineRhrBpm.toFloat(),
            "bpm",
            "7-DAY RESTING HR (${scores.autonomic.baselineRhrBpm} bpm avg)",
            Color(0xFFFF6B6B)
        )
        else -> Quint(
            trend.map { it.sleepMinutes / 60f },
            state.config.sleepTargetHours,
            "h",
            "7-DAY SLEEP DURATION (Target ${"%.1f".format(state.config.sleepTargetHours)}h)",
            accent.tertiary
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
                text = "7-DAY TRENDS & STRAIN",
                color = AirColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.5.sp
            )
            Text(
                text = "Personal rolling baselines & cardiovascular workload",
                color = AirColors.TextSecondary,
                fontSize = 12.sp
            )
        }

        // Metric Selector Chips
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("HRV" to "HRV (ms)", "REC" to "Recovery %", "RHR" to "Resting HR", "SLEEP" to "Sleep (hrs)").forEach { (key, lbl) ->
                    FilterChip(
                        selected = selectedMetric == key,
                        onClick = { selectedMetric = key },
                        label = { Text(lbl, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.primary.copy(alpha = 0.2f),
                            selectedLabelColor = accent.primary
                        )
                    )
                }
            }
        }

        // 7-Day Bar Chart Card
        item {
            TelemetryCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(title, color = AirColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp)
                    SevenDayBarChart(
                        labels = labels,
                        values = values,
                        baseline = baseline,
                        unit = unit,
                        accent = color
                    )
                    Text(
                        text = "Dashed line = your personal 7-day rolling baseline",
                        color = AirColors.TextSecondary,
                        fontSize = 10.sp
                    )
                }
            }
        }

        // Day Strain & Steps Progress
        item {
            val stepPct = (snap.steps.toFloat() / state.config.stepGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
            TelemetryCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text("TODAY'S STRAIN", color = AirColors.TextSecondary, fontSize = 10.sp, letterSpacing = 1.sp)
                            Text("%.1f / 21".format(scores.strainScore), color = accent.secondary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("STEPS", color = AirColors.TextSecondary, fontSize = 10.sp)
                            Text("%,d / %,d".format(snap.steps, state.config.stepGoal), color = AirColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    LinearProgressIndicator(
                        progress = { (scores.strainScore / 21f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = accent.secondary,
                        trackColor = AirColors.SurfaceElevated
                    )
                    LinearProgressIndicator(
                        progress = { stepPct },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                        color = accent.primary,
                        trackColor = AirColors.SurfaceElevated
                    )
                }
            }
        }

        // HR Zones (24h)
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
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("HEART RATE ZONES (24H)", color = AirColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    zoneLabels.forEachIndexed { idx, lbl ->
                        val mins = snap.hrZoneMinutes.getOrElse(idx) { 0 }
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(lbl, color = AirColors.TextSecondary, fontSize = 11.sp, modifier = Modifier.width(86.dp))
                            LinearProgressIndicator(
                                progress = { (mins.toFloat() / totalZoneMin).coerceIn(0f, 1f) },
                                modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)),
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
    }
}

@Composable
fun CoachScreen(
    state: AirPulseUiState,
    onAskCoach: (String) -> Unit,
    onClearChat: () -> Unit,
    onOpenCustomize: () -> Unit
) {
    val accent = state.config.accent
    var input by remember { mutableStateOf("") }
    val hasKey = state.config.geminiApiKey.isNotBlank()

    val quickPrompts = listOf(
        "Morning Brief" to "Give me a crisp morning readiness brief based on my Recovery, Bio-Battery, and 7-day HRV trend.",
        "Optimal Workout" to "Design today's optimal workout (duration, intensity, target HR zones) for my current autonomic readiness.",
        "Sleep Debt Fix" to "Analyze my sleep stages and sleep debt and give me a 3-step plan for tonight.",
        "7-Day Audit" to "Audit my 7-day HRV, RHR, and Sleep trend. Am I overtraining or adapting well?"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AirColors.Black)
            .padding(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent.primary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("GEMINI AI COACH", color = AirColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Black, letterSpacing = 1.4.sp)
                    Text("Grounded in your 7-day Fitbit Air telemetry", color = AirColors.TextSecondary, fontSize = 11.sp)
                }
            }
            if (state.coachMessages.isNotEmpty()) {
                IconButton(onClick = onClearChat) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear", tint = AirColors.TextSecondary)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (!hasKey) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(AirColors.SurfaceElevated)
                    .border(1.dp, accent.primary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .clickable { onOpenCustomize() }
                    .padding(12.dp)
            ) {
                Text(
                    text = "Tap here to paste your free Gemini API key in Customize → AI Coach to activate live coaching.",
                    color = accent.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Quick-prompt chips
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickPrompts.forEach { (label, fullPrompt) ->
                FilterChip(
                    selected = false,
                    onClick = { onAskCoach(fullPrompt) },
                    label = { Text(label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = AirColors.Surface,
                        labelColor = AirColors.TextPrimary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Chat transcript
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.coachMessages.isEmpty()) {
                item {
                    TelemetryCard {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("READY FOR TELEMETRY ANALYSIS", color = accent.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Tap a quick prompt above or ask anything—e.g. \"Should I lift heavy or do Zone 2 today?\" or \"Why did my HRV jump +${state.scores.autonomic.hrvDeltaMs}ms?\"",
                                color = AirColors.TextSecondary,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }
            } else {
                items(state.coachMessages) { msg ->
                    val bg = if (msg.isUser) accent.primary.copy(alpha = 0.16f) else AirColors.Surface
                    val border = if (msg.isUser) accent.primary.copy(alpha = 0.45f) else AirColors.Border
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(bg)
                            .border(1.dp, border, RoundedCornerShape(16.dp))
                            .padding(12.dp)
                    ) {
                        Column {
                            Text(
                                text = (if (msg.isUser) "YOU" else "AIRPULSE COACH") + " • ${msg.timestampLabel}",
                                color = if (msg.isUser) accent.primary else AirColors.TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = msg.text,
                                color = AirColors.TextPrimary,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }
            }

            if (state.isCoachLoading) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = accent.primary, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Analyzing your Fitbit Air data...", color = AirColors.TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Message composer
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ask about your recovery, sleep, or workout...", fontSize = 12.sp, color = AirColors.TextSecondary) },
                modifier = Modifier.weight(1f),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent.primary,
                    unfocusedBorderColor = AirColors.Border,
                    focusedTextColor = AirColors.TextPrimary,
                    unfocusedTextColor = AirColors.TextPrimary,
                    focusedContainerColor = AirColors.Surface,
                    unfocusedContainerColor = AirColors.Surface
                )
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    if (input.isNotBlank()) {
                        onAskCoach(input)
                        input = ""
                    }
                },
                enabled = !state.isCoachLoading && input.isNotBlank()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send",
                    tint = if (input.isNotBlank()) accent.primary else AirColors.TextSecondary
                )
            }
        }
    }
}

private data class Quint<A, B, C, D, E>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E)
