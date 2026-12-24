package com.airpulse.fitbit.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.airpulse.fitbit.data.ThemeAccent

object AirColors {
    val Black = Color(0xFF000000)
    val Surface = Color(0xFF0C1015)
    val SurfaceElevated = Color(0xFF141A22)
    val Border = Color(0xFF222B36)
    val TextPrimary = Color(0xFFF4F7FA)
    val TextSecondary = Color(0xFF8B98A8)
    val DeepSleep = Color(0xFF6366F1)
    val RemSleep = Color(0xFF22D3EE)
    val LightSleep = Color(0xFF3B82F6)
    val AwakeSleep = Color(0xFFF59E0B)
    val Danger = Color(0xFFFF4D6D)
}

@Composable
fun AirPulseTheme(
    accent: ThemeAccent,
    content: @Composable () -> Unit
) {
    val scheme = darkColorScheme(
        primary = accent.primary,
        onPrimary = Color(0xFF06080A),
        secondary = accent.secondary,
        onSecondary = Color(0xFF06080A),
        tertiary = accent.tertiary,
        background = AirColors.Black,
        onBackground = AirColors.TextPrimary,
        surface = AirColors.Surface,
        onSurface = AirColors.TextPrimary,
        surfaceVariant = AirColors.SurfaceElevated,
        onSurfaceVariant = AirColors.TextSecondary,
        outline = AirColors.Border
    )

    MaterialTheme(
        colorScheme = scheme,
        content = content
    )
}
