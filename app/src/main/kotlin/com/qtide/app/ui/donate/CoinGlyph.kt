package com.qtide.app.ui.donate

import androidx.annotation.DrawableRes
import com.qtide.app.R

/** Crypto coin glyphs shown on the Support Qtide screen (mockup 16: `#c-*` symbols). */
enum class CoinGlyph(@param:DrawableRes val iconRes: Int) {
    BTC(R.drawable.ic_coin_btc),
    ETH(R.drawable.ic_coin_eth),
    USDT(R.drawable.ic_coin_usdt),
    SOL(R.drawable.ic_coin_sol),
    LTC(R.drawable.ic_coin_ltc);

    companion object {
        /** Matches a [DonationAsset.id] such as "btc"; returns null for unknown ids. */
        fun forId(id: String): CoinGlyph? =
            entries.firstOrNull { it.name.equals(id, ignoreCase = true) }
    }
}
