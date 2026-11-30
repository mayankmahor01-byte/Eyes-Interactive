package com.mayank.eyesinteractive.ui.theme

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.rememberHazeState

val LocalLiquidGlassTokens = staticCompositionLocalOf<LiquidGlassTokens> {
    error("LiquidGlassTokens not provided. Wrap UI in EyesInteractiveTheme.")
}

val LocalHazeState = staticCompositionLocalOf<HazeState> {
    error("HazeState not provided. Wrap UI in EyesInteractiveTheme.")
}

/** Resolves curated Liquid Glass design tokens and Material 3 color scheme for [preset]. */
fun resolveThemeConfig(
    preset: EyesThemePreset,
    systemDark: Boolean,
    context: Context
): Pair<LiquidGlassTokens, ColorScheme> {
    return when (preset) {
        EyesThemePreset.APPLE_LIQUID_GLASS_LIGHT -> {
            val tokens = LiquidGlassTokens(
                preset = preset,
                isDark = false,
                backgroundGradient = EyesPalette.GlassLightBg,
                ambientOrbs = EyesPalette.GlassLightOrbs,
                glassSurface = Color(0x88FFFFFF),
                glassElevatedSurface = Color(0xB3FFFFFF),
                specularTopLeft = Color(0xE6FFFFFF),
                specularMid = Color(0x55FFFFFF),
                specularBottomRight = Color(0x337094D4),
                accentPrimary = EyesPalette.GlassLightBlue,
                accentSecondary = EyesPalette.GlassLightTeal,
                textPrimary = Color(0xFF0D1321),
                textSecondary = Color(0xFF4B5568),
                blurRadius = 26.dp
            )
            val scheme = lightColorScheme(
                primary = tokens.accentPrimary,
                secondary = tokens.accentSecondary,
                background = EyesPalette.GlassLightBg.first(),
                surface = tokens.glassSurface,
                onPrimary = Color.White,
                onBackground = tokens.textPrimary,
                onSurface = tokens.textPrimary,
                onSurfaceVariant = tokens.textSecondary
            )
            tokens to scheme
        }

        EyesThemePreset.APPLE_LIQUID_GLASS_DARK -> {
            val tokens = LiquidGlassTokens(
                preset = preset,
                isDark = true,
                backgroundGradient = EyesPalette.GlassDarkBg,
                ambientOrbs = EyesPalette.GlassDarkOrbs,
                glassSurface = Color(0x3D1C263B),
                glassElevatedSurface = Color(0x5C24324F),
                specularTopLeft = Color(0x88FFFFFF),
                specularMid = Color(0x22FFFFFF),
                specularBottomRight = Color(0x4464D2FF),
                accentPrimary = EyesPalette.GlassDarkBlue,
                accentSecondary = EyesPalette.GlassDarkIndigo,
                textPrimary = Color(0xFFF5F8FF),
                textSecondary = Color(0xFFA7B4CC),
                blurRadius = 28.dp
            )
            val scheme = darkColorScheme(
                primary = tokens.accentPrimary,
                secondary = tokens.accentSecondary,
                background = EyesPalette.GlassDarkBg.first(),
                surface = tokens.glassSurface,
                onPrimary = Color.White,
                onBackground = tokens.textPrimary,
                onSurface = tokens.textPrimary,
                onSurfaceVariant = tokens.textSecondary
            )
            tokens to scheme
        }

        EyesThemePreset.ONEPLUS_OBSIDIAN_PRO -> {
            val tokens = LiquidGlassTokens(
                preset = preset,
                isDark = true,
                backgroundGradient = EyesPalette.ObsidianBg,
                ambientOrbs = EyesPalette.ObsidianOrbs,
                glassSurface = Color(0x4716161B),
                glassElevatedSurface = Color(0x6B202026),
                specularTopLeft = Color(0x70FFFFFF),
                specularMid = Color(0x1CFFFFFF),
                specularBottomRight = Color(0x55EB0028),
                accentPrimary = EyesPalette.OnePlusRed,
                accentSecondary = EyesPalette.OnePlusAmber,
                textPrimary = Color(0xFFFAFAFC),
                textSecondary = Color(0xFFA1A1AA),
                blurRadius = 22.dp
            )
            val scheme = darkColorScheme(
                primary = tokens.accentPrimary,
                secondary = tokens.accentSecondary,
                background = EyesPalette.ObsidianBg.first(),
                surface = tokens.glassSurface,
                onPrimary = Color.White,
                onBackground = tokens.textPrimary,
                onSurface = tokens.textPrimary,
                onSurfaceVariant = tokens.textSecondary
            )
            tokens to scheme
        }

        EyesThemePreset.CYBER_NEON -> {
            val tokens = LiquidGlassTokens(
                preset = preset,
                isDark = true,
                backgroundGradient = EyesPalette.CyberBg,
                ambientOrbs = EyesPalette.CyberOrbs,
                glassSurface = Color(0x42140F2D),
                glassElevatedSurface = Color(0x661E1642),
                specularTopLeft = Color(0x9900F5D4),
                specularMid = Color(0x28FFFFFF),
                specularBottomRight = Color(0x88FF2E93),
                accentPrimary = EyesPalette.CyberCyan,
                accentSecondary = EyesPalette.CyberMagenta,
                textPrimary = Color(0xFFF2FCFF),
                textSecondary = Color(0xFFA8B3CF),
                blurRadius = 26.dp
            )
            val scheme = darkColorScheme(
                primary = tokens.accentPrimary,
                secondary = tokens.accentSecondary,
                background = EyesPalette.CyberBg.first(),
                surface = tokens.glassSurface,
                onPrimary = Color(0xFF041318),
                onBackground = tokens.textPrimary,
                onSurface = tokens.textPrimary,
                onSurfaceVariant = tokens.textSecondary
            )
            tokens to scheme
        }

        EyesThemePreset.MATERIAL_YOU -> {
            val dynamicScheme = if (systemDark) {
                dynamicDarkColorScheme(context)
            } else {
                dynamicLightColorScheme(context)
            }
            val tokens = LiquidGlassTokens(
                preset = preset,
                isDark = systemDark,
                backgroundGradient = listOf(
                    dynamicScheme.background,
                    dynamicScheme.surfaceContainerLow,
                    dynamicScheme.surfaceContainer
                ),
                ambientOrbs = listOf(
                    dynamicScheme.primary,
                    dynamicScheme.secondary,
                    dynamicScheme.tertiary
                ),
                glassSurface = dynamicScheme.surfaceContainerHigh.copy(alpha = if (systemDark) 0.56f else 0.72f),
                glassElevatedSurface = dynamicScheme.surfaceContainerHighest.copy(alpha = if (systemDark) 0.72f else 0.85f),
                specularTopLeft = if (systemDark) Color(0x70FFFFFF) else Color(0xE0FFFFFF),
                specularMid = Color(0x26FFFFFF),
                specularBottomRight = dynamicScheme.primary.copy(alpha = 0.35f),
                accentPrimary = dynamicScheme.primary,
                accentSecondary = dynamicScheme.tertiary,
                textPrimary = dynamicScheme.onSurface,
                textSecondary = dynamicScheme.onSurfaceVariant,
                blurRadius = 24.dp
            )
            tokens to dynamicScheme
        }
    }
}

/**
 * Root theme wrapper providing Material 3 colors, Liquid Glass tokens,
 * shared HazeState for real-time glass refraction, and edge-to-edge system bar styling.
 */
@Composable
fun EyesInteractiveTheme(
    preset: EyesThemePreset = EyesThemePreset.APPLE_LIQUID_GLASS_DARK,
    hazeState: HazeState = rememberHazeState(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val (tokens, colorScheme) = resolveThemeConfig(preset, systemDark, context)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !tokens.isDark
            controller.isAppearanceLightNavigationBars = !tokens.isDark
        }
    }

    CompositionLocalProvider(
        LocalLiquidGlassTokens provides tokens,
        LocalHazeState provides hazeState
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EyesTypography,
            content = content
        )
    }
}
