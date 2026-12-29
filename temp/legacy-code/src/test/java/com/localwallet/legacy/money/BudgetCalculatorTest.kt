package com.localwallet.legacy.money

import com.localwallet.domain.time.FinancialMonth
import com.localwallet.legacy.datamodel.Budget
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.LocalDate
import java.util.UUID

class BudgetCalculatorTest {
    private val food = UUID.randomUUID()
    private val account = UUID.randomUUID()
    private val today = LocalDate.of(2026, 12, 24)

    private fun spend(date: String, amount: Double, category: UUID? = food, expense: Boolean = true) =
        LedgerRow(LocalDate.parse(date), amount, expense, category, account)

    private fun budget(amount: Double, rolloverFrom: String? = null, categories: List<UUID> = listOf(food)) =
        Budget(
            name = "Food",
            amount = amount,
            categoryIdsSerialized = Budget.serialize(categories),
            accountIdsSerialized = "",
            orderId = 0.0,
            rolloverFrom = rolloverFrom?.let(LocalDate::parse),
        )

    private fun calculate(budget: Budget, startDay: Int = 1, vararg rows: LedgerRow) =
        BudgetCalculator.calculate(budget, rows.toList(), today, FinancialMonth(startDay))

    @Test
    fun `counts only this month's expenses in its categories`() {
        val progress = calculate(
            budget(100.0), 1,
            spend("2026-12-01", 30.0),
            spend("2026-11-30", 500.0),
            spend("2026-12-02", 500.0, category = null),
            spend("2026-12-02", 500.0, expense = false),
        )
        progress.spent shouldBe 30.0
        progress.carried shouldBe 0.0
        progress.used shouldBe (0.3 plusOrMinus 1e-9)
    }

    @Test
    fun `unspent money moves on, starting with the month it was turned on`() {
        val progress = calculate(
            budget(100.0, rolloverFrom = "2026-10-20"), 1,
            spend("2026-09-10", 5.0),
            spend("2026-10-03", 60.0),
            spend("2026-11-03", 90.0),
            spend("2026-12-03", 120.0),
        )
        progress.carried shouldBe 50.0
        progress.available shouldBe 150.0
        progress.spent shouldBe 120.0
    }

    @Test
    fun `overspending uses up what was carried but isn't a debt`() {
        calculate(
            budget(100.0, rolloverFrom = "2026-10-01"), 1,
            spend("2026-10-03", 40.0),
            spend("2026-11-03", 130.0),
        ).carried shouldBe 30.0

        calculate(
            budget(100.0, rolloverFrom = "2026-11-01"), 1,
            spend("2026-11-03", 900.0),
        ).carried shouldBe 0.0
    }

    @Test
    fun `turned on this month nothing is carried yet`() {
        calculate(budget(100.0, rolloverFrom = "2026-12-24")).carried shouldBe 0.0
    }

    @Test
    fun `follows the user's own start of month`() {
        // With the 25th as first day, December 24 is still in "November".
        val progress = calculate(
            budget(100.0, rolloverFrom = "2026-11-24"), 25,
            spend("2026-11-24", 80.0),
            spend("2026-11-25", 10.0),
        )
        progress.carried shouldBe 20.0
        progress.spent shouldBe 10.0
    }

    @Test
    fun `alerts once at 80 percent and once at 100`() {
        val month = LocalDate.of(2026, 12, 1)
        fun at(spent: Double, amount: Double = 100.0, start: LocalDate = month) = BudgetProgress(budget(amount), spent, 0.0, start, start.plusMonths(1))

        BudgetAlerts.isDue(at(79.9), null) shouldBe false
        BudgetAlerts.isDue(at(80.0), null) shouldBe true
        val nearly = BudgetAlerts.record(at(80.0))
        BudgetAlerts.isDue(at(95.0), nearly) shouldBe false
        BudgetAlerts.isDue(at(100.0), nearly) shouldBe true
        val all = BudgetAlerts.record(at(100.0))
        BudgetAlerts.isDue(at(400.0), all) shouldBe false
        // A new month and a raised budget both start over.
        BudgetAlerts.isDue(at(85.0, start = month.plusMonths(1)), all) shouldBe true
        BudgetAlerts.isDue(at(170.0, amount = 200.0), all) shouldBe true
    }

    @Test
    fun `carried money counts before an alert`() {
        val month = LocalDate.of(2026, 12, 1)
        val progress = BudgetProgress(
            budget(100.0), spent = 110.0, carried = 100.0, start = month, end = month.plusMonths(1),
        )
        BudgetAlerts.isDue(progress, null) shouldBe false
    }

    @Test
    fun `a weekly budget counts from its own weekday`() {
        // 24 December 2026 is a Thursday; this budget starts over on Mondays.
        val weekly = budget(100.0).copy(periodDays = 7, periodStart = LocalDate.of(2026, 12, 28))
        val progress = calculate(
            weekly, 1,
            spend("2026-12-20", 500.0),
            spend("2026-12-21", 10.0),
            spend("2026-12-27", 20.0),
            spend("2026-12-28", 500.0),
        )
        progress.start shouldBe LocalDate.of(2026, 12, 21)
        progress.end shouldBe LocalDate.of(2026, 12, 28)
        progress.spent shouldBe 30.0
    }

    @Test
    fun `a two-week budget carries over from period to period`() {
        val progress = calculate(
            budget(100.0, rolloverFrom = "2026-11-27")
                .copy(periodDays = 14, periodStart = LocalDate.of(2026, 11, 27)),
            1,
            spend("2026-12-10", 70.0),
            spend("2026-12-11", 40.0),
        )
        progress.start shouldBe LocalDate.of(2026, 12, 11)
        progress.carried shouldBe 30.0
        progress.spent shouldBe 40.0
    }

    @Test
    fun `a budget for a main category includes its subcategories`() {
        val groceries = UUID.randomUUID()
        val rows = listOf(spend("2026-12-01", 10.0), spend("2026-12-02", 15.0, category = groceries))
        fun spent(budget: Budget) =
            BudgetCalculator.calculate(budget, rows, today, FinancialMonth(1), mapOf(groceries to food)).spent

        spent(budget(100.0)) shouldBe 25.0
        spent(budget(100.0, categories = listOf(groceries))) shouldBe 15.0
        // Both chosen: still counted once.
        spent(budget(100.0, categories = listOf(food, groceries))) shouldBe 25.0
    }
}
