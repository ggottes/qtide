package com.qtide.app.ui.onboarding

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.qtide.app.R
import com.qtide.app.ui.components.ButtonVariant
import com.qtide.app.ui.components.PillButton
import com.qtide.app.ui.components.QtideDivider
import com.qtide.app.ui.components.StatusPill
import com.qtide.app.ui.components.StatusTone
import com.qtide.app.ui.components.SymbolIcon
import com.qtide.app.ui.components.TextActionButton
import com.qtide.app.util.OemBattery

/**
 * Step 6 (5 without sign-in): notification + battery-optimization permissions as flat rows
 * with live status pills. Both are optional; the list refreshes whenever the screen resumes
 * (back from system settings) or "Refresh status" is tapped. No card container.
 */
@Composable
fun PermissionsStep(
    ui: OnboardingUi,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { onRefresh() }

    LifecycleResumeEffect(Unit) {
        onRefresh()
        onPauseOrDispose { }
    }

    val granted = ui.plan.notificationsGranted
    val exempt = ui.plan.batteryExempt

    Column(modifier = modifier.fillMaxWidth()) {
        OnboardingTitle(stringResource(R.string.onboarding_permissions_title))
        PermissionItem(
            iconRes = R.drawable.ic_symbol_notifications,
            title = stringResource(R.string.onboarding_notifications_perm),
            description = stringResource(R.string.onboarding_notifications_desc),
            pillText = stringResource(
                if (granted) R.string.onboarding_permissions_granted
                else R.string.onboarding_permissions_missing,
            ),
            pillTone = if (granted) StatusTone.RUNNING else StatusTone.WARNING,
            action = if (granted) {
                null
            } else {
                {
                    PillButton(
                        text = stringResource(R.string.onboarding_notifications_button),
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                                    )
                                }
                            }
                        },
                        variant = ButtonVariant.TONAL,
                    )
                }
            },
            modifier = Modifier.padding(top = 16.dp),
        )
        QtideDivider(modifier = Modifier.padding(vertical = 16.dp))
        PermissionItem(
            iconRes = R.drawable.ic_symbol_battery_charging_full,
            title = stringResource(R.string.onboarding_battery_perm),
            description = stringResource(R.string.onboarding_battery_desc),
            pillText = stringResource(
                if (exempt) R.string.onboarding_permissions_battery_exempt
                else R.string.onboarding_permissions_battery_optimized,
            ),
            pillTone = if (exempt) StatusTone.RUNNING else StatusTone.WARNING,
            action = if (exempt) {
                null
            } else {
                {
                    PillButton(
                        text = stringResource(R.string.onboarding_battery_button),
                        onClick = {
                            if (!OemBattery.startSafely(context, OemBattery.requestIgnoreBatteryOptimizations(context))) {
                                OemBattery.startSafely(context, OemBattery.batteryOptimizationSettings())
                            }
                        },
                        variant = ButtonVariant.OUTLINE,
                    )
                }
            },
        )
        QtideDivider(modifier = Modifier.padding(top = 16.dp))
        TextActionButton(
            text = stringResource(R.string.onboarding_permissions_refresh),
            onClick = onRefresh,
            iconRes = R.drawable.ic_symbol_refresh,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun PermissionItem(
    @DrawableRes iconRes: Int,
    title: String,
    description: String,
    pillText: String,
    pillTone: StatusTone,
    action: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SymbolIcon(
                iconRes = iconRes,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.weight(1f),
            )
            StatusPill(
                text = pillText,
                tone = pillTone,
                small = true,
            )
        }
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 36.dp, end = 4.dp),
        )
        if (action != null) {
            Column(modifier = Modifier.padding(start = 36.dp)) {
                action()
            }
        }
    }
}
