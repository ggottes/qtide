package com.qtide.app

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qtide.app.service.ServerController
import com.qtide.app.ui.navigation.QtideNavHost
import com.qtide.app.ui.theme.QtideTheme
import com.qtide.app.ui.theme.ThemeMode
import com.qtide.app.util.AppLocale

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val container = (application as QtideApplication).container
        setContent {
            val revision by container.settings.revision.collectAsStateWithLifecycle()
            val themeMode = remember(revision) { ThemeMode.fromKey(container.settings.themeMode) }
            val dynamicColor = remember(revision) { container.settings.dynamicColor }
            QtideTheme(themeMode = themeMode, dynamicColor = dynamicColor) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    QtideNavHost(startOnboarding = !container.settings.onboardingDone)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        ServerController.ensureStarted(this)
    }
}
