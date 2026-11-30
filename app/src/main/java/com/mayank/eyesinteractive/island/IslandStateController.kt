package com.mayank.eyesinteractive.island

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Central singleton coordinator driving both the system-wide WindowManager Dynamic Island
 * overlay and the in-app Studio Live Sandbox preview.
 */
object IslandStateController {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow<IslandState>(IslandState.Idle())
    val state: StateFlow<IslandState> = _state.asStateFlow()

    private val _mode = MutableStateFlow(IslandMode.COLLAPSED)
    val mode: StateFlow<IslandMode> = _mode.asStateFlow()

    private var lastPersistentState: IslandState = IslandState.Idle()
    private var transientRevertJob: Job? = null
    private var tickerJob: Job? = null

    /** Optional external media/call delegate registered by [IslandNotificationListener]. */
    @Volatile
    var externalHandler: IslandInteractionHandler? = null

    val interactionHandler: IslandInteractionHandler = object : IslandInteractionHandler {
        override fun onPlayPause() {
            externalHandler?.onPlayPause()
            val current = _state.value as? IslandState.Music ?: return
            val updated = current.copy(isPlaying = !current.isPlaying)
            _state.value = updated
            lastPersistentState = updated
        }

        override fun onNextTrack() {
            externalHandler?.onNextTrack()
            val current = _state.value as? IslandState.Music ?: return
            val updated = current.copy(progressMs = 0L, isPlaying = true)
            _state.value = updated
            lastPersistentState = updated
        }

        override fun onPreviousTrack() {
            externalHandler?.onPreviousTrack()
            val current = _state.value as? IslandState.Music ?: return
            val updated = current.copy(progressMs = 0L, isPlaying = true)
            _state.value = updated
            lastPersistentState = updated
        }

        override fun onSeekTo(positionMs: Long) {
            externalHandler?.onSeekTo(positionMs)
            val current = _state.value as? IslandState.Music ?: return
            val clamped = positionMs.coerceIn(0L, current.durationMs.coerceAtLeast(1L))
            val updated = current.copy(progressMs = clamped)
            _state.value = updated
            lastPersistentState = updated
        }

        override fun onToggleTimer() {
            val current = _state.value as? IslandState.Timer ?: return
            val updated = current.copy(isRunning = !current.isRunning)
            _state.value = updated
            lastPersistentState = updated
        }

        override fun onResetTimer() {
            val current = _state.value as? IslandState.Timer ?: return
            val updated = current.copy(
                remainingMs = if (current.isStopwatch) 0L else current.totalMs,
                isRunning = false
            )
            _state.value = updated
            lastPersistentState = updated
        }

        override fun onAcceptCall() {
            externalHandler?.onAcceptCall()
            val current = _state.value as? IslandState.Call ?: return
            val updated = current.copy(isIncoming = false, subtitle = "Connected • HD Voice")
            _state.value = updated
            lastPersistentState = updated
            _mode.value = IslandMode.EXPANDED
        }

        override fun onDeclineCall() {
            externalHandler?.onDeclineCall()
            dismissToIdle()
        }

        override fun onToggleMute() {
            externalHandler?.onToggleMute()
            val current = _state.value as? IslandState.Call ?: return
            val updated = current.copy(isMuted = !current.isMuted)
            _state.value = updated
            lastPersistentState = updated
        }

        override fun onToggleSpeaker() {
            externalHandler?.onToggleSpeaker()
            val current = _state.value as? IslandState.Call ?: return
            val updated = current.copy(isSpeaker = !current.isSpeaker)
            _state.value = updated
            lastPersistentState = updated
        }

        override fun onCopyClipboard(text: String) {
            externalHandler?.onCopyClipboard(text)
            _mode.value = IslandMode.COMPACT
        }

        override fun onDismiss() {
            dismissToIdle()
        }
    }

    init {
        startTicker()
    }

    fun setMode(mode: IslandMode) {
        _mode.value = mode
    }

    fun toggleExpanded() {
        _mode.value = when (_mode.value) {
            IslandMode.COLLAPSED -> if (_state.value is IslandState.Idle) IslandMode.COMPACT else IslandMode.EXPANDED
            IslandMode.COMPACT -> IslandMode.EXPANDED
            IslandMode.EXPANDED -> if (_state.value is IslandState.Idle) IslandMode.COLLAPSED else IslandMode.COMPACT
        }
    }

    /** Updates an ongoing Live Activity (Music, Timer, Call, Idle). */
    fun publishPersistentState(newState: IslandState, targetMode: IslandMode = IslandMode.COMPACT) {
        transientRevertJob?.cancel()
        lastPersistentState = newState
        _state.value = newState
        _mode.value = targetMode
    }

    /**
     * Displays a transient popup (Charging, Bluetooth, ClipboardDrop, NotificationAlert)
     * and smoothly reverts back to the active persistent state after [durationMs].
     */
    fun publishTransientState(
        transientState: IslandState,
        targetMode: IslandMode = IslandMode.EXPANDED,
        durationMs: Long = 4_200L
    ) {
        transientRevertJob?.cancel()
        _state.value = transientState
        _mode.value = targetMode
        transientRevertJob = scope.launch {
            delay(durationMs)
            _state.value = lastPersistentState
            _mode.value = if (lastPersistentState is IslandState.Idle) {
                IslandMode.COLLAPSED
            } else {
                IslandMode.COMPACT
            }
        }
    }

    fun dismissToIdle(monogram: String = "M•EI") {
        transientRevertJob?.cancel()
        val idle = IslandState.Idle(monogram)
        lastPersistentState = idle
        _state.value = idle
        _mode.value = IslandMode.COLLAPSED
    }

    /** Interactive Studio "Try It Now" test triggers for every Dynamic Island state. */
    fun triggerDemo(demoType: DemoTrigger) {
        when (demoType) {
            DemoTrigger.MUSIC -> publishPersistentState(
                IslandState.Music(
                    title = "Midnight Liquid Glass",
                    artist = "Apple × OnePlus Acoustics",
                    isPlaying = true,
                    progressMs = 48_000L,
                    durationMs = 214_000L,
                    accentColorArgb = 0xFF0A84FF.toInt(),
                    secondaryColorArgb = 0xFF5E5CE6.toInt()
                ),
                targetMode = IslandMode.EXPANDED
            )

            DemoTrigger.TIMER -> publishPersistentState(
                IslandState.Timer(
                    label = "Focus Sprint",
                    remainingMs = 15 * 60_000L,
                    totalMs = 25 * 60_000L,
                    isStopwatch = false,
                    isRunning = true
                ),
                targetMode = IslandMode.COMPACT
            )

            DemoTrigger.STOPWATCH -> publishPersistentState(
                IslandState.Timer(
                    label = "120Hz Frame Bench",
                    remainingMs = 12_400L,
                    totalMs = 60_000L,
                    isStopwatch = true,
                    isRunning = true
                ),
                targetMode = IslandMode.EXPANDED
            )

            DemoTrigger.CHARGING -> publishTransientState(
                IslandState.Charging(
                    batteryPercent = 78,
                    wattageLabel = "30W Warp / SuperVOOC",
                    isSuperVooc = true
                ),
                targetMode = IslandMode.COMPACT,
                durationMs = 4_500L
            )

            DemoTrigger.CALL -> publishPersistentState(
                IslandState.Call(
                    callerName = "Mayank",
                    subtitle = "Incoming FaceTime Audio",
                    isIncoming = true
                ),
                targetMode = IslandMode.EXPANDED
            )

            DemoTrigger.BLUETOOTH -> publishTransientState(
                IslandState.Bluetooth(
                    deviceName = "OnePlus Buds Pro 3",
                    batteryPercent = 92,
                    caseBatteryPercent = 84,
                    deviceType = "Spatial Audio • LHDC"
                ),
                targetMode = IslandMode.EXPANDED,
                durationMs = 4_500L
            )

            DemoTrigger.CLIPBOARD_DROP -> publishTransientState(
                IslandState.ClipboardDrop(
                    previewText = "git clone eyes-interactive && ./gradlew assembleDebug",
                    mimeLabel = "Clipboard • Drop Zone",
                    itemCount = 1,
                    isFileDrop = true
                ),
                targetMode = IslandMode.EXPANDED,
                durationMs = 6_000L
            )

            DemoTrigger.NOTIFICATION -> publishTransientState(
                IslandState.NotificationAlert(
                    title = "LSPosed Vector",
                    body = "SystemUI & Launcher3 hooks active at 120Hz",
                    appName = "Eyes Interactive",
                    accentColorArgb = 0xFF30D158.toInt()
                ),
                targetMode = IslandMode.EXPANDED,
                durationMs = 4_500L
            )

            DemoTrigger.IDLE -> dismissToIdle()
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (true) {
                delay(250L)
                when (val current = _state.value) {
                    is IslandState.Music -> if (current.isPlaying && current.durationMs > 0L) {
                        val next = (current.progressMs + 250L).coerceAtMost(current.durationMs)
                        val updated = current.copy(progressMs = next)
                        _state.value = updated
                        if (lastPersistentState is IslandState.Music) {
                            lastPersistentState = updated
                        }
                    }

                    is IslandState.Timer -> if (current.isRunning) {
                        val updated = if (current.isStopwatch) {
                            current.copy(remainingMs = current.remainingMs + 250L)
                        } else {
                            val next = (current.remainingMs - 250L).coerceAtLeast(0L)
                            current.copy(remainingMs = next, isRunning = next > 0L)
                        }
                        _state.value = updated
                        if (lastPersistentState is IslandState.Timer) {
                            lastPersistentState = updated
                        }
                    }

                    is IslandState.Call -> if (!current.isIncoming) {
                        // Increment call clock smoothly once every 4 ticks (1 second)
                        callTickAccumulator = (callTickAccumulator + 1) % 4
                        if (callTickAccumulator == 0) {
                            val updated = current.copy(durationSec = current.durationSec + 1)
                            _state.value = updated
                            if (lastPersistentState is IslandState.Call) {
                                lastPersistentState = updated
                            }
                        }
                    }

                    else -> Unit
                }
            }
        }
    }

    private var callTickAccumulator = 0
}

enum class DemoTrigger(val label: String) {
    MUSIC("Music Visualizer"),
    TIMER("Countdown Timer"),
    STOPWATCH("Stopwatch"),
    CHARGING("SuperVOOC Charge"),
    CALL("Incoming Call"),
    BLUETOOTH("Bluetooth Buds"),
    CLIPBOARD_DROP("Clipboard / Drop"),
    NOTIFICATION("Heads-Up Pill"),
    IDLE("Collapse Idle")
}
