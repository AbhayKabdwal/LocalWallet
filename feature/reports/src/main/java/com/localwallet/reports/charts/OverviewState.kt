package com.localwallet.reports.charts

import androidx.compose.runtime.Immutable
import com.localwallet.reports.analysis.DailySpending
import com.localwallet.reports.analysis.MerchantSpend
import com.localwallet.reports.analysis.RecurringPayment
import com.localwallet.reports.analysis.SpendingPace
import com.localwallet.reports.analysis.SpendingTrends
import com.localwallet.reports.analysis.WeekdayPattern
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf

@Immutable
data class OverviewState(
    val currency: String = "",
    val missingRates: ImmutableSet<String> = persistentSetOf(),
    val pace: SpendingPace? = null,
    val daily: DailySpending? = null,
    val weekdays: WeekdayPattern? = null,
    val recurring: ImmutableList<RecurringPayment> = persistentListOf(),
    val merchants: ImmutableList<MerchantSpend> = persistentListOf(),
    val trends: SpendingTrends? = null,
    /** The last twelve months, oldest first. */
    val months: ImmutableList<MonthPoint> = persistentListOf(),
    val monthsShown: Int = 6,
)

@Immutable
data class MonthPoint(
    val label: String,
    val balance: Double,
    val income: Double,
    val expense: Double,
)

sealed interface OverviewEvent {
    data class ShowMonths(val count: Int) : OverviewEvent
}
