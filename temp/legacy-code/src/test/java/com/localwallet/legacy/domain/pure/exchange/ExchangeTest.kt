package com.localwallet.legacy.domain.pure.exchange

import arrow.core.Some
import com.localwallet.legacy.datamodel.ExchangeRate
import com.localwallet.wallet.domain.pure.exchange.ExchangeData
import com.localwallet.wallet.domain.pure.exchange.exchange
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ExchangeTest {

    private val rates = mapOf("JPY" to 151.3, "EUR" to 0.51, "USD" to 1.0)

    private suspend fun convert(amount: String, from: String, to: String, base: String = "USD") =
        exchange(
            data = ExchangeData(baseCurrency = base, fromCurrency = Some(from), toCurrency = to),
            amount = amount.toBigDecimal(),
            getExchangeRate = { b, c ->
                rates[c]?.let { ExchangeRate(baseCurrency = b, currency = c, rate = it) }
            },
        ).orNull()?.toDouble()

    @Test
    fun `a whole amount is not rounded to a whole result`() = runTest {
        // Used to give exactly 7.0
        convert("1000", "JPY", "USD")!! shouldBe (6.6094 plusOrMinus 0.0001)
    }

    @Test
    fun `the result does not depend on how many decimals the amount has`() = runTest {
        convert("10.0", "EUR", "USD")!! shouldBe (19.6078 plusOrMinus 0.0001)
        convert("10.0000", "EUR", "USD")!! shouldBe (19.6078 plusOrMinus 0.0001)
    }

    @Test
    fun `converting between two foreign currencies keeps precision`() = runTest {
        convert("1000", "JPY", "EUR")!! shouldBe (3.3708 plusOrMinus 0.0001)
    }

    @Test
    fun `a missing rate gives no value rather than a wrong one`() = runTest {
        convert("10", "CHF", "USD") shouldBe null
    }
}
