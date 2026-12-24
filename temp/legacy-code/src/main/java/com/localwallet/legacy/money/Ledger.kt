package com.localwallet.legacy.money

import com.localwallet.base.legacy.SharedPrefs
import com.localwallet.base.time.TimeConverter
import com.localwallet.base.time.TimeProvider
import com.localwallet.data.model.Expense
import com.localwallet.data.model.Income
import com.localwallet.data.model.Transaction
import com.localwallet.data.model.Transfer
import com.localwallet.data.temp.migration.getAccountId
import com.localwallet.data.temp.migration.getValue
import com.localwallet.data.repository.TransactionRepository
import com.localwallet.domain.time.FinancialMonth
import com.localwallet.wallet.domain.action.account.AccountsAct
import com.localwallet.wallet.domain.action.exchange.ExchangeAct
import com.localwallet.wallet.domain.action.settings.BaseCurrencyAct
import com.localwallet.wallet.domain.pure.exchange.ExchangeData
import com.localwallet.wallet.domain.pure.transaction.isBalanceAdjustment
import com.localwallet.wallet.domain.pure.transaction.trnCurrency
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

/** Income or an expense in the base currency. */
data class LedgerRow(
    val date: LocalDate,
    val amount: Double,
    val isExpense: Boolean,
    val categoryId: UUID?,
    val accountId: UUID,
)

/**
 * Loads what budgets, alerts and "safe to spend" are worked out from, so they
 * agree with each other: transfers and balance adjustments never count.
 */
class Ledger @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val accountsAct: AccountsAct,
    private val exchangeAct: ExchangeAct,
    private val baseCurrencyAct: BaseCurrencyAct,
    private val sharedPrefs: SharedPrefs,
    private val timeProvider: TimeProvider,
    private val timeConverter: TimeConverter,
) {
    val today: LocalDate get() = timeProvider.localDateNow()

    // From storage, not memory: workers and widgets run without the app.
    val months: FinancialMonth
        get() = FinancialMonth(sharedPrefs.getInt(SharedPrefs.START_DATE_OF_MONTH, 1))

    suspend fun currency(): String = baseCurrencyAct(Unit)

    /** What happened from [from] up to but not including [until]. */
    suspend fun settled(from: LocalDate, until: LocalDate): List<LedgerRow> =
        transactionRepository.findAllBetween(from.start(), until.lastInstantBefore()).toRows()

    /** Planned but not paid yet, overdue included, due before [until]. */
    suspend fun unpaid(until: LocalDate): List<LedgerRow> = transactionRepository
        .findAllDueToBetween(LocalDate.ofEpochDay(0).start(), until.lastInstantBefore())
        .filterNot { it.settled }
        .toRows()

    private suspend fun List<Transaction>.toRows(): List<LedgerRow> {
        val accounts = accountsAct(Unit)
        val base = currency()
        val rates = mutableMapOf<String?, BigDecimal?>()
        return mapNotNull { trn ->
            if (trn is Transfer || trn.isBalanceAdjustment()) return@mapNotNull null
            val currency = trnCurrency(trn, accounts, base)
            // One lookup per currency instead of one per transaction.
            val rate = rates.getOrPut(currency.orNull()) {
                exchangeAct(
                    ExchangeAct.Input(ExchangeData(baseCurrency = base, fromCurrency = currency), BigDecimal.ONE)
                ).orNull()
            } ?: return@mapNotNull null
            LedgerRow(
                date = with(timeConverter) { trn.time.toLocalDate() },
                amount = trn.getValue().multiply(rate).toDouble(),
                isExpense = when (trn) {
                    is Expense -> true
                    is Income -> false
                    is Transfer -> return@mapNotNull null
                },
                categoryId = trn.category?.value,
                accountId = trn.getAccountId(),
            )
        }
    }

    private fun LocalDate.start(): Instant = with(timeConverter) { atStartOfDay().toUTC() }

    private fun LocalDate.lastInstantBefore(): Instant = start().minusMillis(1)
}
