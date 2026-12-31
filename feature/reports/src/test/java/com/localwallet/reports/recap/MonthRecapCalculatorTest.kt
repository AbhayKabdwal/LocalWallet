package com.localwallet.reports.recap

import io.kotest.matchers.doubles.plusOrMinus
import com.localwallet.domain.time.FinancialMonth
import com.localwallet.reports.analysis.SpendRow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.LocalDate

class MonthRecapCalculatorTest {
    private val months = FinancialMonth(1)
    private fun day(text: String) = LocalDate.parse(text)

    private fun spend(date: String, amount: Double, category: String, title: String? = null) =
        SpendRow(amount, isExpense = true, categoryName = category, title = title, date = day(date))

    private fun income(date: String, amount: Double) =
        SpendRow(amount, isExpense = false, categoryName = null, title = "Salary", date = day(date))

    private val rows = listOf(
        spend("2026-10-01", 500.0, "Rent"),
        spend("2026-10-09", 100.0, "Food", "Lidl"),
        spend("2026-11-01", 500.0, "Rent"),
        spend("2026-11-05", 120.0, "Food", "Lidl"),
        spend("2026-11-09", 60.0, "Food", "lidl "),
        spend("2026-11-20", 20.0, "Fun", "Cinema"),
        income("2026-11-28", 1000.0),
        spend("2026-12-02", 999.0, "Food"),
    )

    @Test
    fun `says what a month was like`() {
        val recap = MonthRecapCalculator.calculate(rows, day("2026-11-01"), months)

        recap.spent shouldBe 700.0
        recap.spentBefore shouldBe 600.0
        recap.kept shouldBe 300.0
        recap.lastDay shouldBe day("2026-11-30")
        recap.biggestChange?.name shouldBe "Food"
        recap.topShop?.name shouldBe "Lidl"
        recap.topShop?.amount shouldBe 180.0
        recap.largestExpense?.amount shouldBe 500.0
    }

    @Test
    fun `shows where the money went, with the small ones together`() {
        val month = day("2026-11-01")
        val few = MonthRecapCalculator.calculate(rows, month, months, mapOf("Rent" to 7)).categories
        few.map { it.name } shouldContainExactly listOf("Rent", "Food", "Fun")
        few.sumOf { it.share } shouldBe (1.0 plusOrMinus 1e-9)
        few.first().color shouldBe 7

        val many = (1..8).map { spend("2026-11-03", it * 10.0, "C$it") } +
            SpendRow(200.0, isExpense = true, categoryName = null, title = null, date = month)
        val shown = MonthRecapCalculator.calculate(many, month, months).categories
        shown.map { it.kind } shouldContainExactly
            listOf(RecapCategory.Kind.Without) + List(4) { RecapCategory.Kind.Named } + RecapCategory.Kind.Rest
        shown.last().share shouldBe (100.0 / 560 plusOrMinus 1e-9)

        MonthRecapCalculator.calculate(emptyList(), month, months).categories.shouldBeEmpty()
    }

    @Test
    fun `only completed months`() {
        MonthRecapCalculator.months(rows, day("2026-12-24"), months) shouldContainExactly
            listOf(day("2026-10-01"), day("2026-11-01"))
        MonthRecapCalculator.months(rows.takeLast(1), day("2026-12-24"), months).shouldBeEmpty()
        MonthRecapCalculator.months(emptyList(), day("2026-12-24"), months).shouldBeEmpty()
    }

    @Test
    fun `doesn't compare with a month that began halfway`() {
        val late = rows.filter { it.date >= day("2026-10-09") }
        val recap = MonthRecapCalculator.calculate(late, day("2026-11-01"), months)

        recap.spentBefore.shouldBeNull()
        recap.biggestChange.shouldBeNull()
    }
}
