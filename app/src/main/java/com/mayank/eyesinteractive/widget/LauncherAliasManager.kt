package com.mayank.eyesinteractive.widget

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.mayank.eyesinteractive.ui.theme.EyesThemePreset

/**
 * Fallback static/themed app icon switcher using `<activity-alias>` components
 * when LSPosed launcher hooks are inactive.
 */
object LauncherAliasManager {

    private val aliasMap = mapOf(
        EyesThemePreset.APPLE_LIQUID_GLASS_DARK to ".LauncherAliasLiquidGlass",
        EyesThemePreset.APPLE_LIQUID_GLASS_LIGHT to ".LauncherAliasLiquidGlass",
        EyesThemePreset.MATERIAL_YOU to ".LauncherAliasLiquidGlass",
        EyesThemePreset.ONEPLUS_OBSIDIAN_PRO to ".LauncherAliasObsidian",
        EyesThemePreset.CYBER_NEON to ".LauncherAliasCyberNeon"
    )

    fun applyIconForTheme(context: Context, preset: EyesThemePreset) {
        val pm = context.packageManager
        val targetAlias = aliasMap[preset] ?: ".LauncherAliasLiquidGlass"
        val distinctAliases = aliasMap.values.distinct()

        distinctAliases.forEach { aliasSuffix ->
            val component = ComponentName(context.packageName, "${context.packageName}$aliasSuffix")
            val newState = if (aliasSuffix == targetAlias) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            pm.setComponentEnabledSetting(component, newState, PackageManager.DONT_KILL_APP)
        }
    }
}
