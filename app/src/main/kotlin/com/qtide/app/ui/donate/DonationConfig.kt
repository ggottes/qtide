package com.qtide.app.ui.donate

/** One crypto donation address shown on the Support Qtide screen. */
data class DonationAsset(
    val id: String,
    val name: String,
    val ticker: String,
    val network: String,
    val address: String,
)

/** Donation addresses shown in this order on the Support Qtide screen. */
object DonationConfig {
    val assets: List<DonationAsset> = listOf(
        DonationAsset(
            id = "btc",
            name = "Bitcoin",
            ticker = "BTC",
            network = "Bitcoin",
            address = "bc1q9l7t323rccffw4x6xf2xl78up09sus0k9eq3s2",
        ),
        DonationAsset(
            id = "eth",
            name = "Ethereum",
            ticker = "ETH",
            network = "Ethereum (ERC-20)",
            address = "0xD3ceF4188A4528153b4471140C7e996B897fD7DB",
        ),
        DonationAsset(
            id = "usdt",
            name = "Tether",
            ticker = "USDT",
            network = "TRON (TRC-20)",
            address = "TVz5eaob3hpFmXmCnLZsgqiZnqcv6auNBp",
        ),
        DonationAsset(
            id = "sol",
            name = "Solana",
            ticker = "SOL",
            network = "Solana",
            address = "FPEZPg4FnvnKgw9TDYvLu5WfMZ3zJNnr65MCSt6H4Q6Z",
        ),
        DonationAsset(
            id = "ltc",
            name = "Litecoin",
            ticker = "LTC",
            network = "Litecoin",
            address = "ltc1q2zq3n35zuelmh6t82wcx0gmw0fmp8w0wvverjq",
        ),
    )

    /** Non-blank entries in configured order. */
    fun visibleAssets(source: List<DonationAsset> = assets): List<DonationAsset> =
        source.filter { it.address.isNotBlank() }
}
