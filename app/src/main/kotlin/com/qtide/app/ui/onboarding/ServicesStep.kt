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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.qtide.app.R
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.BrandTile
import com.qtide.app.ui.components.QualityTags
import com.qtide.app.ui.components.qualityTags
import com.qtide.core.model.Service

/** Short brand name ("Deezer", "Qobuz", "Tidal", "Apple Music") shared by the onboarding steps. */
@Composable
internal fun shortServiceName(service: Service): String = stringResource(
    when (service) {
        Service.DEEZER -> R.string.service_short_deezer
        Service.QOBUZ -> R.string.service_short_qobuz
        Service.TIDAL -> R.string.service_short_tidal
        Service.APPLE -> R.string.service_short_apple
        Service.AMAZON -> R.string.service_short_amazon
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
 * already connected accounts are listed as a single supporting note below the list.
 */
@Composable
fun ServicesStep(
    ui: OnboardingUi,
    onToggle: (Service, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        OnboardingTitle(stringResource(R.string.onboarding_services_title))
        OnboardingBody(stringResource(R.string.onboarding_services_body))
        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Service.entries.forEach { service ->
                ServiceSelectRow(
                    service = service,
                    checked = service in ui.plan.wantedServices,
                    onCheckedChange = { onToggle(service, it) },
                )
            }
        }
        val connectedServices = Service.entries.filter { it in ui.plan.signedIn }
        if (connectedServices.isNotEmpty()) {
            OnboardingNote(
                text = stringResource(
                    R.string.onboarding_services_already_connected,
                    serviceNames(connectedServices),
                ),
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun ServiceSelectRow(
    service: Service,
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
            .clip(RoundedCornerShape(20.dp))
            .background(container)
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = onCheckedChange,
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BrandTile(glyph = BrandGlyph.of(service), size = 44.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = shortServiceName(service),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = content,
            )
            val description = stringResource(serviceDescription(service))
            if (qualityTags(description).isNotEmpty()) {
                QualityTags(
                    summary = description,
                    color = support,
                    style = MaterialTheme.typography.bodySmall,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start),
                )
            } else {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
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
    Service.APPLE -> R.string.onboarding_service_apple_desc
    Service.AMAZON -> R.string.onboarding_service_amazon_desc
}
