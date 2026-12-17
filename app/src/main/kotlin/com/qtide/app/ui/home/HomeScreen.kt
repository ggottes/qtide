package com.qtide.app.ui.home

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.R
import com.qtide.app.service.ServerController
import com.qtide.app.service.ServerState
import com.qtide.app.ui.AccountUiState
import com.qtide.app.ui.components.ConfirmDialog
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.QtideTopBar
import com.qtide.app.ui.components.SectionCard
import com.qtide.app.ui.components.ServiceCard
import com.qtide.app.ui.components.StatusDot
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.util.LinkFactory
import com.qtide.core.model.Service

@Composable
fun HomeScreen(
    onOpenService: (Service) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    viewModel: HomeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    var removeTarget by remember { mutableStateOf<Service?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val copyAction = rememberCopyAction(snackbarHostState)

    LaunchedEffect(Unit) { viewModel.refresh() }

    QtideScaffold(
        topBar = {
            QtideTopBar(
                title = stringResource(R.string.app_name),
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings))
                    }
                },
            )
        },
        snackbarHost = { QtideSnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ServerCard(state = state.server, notificationsAllowed = state.notificationsAllowed)
            for (service in Service.entries) {
                ServiceCard(
                    service = service,
                    account = state.accounts[service] ?: AccountUiState.SignedOut,
                    serverRunning = state.server is ServerState.Running,
                    links = LinkFactory.serviceLinks(state.pathKey, service),
                    copyAction = copyAction,
                    onOpen = { onOpenService(service) },
                    onDiagnostics = onOpenDiagnostics,
                    onRemove = { removeTarget = service },
                )
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    val target = removeTarget
    if (target != null) {
        ConfirmDialog(
            title = stringResource(R.string.account_remove_title),
            text = stringResource(R.string.account_remove_text, target.displayName),
            confirmLabel = stringResource(R.string.home_remove_account),
            onConfirm = {
                viewModel.clearAccount(target)
                removeTarget = null
            },
            onDismiss = { removeTarget = null },
        )
    }
}

@Composable
private fun ServerCard(state: ServerState, notificationsAllowed: Boolean) {
    val context = LocalContext.current
    SectionCard(title = stringResource(R.string.home_server_card_title)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusDot(serverStateColor(state))
            Spacer(Modifier.width(10.dp))
            Text(
                text = serverStateLabel(state),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = { ServerController.start(context) },
                enabled = state !is ServerState.Running && state !is ServerState.Starting,
            ) { Text(stringResource(R.string.start)) }
            OutlinedButton(
                onClick = { ServerController.stop(context) },
                enabled = state is ServerState.Running || state is ServerState.Starting || state is ServerState.PortBusy,
            ) { Text(stringResource(R.string.stop)) }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.home_server_bridge, 8765),
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state is ServerState.Running && !notificationsAllowed) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.home_notifications_denied),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
    }
}

@Composable
private fun serverStateLabel(state: ServerState): String = when (state) {
    ServerState.Stopped -> stringResource(R.string.server_state_stopped)
    ServerState.Starting -> stringResource(R.string.server_state_starting)
    is ServerState.Running -> stringResource(R.string.server_state_running, state.port)
    is ServerState.PortBusy -> stringResource(R.string.server_state_port_busy, state.port)
    is ServerState.Error -> stringResource(R.string.server_state_error, state.message)
}

@Composable
private fun serverStateColor(state: ServerState): Color = when (state) {
    is ServerState.Running -> Color(0xFF4CAF50)
    ServerState.Stopped -> MaterialTheme.colorScheme.error
    ServerState.Starting -> Color(0xFFFFB300)
    is ServerState.PortBusy -> Color(0xFFFF9800)
    is ServerState.Error -> MaterialTheme.colorScheme.error
}
