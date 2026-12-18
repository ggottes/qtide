package com.qtide.app.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.qtide.app.R
import com.qtide.app.data.TargetApp
import com.qtide.app.ui.components.StaggeredAppear
import com.qtide.app.ui.components.TargetSelectRow
import com.qtide.app.ui.components.TextActionButton

/**
 * Step 3: pick the target apps (Mochy, BitChord, LastWave). Installed apps are pre-selected by the
 * ViewModel; the list re-scans every time the screen resumes so an app installed in the
 * meantime shows up without restarting Qtide. Selected rows take the tonal highlight; there
 * is no card container.
 */
@Composable
fun TargetsStep(
    ui: OnboardingUi,
    onRescan: () -> Unit,
    onTargetsChange: (Set<TargetApp>) -> Unit,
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

    Column(modifier = modifier.fillMaxWidth()) {
        OnboardingTitle(stringResource(R.string.onboarding_targets_title))
        OnboardingBody(stringResource(R.string.onboarding_targets_body))
        if (installedTargets.isNotEmpty()) {
            OnboardingSectionLabel(stringResource(R.string.onboarding_targets_installed))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                installedTargets.forEachIndexed { index, target ->
                    key(target) {
                        StaggeredAppear(index = index) {
                            TargetSelectRow(
                                target = target,
                                installed = ui.installed[target],
                                checked = target in selected,
                                onCheckedChange = { toggle(target, it) },
                                highlightSelected = true,
                                showSupporting = false,
                            )
                        }
                    }
                }
            }
        }
        if (missingTargets.isNotEmpty()) {
            OnboardingSectionLabel(
                text = stringResource(R.string.onboarding_targets_missing),
                muted = true,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                missingTargets.forEachIndexed { index, target ->
                    key(target) {
                        StaggeredAppear(index = installedTargets.size + index) {
                            TargetSelectRow(
                                target = target,
                                installed = null,
                                checked = target in selected,
                                onCheckedChange = { toggle(target, it) },
                                highlightSelected = true,
                                showSupporting = false,
                            )
                        }
                    }
                }
            }
        }
        TextActionButton(
            text = stringResource(R.string.onboarding_targets_rescan),
            onClick = onRescan,
            iconRes = R.drawable.ic_symbol_refresh,
            modifier = Modifier.padding(top = 8.dp),
        )
        OnboardingNote(
            text = stringResource(R.string.onboarding_targets_later_note),
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}
