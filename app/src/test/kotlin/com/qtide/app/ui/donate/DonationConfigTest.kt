package com.qtide.app.ui.donate

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DonationConfigTest {
    private fun asset(id: String, address: String) = DonationAsset(
        id = id,
        name = id.uppercase(),
        ticker = id.uppercase(),
        network = "Testnet",
        address = address,
    )

    @Test
    fun blankAddressesAreHiddenAndOrderIsKept() {
        val source = listOf(
            asset("btc", "bc1qexample"),
            asset("eth", "   "),
            asset("usdt", ""),
            asset("ltc", "ltc1qexample"),
        )
        val visible = DonationConfig.visibleAssets(source)
        assertEquals(listOf("btc", "ltc"), visible.map { it.id })
    }

    @Test
    fun configuredAddressesAreNeverBlank() {
        assertTrue(DonationConfig.visibleAssets().all { it.address.isNotBlank() })
    }
}
