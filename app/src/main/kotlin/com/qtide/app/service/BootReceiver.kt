package com.qtide.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.qtide.app.AppContainer
import com.qtide.app.data.SettingsStore

/**
 * Brings the server back after a reboot or an app update. Fires on `BOOT_COMPLETED` and
 * `MY_PACKAGE_REPLACED` only after onboarding; it starts the server when the user asked for
 * it to keep running (`serverShouldRun`) or enabled Settings → Start on boot (`serverBoot`).
 * Android 15+ restricts some foreground service types from BOOT_COMPLETED; `specialUse` is
 * allowed, and if a future Android version refuses the start the attempt fails harmlessly and
 * the 15-minute watchdog ([ServerWatchdogReceiver]) or opening the app retries.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val app = context.applicationContext
        val settings = SettingsStore(app)
        if (!settings.onboardingDone) return
        if (!settings.serverBoot && !settings.serverShouldRun) return
        val attempted = runCatching { ServerController.start(app) }.isSuccess
        ServerWatchdogReceiver.schedule(app)
        runCatching {
            val container = AppContainer.from(app)
            val tag = if (action == Intent.ACTION_MY_PACKAGE_REPLACED) "update" else "boot"
            container.log.info(
                "service",
                if (attempted) "$tag: server start requested" else "$tag: server could not be started",
            )
        }
    }
}
