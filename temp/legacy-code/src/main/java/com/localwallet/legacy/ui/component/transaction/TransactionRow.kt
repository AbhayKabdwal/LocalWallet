package com.localwallet.legacy.ui.component.transaction

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.localwallet.base.legacy.Transaction
import com.localwallet.base.model.TransactionType
import com.localwallet.data.model.Category
import com.localwallet.design.api.LocalTimeFormatter
import com.localwallet.design.api.LocalTimeProvider
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.legacy.data.AppBaseData
import com.localwallet.legacy.datamodel.Account
import com.localwallet.legacy.ui.component.ItemBadge
import com.localwallet.legacy.utils.dateNowLocal
import com.localwallet.legacy.utils.format
import com.localwallet.navigation.TransactionsScreen
import com.localwallet.navigation.navigation
import com.localwallet.ui.R
import com.localwallet.ui.time.TimeFormatter
import com.localwallet.wallet.ui.theme.Brand
import com.localwallet.wallet.ui.theme.Green
import com.localwallet.wallet.ui.theme.Orange
import com.localwallet.wallet.ui.theme.Red
import com.localwallet.wallet.ui.theme.components.WalletIcon
import com.localwallet.wallet.ui.theme.toComposeColor
import java.time.ZoneId

/** True for people who turned on the large transaction cards. */
@Suppress("CompositionLocalAllowlist")
val LocalRoomyTransactions = staticCompositionLocalOf { false }

/** Where a row is on the card it shares with the other payments of its day. */
data class RowPlace(val first: Boolean = true, val last: Boolean = true)

private val Corner = 16.dp

/** A payment on one line: what it was, where it was paid from, and how much. */
@Composable
internal fun TransactionRow(
    baseData: AppBaseData,
    transaction: Transaction,
    place: RowPlace,
    showAccountColor: Boolean,
    onPayOrGet: (Transaction) -> Unit,
    onSkipTransaction: (Transaction) -> Unit,
    onClick: (Transaction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val account = baseData.accounts.find { it.id == transaction.accountId }
    val toAccount = baseData.accounts.find { it.id == transaction.toAccountId }
    val category = category(transaction.categoryId, baseData.categories)
    val top = if (place.first) Corner else 0.dp
    val bottom = if (place.last) Corner else 0.dp

    Column(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .padding(top = if (place.first) 12.dp else 0.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom))
            .background(UI.colors.medium)
            .clickable(enabled = account != null) { onClick(transaction) }
            .testTag("transaction_card"),
    ) {
        if (!place.first) {
            HorizontalDivider(modifier = Modifier.padding(start = 68.dp), color = UI.colors.pure)
        }
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Badge(transaction, category)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Description(transaction, category, account, toAccount, showAccountColor)
            }
            Spacer(Modifier.width(12.dp))
            Amounts(
                transaction = transaction,
                currency = account?.currency ?: baseData.baseCurrency,
                toCurrency = toAccount?.currency ?: baseData.baseCurrency,
            )
        }
        if (transaction.dueDate != null && transaction.dateTime == null) {
            PayOrSkip(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                transaction = transaction,
                onPayOrGet = onPayOrGet,
                onSkipTransaction = onSkipTransaction,
            )
        }
    }
}

@Composable
private fun Badge(transaction: Transaction, category: Category?) {
    val nav = navigation()
    when {
        category != null -> ItemBadge(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClickLabel = category.name.value) {
                    nav.navigateTo(TransactionsScreen(accountId = null, categoryId = category.id.value))
                },
            color = category.color.value.toComposeColor(),
            iconName = category.icon?.id,
            defaultIcon = R.drawable.ic_custom_category_s,
        )

        else -> Box(
            modifier = Modifier
                .size(40.dp)
                .background(UI.colors.pure, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            WalletIcon(
                icon = when (transaction.type) {
                    TransactionType.INCOME -> R.drawable.ic_income
                    TransactionType.EXPENSE -> R.drawable.ic_expense
                    TransactionType.TRANSFER -> R.drawable.ic_transfer
                },
                tint = if (transaction.type == TransactionType.TRANSFER) Brand else UI.colors.gray,
            )
        }
    }
}

@Composable
private fun Description(
    transaction: Transaction,
    category: Category?,
    account: Account?,
    toAccount: Account?,
    showAccountColor: Boolean,
) {
    val deleted = stringResource(R.string.deleted)
    val title = transaction.title?.takeIf { it.isNotBlank() }
    Text(
        text = title ?: category?.name?.value ?: stringResource(
            when (transaction.type) {
                TransactionType.INCOME -> R.string.income
                TransactionType.EXPENSE -> R.string.expense
                TransactionType.TRANSFER -> R.string.transfer
            }
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = UI.typo.b2.style(color = UI.colors.pureInverse, fontWeight = FontWeight.Bold),
    )
    transaction.dueDate?.let { due ->
        val formatter = LocalTimeFormatter.current
        Note(
            text = stringResource(
                R.string.due_on,
                with(formatter) { due.formatLocal(TimeFormatter.Style.DateOnly(includeWeekDay = true)) },
            ),
            color = dueColor(transaction),
        )
    }
    val from = account?.name ?: deleted
    val where = if (transaction.type == TransactionType.TRANSFER) {
        "$from → ${toAccount?.name ?: deleted}"
    } else {
        from
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (showAccountColor && account != null) {
            Box(
                Modifier
                    .size(8.dp)
                    .background(account.color.toComposeColor(), CircleShape)
            )
            Spacer(Modifier.width(6.dp))
        }
        Note(listOfNotNull(category?.name?.value.takeIf { title != null }, where).joinToString(" · "))
    }
    val more = listOfNotNull(
        getTransactionDescription(transaction)?.replace('\n', ' '),
        transaction.tags.joinToString(" ") { "#${it.name}" }.takeIf { it.isNotEmpty() },
    ).joinToString(" ")
    if (more.isNotBlank()) Note(more)
}

@Composable
private fun Note(text: String, color: Color = UI.colors.gray) {
    Text(
        text = text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = UI.typo.nC.style(color = color, fontWeight = FontWeight.SemiBold),
    )
}

@Composable
private fun Amounts(transaction: Transaction, currency: String, toCurrency: String) {
    Column(horizontalAlignment = Alignment.End) {
        val sign = if (transaction.type == TransactionType.INCOME) "+" else ""
        Text(
            modifier = Modifier.testTag("type_amount_currency"),
            text = "$sign${transaction.amount.toDouble().format(currency)} $currency",
            maxLines = 1,
            style = UI.typo.nB2.style(
                color = when {
                    transaction.type == TransactionType.INCOME -> Green
                    transaction.type == TransactionType.TRANSFER -> Brand
                    transaction.dueDate != null -> dueColor(transaction)
                    else -> UI.colors.pureInverse
                },
                fontWeight = FontWeight.Bold,
            ),
        )
        if (transaction.type == TransactionType.TRANSFER && toCurrency != currency) {
            Note("${transaction.toAmount.toDouble().format(toCurrency)} $toCurrency")
        }
    }
}

/** Orange while there is time, red once it is late. */
@Composable
private fun dueColor(transaction: Transaction): Color {
    val due = transaction.dueDate ?: return UI.colors.gray
    val startOfToday = dateNowLocal().atStartOfDay(ZoneId.systemDefault()).toInstant()
    return when {
        due.isAfter(LocalTimeProvider.current.utcNow()) -> Orange
        due.isBefore(startOfToday) -> Red
        else -> UI.colors.pureInverse
    }
}
