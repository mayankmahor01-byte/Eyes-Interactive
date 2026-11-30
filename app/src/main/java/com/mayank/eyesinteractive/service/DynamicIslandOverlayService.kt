package com.mayank.eyesinteractive.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.mayank.eyesinteractive.MainActivity
import com.mayank.eyesinteractive.R
import com.mayank.eyesinteractive.data.EyesSettings
import com.mayank.eyesinteractive.data.SettingsRepository
import com.mayank.eyesinteractive.island.DynamicIslandPill
import com.mayank.eyesinteractive.island.IslandMode
import com.mayank.eyesinteractive.island.IslandState
import com.mayank.eyesinteractive.island.IslandStateController
import com.mayank.eyesinteractive.ui.components.NativeWindowBlurHelper
import com.mayank.eyesinteractive.ui.theme.EyesInteractiveTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Persistent foreground overlay service hosting the hardware-blurred Dynamic Island pill
 * above the display cutout, dynamically reacting to calibration, charging, Bluetooth,
 * and clipboard events.
 */
class DynamicIslandOverlayService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var clipboardManager: ClipboardManager
    private var overlayView: ComposeView? = null
    private var overlayParams: WindowManager.LayoutParams? = null
    private val lifecycleOwner = OverlayLifecycleOwner()

    private val systemEventReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_POWER_CONNECTED -> handleChargingEvent()
                BluetoothDevice.ACTION_ACL_CONNECTED -> handleBluetoothConnect(intent)
            }
        }
    }

    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
        val clip = clipboardManager.primaryClip ?: return@OnPrimaryClipChangedListener
        val text = clip.getItemAt(0)?.coerceToText(this)?.toString()?.trim().orEmpty()
        if (text.isNotEmpty()) {
            IslandStateController.publishTransientState(
                IslandState.ClipboardDrop(
                    previewText = text,
                    mimeLabel = if (clip.description.hasMimeType("text/*")) "Clipboard Snippet" else "File / Media Drop",
                    itemCount = clip.itemCount,
                    isFileDrop = !clip.description.hasMimeType("text/plain")
                ),
                targetMode = IslandMode.COMPACT,
                durationMs = 4_000L
            )
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        settingsRepository = SettingsRepository(this)
        clipboardManager = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager

        startForegroundNotification()

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        attachOverlayView()
        registerSystemReceivers()
        observeCalibrationAndMode()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        runCatching { unregisterReceiver(systemEventReceiver) }
        runCatching { clipboardManager.removePrimaryClipChangedListener(clipboardListener) }
        overlayView?.let { runCatching { windowManager.removeViewImmediate(it) } }
        overlayView = null
        lifecycleOwner.onDestroy()
        serviceScope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun attachOverlayView() {
        lifecycleOwner.onCreate()
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            y = dpToPx(10f)
        }
        NativeWindowBlurHelper.applyOverlayBackdropBlur(windowManager, params, blurRadiusPx = 56)
        overlayParams = params

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setContent {
                val settings by settingsRepository.settingsFlow.collectAsState(initial = EyesSettings())
                val islandState by IslandStateController.state.collectAsState()
                val islandMode by IslandStateController.mode.collectAsState()

                EyesInteractiveTheme(preset = settings.themePreset) {
                    Box(modifier = Modifier.wrapContentSize()) {
                        DynamicIslandPill(
                            state = islandState,
                            mode = islandMode,
                            settings = settings,
                            handler = IslandStateController.interactionHandler,
                            onToggleExpand = IslandStateController::toggleExpanded
                        )
                    }
                }
            }
        }

        overlayView = composeView
        windowManager.addView(composeView, params)
        lifecycleOwner.onResume()
    }

    private fun observeCalibrationAndMode() {
        serviceScope.launch {
            combine(
                settingsRepository.settingsFlow,
                IslandStateController.mode
            ) { settings, mode -> settings to mode }.collectLatest { (settings, _) ->
                val params = overlayParams ?: return@collectLatest
                val view = overlayView ?: return@collectLatest
                params.x = dpToPx(settings.islandOffsetX)
                params.y = dpToPx(settings.islandOffsetY)
                NativeWindowBlurHelper.applyOverlayBackdropBlur(
                    windowManager,
                    params,
                    settings.blurIntensityPx.roundToInt()
                )
                runCatching { windowManager.updateViewLayout(view, params) }
            }
        }
    }

    private fun registerSystemReceivers() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(systemEventReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(systemEventReceiver, filter)
        }
        clipboardManager.addPrimaryClipChangedListener(clipboardListener)
    }

    private fun handleChargingEvent() {
        val batteryMgr = getSystemService(BATTERY_SERVICE) as BatteryManager
        val pct = batteryMgr.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
        val currentUa = abs(batteryMgr.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW))
        val estimatedWatts = ((currentUa / 1_000_000f) * 4.2f).roundToInt().coerceAtLeast(10)
        IslandStateController.publishTransientState(
            IslandState.Charging(
                batteryPercent = pct,
                wattageLabel = "${estimatedWatts}W Fast Charge",
                isSuperVooc = estimatedWatts >= 24
            ),
            targetMode = IslandMode.COMPACT,
            durationMs = 4_500L
        )
    }

    private fun handleBluetoothConnect(intent: Intent) {
        val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        } ?: return

        val name = runCatching { device.name }.getOrNull().orEmpty().ifBlank { "Bluetooth Audio" }
        IslandStateController.publishTransientState(
            IslandState.Bluetooth(
                deviceName = name,
                batteryPercent = 90,
                deviceType = "Connected"
            ),
            targetMode = IslandMode.EXPANDED,
            durationMs = 4_200L
        )
    }

    private fun startForegroundNotification() {
        val mgr = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Dynamic Island Engine",
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            setShowBadge(false)
        }
        mgr.createNotificationChannel(channel)

        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Eyes Interactive")
            .setContentText("Dynamic Island overlay active")
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openIntent)
            .build()

        startForeground(NOTIFICATION_ID, notification)
    }

    private fun dpToPx(dp: Float): Int = (dp * resources.displayMetrics.density).roundToInt()

    private class OverlayLifecycleOwner :
        LifecycleOwner,
        ViewModelStoreOwner,
        SavedStateRegistryOwner {

        private val lifecycleRegistry = LifecycleRegistry(this)
        private val store = ViewModelStore()
        private val savedStateController = SavedStateRegistryController.create(this)

        override val lifecycle: Lifecycle get() = lifecycleRegistry
        override val viewModelStore: ViewModelStore get() = store
        override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

        fun onCreate() {
            savedStateController.performRestore(Bundle())
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        }

        fun onResume() {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        fun onDestroy() {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
            store.clear()
        }
    }

    companion object {
        private const val CHANNEL_ID = "eyes_dynamic_island_engine"
        private const val NOTIFICATION_ID = 1001
        const val ACTION_STOP = "com.mayank.eyesinteractive.ACTION_STOP_OVERLAY"

        fun start(context: Context) {
            val intent = Intent(context, DynamicIslandOverlayService::class.java)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, DynamicIslandOverlayService::class.java))
        }
    }
}
