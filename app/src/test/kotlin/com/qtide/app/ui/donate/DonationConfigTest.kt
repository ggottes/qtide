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

    @Test
    fun configuredCoinsMatchMockupOrderAndHaveGlyphs() {
        val visible = DonationConfig.visibleAssets()
        assertEquals(listOf("btc", "eth", "usdt", "sol", "ltc"), visible.map { it.id })
        assertTrue(visible.all { CoinGlyph.forId(it.id) != null })
        assertEquals("Bitcoin", visible.first().network)
        assertEquals("Ethereum (ERC-20)", visible[1].network)
        assertEquals("TRON (TRC-20)", visible[2].network)
    }
}
