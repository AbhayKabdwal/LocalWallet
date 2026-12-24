package com.localwallet.legacy.money

import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.Test

class SafeToSpendCalculatorTest {
    private fun safe(money: Double, spent: Double, spentToday: Double, bills: Double, daysLeft: Int) =
        SafeToSpendCalculator.calculate(money, spent, spentToday, bills, daysLeft)

    @Test
    fun `shares what is left after bills over the remaining days`() {
        val result = safe(money = 1000.0, spent = 400.0, spentToday = 0.0, bills = 200.0, daysLeft = 8)!!
        result.today shouldBe 50.0
        result.leftThisMonth shouldBe 400.0
    }

    @Test
    fun `a purchase today comes off today in full`() {
        safe(1000.0, 430.0, 30.0, 200.0, 8)!!.today shouldBe (20.0 plusOrMinus 1e-9)
        safe(1000.0, 480.0, 80.0, 200.0, 8)!!.run {
            today shouldBe 0.0
            leftThisMonth shouldBe 320.0
        }
    }

    @Test
    fun `on the last day everything left is for today`() {
        safe(1000.0, 900.0, 25.0, 0.0, 1)!!.today shouldBe (100.0 plusOrMinus 1e-9)
    }

    @Test
    fun `says zero, and how much is missing, when bills are more than what is left`() {
        safe(1000.0, 900.0, 0.0, 300.0, 8)!!.run {
            today shouldBe 0.0
            leftThisMonth shouldBe -200.0
        }
    }

    @Test
    fun `without a budget or income there is no answer`() {
        safe(0.0, 50.0, 0.0, 0.0, 8).shouldBeNull()
    }
}
