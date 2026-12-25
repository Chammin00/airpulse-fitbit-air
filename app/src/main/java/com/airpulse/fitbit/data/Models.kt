package com.airpulse.fitbit.data

import androidx.compose.ui.graphics.Color

enum class ThemeAccent(
    val displayName: String,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color
) {
    BIO_LIME(
        displayName = "Bio-Lime",
        primary = Color(0xFFB4FF39),
        secondary = Color(0xFF22D3EE),
        tertiary = Color(0xFFA78BFA)
    ),
    OBSIDIAN_CYAN(
        displayName = "Obsidian Cyan",
        primary = Color(0xFF00E5FF),
        secondary = Color(0xFF38BDF8),
        tertiary = Color(0xFF34D399)
    ),
    SOLAR_AMBER(
        displayName = "Solar Amber",
        primary = Color(0xFFFFB020),
        secondary = Color(0xFFFF6B35),
        tertiary = Color(0xFF60A5FA)
    ),
    CRIMSON_PULSE(
        displayName = "Crimson Pulse",
        primary = Color(0xFFFF3B5C),
        secondary = Color(0xFFFF8A5B),
        tertiary = Color(0xFF38BDF8)
    ),
    PURE_MONO(
        displayName = "Stealth Mono",
        primary = Color(0xFFF3F4F6),
        secondary = Color(0xFF9CA3AF),
        tertiary = Color(0xFF6B7280)
    )
}

data class HrPoint(
    val label: String,
    val bpm: Int
)

data class WorkoutEntry(
    val title: String,
    val durationMinutes: Int,
    val avgHr: Int,
    val strainContribution: Float,
    val timeLabel: String
)

data class DailyTrendPoint(
    val dayLabel: String, // e.g., "Mon", "Tue"
    val hrvMs: Int,
    val restingHr: Int,
    val sleepMinutes: Int,
    val steps: Long,
    val recoveryScore: Int
)

data class CircadianSchedule(
    val peakFocusWindow: String,
    val caffeineCutoff: String,
    val optimalBedtime: String
)

enum class AutonomicCall(val badge: String, val headline: String, val colorHex: Long) {
    PUSH("PUSH", "Cleared for HIIT / Heavy PRs", 0xFF22C55E),
    BUILD("BUILD", "Steady Zone 2–3 Aerobic Work", 0xFFF59E0B),
    RESTORE("RESTORE", "Active Recovery & Mobility", 0xFFFF4D6D)
}

data class AutonomicSignal(
    val call: AutonomicCall,
    val hrvZScore: Float,
    val hrvDeltaMs: Int,
    val rhrDeltaBpm: Int,
    val baselineHrvMs: Int,
    val baselineRhrBpm: Int
)

data class TelemetrySnapshot(
    val currentHr: Int,
    val restingHr: Int,
    val hrvMs: Int,
    val spo2Percent: Double,
    val sleepTotalMinutes: Int,
    val sleepDeepMinutes: Int,
    val sleepRemMinutes: Int,
    val sleepLightMinutes: Int,
    val sleepAwakeMinutes: Int,
    val steps: Long,
    val activeCalories: Int,
    val hrSeries: List<HrPoint>,
    val hrZoneMinutes: List<Int>,
    val workouts: List<WorkoutEntry>,
    val weeklyTrend: List<DailyTrendPoint>,
    val isDemoData: Boolean,
    val lastSyncedLabel: String
)

data class UserConfig(
    val accent: ThemeAccent = ThemeAccent.BIO_LIME,
    val hrvWeight: Float = 0.40f,
    val sleepWeight: Float = 0.35f,
    val rhrWeight: Float = 0.15f,
    val spo2Weight: Float = 0.10f,
    val sleepTargetHours: Float = 8.0f,
    val stepGoal: Int = 10000,
    val strainTarget: Float = 14.0f,
    val highHrAlert: Int = 175,
    val lowHrAlert: Int = 44,
    val wristPreference: String = "Non-Dominant",
    val useDemoMode: Boolean = true,
    val showHrChart: Boolean = true,
    val showVitalsGrid: Boolean = true,
    val showSleepCard: Boolean = true,
    val showWorkoutsCard: Boolean = true,
    val showCoachBanner: Boolean = true,
    val lockScreenPillEnabled: Boolean = false,
    val stepMilestoneEnabled: Boolean = true,
    val stepMilestoneInterval: Int = 300,
    val stepMilestoneLiveWatch: Boolean = false,
    val geminiApiKey: String = ""
)

data class ComputedScores(
    val recoveryScore: Int,
    val recoveryTier: String,
    val bioBattery: Int,
    val strainScore: Float,
    val sleepPerformance: Int,
    val sleepEfficiency: Int,
    val sleepDebtMinutes: Int,
    val hrvComponent: Int,
    val sleepComponent: Int,
    val rhrComponent: Int,
    val spo2Component: Int,
    val autonomic: AutonomicSignal,
    val circadian: CircadianSchedule,
    val coachBrief: String
)

data class CoachMessage(
    val isUser: Boolean,
    val text: String,
    val timestampLabel: String
)

data class WidgetCache(
    val recoveryScore: Int = 84,
    val recoveryTier: String = "PEAK",
    val bioBattery: Int = 78,
    val strainScore: Float = 11.4f,
    val strainTarget: Float = 14.0f,
    val sleepMinutes: Int = 462,
    val sleepEfficiency: Int = 95,
    val hrvMs: Int = 74,
    val hrvDeltaMs: Int = 6,
    val restingHr: Int = 53,
    val currentHr: Int = 63,
    val spo2Percent: Double = 98.2,
    val steps: Long = 9420,
    val stepGoal: Int = 10000,
    val autonomicBadge: String = "PUSH",
    val isDemo: Boolean = true,
    val syncedLabel: String = "Demo Telemetry"
)

enum class HealthConnectStatus {
    AVAILABLE,
    UPDATE_REQUIRED,
    UNAVAILABLE
}
