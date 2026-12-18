package com.qtide.app

import android.app.Application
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
}
