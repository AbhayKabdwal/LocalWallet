package com.localwallet.domain.time

import java.time.LocalDate
import java.time.YearMonth

/**
 * Month arithmetic that respects the user's "start of month" day.
 *
 * With a start day of 25, "June" runs from June 25 to July 24. In months that
 * are too short for the start day, the period starts on their last day.
 */
class FinancialMonth(private val startDay: Int) {

    /** First day of the period [date] falls in. */
    fun startOf(date: LocalDate): LocalDate {
        val start = startIn(YearMonth.from(date))
        return if (date < start) startIn(YearMonth.from(date).minusMonths(1)) else start
    }

    /** First day of the period [months] after the one starting on [start]. */
    fun shift(start: LocalDate, months: Long): LocalDate =
        startIn(YearMonth.from(start).plusMonths(months))

    private fun startIn(month: YearMonth): LocalDate =
        month.atDay(startDay.coerceIn(1, month.lengthOfMonth()))
}
