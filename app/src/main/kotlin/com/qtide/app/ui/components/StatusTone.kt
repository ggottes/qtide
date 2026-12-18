package com.qtide.app.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import com.qtide.app.service.ServerState
import com.qtide.app.ui.AccountUiState
import com.qtide.app.ui.theme.LocalSuccessRoles

/** Semantic status tones; every pill/banner color is derived from the theme roles in one place. */
enum class StatusTone { RUNNING, STARTING, STOPPED, WARNING, ERROR, INFO }

/**
 * Theme-role colors for one [StatusTone]: capsule background, content, status dot and an
 * optional halo alpha drawn around the dot (mockup `.pill.run` / `.pill.err`).
 */
@Immutable
data class StatusColors(
    val container: Color,
    val content: Color,
    val dot: Color,
    val halo: Float = 0f,
)

@Composable
@ReadOnlyComposable
fun statusColors(tone: StatusTone): StatusColors {
    val scheme = MaterialTheme.colorScheme
    return when (tone) {
        StatusTone.RUNNING -> LocalSuccessRoles.current.let { success ->
            StatusColors(
                container = success.successContainer,
                content = success.onSuccessContainer,
                dot = success.successDot,
                halo = 0.24f,
            )
        }
        StatusTone.STARTING, StatusTone.WARNING -> StatusColors(
            container = scheme.tertiaryContainer,
            content = scheme.onTertiaryContainer,
            dot = scheme.tertiary,
        )
        StatusTone.STOPPED -> StatusColors(
            container = scheme.surfaceContainerHighest,
            content = scheme.onSurfaceVariant,
            dot = scheme.onSurfaceVariant,
        )
        StatusTone.ERROR -> StatusColors(
            container = scheme.errorContainer,
            content = scheme.onErrorContainer,
            dot = scheme.error,
            halo = 0.22f,
        )
        StatusTone.INFO -> StatusColors(
            container = scheme.primaryContainer,
            content = scheme.onPrimaryContainer,
            dot = scheme.primary,
        )
    }
}

/** Maps the local server state to its semantic tone. */
fun serverTone(state: ServerState): StatusTone = when (state) {
    is ServerState.Running -> StatusTone.RUNNING
    ServerState.Starting -> StatusTone.STARTING
    ServerState.Stopped -> StatusTone.STOPPED
    is ServerState.PortBusy, is ServerState.Error -> StatusTone.ERROR
}

/** Maps an account UI state to its semantic tone. */
fun accountTone(account: AccountUiState): StatusTone = when (account) {
    is AccountUiState.SignedIn -> StatusTone.RUNNING
    AccountUiState.Checking -> StatusTone.STARTING
    AccountUiState.SignedOut -> StatusTone.STOPPED
    is AccountUiState.NeedsReauth -> StatusTone.WARNING
    is AccountUiState.Error -> StatusTone.ERROR
}
