package com.localwallet.reports.analysis

import androidx.compose.runtime.Immutable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** What was spent on each day, and how strongly to shade it. */
@Immutable
data class DailySpending(
    val byDate: Map<LocalDate, Double>,
    val firstDate: LocalDate,
    val today: LocalDate,
    /** Upper bounds of the shading steps below the darkest one. */
    private val thresholds: List<Double>,
) {
    /** 0 for nothing spent, up to [LEVELS] for the most expensive days. */
    fun level(date: LocalDate): Int {
        val amount = byDate[date] ?: 0.0
        return if (amount <= 0.0) 0 else 1 + thresholds.count { amount > it }
    }

    companion object {
        const val LEVELS = 4
    }
}

object DailySpendingCalculator {
    /** Shading compares a day with the last quarter, not with years-old prices. */
    private const val COMPARE_DAYS = 90L

    fun calculate(rows: List<SpendRow>, today: LocalDate): DailySpending? {
        val byDate = rows.filter { it.isExpense && it.date <= today }
            .groupingBy { it.date }
            .fold(0.0) { sum, row -> sum + row.amount }
            .filterValues { it > 0.0 }
        if (byDate.isEmpty()) return null

        // Quartiles, because one rent payment on an even scale would leave
        // every other day equally pale.
        val recent = byDate.filterKeys { it > today.minusDays(COMPARE_DAYS) }.ifEmpty { byDate }
            .values.sorted()
        val thresholds = (1 until DailySpending.LEVELS).map { step ->
            recent[(recent.size * step / DailySpending.LEVELS).coerceAtMost(recent.lastIndex)]
        }
        return DailySpending(byDate, byDate.keys.min(), today, thresholds)
    }
}

/** Average spending per weekday, Monday first. */
@Immutable
data class WeekdayPattern(val averages: Map<DayOfWeek, Double>, val weeks: Int) {
    val mostExpensive: DayOfWeek get() = averages.maxBy { it.value }.key
}

object WeekdayPatternCalculator {
    private const val WEEKS = 12L
    private const val MIN_WEEKS = 4L
    private const val DAYS = 7L

    /**
     * Whole weeks up to yesterday, so every weekday is counted equally often
     * and today's unfinished total doesn't drag one of them down. [recurring]
     * payments are left out: rent says nothing about a habit.
     */
    fun calculate(
        rows: List<SpendRow>,
        recurring: List<RecurringPayment>,
        today: LocalDate,
    ): WeekdayPattern? {
        val firstDate = rows.minOfOrNull { it.date } ?: return null
        val weeks = (ChronoUnit.DAYS.between(firstDate, today) / DAYS).coerceAtMost(WEEKS)
        if (weeks < MIN_WEEKS) return null

        val from = today.minusDays(weeks * DAYS)
        val scheduled = recurring.map { it.key }.toSet()
        val totals = rows
            .filter { it.isExpense && it.date >= from && it.date < today }
            .filterNot { merchantKey(it.title) in scheduled }
            .groupingBy { it.date.dayOfWeek }
            .fold(0.0) { sum, row -> sum + row.amount }
        if (totals.isEmpty()) return null

        return WeekdayPattern(
            averages = DayOfWeek.entries.associateWith { (totals[it] ?: 0.0) / weeks },
            weeks = weeks.toInt(),
        )
    }
}
