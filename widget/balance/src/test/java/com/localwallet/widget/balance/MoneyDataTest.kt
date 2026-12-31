package com.localwallet.widget.balance

import com.localwallet.legacy.money.LedgerRow
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.LocalDate
import java.util.UUID

class MoneyDataTest {
    private fun day(day: Int) = LocalDate.of(2026, 12, day)

    private fun row(day: Int, amount: Double, isExpense: Boolean = true) =
        LedgerRow(day(day), amount, isExpense, categoryId = null, accountId = UUID.randomUUID())

    private val rows = listOf(row(2, 10.0), row(2, 5.0), row(3, 900.0, isExpense = false), row(4, 1.0), row(9, 70.0))

    @Test
    fun `adds up expenses per day, with a zero for days without any`() {
        MoneyDataSource.perDay(rows, day(1), day(4)) shouldBe listOf(0.0, 15.0, 0.0, 1.0)
    }

    @Test
    fun `grows from zero, so the first day of a month is already a line`() {
        MoneyDataSource.growth(rows, day(1), day(4)) shouldBe listOf(0f, 0f, 15f, 15f, 16f)
        MoneyDataSource.growth(rows, day(9), day(9)) shouldBe listOf(0f, 70f)
    }
}
