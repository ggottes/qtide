package com.qtide.app.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.qtide.app.R
import com.qtide.app.ui.AccountUiState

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
