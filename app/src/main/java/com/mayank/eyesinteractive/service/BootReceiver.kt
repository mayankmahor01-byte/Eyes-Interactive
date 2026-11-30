package com.mayank.eyesinteractive.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.mayank.eyesinteractive.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Automatically restarts the Dynamic Island overlay service after reboot if enabled. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = SettingsRepository(context).settingsFlow.first()
                if (settings.islandEnabled && Settings.canDrawOverlays(context)) {
                    DynamicIslandOverlayService.start(context)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
