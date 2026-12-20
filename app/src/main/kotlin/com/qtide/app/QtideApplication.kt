package com.qtide.app

import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import com.qtide.app.service.LocalServerService
import com.qtide.app.util.AppLocale

class QtideApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLocale.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        AppLocale.ensureDefault(this)
        container = AppContainer(this)
        LocalServerService.ensureChannel(this)
        container.updates.autoCheckIfDue()
    }

    /**
     * Memory-pressure signal from the system (background trim on Android 14+ / pre-14
     * onTrimMemory levels). Logged so Diagnostics can show when the OS started reclaiming
     * memory right before a kill; the audio cache trims itself on its own limits.
     */
    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (!::container.isInitialized) return
        val name = when (level) {
            ComponentCallbacks2.TRIM_MEMORY_COMPLETE -> "COMPLETE"
            ComponentCallbacks2.TRIM_MEMORY_MODERATE -> "MODERATE"
            ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> "BACKGROUND"
            ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> "UI_HIDDEN"
            ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> "RUNNING_CRITICAL"
            ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> "RUNNING_LOW"
            ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE -> "RUNNING_MODERATE"
            else -> "LEVEL_$level"
        }
        runCatching { container.log.info("memory", "onTrimMemory level=$name") }
    }
}
