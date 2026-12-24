package com.localwallet.planned.list

import com.localwallet.data.model.Category
import com.localwallet.legacy.datamodel.Account
import com.localwallet.legacy.datamodel.PlannedPaymentRule
import kotlinx.collections.immutable.ImmutableList
import javax.annotation.concurrent.Immutable

@Immutable
data class PlannedPaymentsScreenState(
    val currency: String,
    val categories: ImmutableList<Category>,
    val accounts: ImmutableList<Account>,
    val oneTimePlannedPayment: ImmutableList<PlannedPaymentRule>,
    val oneTimeIncome: Double,
    val oneTimeExpenses: Double,
    val recurringPlannedPayment: ImmutableList<PlannedPaymentRule>,
    val recurringIncome: Double,
    val recurringExpenses: Double,
    /** Recurring expenses normalized to an equivalent monthly / yearly cost. */
    val subscriptionsMonthlyTotal: Double,
    val subscriptionsYearlyTotal: Double,
    val subscriptionsCount: Int,
    val isOneTimePaymentsExpanded: Boolean,
    val isRecurringPaymentsExpanded: Boolean
)
