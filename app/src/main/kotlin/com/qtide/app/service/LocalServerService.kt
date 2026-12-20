package com.qtide.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.qtide.app.AppContainer
import com.qtide.app.MainActivity
import com.qtide.app.QtideApplication
import com.qtide.app.R
import com.qtide.app.server.ProtocolService
import com.qtide.app.server.ServiceRegistry
import com.qtide.app.util.AppLocale
import com.qtide.core.search.ExplicitPolicy
import com.qtide.core.server.AudioCache
import com.qtide.core.server.IdleAutoStop
import com.qtide.core.server.RequestLogMasker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.net.BindException
import java.util.concurrent.atomic.AtomicInteger

sealed interface ServerState {
    data object Stopped : ServerState
    data object Starting : ServerState
    data class Running(val port: Int) : ServerState
    data class PortBusy(val port: Int) : ServerState
    data class Error(val message: String) : ServerState
}

/**
 * Foreground service hosting the local HTTP server (loopback-only by default; `0.0.0.0`
 * while LAN sharing is on). Started/stopped via [ServerController] (ACTION_START /
 * ACTION_STOP); keeps the process alive while Mochy/BitChord/LastWave stream from
 * 127.0.0.1:8765 or from the device's LAN address. Holds a 10-minute-timeout partial wake
 * lock while requests are in flight. The service stops itself after the configured idle
 * period (default 30 min, independent of LAN sharing; never while a request, download job
 * or wake lock is active), removing the notification.
 */
class LocalServerService : Service() {

    private lateinit var container: AppContainer

    @Volatile
    private var protocol: ProtocolService? = null

    @Volatile
    private var wakeLock: PowerManager.WakeLock? = null

    private val activeRequests = AtomicInteger(0)
    private val idleAutoStop = IdleAutoStop()
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    private val idleCheck = Runnable { checkIdle() }

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLocale.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        container = (application as QtideApplication).container
        ensureChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val settings = container.settings
        when (intent?.action) {
            ACTION_STOP -> {
                // Explicit stop: never let the sticky restart, boot receiver or watchdog revive it.
                settings.serverShouldRun = false
                ServerWatchdogReceiver.cancel(this)
                stopServer()
                runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_RESTART -> {
                settings.serverShouldRun = true
                stopServer()
                if (!enterForeground()) return START_NOT_STICKY
                startServer()
                ServerWatchdogReceiver.schedule(this)
                return START_STICKY
            }
            ACTION_START -> settings.serverShouldRun = true
            null -> {
                // System sticky restart (process was killed by the OS/OEM): only come back
                // while the user still wants the server running.
                if (!settings.serverShouldRun) {
                    stopSelf()
                    return START_NOT_STICKY
                }
            }
            else -> settings.serverShouldRun = true
        }
        if (!enterForeground()) return START_NOT_STICKY
        startServer()
        if (settings.serverShouldRun) {
            ServerWatchdogReceiver.schedule(this)
            return START_STICKY
        }
        return START_NOT_STICKY
    }

    /**
     * Promotes the service to foreground with the "starting" notification. Android 12+ can
     * refuse a background foreground-service start (OEM battery savers, watchdog alarms while
     * Qtide is not exempted); in that case the service stops quietly and the watchdog or the
     * next app open retries instead of crashing the app.
     */
    private fun enterForeground(): Boolean = try {
        startForeground(NOTIFICATION_ID, buildNotification(ServerState.Starting))
        true
    } catch (e: IllegalStateException) {
        // Includes ForegroundServiceStartNotAllowedException (API 31+).
        onForegroundStartRefused(e)
        false
    } catch (e: SecurityException) {
        onForegroundStartRefused(e)
        false
    }

    private fun onForegroundStartRefused(e: Exception) {
        container.log.warn("service", "foreground start not allowed: ${e.javaClass.simpleName}")
        if (_state.value is ServerState.Starting) _state.value = ServerState.Stopped
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    private fun startServer() {
        mainHandler.removeCallbacks(idleCheck)
        val existing = protocol
        if (existing != null && existing.isRunning) {
            idleAutoStop.noteActivity()
            updateNotification()
            scheduleIdleCheck()
            return
        }
        _state.value = ServerState.Starting
        updateNotification()
        val port = container.settings.port
        val pathKey = container.settings.pathKey()
        val lanSharing = container.settings.lanSharingEnabled
        val cache = AudioCache(
            dir = java.io.File(applicationContext.cacheDir, "audio"),
            maxBytes = container.settings.cacheMaxMb.toLong() * 1024L * 1024L,
            maxFiles = container.settings.cacheMaxFiles,
        )
        val p = ProtocolService(
            context = applicationContext,
            pathKey = pathKey,
            port = port,
            registry = ServiceRegistry(
                ServiceRegistry.productionBackends(
                    container.secretSource,
                    appleEngine = container.appleEngine,
                    amazonEngine = container.amazonEngine,
                ),
            ),
            cache = cache,
            requestLogger = { req, status, bytes, ms ->
                val line = RequestLogMasker.format(
                    method = req.method,
                    path = req.path,
                    query = req.query,
                    pathKey = pathKey,
                    status = status,
                    bytes = bytes,
                    ms = ms,
                )
                container.log.info("http", line)
            },
            onRequestStarted = {
                idleAutoStop.noteActivity()
                acquireWakeLock()
            },
            onRequestFinished = {
                releaseWakeLock()
                idleAutoStop.noteActivity()
            },
            bitchordAuthEnabled = { container.settings.bitchordAuthEnabled },
            explicitPolicy = { ExplicitPolicy.fromKey(container.settings.explicitPolicy) },
            stats = container.serverStats,
            bindHost = if (lanSharing) LAN_BIND_HOST else LOOPBACK_BIND_HOST,
            fillLogger = { line -> container.log.info("fill", line) },
            language = { container.settings.language },
        )
        try {
            container.serverStats.onServerStarted()
            p.start()
            protocol = p
            activeCache = cache
            val actualPort = p.actualPort
            if (actualPort != port) {
                container.log.warn("service", "port $port is in use; server moved to $actualPort")
            }
            _state.value = ServerState.Running(actualPort)
            idleAutoStop.noteActivity()
            scheduleIdleCheck()
            updateNotification()
        } catch (e: BindException) {
            // Keep the foreground service alive with a "port busy" notification so the
            // user can close the other app and press Start again from the UI.
            container.serverStats.onServerStopped()
            _state.value = ServerState.PortBusy(port)
            updateNotification()
        } catch (e: Exception) {
            container.serverStats.onServerStopped()
            _state.value = ServerState.Error(e.javaClass.simpleName)
            updateNotification()
            // Do not let the watchdog retry a deterministic startup failure every 15 minutes.
            container.settings.serverShouldRun = false
            ServerWatchdogReceiver.cancel(this)
            runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
            stopSelf()
        }
    }

    private fun stopServer() {
        mainHandler.removeCallbacks(idleCheck)
        protocol?.stop()
        protocol = null
        activeCache = null
        releaseWakeLockNow()
        container.serverStats.onServerStopped()
        _state.value = ServerState.Stopped
    }

    // ---- idle auto-stop (LAN sharing on or off) -----------------------------

    private fun scheduleIdleCheck() {
        mainHandler.removeCallbacks(idleCheck)
        mainHandler.postDelayed(idleCheck, IDLE_CHECK_INTERVAL_MS)
    }

    private fun checkIdle() {
        mainHandler.removeCallbacks(idleCheck)
        val p = protocol
        if (p == null || !p.isRunning) return
        val settings = container.settings
        val timeoutMinutes = settings.idleAutoStopMinutes
        val active = activeRequests.get()
        val downloads = p.hasActiveDownloads()
        val lockHeld = wakeLock?.isHeld == true
        // A long transfer / download / wake lock keeps the server alive and restarts the
        // idle window when it ends.
        if (active > 0 || downloads || lockHeld) idleAutoStop.noteActivity()
        val stop = idleAutoStop.shouldStop(
            timeoutMinutes = timeoutMinutes,
            activeRequests = active,
            activeDownloads = downloads,
            wakeLockHeld = lockHeld,
        )
        if (stop) {
            container.log.info("service", "idle auto-stop after $timeoutMinutes min without requests")
            container.settings.serverShouldRun = false
            ServerWatchdogReceiver.cancel(this)
            stopServer()
            runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
            stopSelf()
            return
        }
        mainHandler.postDelayed(idleCheck, IDLE_CHECK_INTERVAL_MS)
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(idleCheck)
        protocol?.stop()
        protocol = null
        activeCache = null
        releaseWakeLockNow()
        container.serverStats.onServerStopped()
        val current = _state.value
        if (current is ServerState.Running || current is ServerState.Starting) {
            _state.value = ServerState.Stopped
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // ---- wakelock skeleton --------------------------------------------------

    @Synchronized
    private fun acquireWakeLock() {
        activeRequests.incrementAndGet()
        acquireWakeLockIfNeededLocked()
    }

    @Synchronized
    private fun releaseWakeLock() {
        val remaining = activeRequests.decrementAndGet().coerceAtLeast(0)
        if (remaining > 0) {
            // A long transfer can outlive the 10-minute wake lock timeout; renew the window
            // while requests are still in flight so playback survives a locked screen.
            acquireWakeLockIfNeededLocked()
            return
        }
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
    }

    private fun acquireWakeLockIfNeededLocked() {
        if (activeRequests.get() <= 0) return
        runCatching {
            val lock = wakeLock ?: getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
                .apply { setReferenceCounted(false) }
                .also { wakeLock = it }
            if (!lock.isHeld) lock.acquire(WAKE_LOCK_TIMEOUT_MS)
        }
    }

    @Synchronized
    private fun releaseWakeLockNow() {
        activeRequests.set(0)
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
    }

    // ---- notification -------------------------------------------------------

    private fun updateNotification() {
        runCatching {
            getSystemService(NotificationManager::class.java)
                .notify(NOTIFICATION_ID, buildNotification(_state.value))
        }
    }

    private fun buildNotification(state: ServerState): Notification {
        val runningPort = when (state) {
            is ServerState.Running -> state.port
            is ServerState.PortBusy -> state.port
            ServerState.Starting -> container.settings.port
            else -> null
        }
        val lanHost = if (container.settings.lanSharingEnabled) {
            com.qtide.core.util.LocalHosts.lanIpv4()
        } else {
            null
        }
        val text = when (state) {
            is ServerState.Running, ServerState.Starting ->
                getString(R.string.notification_text_running, lanHost ?: LOOPBACK_BIND_HOST, runningPort ?: container.settings.port)
            is ServerState.PortBusy -> getString(R.string.notification_text_port_busy, state.port)
            ServerState.Stopped -> getString(R.string.notification_text_stopped)
            is ServerState.Error -> getString(R.string.notification_text_stopped)
        }
        val title = if (state is ServerState.Stopped) {
            getString(R.string.notification_title_stopped)
        } else {
            getString(R.string.notification_title)
        }
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, LocalServerService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val restartIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, LocalServerService::class.java).setAction(ACTION_RESTART),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openIntent)
            .addAction(0, getString(R.string.notification_restart), restartIntent)
            .addAction(0, getString(R.string.notification_stop), stopIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    companion object {
        const val ACTION_START = "com.qtide.app.action.START"
        const val ACTION_STOP = "com.qtide.app.action.STOP"
        const val ACTION_RESTART = "com.qtide.app.action.RESTART"
        private const val CHANNEL_ID = "qtide_server"
        private const val NOTIFICATION_ID = 1001
        private const val WAKE_LOCK_TAG = "qtide:server"
        private const val WAKE_LOCK_TIMEOUT_MS = 10L * 60L * 1000L
        const val LOOPBACK_BIND_HOST = "127.0.0.1"
        const val LAN_BIND_HOST = "0.0.0.0"
        private const val IDLE_CHECK_INTERVAL_MS = 15_000L

        private val _state = MutableStateFlow<ServerState>(ServerState.Stopped)

        /** Observable server state shared by the service and the Compose UI. */
        val state: StateFlow<ServerState> = _state

        @Volatile
        private var activeCache: AudioCache? = null

        /** Marks the server as starting before the service receives ACTION_START. */
        internal fun markStarting() {
            val current = _state.value
            if (current is ServerState.Running || current is ServerState.Starting) return
            _state.value = ServerState.Starting
        }

        internal fun markStartFailed(reason: String) {
            _state.value = ServerState.Error(reason)
        }

        internal fun updateCacheLimits(maxBytes: Long, maxFiles: Int) {
            activeCache?.updateLimits(maxBytes, maxFiles)
        }

        /** Creates the LOW-importance `qtide_server` notification channel (idempotent). */
        fun ensureChannel(context: Context) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            )
            channel.description = context.getString(R.string.notification_channel_desc)
            nm.createNotificationChannel(channel)
        }
    }
}
