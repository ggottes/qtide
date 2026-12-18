package com.qtide.app.ui.donate

/**
 * One crypto donation address shown on the Support Qtide screen. Rows without a [address]
 * are skipped, so an entry can be added here before its wallet is ready.
 */
data class DonationAsset(
    val id: String,
    val name: String,
    val ticker: String,
    val network: String,
    val address: String,
)

/**
 * Donation addresses. Real wallet addresses are filled in here together; the screen renders
 * whatever non-blank entries are listed, in order. Example entry:
 *
 * ```
 * DonationAsset(
 *     id = "btc",
 *     name = "Bitcoin",
 *     ticker = "BTC",
 *     network = "Bitcoin",
 *     address = "bc1q…",
 * )
 * ```
 */
object DonationConfig {
    val assets: List<DonationAsset> = listOf(
        // Add real wallet addresses here; blank addresses are never shown.
    )

    /** Non-blank entries in configured order. */
    fun visibleAssets(source: List<DonationAsset> = assets): List<DonationAsset> =
        source.filter { it.address.isNotBlank() }
}
