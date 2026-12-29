package com.localwallet.legacy.money

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/** What can still be spent today without running out before the month ends. */
data class SafeToSpend(
    /** Never negative: 0 once today's share is used up. */
    val today: Double,
    /** For the rest of the month, bills already taken off. Negative when it won't be enough. */
    val leftThisMonth: Double,
    val bills: Double,
    /** Today included. */
    val daysLeft: Int,
)

object SafeToSpendCalculator {
    /**
     * Today's share is worked out from what was left this morning, so buying
     * something takes its full price off today and not a small part of it off
     * every remaining day.
     *
     * [money] is this month's total budget or income, [spent] includes
     * [spentToday], and [bills] are planned payments that still have to go out.
     */
    fun calculate(
        money: Double,
        spent: Double,
        spentToday: Double,
        bills: Double,
        daysLeft: Int,
    ): SafeToSpend? {
        if (money <= 0.0 || daysLeft < 1) return null
        val left = money - spent - bills
        val share = (left + spentToday) / daysLeft
        return SafeToSpend(
            // Never more than there is: spending ahead of plan shrinks both.
            today = (share - spentToday).coerceAtLeast(0.0),
            leftThisMonth = left,
            bills = bills,
            daysLeft = daysLeft,
        )
    }
}

/**
 * Based on the monthly budget for everything if there is one, and on this month's
 * income otherwise. Null without either: any number would be made up.
 */
class SafeToSpendUseCase @Inject constructor(
    private val ledger: Ledger,
    private val budgetProgress: BudgetProgressUseCase,
) {
    suspend operator fun invoke(): SafeToSpend? {
        val today = ledger.today
        val months = ledger.months
        val start = months.startOf(today)
        val end = months.shift(start, 1)
        val settled = ledger.settled(from = start, until = end)
        val (bills, plannedIncome) = ledger.unpaid(until = end).partition { it.isExpense }
        val (expenses, income) = settled.partition { it.isExpense }

        val budget = budgetProgress().filter { it.isTotal && it.isMonthly }.maxOfOrNull { it.available }
        return SafeToSpendCalculator.calculate(
            money = budget ?: (income + plannedIncome.dueFrom(today)).sumOf { it.amount },
            spent = expenses.sumOf { it.amount },
            spentToday = expenses.filter { it.date == today }.sumOf { it.amount },
            bills = bills.sumOf { it.amount },
            daysLeft = ChronoUnit.DAYS.between(today, end).toInt(),
        )
    }

    /** Income that is overdue may never come, so it isn't money to spend. */
    private fun List<LedgerRow>.dueFrom(today: LocalDate) = filter { it.date >= today }
}
