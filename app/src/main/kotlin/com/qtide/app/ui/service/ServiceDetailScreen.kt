package com.qtide.app.ui.service

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.AppContainer
import com.qtide.app.R
import com.qtide.app.server.ServiceRegistry
import com.qtide.app.ui.AccountUiState
import com.qtide.app.ui.components.BrandGlyph
import com.qtide.app.ui.components.BrandTile
import com.qtide.app.ui.components.ConfirmDialog
import com.qtide.app.ui.components.ExpressiveTopBar
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.StatusPill
import com.qtide.app.ui.components.accountStatusColor
import com.qtide.app.ui.components.accountStatusLabel
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.ui.home.HomeViewModel
import com.qtide.core.model.Service
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Service detail: account summary, real verification through the service backend, a
 * collapsible quality explanation and the last requests. Links live in the Connections tab
 * and removal is a single flow in the overflow menu.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ServiceDetailScreen(
    service: Service,
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    viewModel: HomeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val container = remember { AppContainer.from(context) }
    val registry = remember { ServiceRegistry.productionBackends(container.secretSource) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val logEntries by container.log.entries.collectAsStateWithLifecycle()
    val account = state.accounts[service] ?: AccountUiState.SignedOut
    val snackbarHostState = remember { SnackbarHostState() }
    val copyAction = rememberCopyAction(snackbarHostState)
    val scope = rememberCoroutineScope()
    var confirmRemove by rememberSaveable { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var qualityExpanded by rememberSaveable { mutableStateOf(false) }
    var activityExpanded by rememberSaveable { mutableStateOf(false) }
    var verifying by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val topBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topBarState)

    QtideScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ExpressiveTopBar(
                title = service.displayName,
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { QtideSnackbarHost(snackbarHostState) },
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                BrandTile(glyph = BrandGlyph.of(service), size = 56.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = service.displayName,
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    StatusPill(
                        text = accountStatusLabel(account),
                        containerColor = statusContainerColor(account),
                        contentColor = statusContentColor(account),
                        dotColor = accountStatusColor(account),
                    )
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    when (account) {
                        is AccountUiState.SignedIn -> {
                            if (account.label.isNotBlank()) {
                                Text(account.label, style = MaterialTheme.typography.bodyMedium)
                            }
                            account.plan?.takeIf { it.isNotBlank() }?.let {
                                Text(stringResource(R.string.service_detail_plan, it), style = MaterialTheme.typography.bodySmall)
                            }
                            account.country?.takeIf { it.isNotBlank() }?.let {
                                Text(stringResource(R.string.service_detail_country, it), style = MaterialTheme.typography.bodySmall)
                            }
                            account.qualitySummary?.takeIf { it.isNotBlank() }?.let {
                                Text(stringResource(R.string.service_detail_quality_summary, it), style = MaterialTheme.typography.bodySmall)
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        if (verifying) return@FilledTonalButton
                                        verifying = true
                                        scope.launch {
                                            val backend = registry[service]
                                            val result = withContext(Dispatchers.IO) {
                                                runCatching { backend?.verify(container.secretSource) }
                                            }
                                            verifying = false
                                            val info = result.getOrNull()
                                            val message = if (info != null) {
                                                resources.getString(R.string.service_detail_verify_ok, info.labelFor(service))
                                            } else {
                                                resources.getString(R.string.service_detail_verify_failed)
                                            }
                                            copyAction.showMessage(message)
                                        }
                                    },
                                    enabled = !verifying,
                                ) {
                                    if (verifying) {
                                        CircularWavyProgressIndicator(modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Text(stringResource(R.string.service_detail_verify))
                                }
                                BoxedOverflowMenu(
                                    open = menuOpen,
                                    onOpenChange = { menuOpen = it },
                                    onRemove = {
                                        menuOpen = false
                                        confirmRemove = true
                                    },
                                )
                            }
                        }
                        is AccountUiState.NeedsReauth -> {
                            Text(
                                text = account.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                            Button(
                                onClick = onSignIn,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(R.string.service_detail_reauth))
                            }
                            BoxedOverflowMenu(
                                open = menuOpen,
                                onOpenChange = { menuOpen = it },
                                onRemove = {
                                    menuOpen = false
                                    confirmRemove = true
                                },
                            )
                        }
                        is AccountUiState.Error -> {
                            Text(
                                text = stringResource(R.string.account_error, account.message),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                            Button(
                                onClick = onSignIn,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(R.string.service_detail_sign_in))
                            }
                        }
                        AccountUiState.SignedOut, AccountUiState.Checking -> {
                            Button(
                                onClick = onSignIn,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(R.string.service_detail_sign_in))
                            }
                            Text(
                                text = stringResource(R.string.service_detail_quality_short),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            CollapsibleCard(
                title = stringResource(R.string.service_detail_quality_title),
                expanded = qualityExpanded,
                onToggle = { qualityExpanded = !qualityExpanded },
            ) {
                Text(
                    text = stringResource(R.string.service_detail_quality_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            CollapsibleCard(
                title = stringResource(R.string.service_detail_activity),
                expanded = activityExpanded,
                onToggle = { activityExpanded = !activityExpanded },
            ) {
                val lastRequests = logEntries.filter { it.tag == "http" }.takeLast(5).reversed()
                if (lastRequests.isEmpty()) {
                    Text(
                        text = stringResource(R.string.service_detail_no_activity),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    for (entry in lastRequests) {
                        Text(
                            text = entry.format(),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(vertical = 2.dp),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                FilledTonalButton(onClick = onOpenDiagnostics) {
                    Text(stringResource(R.string.service_detail_diagnostics))
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (confirmRemove) {
        ConfirmDialog(
            title = stringResource(R.string.account_remove_title),
            text = stringResource(R.string.account_remove_text, service.displayName),
            confirmLabel = stringResource(R.string.home_remove_account),
            onConfirm = {
                confirmRemove = false
                viewModel.clearAccount(service)
            },
            onDismiss = { confirmRemove = false },
        )
    }
}

@Composable
private fun statusContainerColor(account: AccountUiState): androidx.compose.ui.graphics.Color = when (account) {
    is AccountUiState.SignedIn -> MaterialTheme.colorScheme.secondaryContainer
    is AccountUiState.NeedsReauth -> MaterialTheme.colorScheme.tertiaryContainer
    is AccountUiState.Error -> MaterialTheme.colorScheme.errorContainer
    AccountUiState.SignedOut, AccountUiState.Checking -> MaterialTheme.colorScheme.surfaceContainerHighest
}

@Composable
private fun statusContentColor(account: AccountUiState): androidx.compose.ui.graphics.Color = when (account) {
    is AccountUiState.SignedIn -> MaterialTheme.colorScheme.onSecondaryContainer
    is AccountUiState.NeedsReauth -> MaterialTheme.colorScheme.onTertiaryContainer
    is AccountUiState.Error -> MaterialTheme.colorScheme.onErrorContainer
    AccountUiState.SignedOut, AccountUiState.Checking -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
private fun BoxedOverflowMenu(
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onRemove: () -> Unit,
) {
    Box {
        IconButton(onClick = { onOpenChange(true) }) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = stringResource(R.string.service_detail_more),
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { onOpenChange(false) }) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.service_detail_sign_out),
                        color = MaterialTheme.colorScheme.error,
                    )
                },
                onClick = onRemove,
            )
        }
    }
}

@Composable
private fun CollapsibleCard(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                content()
            }
        }
    }
}
