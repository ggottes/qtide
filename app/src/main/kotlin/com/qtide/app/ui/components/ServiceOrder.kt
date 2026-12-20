package com.qtide.app.ui.components

import com.qtide.app.ui.AccountUiState
import com.qtide.core.model.Service

/** Visual service order used by the mockups: Deezer, Tidal, Qobuz, Apple Music, Amazon Music. */
val ServiceUiOrder: List<Service> = listOf(
    Service.DEEZER,
    Service.TIDAL,
    Service.QOBUZ,
    Service.APPLE,
    Service.AMAZON,
)

/**
 * Accounts for the Services tab: connected accounts (signed in or being checked) first so
 * they are not buried between the signed-out services, then the rest. [ServiceUiOrder] is
 * kept inside each group.
 */
fun orderedServiceAccounts(
    accounts: Map<Service, AccountUiState>,
): List<Pair<Service, AccountUiState>> =
    ServiceUiOrder
        .map { it to (accounts[it] ?: AccountUiState.SignedOut) }
        .sortedBy { (_, account) -> if (account.isConnected()) 0 else 1 }

private fun AccountUiState.isConnected(): Boolean =
    this is AccountUiState.SignedIn || this is AccountUiState.Checking
