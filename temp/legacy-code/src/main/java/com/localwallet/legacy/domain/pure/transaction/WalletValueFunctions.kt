package com.localwallet.wallet.domain.pure.transaction

import com.localwallet.wallet.domain.pure.util.orZero
import com.localwallet.wallet.domain.pure.exchange.ExchangeData
import arrow.core.toOption
import com.localwallet.base.model.TransactionType
import com.localwallet.data.model.Expense
import com.localwallet.data.model.Income
import com.localwallet.data.model.Transaction
import com.localwallet.data.model.Transfer
import com.localwallet.data.temp.migration.getAccountId
import com.localwallet.frp.SideEffect
import com.localwallet.legacy.datamodel.Account
import com.localwallet.wallet.domain.pure.exchange.ExchangeEffect
import com.localwallet.wallet.domain.pure.exchange.LegacyExchangeTrns
import com.localwallet.wallet.domain.pure.exchange.exchangeInBaseCurrency
import java.math.BigDecimal

object WalletValueFunctions {
    data class Argument(
        val accounts: List<Account>,
        val baseCurrency: String,

        @SideEffect
        val exchange: ExchangeEffect
    )

    suspend fun income(
        transaction: Transaction,
        arg: Argument
    ): BigDecimal = with(transaction) {
        when {
            this is Income && !isBalanceAdjustment() -> exchangeInBaseCurrency(
                transaction = this,
                accounts = arg.accounts,
                baseCurrency = arg.baseCurrency,
                exchange = arg.exchange
            )

            else -> BigDecimal.ZERO
        }
    }

    suspend fun transferIncome(
        transaction: Transaction,
        arg: Argument
    ): BigDecimal = with(transaction) {
        val condition = arg.accounts.any { it.id == (this as? Transfer)?.toAccount?.value }
        if (!condition) {
            return BigDecimal.ZERO
        }

        when (this) {
            // What arrived, in the receiving account's currency - not what left
            // the sending account, which can be a different amount and currency.
            is Transfer -> arg.exchange(
                ExchangeData(
                    baseCurrency = arg.baseCurrency,
                    fromCurrency = toValue.asset.code.toOption(),
                ),
                toValue.amount.value.toBigDecimal(),
            ).orZero()

            else -> BigDecimal.ZERO
        }
    }

    suspend fun expense(
        transaction: Transaction,
        arg: Argument
    ): BigDecimal = with(transaction) {
        when {
            this is Expense && !isBalanceAdjustment() -> exchangeInBaseCurrency(
                transaction = this,
                accounts = arg.accounts,
                baseCurrency = arg.baseCurrency,
                exchange = arg.exchange
            )

            else -> BigDecimal.ZERO
        }
    }

    suspend fun transferExpenses(
        transaction: Transaction,
        arg: Argument
    ): BigDecimal = with(transaction) {
        val condition = arg.accounts.any { it.id == this.getAccountId() }
        if (!condition) {
            return BigDecimal.ZERO
        }
        when (this) {
            is Transfer -> exchangeInBaseCurrency(
                transaction = this,
                accounts = arg.accounts,
                baseCurrency = arg.baseCurrency,
                exchange = arg.exchange
            )

            else -> BigDecimal.ZERO
        }
    }
}

@Deprecated("Uses legacy Transaction")
object WalletValueFunctionsLegacy {
    data class Argument(
        val accounts: List<Account>,
        val baseCurrency: String,

        @SideEffect
        val exchange: ExchangeEffect
    )

    suspend fun income(
        transaction: com.localwallet.base.legacy.Transaction,
        arg: Argument
    ): BigDecimal = with(transaction) {
        when {
            type == TransactionType.INCOME && !isBalanceAdjustment() ->
                LegacyExchangeTrns.exchangeInBaseCurrency(
                    transaction = this,
                    accounts = arg.accounts,
                    baseCurrency = arg.baseCurrency,
                    exchange = arg.exchange
                )

            else -> BigDecimal.ZERO
        }
    }

    suspend fun transferIncome(
        transaction: com.localwallet.base.legacy.Transaction,
        arg: Argument
    ): BigDecimal = with(transaction) {
        val condition = arg.accounts.any { it.id == this.toAccountId }
        when {
            type == TransactionType.TRANSFER && condition ->
                LegacyExchangeTrns.exchangeInBaseCurrency(
                    transaction = this.copy(
                        amount = this.toAmount,
                        accountId = this.toAccountId ?: this.accountId
                    ), // Do not remove copy()
                    accounts = arg.accounts,
                    baseCurrency = arg.baseCurrency,
                    exchange = arg.exchange
                )

            else -> BigDecimal.ZERO
        }
    }

    suspend fun expense(
        transaction: com.localwallet.base.legacy.Transaction,
        arg: Argument
    ): BigDecimal = with(transaction) {
        when {
            type == TransactionType.EXPENSE && !isBalanceAdjustment() ->
                LegacyExchangeTrns.exchangeInBaseCurrency(
                    transaction = this,
                    accounts = arg.accounts,
                    baseCurrency = arg.baseCurrency,
                    exchange = arg.exchange
                )

            else -> BigDecimal.ZERO
        }
    }

    suspend fun transferExpenses(
        transaction: com.localwallet.base.legacy.Transaction,
        arg: Argument
    ): BigDecimal = with(transaction) {
        val condition = arg.accounts.any { it.id == this.accountId }
        when {
            type == TransactionType.TRANSFER && condition -> LegacyExchangeTrns.exchangeInBaseCurrency(
                transaction = this,
                accounts = arg.accounts,
                baseCurrency = arg.baseCurrency,
                exchange = arg.exchange
            )

            else -> BigDecimal.ZERO
        }
    }
}
