package com.localwallet.widget.balance

import com.localwallet.domain.time.FinancialMonth
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.LocalDate

class SpendingPeriodsTest {
    private fun periods(today: String, startDay: Int = 1) =
        SpendingPeriods.of(LocalDate.parse(today), FinancialMonth(startDay))

    @Test
    fun `compares with the same day last month`() {
        periods("2026-12-24") shouldBe SpendingPeriods(
            monthStart = LocalDate.parse("2026-12-01"),
            today = LocalDate.parse("2026-12-24"),
            previousStart = LocalDate.parse("2026-11-01"),
            previousEnd = LocalDate.parse("2026-11-24"),
        )
    }

    @Test
    fun `a shorter last month is compared as a whole, never into this month`() {
        periods("2026-03-31").previousEnd shouldBe LocalDate.parse("2026-02-28")
    }

    @Test
    fun `follows a month that starts on another day`() {
        val periods = periods("2027-01-03", startDay = 25)

        periods.monthStart shouldBe LocalDate.parse("2026-12-25")
        periods.previousStart shouldBe LocalDate.parse("2026-11-25")
        periods.previousEnd shouldBe LocalDate.parse("2026-12-04")
    }
}
