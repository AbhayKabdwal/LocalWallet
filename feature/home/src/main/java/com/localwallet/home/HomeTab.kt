package com.localwallet.home

import androidx.compose.ui.graphics.Color
import com.localwallet.wallet.ui.theme.Orange
import com.localwallet.wallet.ui.theme.Green
import kotlin.math.absoluteValue
import java.time.ZoneOffset
import com.localwallet.data.model.primitive.NotBlankTrimmedString
import com.localwallet.data.model.primitive.IconAsset
import com.localwallet.data.model.primitive.ColorInt
import com.localwallet.data.model.CategoryId
import com.localwallet.data.model.Category
import kotlinx.collections.immutable.toImmutableList
import java.util.UUID
import com.localwallet.domain.theming.ThemeMode
import com.localwallet.wallet.ui.theme.components.WalletOutlinedButton
import com.localwallet.wallet.ui.theme.components.WalletButton
import com.localwallet.navigation.SmsReviewScreen
import com.localwallet.navigation.ImportScreen
import com.localwallet.navigation.EditTransactionScreen
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Arrangement
import com.localwallet.legacy.money.SafeToSpend
import com.localwallet.navigation.navigation
import androidx.compose.ui.platform.LocalContext
import com.localwallet.domain.RootScreen
import com.localwallet.home.tips.follow
import com.localwallet.home.tips.TipCard
import com.localwallet.home.tips.Tip
import java.time.LocalDate
import java.time.Instant
import com.localwallet.wallet.ui.theme.Blue
import com.localwallet.wallet.domain.data.TransactionHistoryDateDivider
import com.localwallet.legacy.datamodel.Account
import com.localwallet.base.model.TransactionType
import androidx.compose.ui.graphics.toArgb
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.localwallet.base.legacy.Theme
import com.localwallet.base.legacy.Transaction
import com.localwallet.base.legacy.TransactionHistoryItem
import com.localwallet.base.legacy.stringRes
import com.localwallet.design.api.LocalTimeConverter
import com.localwallet.design.system.themedScreenBackground
import com.localwallet.domain.theming.AppTheme
import com.localwallet.design.api.LocalTimeFormatter
import com.localwallet.design.api.LocalTimeProvider
import com.localwallet.frp.forward
import com.localwallet.frp.then2
import com.localwallet.home.Constants.SWIPE_HORIZONTAL_THRESHOLD
import com.localwallet.smsimport.ui.SmsImportBanner
import com.localwallet.home.savings.SavingsGoalsState
import com.localwallet.legacy.LocalWalletPreview
import com.localwallet.legacy.data.AppBaseData
import com.localwallet.legacy.data.BufferInfo
import com.localwallet.legacy.data.LegacyDueSection
import com.localwallet.legacy.data.model.MainTab
import com.localwallet.legacy.data.model.Month
import com.localwallet.legacy.data.model.TimePeriod
import com.localwallet.legacy.localWalletCtx
import com.localwallet.legacy.ui.component.transaction.transactions
import com.localwallet.legacy.utils.horizontalSwipeListener
import com.localwallet.legacy.utils.rememberSwipeListenerState
import com.localwallet.legacy.utils.verticalSwipeListener
import com.localwallet.navigation.WalletPreview
import com.localwallet.navigation.screenScopedViewModel
import com.localwallet.ui.R
import com.localwallet.ui.rememberScrollPositionListState
import com.localwallet.wallet.domain.data.WalletCurrency
import com.localwallet.wallet.domain.pure.data.IncomeExpensePair
import com.localwallet.wallet.ui.theme.modal.ChoosePeriodModal
import com.localwallet.wallet.ui.theme.modal.ChoosePeriodModalData
import com.localwallet.wallet.ui.theme.modal.CurrencyModal
import com.localwallet.wallet.ui.theme.modal.DeleteModal
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import java.math.BigDecimal

@ExperimentalAnimationApi
@ExperimentalFoundationApi
@Composable
fun BoxWithConstraintsScope.HomeTab() {
    val viewModel: HomeViewModel = screenScopedViewModel()
    val uiState = viewModel.uiState()

    HomeUi(uiState, viewModel::onEvent)
}

@Suppress("LongMethod")
@ExperimentalAnimationApi
@ExperimentalFoundationApi
@Composable
fun BoxWithConstraintsScope.HomeUi(
    uiState: HomeState,
    onEvent: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val walletContext = localWalletCtx()

    var currencyModalVisible by remember { mutableStateOf(false) }
    var choosePeriodModal: ChoosePeriodModalData? by remember {
        mutableStateOf(null)
    }
    var moreMenuExpanded by remember { mutableStateOf(walletContext.moreMenuExpanded) }
    var skipAllModalVisible by remember { mutableStateOf(false) }
    val setMoreMenuExpanded = { expanded: Boolean ->
        moreMenuExpanded = expanded
        walletContext.setMoreMenuExpanded(expanded)
    }

    val baseCurrency = uiState.baseData.baseCurrency

    val listState = rememberScrollPositionListState(
        key = "home_lazy_column",
        initialFirstVisibleItemIndex = walletContext.transactionsListState
            ?.firstVisibleItemIndex ?: 0,
        initialFirstVisibleItemScrollOffset = walletContext.transactionsListState
            ?.firstVisibleItemScrollOffset ?: 0
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .themedScreenBackground(listState)
            .systemBarsPadding()
            .verticalSwipeListener(
                sensitivity = Constants.SWIPE_DOWN_THRESHOLD_OPEN_MORE_MENU,
                state = rememberSwipeListenerState(),
                onSwipeDown = {
                    setMoreMenuExpanded(true)
                }
            )
            .horizontalSwipeListener(
                sensitivity = SWIPE_HORIZONTAL_THRESHOLD,
                state = rememberSwipeListenerState(),
                onSwipeLeft = {
                    walletContext.selectMainTab(MainTab.ACCOUNTS)
                },
                onSwipeRight = {
                    walletContext.selectMainTab(MainTab.ACCOUNTS)
                }
            )
    ) {
        HomeHeader(
            expanded = uiState.expanded,
            name = uiState.name,
            period = uiState.period,
            currency = baseCurrency,
            balance = uiState.balance.toDouble(),
            hideBalance = uiState.hideBalance,

            onShowMonthModal = {
                choosePeriodModal = ChoosePeriodModalData(
                    period = uiState.period
                )
            },
            onBalanceClick = {
                onEvent(HomeEvent.BalanceClick)
            },
            onHiddenBalanceClick = {
                onEvent(HomeEvent.HiddenBalanceClick)
            },
            onSelectNextMonth = {
                onEvent(HomeEvent.SelectNextMonth)
            },
            onSelectPreviousMonth = {
                onEvent(HomeEvent.SelectPreviousMonth)
            }
        )

        HomeLazyColumn(
            hideBalance = uiState.hideBalance,
            hideIncome = uiState.hideIncome,
            onSetExpand = {
                onEvent(HomeEvent.SetExpanded(it))
            },
            balance = uiState.balance,
            onOpenMoreMenu = {
                setMoreMenuExpanded(true)
            },
            onBalanceClick = {
                onEvent(HomeEvent.BalanceClick)
            },
            onHiddenBalanceClick = {
                onEvent(HomeEvent.HiddenBalanceClick)
            },
            onHiddenIncomeClick = {
                onEvent(HomeEvent.HiddenIncomeClick)
            },

            period = uiState.period,
            listState = listState,

            baseData = uiState.baseData,

            upcoming = uiState.upcoming,
            overdue = uiState.overdue,

            stats = uiState.stats,
            history = uiState.history,

            safeToSpend = uiState.safeToSpend,
            tip = uiState.tip,
            shouldShowAccountSpecificColorInTransactions = uiState.shouldShowAccountSpecificColorInTransactions,

            onPayOrGet = forward<Transaction>() then2 {
                HomeEvent.PayOrGetPlanned(it)
            } then2 onEvent,
            onCloseTip = { onEvent(HomeEvent.CloseTip(it)) },
            onTurnOffTips = { onEvent(HomeEvent.TurnOffTips) },
            onSkipTransaction = forward<Transaction>() then2 {
                HomeEvent.SkipPlanned(it)
            } then2 onEvent,
            setUpcomingExpanded = forward<Boolean>() then2 {
                HomeEvent.SetUpcomingExpanded(it)
            } then2 onEvent,
            setOverdueExpanded = forward<Boolean>() then2 {
                HomeEvent.SetOverdueExpanded(it)
            } then2 onEvent,
            onSkipAllTransactions = {
                skipAllModalVisible = true
            }
        )
    }

    MoreMenu(
        expanded = moreMenuExpanded,
        theme = uiState.theme,
        balance = uiState.balance.toDouble(),
        currency = baseCurrency,
        streak = uiState.streak,
        owedToMe = uiState.owedToMe,
        savingsGoals = SavingsGoalsState(
            goals = uiState.savingsGoals,
            currency = baseCurrency,
        ),
        onSavingsGoalEvent = { onEvent(HomeEvent.SavingsGoal(it)) },
        onSwitchTheme = {
            onEvent(HomeEvent.SwitchTheme)
        },
        setExpanded = setMoreMenuExpanded,
        onCurrencyClick = {
            currencyModalVisible = true
        }
    )

    CurrencyModal(
        title = stringResource(R.string.set_currency),
        initialCurrency = WalletCurrency.fromCode(baseCurrency),
        visible = currencyModalVisible,
        dismiss = {
            currencyModalVisible = false
        },
        onSetCurrency = forward<String>() then2 {
            HomeEvent.SetCurrency(it)
        } then2 onEvent
    )

    ChoosePeriodModal(
        modal = choosePeriodModal,
        dismiss = {
            choosePeriodModal = null
        },
        onPeriodSelected = forward<TimePeriod>() then2 {
            HomeEvent.SetPeriod(it)
        } then2 onEvent
    )

    DeleteModal(
        visible = skipAllModalVisible,
        title = stringResource(R.string.confirm_skip_all),
        description = stringResource(R.string.confirm_skip_all_description),
        dismiss = {
            skipAllModalVisible = false
        }
    ) {
        onEvent(HomeEvent.SkipAllPlanned(uiState.overdue.trns))
        skipAllModalVisible = false
    }
}

@Suppress("LongParameterList")
@ExperimentalAnimationApi
@Composable
fun HomeLazyColumn(
    hideBalance: Boolean,
    hideIncome: Boolean,
    onSetExpand: (Boolean) -> Unit,
    listState: LazyListState,
    period: TimePeriod,

    baseData: AppBaseData,
    shouldShowAccountSpecificColorInTransactions: Boolean,

    upcoming: LegacyDueSection,
    overdue: LegacyDueSection,
    balance: BigDecimal,
    stats: IncomeExpensePair,
    history: ImmutableList<TransactionHistoryItem>,

    safeToSpend: SafeToSpend?,
    tip: Tip?,

    setUpcomingExpanded: (Boolean) -> Unit,
    setOverdueExpanded: (Boolean) -> Unit,

    onOpenMoreMenu: () -> Unit,
    onBalanceClick: () -> Unit,

    onPayOrGet: (Transaction) -> Unit,
    onCloseTip: (Tip) -> Unit,
    onTurnOffTips: () -> Unit,
    onHiddenBalanceClick: () -> Unit,
    onHiddenIncomeClick: () -> Unit,
    onSkipTransaction: (Transaction) -> Unit,
    onSkipAllTransactions: (List<Transaction>) -> Unit,
    modifier: Modifier = Modifier
) {
    val walletContext = localWalletCtx()

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                onSetExpand(listState.firstVisibleItemScrollOffset == 0)
                return super.onPostScroll(consumed, available, source)
            }
        }
    }

    val spending = remember(history) {
        spendingByDay(history.filterIsInstance<TransactionHistoryDateDivider>().map { it.date to it.expenses })
    }
    val timeProvider = LocalTimeProvider.current
    val timeConverter = LocalTimeConverter.current
    val timeFormatter = LocalTimeFormatter.current
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection)
            .testTag("home_lazy_column"),
        state = listState
    ) {
        item {
            CashFlowInfo(
                currency = baseData.baseCurrency,
                balance = balance.toDouble(),

                hideBalance = hideBalance,

                monthlyIncome = stats.income.toDouble(),
                monthlyExpenses = stats.expense.toDouble(),

                onOpenMoreMenu = onOpenMoreMenu,
                onBalanceClick = onBalanceClick,
                onHiddenBalanceClick = onHiddenBalanceClick,
                spending = spending,
                hideIncome = hideIncome,
                onHiddenIncomeClick = onHiddenIncomeClick
            )
        }
        item {
            SmsImportBanner()
        }

        if (safeToSpend != null) {
            item {
                Spacer(Modifier.height(16.dp))
                SafeToSpendCard(
                    safe = safeToSpend,
                    currency = baseData.baseCurrency,
                    overdue = overdue,
                    setOverdueExpanded = setOverdueExpanded,
                )
            }
        }

        // Late payments matter more than advice, so a tip waits until they are dealt with.
        if (tip != null && (overdue.trns.isEmpty() || !tip.closable)) {
            item {
                val nav = navigation()
                val rootScreen = LocalContext.current as? RootScreen
                Spacer(Modifier.height(16.dp))
                TipCard(
                    tip = tip,
                    onAction = {
                        rootScreen?.let { tip.follow(nav, walletContext, it) }
                        onCloseTip(tip)
                    },
                    onClose = { onCloseTip(tip) },
                    onTurnOff = onTurnOffTips,
                )
            }
        }

        transactions(
            baseData = baseData,
            upcoming = upcoming,
            setUpcomingExpanded = setUpcomingExpanded,
            overdue = overdue,
            setOverdueExpanded = setOverdueExpanded,
            history = history,
            onPayOrGet = onPayOrGet,
            emptyStateTitle = stringRes(R.string.no_transactions),
            emptyStateText = stringRes(
                R.string.no_transactions_description,
                period.toDisplayLong(
                    startDateOfMonth = walletContext.startDayOfMonth,
                    timeProvider = timeProvider,
                    timeConverter = timeConverter,
                    timeFormatter = timeFormatter,
                )
            ),
            shouldShowAccountSpecificColorInTransactions = shouldShowAccountSpecificColorInTransactions,
            onSkipTransaction = onSkipTransaction,
            onSkipAllTransactions = onSkipAllTransactions,
            showOverdueHeader = safeToSpend == null,
            // Nothing was ever added: also offer the ways to start with more than one.
            emptyStateActions = { HomeEmptyStateActions(firstUse = tip == Tip.StartingBalance) },
        )
    }
}

@Composable
private fun HomeEmptyStateActions(firstUse: Boolean) {
    val nav = navigation()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        WalletButton(
            text = stringResource(R.string.add_transaction),
            iconStart = R.drawable.ic_plus,
        ) {
            nav.navigateTo(EditTransactionScreen(initialTransactionId = null, type = TransactionType.EXPENSE))
        }
        if (firstUse) {
            WalletOutlinedButton(
                text = stringResource(R.string.import_data),
                iconStart = R.drawable.ic_export_csv,
            ) {
                nav.navigateTo(ImportScreen(launchedFromOnboarding = false))
            }
            WalletOutlinedButton(
                text = stringResource(R.string.tip_messages_title),
                iconStart = R.drawable.ic_vue_messages_msgs,
            ) {
                nav.navigateTo(SmsReviewScreen)
            }
        }
    }
}

private fun sampleHomeState(): HomeState = HomeState(
    theme = Theme.AUTO,
    name = "",
    baseData = AppBaseData(
        baseCurrency = "",
        accounts = persistentListOf(),
        categories = persistentListOf()
    ),
    balance = BigDecimal.ZERO,
    buffer = BufferInfo(
        amount = BigDecimal.ZERO,
        bufferDiff = BigDecimal.ZERO,
    ),
    safeToSpend = SafeToSpend(today = 24.5, leftThisMonth = 196.0, bills = 60.0, daysLeft = 8),
    tip = null,
    streak = 0,
    owedToMe = null,
    history = persistentListOf(),
    stats = IncomeExpensePair.zero(),
    upcoming = LegacyDueSection(
        trns = persistentListOf(),
        stats = IncomeExpensePair.zero(),
        expanded = false,
    ),
    overdue = LegacyDueSection(
        trns = persistentListOf(),
        stats = IncomeExpensePair.zero(),
        expanded = false,
    ),
    period = TimePeriod(month = Month.monthsList().first(), year = 2023),
    hideBalance = false,
    hideIncome = false,
    expanded = false,
    savingsGoals = persistentListOf(),
    shouldShowAccountSpecificColorInTransactions = false
)

@Suppress("MagicNumber")
private fun sampleHomeStateWithData(): HomeState {
    val account = Account(name = "Everyday", currency = "EUR", color = Blue.toArgb())
    fun category(name: String, icon: String, color: Color) = Category(
        name = NotBlankTrimmedString.unsafe(name),
        color = ColorInt(color.toArgb()),
        icon = IconAsset.unsafe(icon),
        id = CategoryId(UUID.nameUUIDFromBytes(name.toByteArray())),
        orderNum = 0.0,
    )
    val food = category("Food", "groceries", Green)
    val games = category("Fun", "game", Orange)
    fun transaction(day: Int, title: String?, amount: Double, category: Category? = null) = Transaction(
        accountId = account.id,
        type = if (amount > 0) TransactionType.INCOME else TransactionType.EXPENSE,
        amount = amount.absoluteValue.toBigDecimal(),
        title = title,
        categoryId = category?.id?.value,
        dateTime = LocalDate.of(2023, 1, day).atTime(10, 0).toInstant(ZoneOffset.UTC),
    )
    fun day(day: Int, income: Double, expenses: Double) =
        TransactionHistoryDateDivider(LocalDate.of(2023, 1, day), income, expenses)
    return sampleHomeState().copy(
        expanded = true,
        baseData = AppBaseData(
            baseCurrency = "EUR",
            accounts = persistentListOf(account),
            categories = persistentListOf(food, games),
        ),
        balance = 12480.5.toBigDecimal(),
        stats = IncomeExpensePair(
            income = 2100.toBigDecimal(),
            expense = 840.25.toBigDecimal(),
        ),
        history = persistentListOf(
            day(12, 2100.0, 82.7),
            transaction(12, "Groceries", -64.2, food),
            transaction(12, null, -18.5, games),
            transaction(12, "Salary", 2100.0),
            day(9, 0.0, 137.55),
            transaction(9, "Dinner with everyone from work and their families", -137.55, food),
            day(2, 0.0, 620.0),
            transaction(2, "Rent", -620.0),
        ),
    )
}

/** Everything Home can show at once: a shortfall, late payments and a tip waiting its turn. */
private fun sampleBusyHomeState(): HomeState = sampleHomeStateWithData().let { state ->
    val late = state.history.filterIsInstance<Transaction>().map {
        it.copy(id = UUID(0, 1), dateTime = null, dueDate = Instant.parse("2023-01-02T10:00:00Z"))
    }
    state.copy(
        safeToSpend = SafeToSpend(today = 0.0, leftThisMonth = -2668.0, bills = 3168.0, daysLeft = 3),
        tip = Tip.Messages,
        overdue = LegacyDueSection(
            trns = late.take(1).toImmutableList(),
            stats = IncomeExpensePair(income = 72000.toBigDecimal(), expense = 3168.toBigDecimal()),
            expanded = false,
        ),
    )
}

@ExperimentalAnimationApi
@ExperimentalFoundationApi
@Preview
@Composable
private fun BoxWithConstraintsScope.PreviewHomeTab(isDark: Boolean = false) {
    WalletPreview(isDark) {
        HomeUi(
            uiState = sampleHomeState(),
            onEvent = {}
        )
    }
}

/** For screenshot testing */
@OptIn(ExperimentalFoundationApi::class, ExperimentalAnimationApi::class)
@Composable
fun HomeUiTest(isDark: Boolean) {
    val theme = when (isDark) {
        true -> Theme.DARK
        false -> Theme.LIGHT
    }
    LocalWalletPreview(theme) {
        PreviewHomeTab(isDark)
    }
}

/**
 * For screenshot testing the real home screen under a specific [AppTheme] -
 * the new palette (bridged into the legacy accents) and the chosen depth
 * (glow / gradient intensity), so palette and Depth changes can be compared
 * on the actual home screen rather than only the Appearance preview.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalAnimationApi::class)
@Composable
fun HomeUiTestThemed(theme: AppTheme) {
    // Render HomeUi directly under LocalWalletPreview(appTheme) so the palette and
    // the Depth (emphasis) locals come from `theme`. Going through PreviewHomeTab
    // would re-wrap the content in WalletPreview(isDark) -> WalletMaterial3Theme with
    // the default AppTheme, which resets the emphasis local back to Subtle.
    LocalWalletPreview(appTheme = theme) {
        HomeUi(
            uiState = sampleHomeStateWithData(),
            onEvent = {},
        )
    }
}

/** For screenshot testing Home with [busy] everything on it, or as a new user sees it. */
@OptIn(ExperimentalFoundationApi::class, ExperimentalAnimationApi::class)
@Composable
fun HomeUiTestContent(busy: Boolean) {
    LocalWalletPreview(appTheme = AppTheme.Default.copy(mode = ThemeMode.Light)) {
        HomeUi(
            uiState = if (busy) {
                sampleBusyHomeState()
            } else {
                sampleHomeStateWithData().copy(
                    history = persistentListOf(),
                    balance = BigDecimal.ZERO,
                    stats = IncomeExpensePair.zero(),
                    safeToSpend = null,
                    tip = Tip.StartingBalance,
                )
            },
            onEvent = {},
        )
    }
}
