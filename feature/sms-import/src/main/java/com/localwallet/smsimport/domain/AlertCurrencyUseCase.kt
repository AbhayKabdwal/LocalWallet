package com.localwallet.smsimport.domain

import com.localwallet.data.model.primitive.AssetCode
import com.localwallet.data.repository.CurrencyRepository
import com.localwallet.data.repository.ExchangeRatesRepository
import kotlinx.coroutines.flow.first
import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject

/**
 * What a payment in one currency takes off an account in another.
 *
 * An account holds a single currency, so an alert about 1,249 INR must not be
 * saved as 1,249 USD.
 */
class AlertCurrencyUseCase @Inject constructor(
    private val rates: ExchangeRatesRepository,
    private val currencies: CurrencyRepository,
) {
    /** Null when the user hasn't entered a rate for it: any number would be made up. */
    suspend fun convert(amount: BigDecimal, from: String, to: String): BigDecimal? {
        if (from == to) return amount
        val base = currencies.getBaseCurrency()
        val known = rates.findAll().first().filter { it.baseCurrency == base }
        fun rate(code: String): BigDecimal? = when (AssetCode.from(code).getOrNull()) {
            null -> null
            base -> BigDecimal.ONE
            else -> known.firstOrNull { it.currency.code == code }?.rate?.value?.toBigDecimal()
        }
        val fromRate = rate(from) ?: return null
        val toRate = rate(to) ?: return null
        return (amount * toRate).divide(fromRate, MONEY_SCALE, RoundingMode.HALF_UP)
            .takeIf { it.signum() > 0 }
    }

    private companion object {
        const val MONEY_SCALE = 2
    }
}
