package com.localwallet.legacy.ui.component.transaction

import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.legacy.LocalWalletComponentPreview
import com.localwallet.legacy.utils.format
import com.localwallet.legacy.utils.springBounce
import com.localwallet.ui.R
import com.localwallet.wallet.ui.theme.Orange
import com.localwallet.wallet.ui.theme.Red
import com.localwallet.wallet.ui.theme.components.WalletIcon

@Deprecated("Old design system. Use `:wallet-design` and Material3")
@Composable
fun SectionDivider(
    expanded: Boolean,
    title: String,
    accent: Color,
    baseCurrency: String,
    income: Double,
    expenses: Double,

    showIncomeExpenseRow: Boolean = true,

    setExpanded: (Boolean) -> Unit
) {
    Spacer(Modifier.height(24.dp))

    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(UI.shapes.r4)
            .background(UI.colors.medium)
            .clickable {
                setExpanded(!expanded)
            }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val expandIconRotation by animateFloatAsState(
            targetValue = if (expanded) -180f else 0f,
            animationSpec = springBounce()
        )

        WalletIcon(
            modifier = Modifier.size(24.dp),
            icon = R.drawable.ic_vue_main_calendar,
            tint = accent
        )

        Spacer(Modifier.width(12.dp))

        Column(Modifier.weight(1f)) {
            Text(
                modifier = Modifier.testTag("upcoming_title"),
                text = title,
                style = UI.typo.b1.style(
                    fontWeight = FontWeight.ExtraBold,
                    color = UI.colors.pureInverse
                )
            )

            if (showIncomeExpenseRow) {
                Spacer(Modifier.height(4.dp))

                SectionDividerIncomeExpenseRow(
                    income = income,
                    expenses = expenses,
                    baseCurrency = baseCurrency
                )
            }
        }

        WalletIcon(
            modifier = Modifier.rotate(expandIconRotation),
            icon = R.drawable.ic_expandarrow,
            tint = UI.colors.pureInverse
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SectionDividerIncomeExpenseRow(
    income: Double,
    expenses: Double,
    baseCurrency: String
) {
    // Each amount keeps its label: what does not fit moves down as a whole.
    FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        if (expenses > 0) {
            LabeledAmount(
                modifier = Modifier.testTag("upcoming_expense"),
                amount = "${expenses.format(baseCurrency)} $baseCurrency",
                label = stringResource(R.string.expenses_lowercase),
                color = UI.colors.pureInverse,
            )
        }
        if (income > 0) {
            LabeledAmount(
                modifier = Modifier.testTag("upcoming_income"),
                amount = "${income.format(baseCurrency)} $baseCurrency",
                label = stringResource(R.string.income_lowercase),
                color = UI.colors.green,
            )
        }
    }
}

@Composable
private fun LabeledAmount(
    amount: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            modifier = modifier,
            text = amount,
            style = UI.typo.nC.style(fontWeight = FontWeight.ExtraBold, color = color),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = UI.typo.c.style(fontWeight = FontWeight.Normal, color = UI.colors.pureInverse),
        )
    }
}

@Preview
@Composable
private fun Preview_Income_Expenses() {
    LocalWalletComponentPreview {
        SectionDivider(
            expanded = true,
            title = "Upcoming",
            accent = Orange,
            baseCurrency = "BGN",
            income = 8043.23,
            expenses = 923.87
        ) {
        }
    }
}

@Preview
@Composable
private fun Preview_Expenses() {
    LocalWalletComponentPreview {
        SectionDivider(
            expanded = true,
            title = "Overdue",
            accent = Red,
            baseCurrency = "BGN",
            income = 0.0,
            expenses = 923.87
        ) {
        }
    }
}

@Preview
@Composable
private fun Preview_Income() {
    LocalWalletComponentPreview {
        SectionDivider(
            expanded = true,
            title = "Upcoming",
            accent = Orange,
            baseCurrency = "BGN",
            income = 8043.23,
            expenses = 0.0
        ) {
        }
    }
}
