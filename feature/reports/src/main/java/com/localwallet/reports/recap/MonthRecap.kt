package com.localwallet.reports.recap

import androidx.compose.runtime.Immutable
import com.localwallet.domain.time.FinancialMonth
import com.localwallet.reports.analysis.CategoryTrend
import com.localwallet.reports.analysis.MerchantSpend
import com.localwallet.reports.analysis.SpendRow
import com.localwallet.reports.analysis.SpendingTrendsCalculator
import com.localwallet.reports.analysis.TopMerchantsCalculator
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Immutable
data class MonthRecap(
    val start: LocalDate,
    val lastDay: LocalDate,
    val spent: Double,
    val income: Double,
    /** Null when the wallet doesn't go back that far. */
    val spentBefore: Double?,
    val biggestChange: CategoryTrend?,
    val topShop: MerchantSpend?,
    val largestExpense: SpendRow?,
) {
    val kept: Double get() = income - spent
}

object MonthRecapCalculator {
    /** The completed months there is something to say about, oldest first. */
    fun months(rows: List<SpendRow>, today: LocalDate, months: FinancialMonth): List<LocalDate> {
        val first = rows.minOfOrNull { it.date } ?: return emptyList()
        val current = months.startOf(today)
        return generateSequence(months.startOf(first)) { months.shift(it, 1) }
            .takeWhile { it < current }
            .toList()
    }

    fun calculate(rows: List<SpendRow>, start: LocalDate, months: FinancialMonth): MonthRecap {
        val end = months.shift(start, 1)
        val previousStart = months.shift(start, -1)
        val current = rows.filter { it.date >= start && it.date < end }
        val previous = rows.filter { it.date >= previousStart && it.date < start }
        val expenses = current.filter { it.isExpense }
        // The first month may have begun halfway, which would make any
        // comparison with it look like a jump in spending.
        val comparable = rows.any { it.date <= previousStart.plusDays(FIRST_DAYS) }

        return MonthRecap(
            start = start,
            lastDay = end.minusDays(1),
            spent = expenses.sumOf { it.amount },
            income = current.filterNot { it.isExpense }.sumOf { it.amount },
            spentBefore = if (comparable) previous.filter { it.isExpense }.sumOf { it.amount } else null,
            biggestChange = if (comparable) {
                SpendingTrendsCalculator.calculate(
                    current = current,
                    previous = previous,
                    windowDays = ChronoUnit.DAYS.between(start, end).toInt(),
                ).movers.firstOrNull()
            } else {
                null
            },
            topShop = TopMerchantsCalculator.calculate(current).firstOrNull(),
            largestExpense = expenses.maxByOrNull { it.amount },
        )
    }

    private const val FIRST_DAYS = 6L
}
