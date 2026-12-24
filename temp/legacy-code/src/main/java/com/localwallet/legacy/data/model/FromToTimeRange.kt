package com.localwallet.legacy.data.model

import java.time.ZoneId
import com.localwallet.legacy.utils.dateNowLocal
import androidx.compose.runtime.Immutable
import com.localwallet.base.legacy.Transaction
import com.localwallet.base.time.TimeConverter
import com.localwallet.base.time.TimeProvider
import com.localwallet.legacy.utils.walletMinTime
import com.localwallet.legacy.utils.walletMaxTime
import com.localwallet.ui.time.TimeFormatter
import com.localwallet.wallet.domain.pure.data.ClosedTimeRange
import java.time.Instant

@Suppress("DataClassFunctions")
@Immutable
data class FromToTimeRange(
    val from: Instant?,
    val to: Instant?,
) {
    fun from(): Instant =
        from ?: walletMinTime()

    fun to(): Instant =
        to ?: walletMaxTime()

    fun upcomingFrom(
        timeProvider: TimeProvider
    ): Instant {
        val startOfDayNowUTC = timeProvider.utcNow()
        return if (includes(startOfDayNowUTC)) startOfDayNowUTC else from()
    }

    fun overdueTo(
        timeProvider: TimeProvider
    ): Instant {
        val startOfDayNowUTC = timeProvider.utcNow()
        return if (includes(startOfDayNowUTC)) startOfDayNowUTC else to()
    }

    fun includes(dateTime: Instant): Boolean =
        !dateTime.isBefore(from()) && !dateTime.isAfter(to())

    fun toDisplay(
        timeFormatter: TimeFormatter
    ): String = with(timeFormatter) {
        val style = TimeFormatter.Style.DateOnly(includeWeekDay = false)
        when {
            from != null && to != null -> {
                "${from.formatLocal(style)} - ${to.formatLocal(style)}"
            }

            from != null && to == null -> {
                "From ${from.formatLocal(style)}"
            }

            from == null && to != null -> {
                "To ${to.formatLocal(style)}"
            }

            else -> {
                "Range"
            }
        }
    }
}

@Deprecated("Uses legacy Transaction")
fun Iterable<Transaction>.filterUpcomingLegacy(
    timeProvider: TimeProvider,
    timeConverter: TimeConverter,
): List<Transaction> {
    val todayStartOfDayUtc = todayStartOfDayUtc(timeProvider, timeConverter)
    return filter {
        // make sure that it's in the future
        it.dueDate != null && it.dueDate!!.isAfter(todayStartOfDayUtc)
    }
}

fun Iterable<com.localwallet.data.model.Transaction>.filterUpcoming(): List<com.localwallet.data.model.Transaction> {
    val startOfToday = startOfToday()

    return filter {
        // make sure that it's in the future
        !it.settled && it.time.isAfter(startOfToday)
    }
}

@Deprecated("Uses legacy Transaction")
fun Iterable<Transaction>.filterOverdueLegacy(
    timeProvider: TimeProvider,
    timeConverter: TimeConverter,
): List<Transaction> {
    val todayStartOfDayUTC = todayStartOfDayUtc(timeProvider, timeConverter)
    return filter {
        // make sure that it's in the past
        it.dueDate != null && it.dueDate!!.isBefore(todayStartOfDayUTC)
    }
}

fun todayStartOfDayUtc(
    timeProvider: TimeProvider,
    timeConverter: TimeConverter,
): Instant = with(timeConverter) {
    timeProvider.localNow()
        .withHour(0)
        .withMinute(0)
        .withSecond(0)
        .toUTC()
}

fun Iterable<com.localwallet.data.model.Transaction>.filterOverdue(): List<com.localwallet.data.model.Transaction> {
    val startOfToday = startOfToday()

    return filter {
        // make sure that it's in the past
        !it.settled && it.time.isBefore(startOfToday)
    }
}

private fun startOfToday(): Instant =
    dateNowLocal().atStartOfDay(ZoneId.systemDefault()).toInstant()

fun FromToTimeRange.toCloseTimeRangeUnsafe(): ClosedTimeRange {
    return ClosedTimeRange(
        from = from(),
        to = to()
    )
}

fun FromToTimeRange.toCloseTimeRange(): ClosedTimeRange {
    return ClosedTimeRange(
        from = from ?: walletMinTime(),
        to = to ?: walletMaxTime()
    )
}

fun FromToTimeRange.toUTCCloseTimeRange(): ClosedTimeRange {
    return ClosedTimeRange(
        from = from ?: walletMinTime(),
        to = to ?: walletMaxTime()
    )
}
