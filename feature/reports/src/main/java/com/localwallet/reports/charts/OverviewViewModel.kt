package com.localwallet.reports.charts

import com.localwallet.domain.time.FinancialMonth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.localwallet.base.time.TimeConverter
import com.localwallet.base.time.TimeProvider
import com.localwallet.data.repository.CategoryRepository
import com.localwallet.data.repository.TransactionRepository
import com.localwallet.legacy.LocalWalletCtx
import com.localwallet.reports.analysis.DailySpendingCalculator
import com.localwallet.reports.analysis.RecurringPaymentsCalculator
import com.localwallet.reports.analysis.SpendRow
import com.localwallet.reports.analysis.SpendRowMapper
import com.localwallet.reports.analysis.SpendingPaceCalculator
import com.localwallet.reports.analysis.SpendingTrendsCalculator
import com.localwallet.reports.analysis.TopMerchantsCalculator
import com.localwallet.reports.analysis.WeekdayPatternCalculator
import com.localwallet.ui.ComposeViewModel
import com.localwallet.wallet.domain.action.account.AccountsAct
import com.localwallet.wallet.domain.action.settings.BaseCurrencyAct
import com.localwallet.wallet.domain.action.wallet.CalcWalletBalanceAct
import com.localwallet.wallet.domain.pure.data.ClosedTimeRange
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject

/**
 * Everything in Reports that doesn't follow the filter: how this month is
 * going, daily and weekday patterns, repeat payments and the last year.
 */
@Stable
@HiltViewModel
class OverviewViewModel @Inject constructor(
    private val baseCurrencyAct: BaseCurrencyAct,
    private val accountsAct: AccountsAct,
    private val calcWalletBalanceAct: CalcWalletBalanceAct,
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val spendRowMapper: SpendRowMapper,
    private val walletContext: LocalWalletCtx,
    private val timeProvider: TimeProvider,
    private val timeConverter: TimeConverter,
) : ComposeViewModel<OverviewState, OverviewEvent>() {

    private var state by mutableStateOf(OverviewState())

    @Composable
    override fun uiState(): OverviewState {
        LaunchedEffect(Unit) {
            load()
        }
        return state
    }

    override fun onEvent(event: OverviewEvent) {
        when (event) {
            is OverviewEvent.ShowMonths -> state = state.copy(monthsShown = event.count)
        }
    }

    private suspend fun load() {
        val currency = baseCurrencyAct(Unit)
        val today = timeProvider.localDateNow()
        val months = FinancialMonth(walletContext.startDayOfMonth)

        val spend = withContext(Dispatchers.IO) {
            spendRowMapper.map(
                transactions = transactionRepository.findAll(),
                accounts = accountsAct(Unit),
                categories = categoryRepository.findAll(),
                baseCurrency = currency,
            )
        }
        val rows = spend.rows.filter { it.date <= today }

        val loaded = withContext(Dispatchers.Default) {
            val recurring = RecurringPaymentsCalculator.calculate(rows, today)
            OverviewState(
                currency = currency,
                missingRates = spend.missingRates.toImmutableSet(),
                pace = SpendingPaceCalculator.calculate(rows, today, months),
                daily = DailySpendingCalculator.calculate(rows, today),
                weekdays = WeekdayPatternCalculator.calculate(rows, recurring, today),
                recurring = recurring.toImmutableList(),
                merchants = TopMerchantsCalculator
                    .calculate(rows.filter { it.date > today.minusDays(MERCHANT_DAYS) })
                    .toImmutableList(),
                trends = SpendingTrendsCalculator.calculate(
                    current = rows.filter { it.date > today.minusDays(TREND_DAYS) },
                    previous = rows.filter {
                        it.date <= today.minusDays(TREND_DAYS) && it.date > today.minusDays(TREND_DAYS * 2)
                    },
                    windowDays = TREND_DAYS.toInt(),
                ),
            )
        }
        // The balances need a pass over every account per month, so show the
        // rest first.
        state = loaded.copy(monthsShown = state.monthsShown, months = state.months)
        val points = withContext(Dispatchers.IO) { monthPoints(rows, months, today, currency) }
        state = state.copy(months = points.toImmutableList())
    }

    private suspend fun monthPoints(
        rows: List<SpendRow>,
        months: FinancialMonth,
        today: LocalDate,
        currency: String,
    ): List<MonthPoint> {
        val thisMonth = months.startOf(today)
        val now = timeProvider.utcNow()
        return (MONTHS - 1 downTo 0).map { back ->
            val start = months.shift(thisMonth, -back)
            val next = months.shift(start, 1)
            val inMonth = rows.filter { it.date >= start && it.date < next }
            val lastMoment = with(timeConverter) { next.atStartOfDay().toUTC() }.minusMillis(1)

            MonthPoint(
                label = start.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                // Asked for directly. Walking back from today's balance by
                // income minus expenses misses corrections and transfers to
                // accounts that are left out of the total.
                balance = calcWalletBalanceAct(
                    CalcWalletBalanceAct.Input(
                        baseCurrency = currency,
                        range = ClosedTimeRange.to(minOf(lastMoment, now)),
                    ),
                ).toDouble(),
                income = inMonth.filterNot { it.isExpense }.sumOf { it.amount },
                expense = inMonth.filter { it.isExpense }.sumOf { it.amount },
            )
        }
    }

    companion object {
        const val MERCHANT_DAYS = 90L
        private const val TREND_DAYS = 30L
        private const val MONTHS = 12L
    }
}
