package com.qtide.app.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.qtide.app.R
import com.qtide.app.data.TargetApp
import com.qtide.app.ui.components.TargetSelectRow

/**
 * Step 1: pick the installed / not-installed target apps (Mochy, BitChord). Installed apps
 * are pre-selected by the ViewModel; the list re-scans every time the screen resumes so an
 * app installed in the meantime shows up without restarting Qtide.
 */
@Composable
fun TargetsStep(
    ui: OnboardingUi,
    onRescan: () -> Unit,
    onTargetsChange: (Set<TargetApp>) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LifecycleResumeEffect(Unit) {
        onRescan()
        onPauseOrDispose { }
    }

    val installedTargets = TargetApp.entries.filter { ui.installed[it] != null }
    val missingTargets = TargetApp.entries.filter { ui.installed[it] == null }
    val selected = ui.plan.selectedTargets

    fun toggle(target: TargetApp, checked: Boolean) {
        onTargetsChange(if (checked) selected + target else selected - target)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.onboarding_targets_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = stringResource(R.string.onboarding_targets_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (installedTargets.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            ) {
                Text(
                    text = stringResource(R.string.onboarding_targets_none_installed),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }
        if (installedTargets.isNotEmpty()) {
            Text(
                text = stringResource(R.string.onboarding_targets_installed),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                    installedTargets.forEachIndexed { index, target ->
                        TargetSelectRow(
                            target = target,
                            installed = ui.installed[target],
                            checked = target in selected,
                            onCheckedChange = { toggle(target, it) },
                        )
                        if (index < installedTargets.lastIndex) HorizontalDivider()
                    }
                }
            }
        }
        if (missingTargets.isNotEmpty()) {
            Text(
                text = stringResource(R.string.onboarding_targets_missing),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                    missingTargets.forEachIndexed { index, target ->
                        TargetSelectRow(
                            target = target,
                            installed = null,
                            checked = target in selected,
                            onCheckedChange = { toggle(target, it) },
                        )
                        if (index < missingTargets.lastIndex) HorizontalDivider()
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = onRescan) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.onboarding_targets_rescan))
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onSkip) {
                Text(stringResource(R.string.onboarding_targets_skip))
            }
        }
    }
}
