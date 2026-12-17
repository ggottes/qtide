package com.qtide.app.ui.service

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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.qtide.app.AppContainer
import com.qtide.app.R
import com.qtide.app.ui.AccountUiState
import com.qtide.app.ui.components.ConfirmDialog
import com.qtide.app.ui.components.CopyRow
import com.qtide.app.ui.components.QtideScaffold
import com.qtide.app.ui.components.QtideSnackbarHost
import com.qtide.app.ui.components.QtideTopBar
import com.qtide.app.ui.components.SectionCard
import com.qtide.app.ui.components.StatusDot
import com.qtide.app.ui.components.accountStatusColor
import com.qtide.app.ui.components.accountStatusLabel
import com.qtide.app.ui.components.accountSummaryLine
import com.qtide.app.ui.components.rememberCopyAction
import com.qtide.app.ui.home.HomeViewModel
import com.qtide.app.util.LinkFactory
import com.qtide.core.model.Service

@Composable
fun ServiceDetailScreen(
    service: Service,
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onManual: () -> Unit,
    viewModel: HomeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val container = remember { AppContainer.from(context) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val logEntries by container.log.entries.collectAsStateWithLifecycle()
    val account = state.accounts[service] ?: AccountUiState.SignedOut
    val links = LinkFactory.serviceLinks(state.pathKey, service)
    var confirmRemove by remember { mutableStateOf(false) }
    var verifyNote by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val copyAction = rememberCopyAction(snackbarHostState)

    QtideScaffold(
        topBar = { QtideTopBar(title = service.displayName, onBack = onBack) },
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
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusDot(accountStatusColor(account), size = 12.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = service.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = accountStatusLabel(account),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (account is AccountUiState.SignedIn) {
                    Spacer(Modifier.height(8.dp))
                    val summary = accountSummaryLine(account)
                    if (summary.isNotBlank()) Text(summary, fontSize = 13.sp)
                    account.plan?.takeIf { it.isNotBlank() }?.let {
                        Text(stringResource(R.string.service_detail_plan, it), fontSize = 12.sp)
                    }
                    account.country?.takeIf { it.isNotBlank() }?.let {
                        Text(stringResource(R.string.service_detail_country, it), fontSize = 12.sp)
                    }
                    account.qualitySummary?.takeIf { it.isNotBlank() }?.let {
                        Text(stringResource(R.string.service_detail_quality_summary, it), fontSize = 12.sp)
                    }
                } else if (account is AccountUiState.NeedsReauth) {
                    Spacer(Modifier.height(6.dp))
                    Text(account.message, fontSize = 12.sp, color = MaterialTheme.colorScheme.tertiary)
                } else if (account is AccountUiState.Error) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.account_error, account.message),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            SectionCard(title = stringResource(R.string.service_detail_account)) {
                when (account) {
                    is AccountUiState.SignedIn -> {
                        Button(onClick = { verifyNote = true }) {
                            Text(stringResource(R.string.service_detail_verify))
                        }
                        if (verifyNote) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.service_detail_verify_coming),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = { confirmRemove = true }) {
                            Text(
                                text = stringResource(R.string.service_detail_sign_out),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    else -> {
                        Button(onClick = onSignIn) {
                            Text(stringResource(R.string.service_detail_sign_in))
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = onManual) {
                            Text(stringResource(R.string.service_detail_manual))
                        }
                    }
                }
            }

            SectionCard(title = stringResource(R.string.service_detail_quality_title)) {
                Text(
                    text = stringResource(R.string.service_detail_quality_note),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SectionCard(title = stringResource(R.string.service_detail_access)) {
                CopyRow(stringResource(R.string.home_mochy_link), links.mochy, copyAction)
                CopyRow(stringResource(R.string.home_bitchord_link), links.bitchord, copyAction)
                CopyRow(stringResource(R.string.home_share_code), links.shareCode, copyAction)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.service_detail_local_only),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.service_detail_setup_note),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SectionCard(title = stringResource(R.string.service_detail_activity)) {
                val lastRequests = logEntries.filter { it.tag == "http" }.takeLast(5).reversed()
                if (lastRequests.isEmpty()) {
                    Text(
                        text = stringResource(R.string.service_detail_no_activity),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    for (entry in lastRequests) {
                        Text(
                            text = entry.format(),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(vertical = 2.dp),
                        )
                    }
                }
            }

            SectionCard(title = stringResource(R.string.service_detail_danger)) {
                OutlinedButton(
                    onClick = { confirmRemove = true },
                    enabled = account !is AccountUiState.SignedOut,
                ) {
                    Text(
                        text = stringResource(R.string.home_remove_account),
                        color = MaterialTheme.colorScheme.error,
                    )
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
