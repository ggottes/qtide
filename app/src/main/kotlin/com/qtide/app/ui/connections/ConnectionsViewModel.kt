package com.qtide.app.ui.connections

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
 * State for the Connections tab: server state, route root `pathKey`, account status per
 * service and the BitChord auth flag. Refreshes whenever the server state or a setting
 * (sign-in/sign-out, onboarding) changes.
 */
class ConnectionsViewModel(app: Application) : AndroidViewModel(app) {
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
        val targets = buildSet {
            if (settings.targetMochy) add(com.qtide.app.data.TargetApp.MOCHY)
            if (settings.targetBitchord) add(com.qtide.app.data.TargetApp.BITCHORD)
        }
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
}
