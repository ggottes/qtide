package com.qtide.app.ui.components

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qtide.app.AppContainer
import com.qtide.app.R
import com.qtide.app.util.OemBattery

/**
 * "Pil koruması" guide: the steps an aggressive OEM battery saver (Vivo Funtouch/OriginOS,
 * Xiaomi MIUI/HyperOS, ColorOS, EMUI, One UI...) needs before Qtide's foreground server can
 * survive in the background. Status pills refresh when the screen resumes after visiting a
 * system settings page; the final tick is stored per build fingerprint and reappears after a
 * system update (which resets OEM battery whitelists). The card disappears once everything
 * is confirmed and the system currently reports both exemptions as granted.
 */
@Composable
fun BatterySetupCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val container = remember { AppContainer.from(context) }
    val settings = container.settings
    val revision by settings.revision.collectAsStateWithLifecycle()
    val vendor = remember { OemBattery.vendorOf(Build.MANUFACTURER, Build.BRAND) }
    val fingerprint = remember { OemBattery.fingerprint() }
    var exempt by remember { mutableStateOf(OemBattery.isIgnoringBatteryOptimizations(context)) }
    var notifications by remember { mutableStateOf(OemBattery.areNotificationsEnabled(context)) }

    LifecycleResumeEffect(Unit) {
        exempt = OemBattery.isIgnoringBatteryOptimizations(context)
        notifications = OemBattery.areNotificationsEnabled(context)
        onPauseOrDispose { }
    }

    val confirmed = remember(revision, fingerprint) { settings.batterySetupDone(fingerprint) }
    if (exempt && notifications && confirmed) return

    val statusOk = StatusTone.RUNNING
    val statusAttention = StatusTone.WARNING

    EmphasizedCard(modifier = modifier, tone = EmphasizedTone.PRIMARY) {
        Text(
            text = stringResource(R.string.battery_guide_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = if (vendor != null) {
                stringResource(R.string.battery_guide_subtitle_oem, vendor.label)
            } else {
                stringResource(R.string.battery_guide_subtitle)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
        )

        // Step 1: battery optimisation exemption (Doze / App Standby).
        GuideStep(
            title = stringResource(R.string.battery_guide_step_optimization),
            pillText = stringResource(
                if (exempt) R.string.battery_guide_status_ok else R.string.battery_guide_status_needed,
            ),
            pillTone = if (exempt) statusOk else statusAttention,
            buttonText = if (exempt) null else stringResource(R.string.battery_guide_action_allow),
            onAction = {
                if (!OemBattery.startSafely(context, OemBattery.requestIgnoreBatteryOptimizations(context))) {
                    OemBattery.startSafely(context, OemBattery.batteryOptimizationSettings())
                }
            },
        )

        // Step 2: OEM autostart / background manager (vendor specific, fallback app info).
        if (vendor != null) {
            GuideStep(
                title = stringResource(R.string.battery_guide_step_autostart, vendor.label),
                pillText = if (confirmed) {
                    stringResource(R.string.battery_guide_status_done)
                } else {
                    stringResource(R.string.battery_guide_status_manual)
                },
                pillTone = if (confirmed) statusOk else statusAttention,
                buttonText = stringResource(R.string.battery_guide_action_open),
                onAction = {
                    if (!OemBattery.openAutostart(context, vendor)) {
                        OemBattery.startSafely(context, OemBattery.appDetails(context))
                    }
                },
            )
        }

        // Step 3: notifications (the foreground notification is what keeps the service alive).
        GuideStep(
            title = stringResource(R.string.battery_guide_step_notifications),
            pillText = stringResource(
                if (notifications) R.string.battery_guide_status_ok else R.string.battery_guide_status_needed,
            ),
            pillTone = if (notifications) statusOk else statusAttention,
            buttonText = if (notifications) null else stringResource(R.string.battery_guide_action_open),
            onAction = { OemBattery.startSafely(context, OemBattery.notificationSettings(context)) },
        )

        if (vendor != null && !confirmed) {
            Text(
                text = stringResource(R.string.battery_guide_autostart_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PillButton(
                text = stringResource(R.string.battery_guide_confirm),
                onClick = { settings.batterySetupFingerprint = fingerprint },
                variant = ButtonVariant.FILLED,
            )
            if (!exempt) {
                TextActionButton(
                    text = stringResource(R.string.battery_guide_refresh),
                    onClick = {
                        exempt = OemBattery.isIgnoringBatteryOptimizations(context)
                        notifications = OemBattery.areNotificationsEnabled(context)
                    },
                    iconRes = R.drawable.ic_symbol_refresh,
                )
            }
        }
    }
}

@Composable
private fun GuideStep(
    title: String,
    pillText: String,
    pillTone: StatusTone,
    buttonText: String?,
    onAction: (() -> Unit)?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            )
            StatusPill(text = pillText, tone = pillTone, small = true)
        }
        if (buttonText != null && onAction != null) {
            PillButton(
                text = buttonText,
                onClick = onAction,
                variant = ButtonVariant.OUTLINE,
            )
        }
    }
}
