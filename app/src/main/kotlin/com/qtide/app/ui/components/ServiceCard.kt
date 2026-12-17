package com.qtide.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qtide.app.R
import com.qtide.app.ui.AccountUiState
import com.qtide.app.util.ServiceLinks
import com.qtide.core.model.Service

@Composable
fun accountStatusLabel(account: AccountUiState): String = when (account) {
    AccountUiState.SignedOut -> stringResource(R.string.account_signed_out)
    AccountUiState.Checking -> stringResource(R.string.account_checking)
    is AccountUiState.SignedIn -> stringResource(R.string.account_signed_in)
    is AccountUiState.NeedsReauth -> stringResource(R.string.account_needs_reauth)
    is AccountUiState.Error -> stringResource(R.string.account_error, account.message)
}

@Composable
fun accountStatusColor(account: AccountUiState): Color = when (account) {
    AccountUiState.SignedOut -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    AccountUiState.Checking -> MaterialTheme.colorScheme.tertiary
    is AccountUiState.SignedIn -> Color(0xFF4CAF50)
    is AccountUiState.NeedsReauth -> Color(0xFFFFB300)
    is AccountUiState.Error -> MaterialTheme.colorScheme.error
}

@Composable
fun accountSummaryLine(account: AccountUiState.SignedIn): String =
    listOfNotNull(account.label, account.plan, account.country)
        .filter { it.isNotBlank() }
        .joinToString(" · ")

@Composable
fun ServiceCard(
    service: Service,
    account: AccountUiState,
    serverRunning: Boolean,
    links: ServiceLinks,
    copyAction: CopyAction,
    onOpen: () -> Unit,
    onDiagnostics: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpen),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusDot(accountStatusColor(account))
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = service.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    val status = accountStatusLabel(account)
                    val detail = if (account is AccountUiState.SignedIn) {
                        val summary = accountSummaryLine(account)
                        if (summary.isNotBlank()) "$status · $summary" else status
                    } else {
                        status
                    }
                    Text(
                        text = detail,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (!serverRunning) {
                Spacer(Modifier.padding(top = 4.dp))
                Text(
                    text = stringResource(R.string.home_server_stopped_warning),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(Modifier.padding(top = 4.dp))
            CopyRow(stringResource(R.string.home_mochy_link), links.mochy, copyAction)
            CopyRow(stringResource(R.string.home_bitchord_link), links.bitchord, copyAction)
            CopyRow(stringResource(R.string.home_share_code), links.shareCode, copyAction)

            Spacer(Modifier.padding(top = 4.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = onOpen) {
                    Text(stringResource(R.string.home_account_button), fontSize = 12.sp)
                }
                OutlinedButton(onClick = onDiagnostics) {
                    Text(stringResource(R.string.home_diagnostics_button), fontSize = 12.sp)
                }
                OutlinedButton(onClick = onRemove, enabled = account is AccountUiState.SignedIn) {
                    Text(
                        text = stringResource(R.string.home_remove_account),
                        fontSize = 12.sp,
                        color = if (account is AccountUiState.SignedIn) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }
}
