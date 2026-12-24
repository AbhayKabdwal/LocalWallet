package com.localwallet.domain.usecase.streak

import java.time.LocalDate
import java.time.YearMonth

data class Streak(
    /** Days with something recorded in the streak that is still going. */
    val current: Int,
    val longest: Int,
    val recordedToday: Boolean,
    /** The last two days were empty, so an empty today ends the streak. */
    val endsToday: Boolean,
)

/**
 * Works out streaks from the days that have a transaction on them.
 *
 * Up to two empty days don't end a streak; three in a row do. A day on which you
 * spent nothing is a good day, and the count shouldn't push anyone to buy
 * something, or invent an entry, to keep it alive. Empty days aren't counted.
 */
object StreakCalculator {
    private const val MAX_STEP = 3L

    /** A longer silence than this means the app wasn't in use. */
    private const val IN_USE_GAP_DAYS = 7L

    fun streak(recordedDays: Set<LocalDate>, today: LocalDate): Streak {
        val days = recordedDays.filter { it <= today }.sorted()
        var run = 0
        var longest = 0
        var previous: LocalDate? = null
        for (day in days) {
            run = if (previous != null && day <= previous.plusDays(MAX_STEP)) run + 1 else 1
            longest = maxOf(longest, run)
            previous = day
        }
        val last = previous
        // Today isn't over, so it can't be one of the three missed days yet.
        val alive = last != null && last >= today.minusDays(MAX_STEP)
        return Streak(
            current = if (alive) run else 0,
            longest = longest,
            recordedToday = last == today,
            endsToday = alive && last == today.minusDays(MAX_STEP),
        )
    }

    /**
     * Days without spending in each calendar month. Only days on which the app
     * was in use count, so a month away from it isn't a record.
     */
    fun noSpendDays(
        recordedDays: Set<LocalDate>,
        spendingDays: Set<LocalDate>,
        today: LocalDate,
    ): Map<YearMonth, Int> {
        val perMonth = mutableMapOf<YearMonth, Int>()
        val days = recordedDays.filter { it <= today }.sorted()
        days.forEachIndexed { index, from ->
            // The days after an entry count too, but only up to the next one.
            val next = days.getOrNull(index + 1)?.takeIf { it <= from.plusDays(IN_USE_GAP_DAYS) }
            val end = next ?: from.plusDays(1)
            var day = from
            while (day < end) {
                if (day !in spendingDays) perMonth.merge(YearMonth.from(day), 1, Int::plus)
                day = day.plusDays(1)
            }
        }
        return perMonth
    }
}
