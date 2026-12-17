package com.qtide.app.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.StateFlow

/** Small facade the UI uses to start/stop the foreground server service and observe its state. */
object ServerController {
    val state: StateFlow<ServerState> get() = LocalServerService.state

    fun start(context: Context) {
        val intent = Intent(context.applicationContext, LocalServerService::class.java)
            .setAction(LocalServerService.ACTION_START)
        ContextCompat.startForegroundService(context.applicationContext, intent)
    }

    fun stop(context: Context) {
        val intent = Intent(context.applicationContext, LocalServerService::class.java)
            .setAction(LocalServerService.ACTION_STOP)
        context.applicationContext.startService(intent)
    }
}
