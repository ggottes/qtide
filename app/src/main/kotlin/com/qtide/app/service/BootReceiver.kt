package com.qtide.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.qtide.app.AppContainer
import com.qtide.app.data.SettingsStore

/**
 * Optional "start on boot" (Settings → `server_boot`, default off, experimental).
 * Only fires after the user has finished onboarding and enabled the switch. Android 15+
 * restricts some foreground service types from BOOT_COMPLETED; `specialUse` is allowed,
 * and if a future Android version refuses the start the app still starts the server when
 * it is opened ([ServerController.ensureStarted]), so the failure is harmless.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val app = context.applicationContext
        val settings = SettingsStore(app)
        if (!settings.serverBoot || !settings.onboardingDone) return
        val attempted = runCatching { ServerController.start(app) }.isSuccess
        runCatching {
            val container = AppContainer.from(app)
            container.log.info("service", if (attempted) "boot: server start requested" else "boot: server could not be started")
        }
    }
}
