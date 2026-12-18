package com.qtide.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.qtide.app.R
import com.qtide.app.ui.AccountUiState

/** Short pill label for an account state (no error reason; the detail screen shows that). */
@Composable
fun accountStatusLabel(account: AccountUiState): String = when (account) {
    AccountUiState.SignedOut -> stringResource(R.string.account_signed_out)
    AccountUiState.Checking -> stringResource(R.string.account_checking)
    is AccountUiState.SignedIn -> stringResource(R.string.account_signed_in)
    is AccountUiState.NeedsReauth -> stringResource(R.string.account_needs_reauth)
    is AccountUiState.Error -> stringResource(R.string.account_error_pill)
}

@Composable
fun accountSummaryLine(account: AccountUiState.SignedIn): String =
    listOfNotNull(account.label, account.plan, account.country)
        .filter { it.isNotBlank() }
        .joinToString(" \u00b7 ")

/** True when the service needs the user to sign in again (signed out, rejected or errored). */
fun needsSignIn(account: AccountUiState): Boolean = when (account) {
    AccountUiState.SignedOut, AccountUiState.Checking, is AccountUiState.SignedIn -> false
    is AccountUiState.NeedsReauth, is AccountUiState.Error -> true
}
