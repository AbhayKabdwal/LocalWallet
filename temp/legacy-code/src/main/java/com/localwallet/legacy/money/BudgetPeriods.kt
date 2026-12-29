package com.localwallet.legacy.money

import com.localwallet.domain.time.FinancialMonth
import com.localwallet.legacy.datamodel.Budget
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** When a budget starts over: with the user's month, or every so many days. */
class BudgetPeriods(budget: Budget, private val months: FinancialMonth) {
    private val days: Long? = budget.periodDays?.takeIf { it > 0 }?.toLong()

    // Any Monday does when it is missing; what matters is that it never moves.
    private val anchor: LocalDate = budget.periodStart ?: LocalDate.of(2024, 1, 1)

    /** First day of the period [date] falls in. */
    fun startOf(date: LocalDate): LocalDate {
        val length = days ?: return months.startOf(date)
        return anchor.plusDays(Math.floorDiv(ChronoUnit.DAYS.between(anchor, date), length) * length)
    }

    /** First day of the period after the one starting on [start]. */
    fun next(start: LocalDate): LocalDate = days?.let(start::plusDays) ?: months.shift(start, 1)
}
