package com.qtide.app

import android.app.Application
import com.qtide.app.service.LocalServerService

class QtideApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        LocalServerService.ensureChannel(this)
    }
}
