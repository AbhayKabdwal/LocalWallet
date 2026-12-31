package com.localwallet.home

import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.LocalDate

class SpendingByDayTest {
    private fun day(day: Int) = LocalDate.of(2026, 12, day)

    @Test
    fun `adds up day by day, also over days without a payment`() {
        spendingByDay(listOf(day(5) to 10.0, day(2) to 5.0, day(5) to 1.0)) shouldBe
            listOf(0f, 5f, 5f, 5f, 16f)
    }

    @Test
    fun `nothing to draw without spending or over many years`() {
        spendingByDay(emptyList()) shouldBe emptyList()
        spendingByDay(listOf(day(1) to 0.0)) shouldBe emptyList()
        spendingByDay(listOf(day(1) to 5.0, day(1).minusYears(3) to 5.0)) shouldBe emptyList()
    }
}
