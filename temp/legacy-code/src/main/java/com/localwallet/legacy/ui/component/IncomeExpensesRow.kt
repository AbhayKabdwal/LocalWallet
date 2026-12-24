package com.localwallet.legacy.ui.component

import com.localwallet.legacy.utils.format
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style

/** Two totals side by side, left-aligned so the figures line up down the list. */
@Composable
fun IncomeExpensesRow(
    income: Double,
    expenses: Double,
    currency: String,
    incomeLabel: String,
    expensesLabel: String,
    modifier: Modifier = Modifier,
    incomeColor: Color = UI.colors.pureInverse,
    expensesColor: Color = UI.colors.pureInverse,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LabelAmountColumn(
            modifier = Modifier.weight(1f),
            label = incomeLabel,
            amount = income,
            currency = currency,
            color = incomeColor,
        )
        LabelAmountColumn(
            modifier = Modifier.weight(1f),
            label = expensesLabel,
            amount = expenses,
            currency = currency,
            color = expensesColor,
        )
    }
}

@Composable
private fun LabelAmountColumn(
    label: String,
    amount: Double,
    currency: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = UI.typo.c.style(
                color = UI.colors.gray,
                fontWeight = FontWeight.Medium
            )
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = "${amount.format(currency)} $currency",
            style = UI.typo.nB2.style(
                color = color,
                fontWeight = FontWeight.Bold
            )
        )
    }
}
