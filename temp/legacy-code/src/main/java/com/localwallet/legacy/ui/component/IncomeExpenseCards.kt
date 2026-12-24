package com.localwallet.legacy.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.localwallet.base.legacy.Transaction
import com.localwallet.base.legacy.TransactionHistoryItem
import com.localwallet.base.model.TransactionType
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.ui.R
import com.localwallet.wallet.ui.theme.Gradient
import com.localwallet.wallet.ui.theme.Green
import com.localwallet.wallet.ui.theme.Red
import com.localwallet.wallet.ui.theme.components.WalletButton

@Deprecated("Old design system. Use `:wallet-design` and Material3")
@Suppress("ParameterNaming")
@Composable
fun IncomeExpensesCards(
    history: List<TransactionHistoryItem>,
    currency: String,
    income: Double,
    expenses: Double,

    hasAddButtons: Boolean,
    incomeHeaderCardClicked: () -> Unit = {},
    expenseHeaderCardClicked: () -> Unit = {},
    onAddTransaction: (TransactionType) -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val transactions = history.filterIsInstance<Transaction>()

        Card(
            type = TransactionType.INCOME,
            amount = income,
            currency = currency,
            count = transactions.count { it.type == TransactionType.INCOME },
            onClick = incomeHeaderCardClicked,
            onAdd = onAddTransaction.takeIf { hasAddButtons },
        )
        Card(
            type = TransactionType.EXPENSE,
            amount = expenses,
            currency = currency,
            count = transactions.count { it.type == TransactionType.EXPENSE },
            onClick = expenseHeaderCardClicked,
            onAdd = onAddTransaction.takeIf { hasAddButtons },
        )
    }
}

@Composable
private fun RowScope.Card(
    type: TransactionType,
    amount: Double,
    currency: String,
    count: Int,
    onClick: () -> Unit,
    onAdd: ((TransactionType) -> Unit)?,
) {
    val isIncome = type == TransactionType.INCOME
    MoneyCard(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
        label = stringResource(if (isIncome) R.string.income else R.string.expenses),
        icon = if (isIncome) R.drawable.ic_income else R.drawable.ic_expense,
        accent = if (isIncome) Green else Red,
        amount = amount,
        currency = currency,
        caption = pluralStringResource(R.plurals.transaction_count, count, count),
        onClick = onClick,
        footer = onAdd?.let {
            {
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.height(14.dp))
                WalletButton(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    text = stringResource(if (isIncome) R.string.add_income else R.string.add_expense),
                    backgroundGradient = Gradient.solid(UI.colors.pure),
                    textStyle = UI.typo.c.style(
                        color = UI.colors.pureInverse,
                        fontWeight = FontWeight.Bold,
                    ),
                    hasGlow = false,
                    wrapContentMode = false,
                ) {
                    onAdd(type)
                }
            }
        },
    )
}
