package com.localwallet.legacy

import com.localwallet.data.model.IntervalType
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * When a recurring payment falls due.
 *
 * Every occurrence is counted from [start] rather than from the one before it.
 * Stepping month by month loses days for good: a payment due on the 31st goes
 * to 28 February and then stays on the 28th in March, April and forever after.
 *
 * Counted in [zone], so a payment due at 9:00 is still due at 9:00 after the
 * clocks change.
 */
class RecurringSchedule(
    private val start: Instant,
    private val intervalN: Int,
    private val intervalType: IntervalType,
    private val zone: ZoneId,
) {
    /** All occurrences from [start] on, in order, without end. */
    fun occurrences(): Sequence<Instant> {
        val first = start.atZone(zone)
        val step = intervalN.coerceAtLeast(1).toLong()
        return generateSequence(0L) { it + 1 }
            .map { index -> first.plusIntervals(index * step).toInstant() }
    }

    private fun ZonedDateTime.plusIntervals(count: Long): ZonedDateTime = when (intervalType) {
        IntervalType.DAY -> plusDays(count)
        IntervalType.WEEK -> plusWeeks(count)
        IntervalType.MONTH -> plusMonths(count)
        IntervalType.YEAR -> plusYears(count)
    }
}
