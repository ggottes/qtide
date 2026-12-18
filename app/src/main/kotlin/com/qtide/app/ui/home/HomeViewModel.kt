package com.qtide.app.ui.home

import android.app.Application
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.qtide.app.QtideApplication
import com.qtide.app.data.SettingsStore
import com.qtide.app.service.ServerController
import com.qtide.app.ui.AccountUiState
import com.qtide.app.ui.AppState
import com.qtide.core.model.Service
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * Single source of truth for the UI: combines the shared server state, settings revision
 * (account labels, onboarding) and a manual refresh tick (notification permission) into
 * [AppState].
 */
class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as QtideApplication).container
    private val refreshTick = MutableStateFlow(0)

    val settings: SettingsStore get() = container.settings

    val state: StateFlow<AppState> = combine(
        ServerController.state,
        settings.revision,
        refreshTick,
    ) { _, _, _ -> snapshot() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, snapshot())

    fun refresh() {
        refreshTick.value = refreshTick.value + 1
    }

    fun clearAccount(service: Service) {
        container.clearAccount(service)
        refresh()
    }

    fun completeOnboarding() {
        settings.onboardingDone = true
        ServerController.start(getApplication())
        refresh()
    }

    private fun snapshot(): AppState {
        val accounts = Service.entries.associateWith { service ->
            val stored = settings.storedAccount(service)
            if (stored != null) {
                AccountUiState.SignedIn(
                    label = stored.label,
                    plan = stored.plan,
                    country = stored.country,
                    qualitySummary = stored.qualitySummary,
                )
            } else {
                AccountUiState.SignedOut
            }
        }
        val targets = selectedTargets()
        return AppState(
            server = ServerController.state.value,
            pathKey = settings.pathKey(),
            accounts = accounts,
            onboardingDone = settings.onboardingDone,
            notificationsAllowed = NotificationManagerCompat.from(getApplication()).areNotificationsEnabled(),
            selectedTargets = targets,
            connectionsOnboarded = settings.connectionsOnboarded,
        )
    }

    private fun selectedTargets(): Set<com.qtide.app.data.TargetApp> = buildSet {
        if (settings.targetMochy) add(com.qtide.app.data.TargetApp.MOCHY)
        if (settings.targetBitchord) add(com.qtide.app.data.TargetApp.BITCHORD)
    }

    /** Starts the server (also used by the Home hero retry action). */
    fun startServer() {
        ServerController.start(getApplication())
    }

    fun stopServer() {
        ServerController.stop(getApplication())
    }

    fun restartServer() {
        ServerController.restart(getApplication())
    }

    fun hideSetupCard() {
        settings.connectionsOnboarded = true
    }

    /** Persists the target-app selection from the picker sheet. */
    fun setTargets(targets: Set<com.qtide.app.data.TargetApp>) {
        settings.targetMochy = com.qtide.app.data.TargetApp.MOCHY in targets
        settings.targetBitchord = com.qtide.app.data.TargetApp.BITCHORD in targets
        refresh()
    }
}
