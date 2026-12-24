package com.localwallet.reports.analysis

import com.localwallet.domain.time.FinancialMonth
import androidx.compose.runtime.Immutable
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Running total of this month's spending next to last month's. */
@Immutable
data class SpendingPace(
    /** One running total per day so far, today included. */
    val current: List<Double>,
    /** One running total per day of the whole previous month. */
    val previous: List<Double>,
    val daysInMonth: Int,
    /** Where the month is heading; null when there is too little to go on. */
    val projected: Double?,
) {
    val today: Int get() = current.size
    val spentSoFar: Double get() = current.lastOrNull() ?: 0.0
    val previousTotal: Double get() = previous.lastOrNull() ?: 0.0

    /** Last month's running total on the same day of the month. */
    val previousByNow: Double
        get() = previous.getOrNull(today.coerceAtMost(previous.size) - 1) ?: 0.0

    val hasAnything: Boolean get() = spentSoFar > 0.0 || previousTotal > 0.0
}

object SpendingPaceCalculator {
    private const val MONTHS_TO_LEARN_FROM = 3
    private const val MIN_DAYS_FOR_RUN_RATE = 7

    fun calculate(rows: List<SpendRow>, today: LocalDate, months: FinancialMonth): SpendingPace {
        val byDate = rows.filter { it.isExpense }
            .groupingBy { it.date }
            .fold(0.0) { sum, row -> sum + row.amount }

        fun runningTotals(from: LocalDate, untilExclusive: LocalDate): List<Double> {
            var total = 0.0
            return daysBetween(from, untilExclusive).map { day ->
                total += byDate[day] ?: 0.0
                total
            }
        }

        val start = months.startOf(today)
        val end = months.shift(start, 1)
        val current = runningTotals(start, today.plusDays(1))

        // What was still to come after this day in earlier months. Unlike a
        // plain daily average, this isn't thrown off by rent on the 1st.
        val firstDate = rows.minOfOrNull { it.date }
        val remainders = (1L..MONTHS_TO_LEARN_FROM).mapNotNull { back ->
            val from = months.shift(start, -back)
            if (firstDate == null || firstDate > from) return@mapNotNull null
            val totals = runningTotals(from, months.shift(from, 1))
            totals.last() - totals[current.size.coerceAtMost(totals.size) - 1]
        }
        val daysInMonth = ChronoUnit.DAYS.between(start, end).toInt()
        val spent = current.last()

        return SpendingPace(
            current = current,
            previous = runningTotals(months.shift(start, -1), start),
            daysInMonth = daysInMonth,
            projected = when {
                remainders.isNotEmpty() -> spent + remainders.average()
                current.size >= MIN_DAYS_FOR_RUN_RATE -> spent / current.size * daysInMonth
                else -> null
            },
        )
    }

    private fun daysBetween(from: LocalDate, untilExclusive: LocalDate): List<LocalDate> =
        generateSequence(from) { it.plusDays(1) }.takeWhile { it < untilExclusive }.toList()
}
