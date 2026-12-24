package com.localwallet.reports.analysis

import java.time.LocalDate
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.doubles.shouldBeWithinPercentageOf
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.Test

class SpendingTrendsCalculatorTest {

    private fun expense(amount: Double, category: String? = null) = SpendRow(
        amount = amount,
        isExpense = true,
        categoryName = category,
        title = null,
        date = LocalDate.ofEpochDay(0),
    )

    private fun calc(current: List<SpendRow>, previous: List<SpendRow>) =
        SpendingTrendsCalculator.calculate(current, previous, windowDays = 30)

    @Test
    fun `overall change compares the two windows`() {
        val trends = calc(
            current = listOf(expense(1_200.0, "Dining")),
            previous = listOf(expense(1_000.0, "Dining")),
        )
        trends.increased.shouldBeTrue()
        trends.percentChange!!.shouldBeWithinPercentageOf(0.20, 0.001)
        trends.delta.shouldBeWithinPercentageOf(200.0, 0.001)
    }

    @Test
    fun `a category that moved beyond the noise threshold is a mover`() {
        val trends = calc(
            current = listOf(expense(1_200.0, "Dining")),
            previous = listOf(expense(1_000.0, "Dining")),
        )
        trends.movers.map { it.name }.shouldContainExactly("Dining")
        trends.movers.single().percentChange!!.shouldBeWithinPercentageOf(0.20, 0.001)
    }

    @Test
    fun `a tiny wobble is not reported as a trend`() {
        // Dining rose only 5%, below the 15% noise floor - listing it would
        // bury the signal under ordinary week-to-week variation.
        val trends = calc(
            current = listOf(expense(1_050.0, "Dining")),
            previous = listOf(expense(1_000.0, "Dining")),
        )
        trends.movers.shouldBe(emptyList())
    }

    @Test
    fun `a brand new category is called out as new`() {
        val trends = calc(
            current = listOf(expense(500.0, "Dining"), expense(400.0, "Travel")),
            previous = listOf(expense(500.0, "Dining")),
        )
        val travel = trends.movers.single { it.name == "Travel" }
        travel.isNew.shouldBeTrue()
        travel.percentChange.shouldBeNull()
    }

    @Test
    fun `a spike in a tiny category does not crowd out real movement`() {
        // Coffee doubled (2 -> 4) but is immaterial; Rent rose 20% on a big
        // base. Only Rent should surface.
        val trends = calc(
            current = listOf(expense(1_200.0, "Rent"), expense(4.0, "Coffee")),
            previous = listOf(expense(1_000.0, "Rent"), expense(2.0, "Coffee")),
        )
        trends.movers.map { it.name }.shouldContainExactly("Rent")
    }

    @Test
    fun `nothing in one window means there is no trend to show`() {
        val trends = calc(
            current = listOf(expense(500.0, "Dining")),
            previous = emptyList(),
        )
        trends.hasAnything shouldBe false
    }
}
