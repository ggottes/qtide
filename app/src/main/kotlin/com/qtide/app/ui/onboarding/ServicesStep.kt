package com.qtide.app.ui.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.qtide.app.R
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.BrandTile
import com.qtide.app.ui.components.SymbolIcon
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

/** "Deezer, Tidal": localized brand names joined in list order. */
@Composable
internal fun serviceNames(services: List<Service>): String {
    val names = ArrayList<String>(services.size)
    for (service in services) names.add(shortServiceName(service))
    return names.joinToString(", ")
}

/**
 * Step 4: pick one or more services. Selected rows take the tonal highlight (no card);
 * already connected accounts are listed as a supporting line below the list.
 */
@Composable
fun ServicesStep(
    ui: OnboardingUi,
    onToggle: (Service, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.onboarding_services_title),
            style = MaterialTheme.typography.titleLarge,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.onboarding_services_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        Column(modifier = Modifier.fillMaxWidth()) {
            Service.entries.forEachIndexed { index, service ->
                val connected = service in ui.plan.signedIn
                val checked = service in ui.plan.wantedServices
                ServiceSelectRow(
                    service = service,
                    connected = connected,
                    checked = checked,
                    onCheckedChange = { onToggle(service, it) },
                )
                if (index < Service.entries.lastIndex) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        }
        val connectedServices = Service.entries.filter { it in ui.plan.signedIn }
        if (connectedServices.isNotEmpty()) {
            val names = serviceNames(connectedServices)
            Row(
                modifier = Modifier.padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SymbolIcon(
                    iconRes = R.drawable.ic_symbol_check_circle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    size = 20.dp,
                )
                Text(
                    text = stringResource(R.string.onboarding_services_already_connected, names),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ServiceSelectRow(
    service: Service,
    connected: Boolean,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(
        targetValue = if (checked) scheme.primaryContainer else Color.Transparent,
        animationSpec = tween(220),
        label = "serviceRowContainer",
    )
    val content by animateColorAsState(
        targetValue = if (checked) scheme.onPrimaryContainer else scheme.onSurface,
        animationSpec = tween(220),
        label = "serviceRowContent",
    )
    val support by animateColorAsState(
        targetValue = if (checked) scheme.onPrimaryContainer.copy(alpha = 0.8f) else scheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "serviceRowSupport",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clip(MaterialTheme.shapes.large)
            .background(container)
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = onCheckedChange,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BrandTile(glyph = BrandGlyph.of(service), size = 44.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = shortServiceName(service),
                style = MaterialTheme.typography.titleMedium,
                color = content,
            )
            Text(
                text = stringResource(serviceDescription(service)),
                style = MaterialTheme.typography.bodySmall,
                color = support,
            )
            if (connected) {
                Text(
                    text = stringResource(R.string.onboarding_services_connected),
                    style = MaterialTheme.typography.labelMedium,
                    color = support,
                )
            }
        }
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            colors = if (checked) {
                CheckboxDefaults.colors(
                    checkedColor = scheme.onPrimaryContainer,
                    checkmarkColor = scheme.primaryContainer,
                )
            } else {
                CheckboxDefaults.colors()
            },
        )
    }
}

private fun serviceDescription(service: Service): Int = when (service) {
    Service.DEEZER -> R.string.onboarding_service_deezer_desc
    Service.QOBUZ -> R.string.onboarding_service_qobuz_desc
    Service.TIDAL -> R.string.onboarding_service_tidal_desc
}
