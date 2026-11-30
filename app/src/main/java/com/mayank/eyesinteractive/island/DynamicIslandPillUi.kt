package com.mayank.eyesinteractive.island

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.eyesinteractive.data.EyesSettings
import java.util.Locale

/**
 * Interactive Liquid Glass Dynamic Island pill rendered inside both the WindowManager
 * system overlay and the Studio Live Sandbox.
 */
@Composable
fun DynamicIslandPill(
    state: IslandState,
    mode: IslandMode,
    settings: EyesSettings,
    handler: IslandInteractionHandler,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current

    val targetWidth: Dp = when (mode) {
        IslandMode.COLLAPSED -> settings.islandWidthDp.dp
        IslandMode.COMPACT -> (settings.islandWidthDp + 96f).coerceAtLeast(248f).dp
        IslandMode.EXPANDED -> 348.dp
    }
    val targetHeight: Dp = when (mode) {
        IslandMode.COLLAPSED -> settings.islandHeightDp.dp
        IslandMode.COMPACT -> (settings.islandHeightDp + 10f).coerceAtLeast(46.dp).dp
        IslandMode.EXPANDED -> when (state) {
            is IslandState.Music -> 178.dp
            is IslandState.Call, is IslandState.ClipboardDrop -> 146.dp
            is IslandState.Bluetooth, is IslandState.Timer, is IslandState.NotificationAlert -> 132.dp
            is IslandState.Charging -> 108.dp
            is IslandState.Idle -> 82.dp
        }
    }
    val targetCorner: Dp = when (mode) {
        IslandMode.COLLAPSED, IslandMode.COMPACT -> settings.islandCornerRadiusDp.dp
        IslandMode.EXPANDED -> 30.dp
    }

    val springSpec = spring<Dp>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
    val animatedWidth by animateDpAsState(targetWidth, springSpec, label = "islandWidth")
    val animatedHeight by animateDpAsState(targetHeight, springSpec, label = "islandHeight")
    val animatedCorner by animateDpAsState(targetCorner, springSpec, label = "islandCorner")

    val accentColor = resolveIslandAccent(state)
    val pillShape = RoundedCornerShape(animatedCorner)
    val specularBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.52f),
            accentColor.copy(alpha = 0.42f),
            Color.White.copy(alpha = 0.14f),
            Color.White.copy(alpha = 0.34f)
        ),
        start = Offset.Zero,
        end = Offset(720f, 360f)
    )

    Box(
        modifier = modifier
            .width(animatedWidth)
            .height(animatedHeight)
            .clip(pillShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xF00B0E17),
                        Color(0xEB05070C)
                    )
                )
            )
            .border(width = 1.15.dp, brush = specularBrush, shape = pillShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (settings.hapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                onToggleExpand()
            }
            .padding(horizontal = if (mode == IslandMode.EXPANDED) 16.dp else 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = mode to state,
            transitionSpec = {
                fadeIn(tween(180)) togetherWith fadeOut(tween(130))
            },
            label = "islandContent"
        ) { (currentMode, currentState) ->
            when (currentMode) {
                IslandMode.COLLAPSED -> CollapsedPillContent(currentState, accentColor, settings.customMonogram)
                IslandMode.COMPACT -> CompactPillContent(currentState, accentColor)
                IslandMode.EXPANDED -> ExpandedPillContent(currentState, accentColor, handler)
            }
        }
    }
}

@Composable
private fun CollapsedPillContent(
    state: IslandState,
    accent: Color,
    monogram: String
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(accent, CircleShape)
        )
        Text(
            text = when (state) {
                is IslandState.Idle -> monogram
                is IslandState.Music -> if (state.isPlaying) "♪" else "❚❚"
                is IslandState.Timer -> formatDuration(state.remainingMs)
                is IslandState.Charging -> "${state.batteryPercent}%"
                is IslandState.Call -> formatSeconds(state.durationSec)
                is IslandState.Bluetooth -> "${state.batteryPercent}%"
                is IslandState.ClipboardDrop -> "DROP"
                is IslandState.NotificationAlert -> "NEW"
            },
            color = Color.White.copy(alpha = 0.88f),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun CompactPillContent(
    state: IslandState,
    accent: Color
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        when (state) {
            is IslandState.Idle -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(9.dp).background(accent, CircleShape))
                    Spacer(Modifier.width(8.dp))
                    Text("Eyes Interactive", color = Color.White, style = MaterialTheme.typography.labelLarge)
                }
                Text(state.monogram, color = accent, style = MaterialTheme.typography.labelSmall)
            }

            is IslandState.Music -> {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AlbumBadge(state, 26.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = state.title,
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                AudioWaveformBars(isPlaying = state.isPlaying, accent = accent)
            }

            is IslandState.Timer -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Timer, null, tint = accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(state.label, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
                Text(
                    text = formatDuration(state.remainingMs),
                    color = accent,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            is IslandState.Charging -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.BatteryChargingFull, null, tint = accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(state.wattageLabel, color = Color.White, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
                Text("${state.batteryPercent}%", color = accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }

            is IslandState.Call -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Call, null, tint = Color(0xFF30D158), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(state.callerName, color = Color.White, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
                Text(
                    text = if (state.isIncoming) "Incoming" else formatSeconds(state.durationSec),
                    color = Color(0xFF30D158),
                    style = MaterialTheme.typography.labelSmall
                )
            }

            is IslandState.Bluetooth -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Headphones, null, tint = accent, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(state.deviceName, color = Color.White, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
                Text("${state.batteryPercent}%", color = accent, style = MaterialTheme.typography.labelLarge)
            }

            is IslandState.ClipboardDrop -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.ContentPaste, null, tint = accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(state.previewText, color = Color.White, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            is IslandState.NotificationAlert -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.NotificationsActive, null, tint = accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(state.title, color = Color.White, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun ExpandedPillContent(
    state: IslandState,
    accent: Color,
    handler: IslandInteractionHandler
) {
    when (state) {
        is IslandState.Idle -> {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Eyes Interactive • Liquid Glass", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Text("Tap any Live Activity or trigger in Studio", color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.bodyMedium)
                }
                Box(
                    modifier = Modifier
                        .background(accent.copy(alpha = 0.25f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(state.monogram, color = accent, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        is IslandState.Music -> ExpandedMusicContent(state, accent, handler)
        is IslandState.Timer -> ExpandedTimerContent(state, accent, handler)
        is IslandState.Charging -> ExpandedChargingContent(state, accent)
        is IslandState.Call -> ExpandedCallContent(state, handler)
        is IslandState.Bluetooth -> ExpandedBluetoothContent(state, accent, handler)
        is IslandState.ClipboardDrop -> ExpandedClipboardContent(state, accent, handler)
        is IslandState.NotificationAlert -> ExpandedNotificationContent(state, accent, handler)
    }
}

@Composable
private fun ExpandedMusicContent(
    state: IslandState.Music,
    accent: Color,
    handler: IslandInteractionHandler
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                AlbumBadge(state, 46.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(state.title, color = Color.White, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(state.artist, color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            AudioWaveformBars(isPlaying = state.isPlaying, accent = accent)
        }

        val duration = state.durationMs.coerceAtLeast(1L).toFloat()
        val progress = (state.progressMs / duration).coerceIn(0f, 1f)
        Column {
            Slider(
                value = progress,
                onValueChange = { frac -> handler.onSeekTo((frac * duration).toLong()) },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = accent,
                    inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                ),
                modifier = Modifier.height(22.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(formatDuration(state.progressMs), color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.labelSmall)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IslandIconAction(Icons.Rounded.SkipPrevious, Color.White, handler::onPreviousTrack)
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.35f))
                            .clickable(onClick = handler::onPlayPause),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IslandIconAction(Icons.Rounded.SkipNext, Color.White, handler::onNextTrack)
                }
                Text(formatDuration(state.durationMs), color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun ExpandedTimerContent(
    state: IslandState.Timer,
    accent: Color,
    handler: IslandInteractionHandler
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Timer, null, tint = accent, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(state.label, color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (state.isStopwatch) "Precision Stopwatch" else "Live Countdown",
                        color = Color.White.copy(alpha = 0.65f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Text(
                text = formatDuration(state.remainingMs),
                color = accent,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        val ratio = if (state.totalMs > 0L) (state.remainingMs.toFloat() / state.totalMs).coerceIn(0f, 1f) else 0f
        LinearProgressIndicator(
            progress = { if (state.isStopwatch) (ratio % 1f) else ratio },
            color = accent,
            trackColor = Color.White.copy(alpha = 0.16f),
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IslandPillAction(if (state.isRunning) "Pause" else "Resume", if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, accent, handler::onToggleTimer)
            Spacer(Modifier.width(8.dp))
            IslandPillAction("Reset", Icons.Rounded.Refresh, Color.White.copy(alpha = 0.85f), handler::onResetTimer)
            Spacer(Modifier.width(8.dp))
            IslandIconAction(Icons.Rounded.Close, Color.White.copy(alpha = 0.7f), handler::onDismiss)
        }
    }
}

@Composable
private fun ExpandedChargingContent(
    state: IslandState.Charging,
    accent: Color
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(38.dp).background(accent.copy(alpha = 0.25f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.BatteryChargingFull, null, tint = accent, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(if (state.isSuperVooc) "SuperVOOC / Warp Charge" else "MagSafe Wireless", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Text(state.wattageLabel, color = accent, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Text("${state.batteryPercent}%", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { (state.batteryPercent / 100f).coerceIn(0f, 1f) },
            color = accent,
            trackColor = Color.White.copy(alpha = 0.16f),
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
        )
    }
}

@Composable
private fun ExpandedCallContent(
    state: IslandState.Call,
    handler: IslandInteractionHandler
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(state.callerName, color = Color.White, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = if (state.isIncoming) state.subtitle else "${state.subtitle} • ${formatSeconds(state.durationSec)}",
                    color = Color(0xFF30D158),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Icon(Icons.Rounded.GraphicEq, null, tint = Color(0xFF30D158), modifier = Modifier.size(24.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (state.isIncoming) {
                IslandPillAction("Decline", Icons.Rounded.CallEnd, Color(0xFFFF453A), handler::onDeclineCall, Modifier.weight(1f))
                IslandPillAction("Accept", Icons.Rounded.Call, Color(0xFF30D158), handler::onAcceptCall, Modifier.weight(1f))
            } else {
                IslandPillAction(
                    if (state.isMuted) "Unmute" else "Mute",
                    Icons.Rounded.MicOff,
                    if (state.isMuted) Color(0xFFFF9F0A) else Color.White,
                    handler::onToggleMute,
                    Modifier.weight(1f)
                )
                IslandPillAction(
                    if (state.isSpeaker) "Speaker On" else "Speaker",
                    Icons.Rounded.VolumeUp,
                    if (state.isSpeaker) Color(0xFF0A84FF) else Color.White,
                    handler::onToggleSpeaker,
                    Modifier.weight(1f)
                )
                IslandPillAction("End", Icons.Rounded.CallEnd, Color(0xFFFF453A), handler::onDeclineCall)
            }
        }
    }
}

@Composable
private fun ExpandedBluetoothContent(
    state: IslandState.Bluetooth,
    accent: Color,
    handler: IslandInteractionHandler
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(40.dp).background(accent.copy(alpha = 0.24f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.BluetoothAudio, null, tint = accent, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(state.deviceName, color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Text(state.deviceType, color = Color.White.copy(alpha = 0.68f), style = MaterialTheme.typography.bodyMedium)
                }
            }
            IslandIconAction(Icons.Rounded.Close, Color.White.copy(alpha = 0.7f), handler::onDismiss)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BatteryChip("Audio", state.batteryPercent, accent)
            state.caseBatteryPercent?.let { BatteryChip("Case", it, Color(0xFF30D158)) }
        }
    }
}

@Composable
private fun ExpandedClipboardContent(
    state: IslandState.ClipboardDrop,
    accent: Color,
    handler: IslandInteractionHandler
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ContentPaste, null, tint = accent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(state.mimeLabel, color = accent, style = MaterialTheme.typography.labelLarge)
            }
            IslandIconAction(Icons.Rounded.Close, Color.White.copy(alpha = 0.7f), handler::onDismiss)
        }
        Text(
            text = state.previewText,
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IslandPillAction("Copy Snippet", Icons.Rounded.ContentCopy, accent, { handler.onCopyClipboard(state.previewText) })
            IslandPillAction("Dismiss", Icons.Rounded.Close, Color.White.copy(alpha = 0.8f), handler::onDismiss)
        }
    }
}

@Composable
private fun ExpandedNotificationContent(
    state: IslandState.NotificationAlert,
    accent: Color,
    handler: IslandInteractionHandler
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.NotificationsActive, null, tint = accent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(state.appName, color = accent, style = MaterialTheme.typography.labelLarge)
            }
            IslandIconAction(Icons.Rounded.Close, Color.White.copy(alpha = 0.7f), handler::onDismiss)
        }
        Column {
            Text(state.title, color = Color.White, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(state.body, color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun AlbumBadge(state: IslandState.Music, size: Dp) {
    val art = state.albumArt
    if (art != null) {
        Image(
            bitmap = art.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size).clip(RoundedCornerShape(8.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(8.dp))
                .background(Brush.linearGradient(listOf(Color(state.accentColorArgb), Color(state.secondaryColorArgb)))),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.MusicNote, null, tint = Color.White, modifier = Modifier.size(size * 0.55f))
        }
    }
}

@Composable
private fun AudioWaveformBars(isPlaying: Boolean, accent: Color) {
    val transition = rememberInfiniteTransition(label = "waveform")
    val phase by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "wavePhase"
    )
    Row(
        modifier = Modifier.height(18.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(0.55f, 1.0f, 0.7f, 0.9f).forEachIndexed { idx, weight ->
            val heightFrac = if (isPlaying) ((phase + idx * 0.18f) % 1f).coerceIn(0.28f, 1f) * weight else 0.28f
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight(heightFrac)
                    .clip(CircleShape)
                    .background(accent)
            )
        }
    }
}

@Composable
private fun BatteryChip(label: String, percent: Int, accent: Color) {
    Row(
        modifier = Modifier
            .background(accent.copy(alpha = 0.18f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(7.dp).background(accent, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text("$label $percent%", color = Color.White, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun IslandIconAction(icon: ImageVector, tint: Color, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(30.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun IslandPillAction(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.22f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = Color.White, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

private fun resolveIslandAccent(state: IslandState): Color = when (state) {
    is IslandState.Idle -> Color(0xFF0A84FF)
    is IslandState.Music -> Color(state.accentColorArgb)
    is IslandState.Timer -> Color(0xFFFF9F0A)
    is IslandState.Charging -> Color(0xFF30D158)
    is IslandState.Call -> Color(0xFF30D158)
    is IslandState.Bluetooth -> Color(0xFF64D2FF)
    is IslandState.ClipboardDrop -> Color(0xFFBF5AF2)
    is IslandState.NotificationAlert -> Color(state.accentColorArgb)
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

private fun formatSeconds(sec: Int): String {
    val mins = sec / 60
    val rem = sec % 60
    return String.format(Locale.US, "%02d:%02d", mins, rem)
}
