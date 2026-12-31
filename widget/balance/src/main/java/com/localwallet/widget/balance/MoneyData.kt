package com.localwallet.widget.balance

import com.localwallet.base.legacy.SharedPrefs
import com.localwallet.base.model.TransactionType
import com.localwallet.base.time.TimeConverter
import com.localwallet.data.db.dao.read.SettingsDao
import com.localwallet.data.model.Category
import com.localwallet.data.model.Transaction
import com.localwallet.data.model.Transfer
import com.localwallet.data.repository.CategoryRepository
import com.localwallet.data.repository.TransactionRepository
import com.localwallet.data.temp.migration.getTransactionType
import com.localwallet.data.temp.migration.getValue
import com.localwallet.legacy.datamodel.Account
import com.localwallet.legacy.money.BudgetProgressUseCase
import com.localwallet.legacy.money.Ledger
import com.localwallet.legacy.money.LedgerRow
import com.localwallet.legacy.money.SafeToSpend
import com.localwallet.legacy.money.SafeToSpendUseCase
import com.localwallet.wallet.domain.action.account.AccountsAct
import com.localwallet.wallet.domain.action.wallet.CalcIncomeExpenseAct
import com.localwallet.wallet.domain.action.wallet.CalcWalletBalanceAct
import com.localwallet.wallet.domain.pure.data.ClosedTimeRange
import com.localwallet.wallet.domain.pure.transaction.trnCurrency
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

/** Everything the money widgets show. */
data class MoneyData(
    val today: LocalDate,
    val currency: String,
    val hideBalance: Boolean,
    val hideIncome: Boolean,
    val balance: Double,
    val income: Double,
    val expenses: Double,
    /** This month up to and including today, and the same stretch of last month. */
    val spent: Double,
    val spentBefore: Double,
    /** Total spent by the end of each day of this month. */
    val growth: List<Float>,
    /** What was spent on each of the last seven days, today last. */
    val week: List<Double>,
    /** Null without an income or a budget to base it on. */
    val safe: SafeToSpend?,
    val recent: List<Payment>,
    /** Not paid yet, the most urgent first. */
    val bills: List<Payment>,
    val budgets: List<BudgetLine>,
) {
    val spentToday: Double get() = week.last()
}

data class Payment(
    val id: UUID,
    /** Null when there is neither a title nor a category; then the type has to do. */
    val title: String?,
    val type: TransactionType,
    val date: LocalDate,
    val amount: Double,
    val currency: String,
    val color: Int?,
    val icon: String?,
)

data class BudgetLine(val name: String, val spent: Double, val available: Double)

/** With the app locked, the widgets know nothing at all. */
sealed interface MoneyState {
    data object Loading : MoneyState
    data object Locked : MoneyState

    /** Before the app is set up there is not even a currency yet. */
    data object NoData : MoneyState
    data class Ready(val data: MoneyData) : MoneyState
}

/** Shared by all widgets, so placing several of them doesn't mean loading everything several times. */
@Singleton
class MoneyDataSource @Inject constructor(
    private val ledger: Ledger,
    private val safeToSpend: SafeToSpendUseCase,
    private val budgetProgress: BudgetProgressUseCase,
    private val walletBalance: CalcWalletBalanceAct,
    private val incomeExpense: CalcIncomeExpenseAct,
    private val accountsAct: AccountsAct,
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val settingsDao: SettingsDao,
    private val sharedPrefs: SharedPrefs,
    private val timeConverter: TimeConverter,
) {
    private val mutableState = MutableStateFlow<MoneyState>(MoneyState.Loading)
    val state: StateFlow<MoneyState> = mutableState.asStateFlow()

    private val loading = Mutex()
    private val started = AtomicInteger()

    /** Returns once [state] is at least as new as this call. */
    suspend fun refresh() {
        val before = started.get()
        loading.withLock {
            // Someone else began after this call was made, so what they loaded is new enough.
            if (started.get() > before) return
            started.incrementAndGet()
            mutableState.value = next()
        }
    }

    // Widgets run in the app's own process, so an exception here would close the app as well.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun next(): MoneyState = try {
        withContext(Dispatchers.IO) {
            when {
                sharedPrefs.getBoolean(SharedPrefs.APP_LOCK_ENABLED, false) -> MoneyState.Locked
                settingsDao.findFirstOrNull() == null -> MoneyState.NoData
                else -> MoneyState.Ready(load())
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Timber.e(e, "Couldn't load the widgets")
        state.value.takeUnless { it == MoneyState.Loading } ?: MoneyState.NoData
    }

    private suspend fun load(): MoneyData {
        val today = ledger.today
        val currency = ledger.currency()
        val months = ledger.months
        val periods = SpendingPeriods.of(today, months)
        val accounts = accountsAct(Unit)
        val categories = categoryRepository.findAll().associateBy { it.id.value }
        val monthEnd = months.shift(periods.monthStart, 1).minusDays(1)
        val month = incomeAndExpenses(currency, accounts, periods.monthStart, monthEnd)
        val rows = ledger.settled(
            from = minOf(periods.monthStart, today.minusDays(WEEK - 1)),
            until = today.plusDays(1),
        )

        return MoneyData(
            today = today,
            currency = currency,
            hideBalance = sharedPrefs.getBoolean(SharedPrefs.HIDE_CURRENT_BALANCE, false),
            hideIncome = sharedPrefs.getBoolean(SharedPrefs.HIDE_INCOME, false),
            balance = walletBalance(CalcWalletBalanceAct.Input(baseCurrency = currency)).toDouble(),
            income = month.first,
            expenses = month.second,
            spent = incomeAndExpenses(currency, accounts, periods.monthStart, today).second,
            spentBefore = incomeAndExpenses(currency, accounts, periods.previousStart, periods.previousEnd).second,
            growth = growth(rows, periods.monthStart, today),
            week = perDay(rows, today.minusDays(WEEK - 1), today),
            safe = safeToSpend(),
            recent = transactionRepository
                .findAllBetween(today.minusDays(RECENT_DAYS).start(), today.plusDays(1).start().minusMillis(1))
                .filter { it.settled }
                .sortedByDescending { it.time }
                .take(MOST_ROWS)
                .map { it.toPayment(accounts, categories, currency) },
            bills = transactionRepository
                .findAllDueToBetween(
                    LocalDate.ofEpochDay(0).start(),
                    today.plusDays(BILL_DAYS + 1).start().minusMillis(1),
                )
                .filter { !it.settled && it.getTransactionType() != TransactionType.INCOME }
                .sortedBy { it.time }
                .take(MOST_ROWS)
                .map { it.toPayment(accounts, categories, currency) },
            budgets = budgetProgress()
                .sortedByDescending { it.used }
                .take(MOST_ROWS)
                .map { BudgetLine(it.budget.name, it.spent, it.available) },
        )
    }

    private suspend fun incomeAndExpenses(
        currency: String,
        accounts: List<Account>,
        from: LocalDate,
        to: LocalDate,
    ): Pair<Double, Double> = incomeExpense(
        CalcIncomeExpenseAct.Input(
            baseCurrency = currency,
            accounts = accounts,
            range = ClosedTimeRange(from.start(), to.plusDays(1).start().minusMillis(1)),
        )
    ).run { income.toDouble() to expense.toDouble() }

    private fun LocalDate.start() = with(timeConverter) { atStartOfDay().toUTC() }

    private fun Transaction.toPayment(
        accounts: List<Account>,
        categories: Map<UUID, Category>,
        base: String,
    ): Payment {
        val category = category?.let { categories[it.value] }
        return Payment(
            id = id.value,
            title = title?.value ?: (this as? Transfer)?.let { transfer ->
                val name = { id: UUID -> accounts.find { it.id == id }?.name.orEmpty() }
                "${name(transfer.fromAccount.value)} → ${name(transfer.toAccount.value)}"
            } ?: category?.name?.value,
            type = getTransactionType(),
            date = with(timeConverter) { time.toLocalDate() },
            amount = getValue().toDouble(),
            currency = trnCurrency(this, accounts, base).orNull() ?: base,
            color = category?.color?.value,
            icon = category?.icon?.id,
        )
    }

    companion object {
        private const val WEEK = 7L
        private const val RECENT_DAYS = 60L
        private const val BILL_DAYS = 30L
        private const val MOST_ROWS = 15

        /** What was spent on each day from [from] to [to], both included. */
        internal fun perDay(rows: List<LedgerRow>, from: LocalDate, to: LocalDate): List<Double> {
            val byDay = rows.filter { it.isExpense }.groupBy { it.date }
            return generateSequence(from) { it.plusDays(1) }
                .takeWhile { it <= to }
                .map { day -> byDay[day]?.sumOf { it.amount } ?: 0.0 }
                .toList()
        }

        /** Starts at zero, so that the first day of a month already draws a line. */
        internal fun growth(rows: List<LedgerRow>, from: LocalDate, to: LocalDate): List<Float> =
            perDay(rows, from, to).runningFold(0.0, Double::plus).map(Double::toFloat)
    }
}
