package com.localwallet.legacy.money

import com.localwallet.data.repository.CategoryRepository
import com.localwallet.data.model.parentIn
import java.util.UUID
import com.localwallet.domain.time.FinancialMonth
import com.localwallet.legacy.datamodel.Budget
import com.localwallet.wallet.domain.action.budget.BudgetsAct
import java.time.LocalDate
import javax.inject.Inject

data class BudgetProgress(
    val budget: Budget,
    val spent: Double,
    /** Unspent money from earlier periods. */
    val carried: Double,
    /** First day of the current period. */
    val start: LocalDate,
    /** First day of the next period. */
    val end: LocalDate,
) {
    val available: Double get() = budget.amount + carried
    val used: Double get() = if (available > 0) spent / available else 0.0

    /** Starts over with the month, as most budgets do. */
    val isMonthly: Boolean get() = budget.periodDays == null

    /** Covers everything, not just some categories or accounts. */
    val isTotal: Boolean
        get() = budget.categoryIdsSerialized.isNullOrBlank() && budget.accountIdsSerialized.isNullOrBlank()
}

object BudgetCalculator {
    /** [parents] leads from a subcategory to its main category, whose budgets include it. */
    fun calculate(
        budget: Budget,
        rows: List<LedgerRow>,
        today: LocalDate,
        months: FinancialMonth,
        parents: Map<UUID, UUID> = emptyMap(),
    ): BudgetProgress {
        val periods = BudgetPeriods(budget, months)
        val categories = budget.categoryIdsSerialized.ids { budget.parseCategoryIds() }
        val accounts = budget.accountIdsSerialized.ids { budget.parseAccountIds() }
        val counted = rows.filter {
            it.isExpense &&
                (categories.isEmpty() || it.categoryId in categories || parents[it.categoryId] in categories) &&
                (accounts.isEmpty() || it.accountId in accounts)
        }
        fun spentIn(start: LocalDate): Double {
            val end = periods.next(start)
            return counted.filter { it.date >= start && it.date < end }.sumOf { it.amount }
        }

        val current = periods.startOf(today)
        // Only money that was left over moves on. A period that went over
        // uses up what was carried into it, but doesn't start the next in debt.
        val carried = budget.rolloverFrom?.let { from ->
            generateSequence(periods.startOf(from), periods::next)
                .takeWhile { it < current }
                .fold(0.0) { left, period -> maxOf(0.0, left + budget.amount - spentIn(period)) }
        } ?: 0.0
        return BudgetProgress(
            budget = budget,
            spent = spentIn(current),
            carried = carried,
            start = current,
            end = periods.next(current),
        )
    }

    // Parsing an empty list logs an error for what is a normal value.
    private fun <T> String?.ids(parse: () -> List<T>): Set<T> =
        if (isNullOrBlank()) emptySet() else parse().toSet()
}

/** How the budgets are doing in their current period. */
class BudgetProgressUseCase @Inject constructor(
    private val budgetsAct: BudgetsAct,
    private val ledger: Ledger,
    private val categoryRepository: CategoryRepository,
) {
    suspend operator fun invoke(): List<BudgetProgress> {
        val budgets = budgetsAct(Unit)
        if (budgets.isEmpty()) return emptyList()
        val today = ledger.today
        val months = ledger.months
        val rows = ledger.settled(
            from = budgets.minOf { BudgetPeriods(it, months).startOf(minOf(it.rolloverFrom ?: today, today)) },
            until = budgets.maxOf { budget ->
                BudgetPeriods(budget, months).run { next(startOf(today)) }
            },
        )
        val categories = categoryRepository.findAll()
        val parents = categories.mapNotNull { category ->
            category.parentIn(categories)?.let { category.id.value to it.id.value }
        }.toMap()
        return budgets.map { BudgetCalculator.calculate(it, rows, today, months, parents) }
    }
}
