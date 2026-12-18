package com.qtide.app.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.qtide.app.R
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.BrandTile
import com.qtide.app.ui.components.StatusPill
import com.qtide.core.model.Service

/** Step 3: overview of the sign-in queue; the footer starts or skips the next service. */
@Composable
fun SignInQueueStep(
    ui: OnboardingUi,
    modifier: Modifier = Modifier,
) {
    val summary = ui.plan.summary
    val pending = summary.pendingSignIn
    val current = pending.firstOrNull()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.onboarding_signin_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = stringResource(R.string.onboarding_signin_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                summary.services.forEachIndexed { index, service ->
                    val signedIn = service in summary.signedIn
                    val skipped = service in summary.skipped
                    val isCurrent = service == current
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BrandTile(glyph = BrandGlyph.of(service), size = 40.dp)
                        Text(
                            text = shortServiceName(service),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        val (label, container, content, dot) = when {
                            signedIn -> ServiceQueueColors(
                                label = stringResource(R.string.onboarding_signin_status_signed_in),
                                container = MaterialTheme.colorScheme.secondaryContainer,
                                content = MaterialTheme.colorScheme.onSecondaryContainer,
                                dot = MaterialTheme.colorScheme.secondary,
                            )
                            skipped -> ServiceQueueColors(
                                label = stringResource(R.string.onboarding_signin_status_skipped),
                                container = MaterialTheme.colorScheme.surfaceContainerHighest,
                                content = MaterialTheme.colorScheme.onSurfaceVariant,
                                dot = MaterialTheme.colorScheme.outline,
                            )
                            isCurrent -> ServiceQueueColors(
                                label = stringResource(R.string.onboarding_signin_status_pending),
                                container = MaterialTheme.colorScheme.primaryContainer,
                                content = MaterialTheme.colorScheme.onPrimaryContainer,
                                dot = MaterialTheme.colorScheme.primary,
                            )
                            else -> ServiceQueueColors(
                                label = stringResource(R.string.onboarding_signin_status_pending),
                                container = MaterialTheme.colorScheme.surfaceContainerHigh,
                                content = MaterialTheme.colorScheme.onSurfaceVariant,
                                dot = MaterialTheme.colorScheme.outline,
                            )
                        }
                        StatusPill(
                            text = label,
                            containerColor = container,
                            contentColor = content,
                            dotColor = dot,
                        )
                    }
                    if (index < summary.services.lastIndex) HorizontalDivider()
                }
            }
        }
    }
}

/** "Giriş 1/2 · Deezer" eyebrow shown on the onboarding sign-in screens. */
@Composable
fun signInEyebrow(plan: com.qtide.app.data.OnboardingPlan, service: Service): String {
    val active = Service.entries.filter {
        it in plan.wantedServices && (it in plan.signedIn || it in plan.signInQueue)
    }
    val position = active.indexOf(service).let { if (it >= 0) it + 1 else 1 }
    val total = active.size.coerceAtLeast(position)
    return stringResource(
        R.string.signin_eyebrow,
        position,
        total,
        shortServiceName(service),
    )
}

private data class ServiceQueueColors(
    val label: String,
    val container: androidx.compose.ui.graphics.Color,
    val content: androidx.compose.ui.graphics.Color,
    val dot: androidx.compose.ui.graphics.Color,
)
