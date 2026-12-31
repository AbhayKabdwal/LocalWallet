package com.localwallet.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.localwallet.base.model.TransactionType
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.legacy.utils.format
import com.localwallet.legacy.utils.shortenAmount
import com.localwallet.legacy.utils.shouldShortAmount
import com.localwallet.navigation.PieChartStatisticScreen
import com.localwallet.navigation.navigation
import com.localwallet.ui.R
import com.localwallet.ui.component.countedTo
import com.localwallet.ui.component.filledTo
import com.localwallet.wallet.ui.theme.Green
import com.localwallet.wallet.ui.theme.Red
import com.localwallet.wallet.ui.theme.components.BalanceRow
import com.localwallet.wallet.ui.theme.components.WalletIcon
import kotlin.math.absoluteValue

/** The balance, how spending grew over the period, and what came in and went out. */
@Composable
internal fun BalanceCard(
    currency: String,
    balance: Double,
    income: Double,
    expenses: Double,
    /** Total spent by the end of each day. */
    spending: List<Float>,
    hideBalance: Boolean,
    hideIncome: Boolean,
    onBalanceClick: () -> Unit,
    onHiddenBalanceClick: () -> Unit,
    onHiddenIncomeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val nav = navigation()
    Column(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(UI.shapes.r2)
            .background(UI.colors.medium),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { if (hideBalance) onHiddenBalanceClick() else onBalanceClick() }
                .testTag("home_balance")
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp),
        ) {
            Text(
                text = stringResource(R.string.balance),
                style = UI.typo.c.style(color = UI.colors.gray, fontWeight = FontWeight.Bold),
            )
            BalanceRow(
                currency = currency,
                balance = countedTo("balance $currency", balance),
                shortenBigNumbers = true,
                hiddenMode = hideBalance,
            )
            val cashflow = income - expenses
            // It would give away a hidden income.
            if (cashflow != 0.0 && !hideBalance && !hideIncome) {
                Text(
                    text = stringResource(
                        R.string.cashflow,
                        if (cashflow > 0) "+" else "",
                        cashflow.format(currency),
                        currency,
                    ),
                    style = UI.typo.nC.style(
                        color = if (cashflow < 0) UI.colors.gray else Green,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }

        if (spending.size > 1) {
            SpendingLine(
                spending = spending,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            )
        }

        HorizontalDivider(color = UI.colors.pure)
        Row(Modifier.height(IntrinsicSize.Min)) {
            Side(
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_card_income"),
                label = stringResource(R.string.income),
                icon = R.drawable.ic_income,
                color = Green,
                amount = income,
                currency = currency,
                hidden = hideIncome,
            ) {
                if (hideIncome) {
                    onHiddenIncomeClick()
                } else {
                    nav.navigateTo(PieChartStatisticScreen(type = TransactionType.INCOME))
                }
            }
            VerticalDivider(color = UI.colors.pure)
            Side(
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_card_expense"),
                label = stringResource(R.string.expenses),
                icon = R.drawable.ic_expense,
                color = Red,
                amount = expenses.absoluteValue,
                currency = currency,
            ) {
                nav.navigateTo(PieChartStatisticScreen(type = TransactionType.EXPENSE))
            }
        }
    }
}

@Composable
private fun Side(
    label: String,
    @DrawableRes icon: Int,
    color: Color,
    amount: Double,
    currency: String,
    modifier: Modifier = Modifier,
    hidden: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WalletIcon(icon = icon, tint = color)
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                text = label,
                style = UI.typo.c.style(color = UI.colors.gray, fontWeight = FontWeight.Bold),
            )
            val shown = countedTo("$label $currency", amount)
            val figure = when {
                hidden -> "****"
                shouldShortAmount(shown) -> shortenAmount(shown)
                else -> shown.format(currency)
            }
            Text(
                text = "$figure $currency",
                style = UI.typo.nB2.style(color = color, fontWeight = FontWeight.Bold),
            )
        }
    }
}

/** In the colour of the expenses below it. It says the same, so a screen reader can skip it. */
@Suppress("MagicNumber")
@Composable
private fun SpendingLine(spending: List<Float>, modifier: Modifier = Modifier) {
    val color = Red
    val shown = filledTo(1f)
    Canvas(modifier.clipToBounds()) {
        val most = spending.max().takeIf { it > 0f } ?: return@Canvas
        val room = 6.dp.toPx()
        val step = size.width / (spending.size - 1)
        fun point(day: Int) = Offset(day * step, room + (size.height - 2 * room) * (1f - spending[day] / most))

        val line = Path().apply {
            moveTo(0f, point(0).y)
            for (day in 1..spending.lastIndex) lineTo(point(day).x, point(day).y)
        }
        val area = Path().apply {
            addPath(line)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        clipRect(right = size.width * shown) {
            drawPath(area, Brush.verticalGradient(listOf(color.copy(alpha = 0.22f), color.copy(alpha = 0f))))
            drawPath(line, color, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
