package com.qtide.app.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.qtide.app.AppContainer
import com.qtide.app.data.SettingsStore

/**
 * Inexact 15-minute watchdog (`AlarmManager.setAndAllowWhileIdle`): if the user wants the
 * server running (`serverShouldRun`) but OEM battery management killed the process or the
 * service is no longer alive, this tries to bring it back. `setAndAllowWhileIdle` needs no
 * exact-alarm permission and fires even in Doze; Android 12+ may still refuse a background
 * foreground-service start unless Qtide is exempt from battery optimisation, in which case
 * the attempt is skipped harmlessly and retried on the next alarm.
 */
class ServerWatchdogReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_WATCHDOG) return
        val app = context.applicationContext
        val settings = SettingsStore(app)
        if (!settings.onboardingDone || !settings.serverShouldRun) return
        val current = LocalServerService.state.value
        if (current is ServerState.Running || current is ServerState.Starting || current is ServerState.PortBusy) {
            schedule(app)
            return
        }
        val attempted = runCatching { ServerController.start(app) }.isSuccess
        runCatching {
            AppContainer.from(app).log.info(
                "service",
                if (attempted) "watchdog: server start requested" else "watchdog: start not allowed",
            )
        }
        schedule(app)
    }

    companion object {
        const val ACTION_WATCHDOG = "com.qtide.app.action.WATCHDOG"
        const val INTERVAL_MS = 15L * 60L * 1000L
        private const val REQUEST_CODE = 4201

        private fun pendingIntent(context: Context): PendingIntent {
            val app = context.applicationContext
            return PendingIntent.getBroadcast(
                app,
                REQUEST_CODE,
                Intent(app, ServerWatchdogReceiver::class.java).setAction(ACTION_WATCHDOG),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        /** Arms (or re-arms) the next watchdog check in 15 minutes. */
        fun schedule(context: Context) {
            runCatching {
                val app = context.applicationContext
                val am = app.getSystemService(AlarmManager::class.java) ?: return
                am.setAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    SystemClock.elapsedRealtime() + INTERVAL_MS,
                    pendingIntent(app),
                )
            }
        }

        /** Disarms the watchdog after an explicit stop or the idle auto-stop. */
        fun cancel(context: Context) {
            runCatching {
                val app = context.applicationContext
                app.getSystemService(AlarmManager::class.java)?.cancel(pendingIntent(app))
            }
        }
    }
}
