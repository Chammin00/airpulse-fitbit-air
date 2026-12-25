package com.airpulse.fitbit.data

import android.content.Context

class ConfigRepository(context: Context) {
    private val prefs = context.getSharedPreferences("airpulse_config_v1", Context.MODE_PRIVATE)
    private val widgetPrefs = context.getSharedPreferences("airpulse_widget_cache_v1", Context.MODE_PRIVATE)

    fun load(): UserConfig {
        val accentName = prefs.getString("accent", ThemeAccent.BIO_LIME.name)
        val accent = ThemeAccent.entries.firstOrNull { it.name == accentName } ?: ThemeAccent.BIO_LIME

        return UserConfig(
            accent = accent,
            hrvWeight = prefs.getFloat("hrvWeight", 0.40f),
            sleepWeight = prefs.getFloat("sleepWeight", 0.35f),
            rhrWeight = prefs.getFloat("rhrWeight", 0.15f),
            spo2Weight = prefs.getFloat("spo2Weight", 0.10f),
            sleepTargetHours = prefs.getFloat("sleepTargetHours", 8.0f),
            stepGoal = prefs.getInt("stepGoal", 10000),
            strainTarget = prefs.getFloat("strainTarget", 14.0f),
            highHrAlert = prefs.getInt("highHrAlert", 175),
            lowHrAlert = prefs.getInt("lowHrAlert", 44),
            wristPreference = prefs.getString("wristPreference", "Non-Dominant") ?: "Non-Dominant",
            useDemoMode = prefs.getBoolean("useDemoMode", true),
            showHrChart = prefs.getBoolean("showHrChart", true),
            showVitalsGrid = prefs.getBoolean("showVitalsGrid", true),
            showSleepCard = prefs.getBoolean("showSleepCard", true),
            showWorkoutsCard = prefs.getBoolean("showWorkoutsCard", true),
            showCoachBanner = prefs.getBoolean("showCoachBanner", true),
            lockScreenPillEnabled = prefs.getBoolean("lockScreenPillEnabled", false),
            stepMilestoneEnabled = prefs.getBoolean("stepMilestoneEnabled", true),
            stepMilestoneInterval = prefs.getInt("stepMilestoneInterval", 300),
            stepMilestoneLiveWatch = prefs.getBoolean("stepMilestoneLiveWatch", false),
            geminiApiKey = prefs.getString("geminiApiKey", "") ?: ""
        )
    }

    fun save(config: UserConfig) {
        prefs.edit()
            .putString("accent", config.accent.name)
            .putFloat("hrvWeight", config.hrvWeight)
            .putFloat("sleepWeight", config.sleepWeight)
            .putFloat("rhrWeight", config.rhrWeight)
            .putFloat("spo2Weight", config.spo2Weight)
            .putFloat("sleepTargetHours", config.sleepTargetHours)
            .putInt("stepGoal", config.stepGoal)
            .putFloat("strainTarget", config.strainTarget)
            .putInt("highHrAlert", config.highHrAlert)
            .putInt("lowHrAlert", config.lowHrAlert)
            .putString("wristPreference", config.wristPreference)
            .putBoolean("useDemoMode", config.useDemoMode)
            .putBoolean("showHrChart", config.showHrChart)
            .putBoolean("showVitalsGrid", config.showVitalsGrid)
            .putBoolean("showSleepCard", config.showSleepCard)
            .putBoolean("showWorkoutsCard", config.showWorkoutsCard)
            .putBoolean("showCoachBanner", config.showCoachBanner)
            .putBoolean("lockScreenPillEnabled", config.lockScreenPillEnabled)
            .putBoolean("stepMilestoneEnabled", config.stepMilestoneEnabled)
            .putInt("stepMilestoneInterval", config.stepMilestoneInterval)
            .putBoolean("stepMilestoneLiveWatch", config.stepMilestoneLiveWatch)
            .putString("geminiApiKey", config.geminiApiKey)
            .apply()
    }

    fun saveWidgetCache(cache: WidgetCache) {
        widgetPrefs.edit()
            .putInt("recoveryScore", cache.recoveryScore)
            .putString("recoveryTier", cache.recoveryTier)
            .putInt("bioBattery", cache.bioBattery)
            .putFloat("strainScore", cache.strainScore)
            .putFloat("strainTarget", cache.strainTarget)
            .putInt("sleepMinutes", cache.sleepMinutes)
            .putInt("sleepEfficiency", cache.sleepEfficiency)
            .putInt("hrvMs", cache.hrvMs)
            .putInt("hrvDeltaMs", cache.hrvDeltaMs)
            .putInt("restingHr", cache.restingHr)
            .putInt("currentHr", cache.currentHr)
            .putFloat("spo2Percent", cache.spo2Percent.toFloat())
            .putLong("steps", cache.steps)
            .putInt("stepGoal", cache.stepGoal)
            .putString("autonomicBadge", cache.autonomicBadge)
            .putBoolean("isDemo", cache.isDemo)
            .putString("syncedLabel", cache.syncedLabel)
            .apply()
    }

    fun getLastNotifiedMilestone(dateKey: String): Long {
        val savedDate = prefs.getString("milestone_date", "")
        return if (savedDate == dateKey) prefs.getLong("milestone_steps", 0L) else 0L
    }

    fun saveLastNotifiedMilestone(dateKey: String, steps: Long) {
        prefs.edit()
            .putString("milestone_date", dateKey)
            .putLong("milestone_steps", steps)
            .apply()
    }

    fun loadWidgetCache(): WidgetCache = WidgetCache(
        recoveryScore = widgetPrefs.getInt("recoveryScore", 84),
        recoveryTier = widgetPrefs.getString("recoveryTier", "PEAK") ?: "PEAK",
        bioBattery = widgetPrefs.getInt("bioBattery", 78),
        strainScore = widgetPrefs.getFloat("strainScore", 11.4f),
        strainTarget = widgetPrefs.getFloat("strainTarget", 14.0f),
        sleepMinutes = widgetPrefs.getInt("sleepMinutes", 462),
        sleepEfficiency = widgetPrefs.getInt("sleepEfficiency", 95),
        hrvMs = widgetPrefs.getInt("hrvMs", 74),
        hrvDeltaMs = widgetPrefs.getInt("hrvDeltaMs", 6),
        restingHr = widgetPrefs.getInt("restingHr", 53),
        currentHr = widgetPrefs.getInt("currentHr", 63),
        spo2Percent = widgetPrefs.getFloat("spo2Percent", 98.2f).toDouble(),
        steps = widgetPrefs.getLong("steps", 9420),
        stepGoal = widgetPrefs.getInt("stepGoal", 10000),
        autonomicBadge = widgetPrefs.getString("autonomicBadge", "PUSH") ?: "PUSH",
        isDemo = widgetPrefs.getBoolean("isDemo", true),
        syncedLabel = widgetPrefs.getString("syncedLabel", "Demo Telemetry") ?: "Demo Telemetry"
    )
}
