package com.qtide.app.ui.service

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.R
import com.qtide.app.ui.components.CenteredContent
import com.qtide.app.ui.components.ConfirmDialog
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.FlatRow
import com.qtide.app.ui.components.FullWidthButton
import com.qtide.app.ui.components.QtideDivider
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.SectionHeader
import com.qtide.app.ui.components.StatusPill
import com.qtide.app.ui.components.StatusTone
import com.qtide.app.ui.components.TextActionButton
import com.qtide.core.sources.apple.AppleDeviceSlot

/**
 * Apple Music device slots: lists the devices linked to the signed-in Apple ID and lets the
 * user free one slot when Apple's 10-device limit blocks playback/downloads (3058). The row
 * for this app's own device and cooldown-locked slots have no Remove action, and every
 * unbind asks for confirmation first. No device GUID is shown.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppleDevicesScreen(
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    viewModel: AppleDevicesViewModel = viewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val removing by viewModel.removing.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingSlot by remember { mutableStateOf<AppleDeviceSlot?>(null) }
    val scrollState = rememberScrollState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    LifecycleResumeEffect(Unit) {
        viewModel.onResume()
        onPauseOrDispose { }
    }
    LaunchedEffect(Unit) {
        viewModel.messages.collect { messageRes ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(context.getString(messageRes))
        }
    }

    QtideScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ExpressiveTopBar(
                title = stringResource(R.string.apple_devices_title),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { QtideSnackbarHost(snackbarHostState) },
    ) { padding ->
        CenteredContent(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),
            scrollState = scrollState,
        ) {
            when (val current = state) {
                AppleDevicesState.Loading -> Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    StatusPill(
                        text = stringResource(R.string.apple_devices_loading),
                        tone = StatusTone.INFO,
                        loading = true,
                    )
                }

                is AppleDevicesState.Failed -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 4.dp, top = 16.dp),
                ) {
                    Text(
                        text = stringResource(current.messageRes),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                        ),
                        color = if (current.needsSignIn) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                    )
                    FullWidthButton(
                        text = if (current.needsSignIn) {
                            stringResource(R.string.apple_devices_sign_in_again)
                        } else {
                            stringResource(R.string.home_retry)
                        },
                        onClick = {
                            if (current.needsSignIn) onSignIn() else viewModel.refresh()
                        },
                        modifier = Modifier.padding(top = 14.dp),
                    )
                    if (current.needsSignIn) {
                        TextActionButton(
                            text = stringResource(R.string.home_retry),
                            onClick = { viewModel.refresh() },
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .align(Alignment.CenterHorizontally),
                        )
                    }
                }

                is AppleDevicesState.Loaded -> AppleDevicesContent(
                    state = current,
                    removing = removing,
                    onRefresh = { viewModel.refresh() },
                    onRequestRemove = { pendingSlot = it },
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    pendingSlot?.let { slot ->
        val title = slotTitle(slot, stringResource(R.string.apple_devices_unknown))
        ConfirmDialog(
            title = stringResource(R.string.apple_devices_confirm_title),
            text = stringResource(R.string.apple_devices_confirm_text, title),
            confirmLabel = stringResource(R.string.apple_devices_confirm_action),
            onConfirm = {
                pendingSlot = null
                viewModel.unbind(slot.index)
            },
            onDismiss = { pendingSlot = null },
        )
    }
}

@Composable
private fun AppleDevicesContent(
    state: AppleDevicesState.Loaded,
    removing: Int?,
    onRefresh: () -> Unit,
    onRequestRemove: (AppleDeviceSlot) -> Unit,
) {
    val info = state.info
    val unknown = stringResource(R.string.apple_devices_unknown)

    Text(
        text = stringResource(R.string.apple_devices_usage, info.slots.size, info.limit),
        style = MaterialTheme.typography.titleMedium.copy(
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp),
    )
    Text(
        text = stringResource(R.string.apple_devices_note, info.limit),
        style = MaterialTheme.typography.bodySmall.copy(
            fontSize = 12.sp,
            lineHeight = 18.sp,
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp),
    )
    if (info.atLimit) {
        Text(
            text = stringResource(R.string.apple_devices_limit_reached),
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
            ),
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp),
        )
    }

    SectionHeader(
        title = stringResource(R.string.apple_devices_section),
        action = {
            TextActionButton(
                text = stringResource(R.string.apple_devices_refresh),
                onClick = onRefresh,
                iconRes = R.drawable.ic_symbol_refresh,
                enabled = removing == null,
            )
        },
    )
    if (info.slots.isEmpty()) {
        Text(
            text = stringResource(R.string.apple_devices_empty),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
        )
        return
    }
    for ((position, slot) in info.slots.withIndex()) {
        val title = slotTitle(slot, unknown)
        val supporting = slotSupporting(slot, title)
        when {
            slot.currentDevice -> FlatRow(
                title = title,
                supporting = supporting,
                trailingText = stringResource(R.string.apple_devices_this_device),
            )
            !slot.removable -> FlatRow(
                title = title,
                supporting = supporting,
                trailingText = stringResource(R.string.apple_devices_locked_short),
            )
            else -> FlatRow(
                title = title,
                supporting = supporting,
                trailingContent = {
                    TextActionButton(
                        text = stringResource(R.string.apple_devices_remove),
                        onClick = { onRequestRemove(slot) },
                        danger = true,
                        enabled = removing == null,
                        loading = removing == slot.index,
                    )
                },
            )
        }
        if (position < info.slots.lastIndex) QtideDivider()
    }
}

private fun slotTitle(slot: AppleDeviceSlot, unknown: String): String =
    slot.deviceName.trim().ifEmpty { slot.productName.trim() }.ifEmpty { unknown }

@Composable
private fun slotSupporting(slot: AppleDeviceSlot, title: String): String? {
    val parts = ArrayList<String>()
    val product = slot.productName.trim()
    if (product.isNotEmpty() && product != title) parts += product
    if (slot.registerDate.isNotBlank()) {
        parts += stringResource(R.string.apple_devices_registered, slot.registerDate)
    }
    if (!slot.currentDevice && !slot.removable) {
        val days = slot.daysRemaining?.trim().orEmpty()
        parts += if (days.isNotEmpty()) {
            stringResource(R.string.apple_devices_locked_until, days)
        } else {
            stringResource(R.string.apple_devices_locked)
        }
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" \u00b7 ")
}
