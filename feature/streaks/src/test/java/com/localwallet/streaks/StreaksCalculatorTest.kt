package com.localwallet.streaks

import com.localwallet.domain.usecase.streak.RecordedDays
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class StreaksCalculatorTest {
    /** A Thursday. */
    private val today = LocalDate.parse("2026-12-24")

    private fun calculate(
        transactions: List<LocalDate>,
        spending: Set<LocalDate> = transactions.toSet(),
        noSpend: Set<LocalDate> = emptySet(),
    ) = StreaksCalculator.calculate(
        recorded = RecordedDays(transactions, spending, noSpend),
        goalsReached = 0,
        today = today,
        firstDayOfWeek = DayOfWeek.MONDAY,
    )

    private fun StreaksState.kindOf(day: LocalDate) = days.first { it.date == day }.kind

    @Test
    fun `the grid is whole weeks ending with this one`() {
        val state = calculate(listOf(today, today, today.minusDays(1)))

        state.days.first().date shouldBe LocalDate.of(2026, 11, 23)
        state.days.last().date shouldBe LocalDate.of(2026, 12, 27)
        state.days.count { it.kind == StreakDay.Kind.Spent } shouldBe 2
        state.milestones.first { it.kind == MilestoneKind.HundredEntries }.done shouldBe 3
        state.milestones.first { it.kind == MilestoneKind.WeekStreak }.done shouldBe 2
    }

    @Test
    fun `saying nothing was spent keeps the streak`() {
        val state = calculate(listOf(today.minusDays(1)), noSpend = setOf(today))

        state.streak.current shouldBe 2
        state.saidNothingSpentToday shouldBe true
        state.kindOf(today) shouldBe StreakDay.Kind.NoSpending
        state.noSpendThisMonth shouldBe 1
    }

    @Test
    fun `spending after all overrules it`() {
        val state = calculate(listOf(today), noSpend = setOf(today))

        state.streak.current shouldBe 1
        state.saidNothingSpentToday shouldBe false
        state.kindOf(today) shouldBe StreakDay.Kind.Spent
        state.noSpendThisMonth shouldBe 0
    }

    @Test
    fun `milestones in progress come first, the closest on top`() {
        val days = (0L..7L).map { today.minusDays(it) }
        val milestones = calculate(days).milestones

        milestones.first().kind shouldBe MilestoneKind.MonthStreak
        milestones.takeLast(2).all { it.reached } shouldBe true
    }
}
