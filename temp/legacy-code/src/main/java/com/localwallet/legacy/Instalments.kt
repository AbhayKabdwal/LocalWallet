package com.localwallet.legacy

import com.localwallet.legacy.datamodel.PlannedPaymentRule
import java.time.Instant
import java.time.ZoneId

/** Every due date of a repeating payment, in order. Without end unless it is an instalment. */
fun PlannedPaymentRule.dueDates(zone: ZoneId): Sequence<Instant> {
    val all = RecurringSchedule(
        start = startDate!!,
        intervalN = intervalN!!,
        intervalType = intervalType!!,
        zone = zone,
    ).occurrences()
    return occurrences?.let(all::take) ?: all
}

/** When the final instalment is due; null for payments without an end. */
fun PlannedPaymentRule.lastDueDate(zone: ZoneId): Instant? {
    if (oneTime || startDate == null || intervalN == null || intervalType == null) return null
    val times = occurrences ?: return null
    return dueDates(zone).drop(times - 1).firstOrNull()
}

/** All instalments are behind us, so it no longer costs anything per month. */
fun PlannedPaymentRule.isOver(now: Instant, zone: ZoneId): Boolean =
    lastDueDate(zone)?.isBefore(now) ?: false
