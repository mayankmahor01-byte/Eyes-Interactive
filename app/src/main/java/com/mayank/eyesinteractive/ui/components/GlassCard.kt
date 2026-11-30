package com.mayank.eyesinteractive.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mayank.eyesinteractive.ui.theme.LocalHazeState
import com.mayank.eyesinteractive.ui.theme.LocalLiquidGlassTokens
import dev.chrisbanes.haze.hazeSource

/**
 * Ambient fluid background canvas registered as the active [hazeSource] so every
 * overlaid [GlassCard] refracts live light and depth underneath it.
 */
@Composable
fun LiquidGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    val hazeState = LocalHazeState.current

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
                .background(Brush.verticalGradient(tokens.backgroundGradient))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val orbs = tokens.ambientOrbs
                val orbPositions = listOf(
                    Offset(size.width * 0.18f, size.height * 0.16f) to size.minDimension * 0.55f,
                    Offset(size.width * 0.86f, size.height * 0.34f) to size.minDimension * 0.50f,
                    Offset(size.width * 0.35f, size.height * 0.82f) to size.minDimension * 0.62f
                )
                orbPositions.forEachIndexed { index, (center, radius) ->
                    val color = orbs[index % orbs.size]
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                color.copy(alpha = if (tokens.isDark) 0.34f else 0.26f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )
                }
            }
        }
        content()
    }
}

/**
 * Tactile 120Hz spring-physics touch wrapper with subtle scale compression
 * and micro-haptic feedback on press.
 */
@Composable
fun SpringPressWrapper(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    pressedScale: Float = 0.965f,
    hapticsEnabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(isPressed) {
        if (isPressed && hapticsEnabled && enabled) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "springPressScale"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    if (hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    onClick()
                }
            ),
        content = content
    )
}

/**
 * Core Liquid Glass card surface featuring hardware refraction, specular border rim,
 * and optional tactile spring-press feedback.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    elevated: Boolean = false,
    clearGlass: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardContent: @Composable BoxScope.() -> Unit = {
        Column(
            modifier = Modifier
                .liquidGlassSurface(
                    shape = shape,
                    elevated = elevated,
                    clearGlass = clearGlass
                )
                .padding(contentPadding),
            content = content
        )
    }

    if (onClick != null) {
        SpringPressWrapper(
            onClick = onClick,
            modifier = modifier.clip(shape),
            content = cardContent
        )
    } else {
        Box(modifier = modifier, content = cardContent)
    }
}

/**
 * Apple-caliber Liquid Glass capsule button with accent tint, specular rim,
 * and juicy spring compression.
 */
@Composable
fun GlassPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    highlighted: Boolean = true,
    horizontalPadding: Dp = 18.dp,
    verticalPadding: Dp = 12.dp
) {
    val tokens = LocalLiquidGlassTokens.current
    val fillColor = if (highlighted) {
        tokens.accentPrimary.copy(alpha = if (tokens.isDark) 0.28f else 0.18f)
    } else {
        tokens.glassSurface
    }

    SpringPressWrapper(
        onClick = onClick,
        modifier = modifier,
        pressedScale = 0.94f
    ) {
        Row(
            modifier = Modifier
                .liquidGlassSurface(
                    shape = CircleShape,
                    elevated = highlighted,
                    clearGlass = true
                )
                .background(fillColor, CircleShape)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (highlighted) tokens.accentPrimary else tokens.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = tokens.textPrimary
            )
        }
    }
}

/** Compact frosted status pill used across onboarding checks and Studio headers. */
@Composable
fun GlassBadge(
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    Row(
        modifier = modifier
            .liquidGlassSurface(shape = CircleShape, clearGlass = true)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(accentColor, CircleShape)
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textPrimary
        )
    }
}
