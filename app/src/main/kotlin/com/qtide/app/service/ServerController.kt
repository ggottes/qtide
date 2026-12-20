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
        // Flip to Starting synchronously so callers that await a state transition never
        // match the previous terminal state (e.g. a stale PortBusy/Error before retry).
        LocalServerService.markStarting()
        val intent = Intent(app, LocalServerService::class.java)
            .setAction(LocalServerService.ACTION_START)
        runCatching { ContextCompat.startForegroundService(app, intent) }.onSuccess {
            // Remember the user's intent so the sticky restart, boot receiver and the
            // 15-minute watchdog bring the server back if the OS/OEM kills the process.
            SettingsStore(app).serverShouldRun = true
            ServerWatchdogReceiver.schedule(app)
        }.onFailure { e ->
            LocalServerService.markStartFailed(e.javaClass.simpleName)
        }
    }

    /** Applies new cache limits to the live cache and trims it right away. */
    fun applyCacheLimits(maxMb: Int, maxFiles: Int) {
        LocalServerService.updateCacheLimits(maxMb.toLong() * 1024L * 1024L, maxFiles)
    }

    fun stop(context: Context) {
        val app = context.applicationContext
        // Clear the "should run" flag before the service handles ACTION_STOP so neither the
        // watchdog nor the boot receiver resurrects a server the user stopped.
        SettingsStore(app).serverShouldRun = false
        ServerWatchdogReceiver.cancel(app)
        val intent = Intent(app, LocalServerService::class.java)
            .setAction(LocalServerService.ACTION_STOP)
        app.startService(intent)
    }

    /** Rebinds the running server with the current settings/cache limits (one ACTION_RESTART). */
    fun restart(context: Context) {
        val app = context.applicationContext
        LocalServerService.markStarting()
        val intent = Intent(app, LocalServerService::class.java)
            .setAction(LocalServerService.ACTION_RESTART)
        runCatching { ContextCompat.startForegroundService(app, intent) }.onSuccess {
            SettingsStore(app).serverShouldRun = true
            ServerWatchdogReceiver.schedule(app)
        }.onFailure { e ->
            LocalServerService.markStartFailed(e.javaClass.simpleName)
        }
    }

    /** Restarts only when the server is not stopped (bind-affecting settings such as LAN sharing). */
    fun restartIfActive(context: Context) {
        if (state.value !is ServerState.Stopped) restart(context)
    }

    /**
     * Starts the server when the UI opens if onboarding is done and either the autostart
     * setting is on (default) or the user had left the server running (`serverShouldRun`).
     * No-op while already running/starting.
     */
    fun ensureStarted(context: Context) {
        val app = context.applicationContext
        val settings = SettingsStore(app)
        if (!settings.onboardingDone) return
        if (!settings.serverAutostart && !settings.serverShouldRun) return
        val current = state.value
        if (current is ServerState.Running || current is ServerState.Starting) return
        start(app)
    }
}
