package com.localwallet.planned.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.localwallet.base.model.TransactionType
import com.localwallet.data.db.dao.read.SettingsDao
import com.localwallet.data.model.IntervalType
import com.localwallet.ui.ComposeViewModel
import com.localwallet.data.model.Category
import com.localwallet.data.repository.CategoryRepository
import com.localwallet.legacy.datamodel.Account
import com.localwallet.legacy.datamodel.PlannedPaymentRule
import com.localwallet.legacy.utils.ioThread
import com.localwallet.wallet.domain.action.account.AccountsAct
import com.localwallet.wallet.domain.deprecated.logic.PlannedPaymentsLogic
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import javax.inject.Inject

@Stable
@HiltViewModel
class PlannedPaymentsViewModel @Inject constructor(
    private val settingsDao: SettingsDao,
    private val plannedPaymentsLogic: PlannedPaymentsLogic,
    private val categoriesRepository: CategoryRepository,
    private val accountsAct: AccountsAct
) : ComposeViewModel<PlannedPaymentsScreenState, PlannedPaymentsScreenEvent>() {

    companion object {
        private const val AVG_DAYS_IN_MONTH = 30.436875
        private const val DAYS_IN_WEEK = 7
        private const val MONTHS_IN_YEAR = 12
    }

    private var currency by mutableStateOf("")
    private var categories by mutableStateOf<ImmutableList<Category>>(persistentListOf())
    private var accounts by mutableStateOf<ImmutableList<Account>>(persistentListOf())
    private var oneTimePlannedPayment by
        mutableStateOf<ImmutableList<PlannedPaymentRule>>(persistentListOf())
    private var recurringPlannedPayment by
        mutableStateOf<ImmutableList<PlannedPaymentRule>>(persistentListOf())
    private var oneTimeIncome by mutableDoubleStateOf(0.0)
    private var oneTimeExpenses by mutableDoubleStateOf(0.0)
    private var recurringIncome by mutableDoubleStateOf(0.0)
    private var recurringExpenses by mutableDoubleStateOf(0.0)
    private var subscriptionsMonthlyTotal by mutableDoubleStateOf(0.0)
    private var subscriptionsYearlyTotal by mutableDoubleStateOf(0.0)
    private var subscriptionsCount by mutableIntStateOf(0)
    private var isOneTimePaymentsExpanded by mutableStateOf(true)
    private var isRecurringPaymentsExpanded by mutableStateOf(true)

    @Composable
    override fun uiState(): PlannedPaymentsScreenState {
        LaunchedEffect(Unit) {
            start()
        }

        return PlannedPaymentsScreenState(
            currency = getCurrency(),
            categories = getCategories(),
            accounts = getAccounts(),
            oneTimeIncome = getOneTimeIncome(),
            oneTimeExpenses = getOneTimeExpenses(),
            recurringExpenses = getRecurringExpenses(),
            recurringIncome = getRecurringIncome(),
            subscriptionsMonthlyTotal = subscriptionsMonthlyTotal,
            subscriptionsYearlyTotal = subscriptionsYearlyTotal,
            subscriptionsCount = subscriptionsCount,
            recurringPlannedPayment = getRecurringPlannedPayment(),
            oneTimePlannedPayment = getOneTimePlannedPayment(),
            isOneTimePaymentsExpanded = getOneTimePaymentsExpanded(),
            isRecurringPaymentsExpanded = getRecurringPaymentsExpanded()
        )
    }

    @Composable
    private fun getCurrency(): String {
        return currency
    }

    @Composable
    private fun getCategories(): ImmutableList<Category> {
        return categories
    }

    @Composable
    private fun getAccounts(): ImmutableList<Account> {
        return accounts
    }

    @Composable
    private fun getOneTimePlannedPayment(): ImmutableList<PlannedPaymentRule> {
        return oneTimePlannedPayment
    }

    @Composable
    private fun getRecurringPlannedPayment(): ImmutableList<PlannedPaymentRule> {
        return recurringPlannedPayment
    }

    @Composable
    private fun getOneTimeExpenses(): Double {
        return oneTimeExpenses
    }

    @Composable
    private fun getOneTimeIncome(): Double {
        return oneTimeIncome
    }

    @Composable
    private fun getRecurringExpenses(): Double {
        return recurringExpenses
    }

    @Composable
    private fun getRecurringIncome(): Double {
        return recurringIncome
    }

    @Composable
    private fun getRecurringPaymentsExpanded(): Boolean {
        return isRecurringPaymentsExpanded
    }

    @Composable
    private fun getOneTimePaymentsExpanded(): Boolean {
        return isOneTimePaymentsExpanded
    }

    override fun onEvent(event: PlannedPaymentsScreenEvent) {
        when (event) {
            is PlannedPaymentsScreenEvent.OnOneTimePaymentsExpanded -> {
                isOneTimePaymentsExpanded = event.isExpanded
            }
            is PlannedPaymentsScreenEvent.OnRecurringPaymentsExpanded -> {
                isRecurringPaymentsExpanded = event.isExpanded
            }
        }
    }

    private fun start() {
        viewModelScope.launch {
            val settings = ioThread { settingsDao.findFirst() }
            currency = settings.currency

            categories = categoriesRepository.findAll().toImmutableList()
            accounts = accountsAct(Unit)

            oneTimePlannedPayment =
                ioThread { plannedPaymentsLogic.oneTime() }.toImmutableList()
            oneTimeIncome = ioThread { plannedPaymentsLogic.oneTimeIncome() }
            oneTimeExpenses = ioThread { plannedPaymentsLogic.oneTimeExpenses() }

            val recurring = ioThread { plannedPaymentsLogic.recurring() }
            recurringPlannedPayment = recurring.toImmutableList()
            recurringIncome = ioThread { plannedPaymentsLogic.recurringIncome() }
            recurringExpenses = ioThread { plannedPaymentsLogic.recurringExpenses() }

            // "Subscriptions" = recurring EXPENSE rules, normalized to a monthly
            // cost so weekly/yearly bills are comparable at a glance.
            val subscriptionRules = recurring.filter {
                it.type == TransactionType.EXPENSE && !with(plannedPaymentsLogic) { it.isOver() }
            }
            subscriptionsCount = subscriptionRules.size
            subscriptionsMonthlyTotal = subscriptionRules.sumOf { it.monthlyCost() }
            subscriptionsYearlyTotal = subscriptionsMonthlyTotal * MONTHS_IN_YEAR
        }
    }

    /** Normalizes a recurring rule's amount to an equivalent monthly cost. */
    private fun PlannedPaymentRule.monthlyCost(): Double {
        val n = intervalN?.takeIf { it > 0 } ?: return amount
        return when (intervalType) {
            IntervalType.DAY -> amount * AVG_DAYS_IN_MONTH / n
            IntervalType.WEEK -> amount * (AVG_DAYS_IN_MONTH / DAYS_IN_WEEK) / n
            IntervalType.MONTH -> amount / n
            IntervalType.YEAR -> amount / (MONTHS_IN_YEAR * n)
            null -> amount
        }
    }
}
