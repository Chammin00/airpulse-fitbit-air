package com.airpulse.fitbit.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.airpulse.fitbit.data.CoachMessage
import com.airpulse.fitbit.data.ComputedScores
import com.airpulse.fitbit.data.ConfigRepository
import com.airpulse.fitbit.data.DemoTelemetryProvider
import com.airpulse.fitbit.data.GeminiCoachClient
import com.airpulse.fitbit.data.HealthConnectManager
import com.airpulse.fitbit.data.HealthConnectStatus
import com.airpulse.fitbit.data.ScoringEngine
import com.airpulse.fitbit.data.TelemetrySnapshot
import com.airpulse.fitbit.data.UserConfig
import com.airpulse.fitbit.widget.AirPulseWidgetUpdater
import com.airpulse.fitbit.widget.StepMilestoneEngine
import com.airpulse.fitbit.widget.TelemetryNotificationManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class AirPulseUiState(
    val config: UserConfig,
    val snapshot: TelemetrySnapshot,
    val scores: ComputedScores,
    val hcStatus: HealthConnectStatus = HealthConnectStatus.UNAVAILABLE,
    val hasPermissions: Boolean = false,
    val isSyncing: Boolean = false,
    val statusNote: String? = null,
    val coachMessages: List<CoachMessage> = emptyList(),
    val isCoachLoading: Boolean = false
)

class AirPulseViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application
    private val configRepo = ConfigRepository(application)
    val healthManager = HealthConnectManager(application)

    private val initialConfig = configRepo.load()
    private val initialSnapshot = DemoTelemetryProvider.createSnapshot()
    private val initialScores = ScoringEngine.compute(initialSnapshot, initialConfig)

    private val _uiState = MutableStateFlow(
        AirPulseUiState(
            config = initialConfig,
            snapshot = initialSnapshot,
            scores = initialScores,
            hcStatus = healthManager.getStatus()
        )
    )
    val uiState: StateFlow<AirPulseUiState> = _uiState.asStateFlow()

    init {
        pushToWidgetsAndNotification(initialSnapshot, initialConfig, initialScores)
        refreshHealthConnectState()
    }

    private fun pushToWidgetsAndNotification(
        snapshot: TelemetrySnapshot,
        config: UserConfig,
        scores: ComputedScores
    ) {
        configRepo.saveWidgetCache(ScoringEngine.toWidgetCache(snapshot, config, scores))
        AirPulseWidgetUpdater.updateAll(app)
        if (config.lockScreenPillEnabled) {
            TelemetryNotificationManager.showOrUpdate(app, snapshot, scores)
        } else {
            TelemetryNotificationManager.dismiss(app)
        }
        StepMilestoneEngine.syncBackgroundSchedules(app, config)
        if (!snapshot.isDemoData) {
            StepMilestoneEngine.evaluateAndNotify(app, snapshot.steps, config)
        }
    }

    fun sendTestStepMilestone() {
        val s = _uiState.value
        StepMilestoneEngine.evaluateAndNotify(app, s.snapshot.steps, s.config, forceTest = true)
        _uiState.update {
            it.copy(statusNote = "Sent test ${s.config.stepMilestoneInterval}-step notification!")
        }
    }

    fun refreshHealthConnectState() {
        viewModelScope.launch {
            val status = healthManager.getStatus()
            val granted = if (status == HealthConnectStatus.AVAILABLE) {
                healthManager.hasAllPermissions()
            } else false

            _uiState.update { it.copy(hcStatus = status, hasPermissions = granted) }

            if (granted && !_uiState.value.config.useDemoMode) {
                syncLiveTelemetry()
            }
        }
    }

    fun onPermissionsResult(granted: Set<String>) {
        val allGranted = granted.containsAll(HealthConnectManager.REQUIRED_PERMISSIONS)
        _uiState.update { it.copy(hasPermissions = allGranted) }
        if (allGranted) {
            updateConfig { copy(useDemoMode = false) }
            syncLiveTelemetry()
        } else {
            _uiState.update {
                it.copy(statusNote = "Health Connect permissions not fully granted. Staying in Demo Mode.")
            }
        }
    }

    fun syncLiveTelemetry() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, statusNote = null) }
            val live = healthManager.readTelemetrySnapshot()
            if (live != null) {
                val cfg = _uiState.value.config
                val scores = ScoringEngine.compute(live, cfg)
                pushToWidgetsAndNotification(live, cfg, scores)
                _uiState.update {
                    it.copy(
                        snapshot = live,
                        scores = scores,
                        isSyncing = false,
                        statusNote = if (live.currentHr == 0 && live.steps == 0L) {
                            "Health Connect linked, but no recent Fitbit Air records found yet. Open Google Health to sync."
                        } else {
                            "Live Fitbit Air telemetry & home-screen widgets synced."
                        }
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        statusNote = "Could not read Health Connect data. Check permissions or toggle Demo Mode."
                    )
                }
            }
        }
    }

    fun toggleDemoMode(enabled: Boolean) {
        updateConfig { copy(useDemoMode = enabled) }
        if (enabled) {
            val demo = DemoTelemetryProvider.createSnapshot()
            val cfg = _uiState.value.config
            val scores = ScoringEngine.compute(demo, cfg)
            pushToWidgetsAndNotification(demo, cfg, scores)
            _uiState.update {
                it.copy(
                    snapshot = demo,
                    scores = scores,
                    statusNote = "Demo telemetry active — sliders & widgets updated."
                )
            }
        } else {
            if (_uiState.value.hasPermissions) {
                syncLiveTelemetry()
            } else {
                _uiState.update {
                    it.copy(statusNote = "Grant Health Connect permissions to load live Fitbit Air data.")
                }
            }
        }
    }

    fun updateConfig(transform: UserConfig.() -> UserConfig) {
        val updated = _uiState.value.config.transform()
        configRepo.save(updated)
        val snap = _uiState.value.snapshot
        val newScores = ScoringEngine.compute(snap, updated)
        pushToWidgetsAndNotification(snap, updated, newScores)
        _uiState.update {
            it.copy(config = updated, scores = newScores)
        }
    }

    fun forceRefreshWidgets() {
        val s = _uiState.value
        pushToWidgetsAndNotification(s.snapshot, s.config, s.scores)
        _uiState.update { it.copy(statusNote = "Home-screen widgets refreshed.") }
    }

    fun resetConfigDefaults() {
        val prev = _uiState.value.config
        val defaults = UserConfig(
            useDemoMode = prev.useDemoMode,
            geminiApiKey = prev.geminiApiKey
        )
        configRepo.save(defaults)
        val snap = _uiState.value.snapshot
        val newScores = ScoringEngine.compute(snap, defaults)
        pushToWidgetsAndNotification(snap, defaults, newScores)
        _uiState.update {
            it.copy(
                config = defaults,
                scores = newScores,
                statusNote = "Customization reset to defaults (API key preserved)."
            )
        }
    }

    fun askGeminiCoach(prompt: String) {
        val clean = prompt.trim()
        if (clean.isBlank() || _uiState.value.isCoachLoading) return
        val nowStr = LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a"))

        _uiState.update {
            it.copy(
                coachMessages = it.coachMessages + CoachMessage(true, clean, nowStr),
                isCoachLoading = true
            )
        }

        viewModelScope.launch {
            val s = _uiState.value
            val result = GeminiCoachClient.askCoach(
                apiKey = s.config.geminiApiKey,
                userPrompt = clean,
                snapshot = s.snapshot,
                scores = s.scores,
                config = s.config
            )
            val replyTime = LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a"))
            val replyText = result.getOrElse { err ->
                "Unable to reach Gemini Coach: ${err.message ?: "Unknown error"}"
            }
            _uiState.update {
                it.copy(
                    coachMessages = it.coachMessages + CoachMessage(false, replyText, replyTime),
                    isCoachLoading = false
                )
            }
        }
    }

    fun clearCoachChat() {
        _uiState.update { it.copy(coachMessages = emptyList()) }
    }

    fun buildExportJson(): String {
        val state = _uiState.value
        return ScoringEngine.exportSnapshotJson(state.snapshot, state.config, state.scores)
    }
}
