package com.localwallet.streaks

import com.localwallet.domain.usecase.streak.RecordedDays
import com.localwallet.domain.usecase.streak.StreakCalculator
import kotlinx.collections.immutable.toImmutableList
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

object StreaksCalculator {
    private const val WEEKS = 5
    private const val DAYS_IN_WEEK = 7

    fun calculate(
        recorded: RecordedDays,
        goalsReached: Int,
        today: LocalDate,
        firstDayOfWeek: DayOfWeek,
    ): StreaksState {
        val transactions = recorded.transactions.filter { it <= today }
        val streak = StreakCalculator.streak(recorded.all, today)
        val noSpend = StreakCalculator.noSpendDays(recorded.all, recorded.spending, today)
        val measured = mapOf(
            Measure.Transactions to transactions.size,
            Measure.Streak to streak.longest,
            Measure.NoSpendDays to (noSpend.values.maxOrNull() ?: 0),
            Measure.GoalsReached to goalsReached,
        )
        val month = YearMonth.from(today)
        return StreaksState(
            streak = streak,
            saidNothingSpentToday = today in recorded.confirmedNoSpend && today !in transactions,
            days = days(recorded, today, firstDayOfWeek).toImmutableList(),
            noSpendThisMonth = noSpend[month] ?: 0,
            noSpendLastMonth = noSpend[month.minusMonths(1)] ?: 0,
            // What is closest comes first, and what is done is out of the way.
            milestones = MilestoneKind.entries
                .map { Milestone(kind = it, done = measured.getValue(it.measure)) }
                .sortedWith(compareBy<Milestone> { it.reached }.thenByDescending { it.progress })
                .toImmutableList(),
        )
    }

    private fun days(
        recorded: RecordedDays,
        today: LocalDate,
        firstDayOfWeek: DayOfWeek,
    ): List<StreakDay> {
        val all = recorded.all
        val intoWeek = Math.floorMod(today.dayOfWeek.value - firstDayOfWeek.value, DAYS_IN_WEEK)
        val first = today.minusDays(intoWeek.toLong()).minusWeeks(WEEKS - 1L)
        return List(WEEKS * DAYS_IN_WEEK) { index ->
            val date = first.plusDays(index.toLong())
            StreakDay(
                date = date,
                kind = when {
                    date > today -> StreakDay.Kind.Future
                    date in recorded.spending -> StreakDay.Kind.Spent
                    date in all -> StreakDay.Kind.NoSpending
                    else -> StreakDay.Kind.Empty
                },
                isToday = date == today,
            )
        }
    }
}
