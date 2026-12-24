package com.localwallet.reports.analysis

import com.localwallet.domain.time.FinancialMonth
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class OverviewCalculatorsTest {

    private fun day(text: String): LocalDate = LocalDate.parse(text)

    private fun expense(date: LocalDate, amount: Double, title: String? = null) = SpendRow(
        amount = amount,
        isExpense = true,
        categoryName = null,
        title = title,
        date = date,
    )

    private fun expense(date: String, amount: Double, title: String? = null) =
        expense(day(date), amount, title)

    // Financial month

    @Test
    fun `a custom start day puts early dates in the previous month`() {
        val months = FinancialMonth(startDay = 25)
        months.startOf(day("2024-06-24")) shouldBe day("2024-05-25")
        months.startOf(day("2024-06-25")) shouldBe day("2024-06-25")
    }

    @Test
    fun `short months start on their last day and don't shorten the next one`() {
        val months = FinancialMonth(startDay = 31)
        months.startOf(day("2024-02-29")) shouldBe day("2024-02-29")
        months.startOf(day("2024-02-28")) shouldBe day("2024-01-31")
        months.shift(day("2024-02-29"), 1) shouldBe day("2024-03-31")
    }

    // Pace

    @Test
    fun `pace compares the same day of the month`() {
        val pace = SpendingPaceCalculator.calculate(
            rows = listOf(
                expense("2024-05-01", 100.0),
                expense("2024-05-20", 300.0),
                expense("2024-06-02", 150.0),
            ),
            today = day("2024-06-10"),
            months = FinancialMonth(1),
        )
        pace.today shouldBe 10
        pace.spentSoFar shouldBe 150.0
        pace.previousByNow shouldBe 100.0
        pace.previousTotal shouldBe 400.0
        pace.previous shouldHaveSize 31
    }

    @Test
    fun `rent on the first is not projected across the whole month`() {
        val pace = SpendingPaceCalculator.calculate(
            rows = listOf("2024-04", "2024-05", "2024-06").flatMap {
                listOf(expense("$it-01", 1000.0), expense("$it-20", 200.0))
            }.filter { it.date <= day("2024-06-05") },
            today = day("2024-06-05"),
            months = FinancialMonth(1),
        )
        pace.projected shouldBe 1200.0
    }

    @Test
    fun `without a full month of history the projection waits a week`() {
        fun projectedOn(today: String) = SpendingPaceCalculator.calculate(
            rows = listOf(expense("2024-06-01", 70.0)),
            today = day(today),
            months = FinancialMonth(1),
        ).projected
        projectedOn("2024-06-06").shouldBeNull()
        projectedOn("2024-06-07") shouldBe 300.0
    }

    @Test
    fun `the 31st compares with the whole of a shorter month`() {
        val pace = SpendingPaceCalculator.calculate(
            rows = listOf(expense("2024-02-29", 50.0), expense("2024-03-31", 20.0)),
            today = day("2024-03-31"),
            months = FinancialMonth(1),
        )
        pace.previousByNow shouldBe 50.0
    }

    // Recurring

    private val monthly = listOf("2024-01-31", "2024-02-29", "2024-03-31", "2024-04-30")

    @Test
    fun `finds a monthly payment despite month lengths and reference numbers`() {
        val found = RecurringPaymentsCalculator.calculate(
            rows = monthly.mapIndexed { i, date -> expense(date, 9.99, "NETFLIX #8831$i") },
            today = day("2024-05-10"),
        ).single()
        found.cadence shouldBe Cadence.Monthly
        found.monthlyCost shouldBe 9.99
        found.nextExpected shouldBe day("2024-05-30")
        found.previousAmount.shouldBeNull()
    }

    @Test
    fun `reports a price rise`() {
        val rows = monthly.dropLast(1).map { expense(it, 10.0, "Gym") } + expense(monthly.last(), 12.0, "Gym")
        val found = RecurringPaymentsCalculator.calculate(rows, day("2024-05-10")).single()
        found.amount shouldBe 12.0
        found.previousAmount shouldBe 10.0
    }

    @Test
    fun `a cancelled subscription is dropped`() {
        RecurringPaymentsCalculator.calculate(
            rows = monthly.map { expense(it, 9.99, "Netflix") },
            today = day("2024-08-01"),
        ).shouldBeEmpty()
    }

    @Test
    fun `irregular shopping is not recurring`() {
        // Weekly, but never the same amount.
        val amounts = listOf(12.0, 80.0, 35.0, 140.0, 22.0)
        RecurringPaymentsCalculator.calculate(
            rows = amounts.mapIndexed { i, amount ->
                expense(day("2024-04-01").plusWeeks(i.toLong()), amount, "Groceries")
            },
            today = day("2024-05-01"),
        ).shouldBeEmpty()
    }

    // Merchants

    @Test
    fun `merchants are grouped across spellings and ranked`() {
        val top = TopMerchantsCalculator.calculate(
            listOf(
                expense("2024-05-01", 30.0, "Lidl"),
                expense("2024-05-02", 30.0, "LIDL"),
                expense("2024-05-03", 30.0, "Lidl"),
                expense("2024-05-04", 50.0, "Shell"),
                expense("2024-05-05", 60.0, title = null),
            ),
        )
        top.map { it.name } shouldBe listOf("Lidl", "Shell")
        top.first().payments shouldBe 3
        top.first().share shouldBe (0.45 plusOrMinus 1e-9)
    }

    // Calendar and weekdays

    @Test
    fun `shading separates ordinary days even next to rent`() {
        val rows = (1..8).map { expense(day("2024-05-01").plusDays(it.toLong()), it * 10.0) } +
            expense("2024-05-01", 5000.0)
        val daily = DailySpendingCalculator.calculate(rows, day("2024-05-20"))!!
        daily.level(day("2024-05-01")) shouldBe DailySpending.LEVELS
        daily.level(day("2024-05-02")) shouldBe 1
        daily.level(day("2024-05-06")) shouldBe 2
        daily.level(day("2024-05-19")) shouldBe 0
    }

    @Test
    fun `weekday averages count quiet weeks and skip recurring payments`() {
        // 2024-05-06 is a Monday.
        val start = day("2024-05-06")
        val rent = (0L..4L).map { expense(start.plusWeeks(it), 100.0, "Rent") }
        val saturday = listOf(expense(start.plusDays(5), 80.0, "Dinner"))
        val today = start.plusWeeks(4)
        val rows = rent + saturday
        val pattern = WeekdayPatternCalculator.calculate(
            rows = rows,
            recurring = RecurringPaymentsCalculator.calculate(rows, today),
            today = today,
        )!!
        pattern.weeks shouldBe 4
        pattern.mostExpensive shouldBe DayOfWeek.SATURDAY
        pattern.averages[DayOfWeek.SATURDAY] shouldBe 20.0
        pattern.averages[DayOfWeek.MONDAY] shouldBe 0.0
    }
}
