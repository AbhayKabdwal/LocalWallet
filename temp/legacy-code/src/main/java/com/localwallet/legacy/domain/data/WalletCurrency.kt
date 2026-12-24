package com.localwallet.wallet.domain.data

import android.icu.util.Currency
import androidx.compose.runtime.Immutable
import com.localwallet.legacy.utils.getDefaultFIATCurrency

@Immutable
data class WalletCurrency(
    val code: String,
    val name: String,
    val isCrypto: Boolean
) {
    companion object {
        private const val CRYPTO_DECIMAL = 18
        private const val FIAT_DECIMAL = 2

        private val CRYPTO = setOf(
            WalletCurrency(
                code = "BTC",
                name = "Bitcoin",
                isCrypto = true
            ),
            WalletCurrency(
                code = "ETH",
                name = "Ethereum",
                isCrypto = true
            ),
            WalletCurrency(
                code = "USDT",
                name = "Tether USD",
                isCrypto = true
            ),
            WalletCurrency(
                code = "BNB",
                name = "Binance Coin",
                isCrypto = true
            ),
            WalletCurrency(
                code = "ADA",
                name = "Cardano",
                isCrypto = true
            ),
            WalletCurrency(
                code = "XRP",
                name = "Ripple",
                isCrypto = true
            ),
            WalletCurrency(
                code = "DOGE",
                name = "Dogecoin",
                isCrypto = true
            ),
            WalletCurrency(
                code = "USDC",
                name = "USD Coin",
                isCrypto = true
            ),
            WalletCurrency(
                code = "DOT",
                name = "Polkadot",
                isCrypto = true
            ),
            WalletCurrency(
                code = "UNI",
                name = "Uniswap",
                isCrypto = true
            ),
            WalletCurrency(
                code = "BUSD",
                name = "Binance USD",
                isCrypto = true
            ),
            WalletCurrency(
                code = "BCH",
                name = "Bitcoin Cash",
                isCrypto = true
            ),
            WalletCurrency(
                code = "SOL",
                name = "Solana",
                isCrypto = true
            ),
            WalletCurrency(
                code = "LTC",
                name = "Litecoin",
                isCrypto = true
            ),
            WalletCurrency(
                code = "LINK",
                name = "ChainLink Token",
                isCrypto = true
            ),
            WalletCurrency(
                code = "SHIB",
                name = "Shiba Inu coin",
                isCrypto = true
            ),
            WalletCurrency(
                code = "LUNA",
                name = "Terra",
                isCrypto = true
            ),
            WalletCurrency(
                code = "AVAX",
                name = "Avalanche",
                isCrypto = true
            ),
            WalletCurrency(
                code = "MATIC",
                name = "Polygon",
                isCrypto = true
            ),
            WalletCurrency(
                code = "CRO",
                name = "Cronos",
                isCrypto = true
            ),
            WalletCurrency(
                code = "WBTC",
                name = "Wrapped Bitcoin",
                isCrypto = true
            ),
            WalletCurrency(
                code = "ALGO",
                name = "Algorand",
                isCrypto = true
            ),
            WalletCurrency(
                code = "XLM",
                name = "Stellar",
                isCrypto = true
            ),
            WalletCurrency(
                code = "MANA",
                name = "Decentraland",
                isCrypto = true
            ),
            WalletCurrency(
                code = "AXS",
                name = "Axie Infinity",
                isCrypto = true
            ),
            WalletCurrency(
                code = "DAI",
                name = "Dai",
                isCrypto = true
            ),
            WalletCurrency(
                code = "ICP",
                name = "Internet Computer",
                isCrypto = true
            ),
            WalletCurrency(
                code = "ATOM",
                name = "Cosmos",
                isCrypto = true
            ),
            WalletCurrency(
                code = "FIL",
                name = "Filecoin",
                isCrypto = true
            ),
            WalletCurrency(
                code = "ETC",
                name = "Ethereum Classic",
                isCrypto = true
            ),
            WalletCurrency(
                code = "DASH",
                name = "Dash",
                isCrypto = true
            ),
            WalletCurrency(
                code = "TRX",
                name = "Tron",
                isCrypto = true
            ),
            WalletCurrency(
                code = "TON",
                name = "Tonchain",
                isCrypto = true
            ),
        )

        fun getAvailable(): List<WalletCurrency> {
            return Currency.getAvailableCurrencies()
                .map {
                    WalletCurrency(
                        code = it.currencyCode,
                        name = it.displayName,
                        isCrypto = false
                    )
                }
                .plus(CRYPTO)
        }

        fun fromCode(code: String): WalletCurrency? {
            if (code.isBlank()) return null

            val crypto = CRYPTO.find { it.code == code }
            if (crypto != null) {
                return crypto
            }

            return try {
                val fiat = Currency.getInstance(code)
                WalletCurrency(
                    fiatCurrency = fiat
                )
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }

        fun getDefault(): WalletCurrency = WalletCurrency(
            fiatCurrency = getDefaultFIATCurrency()
        )

        fun getDecimalPlaces(assetCode: String): Int =
            if (fromCode(assetCode) in CRYPTO) CRYPTO_DECIMAL else FIAT_DECIMAL
    }

    constructor(fiatCurrency: Currency) : this(
        code = fiatCurrency.currencyCode,
        name = fiatCurrency.displayName,
        isCrypto = false
    )
}
