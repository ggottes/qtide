package com.qtide.app.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.qtide.app.data.SettingsStore
import kotlinx.coroutines.flow.StateFlow

/** Small facade the UI uses to start/stop the foreground server service and observe its state. */
object ServerController {
    val state: StateFlow<ServerState> get() = LocalServerService.state

    fun start(context: Context) {
        val app = context.applicationContext
        val intent = Intent(app, LocalServerService::class.java)
            .setAction(LocalServerService.ACTION_START)
        ContextCompat.startForegroundService(app, intent)
    }

    fun stop(context: Context) {
        val app = context.applicationContext
        val intent = Intent(app, LocalServerService::class.java)
            .setAction(LocalServerService.ACTION_STOP)
        app.startService(intent)
    }

    /** Queues STOP then START so the server rebinds with the current settings/cache limits. */
    fun restart(context: Context) {
        stop(context)
        start(context)
    }

    /**
     * Starts the server when the UI opens, only if the autostart setting is on (default)
     * and onboarding has been completed. No-op while already running/starting.
     */
    fun ensureStarted(context: Context) {
        val app = context.applicationContext
        val settings = SettingsStore(app)
        if (!settings.serverAutostart || !settings.onboardingDone) return
        val current = state.value
        if (current is ServerState.Running || current is ServerState.Starting) return
        start(app)
    }
}
