package com.localwallet.data.temp.migration

import com.localwallet.base.model.TransactionType
import com.localwallet.data.model.Expense
import com.localwallet.data.model.Income
import com.localwallet.data.model.Transaction
import com.localwallet.data.model.Transfer
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

fun Transaction.getValue(): BigDecimal = when (this) {
    is Expense -> value.amount.value.toBigDecimal()
    is Income -> value.amount.value.toBigDecimal()
    is Transfer -> fromValue.amount.value.toBigDecimal()
}

fun Transaction.getAccountId(): UUID = when (this) {
    is Expense -> account.value
    is Income -> account.value
    is Transfer -> fromAccount.value
}

fun Transaction.getTransactionType(): TransactionType = when (this) {
    is Expense -> TransactionType.EXPENSE
    is Income -> TransactionType.INCOME
    is Transfer -> TransactionType.TRANSFER
}

fun Transaction.settleNow(): Transaction {
    val timeNow = Instant.now()
    // Remember which occurrence this paid, as the single-payment path does.
    val paid = metadata.copy(paidForDateTime = metadata.paidForDateTime ?: time)
    return when (this) {
        is Income -> this.copy(
            settled = true,
            time = timeNow,
            metadata = paid,
        )

        is Expense -> this.copy(
            settled = true,
            time = timeNow,
            metadata = paid,
        )

        is Transfer -> this.copy(
            settled = true,
            time = timeNow,
            metadata = paid,
        )
    }
}