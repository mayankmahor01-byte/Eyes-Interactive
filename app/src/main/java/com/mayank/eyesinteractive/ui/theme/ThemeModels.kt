package com.mayank.eyesinteractive.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Curated visual themes combining iOS 26 Liquid Glass and OnePlus OxygenOS aesthetics. */
enum class EyesThemePreset(val displayName: String, val subtitle: String) {
    APPLE_LIQUID_GLASS_LIGHT("Apple Liquid Glass Light", "Daylight frosted refraction"),
    APPLE_LIQUID_GLASS_DARK("Apple Liquid Glass Dark", "Midnight specular glass"),
    ONEPLUS_OBSIDIAN_PRO("OnePlus Obsidian Pro", "AMOLED obsidian & crimson"),
    CYBER_NEON("Cyber Neon", "Electric cyan-violet edge glow"),
    MATERIAL_YOU("Material You Dynamic", "Android 15/16 wallpaper tint")
}

/** Supported dashboard navigation container layouts. */
enum class NavStyle(val displayName: String) {
    FLOATING_GLASS_PILL("Floating Glass Pill"),
    CLASSIC_BAR("Classic Bottom Bar"),
    SIDE_RAIL("Side Rail")
}

/** Home-screen live icon modes for LSPosed hook and fallback widget/aliases. */
enum class LiveIconStyle(val displayName: String) {
    TRACKING_EYES("Interactive Tracking Eyes"),
    PRECISION_ANALOG_CLOCK("Precision Analog Dial"),
    ORBIT_GLASS("Liquid Glass Orbit")
}

/**
 * Semantic design tokens driving every Liquid Glass surface, specular rim,
 * and backdrop blur intensity across the app and Dynamic Island overlay.
 */
@Immutable
data class LiquidGlassTokens(
    val preset: EyesThemePreset,
    val isDark: Boolean,
    val backgroundGradient: List<Color>,
    val ambientOrbs: List<Color>,
    val glassSurface: Color,
    val glassElevatedSurface: Color,
    val specularTopLeft: Color,
    val specularMid: Color,
    val specularBottomRight: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val blurRadius: Dp = 24.dp,
    val borderWidth: Dp = 1.dp,
    val islandBackground: Color = Color(0xEB090B10),
    val islandBorder: Color = Color(0x47FFFFFF)
)
