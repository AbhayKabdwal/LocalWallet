package com.localwallet.legacy.money

import com.localwallet.data.model.CreditCard
import com.localwallet.legacy.money.CreditCardCalculator.Movement
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.LocalDate

class CreditCardCalculatorTest {
    private val card = CreditCard(limit = 1000.0, statementDay = 5, dueDay = 25)

    private fun move(date: String, amount: Double) = Movement(LocalDate.parse(date), amount)
    private fun status(today: String, vararg movements: Movement, card: CreditCard = this.card) =
        CreditCardCalculator.calculate(card, movements.toList(), LocalDate.parse(today))

    @Test
    fun `only what was on the statement is due`() {
        val status = status("2026-12-10", move("2026-12-05", -200.0), move("2026-12-06", -50.0))
        status.owed shouldBe 250.0
        status.available shouldBe 750.0
        status.due shouldBe 200.0
        status.dueDate shouldBe LocalDate.of(2026, 12, 25)
    }

    @Test
    fun `payments since the statement go towards it`() {
        val spent = move("2026-12-01", -200.0)
        val new = move("2026-12-08", -70.0)
        status("2026-12-10", spent, new, move("2026-12-09", 150.0)).due shouldBe 50.0
        val paid = status("2026-12-10", spent, new, move("2026-12-09", 200.0))
        paid.due shouldBe 0.0
        paid.owed shouldBe 70.0
    }

    @Test
    fun `on the statement day the previous statement still counts`() {
        val status = status("2026-12-05", move("2026-11-01", -30.0), move("2026-12-05", -500.0))
        status.due shouldBe 30.0
        status.dueDate shouldBe LocalDate.of(2026, 11, 25)
    }

    @Test
    fun `a due day before the statement day falls in the next month`() {
        val late = CreditCard(limit = 1000.0, statementDay = 20, dueDay = 10)
        status("2026-12-28", move("2026-12-01", -30.0), card = late)
            .dueDate shouldBe LocalDate.of(2027, 1, 10)
    }

    @Test
    fun `short months use their last day`() {
        val end = CreditCard(limit = 1000.0, statementDay = 31, dueDay = 30)
        // The February statement is made on the 28th.
        status("2026-03-01", move("2026-02-28", -30.0), card = end).run {
            due shouldBe 30.0
            dueDate shouldBe LocalDate.of(2026, 3, 30)
        }
    }

    @Test
    fun `without a statement day everything owed is due next time`() {
        val simple = CreditCard(limit = 1000.0, statementDay = null, dueDay = 28)
        status("2026-12-28", move("2026-12-27", -30.0), card = simple).run {
            due shouldBe 30.0
            dueDate shouldBe LocalDate.of(2026, 12, 28)
        }
    }

    @Test
    fun `money on the card is not a debt`() {
        status("2026-12-10", move("2026-12-01", 40.0)).run {
            owed shouldBe 0.0
            due shouldBe 0.0
            available shouldBe 1000.0
        }
    }

    @Test
    fun `over the limit nothing is available`() {
        status("2026-12-10", move("2026-12-01", -1200.0)).run {
            available shouldBe 0.0
            used shouldBe 1f
        }
    }
}
