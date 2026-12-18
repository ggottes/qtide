package com.qtide.app.ui.onboarding

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.qtide.app.R
import com.qtide.app.data.OnboardingStep
import com.qtide.app.data.SettingsStore
import com.qtide.app.service.ServerState
import com.qtide.app.ui.components.EmphasizedCard
import com.qtide.app.ui.components.EmphasizedTone
import com.qtide.app.ui.components.SymbolIcon

/**
 * Final step: flat summary rows (Apps/Services can be tapped to jump back), the one emphasized
 * server status card and a short setup note. The footer holds the primary action; on
 * PortBusy/Error/timeout it switches to "Finish anyway" + "Try again".
 */
@Composable
fun FinishStep(
    ui: OnboardingUi,
    onEditStep: (OnboardingStep) -> Unit,
    modifier: Modifier = Modifier,
) {
    val summary = ui.plan.summary
    val scheme = MaterialTheme.colorScheme
    val none = stringResource(R.string.onboarding_finish_none)

    val targetsValue = summary.targets.joinToString(", ") { it.label }.ifEmpty { none }
    val servicesValue = summary.services
        .map { shortServiceName(it) }
        .joinToString(", ")
        .ifEmpty { none }
    val grantedPermissions = buildList {
        if (summary.notificationsGranted) add(stringResource(R.string.onboarding_permission_notifications_short))
        if (summary.batteryExempt) add(stringResource(R.string.onboarding_permission_battery_short))
    }
    val permissionsValue = grantedPermissions.joinToString(", ")
        .ifEmpty { stringResource(R.string.onboarding_permissions_missing) }

    Column(modifier = modifier.fillMaxWidth()) {
        SummaryFlatRow(
            iconRes = R.drawable.ic_symbol_apps,
            label = stringResource(R.string.onboarding_finish_targets),
            value = targetsValue,
            onClick = { onEditStep(OnboardingStep.TARGETS) },
        )
        HorizontalDivider()
        SummaryFlatRow(
            iconRes = R.drawable.ic_symbol_graphic_eq,
            label = stringResource(R.string.onboarding_finish_services),
            value = servicesValue,
            onClick = { onEditStep(OnboardingStep.SERVICES) },
        )
        if (summary.signedIn.isNotEmpty()) {
            HorizontalDivider()
            SummaryFlatRow(
                iconRes = R.drawable.ic_symbol_verified,
                label = stringResource(R.string.onboarding_finish_signed_in),
                value = serviceNames(summary.signedIn),
            )
        }
        if (summary.pendingSignIn.isNotEmpty()) {
            HorizontalDivider()
            SummaryFlatRow(
                iconRes = R.drawable.ic_symbol_radio_button_unchecked,
                label = stringResource(R.string.onboarding_finish_pending),
                value = serviceNames(summary.pendingSignIn),
            )
        }
        if (summary.skipped.isNotEmpty()) {
            HorizontalDivider()
            SummaryFlatRow(
                iconRes = R.drawable.ic_symbol_close,
                label = stringResource(R.string.onboarding_finish_skipped),
                value = serviceNames(summary.skipped),
            )
        }
        HorizontalDivider()
        SummaryFlatRow(
            iconRes = R.drawable.ic_symbol_shield,
            label = stringResource(R.string.onboarding_finish_permissions),
            value = permissionsValue,
        )
        Spacer(Modifier.height(20.dp))
        FinishServerCard(ui)
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.onboarding_finish_setup_note),
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SummaryFlatRow(
    @DrawableRes iconRes: Int,
    label: String,
    value: String,
    onClick: (() -> Unit)? = null,
) {
    val clickModifier = if (onClick != null) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .then(clickModifier)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SymbolIcon(
            iconRes = iconRes,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(0.42f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.58f),
        )
        if (onClick != null) {
            SymbolIcon(
                iconRes = R.drawable.ic_symbol_chevron_right,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                size = 20.dp,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FinishServerCard(ui: OnboardingUi) {
    val finish = ui.finish
    val server = ui.serverState
    val waiting = finish is OnboardingFinish.Waiting || (finish is OnboardingFinish.Idle && server is ServerState.Starting)
    val running = finish is OnboardingFinish.Done || (finish is OnboardingFinish.Idle && server is ServerState.Running)
    val port = (server as? ServerState.Running)?.port ?: SettingsStore.DEFAULT_PORT

    val tone = when {
        waiting -> EmphasizedTone.HERO
        running -> EmphasizedTone.SUCCESS
        finish is OnboardingFinish.PortBusy || finish is OnboardingFinish.Error || finish is OnboardingFinish.Timeout -> EmphasizedTone.ERROR
        else -> EmphasizedTone.HERO
    }

    EmphasizedCard(tone = tone) {
        val detail: String?
        val title: String
        val iconRes: Int
        when {
            waiting -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularWavyProgressIndicator(modifier = Modifier.size(24.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.onboarding_finish_waiting),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(R.string.onboarding_finish_waiting_detail, port),
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalContentColor.current.copy(alpha = 0.85f),
                        )
                    }
                }
                return@EmphasizedCard
            }
            running -> {
                title = stringResource(R.string.onboarding_finish_server_running)
                detail = stringResource(R.string.onboarding_finish_server_address, port)
                iconRes = R.drawable.ic_symbol_check_circle
            }
            finish is OnboardingFinish.PortBusy -> {
                title = stringResource(R.string.onboarding_finish_server_error)
                detail = stringResource(R.string.onboarding_finish_port_busy, finish.port)
                iconRes = R.drawable.ic_symbol_error
            }
            finish is OnboardingFinish.Error -> {
                title = stringResource(R.string.onboarding_finish_server_error)
                detail = stringResource(R.string.onboarding_finish_error, finish.message)
                iconRes = R.drawable.ic_symbol_error
            }
            finish is OnboardingFinish.Timeout -> {
                title = stringResource(R.string.onboarding_finish_server_error)
                detail = stringResource(R.string.onboarding_finish_timeout)
                iconRes = R.drawable.ic_symbol_error
            }
            else -> {
                title = stringResource(R.string.onboarding_finish_server_idle, port)
                detail = stringResource(R.string.onboarding_finish_server_idle_desc)
                iconRes = R.drawable.ic_symbol_play_arrow
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SymbolIcon(iconRes = iconRes, contentDescription = null)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                )
                if (detail != null) {
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalContentColor.current.copy(alpha = 0.85f),
                    )
                }
            }
        }
    }
}
