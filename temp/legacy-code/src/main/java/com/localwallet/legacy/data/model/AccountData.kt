package com.localwallet.legacy.data.model

import com.localwallet.legacy.money.CreditCardStatus
import androidx.compose.runtime.Immutable
import com.localwallet.data.model.Account
import com.localwallet.wallet.domain.data.Reorderable

@Immutable
data class AccountData(
    val account: Account,
    val balance: Double,
    val balanceBaseCurrency: Double?,
    val monthlyExpenses: Double,
    val monthlyIncome: Double,
    /** Null unless the account is a credit card. */
    val card: CreditCardStatus? = null
) : Reorderable {
    override fun getItemOrderNum() = account.orderNum

    override fun withNewOrderNum(newOrderNum: Double) = this.copy(
        account = account.copy(
            orderNum = newOrderNum
        )
    )
}
