package com.mayank.eyesinteractive.data

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mayank.eyesinteractive.ui.theme.EyesThemePreset
import com.mayank.eyesinteractive.ui.theme.LiveIconStyle
import com.mayank.eyesinteractive.ui.theme.NavStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.eyesDataStore: DataStore<Preferences> by preferencesDataStore(name = "eyes_interactive_prefs")

/** Snapshot of all user-configurable Studio, Dynamic Island, and Hook preferences. */
data class EyesSettings(
    val themePreset: EyesThemePreset = EyesThemePreset.APPLE_LIQUID_GLASS_DARK,
    val navStyle: NavStyle = NavStyle.FLOATING_GLASS_PILL,
    val liveIconStyle: LiveIconStyle = LiveIconStyle.TRACKING_EYES,
    val customBrandTitle: String = "Eyes Interactive",
    val customMonogram: String = "M•EI",
    val islandEnabled: Boolean = false,
    val suppressStockHeadsUp: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val islandOffsetX: Float = 0f,
    val islandOffsetY: Float = 10f,
    val islandWidthDp: Float = 156f,
    val islandHeightDp: Float = 36f,
    val islandCornerRadiusDp: Float = 24f,
    val blurIntensityPx: Float = 56f
)

/**
 * Persists user configuration in Jetpack DataStore for the app UI while mirroring
 * hook-relevant flags to a dedicated SharedPreferences file readable across
 * LSPosed processes (SystemUI & Launcher) via YukiHook prefs.
 */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val NAV_STYLE = stringPreferencesKey("nav_style")
        val LIVE_ICON_STYLE = stringPreferencesKey("live_icon_style")
        val CUSTOM_BRAND_TITLE = stringPreferencesKey("custom_brand_title")
        val CUSTOM_MONOGRAM = stringPreferencesKey("custom_monogram")
        val ISLAND_ENABLED = booleanPreferencesKey("island_enabled")
        val SUPPRESS_HEADS_UP = booleanPreferencesKey("suppress_heads_up")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val OFFSET_X = floatPreferencesKey("island_offset_x")
        val OFFSET_Y = floatPreferencesKey("island_offset_y")
        val WIDTH_DP = floatPreferencesKey("island_width_dp")
        val HEIGHT_DP = floatPreferencesKey("island_height_dp")
        val CORNER_DP = floatPreferencesKey("island_corner_dp")
        val BLUR_PX = floatPreferencesKey("blur_intensity_px")
    }

    /** World-readable bridge file (when LSPosed New XSharedPreferences is active) for hooks. */
    private val hookMirrorPrefs: SharedPreferences? by lazy {
        runCatching {
            @Suppress("DEPRECATION", "WorldReadableFiles")
            context.getSharedPreferences(HOOK_PREFS_NAME, Context.MODE_WORLD_READABLE)
        }.getOrElse {
            context.getSharedPreferences(HOOK_PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    val settingsFlow: Flow<EyesSettings> = context.eyesDataStore.data.map { prefs ->
        EyesSettings(
            themePreset = enumOrDefault(prefs[Keys.THEME_PRESET], EyesThemePreset.APPLE_LIQUID_GLASS_DARK),
            navStyle = enumOrDefault(prefs[Keys.NAV_STYLE], NavStyle.FLOATING_GLASS_PILL),
            liveIconStyle = enumOrDefault(prefs[Keys.LIVE_ICON_STYLE], LiveIconStyle.TRACKING_EYES),
            customBrandTitle = prefs[Keys.CUSTOM_BRAND_TITLE] ?: "Eyes Interactive",
            customMonogram = prefs[Keys.CUSTOM_MONOGRAM] ?: "M•EI",
            islandEnabled = prefs[Keys.ISLAND_ENABLED] ?: false,
            suppressStockHeadsUp = prefs[Keys.SUPPRESS_HEADS_UP] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            islandOffsetX = prefs[Keys.OFFSET_X] ?: 0f,
            islandOffsetY = prefs[Keys.OFFSET_Y] ?: 10f,
            islandWidthDp = prefs[Keys.WIDTH_DP] ?: 156f,
            islandHeightDp = prefs[Keys.HEIGHT_DP] ?: 36f,
            islandCornerRadiusDp = prefs[Keys.CORNER_DP] ?: 24f,
            blurIntensityPx = prefs[Keys.BLUR_PX] ?: 56f
        )
    }

    suspend fun updateThemePreset(preset: EyesThemePreset) = editPrefs {
        it[Keys.THEME_PRESET] = preset.name
    }

    suspend fun updateNavStyle(style: NavStyle) = editPrefs {
        it[Keys.NAV_STYLE] = style.name
    }

    suspend fun updateLiveIconStyle(style: LiveIconStyle) {
        editPrefs { it[Keys.LIVE_ICON_STYLE] = style.name }
        hookMirrorPrefs?.edit()?.putString(PREF_HOOK_ICON_STYLE, style.name)?.apply()
    }

    suspend fun updateBranding(title: String, monogram: String) = editPrefs {
        it[Keys.CUSTOM_BRAND_TITLE] = title.ifBlank { "Eyes Interactive" }
        it[Keys.CUSTOM_MONOGRAM] = monogram.ifBlank { "M•EI" }
    }

    suspend fun setIslandEnabled(enabled: Boolean) {
        editPrefs { it[Keys.ISLAND_ENABLED] = enabled }
        hookMirrorPrefs?.edit()?.putBoolean(PREF_HOOK_ISLAND_ACTIVE, enabled)?.apply()
    }

    suspend fun setSuppressStockHeadsUp(suppress: Boolean) {
        editPrefs { it[Keys.SUPPRESS_HEADS_UP] = suppress }
        hookMirrorPrefs?.edit()?.putBoolean(PREF_HOOK_SUPPRESS_HEADS_UP, suppress)?.apply()
    }

    suspend fun setHapticsEnabled(enabled: Boolean) = editPrefs {
        it[Keys.HAPTICS_ENABLED] = enabled
    }

    suspend fun setOnboardingCompleted(completed: Boolean) = editPrefs {
        it[Keys.ONBOARDING_DONE] = completed
    }

    suspend fun updateCalibration(
        offsetX: Float,
        offsetY: Float,
        widthDp: Float,
        heightDp: Float,
        cornerRadiusDp: Float,
        blurIntensityPx: Float
    ) = editPrefs {
        it[Keys.OFFSET_X] = offsetX
        it[Keys.OFFSET_Y] = offsetY
        it[Keys.WIDTH_DP] = widthDp
        it[Keys.HEIGHT_DP] = heightDp
        it[Keys.CORNER_DP] = cornerRadiusDp
        it[Keys.BLUR_PX] = blurIntensityPx
    }

    private suspend fun editPrefs(
        block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit
    ) {
        context.eyesDataStore.edit(block)
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw == null) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }

    companion object {
        const val HOOK_PREFS_NAME = "eyes_interactive_hook_bridge"
        const val PREF_HOOK_ICON_STYLE = "hook_live_icon_style"
        const val PREF_HOOK_ISLAND_ACTIVE = "hook_island_active"
        const val PREF_HOOK_SUPPRESS_HEADS_UP = "hook_suppress_heads_up"
    }
}
