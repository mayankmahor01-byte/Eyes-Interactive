package com.mayank.eyesinteractive.ui.studio

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.mayank.eyesinteractive.data.EyesSettings
import com.mayank.eyesinteractive.hook.LiveEyesIconDrawable
import com.mayank.eyesinteractive.island.DemoTrigger
import com.mayank.eyesinteractive.island.DynamicIslandPill
import com.mayank.eyesinteractive.island.IslandMode
import com.mayank.eyesinteractive.island.IslandState
import com.mayank.eyesinteractive.island.IslandStateController
import com.mayank.eyesinteractive.ui.components.GlassBadge
import com.mayank.eyesinteractive.ui.components.GlassCard
import com.mayank.eyesinteractive.ui.components.GlassPillButton
import com.mayank.eyesinteractive.ui.components.LiquidGlassBackground
import com.mayank.eyesinteractive.ui.components.liquidGlassSurface
import com.mayank.eyesinteractive.ui.theme.EyesThemePreset
import com.mayank.eyesinteractive.ui.theme.LiveIconStyle
import com.mayank.eyesinteractive.ui.theme.LocalLiquidGlassTokens
import com.mayank.eyesinteractive.ui.theme.NavStyle
import com.mayank.eyesinteractive.widget.LiveClockWidgetProvider

enum class StudioTab(val label: String, val icon: ImageVector) {
    SANDBOX("Sandbox", Icons.Rounded.PlayCircle),
    CALIBRATE("Calibrate", Icons.Rounded.Tune),
    LIVE_ICON("Live Icon", Icons.Rounded.AutoAwesome),
    THEMES("Studio", Icons.Rounded.Palette)
}

/**
 * Commercial Studio dashboard hosting the live Dynamic Island sandbox, punch-hole
 * calibration sliders, 60fps Live Icon preview, and adaptive navigation layout.
 */
@Composable
fun StudioDashboard(
    settings: EyesSettings,
    status: EnvironmentStatus,
    islandState: IslandState,
    islandMode: IslandMode,
    onToggleOverlay: (Boolean) -> Unit,
    onUpdateCalibration: (Float, Float, Float, Float, Float, Float) -> Unit,
    onToggleHeadsUpSuppress: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSelectIconStyle: (LiveIconStyle) -> Unit,
    onSelectTheme: (EyesThemePreset) -> Unit,
    onSelectNavStyle: (NavStyle) -> Unit,
    onUpdateBranding: (String, String) -> Unit,
    onRerunWizard: () -> Unit
) {
    var activeTab by remember { mutableStateOf(StudioTab.SANDBOX) }
    val tokens = LocalLiquidGlassTokens.current

    LiquidGlassBackground {
        val bodyContent: @Composable (Modifier) -> Unit = { contentModifier ->
            Column(
                modifier = contentModifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                StudioBrandHeader(settings, status, onRerunWizard)

                when (activeTab) {
                    StudioTab.SANDBOX -> SandboxTab(settings, status, islandState, islandMode, onToggleOverlay)
                    StudioTab.CALIBRATE -> CalibrateTab(settings, onUpdateCalibration, onToggleHeadsUpSuppress, onToggleHaptics)
                    StudioTab.LIVE_ICON -> LiveIconTab(settings, status, onSelectIconStyle, onSelectTheme)
                    StudioTab.THEMES -> ThemesAndBrandingTab(settings, onSelectTheme, onSelectNavStyle, onUpdateBranding)
                }

                Spacer(Modifier.height(if (settings.navStyle == NavStyle.SIDE_RAIL) 24.dp else 96.dp))
            }
        }

        if (settings.navStyle == NavStyle.SIDE_RAIL) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                StudioSideRail(activeTab = activeTab, onSelect = { activeTab = it })
                bodyContent(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                bodyContent(Modifier.fillMaxSize())

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (settings.navStyle == NavStyle.FLOATING_GLASS_PILL) 20.dp else 0.dp,
                            vertical = if (settings.navStyle == NavStyle.FLOATING_GLASS_PILL) 14.dp else 0.dp
                        )
                ) {
                    StudioBottomNav(
                        navStyle = settings.navStyle,
                        activeTab = activeTab,
                        onSelect = { activeTab = it }
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioBrandHeader(
    settings: EyesSettings,
    status: EnvironmentStatus,
    onRerunWizard: () -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    GlassCard(elevated = true, contentPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(settings.customBrandTitle, style = MaterialTheme.typography.headlineMedium, color = tokens.textPrimary)
                Text("by Mayank • ${settings.customMonogram}", style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
            }
            GlassPillButton(
                text = "Wizard",
                icon = Icons.Rounded.Dashboard,
                highlighted = false,
                horizontalPadding = 12.dp,
                verticalPadding = 8.dp,
                onClick = onRerunWizard
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassBadge(
                label = if (status.isLsposedActive) "LSPosed Active" else "Fallback Mode",
                accentColor = if (status.isLsposedActive) Color(0xFF30D158) else Color(0xFFFF9F0A)
            )
            GlassBadge(
                label = if (settings.islandEnabled) "Overlay On" else "Overlay Off",
                accentColor = if (settings.islandEnabled) tokens.accentPrimary else tokens.textSecondary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SandboxTab(
    settings: EyesSettings,
    status: EnvironmentStatus,
    islandState: IslandState,
    islandMode: IslandMode,
    onToggleOverlay: (Boolean) -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    GlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("System-Wide Dynamic Island", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                Text(
                    if (status.isOverlayGranted) "WindowManager blur overlay ready" else "Grant Overlay permission in Wizard",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
            }
            Switch(
                checked = settings.islandEnabled,
                onCheckedChange = onToggleOverlay,
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = tokens.accentPrimary)
            )
        }
    }

    GlassCard(elevated = true) {
        Text("Live Interactive Pill Preview", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
        Spacer(Modifier.height(12.dp))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            DynamicIslandPill(
                state = islandState,
                mode = islandMode,
                settings = settings,
                handler = IslandStateController.interactionHandler,
                onToggleExpand = IslandStateController::toggleExpanded
            )
        }
        Spacer(Modifier.height(10.dp))
        Text("Tap the pill above to spring-expand or collapse.", style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
    }

    GlassCard {
        Text("Try It Now • Live Activity Triggers", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
        Spacer(Modifier.height(12.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DemoTrigger.entries.forEach { demo ->
                GlassPillButton(
                    text = demo.label,
                    highlighted = demo != DemoTrigger.IDLE,
                    horizontalPadding = 13.dp,
                    verticalPadding = 9.dp,
                    onClick = { IslandStateController.triggerDemo(demo) }
                )
            }
        }
    }
}

@Composable
private fun CalibrateTab(
    settings: EyesSettings,
    onUpdateCalibration: (Float, Float, Float, Float, Float, Float) -> Unit,
    onToggleHeadsUpSuppress: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    GlassCard(elevated = true) {
        Text("Punch-Hole Geometry Calibration", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
        Spacer(Modifier.height(12.dp))

        CalibrationSlider("X Offset", settings.islandOffsetX, -80f..80f, "dp") {
            onUpdateCalibration(it, settings.islandOffsetY, settings.islandWidthDp, settings.islandHeightDp, settings.islandCornerRadiusDp, settings.blurIntensityPx)
        }
        CalibrationSlider("Y Offset", settings.islandOffsetY, 0f..56f, "dp") {
            onUpdateCalibration(settings.islandOffsetX, it, settings.islandWidthDp, settings.islandHeightDp, settings.islandCornerRadiusDp, settings.blurIntensityPx)
        }
        CalibrationSlider("Collapsed Width", settings.islandWidthDp, 110f..220f, "dp") {
            onUpdateCalibration(settings.islandOffsetX, settings.islandOffsetY, it, settings.islandHeightDp, settings.islandCornerRadiusDp, settings.blurIntensityPx)
        }
        CalibrationSlider("Collapsed Height", settings.islandHeightDp, 28f..52f, "dp") {
            onUpdateCalibration(settings.islandOffsetX, settings.islandOffsetY, settings.islandWidthDp, it, settings.islandCornerRadiusDp, settings.blurIntensityPx)
        }
        CalibrationSlider("Corner Radius", settings.islandCornerRadiusDp, 14f..32f, "dp") {
            onUpdateCalibration(settings.islandOffsetX, settings.islandOffsetY, settings.islandWidthDp, settings.islandHeightDp, it, settings.blurIntensityPx)
        }
        CalibrationSlider("Window Blur Radius", settings.blurIntensityPx, 0f..120f, "px") {
            onUpdateCalibration(settings.islandOffsetX, settings.islandOffsetY, settings.islandWidthDp, settings.islandHeightDp, settings.islandCornerRadiusDp, it)
        }
    }

    GlassCard {
        ToggleRow("Suppress Stock Heads-Up (LSPosed)", "Hides duplicate OxygenOS/AOSP banners", settings.suppressStockHeadsUp, onToggleHeadsUpSuppress)
        Spacer(Modifier.height(8.dp))
        ToggleRow("Micro-Haptics", "Tactile feedback on spring gestures", settings.hapticsEnabled, onToggleHaptics)
    }
}

@Composable
private fun LiveIconTab(
    settings: EyesSettings,
    status: EnvironmentStatus,
    onSelectIconStyle: (LiveIconStyle) -> Unit,
    onApplyThemeIconFallback: (EyesThemePreset) -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    val context = LocalContext.current
    val liveDrawable = remember { LiveEyesIconDrawable(settings.liveIconStyle) }

    DisposableEffect(settings.liveIconStyle) {
        liveDrawable.iconStyle = settings.liveIconStyle
        liveDrawable.startAnimation()
        onDispose { liveDrawable.stopAnimation() }
    }

    GlassCard(elevated = true) {
        Text("60fps Live Home-Screen App Icon", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
        Spacer(Modifier.height(6.dp))
        Text(
            if (status.isLsposedActive) "Injected directly into Launcher BubbleTextView" else "LSPosed inactive — previewing live drawable & fallback options",
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textSecondary
        )
        Spacer(Modifier.height(16.dp))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            AndroidView(
                factory = { ctx ->
                    ImageView(ctx).apply {
                        setImageDrawable(liveDrawable)
                    }
                },
                update = { view ->
                    liveDrawable.iconStyle = settings.liveIconStyle
                    view.invalidate()
                },
                modifier = Modifier.size(96.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LiveIconStyle.entries.forEach { style ->
                GlassPillButton(
                    text = style.displayName,
                    highlighted = style == settings.liveIconStyle,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onSelectIconStyle(style) }
                )
            }
        }
    }

    GlassCard {
        Text("Non-Rooted Fallback Mode", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
        Spacer(Modifier.height(6.dp))
        Text("Pin the 1×1 Live AnalogClock Widget or switch static <activity-alias> theme icons.", style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassPillButton(
                text = "Pin 1×1 Clock Widget",
                icon = Icons.Rounded.Widgets,
                onClick = {
                    val mgr = AppWidgetManager.getInstance(context)
                    if (mgr.isRequestPinAppWidgetSupported) {
                        mgr.requestPinAppWidget(ComponentName(context, LiveClockWidgetProvider::class.java), null, null)
                    }
                }
            )
            GlassPillButton(
                text = "Sync Icon Alias",
                highlighted = false,
                onClick = { onApplyThemeIconFallback(settings.themePreset) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemesAndBrandingTab(
    settings: EyesSettings,
    onSelectTheme: (EyesThemePreset) -> Unit,
    onSelectNavStyle: (NavStyle) -> Unit,
    onUpdateBranding: (String, String) -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    var draftTitle by remember(settings.customBrandTitle) { mutableStateOf(settings.customBrandTitle) }
    var draftMonogram by remember(settings.customMonogram) { mutableStateOf(settings.customMonogram) }

    GlassCard(elevated = true) {
        Text("Curated Liquid Glass Themes", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EyesThemePreset.entries.forEach { preset ->
                GlassPillButton(
                    text = preset.displayName,
                    highlighted = preset == settings.themePreset,
                    horizontalPadding = 13.dp,
                    verticalPadding = 9.dp,
                    onClick = { onSelectTheme(preset) }
                )
            }
        }
    }

    GlassCard {
        Text("Navigation Layout Style", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NavStyle.entries.forEach { style ->
                GlassPillButton(
                    text = style.displayName,
                    highlighted = style == settings.navStyle,
                    horizontalPadding = 13.dp,
                    verticalPadding = 9.dp,
                    onClick = { onSelectNavStyle(style) }
                )
            }
        }
    }

    GlassCard {
        Text("Custom Branding & Logo Studio", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = draftTitle,
            onValueChange = { draftTitle = it },
            label = { Text("Brand Header Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = draftMonogram,
            onValueChange = { draftMonogram = it },
            label = { Text("Island Monogram Badge") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        GlassPillButton(
            text = "Apply Branding",
            onClick = { onUpdateBranding(draftTitle, draftMonogram) }
        )
    }
}

@Composable
private fun StudioBottomNav(
    navStyle: NavStyle,
    activeTab: StudioTab,
    onSelect: (StudioTab) -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    val shape = if (navStyle == NavStyle.FLOATING_GLASS_PILL) CircleShape else RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassSurface(shape = shape, elevated = true)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        StudioTab.entries.forEach { tab ->
            val selected = tab == activeTab
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (selected) tokens.accentPrimary.copy(alpha = 0.24f) else Color.Transparent)
                    .clickable { onSelect(tab) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(tab.icon, null, tint = if (selected) tokens.accentPrimary else tokens.textSecondary, modifier = Modifier.size(19.dp))
                if (selected || navStyle == NavStyle.CLASSIC_BAR) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) tokens.textPrimary else tokens.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioSideRail(
    activeTab: StudioTab,
    onSelect: (StudioTab) -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    Column(
        modifier = Modifier
            .padding(start = 10.dp, top = 14.dp, bottom = 14.dp)
            .width(72.dp)
            .fillMaxHeight()
            .liquidGlassSurface(shape = RoundedCornerShape(28.dp), elevated = true)
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StudioTab.entries.forEach { tab ->
            val selected = tab == activeTab
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (selected) tokens.accentPrimary.copy(alpha = 0.24f) else Color.Transparent)
                    .clickable { onSelect(tab) }
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(tab.icon, null, tint = if (selected) tokens.accentPrimary else tokens.textSecondary, modifier = Modifier.size(21.dp))
                Spacer(Modifier.height(4.dp))
                Text(tab.label, style = MaterialTheme.typography.labelSmall, color = if (selected) tokens.textPrimary else tokens.textSecondary)
            }
        }
    }
}

@Composable
private fun CalibrationSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    unit: String,
    onValueChange: (Float) -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
            Text("${value.toInt()} $unit", style = MaterialTheme.typography.labelSmall, color = tokens.accentPrimary)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = tokens.accentPrimary, activeTrackColor = tokens.accentPrimary)
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = tokens.accentPrimary)
        )
    }
}
