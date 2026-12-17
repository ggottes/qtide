package com.qtide.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.qtide.app.service.ServerController
import com.qtide.app.ui.navigation.QtideNavHost
import com.qtide.app.ui.theme.QtideTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as QtideApplication).container
        setContent {
            QtideTheme {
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
