package com.mayank.eyesinteractive.island

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable

/** Visual expansion tier of the Dynamic Island pill. */
enum class IslandMode {
    COLLAPSED,
    COMPACT,
    EXPANDED
}

/**
 * Strongly-typed Dynamic Island state machine representing every Live Activity
 * and transient system pill supported by Eyes Interactive.
 */
@Immutable
sealed interface IslandState {

    /** Subtle ambient pill anchored around the punch-hole cutout. */
    data class Idle(
        val monogram: String = "M•EI"
    ) : IslandState

    /** Live media playback with album art Palette color extraction and seek scrubbing. */
    data class Music(
        val title: String,
        val artist: String,
        val packageName: String = "",
        val isPlaying: Boolean = true,
        val progressMs: Long = 0L,
        val durationMs: Long = 180_000L,
        val accentColorArgb: Int = 0xFF0A84FF.toInt(),
        val secondaryColorArgb: Int = 0xFF5E5CE6.toInt(),
        val albumArt: Bitmap? = null
    ) : IslandState

    /** Live countdown timer or elapsed stopwatch. */
    data class Timer(
        val label: String,
        val remainingMs: Long,
        val totalMs: Long,
        val isStopwatch: Boolean = false,
        val isRunning: Boolean = true
    ) : IslandState

    /** SuperVOOC / MagSafe-style charging indicator with live wattage readout. */
    data class Charging(
        val batteryPercent: Int,
        val wattageLabel: String,
        val isSuperVooc: Boolean = true,
        val isMagSafe: Boolean = false
    ) : IslandState

    /** Incoming or active voice/VoIP call controls. */
    data class Call(
        val callerName: String,
        val subtitle: String,
        val durationSec: Int = 0,
        val isIncoming: Boolean = false,
        val isMuted: Boolean = false,
        val isSpeaker: Boolean = false
    ) : IslandState

    /** Bluetooth audio accessory / earbuds battery popup. */
    data class Bluetooth(
        val deviceName: String,
        val batteryPercent: Int,
        val caseBatteryPercent: Int? = null,
        val deviceType: String = "Buds Pro"
    ) : IslandState

    /** Quick clipboard snippet & file drop shelf inside the expanded pill. */
    data class ClipboardDrop(
        val previewText: String,
        val mimeLabel: String = "Text Snippet",
        val itemCount: Int = 1,
        val isFileDrop: Boolean = false
    ) : IslandState

    /** Replacement heads-up alert banner when SystemUI stock heads-up is suppressed. */
    data class NotificationAlert(
        val title: String,
        val body: String,
        val appName: String,
        val packageName: String = "",
        val accentColorArgb: Int = 0xFF0A84FF.toInt()
    ) : IslandState
}

/** Control callbacks wired by active system services or Studio sandbox simulations. */
interface IslandInteractionHandler {
    fun onPlayPause()
    fun onNextTrack()
    fun onPreviousTrack()
    fun onSeekTo(positionMs: Long)
    fun onToggleTimer()
    fun onResetTimer()
    fun onAcceptCall()
    fun onDeclineCall()
    fun onToggleMute()
    fun onToggleSpeaker()
    fun onCopyClipboard(text: String)
    fun onDismiss()
}
