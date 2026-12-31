package com.localwallet.home

import com.localwallet.base.legacy.SharedPrefs
import com.localwallet.legacy.money.SafeToSpendUseCase
import com.localwallet.legacy.money.SafeToSpend
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.localwallet.base.legacy.Theme
import com.localwallet.base.legacy.Transaction
import com.localwallet.base.legacy.TransactionHistoryItem
import com.localwallet.base.time.TimeConverter
import com.localwallet.base.time.TimeProvider
import com.localwallet.data.repository.CategoryRepository
import com.localwallet.data.repository.mapper.TransactionMapper
import com.localwallet.domain.features.Features
import com.localwallet.domain.theming.ThemeMode
import com.localwallet.domain.theming.ThemeRepository
import com.localwallet.frp.fixUnit
import com.localwallet.frp.then
import com.localwallet.frp.thenInvokeAfter
import com.localwallet.home.tips.Tip
import com.localwallet.home.tips.TipsRepository
import com.localwallet.home.savings.SavingsGoalEvent
import com.localwallet.home.savings.SavingsGoalRepository
import com.localwallet.home.savings.SavingsGoalUi
import com.localwallet.legacy.LocalWalletCtx
import com.localwallet.legacy.data.AppBaseData
import com.localwallet.legacy.data.BufferInfo
import com.localwallet.legacy.data.LegacyDueSection
import com.localwallet.legacy.data.model.MainTab
import com.localwallet.legacy.data.model.TimePeriod
import com.localwallet.legacy.data.model.toUTCCloseTimeRange
import com.localwallet.legacy.datamodel.Account
import com.localwallet.legacy.datamodel.Settings
import com.localwallet.legacy.datamodel.temp.toLegacyDomain
import com.localwallet.legacy.domain.action.settings.UpdateSettingsAct
import com.localwallet.legacy.domain.action.viewmodel.home.ShouldHideIncomeAct
import com.localwallet.legacy.utils.dateNowLocal
import com.localwallet.legacy.utils.ioThread
import com.localwallet.navigation.BalanceScreen
import com.localwallet.navigation.MainScreen
import com.localwallet.navigation.Navigation
import com.localwallet.ui.ComposeViewModel
import com.localwallet.wallet.domain.action.account.AccountsAct
import com.localwallet.wallet.domain.action.global.StartDayOfMonthAct
import com.localwallet.wallet.domain.action.settings.CalcBufferDiffAct
import com.localwallet.wallet.domain.action.settings.SettingsAct
import com.localwallet.wallet.domain.action.transaction.HistoryWithDateDivsAct
import com.localwallet.wallet.domain.action.viewmodel.home.HasTrnsAct
import com.localwallet.wallet.domain.action.viewmodel.home.OverdueAct
import com.localwallet.wallet.domain.action.viewmodel.home.ShouldHideBalanceAct
import com.localwallet.wallet.domain.action.viewmodel.home.UpcomingAct
import com.localwallet.wallet.domain.action.viewmodel.home.UpdateAccCacheAct
import com.localwallet.wallet.domain.action.viewmodel.home.UpdateCategoriesCacheAct
import com.localwallet.wallet.domain.action.wallet.CalcIncomeExpenseAct
import com.localwallet.wallet.domain.action.wallet.CalcWalletBalanceAct
import com.localwallet.wallet.domain.deprecated.logic.PlannedPaymentsLogic
import com.localwallet.wallet.domain.pure.data.ClosedTimeRange
import com.localwallet.wallet.domain.pure.data.IncomeExpensePair
import com.localwallet.domain.usecase.owed.MoneyOwedUseCase
import com.localwallet.domain.usecase.streak.StreakUseCase
import com.localwallet.legacy.utils.format
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

@Stable
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val walletContext: LocalWalletCtx,
    private val nav: Navigation,
    private val plannedPaymentsLogic: PlannedPaymentsLogic,
    private val tipsRepository: TipsRepository,
    private val historyWithDateDivsAct: HistoryWithDateDivsAct,
    private val calcIncomeExpenseAct: CalcIncomeExpenseAct,
    private val calcWalletBalanceAct: CalcWalletBalanceAct,
    private val settingsAct: SettingsAct,
    private val accountsAct: AccountsAct,
    private val categoryRepository: CategoryRepository,
    private val calcBufferDiffAct: CalcBufferDiffAct,
    private val upcomingAct: UpcomingAct,
    private val overdueAct: OverdueAct,
    private val hasTrnsAct: HasTrnsAct,
    private val startDayOfMonthAct: StartDayOfMonthAct,
    private val shouldHideBalanceAct: ShouldHideBalanceAct,
    private val shouldHideIncomeAct: ShouldHideIncomeAct,
    private val updateSettingsAct: UpdateSettingsAct,
    private val updateAccCacheAct: UpdateAccCacheAct,
    private val updateCategoriesCacheAct: UpdateCategoriesCacheAct,
    private val transactionMapper: TransactionMapper,
    private val timeProvider: TimeProvider,
    private val timeConverter: TimeConverter,
    private val features: Features,
    private val savingsGoalRepository: SavingsGoalRepository,
    private val themeRepository: ThemeRepository,
    private val safeToSpendUseCase: SafeToSpendUseCase,
    private val streakUseCase: StreakUseCase,
    private val moneyOwed: MoneyOwedUseCase,
    private val sharedPrefs: SharedPrefs,
    private val memory: HomeMemory,
) : ComposeViewModel<HomeState, HomeEvent>() {
    private val before = memory.recall(walletContext.selectedPeriod)

    /** Whether everything on the page is loaded, now or [before]. */
    private var complete = before != null

    private var currentTheme by mutableStateOf(Theme.AUTO)
    private var name by mutableStateOf(before?.name.orEmpty())
    private var period by mutableStateOf(walletContext.selectedPeriod)
    private var baseData by mutableStateOf(
        before?.baseData ?: AppBaseData(
            baseCurrency = "",
            accounts = persistentListOf(),
            categories = persistentListOf()
        )
    )
    private var history by mutableStateOf(before?.history ?: persistentListOf())
    private var stats by mutableStateOf(before?.stats ?: IncomeExpensePair.zero())
    private var balance by mutableStateOf(before?.balance ?: BigDecimal.ZERO)
    private var buffer by mutableStateOf(
        before?.buffer ?: BufferInfo(
            amount = BigDecimal.ZERO,
            bufferDiff = BigDecimal.ZERO,
        )
    )
    private var upcoming by mutableStateOf(
        before?.upcoming ?: LegacyDueSection(
            trns = persistentListOf(),
            stats = IncomeExpensePair.zero(),
            expanded = false,
        )
    )
    private var overdue by mutableStateOf(
        before?.overdue ?: LegacyDueSection(
            trns = persistentListOf(),
            stats = IncomeExpensePair.zero(),
            expanded = false,
        )
    )
    private var safeToSpend by mutableStateOf(before?.safeToSpend)
    private var tip by mutableStateOf(before?.tip)
    private var streak by mutableStateOf(before?.streak ?: 0)
    private var owedToMe by mutableStateOf(before?.owedToMe)
    private var hideBalance by mutableStateOf(
        // Not from before: it may have been turned on since.
        sharedPrefs.getBoolean(SharedPrefs.HIDE_CURRENT_BALANCE, false)
    )
    private var hideIncome by mutableStateOf(sharedPrefs.getBoolean(SharedPrefs.HIDE_INCOME, false))
    private var expanded by mutableStateOf(before?.expanded ?: true)

    @Composable
    override fun uiState(): HomeState {
        LaunchedEffect(Unit) {
            start()
        }

        return HomeState(
            theme = getTheme(),
            name = getName(),
            period = getPeriod(),
            baseData = getBaseData(),
            history = getHistory(),
            stats = getStats(),
            balance = getBalance(),
            buffer = getBuffer(),
            savingsGoals = getSavingsGoals(),
            upcoming = getUpcoming(),
            overdue = getOverdue(),
            // It is about today, so it has no place next to another month's figures.
            safeToSpend = safeToSpend.takeIf {
                !hideBalance && period == TimePeriod.currentMonth(walletContext.startDayOfMonth)
            },
            tip = tip,
            streak = streak,
            owedToMe = owedToMe.takeIf { !hideBalance },
            hideBalance = getHideBalance(),
            expanded = getExpanded(),
            hideIncome = getHideIncome(),
            shouldShowAccountSpecificColorInTransactions = getShouldShowAccountSpecificColorInTransactions()
        )
    }

    @Composable
    fun getShouldShowAccountSpecificColorInTransactions(): Boolean {
        return features.showAccountColorsInTransactions.asEnabledState()
    }

    @Composable
    private fun getTheme(): Theme {
        return currentTheme
    }

    @Composable
    private fun getName(): String {
        return name
    }

    @Composable
    private fun getPeriod(): TimePeriod {
        return period
    }

    @Composable
    private fun getBaseData(): AppBaseData {
        return baseData
    }

    @Composable
    private fun getHistory(): ImmutableList<TransactionHistoryItem> {
        return history
    }

    @Composable
    private fun getStats(): IncomeExpensePair {
        return stats
    }

    @Composable
    private fun getBalance(): BigDecimal {
        return balance
    }

    @Composable
    private fun getBuffer(): BufferInfo {
        return buffer
    }

    @Composable
    private fun getUpcoming(): LegacyDueSection {
        return upcoming
    }

    @Composable
    private fun getOverdue(): LegacyDueSection {
        return overdue
    }

    @Composable
    private fun getHideBalance(): Boolean {
        return hideBalance
    }

    @Composable
    private fun getExpanded(): Boolean {
        return expanded
    }

    @Composable
    private fun getHideIncome(): Boolean {
        return hideIncome
    }

    /**
     * Collected rather than loaded once: the goals are edited from the same
     * menu that displays them, so a one-shot read would leave a stale figure
     * on screen right after the user topped a goal up.
     */
    @Composable
    private fun getSavingsGoals(): ImmutableList<SavingsGoalUi> {
        val goals by savingsGoalRepository
            .uiGoals(baseData.baseCurrency)
            .collectAsState(initial = emptyList())
        return goals.toImmutableList()
    }

    private suspend fun onSavingsGoalEvent(event: SavingsGoalEvent) {
        when (event) {
            is SavingsGoalEvent.Add -> savingsGoalRepository.add(
                name = event.name,
                target = event.target,
                saved = event.saved,
                currency = null,
            )

            is SavingsGoalEvent.Contribute ->
                savingsGoalRepository.contribute(event.id, event.amount)

            is SavingsGoalEvent.Edit -> savingsGoalRepository.edit(
                id = event.id,
                name = event.name,
                target = event.target,
                saved = event.saved,
            )

            is SavingsGoalEvent.Delete -> savingsGoalRepository.delete(event.id)
        }
    }

    override fun onEvent(event: HomeEvent) {
        viewModelScope.launch {
            when (event) {
                HomeEvent.BalanceClick -> onBalanceClick()
                HomeEvent.HiddenBalanceClick -> onHiddenBalanceClick()
                HomeEvent.HiddenIncomeClick -> onHiddenIncomeClick()
                is HomeEvent.PayOrGetPlanned -> payOrGetPlanned(event.transaction)
                is HomeEvent.SkipPlanned -> skipPlanned(event.transaction)
                is HomeEvent.SkipAllPlanned -> skipAllPlanned(event.transactions)
                is HomeEvent.SetPeriod -> setPeriod(event.period)
                HomeEvent.SelectNextMonth -> onSelectNextMonth()
                HomeEvent.SelectPreviousMonth -> onSelectPreviousMonth()
                is HomeEvent.SetUpcomingExpanded -> setUpcomingExpanded(event.expanded)
                is HomeEvent.SetOverdueExpanded -> setOverdueExpanded(event.expanded)
                is HomeEvent.SetBuffer -> setBuffer(event.buffer)
                is HomeEvent.SavingsGoal -> onSavingsGoalEvent(event.event)
                is HomeEvent.SetCurrency -> setCurrency(event.currency).fixUnit()
                HomeEvent.SwitchTheme -> switchTheme()
                is HomeEvent.CloseTip -> closeTip(event.tip)
                HomeEvent.TurnOffTips -> turnOffTips()
                is HomeEvent.SetExpanded -> setExpanded(event.expanded)
            }
        }
    }

    override fun onCleared() {
        if (!complete) return
        memory.remember(
            ShownHome(
                period = period,
                name = name,
                baseData = baseData,
                history = history,
                stats = stats,
                balance = balance,
                buffer = buffer,
                upcoming = upcoming,
                overdue = overdue,
                safeToSpend = safeToSpend,
                tip = tip,
                streak = streak,
                owedToMe = owedToMe,
                expanded = expanded,
            )
        )
    }

    private suspend fun start() {
        suspend {
            val startDay = startDayOfMonthAct(Unit)
            walletContext.initSelectedPeriodInMemory(
                startDayOfMonth = startDay
            )
        } thenInvokeAfter ::reload
    }

    // -----------------------------------------------------------------------------------
    private suspend fun reload(
        timePeriod: TimePeriod = walletContext.selectedPeriod
    ) = suspend {
        val settings = settingsAct(Unit)
        val hideBalance = shouldHideBalanceAct(Unit)
        val hideIncome = shouldHideIncomeAct(Unit)

        // The applied mode lives in the new theming system now; the quick
        // toggle's icon must reflect that, not the legacy Settings copy.
        val appliedTheme = themeRepository.current().mode.toLegacyTheme()
        currentTheme = appliedTheme
        name = settings.name
        period = timePeriod
        this.hideBalance = hideBalance
        this.hideIncome = hideIncome

        // Keep the old design layer in step with the applied theme.
        walletContext.switchTheme(theme = appliedTheme)

        Pair(
            settings,
            period.toRange(
                startDateOfMonth = walletContext.startDayOfMonth,
                timeConverter = timeConverter,
                timeProvider = timeProvider
            ).toUTCCloseTimeRange()
        )
    } then ::loadAppBaseData then ::loadIncomeExpenseBalance then
            ::loadBuffer then ::loadTrnHistory then
            ::loadDueTrns then ::loadSafeToSpend then ::loadMenu thenInvokeAfter ::loadTip

    private suspend fun loadAppBaseData(
        input: Pair<Settings, ClosedTimeRange>
    ): Triple<Settings, ClosedTimeRange, List<Account>> =
        suspend {} then accountsAct then updateAccCacheAct then { accounts ->
            accounts
        } then { accounts ->
            val retrievedCategories = categoryRepository.findAll()
            val categories = updateCategoriesCacheAct(retrievedCategories)
            accounts to categories
        } thenInvokeAfter { (accounts, categories) ->
            val (settings, timeRange) = input

            baseData = AppBaseData(
                baseCurrency = settings.baseCurrency,
                categories = categories.toImmutableList(),
                accounts = accounts.toImmutableList()
            )

            Triple(settings, timeRange, accounts)
        }

    private suspend fun loadIncomeExpenseBalance(
        input: Triple<Settings, ClosedTimeRange, List<Account>>
    ): Triple<Settings, ClosedTimeRange, BigDecimal> {
        val (settings, timeRange, accounts) = input

        val incomeExpense = calcIncomeExpenseAct(
            CalcIncomeExpenseAct.Input(
                baseCurrency = settings.baseCurrency,
                accounts = accounts,
                range = timeRange
            )
        )

        val balanceAmount = calcWalletBalanceAct(
            CalcWalletBalanceAct.Input(baseCurrency = settings.baseCurrency)
        )

        balance = balanceAmount
        stats = incomeExpense

        return Triple(settings, timeRange, balanceAmount)
    }

    private suspend fun loadBuffer(
        input: Triple<Settings, ClosedTimeRange, BigDecimal>
    ): Pair<String, ClosedTimeRange> {
        val (settings, timeRange, balance) = input

        buffer = BufferInfo(
            amount = settings.bufferAmount,
            bufferDiff = calcBufferDiffAct(
                CalcBufferDiffAct.Input(
                    balance = balance,
                    buffer = settings.bufferAmount
                )
            )
        )

        return settings.baseCurrency to timeRange
    }

    private suspend fun loadTrnHistory(
        input: Pair<String, ClosedTimeRange>
    ): Pair<String, ClosedTimeRange> {
        val (baseCurrency, timeRange) = input

        history = historyWithDateDivsAct(
            HistoryWithDateDivsAct.Input(
                range = timeRange,
                baseCurrency = baseCurrency
            )
        )

        return baseCurrency to timeRange
    }

    private suspend fun loadDueTrns(
        input: Pair<String, ClosedTimeRange>
    ): Unit = suspend {
        UpcomingAct.Input(baseCurrency = input.first, range = input.second)
    } then upcomingAct then { result ->
        upcoming = LegacyDueSection(
            trns = with(transactionMapper) {
                result.upcomingTrns.map {
                    it.toEntity().toLegacyDomain()
                }.toImmutableList()
            },
            stats = result.upcoming,
            expanded = upcoming.expanded
        )
    } then {
        OverdueAct.Input(baseCurrency = input.first, toRange = input.second.to)
    } then overdueAct thenInvokeAfter { result ->
        overdue = LegacyDueSection(
            trns = with(transactionMapper) {
                result.overdueTrns.map {
                    it.toEntity().toLegacyDomain()
                }.toImmutableList()
            },
            stats = result.overdue,
            expanded = overdue.expanded
        )
    }

    private suspend fun loadSafeToSpend(unit: Unit) {
        safeToSpend = ioThread { safeToSpendUseCase() }
    }

    private suspend fun loadMenu(unit: Unit) {
        streak = ioThread { streakUseCase.current() }
        owedToMe = ioThread {
            moneyOwed.items()
                .filter { !it.settled }
                .groupBy { it.asset.code }
                .map { (currency, items) ->
                    "${items.sumOf { it.remaining }.toDouble().format(currency)} $currency"
                }
                .joinToString()
                .ifEmpty { null }
        }
    }

    private suspend fun loadTip(unit: Unit) {
        tip = ioThread { tipsRepository.current() }
        complete = true
    }
// -----------------------------------------------------------------

    private fun setUpcomingExpanded(expanded: Boolean) {
        upcoming = upcoming.copy(expanded = expanded)
    }

    private fun setOverdueExpanded(expanded: Boolean) {
        overdue = overdue.copy(expanded = expanded)
    }

    private suspend fun onBalanceClick() {
        val hasTransactions = hasTrnsAct(Unit)
        if (hasTransactions) {
            // has transactions show him "Balance" screen
            nav.navigateTo(BalanceScreen)
        } else {
            // doesn't have transactions lead him to adjust balance
            walletContext.selectMainTab(MainTab.ACCOUNTS)
            nav.navigateTo(MainScreen)
        }
    }

    private suspend fun onHiddenBalanceClick() {
        hideBalance = false

        // Showing Balance fow 5s
        delay(5000)

        hideBalance = true
    }

    private suspend fun onHiddenIncomeClick() {
        hideIncome = false

        // Showing Balance fow 5s
        delay(5000)

        hideIncome = true
    }

    private fun switchTheme() {
        viewModelScope.launch {
            // The new theming system (ThemeRepository) is what actually paints
            // the app, so the quick toggle has to drive it. The legacy Settings
            // copy is kept in step only so backups and the old design layer stay
            // consistent.
            val next = themeRepository.current().mode.next()
            themeRepository.update { it.copy(mode = next) }

            val legacy = next.toLegacyTheme()
            updateSettingsAct(settingsAct.getSettings().copy(theme = legacy))
            walletContext.switchTheme(legacy)
            currentTheme = legacy
        }
    }

    private fun ThemeMode.next(): ThemeMode = when (this) {
        ThemeMode.Light -> ThemeMode.Dark
        ThemeMode.Dark -> ThemeMode.Amoled
        ThemeMode.Amoled -> ThemeMode.SystemAuto
        ThemeMode.SystemAuto -> ThemeMode.Light
    }

    private fun ThemeMode.toLegacyTheme(): Theme = when (this) {
        ThemeMode.Light -> Theme.LIGHT
        ThemeMode.Dark -> Theme.DARK
        ThemeMode.Amoled -> Theme.AMOLED_DARK
        ThemeMode.SystemAuto -> Theme.AUTO
    }

    private fun setBuffer(newBuffer: Double) {
        viewModelScope.launch {
            val currentSettings =
                settingsAct.getSettings().copy(bufferAmount = newBuffer.toBigDecimal())
            updateSettingsAct(currentSettings)
            buffer = buffer.copy(amount = currentSettings.bufferAmount)
        }
    }

    private suspend fun setCurrency(newCurrency: String) = settingsAct then {
        it.copy(
            baseCurrency = newCurrency
        )
    } then updateSettingsAct then {
        reload()
    }

    private suspend fun payOrGetPlanned(transaction: Transaction) {
        plannedPaymentsLogic.payOrGetLegacy(
            transaction = transaction,
            skipTransaction = false
        ) {
            reload()
        }
    }

    private suspend fun skipPlanned(transaction: Transaction) {
        plannedPaymentsLogic.payOrGetLegacy(
            transaction = transaction,
            skipTransaction = true
        ) {
            reload()
        }
    }

    private suspend fun skipAllPlanned(transactions: List<Transaction>) {
        plannedPaymentsLogic.payOrGetLegacy(
            transactions = transactions,
            skipTransaction = true
        ) {
            reload()
        }
    }

    private suspend fun closeTip(closed: Tip) {
        tipsRepository.close(closed)
        loadTip(Unit)
    }

    private suspend fun turnOffTips() {
        tipsRepository.turnOff()
        loadTip(Unit)
    }

    private suspend fun onSelectNextMonth() {
        val month = period.month
        val year = period.year ?: dateNowLocal().year
        val period = month?.incrementMonthPeriod(walletContext, 1L, year = year)
        if (period != null) {
            setPeriod(period)
        }
    }

    private suspend fun onSelectPreviousMonth() {
        val month = period.month
        val year = period.year ?: dateNowLocal().year
        val period = month?.incrementMonthPeriod(walletContext, -1L, year = year)
        if (period != null) {
            setPeriod(period)
        }
    }

    private suspend fun setPeriod(period: TimePeriod) {
        reload(period)
    }

    @JvmName("setExpandedMethod")
    private fun setExpanded(expanded: Boolean) {
        this.expanded = expanded
    }
}
