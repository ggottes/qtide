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
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.qtide.app.AppContainer
import com.qtide.app.R
import com.qtide.app.data.OnboardingStep
import com.qtide.app.service.ServerState
import com.qtide.app.ui.components.EmphasizedCard
import com.qtide.app.ui.components.EmphasizedTone
import com.qtide.app.ui.components.QtideDivider
import com.qtide.app.ui.components.SymbolIcon

private const val DASH = "\u2014"

/**
 * Final step: five flat summary rows (Apps/Services can be tapped to jump back), the one
 * emphasized server status card and a short setup note. The footer holds the primary action;
 * on PortBusy/Error/timeout it switches to "Finish anyway" + "Try again".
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
    val signedInValue = serviceNames(summary.signedIn).ifEmpty { DASH }
    val pendingValue = serviceNames(summary.pendingSignIn).ifEmpty { DASH }
    val permissionsValue = when {
        summary.notificationsGranted && summary.batteryExempt ->
            stringResource(R.string.onboarding_permissions_granted)
        !summary.notificationsGranted && !summary.batteryExempt ->
            stringResource(R.string.onboarding_permissions_missing)
        else -> stringResource(R.string.onboarding_finish_permissions_partial)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        SummaryFlatRow(
            iconRes = R.drawable.ic_symbol_apps,
            label = stringResource(R.string.onboarding_finish_targets),
            value = targetsValue,
            onClick = { onEditStep(OnboardingStep.TARGETS) },
        )
        QtideDivider()
        SummaryFlatRow(
            iconRes = R.drawable.ic_symbol_graphic_eq,
            label = stringResource(R.string.onboarding_finish_services),
            value = servicesValue,
            onClick = { onEditStep(OnboardingStep.SERVICES) },
        )
        QtideDivider()
        SummaryFlatRow(
            iconRes = R.drawable.ic_symbol_verified,
            label = stringResource(R.string.onboarding_finish_signed_in),
            value = signedInValue,
        )
        QtideDivider()
        SummaryFlatRow(
            iconRes = R.drawable.ic_symbol_radio_button_unchecked,
            label = stringResource(R.string.onboarding_finish_pending),
            value = pendingValue,
        )
        QtideDivider()
        SummaryFlatRow(
            iconRes = R.drawable.ic_symbol_shield,
            label = stringResource(R.string.onboarding_finish_permissions),
            value = permissionsValue,
        )
        Spacer(Modifier.height(18.dp))
        FinishServerCard(ui)
        Spacer(Modifier.height(12.dp))
        OnboardingNote(
            text = stringResource(R.string.onboarding_finish_setup_note),
            modifier = Modifier.padding(top = 2.dp, bottom = 4.dp),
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
            .padding(horizontal = 4.dp, vertical = 8.dp),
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
                size = 18.dp,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FinishServerCard(ui: OnboardingUi) {
    val finish = ui.finish
    val server = ui.serverState
    val running = finish is OnboardingFinish.Done || server is ServerState.Running
    val waiting = !running &&
        (finish is OnboardingFinish.Waiting || (finish is OnboardingFinish.Idle && server is ServerState.Starting))
    val context = LocalContext.current
    val settings = remember { AppContainer.from(context).settings }
    val port = (server as? ServerState.Running)?.port ?: settings.port

    val tone = when {
        waiting -> EmphasizedTone.HERO
        running -> EmphasizedTone.SUCCESS
        finish is OnboardingFinish.PortBusy || finish is OnboardingFinish.Error || finish is OnboardingFinish.Timeout -> EmphasizedTone.ERROR
        else -> EmphasizedTone.HERO
    }

    EmphasizedCard(tone = tone) {
        val detail: String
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
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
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
                title = stringResource(R.string.onboarding_finish_server_idle)
                detail = stringResource(R.string.onboarding_finish_server_idle_desc)
                iconRes = R.drawable.ic_symbol_play_arrow
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SymbolIcon(iconRes = iconRes, contentDescription = null, size = 26.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalContentColor.current.copy(alpha = 0.85f),
                )
            }
        }
    }
}
