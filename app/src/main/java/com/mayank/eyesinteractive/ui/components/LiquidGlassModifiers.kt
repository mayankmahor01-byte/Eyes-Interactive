package com.mayank.eyesinteractive.ui.components

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.view.View
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mayank.eyesinteractive.ui.theme.LiquidGlassTokens
import com.mayank.eyesinteractive.ui.theme.LocalHazeState
import com.mayank.eyesinteractive.ui.theme.LocalLiquidGlassTokens
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass

/**
 * Applies hardware-accelerated Liquid Glass refraction (via Haze 2.1 [hazeGlass]),
 * frosted tint, and a directional specular light-refraction border.
 */
fun Modifier.liquidGlassSurface(
    shape: Shape = RoundedCornerShape(24.dp),
    elevated: Boolean = false,
    clearGlass: Boolean = false,
    borderWidth: Dp? = null,
    customHazeState: HazeState? = null
): Modifier = composed {
    val tokens = LocalLiquidGlassTokens.current
    val hazeState = customHazeState ?: LocalHazeState.current
    val surfaceColor = if (elevated) tokens.glassElevatedSurface else tokens.glassSurface
    val strokeWidth = borderWidth ?: tokens.borderWidth
    val specularBrush = tokens.specularBorderBrush()

    this
        .clip(shape)
        .hazeGlass(
            input = HazeInput.Sources(hazeState),
            style = if (clearGlass) GlassStyle.clear else GlassStyle.regular
        )
        .background(color = surfaceColor, shape = shape)
        .border(width = strokeWidth, brush = specularBrush, shape = shape)
}

/**
 * Creates an angled specular rim highlight (bright top-left catchlight fading
 * through neutral refraction to a subtle chromatic bottom-right edge).
 */
@Composable
fun LiquidGlassTokens.specularBorderBrush(): Brush = Brush.linearGradient(
    colors = listOf(
        specularTopLeft,
        specularMid,
        Color.Transparent,
        specularBottomRight
    ),
    start = Offset.Zero,
    end = Offset(900f, 900f)
)

/**
 * Native Android 12+ (API 31+) hardware blur utilities for WindowManager system overlays
 * (Dynamic Island) and View-level RenderEffect rendering.
 */
object NativeWindowBlurHelper {

    /**
     * Enables real-time hardware backdrop blur behind a WindowManager overlay when
     * supported by the device's SurfaceFlinger / WindowManager cross-window blur API.
     */
    fun applyOverlayBackdropBlur(
        windowManager: WindowManager,
        params: WindowManager.LayoutParams,
        blurRadiusPx: Int = 56
    ): Boolean {
        val blurEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { windowManager.isCrossWindowBlurEnabled }.getOrDefault(false)
        } else {
            false
        }
        if (blurEnabled) {
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            params.blurBehindRadius = blurRadiusPx
        }
        return blurEnabled
    }

    /** Applies a hardware-accelerated [RenderEffect] blur to a native View when needed. */
    fun applyViewRenderBlur(view: View, radiusPx: Float) {
        if (radiusPx <= 0f) {
            view.setRenderEffect(null)
            return
        }
        view.setRenderEffect(
            RenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)
        )
    }
}
