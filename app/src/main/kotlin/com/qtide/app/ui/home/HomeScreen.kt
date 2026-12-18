package com.qtide.app.ui.home

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.R
import com.qtide.app.data.TargetApp
import com.qtide.app.data.TargetApps
import com.qtide.app.service.ServerController
import com.qtide.app.service.ServerState
import com.qtide.app.ui.AccountUiState
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.SectionHeader
import com.qtide.app.ui.components.ServiceRow
import com.qtide.app.ui.components.StatusPill
import com.qtide.app.ui.components.TargetPickerSheet
import com.qtide.app.ui.navigation.QtideBottomBar
import com.qtide.app.ui.navigation.RootTab
import com.qtide.core.model.Service

/**
 * The "Ana Sayfa" root tab: exactly three sections — server hero card, three compact
 * service rows and the connections shortcut/setup card. No links, diagnostics or account
 * removal here; those live in Connections / service detail.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    onOpenService: (Service) -> Unit,
    onSignIn: (Service) -> Unit,
    onOpenDiagnostics: () -> Unit,
    onSelectTab: (RootTab) -> Unit,
    viewModel: HomeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()
    val topBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topBarState)
    var pickerOpen by remember { mutableStateOf(false) }
    var scanTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) { viewModel.refresh() }

    if (pickerOpen) {
        val installed = remember(scanTick) { TargetApps.scan(context.packageManager) }
        TargetPickerSheet(
            installed = installed,
            initialSelected = state.selectedTargets,
            onRescan = { scanTick += 1 },
            onDismiss = { pickerOpen = false },
            onSave = { selected ->
                viewModel.setTargets(selected)
                pickerOpen = false
            },
        )
    }

    QtideScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ExpressiveTopBar(
                title = stringResource(R.string.app_name),
                scrollBehavior = scrollBehavior,
            )
        },
        bottomBar = { QtideBottomBar(RootTab.HOME, onSelectTab) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ServerHeroCard(
                state = state.server,
                notificationsAllowed = state.notificationsAllowed,
                onOpenDiagnostics = onOpenDiagnostics,
                onOpenSettings = { onSelectTab(RootTab.SETTINGS) },
            )

            SectionHeader(
                title = stringResource(R.string.home_services_section),
                modifier = Modifier.padding(top = 4.dp),
            )
            Card(modifier = Modifier.fillMaxWidth()) {
                Column {
                    val services = Service.entries
                    services.forEachIndexed { index, service ->
                        ServiceRow(
                            service = service,
                            account = state.accounts[service] ?: AccountUiState.SignedOut,
                            onClick = { onOpenService(service) },
                            onSignIn = { onSignIn(service) },
                        )
                        if (index < services.lastIndex) {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }
                }
            }

            ConnectionsShortcutCard(
                targets = state.selectedTargets,
                serverRunning = state.server is ServerState.Running,
                onPickTargets = { pickerOpen = true },
                onOpenConnections = { onSelectTab(RootTab.CONNECTIONS) },
            )

            AnimatedVisibility(visible = !state.connectionsOnboarded) {
                SetupCard(
                    onOpenConnections = { onSelectTab(RootTab.CONNECTIONS) },
                    onHide = { viewModel.hideSetupCard() },
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ServerHeroCard(
    state: ServerState,
    notificationsAllowed: Boolean,
    onOpenDiagnostics: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    var menuOpen by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AnimatedContent(targetState = state, label = "serverState") { current ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        text = serverPillText(current),
                        containerColor = serverPillContainer(current),
                        contentColor = serverPillContent(current),
                        dotColor = serverDotColor(current),
                    )
                    Text(
                        text = serverDetail(current),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            when (state) {
                ServerState.Stopped -> Button(
                    onClick = { ServerController.start(context) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.home_server_start)) }

                ServerState.Starting -> Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    LoadingIndicator(modifier = Modifier.size(36.dp))
                }

                is ServerState.PortBusy, is ServerState.Error -> Button(
                    onClick = { ServerController.start(context) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.home_retry)) }

                is ServerState.Running -> {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        SplitButtonLayout(
                            modifier = Modifier.fillMaxWidth(),
                            leadingButton = {
                                SplitButtonDefaults.LeadingButton(
                                    onClick = { ServerController.stop(context) },
                                ) {
                                    Icon(Icons.Default.Stop, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.stop))
                                }
                            },
                            trailingButton = {
                                SplitButtonDefaults.TrailingButton(
                                    checked = menuOpen,
                                    onCheckedChange = { menuOpen = it },
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = stringResource(R.string.home_server_menu_more),
                                    )
                                }
                            },
                        )
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                            modifier = Modifier.align(Alignment.TopEnd),
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.home_server_restart)) },
                                onClick = {
                                    menuOpen = false
                                    ServerController.restart(context)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.home_diagnostics_button)) },
                                onClick = {
                                    menuOpen = false
                                    onOpenDiagnostics()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.home_server_settings)) },
                                onClick = {
                                    menuOpen = false
                                    onOpenSettings()
                                },
                            )
                        }
                    }
                    if (!notificationsAllowed) {
                        NotificationHint(
                            onClick = {
                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                runCatching { context.startActivity(intent) }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationHint(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.home_notifications_hint),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.home_notifications_open),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun ConnectionsShortcutCard(
    targets: Set<TargetApp>,
    serverRunning: Boolean,
    onPickTargets: () -> Unit,
    onOpenConnections: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                val title = when {
                    targets.isEmpty() -> stringResource(R.string.home_target_pick_title)
                    targets.size > 1 -> stringResource(R.string.home_connections_ready_both)
                    targets.contains(TargetApp.MOCHY) -> stringResource(R.string.home_connections_ready_mochy)
                    else -> stringResource(R.string.home_connections_ready_bitchord)
                }
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (targets.isEmpty()) {
                        stringResource(R.string.home_target_pick_support)
                    } else if (!serverRunning) {
                        stringResource(R.string.connections_server_stopped)
                    } else {
                        stringResource(R.string.home_connections_ready_support)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (targets.isNotEmpty() && !serverRunning) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            if (targets.isEmpty()) {
                FilledTonalButton(onClick = onPickTargets) {
                    Text(stringResource(R.string.home_target_pick_action))
                }
            } else {
                FilledTonalButton(onClick = onOpenConnections) {
                    Text(stringResource(R.string.home_connections_show))
                }
            }
        }
    }
}

@Composable
private fun SetupCard(
    onOpenConnections: () -> Unit,
    onHide: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.home_setup_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onHide) { Text(stringResource(R.string.home_setup_hide)) }
            }
            val steps = listOf(
                R.string.home_setup_step_1,
                R.string.home_setup_step_2,
                R.string.home_setup_step_3,
            )
            steps.forEachIndexed { index, res ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${index + 1}.",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(res),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            FilledTonalButton(onClick = onOpenConnections) {
                Text(stringResource(R.string.home_setup_open))
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun serverPillText(state: ServerState): String = when (state) {
    is ServerState.Running -> stringResource(R.string.home_server_running)
    ServerState.Stopped -> stringResource(R.string.server_state_stopped)
    ServerState.Starting -> stringResource(R.string.server_state_starting)
    is ServerState.PortBusy -> stringResource(R.string.notification_text_port_busy, state.port)
    is ServerState.Error -> stringResource(R.string.home_server_error_pill)
}

@Composable
private fun serverDetail(state: ServerState): String = when (state) {
    is ServerState.Running -> stringResource(R.string.home_server_running_detail, state.port)
    ServerState.Stopped -> stringResource(R.string.home_server_stopped_detail)
    ServerState.Starting -> stringResource(R.string.home_server_starting_detail)
    is ServerState.PortBusy -> stringResource(R.string.server_state_port_busy, state.port)
    is ServerState.Error -> stringResource(R.string.server_state_error, state.message)
}

@Composable
private fun serverPillContainer(state: ServerState): Color = when (state) {
    is ServerState.Running -> MaterialTheme.colorScheme.secondaryContainer
    ServerState.Starting -> MaterialTheme.colorScheme.tertiaryContainer
    is ServerState.PortBusy, is ServerState.Error -> MaterialTheme.colorScheme.errorContainer
    ServerState.Stopped -> MaterialTheme.colorScheme.surfaceContainerHighest
}

@Composable
private fun serverPillContent(state: ServerState): Color = when (state) {
    is ServerState.Running -> MaterialTheme.colorScheme.onSecondaryContainer
    ServerState.Starting -> MaterialTheme.colorScheme.onTertiaryContainer
    is ServerState.PortBusy, is ServerState.Error -> MaterialTheme.colorScheme.onErrorContainer
    ServerState.Stopped -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
private fun serverDotColor(state: ServerState): Color = when (state) {
    is ServerState.Running -> Color(0xFF4CAF50)
    ServerState.Starting -> MaterialTheme.colorScheme.tertiary
    is ServerState.PortBusy -> Color(0xFFFF9800)
    is ServerState.Error -> MaterialTheme.colorScheme.error
    ServerState.Stopped -> MaterialTheme.colorScheme.onSurfaceVariant
}
