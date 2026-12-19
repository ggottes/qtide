package com.qtide.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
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
 * Foreground service hosting the loopback HTTP server. Started/stopped via
 * [ServerController] (ACTION_START / ACTION_STOP); keeps the process alive while
 * Mochy or BitChord streams from 127.0.0.1:8765. Holds a 10-minute-timeout partial
 * wake lock while requests are in flight.
 */
class LocalServerService : Service() {

    private lateinit var container: AppContainer

    @Volatile
    private var protocol: ProtocolService? = null

    @Volatile
    private var wakeLock: PowerManager.WakeLock? = null

    private val activeRequests = AtomicInteger(0)

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLocale.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        container = (application as QtideApplication).container
        ensureChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopServer()
                runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_RESTART -> {
                stopServer()
                startForeground(NOTIFICATION_ID, buildNotification(ServerState.Starting))
                startServer()
                return START_NOT_STICKY
            }
        }
        startForeground(NOTIFICATION_ID, buildNotification(ServerState.Starting))
        startServer()
        return START_NOT_STICKY
    }

    private fun startServer() {
        val existing = protocol
        if (existing != null && existing.isRunning) {
            updateNotification()
            return
        }
        _state.value = ServerState.Starting
        updateNotification()
        val port = container.settings.port
        val pathKey = container.settings.pathKey()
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
                ServiceRegistry.productionBackends(container.secretSource, appleEngine = container.appleEngine),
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
            onRequestStarted = { acquireWakeLock() },
            onRequestFinished = { releaseWakeLock() },
            bitchordAuthEnabled = { container.settings.bitchordAuthEnabled },
            explicitPolicy = { ExplicitPolicy.fromKey(container.settings.explicitPolicy) },
            stats = container.serverStats,
        )
        try {
            container.serverStats.onServerStarted()
            p.start()
            protocol = p
            activeCache = cache
            _state.value = ServerState.Running(port)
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
            runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
            stopSelf()
        }
    }

    private fun stopServer() {
        protocol?.stop()
        protocol = null
        activeCache = null
        releaseWakeLockNow()
        container.serverStats.onServerStopped()
        _state.value = ServerState.Stopped
    }

    override fun onDestroy() {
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
        val text = when (state) {
            is ServerState.Running -> getString(R.string.notification_text_running, state.port)
            is ServerState.PortBusy -> getString(R.string.notification_text_port_busy, state.port)
            ServerState.Stopped -> getString(R.string.notification_text_stopped)
            ServerState.Starting -> getString(R.string.notification_text_running, container.settings.port)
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
