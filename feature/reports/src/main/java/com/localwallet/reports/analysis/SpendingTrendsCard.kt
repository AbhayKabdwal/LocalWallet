package com.localwallet.reports.analysis

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.localwallet.legacy.utils.format
import com.localwallet.wallet.ui.theme.Green
import com.localwallet.reports.charts.Muted
import com.localwallet.reports.charts.ReportCard
import com.localwallet.reports.charts.Strong
import com.localwallet.reports.charts.money
import com.localwallet.reports.charts.percent
import com.localwallet.wallet.ui.theme.Red

/**
 * "Are things getting better or worse" - the one reading a single period's
 * totals can never give. Shows this window's spending against the previous one
 * of the same length, then the few categories that actually moved, so the
 * headline figure ("18% more") is immediately explained ("...mostly Dining").
 */
@Composable
fun SpendingTrendsCard(
    trends: SpendingTrends,
    currency: String,
    modifier: Modifier = Modifier,
) {
    if (!trends.hasAnything) return

    ReportCard(
        title = "What changed",
        summary = trends.summary(currency),
        modifier = modifier,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            trends.movers.forEach { MoverRow(it, currency) }
        }
    }
}

private fun SpendingTrends.summary(currency: String): String {
    val change = percentChange?.let(::percent) ?: 0
    return when {
        change > 0 ->
            "You spent $change% more in the last $windowDays days than in the $windowDays before: " +
                "${money(delta, currency)} extra."

        change < 0 ->
            "You spent ${-change}% less in the last $windowDays days than in the $windowDays before: " +
                "${money(-delta, currency)} less."

        else -> "You spent about the same in the last $windowDays days as in the $windowDays before."
    }
}

@Composable
private fun MoverRow(mover: CategoryTrend, currency: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Strong(mover.name, Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Muted(money(mover.currentAmount, currency))
        Spacer(Modifier.width(8.dp))
        // Spending more is the bad direction, the opposite of a balance.
        Strong(
            text = mover.percentChange?.let { "%+d%%".format(percent(it)) } ?: "New",
            color = if (mover.increased) Red else Green,
        )
    }
}
