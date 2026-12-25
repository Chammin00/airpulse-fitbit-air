package com.airpulse.fitbit

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.viewmodel.compose.viewModel
import com.airpulse.fitbit.data.HealthConnectManager
import com.airpulse.fitbit.ui.AirPulseViewModel
import com.airpulse.fitbit.ui.screens.CoachScreen
import com.airpulse.fitbit.ui.screens.CustomizeScreen
import com.airpulse.fitbit.ui.screens.SleepScreen
import com.airpulse.fitbit.ui.screens.TodayScreen
import com.airpulse.fitbit.ui.screens.TrendsScreen
import com.airpulse.fitbit.ui.theme.AirColors
import com.airpulse.fitbit.ui.theme.AirPulseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AirPulseApp()
        }
    }
}

private data class NavTab(val label: String, val icon: ImageVector)

@Composable
fun AirPulseApp(vm: AirPulseViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val hcPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        vm.onPermissionsResult(granted)
    }

    var pendingNotifAction by rememberSaveable { mutableStateOf("") }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        when (pendingNotifAction) {
            "PILL" -> vm.updateConfig { copy(lockScreenPillEnabled = granted) }
            "MILESTONE" -> vm.updateConfig { copy(stepMilestoneEnabled = granted) }
            "LIVE_WALK" -> vm.updateConfig { copy(stepMilestoneLiveWatch = granted) }
            "TEST_STEP" -> if (granted) vm.sendTestStepMilestone()
        }
        pendingNotifAction = ""
    }

    val requestHcPermissions = {
        hcPermissionLauncher.launch(HealthConnectManager.REQUEST_PERMISSIONS_WITH_BACKGROUND)
    }

    val tabs = listOf(
        NavTab("Today", Icons.Rounded.MonitorHeart),
        NavTab("Trends", Icons.Rounded.ShowChart),
        NavTab("Sleep", Icons.Rounded.Bedtime),
        NavTab("Coach", Icons.Rounded.AutoAwesome),
        NavTab("Studio", Icons.Rounded.Tune)
    )

    AirPulseTheme(accent = state.config.accent) {
        Scaffold(
            containerColor = AirColors.Black,
            bottomBar = {
                NavigationBar(
                    containerColor = AirColors.Surface,
                    tonalElevation = 0.dp
                ) {
                    tabs.forEachIndexed { idx, tab ->
                        NavigationBarItem(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = state.config.accent.primary,
                                selectedTextColor = state.config.accent.primary,
                                unselectedIconColor = AirColors.TextSecondary,
                                unselectedTextColor = AirColors.TextSecondary,
                                indicatorColor = state.config.accent.primary.copy(alpha = 0.14f)
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (selectedTab) {
                    0 -> TodayScreen(
                        state = state,
                        onSync = {
                            if (state.config.useDemoMode) vm.toggleDemoMode(true) else vm.syncLiveTelemetry()
                        },
                        onRequestPermissions = requestHcPermissions,
                        onOpenCustomize = { selectedTab = 4 }
                    )
                    1 -> TrendsScreen(state = state)
                    2 -> SleepScreen(state = state)
                    3 -> CoachScreen(
                        state = state,
                        onAskCoach = { vm.askGeminiCoach(it) },
                        onClearChat = { vm.clearCoachChat() },
                        onOpenCustomize = { selectedTab = 4 }
                    )
                    4 -> CustomizeScreen(
                        state = state,
                        onUpdateConfig = { vm.updateConfig(it) },
                        onToggleDemoMode = { vm.toggleDemoMode(it) },
                        onToggleLockScreenPill = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                pendingNotifAction = "PILL"
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                vm.updateConfig { copy(lockScreenPillEnabled = enabled) }
                            }
                        },
                        onToggleStepMilestones = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                pendingNotifAction = "MILESTONE"
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                vm.updateConfig { copy(stepMilestoneEnabled = enabled) }
                            }
                        },
                        onToggleLiveWalkWatch = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                pendingNotifAction = "LIVE_WALK"
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                vm.updateConfig { copy(stepMilestoneLiveWatch = enabled) }
                            }
                        },
                        onTestStepAlert = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                pendingNotifAction = "TEST_STEP"
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                vm.sendTestStepMilestone()
                            }
                        },
                        onForceRefreshWidgets = { vm.forceRefreshWidgets() },
                        onRequestPermissions = requestHcPermissions,
                        onSyncNow = { vm.syncLiveTelemetry() },
                        onExportJson = {
                            val json = vm.buildExportJson()
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "AirPulse v1.1 Fitbit Air Telemetry")
                                putExtra(Intent.EXTRA_TEXT, json)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Export Telemetry JSON"))
                        },
                        onResetDefaults = { vm.resetConfigDefaults() }
                    )
                }
            }
        }
    }
}
