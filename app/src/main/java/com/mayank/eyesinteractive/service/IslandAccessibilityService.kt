package com.mayank.eyesinteractive.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Optional AccessibilityService fallback for non-hooked devices, assisting
 * Dynamic Island state awareness without reading private screen contents.
 */
class IslandAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        isConnected = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            currentForegroundPackage = event.packageName?.toString()
        }
    }

    override fun onInterrupt() {
        isConnected = false
    }

    override fun onDestroy() {
        super.onDestroy()
        isConnected = false
    }

    companion object {
        @Volatile
        var isConnected: Boolean = false
            private set

        @Volatile
        var currentForegroundPackage: String? = null
            private set
    }
}
