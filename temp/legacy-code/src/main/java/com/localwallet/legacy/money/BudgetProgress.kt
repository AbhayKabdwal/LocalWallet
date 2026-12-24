package com.localwallet.legacy.money

import com.localwallet.domain.time.FinancialMonth
import com.localwallet.legacy.datamodel.Budget
import com.localwallet.wallet.domain.action.budget.BudgetsAct
import java.time.LocalDate
import javax.inject.Inject

data class BudgetProgress(
    val budget: Budget,
    val spent: Double,
    /** Unspent money from earlier months. */
    val carried: Double,
) {
    val available: Double get() = budget.amount + carried
    val used: Double get() = if (available > 0) spent / available else 0.0

    /** Covers everything, not just some categories or accounts. */
    val isTotal: Boolean
        get() = budget.categoryIdsSerialized.isNullOrBlank() && budget.accountIdsSerialized.isNullOrBlank()
}

object BudgetCalculator {
    fun calculate(
        budget: Budget,
        rows: List<LedgerRow>,
        today: LocalDate,
        months: FinancialMonth,
    ): BudgetProgress {
        val categories = budget.categoryIdsSerialized.ids { budget.parseCategoryIds() }
        val accounts = budget.accountIdsSerialized.ids { budget.parseAccountIds() }
        val counted = rows.filter {
            it.isExpense &&
                (categories.isEmpty() || it.categoryId in categories) &&
                (accounts.isEmpty() || it.accountId in accounts)
        }
        fun spentIn(start: LocalDate): Double {
            val end = months.shift(start, 1)
            return counted.filter { it.date >= start && it.date < end }.sumOf { it.amount }
        }

        val current = months.startOf(today)
        // Only money that was left over moves on. A month that went over
        // uses up what was carried into it, but doesn't start the next in debt.
        val carried = budget.rolloverFrom?.let { from ->
            generateSequence(months.startOf(from)) { months.shift(it, 1) }
                .takeWhile { it < current }
                .fold(0.0) { left, month -> maxOf(0.0, left + budget.amount - spentIn(month)) }
        } ?: 0.0
        return BudgetProgress(budget = budget, spent = spentIn(current), carried = carried)
    }

    // Parsing an empty list logs an error for what is a normal value.
    private fun <T> String?.ids(parse: () -> List<T>): Set<T> =
        if (isNullOrBlank()) emptySet() else parse().toSet()
}

/** How this month's budgets are doing. */
class BudgetProgressUseCase @Inject constructor(
    private val budgetsAct: BudgetsAct,
    private val ledger: Ledger,
) {
    suspend operator fun invoke(): List<BudgetProgress> {
        val budgets = budgetsAct(Unit)
        if (budgets.isEmpty()) return emptyList()
        val today = ledger.today
        val months = ledger.months
        val earliest = budgets.mapNotNull { it.rolloverFrom }.plus(today).min()
        val rows = ledger.settled(
            from = months.startOf(earliest),
            until = months.shift(months.startOf(today), 1),
        )
        return budgets.map { BudgetCalculator.calculate(it, rows, today, months) }
    }
}
