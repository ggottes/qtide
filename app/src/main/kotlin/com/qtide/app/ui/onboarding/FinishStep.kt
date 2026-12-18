package com.qtide.app.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qtide.app.R

/** Step 5: summary of choices and the outcome of the final server start. */
@Composable
fun FinishStep(
    ui: OnboardingUi,
    modifier: Modifier = Modifier,
) {
    val summary = ui.plan.summary
    val none = stringResource(R.string.onboarding_finish_none)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.onboarding_finish_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                SummaryRow(
                    label = stringResource(R.string.onboarding_finish_targets),
                    value = summary.targets.joinToString(", ") { it.label }.ifEmpty { none },
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                SummaryRow(
                    label = stringResource(R.string.onboarding_finish_services),
                    value = summary.services
                        .map { shortServiceName(it) }
                        .joinToString(", ")
                        .ifEmpty { none },
                )
                if (summary.signedIn.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    SummaryRow(
                        label = stringResource(R.string.onboarding_finish_signed_in),
                        value = summary.signedIn.map { shortServiceName(it) }.joinToString(", "),
                    )
                }
                if (summary.pendingSignIn.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    SummaryRow(
                        label = stringResource(R.string.onboarding_finish_pending),
                        value = summary.pendingSignIn.map { shortServiceName(it) }.joinToString(", "),
                    )
                }
                if (summary.skipped.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    SummaryRow(
                        label = stringResource(R.string.onboarding_finish_skipped),
                        value = summary.skipped.map { shortServiceName(it) }.joinToString(", "),
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                SummaryRow(
                    label = stringResource(R.string.onboarding_finish_notifications),
                    value = stringResource(
                        if (summary.notificationsGranted) R.string.onboarding_permissions_granted
                        else R.string.onboarding_permissions_missing,
                    ),
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                SummaryRow(
                    label = stringResource(R.string.onboarding_finish_battery),
                    value = stringResource(
                        if (summary.batteryExempt) R.string.onboarding_permissions_granted
                        else R.string.onboarding_permissions_missing,
                    ),
                )
            }
        }

        when (val f = ui.finish) {
            is OnboardingFinish.PortBusy -> FinishProblem(
                text = stringResource(R.string.onboarding_finish_port_busy, f.port),
            )
            is OnboardingFinish.Error -> FinishProblem(
                text = stringResource(R.string.onboarding_finish_error, f.message),
            )
            OnboardingFinish.Timeout -> FinishProblem(
                text = stringResource(R.string.onboarding_finish_timeout),
            )
            else -> Unit
        }

        Text(
            text = stringResource(R.string.onboarding_finish_setup_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun FinishProblem(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}
