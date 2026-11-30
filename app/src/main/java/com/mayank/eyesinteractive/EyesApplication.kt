package com.mayank.eyesinteractive

import android.app.Application

/**
 * Application entry point for Eyes Interactive.
 *
 * Hosts process-wide theme/service initialization while keeping LSPosed hook logic
 * cleanly isolated in the hook package for Phase 3.
 */
class EyesApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        @Volatile
        lateinit var instance: EyesApplication
            private set
    }
}
