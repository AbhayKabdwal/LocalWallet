package com.localwallet.home

import com.localwallet.wallet.ui.theme.components.WalletIcon
import com.localwallet.legacy.ui.component.transaction.SectionDividerIncomeExpenseRow
import com.localwallet.legacy.data.LegacyDueSection
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.Alignment
import androidx.compose.runtime.getValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.legacy.money.SafeToSpend
import com.localwallet.legacy.utils.format
import com.localwallet.ui.R
import kotlin.math.abs

@Composable
internal fun SafeToSpendCard(
    safe: SafeToSpend,
    currency: String,
    overdue: LegacyDueSection,
    setOverdueExpanded: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(UI.shapes.r4)
            .background(UI.colors.medium),
    ) {
        Column(Modifier.padding(16.dp)) {
            Amount(safe, currency)
        }
        if (overdue.trns.isNotEmpty()) {
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = UI.colors.pure)
            OverdueRow(overdue, currency, setOverdueExpanded)
        }
    }
}

@Composable
private fun OverdueRow(overdue: LegacyDueSection, currency: String, setExpanded: (Boolean) -> Unit) {
    val arrowRotation by animateFloatAsState(if (overdue.expanded) -180f else 0f, label = "overdue arrow")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { setExpanded(!overdue.expanded) }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.overdue),
                style = UI.typo.b2.style(color = UI.colors.red, fontWeight = FontWeight.Bold),
            )
            SectionDividerIncomeExpenseRow(
                income = overdue.stats.income.toDouble(),
                expenses = overdue.stats.expense.abs().toDouble(),
                baseCurrency = currency,
            )
        }
        WalletIcon(
            modifier = Modifier.rotate(arrowRotation),
            icon = R.drawable.ic_expandarrow,
            contentDescription = stringResource(if (overdue.expanded) R.string.show_less else R.string.show_more),
        )
    }
}

@Composable
private fun Amount(safe: SafeToSpend, currency: String) {
    Column {
        Text(
            text = stringResource(R.string.safe_to_spend_today),
            style = UI.typo.b2.style(color = UI.colors.pureInverse, fontWeight = FontWeight.Bold),
        )
        Text(
            text = money(safe.today, currency),
            style = UI.typo.nH2.style(color = UI.colors.pureInverse, fontWeight = FontWeight.Bold),
        )
        Text(
            text = explanation(safe, currency),
            style = UI.typo.nC.style(color = UI.colors.gray, fontWeight = FontWeight.Normal),
        )
    }
}

@Composable
private fun explanation(safe: SafeToSpend, currency: String): String {
    val left = money(abs(safe.leftThisMonth), currency)
    val tomorrow = safe.daysLeft - 1
    return when {
        safe.leftThisMonth < 0 -> stringResource(R.string.safe_short, left)
        safe.today <= 0 && tomorrow > 0 ->
            pluralStringResource(R.plurals.safe_share_used, tomorrow, left, tomorrow)

        safe.bills > 0 -> stringResource(R.string.safe_after_bills, left, money(safe.bills, currency))
        else -> pluralStringResource(R.plurals.safe_left_for_days, safe.daysLeft, left, safe.daysLeft)
    }
}

private fun money(amount: Double, currency: String) = "${amount.format(currency)} $currency"
