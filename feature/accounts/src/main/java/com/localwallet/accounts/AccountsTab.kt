package com.localwallet.accounts

import com.localwallet.ui.component.filledTo
import com.localwallet.data.model.CreditCard
import java.time.LocalDate
import java.time.format.FormatStyle
import java.time.format.DateTimeFormatter
import com.localwallet.legacy.utils.format
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Box
import com.localwallet.design.api.LocalTimeProvider
import com.localwallet.legacy.money.CreditCardStatus
import com.localwallet.design.system.themedHeaderSpace
import com.localwallet.legacy.ui.component.IncomeExpensesRow
import com.localwallet.legacy.ui.component.ItemBadge
import com.localwallet.wallet.ui.theme.Red
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.localwallet.base.legacy.Theme
import com.localwallet.data.model.Account
import com.localwallet.data.model.AccountId
import com.localwallet.data.model.primitive.AssetCode
import com.localwallet.data.model.primitive.ColorInt
import com.localwallet.data.model.primitive.IconAsset
import com.localwallet.data.model.primitive.NotBlankTrimmedString
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.design.system.themedScreenBackground
import com.localwallet.domain.theming.AppTheme
import com.localwallet.legacy.LocalWalletPreview
import com.localwallet.legacy.data.model.AccountData
import com.localwallet.legacy.utils.clickableNoIndication
import com.localwallet.legacy.utils.horizontalSwipeListener
import com.localwallet.legacy.utils.rememberInteractionSource
import com.localwallet.legacy.utils.rememberSwipeListenerState
import com.localwallet.navigation.TransactionsScreen
import com.localwallet.navigation.navigation
import com.localwallet.navigation.screenScopedViewModel
import com.localwallet.ui.R
import com.localwallet.ui.rememberScrollPositionListState
import com.localwallet.wallet.ui.theme.Green
import com.localwallet.wallet.ui.theme.GreenLight
import com.localwallet.wallet.ui.theme.components.BalanceRow
import com.localwallet.wallet.ui.theme.components.BalanceRowMini
import com.localwallet.wallet.ui.theme.components.ReorderButton
import com.localwallet.wallet.ui.theme.components.ReorderModalSingleType
import com.localwallet.wallet.ui.theme.toComposeColor
import kotlinx.collections.immutable.persistentListOf
import java.util.UUID

@Composable
fun BoxWithConstraintsScope.AccountsTab() {
    val viewModel: AccountsViewModel = screenScopedViewModel()
    val uiState = viewModel.uiState()

    UI(
        state = uiState,
        onEvent = viewModel::onEvent
    )
}

@Composable
private fun BoxWithConstraintsScope.UI(
    state: AccountsState,
    onEvent: (AccountsEvent) -> Unit = {}
) {
    val nav = navigation()
    val walletContext = com.localwallet.legacy.localWalletCtx()
    var listState = rememberLazyListState()
    if (!state.accountsData.isEmpty()) {
        listState = rememberScrollPositionListState(
            key = "accounts_lazy_column",
            initialFirstVisibleItemIndex = walletContext.accountsListState?.firstVisibleItemIndex ?: 0,
            initialFirstVisibleItemScrollOffset = walletContext.accountsListState?.firstVisibleItemScrollOffset
                ?: 0
        )
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .themedScreenBackground(listState)
            .statusBarsPadding()
            .navigationBarsPadding()
            .horizontalSwipeListener(
                sensitivity = 200,
                state = rememberSwipeListenerState(),
                onSwipeLeft = {
                    walletContext.selectMainTab(com.localwallet.legacy.data.model.MainTab.HOME)
                },
                onSwipeRight = {
                    walletContext.selectMainTab(com.localwallet.legacy.data.model.MainTab.HOME)
                }
            ),
        state = listState
    ) {
        item {
            Column {
            Spacer(Modifier.height(32.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.width(24.dp))

                Column {
                    Text(
                        text = stringResource(R.string.accounts),
                        style = UI.typo.b1.style(
                            color = UI.colors.pureInverse,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                }

                Spacer(Modifier.weight(1f))

                ReorderButton {
                    onEvent(
                        AccountsEvent.OnReorderModalVisible(reorderVisible = true)
                    )
                }

                Spacer(Modifier.width(24.dp))
            }
            Spacer(Modifier.height(themedHeaderSpace()))
            if (!state.hideTotalBalance) {
                Column {
                    Spacer(Modifier.height(16.dp))
                    IncomeExpensesRow(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        currency = state.baseCurrency,
                        incomeLabel = stringResource(id = R.string.total_balance),
                        income = state.totalBalanceWithoutExcluded.toDoubleOrNull() ?: 0.00,
                        expensesLabel = stringResource(id = R.string.total_balance_excluded),
                        expenses = state.totalBalanceWithExcluded.toDoubleOrNull() ?: 0.00
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
            }
        }
        items(state.accountsData) {
            Spacer(Modifier.height(16.dp))
            AccountCard(
                baseCurrency = state.baseCurrency,
                accountData = it,
                compactModeEnabled = state.compactAccountsModeEnabled,
                onBalanceClick = {
                    nav.navigateTo(
                        TransactionsScreen(
                            accountId = it.account.id.value,
                            categoryId = null
                        )
                    )
                }
            ) {
                nav.navigateTo(
                    TransactionsScreen(
                        accountId = it.account.id.value,
                        categoryId = null
                    )
                )
            }
        }

        item {
            Spacer(Modifier.height(150.dp)) // scroll hack
        }
    }

    ReorderModalSingleType(
        visible = state.reorderVisible,
        initialItems = state.accountsData,
        dismiss = {
            onEvent(AccountsEvent.OnReorderModalVisible(reorderVisible = false))
        },
        onReordered = {
            onEvent(AccountsEvent.OnReorder(reorderedList = it))
        }
    ) { _, item ->
        Text(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 24.dp)
                .padding(vertical = 8.dp),
            text = item.account.name.value,
            style = UI.typo.b1.style(
                color = item.account.color.value.toComposeColor(),
                fontWeight = FontWeight.Bold
            )
        )
    }
}

@Composable
private fun AccountCard(
    baseCurrency: String,
    accountData: AccountData,
    compactModeEnabled: Boolean,
    onBalanceClick: () -> Unit,
    onClick: () -> Unit
) {
    val account = accountData.account
    val currency = account.asset.code

    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(UI.shapes.r4)
            .background(UI.colors.medium)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        AccountHeader(
            accountData = accountData,
            currency = currency,
            baseCurrency = baseCurrency,
            onBalanceClick = onBalanceClick
        )

        accountData.card?.let { CreditCardInfo(it, currency) }

        if (!compactModeEnabled) {
            Spacer(Modifier.height(16.dp))

            IncomeExpensesRow(
                currency = currency,
                incomeLabel = stringResource(R.string.month_income),
                income = accountData.monthlyIncome,
                incomeColor = Green,
                expensesLabel = stringResource(R.string.month_expenses),
                expenses = accountData.monthlyExpenses,
                expensesColor = Red,
            )
        }
    }
}

@Composable
private fun CreditCardInfo(card: CreditCardStatus, currency: String) {
    fun money(amount: Double) = "${amount.format(currency)} $currency"
    val today = LocalTimeProvider.current.localDateNow()
    val dueDate = card.dueDate
    val overdue = dueDate != null && dueDate < today && card.due > 0

    Spacer(Modifier.height(12.dp))
    Box(
        Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(UI.shapes.rFull)
            .background(UI.colors.pure)
    ) {
        Box(
            Modifier
                .fillMaxWidth(filledTo(card.used).coerceIn(0f, 1f))
                .fillMaxHeight()
                .background(UI.colors.primary)
        )
    }
    Spacer(Modifier.height(8.dp))
    Text(
        text = stringResource(R.string.credit_card_owed, money(card.owed), money(card.available)),
        style = UI.typo.nC.style(color = UI.colors.gray, fontWeight = FontWeight.Medium)
    )
    if (dueDate != null) {
        val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(dueDate)
        Text(
            text = when {
                card.due <= 0 -> stringResource(R.string.credit_card_nothing_due)
                overdue -> stringResource(R.string.credit_card_overdue, money(card.due), date)
                else -> stringResource(R.string.credit_card_due, money(card.due), date)
            },
            style = UI.typo.nC.style(
                color = if (overdue) UI.colors.red else UI.colors.pureInverse,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

@Composable
private fun AccountHeader(
    accountData: AccountData,
    currency: String,
    baseCurrency: String,
    onBalanceClick: () -> Unit
) {
    val account = accountData.account

    Row(verticalAlignment = Alignment.CenterVertically) {
        ItemBadge(
            color = account.color.value.toComposeColor(),
            iconName = account.icon?.id,
            defaultIcon = R.drawable.ic_custom_account_s,
        )

        Spacer(Modifier.width(12.dp))

        Text(
            modifier = Modifier.weight(1f, fill = false),
            text = account.name.value,
            style = UI.typo.b2.style(
                color = UI.colors.pureInverse,
                fontWeight = FontWeight.Bold
            )
        )

        if (!account.includeInBalance) {
            Spacer(Modifier.width(8.dp))

            Text(
                text = stringResource(R.string.excluded),
                style = UI.typo.c.style(color = UI.colors.gray)
            )
        }
    }

    Spacer(Modifier.height(12.dp))

    BalanceRow(
        modifier = Modifier.clickableNoIndication(rememberInteractionSource()) {
            onBalanceClick()
        },
        currency = currency,
        balance = accountData.balance,
        balanceFontSize = 28.sp,
        currencyFontSize = 28.sp
    )

    val inBaseCurrency = accountData.balanceBaseCurrency
    if (currency != baseCurrency && inBaseCurrency != null) {
        BalanceRowMini(
            modifier = Modifier
                .clickableNoIndication(rememberInteractionSource()) {
                    onBalanceClick()
                }
                .testTag("baseCurrencyEquivalent"),
            textColor = UI.colors.gray,
            currency = baseCurrency,
            balance = inBaseCurrency
        )
    }
}

@Preview
@Composable
private fun PreviewAccountsTabCompactModeDisabled(theme: Theme = Theme.LIGHT) {
    LocalWalletPreview(theme = theme) {
        val acc1 = Account(
            id = AccountId(UUID.randomUUID()),
            name = NotBlankTrimmedString.unsafe("Phyre"),
            color = ColorInt(Green.toArgb()),
            asset = AssetCode.unsafe("USD"),
            icon = null,
            includeInBalance = true,
            orderNum = 0.0,
        )

        val acc2 = Account(
            id = AccountId(UUID.randomUUID()),
            name = NotBlankTrimmedString.unsafe("DSK"),
            color = ColorInt(GreenLight.toArgb()),
            asset = AssetCode.unsafe("USD"),
            icon = null,
            includeInBalance = true,
            orderNum = 0.0,
        )

        val acc3 = Account(
            id = AccountId(UUID.randomUUID()),
            name = NotBlankTrimmedString.unsafe("Revolut"),
            color = ColorInt(Green.toArgb()),
            asset = AssetCode.unsafe("USD"),
            icon = IconAsset.unsafe("revolut"),
            includeInBalance = true,
            orderNum = 0.0,
        )

        val acc4 = Account(
            id = AccountId(UUID.randomUUID()),
            name = NotBlankTrimmedString.unsafe("Cash"),
            color = ColorInt(Green.toArgb()),
            asset = AssetCode.unsafe("USD"),
            icon = IconAsset.unsafe("cash"),
            includeInBalance = true,
            orderNum = 0.0,
        )
        val state = AccountsState(
            baseCurrency = "BGN",
            accountsData = persistentListOf(
                AccountData(
                    account = acc1,
                    balance = 2125.0,
                    balanceBaseCurrency = null,
                    monthlyExpenses = 920.0,
                    monthlyIncome = 3045.0
                ),
                AccountData(
                    account = acc2,
                    balance = 12125.21,
                    balanceBaseCurrency = null,
                    monthlyExpenses = 1350.50,
                    monthlyIncome = 8000.48
                ),
                AccountData(
                    account = acc3,
                    balance = 1200.0,
                    balanceBaseCurrency = 1979.64,
                    monthlyExpenses = 750.0,
                    monthlyIncome = 1000.30
                ),
                AccountData(
                    account = acc4,
                    balance = 820.0,
                    balanceBaseCurrency = null,
                    monthlyExpenses = 340.0,
                    monthlyIncome = 400.0
                ),
            ),
            totalBalanceWithExcluded = "25.54",
            totalBalanceWithExcludedText = "BGN 25.54",
            totalBalanceWithoutExcluded = "25.54",
            totalBalanceWithoutExcludedText = "BGN 25.54",
            reorderVisible = false,
            compactAccountsModeEnabled = false,
            hideTotalBalance = false
        )
        UI(state = state)
    }
}

@Preview
@Composable
private fun PreviewAccountsTabCompactModeEnabled(theme: Theme = Theme.LIGHT) {
    LocalWalletPreview(theme = theme) {
        val acc1 = Account(
            id = AccountId(UUID.randomUUID()),
            name = NotBlankTrimmedString.unsafe("Phyre"),
            color = ColorInt(Green.toArgb()),
            asset = AssetCode.unsafe("USD"),
            icon = null,
            includeInBalance = true,
            orderNum = 0.0,
        )

        val acc2 = Account(
            id = AccountId(UUID.randomUUID()),
            name = NotBlankTrimmedString.unsafe("DSK"),
            color = ColorInt(GreenLight.toArgb()),
            asset = AssetCode.unsafe("USD"),
            icon = null,
            includeInBalance = true,
            orderNum = 0.0,
        )

        val acc3 = Account(
            id = AccountId(UUID.randomUUID()),
            name = NotBlankTrimmedString.unsafe("Revolut"),
            color = ColorInt(Green.toArgb()),
            asset = AssetCode.unsafe("USD"),
            icon = IconAsset.unsafe("revolut"),
            includeInBalance = true,
            orderNum = 0.0,
        )

        val acc4 = Account(
            id = AccountId(UUID.randomUUID()),
            name = NotBlankTrimmedString.unsafe("Cash"),
            color = ColorInt(Green.toArgb()),
            asset = AssetCode.unsafe("USD"),
            icon = IconAsset.unsafe("cash"),
            includeInBalance = true,
            orderNum = 0.0,
        )
        val state = AccountsState(
            baseCurrency = "BGN",
            accountsData = persistentListOf(
                AccountData(
                    account = acc1,
                    balance = 2125.0,
                    balanceBaseCurrency = null,
                    monthlyExpenses = 920.0,
                    monthlyIncome = 3045.0
                ),
                AccountData(
                    account = acc2,
                    balance = 12125.21,
                    balanceBaseCurrency = null,
                    monthlyExpenses = 1350.50,
                    monthlyIncome = 8000.48
                ),
                AccountData(
                    account = acc3,
                    balance = 1200.0,
                    balanceBaseCurrency = 1979.64,
                    monthlyExpenses = 750.0,
                    monthlyIncome = 1000.30
                ),
                AccountData(
                    account = acc4,
                    balance = 820.0,
                    balanceBaseCurrency = null,
                    monthlyExpenses = 340.0,
                    monthlyIncome = 400.0
                ),
            ),
            totalBalanceWithExcluded = "25.54",
            totalBalanceWithExcludedText = "BGN 25.54",
            totalBalanceWithoutExcluded = "25.54",
            totalBalanceWithoutExcludedText = "BGN 25.54",
            reorderVisible = false,
            compactAccountsModeEnabled = true,
            hideTotalBalance = false
        )
        UI(state = state)
    }
}

/** For screen shot testing **/
@Composable
fun AccountsTabNonCompactUITest(dark: Boolean) {
    val theme = when (dark) {
        true -> Theme.DARK
        false -> Theme.LIGHT
    }
    PreviewAccountsTabCompactModeDisabled(theme)
}

/** For screen shot testing **/
@Composable
fun AccountsTabCompactUITest(dark: Boolean) {
    val theme = when (dark) {
        true -> Theme.DARK
        false -> Theme.LIGHT
    }
    PreviewAccountsTabCompactModeEnabled(theme)
}

/** For screenshot testing the picture themes on the accounts header. */
@Composable
fun AccountsTabThemedUITest(theme: AppTheme) {
    LocalWalletPreview(appTheme = theme) {
        val acc1 = Account(
            id = AccountId(UUID.randomUUID()),
            name = NotBlankTrimmedString.unsafe("Cash"),
            color = ColorInt(Green.toArgb()),
            asset = AssetCode.unsafe("USD"),
            icon = IconAsset.unsafe("cash"),
            includeInBalance = true,
            orderNum = 0.0,
        )
        val acc2 = Account(
            id = AccountId(UUID.randomUUID()),
            name = NotBlankTrimmedString.unsafe("Revolut"),
            color = ColorInt(Green.toArgb()),
            asset = AssetCode.unsafe("USD"),
            icon = IconAsset.unsafe("revolut"),
            includeInBalance = true,
            orderNum = 1.0,
        )
        val state = AccountsState(
            baseCurrency = "USD",
            accountsData = persistentListOf(
                AccountData(
                    account = acc1,
                    balance = 2125.0,
                    balanceBaseCurrency = null,
                    monthlyExpenses = 920.0,
                    monthlyIncome = 3045.0,
                ),
                AccountData(
                    account = acc2,
                    balance = 12125.21,
                    balanceBaseCurrency = null,
                    monthlyExpenses = 1350.50,
                    monthlyIncome = 8000.48,
                ),
            ),
            totalBalanceWithExcluded = "14250.21",
            totalBalanceWithExcludedText = "USD 14250.21",
            totalBalanceWithoutExcluded = "14250.21",
            totalBalanceWithoutExcludedText = "USD 14250.21",
            reorderVisible = false,
            compactAccountsModeEnabled = false,
            hideTotalBalance = false,
        )
        UI(state = state)
    }
}
/** For screenshot testing what a credit card looks like in the list. */
@Composable
fun AccountsTabCreditCardUITest() {
    LocalWalletPreview {
        val card = Account(
            id = AccountId(UUID.randomUUID()),
            name = NotBlankTrimmedString.unsafe("Travel card"),
            color = ColorInt(Green.toArgb()),
            asset = AssetCode.unsafe("USD"),
            icon = IconAsset.unsafe("cash"),
            includeInBalance = true,
            orderNum = 0.0,
            card = CreditCard(limit = 2000.0, statementDay = 5, dueDay = 25),
        )
        val status = CreditCardStatus(
            limit = 2000.0,
            owed = 740.0,
            due = 500.0,
            dueDate = LocalDate.of(2026, 1, 25),
        )
        fun data(account: Account, status: CreditCardStatus) = AccountData(
            account = account,
            balance = 0.0 - status.owed,
            balanceBaseCurrency = null,
            monthlyExpenses = 240.0,
            monthlyIncome = 0.0,
            card = status,
        )
        UI(
            state = AccountsState(
                baseCurrency = "USD",
                accountsData = persistentListOf(
                    data(card, status),
                    data(
                        card.copy(id = AccountId(UUID.randomUUID()), orderNum = 1.0),
                        status.copy(owed = 0.0, due = 0.0, dueDate = null),
                    ),
                ),
                totalBalanceWithExcluded = "-740.00",
                totalBalanceWithExcludedText = "USD -740.00",
                totalBalanceWithoutExcluded = "-740.00",
                totalBalanceWithoutExcludedText = "USD -740.00",
                reorderVisible = false,
                compactAccountsModeEnabled = false,
                hideTotalBalance = false,
            ),
        )
    }
}
