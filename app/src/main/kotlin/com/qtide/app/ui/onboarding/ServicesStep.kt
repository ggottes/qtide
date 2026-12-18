package com.qtide.app.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.qtide.app.R
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.BrandTile
import com.qtide.app.ui.components.StatusPill
import com.qtide.core.model.Service

/** Short brand name ("Deezer", "Qobuz", "Tidal") shared by the onboarding steps. */
@Composable
internal fun shortServiceName(service: Service): String = stringResource(
    when (service) {
        Service.DEEZER -> R.string.service_short_deezer
        Service.QOBUZ -> R.string.service_short_qobuz
        Service.TIDAL -> R.string.service_short_tidal
    },
)

/** Step 2: pick one or more services; already connected accounts are preselected and marked. */
@Composable
fun ServicesStep(
    ui: OnboardingUi,
    onToggle: (Service, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.onboarding_services_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = stringResource(R.string.onboarding_services_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                Service.entries.forEachIndexed { index, service ->
                    val connected = service in ui.plan.signedIn
                    val checked = service in ui.plan.wantedServices
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = checked,
                                role = Role.Checkbox,
                                onValueChange = { onToggle(service, it) },
                            )
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BrandTile(glyph = BrandGlyph.of(service), size = 44.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = shortServiceName(service),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                if (connected) {
                                    StatusPill(
                                        text = stringResource(R.string.onboarding_services_connected),
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        dotColor = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                            }
                            Text(
                                text = stringResource(serviceDescription(service)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Checkbox(checked = checked, onCheckedChange = null)
                    }
                    if (index < Service.entries.lastIndex) HorizontalDivider()
                }
            }
        }
    }
}

private fun serviceDescription(service: Service): Int = when (service) {
    Service.DEEZER -> R.string.onboarding_service_deezer_desc
    Service.QOBUZ -> R.string.onboarding_service_qobuz_desc
    Service.TIDAL -> R.string.onboarding_service_tidal_desc
}
