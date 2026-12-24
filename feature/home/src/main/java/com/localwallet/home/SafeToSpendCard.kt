package com.localwallet.home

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
internal fun SafeToSpendCard(safe: SafeToSpend, currency: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(UI.shapes.r4)
            .background(UI.colors.medium)
            .padding(16.dp),
    ) {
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
