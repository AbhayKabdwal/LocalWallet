package com.localwallet.wallet.domain.pure.exchange

import java.math.MathContext
import arrow.core.None
import arrow.core.Option
import arrow.core.Some
import arrow.core.computations.option
import arrow.core.toOption
import com.localwallet.frp.Pure
import com.localwallet.frp.SideEffect
import com.localwallet.legacy.datamodel.ExchangeRate
import com.localwallet.legacy.utils.isNotNullOrBlank
import java.math.BigDecimal

data class ExchangeData(
    val baseCurrency: String,
    val fromCurrency: Option<String>,
    val toCurrency: String = baseCurrency,
)

@Pure
suspend fun exchange(
    data: ExchangeData,
    amount: BigDecimal,

    @SideEffect
    getExchangeRate: suspend (baseCurrency: String, toCurrency: String) -> ExchangeRate?,
): Option<BigDecimal> = option {
    if (amount == BigDecimal.ZERO) {
        return@option BigDecimal.ZERO
    }

    val fromCurrency = data.fromCurrency.bind().validateCurrency().bind()
    val toCurrency = data.toCurrency.validateCurrency().bind()

    if (fromCurrency == toCurrency) {
        return@option amount
    }

    when (val baseCurrency = data.baseCurrency.validateCurrency().bind()) {
        fromCurrency -> {
            // exchange from base currency to other currency
            // we need the rate from baseCurrency to toCurrency
            val rateFromTo = validExchangeRate(
                baseCurrency = fromCurrency, // fromCurrency = baseCurrency
                toCurrency = toCurrency,
                retrieveExchangeRate = getExchangeRate
            ).bind()

            // toAmount = fromAmount * rateFromTo
            amount * rateFromTo
        }
        toCurrency -> {
            // exchange from other currency to base currency
            // we'll get the rate to

            val rateToFrom = validExchangeRate(
                baseCurrency = toCurrency, // toCurrency = baseCurrency
                toCurrency = fromCurrency,
                retrieveExchangeRate = getExchangeRate
            ).bind()

            /*
            Example: fromA = 10 fromC = EUR; toC = BGN
            rateToFrom = rate (BGN EUR) ~= 0.51

            Formula: (10 EUR / 0.51 ~= 19.67)
                fromAmount / rateToFrom

            EXPECTED: 10 EUR ~= 19.67 BGN
             */
            amount.divideExact(rateToFrom)
        }
        else -> {
            // exchange from other currency to other currency
            // that's the only possible case left because we already checked "fromCurrency == toCurrency"

            val rateBaseFrom = validExchangeRate(
                baseCurrency = baseCurrency,
                toCurrency = fromCurrency,
                retrieveExchangeRate = getExchangeRate
            ).bind()

            val rateBaseTo = validExchangeRate(
                baseCurrency = baseCurrency,
                toCurrency = toCurrency,
                retrieveExchangeRate = getExchangeRate
            ).bind()

            // Convert: toBaseCurrency -> toToCurrency
            val amountBaseCurrency = amount.divideExact(rateBaseFrom)
            amountBaseCurrency * rateBaseTo
        }
    }
}

/**
 * Kotlin's `/` on BigDecimal keeps the scale of the left operand, so
 * `1000 / 151.3` is 7 and `10.0 / 0.51` is 19.6: every conversion was being
 * rounded to however many decimals the amount happened to be written with.
 */
fun BigDecimal.divideExact(divisor: BigDecimal): BigDecimal =
    divide(divisor, MathContext.DECIMAL64)

@Pure
private fun String.validateCurrency(): Option<String> {
    return if (this.isNotNullOrBlank()) return Some(this) else None
}

@Pure
suspend fun validExchangeRate(
    baseCurrency: String,
    toCurrency: String,
    retrieveExchangeRate: suspend (baseCurrency: String, toCurrency: String) -> ExchangeRate?,
): Option<BigDecimal> = option {
    retrieveExchangeRate(
        baseCurrency,
        toCurrency
    ).toOption().bind()
        .validateRate().bind()
}

@Pure
fun ExchangeRate.validateRate(): Option<BigDecimal> {
    // exchange rate which <= 0 is invalid!
    return if (rate > 0) return Some(rate.toBigDecimal()) else None
}
