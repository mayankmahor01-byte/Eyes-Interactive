package com.mayank.eyesinteractive

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.mayank.eyesinteractive.data.EyesSettings
import com.mayank.eyesinteractive.data.SettingsRepository
import com.mayank.eyesinteractive.island.IslandStateController
import com.mayank.eyesinteractive.service.DynamicIslandOverlayService
import com.mayank.eyesinteractive.ui.studio.OnboardingWizard
import com.mayank.eyesinteractive.ui.studio.PermissionStatusHelper
import com.mayank.eyesinteractive.ui.studio.StudioDashboard
import com.mayank.eyesinteractive.ui.theme.EyesInteractiveTheme
import com.mayank.eyesinteractive.widget.LauncherAliasManager
import kotlinx.coroutines.launch

/**
 * Primary host Activity coordinating the Apple-style Onboarding Wizard and the
 * Commercial Studio Control Center.
 */
class MainActivity : ComponentActivity() {

    private lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        settingsRepository = SettingsRepository(applicationContext)

        setContent {
            val scope = rememberCoroutineScope()
            val settings by settingsRepository.settingsFlow.collectAsState(initial = EyesSettings())
            val islandState by IslandStateController.state.collectAsState()
            val islandMode by IslandStateController.mode.collectAsState()

            var envStatus by remember { mutableStateOf(PermissionStatusHelper.inspect(this)) }
            var forceWizard by remember { mutableStateOf(false) }

            val runtimePermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                envStatus = PermissionStatusHelper.inspect(this)
            }

            val requestRuntimePerms = {
                val perms = buildList {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    add(Manifest.permission.BLUETOOTH_CONNECT)
                }
                runtimePermissionLauncher.launch(perms.toTypedArray())
            }

            LaunchedEffect(Unit) {
                envStatus = PermissionStatusHelper.inspect(this@MainActivity)
            }

            EyesInteractiveTheme(preset = settings.themePreset) {
                val showWizard = forceWizard || !settings.onboardingCompleted
                if (showWizard) {
                    OnboardingWizard(
                        settings = settings,
                        status = envStatus,
                        islandState = islandState,
                        islandMode = islandMode,
                        onRefreshStatus = { envStatus = PermissionStatusHelper.inspect(this) },
                        onGrantOverlay = { PermissionStatusHelper.openOverlaySettings(this) },
                        onGrantNotifListener = { PermissionStatusHelper.openNotificationListenerSettings(this) },
                        onGrantAccessibility = { PermissionStatusHelper.openAccessibilitySettings(this) },
                        onRequestRuntimePermissions = requestRuntimePerms,
                        onUpdateOffsetY = { y ->
                            scope.launch {
                                settingsRepository.updateCalibration(
                                    settings.islandOffsetX,
                                    y,
                                    settings.islandWidthDp,
                                    settings.islandHeightDp,
                                    settings.islandCornerRadiusDp,
                                    settings.blurIntensityPx
                                )
                            }
                        },
                        onFinish = {
                            forceWizard = false
                            scope.launch { settingsRepository.setOnboardingCompleted(true) }
                        }
                    )
                } else {
                    StudioDashboard(
                        settings = settings,
                        status = envStatus,
                        islandState = islandState,
                        islandMode = islandMode,
                        onToggleOverlay = { enabled ->
                            scope.launch {
                                val refreshed = PermissionStatusHelper.inspect(this@MainActivity)
                                envStatus = refreshed
                                if (enabled && !refreshed.isOverlayGranted) {
                                    PermissionStatusHelper.openOverlaySettings(this@MainActivity)
                                } else {
                                    settingsRepository.setIslandEnabled(enabled)
                                    if (enabled) {
                                        DynamicIslandOverlayService.start(this@MainActivity)
                                    } else {
                                        DynamicIslandOverlayService.stop(this@MainActivity)
                                    }
                                }
                            }
                        },
                        onUpdateCalibration = { x, y, w, h, r, blur ->
                            scope.launch { settingsRepository.updateCalibration(x, y, w, h, r, blur) }
                        },
                        onToggleHeadsUpSuppress = { suppress ->
                            scope.launch { settingsRepository.setSuppressStockHeadsUp(suppress) }
                        },
                        onToggleHaptics = { enabled ->
                            scope.launch { settingsRepository.setHapticsEnabled(enabled) }
                        },
                        onSelectIconStyle = { style ->
                            scope.launch { settingsRepository.updateLiveIconStyle(style) }
                        },
                        onSelectTheme = { preset ->
                            scope.launch {
                                settingsRepository.updateThemePreset(preset)
                                if (!envStatus.isLsposedActive) {
                                    LauncherAliasManager.applyIconForTheme(this@MainActivity, preset)
                                }
                            }
                        },
                        onSelectNavStyle = { nav ->
                            scope.launch { settingsRepository.updateNavStyle(nav) }
                        },
                        onUpdateBranding = { title, mono ->
                            scope.launch { settingsRepository.updateBranding(title, mono) }
                        },
                        onRerunWizard = { forceWizard = true }
                    )
                }
            }
        }
    }
}
