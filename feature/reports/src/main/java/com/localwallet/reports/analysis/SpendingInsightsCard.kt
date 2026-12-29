package com.localwallet.reports.analysis

import com.localwallet.ui.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.legacy.utils.format
import com.localwallet.reports.charts.Muted
import com.localwallet.reports.charts.ReportCard
import com.localwallet.reports.charts.ShareBar
import com.localwallet.reports.charts.money
import com.localwallet.reports.charts.percent
import com.localwallet.wallet.ui.theme.Brand

/**
 * The "where did it actually go" panel.
 *
 * The report already showed income, expenses and a balance, which tells the
 * user what they could have added up themselves. What was missing was any
 * reading of it: whether they kept any of what came in, how fast they are
 * spending, which few categories account for most of it, and how much is
 * sitting uncategorised and therefore unexplained.
 */
@Composable
fun SpendingInsightsCard(
    insights: SpendingInsights,
    currency: String,
    modifier: Modifier = Modifier,
) {
    if (!insights.hasAnything) return

    ReportCard(
        title = stringResource(R.string.how_you_used_your_money),
        summary = insights.summary(currency),
        modifier = modifier,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Stat(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.per_day),
                value = insights.dailyAverageSpend.format(currency),
            )
            Stat(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.average_expense),
                value = insights.averageExpense.format(currency),
            )
            Stat(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.expenses),
                value = insights.expenseCount.toString(),
            )
        }

        insights.largestExpense?.let { largest ->
            Spacer(Modifier.height(12.dp))
            Muted(stringResource(R.string.insights_biggest, largest.title, money(largest.amount, currency)))
        }

        if (insights.topCategories.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                insights.topCategories.forEach { category ->
                    ShareBar(category.name, category.amount, category.share, currency, Brand)
                }
            }
        }

        // The one number here that can be acted on straight away.
        if (insights.uncategorisedShare >= UNCATEGORISED_NAG) {
            Spacer(Modifier.height(12.dp))
            Muted(
                stringResource(R.string.insights_uncategorised, percent(insights.uncategorisedShare)),
            )
        }
    }
}

@Composable
private fun SpendingInsights.summary(currency: String): String {
    val rate = savingsRate
    return when {
        rate == null -> stringResource(R.string.insights_no_income)
        rate >= 0 ->
            stringResource(
                R.string.insights_kept,
                percent(rate),
                money(incomeTotal - expenseTotal, currency),
                money(incomeTotal, currency),
            )

        else -> stringResource(R.string.insights_overspent, money(expenseTotal - incomeTotal, currency))
    }
}

@Composable
private fun Stat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = value,
            style = UI.typo.nB2.style(
                color = UI.colors.pureInverse,
                fontWeight = FontWeight.Bold,
            ),
        )
        Muted(label)
    }
}

private const val UNCATEGORISED_NAG = 0.15
