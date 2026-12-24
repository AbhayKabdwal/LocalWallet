package com.localwallet.domain.usecase.streak

import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class StreakCalculatorTest {
    private val today = LocalDate.parse("2026-12-24")

    /** Days counted back from today: 0 is today, 1 yesterday. */
    private fun daysAgo(vararg days: Int) = days.map { today.minusDays(it.toLong()) }.toSet()

    @Test
    fun `nothing recorded is no streak`() {
        StreakCalculator.streak(emptySet(), today) shouldBe
            Streak(current = 0, longest = 0, recordedToday = false, endsToday = false)
    }

    @Test
    fun `today not being recorded yet doesn't end the streak`() {
        StreakCalculator.streak(daysAgo(1, 2, 3), today) shouldBe
            Streak(current = 3, longest = 3, recordedToday = false, endsToday = false)
    }

    @Test
    fun `two empty days are allowed but not counted`() {
        StreakCalculator.streak(daysAgo(0, 3, 4), today).current shouldBe 3
    }

    @Test
    fun `warns when an empty today would be the third in a row`() {
        StreakCalculator.streak(daysAgo(2, 3), today).endsToday shouldBe false
        val streak = StreakCalculator.streak(daysAgo(3, 4), today)

        streak.current shouldBe 2
        streak.endsToday shouldBe true
    }

    @Test
    fun `three empty days in a row end it`() {
        val streak = StreakCalculator.streak(daysAgo(4, 5, 6), today)

        streak.current shouldBe 0
        streak.longest shouldBe 3
        StreakCalculator.streak(daysAgo(0, 4, 5, 6), today).current shouldBe 1
    }

    @Test
    fun `transactions dated in the future don't count`() {
        StreakCalculator.streak(daysAgo(-1, -2, 0), today) shouldBe
            Streak(current = 1, longest = 1, recordedToday = true, endsToday = false)
    }

    @Test
    fun `no-spend days are counted per month`() {
        // Spent on the 1st, 5th and 8th: 2, 3, 4, 6 and 7 are free of spending.
        val spent = listOf(1, 5, 8).map { LocalDate.of(2026, 12, it) }.toSet()

        StreakCalculator.noSpendDays(spent, spent, today) shouldBe mapOf(YearMonth.of(2026, 12) to 5)
    }

    @Test
    fun `a day with only income is a no-spend day`() {
        val recorded = listOf(1, 2, 3).map { LocalDate.of(2026, 12, it) }.toSet()
        val spent = recorded - LocalDate.of(2026, 12, 2)

        StreakCalculator.noSpendDays(recorded, spent, today) shouldBe mapOf(YearMonth.of(2026, 12) to 1)
    }

    @Test
    fun `weeks away from the app aren't no-spend days`() {
        val spent = setOf(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30))

        StreakCalculator.noSpendDays(spent, spent, today) shouldBe emptyMap()
    }

    @Test
    fun `an entry today without spending counts today`() {
        val recorded = setOf(today, today.minusDays(1))

        StreakCalculator.noSpendDays(recorded, setOf(today.minusDays(1)), today) shouldBe
            mapOf(YearMonth.of(2026, 12) to 1)
    }
}
