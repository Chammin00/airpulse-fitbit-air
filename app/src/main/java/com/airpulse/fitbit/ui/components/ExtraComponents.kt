package com.airpulse.fitbit.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.airpulse.fitbit.data.AutonomicSignal
import com.airpulse.fitbit.data.CircadianSchedule
import com.airpulse.fitbit.ui.theme.AirColors
import kotlinx.coroutines.delay

@Composable
fun BioBatteryAndAutonomicCard(
    bioBattery: Int,
    autonomic: AutonomicSignal,
    accent: Color
) {
    val signalColor = Color(autonomic.call.colorHex)
    val deltaHrv = if (autonomic.hrvDeltaMs >= 0) "+${autonomic.hrvDeltaMs}ms" else "${autonomic.hrvDeltaMs}ms"
    val deltaRhr = if (autonomic.rhrDeltaBpm >= 0) "+${autonomic.rhrDeltaBpm}" else "${autonomic.rhrDeltaBpm}"

    TelemetryCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.BatteryChargingFull,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("BIO-BATTERY", color = AirColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("$bioBattery%", color = AirColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Black)
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(signalColor.copy(alpha = 0.16f))
                        .border(1.dp, signalColor.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${autonomic.call.badge} • Z ${"%+.1f".format(autonomic.hrvZScore)}",
                        color = signalColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (bioBattery / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = accent,
                trackColor = AirColors.SurfaceElevated
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = autonomic.call.headline,
                    color = AirColors.TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "7d: HRV $deltaHrv | RHR $deltaRhr",
                    color = AirColors.TextSecondary,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
fun CircadianRibbonCard(
    circadian: CircadianSchedule,
    accent: Color
) {
    TelemetryCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "CIRCADIAN ENGINE",
                color = AirColors.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircadianSlot(
                    icon = Icons.Rounded.WbSunny,
                    label = "PEAK FOCUS",
                    value = circadian.peakFocusWindow,
                    tint = accent,
                    modifier = Modifier.weight(1.25f)
                )
                CircadianSlot(
                    icon = Icons.Rounded.LocalCafe,
                    label = "CAFFEINE OFF",
                    value = circadian.caffeineCutoff,
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.weight(0.9f)
                )
                CircadianSlot(
                    icon = Icons.Rounded.NightsStay,
                    label = "BEDTIME",
                    value = circadian.optimalBedtime,
                    tint = Color(0xFFA78BFA),
                    modifier = Modifier.weight(0.9f)
                )
            }
        }
    }
}

@Composable
private fun CircadianSlot(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(AirColors.SurfaceElevated)
            .padding(9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(label, color = AirColors.TextSecondary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, color = AirColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
fun SevenDayBarChart(
    labels: List<String>,
    values: List<Float>,
    baseline: Float,
    unit: String,
    accent: Color
) {
    if (values.isEmpty()) return
    val maxVal = (values.maxOrNull()?.coerceAtLeast(baseline) ?: 100f).coerceAtLeast(1f) * 1.15f

    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp)
        ) {
            val w = size.width
            val h = size.height
            val count = values.size
            val slotW = w / count
            val barW = (slotW * 0.48f).coerceAtMost(30.dp.toPx())

            // 7-day baseline dashed line
            val baseY = (h - (baseline / maxVal) * h).coerceIn(6f, h - 6f)
            drawLine(
                color = AirColors.TextSecondary.copy(alpha = 0.6f),
                start = Offset(0f, baseY),
                end = Offset(w, baseY),
                strokeWidth = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
            )

            values.forEachIndexed { idx, v ->
                val barH = ((v / maxVal) * h).coerceAtLeast(4f)
                val x = idx * slotW + (slotW - barW) / 2f
                val y = h - barH
                val isLast = idx == count - 1
                drawRoundRect(
                    color = if (isLast) accent else accent.copy(alpha = 0.42f),
                    topLeft = Offset(x, y),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            labels.forEachIndexed { idx, lbl ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val v = values.getOrElse(idx) { 0f }
                    Text(
                        text = if (unit == "h") "%.1f".format(v) else "${v.toInt()}",
                        color = if (idx == labels.lastIndex) accent else AirColors.TextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(lbl, color = AirColors.TextSecondary, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
fun HapticBreathingDialog(
    accent: Color,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf("BOX") } // BOX (4-4-4-4) or SLEEP (4-7-8)
    var running by remember { mutableStateOf(false) }
    var phaseIndex by remember { mutableIntStateOf(0) }
    var secondsLeft by remember { mutableIntStateOf(4) }
    var cyclesDone by remember { mutableIntStateOf(0) }

    val phases = if (mode == "BOX") {
        listOf("INHALE" to 4, "HOLD" to 4, "EXHALE" to 4, "HOLD" to 4)
    } else {
        listOf("INHALE" to 4, "HOLD" to 7, "EXHALE" to 8)
    }

    val currentPhase = phases[phaseIndex % phases.size]
    val targetScale = when (currentPhase.first) {
        "INHALE" -> 1.0f
        "HOLD" -> if (phaseIndex % phases.size == 1) 1.0f else 0.45f
        else -> 0.45f
    }

    val animatedScale by animateFloatAsState(
        targetValue = if (running) targetScale else 0.65f,
        animationSpec = tween(durationMillis = (currentPhase.second * 1000).coerceAtLeast(500), easing = LinearEasing),
        label = "breath_orb"
    )

    LaunchedEffect(running, mode) {
        if (!running) {
            phaseIndex = 0
            secondsLeft = phases[0].second
            return@LaunchedEffect
        }
        while (running) {
            val (label, duration) = phases[phaseIndex % phases.size]
            pulseHaptic(context, if (label == "INHALE") 70L else 40L)
            for (s in duration downTo 1) {
                secondsLeft = s
                delay(1000L)
            }
            phaseIndex = (phaseIndex + 1) % phases.size
            if (phaseIndex == 0) cyclesDone++
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(AirColors.Surface)
                .border(1.dp, AirColors.Border, RoundedCornerShape(24.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("HRV BREATHING PACER", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = AirColors.TextSecondary)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = mode == "BOX",
                    onClick = { mode = "BOX"; running = false; phaseIndex = 0 },
                    label = { Text("Box 4-4-4-4") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.copy(alpha = 0.2f),
                        selectedLabelColor = accent
                    )
                )
                FilterChip(
                    selected = mode == "SLEEP",
                    onClick = { mode = "SLEEP"; running = false; phaseIndex = 0 },
                    label = { Text("Sleep 4-7-8") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.copy(alpha = 0.2f),
                        selectedLabelColor = accent
                    )
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(180.dp)) {
                Canvas(modifier = Modifier.size(180.dp)) {
                    val maxR = size.minDimension / 2f
                    drawCircle(color = accent.copy(alpha = 0.14f), radius = maxR * animatedScale)
                    drawCircle(
                        color = accent,
                        radius = maxR * animatedScale,
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (running) currentPhase.first else "READY",
                        color = AirColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp
                    )
                    if (running) {
                        Text(
                            text = "${secondsLeft}s",
                            color = accent,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Cycles completed: $cyclesDone • Haptic pulse on phase change",
                color = AirColors.TextSecondary,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { running = !running },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (running) "Pause Session" else "Start Haptic Pacer", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun pulseHaptic(context: Context, durationMs: Long) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            val v = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        }
    }
}
