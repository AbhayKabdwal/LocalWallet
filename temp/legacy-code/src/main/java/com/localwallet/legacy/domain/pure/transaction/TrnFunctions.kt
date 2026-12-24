package com.localwallet.wallet.domain.pure.transaction

import arrow.core.Option
import arrow.core.toOption
import com.localwallet.base.model.TransactionType
import com.localwallet.base.time.convertToLocal
import com.localwallet.data.model.Expense
import com.localwallet.data.model.Income
import com.localwallet.data.model.Transaction
import com.localwallet.data.model.Transfer
import com.localwallet.data.temp.migration.getAccountId

import com.localwallet.frp.Pure
import com.localwallet.legacy.datamodel.Account
import com.localwallet.wallet.domain.pure.account.accountCurrency
import java.time.LocalDate

@Pure
fun expenses(transactions: List<Transaction>): List<Transaction> {
    return transactions.filterIsInstance<Expense>()
}

@Pure
fun incomes(transactions: List<Transaction>): List<Transaction> {
    return transactions.filterIsInstance<Income>()
}

@Pure
fun transfers(transactions: List<Transaction>): List<Transaction> {
    return transactions.filterIsInstance<Transfer>()
}

@Pure
fun isUpcoming(transaction: Transaction, dateNow: LocalDate): Boolean {
    val dueDate = transaction.time.convertToLocal().toLocalDate() ?: return false
    return dateNow.isBefore(dueDate) || dateNow.isEqual(dueDate)
}

@Pure
fun isOverdue(transaction: Transaction, dateNow: LocalDate): Boolean {
    val dueDate = transaction.time.convertToLocal().toLocalDate() ?: return false
    return dateNow.isAfter(dueDate)
}

@Pure
fun trnCurrency(
    transaction: Transaction,
    accounts: List<Account>,
    baseCurrency: String
): Option<String> {
    // [accounts] is often only the accounts a filter kept. The transaction knows
    // its own currency, so an account missing from that list must not turn, say,
    // dollars into the base currency one for one.
    val account = accounts.find {
        it.id == transaction.getAccountId()
    } ?: return transaction.getCurrency().toOption()
    return accountCurrency(account, baseCurrency).toOption()
}

private fun Transaction.getCurrency(): String = when (this) {
    is Expense -> value.asset.code
    is Income -> value.asset.code
    is Transfer -> fromValue.asset.code
}

@Deprecated("Uses legacy Transaction")
object LegacyTrnFunctions {
    @Pure
    fun expenses(transactions: List<com.localwallet.base.legacy.Transaction>): List<com.localwallet.base.legacy.Transaction> {
        return transactions.filter { it.type == TransactionType.EXPENSE }
    }

    @Pure
    fun incomes(transactions: List<com.localwallet.base.legacy.Transaction>): List<com.localwallet.base.legacy.Transaction> {
        return transactions.filter { it.type == TransactionType.INCOME }
    }

    @Pure
    fun trnCurrency(
        transaction: com.localwallet.base.legacy.Transaction,
        accounts: List<Account>,
        baseCurrency: String
    ): Option<String> {
        val account = accounts.find { it.id == transaction.accountId }
            ?: return baseCurrency.toOption()
        return accountCurrency(account, baseCurrency).toOption()
    }
}
