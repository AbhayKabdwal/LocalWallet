package com.localwallet.reports.analysis

import com.localwallet.base.time.TimeConverter
import com.localwallet.data.model.Category
import com.localwallet.data.model.Expense
import com.localwallet.data.model.Income
import com.localwallet.data.model.Transaction
import com.localwallet.data.model.Transfer
import com.localwallet.data.temp.migration.getValue
import com.localwallet.legacy.datamodel.Account
import com.localwallet.wallet.domain.action.exchange.ExchangeAct
import com.localwallet.wallet.domain.pure.exchange.ExchangeData
import com.localwallet.wallet.domain.pure.transaction.isBalanceAdjustment
import com.localwallet.wallet.domain.pure.transaction.trnCurrency
import java.math.BigDecimal
import javax.inject.Inject

data class SpendRows(
    val rows: List<SpendRow>,
    /** Currencies left out of [rows] because there is no exchange rate for them. */
    val missingRates: Set<String>,
)

/**
 * Turns transactions into rows every report figure is computed from, so they
 * all agree on what counts:
 *
 * - only settled transactions: a planned payment hasn't been spent yet;
 * - no transfers: moving money between your own accounts isn't spending;
 * - no balance adjustments: a correction isn't income or an expense;
 * - everything in the base currency.
 */
class SpendRowMapper @Inject constructor(
    private val exchangeAct: ExchangeAct,
    private val timeConverter: TimeConverter,
) {
    suspend fun map(
        transactions: List<Transaction>,
        accounts: List<Account>,
        categories: List<Category>,
        baseCurrency: String,
    ): SpendRows {
        val categoryNames = categories.associate { it.id to it.name.value }
        val rates = mutableMapOf<String?, BigDecimal?>()
        val missing = mutableSetOf<String>()

        val rows = transactions.mapNotNull { trn ->
            if (!trn.settled || trn is Transfer || trn.isBalanceAdjustment()) return@mapNotNull null

            val currency = trnCurrency(trn, accounts, baseCurrency)
            val code = currency.orNull()
            // One lookup per currency instead of one per transaction.
            if (code !in rates) {
                rates[code] = exchangeAct(
                    ExchangeAct.Input(
                        data = ExchangeData(baseCurrency = baseCurrency, fromCurrency = currency),
                        amount = BigDecimal.ONE,
                    ),
                ).orNull()
            }
            val rate = rates[code]
            if (rate == null) {
                code?.let(missing::add)
                return@mapNotNull null
            }

            SpendRow(
                amount = trn.getValue().multiply(rate).toDouble(),
                isExpense = when (trn) {
                    is Expense -> true
                    is Income -> false
                    is Transfer -> return@mapNotNull null
                },
                categoryName = trn.category?.let(categoryNames::get),
                title = trn.title?.value,
                date = with(timeConverter) { trn.time.toLocalDate() },
            )
        }
        return SpendRows(rows, missing)
    }
}
