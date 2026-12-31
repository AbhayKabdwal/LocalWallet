package com.localwallet.home

import java.time.LocalDate
import java.time.temporal.ChronoUnit

private const val LONGEST_DAYS = 400L

/**
 * What was spent in total by the end of each day, from the day before the first payment
 * to the last one. Empty when there is nothing to draw: no spending, or years of it.
 */
internal fun spendingByDay(spent: List<Pair<LocalDate, Double>>): List<Float> {
    val first = spent.minOfOrNull { it.first }?.minusDays(1) ?: return emptyList()
    val days = ChronoUnit.DAYS.between(first, spent.maxOf { it.first })
    if (days > LONGEST_DAYS || spent.none { it.second > 0 }) return emptyList()
    val byDay = spent.groupBy({ it.first }, { it.second })
    var total = 0.0
    return (0..days).map { day ->
        total += byDay[first.plusDays(day)]?.sum() ?: 0.0
        total.toFloat()
    }
}
