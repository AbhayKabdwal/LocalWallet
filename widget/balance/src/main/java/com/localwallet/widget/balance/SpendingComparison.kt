package com.localwallet.widget.balance

import com.localwallet.domain.time.FinancialMonth
import java.time.LocalDate

/** The two stretches of days the widget compares; both ends are included. */
data class SpendingPeriods(
    val monthStart: LocalDate,
    val today: LocalDate,
    val previousStart: LocalDate,
    val previousEnd: LocalDate,
) {
    companion object {
        /**
         * This month so far against the same number of days last month. When
         * last month was shorter, all of it.
         */
        fun of(today: LocalDate, months: FinancialMonth): SpendingPeriods {
            val start = months.startOf(today)
            val previousStart = months.shift(start, -1)
            val sameDay = previousStart.plusDays(today.toEpochDay() - start.toEpochDay())
            return SpendingPeriods(
                monthStart = start,
                today = today,
                previousStart = previousStart,
                previousEnd = minOf(sameDay, start.minusDays(1)),
            )
        }
    }
}
