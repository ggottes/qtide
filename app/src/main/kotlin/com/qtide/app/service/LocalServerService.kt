package com.qtide.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.qtide.app.MainActivity
import com.qtide.app.R
import com.qtide.app.data.SettingsStore
import com.qtide.app.server.ProtocolService
import com.qtide.app.server.ServiceRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.net.BindException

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
 * Mochy or BitChord streams from 127.0.0.1:8765.
 */
class LocalServerService : Service() {

    private lateinit var settings: SettingsStore

    @Volatile
    private var protocol: ProtocolService? = null

    override fun onCreate() {
        super.onCreate()
        settings = SettingsStore(applicationContext)
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopServer()
            runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
            stopSelf()
            return START_NOT_STICKY
        }
        startForeground(NOTIFICATION_ID, buildNotification())
        startServer()
        return START_NOT_STICKY
    }

    private fun startServer() {
        if (protocol != null) return
        _state.value = ServerState.Starting
        val port = settings.port
        val p = ProtocolService(
            context = applicationContext,
            pathKey = settings.pathKey(),
            port = port,
            registry = ServiceRegistry(),
        )
        try {
            p.start()
            protocol = p
            _state.value = ServerState.Running(port)
        } catch (e: BindException) {
            _state.value = ServerState.PortBusy(port)
            runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
            stopSelf()
        } catch (e: Exception) {
            _state.value = ServerState.Error(e.javaClass.simpleName)
            runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
            stopSelf()
        }
    }

    private fun stopServer() {
        protocol?.stop()
        protocol = null
        _state.value = ServerState.Stopped
    }

    override fun onDestroy() {
        protocol?.stop()
        protocol = null
        val current = state.value
        if (current is ServerState.Running || current is ServerState.Starting) {
            _state.value = ServerState.Stopped
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        )
        channel.description = getString(R.string.notification_channel_desc)
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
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
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText("127.0.0.1:${settings.port}")
            .setContentIntent(openIntent)
            .addAction(0, getString(R.string.notification_stop), stopIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    companion object {
        const val ACTION_START = "com.qtide.app.action.START"
        const val ACTION_STOP = "com.qtide.app.action.STOP"
        private const val CHANNEL_ID = "qtide_server"
        private const val NOTIFICATION_ID = 1001

        private val _state = MutableStateFlow<ServerState>(ServerState.Stopped)

        /** Observable server state shared by the service and the Compose UI. */
        val state: StateFlow<ServerState> = _state
    }
}
