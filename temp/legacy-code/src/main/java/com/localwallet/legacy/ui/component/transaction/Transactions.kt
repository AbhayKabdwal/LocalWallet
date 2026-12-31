package com.localwallet.legacy.ui.component.transaction

import com.localwallet.ui.component.EmptyPictureKind
import com.localwallet.ui.component.EmptyPicture
import com.localwallet.legacy.ui.component.EmptyState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.localwallet.base.legacy.Transaction
import com.localwallet.base.legacy.TransactionHistoryItem
import com.localwallet.base.legacy.stringRes
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.design.system.LocalPaletteId
import com.localwallet.design.system.ThemeArtworkImage
import com.localwallet.design.system.themeArtwork
import com.localwallet.legacy.data.AppBaseData
import com.localwallet.legacy.data.LegacyDueSection
import com.localwallet.navigation.EditTransactionScreen
import com.localwallet.navigation.Navigation
import com.localwallet.navigation.navigation
import com.localwallet.ui.R
import com.localwallet.wallet.domain.data.TransactionHistoryDateDivider
import com.localwallet.wallet.ui.theme.Black
import com.localwallet.wallet.ui.theme.Gradient
import com.localwallet.wallet.ui.theme.Orange
import com.localwallet.wallet.ui.theme.Red
import com.localwallet.wallet.ui.theme.White
import com.localwallet.wallet.ui.theme.components.WalletButton

@Deprecated("Old design system. Use `:wallet-design` and Material3")
fun LazyListScope.transactions(
    baseData: AppBaseData,

    upcoming: LegacyDueSection?,
    overdue: LegacyDueSection?,
    history: List<TransactionHistoryItem>,

    emptyStateTitle: String = stringRes(R.string.no_transactions),
    emptyStateText: String,
    emptyPicture: EmptyPictureKind = EmptyPictureKind.Payments,

    dateDividerMarginTop: Dp? = null,
    lastItemSpacer: Dp? = null,
    /** False when the caller shows the overdue header itself, right above this list. */
    showOverdueHeader: Boolean = true,
    emptyStateActions: (@Composable () -> Unit)? = null,
    shouldShowAccountSpecificColorInTransactions: Boolean,
    onPayOrGet: (Transaction) -> Unit,
    setUpcomingExpanded: (Boolean) -> Unit,
    setOverdueExpanded: (Boolean) -> Unit,
    onSkipTransaction: (Transaction) -> Unit = {},
    onSkipAllTransactions: (List<Transaction>) -> Unit = {}
) {
    val overdueItems = {
        overdueSection(
            baseData = baseData,
            overdue = overdue,
            showHeader = showOverdueHeader,

            onPayOrGet = onPayOrGet,
            onSkipTransaction = onSkipTransaction,
            onSkipAllTransactions = onSkipAllTransactions,
            shouldShowAccountSpecificColorInTransactions = shouldShowAccountSpecificColorInTransactions,
            setExpanded = setOverdueExpanded
        )
    }
    if (!showOverdueHeader) overdueItems()
    upcomingSection(
        baseData = baseData,
        upcoming = upcoming,
        shouldShowAccountSpecificColorInTransactions = shouldShowAccountSpecificColorInTransactions,
        onPayOrGet = onPayOrGet,
        onSkipTransaction = onSkipTransaction,
        setExpanded = setUpcomingExpanded
    )
    if (showOverdueHeader) overdueItems()

    historySection(
        baseData = baseData,

        history = history,
        shouldShowAccountSpecificColorInTransactions = shouldShowAccountSpecificColorInTransactions,
        dateDividerMarginTop = dateDividerMarginTop,
        onPayOrGet = onPayOrGet
    )

    if (
        (upcoming == null || upcoming.trns.isEmpty()) &&
        (overdue == null || overdue.trns.isEmpty()) &&
        history.isEmpty()
    ) {
        item {
            NoTransactionsEmptyState(
                emptyStateTitle = emptyStateTitle,
                emptyStateText = emptyStateText,
                emptyPicture = emptyPicture,
                actions = emptyStateActions,
            )
        }
    }

    scrollHackSpacer(
        history = history,
        upcoming = upcoming,
        overdue = overdue,
        lastItemSpacer = lastItemSpacer
    )
}

private fun LazyListScope.upcomingSection(
    baseData: AppBaseData,

    upcoming: LegacyDueSection?,
    shouldShowAccountSpecificColorInTransactions: Boolean,
    onPayOrGet: (Transaction) -> Unit,
    onSkipTransaction: (Transaction) -> Unit,
    setExpanded: (Boolean) -> Unit
) {
    if (upcoming == null) return // guard

    if (upcoming.trns.isNotEmpty()) {
        item(
            key = "upcoming_section"
        ) {
            SectionDivider(
                expanded = upcoming.expanded,
                setExpanded = setExpanded,
                title = stringRes(R.string.upcoming),
                accent = Orange,
                baseCurrency = baseData.baseCurrency,
                income = upcoming.stats.income.toDouble(),
                expenses = upcoming.stats.expense.abs().toDouble()
            )
        }

        if (upcoming.expanded) {
            trnItems(
                baseData = baseData,

                transactions = upcoming.trns,
                shouldShowAccountSpecificColorInTransactions = shouldShowAccountSpecificColorInTransactions,
                onPayOrGet = onPayOrGet,
                onSkipTransaction = onSkipTransaction
            )
        }
    }
}

private fun LazyListScope.overdueSection(
    baseData: AppBaseData,

    overdue: LegacyDueSection?,
    showHeader: Boolean,
    shouldShowAccountSpecificColorInTransactions: Boolean,
    onPayOrGet: (Transaction) -> Unit,
    onSkipTransaction: (Transaction) -> Unit,
    onSkipAllTransactions: (List<Transaction>) -> Unit,
    setExpanded: (Boolean) -> Unit
) {
    if (overdue == null) return

    if (overdue.trns.isNotEmpty()) {
        if (showHeader) {
            item(
                key = "overdue_section"
            ) {
                SectionDivider(
                    expanded = overdue.expanded,
                    setExpanded = setExpanded,
                    title = stringRes(R.string.overdue),
                    accent = Red,
                    baseCurrency = baseData.baseCurrency,
                    income = overdue.stats.income.toDouble(),
                    expenses = overdue.stats.expense.abs().toDouble()
                )
            }
        }

        if (overdue.expanded) {
            item {
                val isLightTheme = UI.colors.pure == White
                WalletButton(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    text = stringRes(R.string.skip_all),
                    wrapContentMode = false,
                    backgroundGradient = if (isLightTheme) {
                        Gradient(White, White)
                    } else {
                        Gradient(
                            Black,
                            Black
                        )
                    },
                    textStyle = UI.typo.b2.style(
                        color = if (isLightTheme) Black else White,
                        fontWeight = FontWeight.Bold
                    )
                ) {
                    onSkipAllTransactions(overdue.trns)
                }
            }

            trnItems(
                baseData = baseData,

                transactions = overdue.trns,
                shouldShowAccountSpecificColorInTransactions = shouldShowAccountSpecificColorInTransactions,
                onPayOrGet = onPayOrGet,
                onSkipTransaction = onSkipTransaction
            )
        }
    }
}

private fun LazyListScope.trnItems(
    baseData: AppBaseData,

    transactions: List<Transaction>,
    shouldShowAccountSpecificColorInTransactions: Boolean,
    onPayOrGet: (Transaction) -> Unit,
    onSkipTransaction: (Transaction) -> Unit,
) {
    items(
        items = transactions,
        key = { it.id }
    ) {
        val nav = navigation()
        TransactionItem(
            baseData = baseData,

            transaction = it,
            shouldShowAccountSpecificColorInTransactions = shouldShowAccountSpecificColorInTransactions,
            onPayOrGet = onPayOrGet,
            onSkipTransaction = onSkipTransaction
        ) { trn ->
            onTransactionClick(
                nav = nav,
                transaction = trn
            )
        }
    }
}

private fun LazyListScope.historySection(
    baseData: AppBaseData,

    history: List<TransactionHistoryItem>,
    shouldShowAccountSpecificColorInTransactions: Boolean,
    dateDividerMarginTop: Dp? = null,

    onPayOrGet: (Transaction) -> Unit
) {
    if (history.isNotEmpty()) {
        itemsIndexed(
            items = history,
            key = { _, it ->
                when (it) {
                    is Transaction -> it.id.toString()
                    is TransactionHistoryDateDivider -> it.date.toString()
                    else -> "unknown"
                }
            }
        ) { index, it ->
            when (it) {
                is Transaction -> {
                    val nav = navigation()

                    TransactionItem(
                        baseData = baseData,

                        transaction = it,
                        place = RowPlace(
                            first = history.getOrNull(index - 1) !is Transaction,
                            last = history.getOrNull(index + 1) !is Transaction,
                        ),
                        shouldShowAccountSpecificColorInTransactions = shouldShowAccountSpecificColorInTransactions,
                        onPayOrGet = onPayOrGet
                    ) { trn ->
                        onTransactionClick(
                            nav = nav,
                            transaction = trn
                        )
                    }
                }

                is TransactionHistoryDateDivider -> {
                    HistoryDateDivider(
                        date = it.date,
                        spacerTop = dateDividerMarginTop
                            ?: if (it == history.firstOrNull()) 24.dp else 32.dp,
                        baseCurrency = baseData.baseCurrency,
                        income = it.income,
                        expenses = it.expenses
                    )
                }
            }
        }
    }
}

private fun onTransactionClick(
    nav: Navigation,
    transaction: Transaction
) {
    nav.navigateTo(
        EditTransactionScreen(
            initialTransactionId = transaction.id,
            type = transaction.type
        )
    )
}

@Composable
private fun NoTransactionsEmptyState(
    emptyStateTitle: String,
    emptyStateText: String,
    emptyPicture: EmptyPictureKind,
    actions: (@Composable () -> Unit)?,
) {
    val artwork = themeArtwork(LocalPaletteId.current)
    EmptyState(
        kind = emptyPicture,
        title = emptyStateTitle,
        text = emptyStateText,
        picture = {
            if (artwork != null) {
                ThemeArtworkImage(
                    artwork = artwork,
                    modifier = Modifier
                        .size(width = 168.dp, height = 112.dp)
                        .clip(UI.shapes.r4),
                )
            } else {
                EmptyPicture(emptyPicture)
            }
        },
    ) {
        if (actions != null) {
            Spacer(Modifier.height(24.dp))
            actions()
        }
        Spacer(Modifier.height(64.dp))
    }
}

private fun LazyListScope.scrollHackSpacer(
    history: List<TransactionHistoryItem>,
    upcoming: LegacyDueSection?,
    overdue: LegacyDueSection?,

    lastItemSpacer: Dp?,
) {
    item {
        if (lastItemSpacer != null) {
            Spacer(Modifier.height(lastItemSpacer))
        } else {
            // last spacer - scroll hack
            val trnCount = history.size.plus(
                if (upcoming != null && upcoming.expanded) upcoming.trns.size else 0
            ).plus(
                if (overdue != null && overdue.expanded) overdue.trns.size else 0
            )
            if (trnCount <= 5) {
                Spacer(Modifier.height(300.dp))
            } else {
                Spacer(Modifier.height(150.dp))
            }
        }
    }
}
