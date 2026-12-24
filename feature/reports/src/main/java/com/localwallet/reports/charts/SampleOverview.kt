package com.localwallet.reports.charts

import com.localwallet.domain.time.FinancialMonth
import com.localwallet.reports.analysis.DailySpendingCalculator
import com.localwallet.reports.analysis.RecurringPaymentsCalculator
import com.localwallet.reports.analysis.SpendRow
import com.localwallet.reports.analysis.SpendingPaceCalculator
import com.localwallet.reports.analysis.SpendingTrendsCalculator
import com.localwallet.reports.analysis.TopMerchantsCalculator
import com.localwallet.reports.analysis.WeekdayPatternCalculator
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import java.time.DayOfWeek
import java.time.LocalDate

/** For previews and screenshot tests: a few months of made-up but believable spending. */
@Suppress("MagicNumber")
internal fun sampleOverviewState(): OverviewState {
    val today = LocalDate.of(2024, 6, 18)
    val months = FinancialMonth(startDay = 1)
    val rows = sampleRows(today)
    val recurring = RecurringPaymentsCalculator.calculate(rows, today)
    return OverviewState(
        currency = "EUR",
        pace = SpendingPaceCalculator.calculate(rows, today, months),
        daily = DailySpendingCalculator.calculate(rows, today),
        weekdays = WeekdayPatternCalculator.calculate(rows, recurring, today),
        recurring = recurring.toImmutableList(),
        merchants = TopMerchantsCalculator.calculate(rows.filter { it.date > today.minusDays(90) })
            .toImmutableList(),
        trends = SpendingTrendsCalculator.calculate(
            current = rows.filter { it.date > today.minusDays(30) },
            previous = rows.filter { it.date <= today.minusDays(30) && it.date > today.minusDays(60) },
            windowDays = 30,
        ),
        months = persistentListOf(
            MonthPoint("Jan", 4200.0, 2100.0, 1800.0),
            MonthPoint("Feb", 4600.0, 2300.0, 1900.0),
            MonthPoint("Mar", 4100.0, 2000.0, 2500.0),
            MonthPoint("Apr", 5200.0, 3100.0, 2000.0),
            MonthPoint("May", 5000.0, 2400.0, 2600.0),
            MonthPoint("Jun", 6405.0, 3400.0, 2000.0),
        ),
    )
}

@Suppress("MagicNumber")
private fun sampleRows(today: LocalDate): List<SpendRow> {
    fun expense(date: LocalDate, amount: Double, title: String, category: String) = SpendRow(
        amount = amount,
        isExpense = true,
        categoryName = category,
        title = title,
        date = date,
    )

    val start = today.minusMonths(5).withDayOfMonth(1)
    return generateSequence(start) { it.plusDays(1) }.takeWhile { it <= today }.toList().flatMap { date ->
        val varied = date.toEpochDay() * 37 % 23
        listOfNotNull(
            expense(date, 850.0, "Rent", "Home").takeIf { date.dayOfMonth == 1 },
            expense(date, if (date.monthValue == 6) 13.99 else 11.99, "Netflix", "Fun")
                .takeIf { date.dayOfMonth == 12 },
            expense(date, 240.0, "Train tickets", "Travel").takeIf { date == today.minusDays(9) },
            expense(date, 32.0, "Gym", "Health").takeIf { date.dayOfMonth == 5 },
            expense(date, 28.0 + varied, "Lidl", "Groceries")
                .takeIf { date.dayOfWeek in setOf(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY) },
            expense(date, 35.0 + varied * 2, "Bistro 21", "Dining").takeIf { date.dayOfWeek == DayOfWeek.SATURDAY },
            expense(date, 4.5, "Corner Cafe", "Dining").takeIf { varied % 3 == 0L },
        )
    }
}
