package com.qtide.app.ui.components

import com.qtide.app.ui.AccountUiState
import com.qtide.core.model.Service
import org.junit.Assert.assertEquals
import org.junit.Test

/** The Services tab lists connected accounts first, in the usual service order inside each group. */
class ServiceOrderTest {

    @Test
    fun signedInAndCheckingAccountsComeBeforeSignedOutOnes() {
        val accounts = mapOf<Service, AccountUiState>(
            Service.AMAZON to AccountUiState.SignedIn("Qtide Amazin Music · Ada"),
            Service.QOBUZ to AccountUiState.SignedOut,
            Service.TIDAL to AccountUiState.Checking,
            Service.APPLE to AccountUiState.NeedsReauth("expired"),
            Service.DEEZER to AccountUiState.SignedIn("Qtide Deeza · Ada"),
        )
        assertEquals(
            listOf(Service.DEEZER, Service.TIDAL, Service.AMAZON, Service.QOBUZ, Service.APPLE),
            orderedServiceAccounts(accounts).map { it.first },
        )
    }

    @Test
    fun missingAccountsCountAsSignedOutInTheDefaultOrder() {
        assertEquals(
            ServiceUiOrder,
            orderedServiceAccounts(emptyMap()).map { it.first },
        )
        assertEquals(5, orderedServiceAccounts(emptyMap()).size)
    }
}
