package com.localwallet.budgets.model

import androidx.compose.runtime.Immutable
import com.localwallet.legacy.datamodel.Budget
import com.localwallet.wallet.domain.data.Reorderable

@Immutable
data class DisplayBudget(
    val budget: Budget,
    val spentAmount: Double,
    val carried: Double = 0.0,
) : Reorderable {
    val available: Double get() = budget.amount + carried

    override fun getItemOrderNum(): Double {
        return budget.orderId
    }

    override fun withNewOrderNum(newOrderNum: Double): Reorderable {
        return this.copy(
            budget = budget.copy(
                orderId = newOrderNum
            )
        )
    }
}
