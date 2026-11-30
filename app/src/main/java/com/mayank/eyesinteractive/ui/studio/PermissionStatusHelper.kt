package com.mayank.eyesinteractive.ui.studio

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.highcapable.yukihookapi.YukiHookAPI
import com.mayank.eyesinteractive.service.IslandAccessibilityService
import com.mayank.eyesinteractive.service.IslandNotificationListener

/** Live diagnostic snapshot of root/hook status and Android permissions. */
data class EnvironmentStatus(
    val isLsposedActive: Boolean,
    val isOverlayGranted: Boolean,
    val isNotificationListenerEnabled: Boolean,
    val isAccessibilityEnabled: Boolean,
    val isNotificationsGranted: Boolean,
    val isBluetoothGranted: Boolean
) {
    val corePermissionsReady: Boolean
        get() = isOverlayGranted && isNotificationListenerEnabled
}

object PermissionStatusHelper {

    fun inspect(context: Context): EnvironmentStatus {
        val lsposed = runCatching { YukiHookAPI.Status.isModuleActive }.getOrDefault(false)
        val overlay = Settings.canDrawOverlays(context)
        val notifListener = isNotificationListenerEnabled(context)
        val accessibility = IslandAccessibilityService.isConnected || isAccessibilityServiceListed(context)
        val postNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val bluetooth = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.BLUETOOTH_CONNECT
        ) == PackageManager.PERMISSION_GRANTED

        return EnvironmentStatus(
            isLsposedActive = lsposed,
            isOverlayGranted = overlay,
            isNotificationListenerEnabled = notifListener,
            isAccessibilityEnabled = accessibility,
            isNotificationsGranted = postNotif,
            isBluetoothGranted = bluetooth
        )
    }

    fun openOverlaySettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun openNotificationListenerSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun openAppNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    private fun isNotificationListenerEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        val flat = ComponentName(context, IslandNotificationListener::class.java).flattenToString()
        return enabled.split(':').any { it.equals(flat, ignoreCase = true) || it.contains(context.packageName) }
    }

    private fun isAccessibilityServiceListed(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        val flat = ComponentName(context, IslandAccessibilityService::class.java).flattenToString()
        return enabled.split(':').any { it.equals(flat, ignoreCase = true) }
    }
}
