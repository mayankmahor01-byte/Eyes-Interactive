package com.mayank.eyesinteractive.ui.studio

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mayank.eyesinteractive.data.EyesSettings
import com.mayank.eyesinteractive.island.DemoTrigger
import com.mayank.eyesinteractive.island.DynamicIslandPill
import com.mayank.eyesinteractive.island.IslandMode
import com.mayank.eyesinteractive.island.IslandState
import com.mayank.eyesinteractive.island.IslandStateController
import com.mayank.eyesinteractive.ui.components.GlassBadge
import com.mayank.eyesinteractive.ui.components.GlassCard
import com.mayank.eyesinteractive.ui.components.GlassPillButton
import com.mayank.eyesinteractive.ui.components.LiquidGlassBackground
import com.mayank.eyesinteractive.ui.theme.LocalLiquidGlassTokens

/**
 * Apple-style 4-step interactive onboarding wizard verifying LSPosed/KernelSU activation,
 * Android overlay/listener permissions, and punch-hole calibration.
 */
@Composable
fun OnboardingWizard(
    settings: EyesSettings,
    status: EnvironmentStatus,
    islandState: IslandState,
    islandMode: IslandMode,
    onRefreshStatus: () -> Unit,
    onGrantOverlay: () -> Unit,
    onGrantNotifListener: () -> Unit,
    onGrantAccessibility: () -> Unit,
    onRequestRuntimePermissions: () -> Unit,
    onUpdateOffsetY: (Float) -> Unit,
    onFinish: () -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    var step by remember { mutableIntStateOf(0) }

    LiquidGlassBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassBadge("Setup • Step ${step + 1} of 4", tokens.accentPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(4) { idx ->
                            Box(
                                modifier = Modifier
                                    .width(if (idx == step) 22.dp else 7.dp)
                                    .height(7.dp)
                                    .background(
                                        if (idx == step) tokens.accentPrimary else tokens.textSecondary.copy(alpha = 0.3f),
                                        CircleShape
                                    )
                            )
                        }
                    }
                }

                AnimatedContent(targetState = step, label = "onboardingStep") { currentStep ->
                    when (currentStep) {
                        0 -> WelcomeStep(settings)
                        1 -> RootHookStep(status, onRefreshStatus)
                        2 -> PermissionsStep(
                            status = status,
                            onRefreshStatus = onRefreshStatus,
                            onGrantOverlay = onGrantOverlay,
                            onGrantNotifListener = onGrantNotifListener,
                            onGrantAccessibility = onGrantAccessibility,
                            onRequestRuntimePermissions = onRequestRuntimePermissions
                        )
                        else -> CalibrationPreviewStep(
                            settings = settings,
                            islandState = islandState,
                            islandMode = islandMode,
                            onUpdateOffsetY = onUpdateOffsetY
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0) {
                    GlassPillButton(
                        text = "Back",
                        icon = Icons.Rounded.ArrowBack,
                        highlighted = false,
                        onClick = { step-- }
                    )
                } else {
                    GlassPillButton(
                        text = "Skip",
                        highlighted = false,
                        onClick = onFinish
                    )
                }

                GlassPillButton(
                    text = if (step < 3) "Continue" else "Launch Studio",
                    icon = Icons.Rounded.ArrowForward,
                    highlighted = true,
                    onClick = {
                        if (step < 3) {
                            onRefreshStatus()
                            step++
                        } else {
                            onFinish()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun WelcomeStep(settings: EyesSettings) {
    val tokens = LocalLiquidGlassTokens.current
    GlassCard(elevated = true) {
        Icon(Icons.Rounded.AutoAwesome, null, tint = tokens.accentPrimary, modifier = Modifier.size(32.dp))
        Spacer(Modifier.height(14.dp))
        Text(settings.customBrandTitle, style = MaterialTheme.typography.displaySmall, color = tokens.textPrimary)
        Spacer(Modifier.height(6.dp))
        Text(
            "Apple × OnePlus Liquid Glass Edition • by Mayank",
            style = MaterialTheme.typography.titleMedium,
            color = tokens.accentPrimary
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "Welcome to your system-wide Dynamic Island, SystemUI heads-up replacement, and 60fps Live Home-Screen Icon engine crafted for Android 15/16.",
            style = MaterialTheme.typography.bodyLarge,
            color = tokens.textSecondary
        )
    }
}

@Composable
private fun RootHookStep(status: EnvironmentStatus, onRefresh: () -> Unit) {
    val tokens = LocalLiquidGlassTokens.current
    GlassCard(elevated = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Security, null, tint = tokens.accentPrimary, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(10.dp))
            Text("KernelSU Next & LSPosed", style = MaterialTheme.typography.headlineMedium, color = tokens.textPrimary)
        }
        Spacer(Modifier.height(12.dp))
        GlassBadge(
            label = if (status.isLsposedActive) "LSPosed Module Active" else "LSPosed Inactive (Fallback Mode Ready)",
            accentColor = if (status.isLsposedActive) Color(0xFF30D158) else Color(0xFFFF9F0A)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            if (status.isLsposedActive) {
                "SystemUI heads-up suppression and 60fps Launcher BubbleTextView live icon hooks are active."
            } else {
                "Enable Eyes Interactive inside LSPosed Manager and scope SystemUI + your Launcher (OnePlus Launcher / Launcher3), then reboot. Non-rooted fallback (Overlay + 1x1 Clock Widget + Icon Aliases) still works immediately."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textSecondary
        )
        Spacer(Modifier.height(14.dp))
        GlassPillButton(text = "Re-check Hook Status", highlighted = false, onClick = onRefresh)
    }
}

@Composable
private fun PermissionsStep(
    status: EnvironmentStatus,
    onRefreshStatus: () -> Unit,
    onGrantOverlay: () -> Unit,
    onGrantNotifListener: () -> Unit,
    onGrantAccessibility: () -> Unit,
    onRequestRuntimePermissions: () -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    GlassCard(elevated = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Layers, null, tint = tokens.accentPrimary, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(10.dp))
            Text("System Permissions", style = MaterialTheme.typography.headlineMedium, color = tokens.textPrimary)
        }
        Spacer(Modifier.height(12.dp))
        PermissionCheckRow("Display Over Other Apps", "Renders Dynamic Island above status bar", status.isOverlayGranted, onGrantOverlay)
        PermissionCheckRow("Notification Access", "Live music, album art Palette & alerts", status.isNotificationListenerEnabled, onGrantNotifListener)
        PermissionCheckRow("Accessibility Fallback", "Enhanced pill awareness without hooks", status.isAccessibilityEnabled, onGrantAccessibility)
        PermissionCheckRow("Notifications & Bluetooth", "Charging/service & Buds battery popups", status.isNotificationsGranted && status.isBluetoothGranted, onRequestRuntimePermissions)
        Spacer(Modifier.height(10.dp))
        GlassPillButton(text = "Refresh Permissions", highlighted = false, onClick = onRefreshStatus)
    }
}

@Composable
private fun PermissionCheckRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    onAction: () -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (granted) Color(0xFF30D158) else tokens.textSecondary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
            }
        }
        if (!granted) {
            Spacer(Modifier.width(8.dp))
            GlassPillButton(text = "Grant", horizontalPadding = 12.dp, verticalPadding = 7.dp, onClick = onAction)
        }
    }
}

@Composable
private fun CalibrationPreviewStep(
    settings: EyesSettings,
    islandState: IslandState,
    islandMode: IslandMode,
    onUpdateOffsetY: (Float) -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            DynamicIslandPill(
                state = islandState,
                mode = islandMode,
                settings = settings,
                handler = IslandStateController.interactionHandler,
                onToggleExpand = IslandStateController::toggleExpanded
            )
        }

        GlassCard(elevated = true) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Tune, null, tint = tokens.accentPrimary, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("Quick Punch-Hole Calibration", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
            }
            Spacer(Modifier.height(10.dp))
            Text("Vertical Offset: ${settings.islandOffsetY.toInt()} dp", style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
            Slider(
                value = settings.islandOffsetY,
                onValueChange = onUpdateOffsetY,
                valueRange = 0f..48f,
                colors = SliderDefaults.colors(thumbColor = tokens.accentPrimary, activeTrackColor = tokens.accentPrimary)
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassPillButton(text = "Try Music", onClick = { IslandStateController.triggerDemo(DemoTrigger.MUSIC) })
                GlassPillButton(text = "Try SuperVOOC", highlighted = false, onClick = { IslandStateController.triggerDemo(DemoTrigger.CHARGING) })
            }
        }
    }
}
