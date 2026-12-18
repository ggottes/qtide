package com.qtide.app.ui

import com.qtide.app.data.TargetApp
import com.qtide.app.service.ServerState
import com.qtide.core.model.Service

sealed interface AccountUiState {
    data object SignedOut : AccountUiState
    data object Checking : AccountUiState
    data class SignedIn(
        val label: String,
        val plan: String? = null,
        val country: String? = null,
        val qualitySummary: String? = null,
    ) : AccountUiState
    data class NeedsReauth(val message: String) : AccountUiState
    data class Error(val message: String) : AccountUiState
}

data class AppState(
    val server: ServerState,
    val pathKey: String,
    val accounts: Map<Service, AccountUiState>,
    val onboardingDone: Boolean,
    val notificationsAllowed: Boolean,
    val selectedTargets: Set<TargetApp> = emptySet(),
    val connectionsOnboarded: Boolean = false,
    /** Services whose account is being verified right now (session health store). */
    val verifying: Set<Service> = emptySet(),
    /** Last successful or failed verification time per service (wall-clock millis). */
    val lastCheckAt: Map<Service, Long> = emptyMap(),
)
