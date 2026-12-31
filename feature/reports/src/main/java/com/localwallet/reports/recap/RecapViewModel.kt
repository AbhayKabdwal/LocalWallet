package com.localwallet.reports.recap

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.localwallet.base.legacy.SharedPrefs
import com.localwallet.base.time.TimeProvider
import com.localwallet.data.db.dao.read.SavingsGoalDao
import com.localwallet.data.repository.CategoryRepository
import com.localwallet.data.repository.TransactionRepository
import com.localwallet.domain.time.FinancialMonth
import com.localwallet.reports.analysis.SpendRow
import com.localwallet.reports.analysis.SpendRowMapper
import com.localwallet.ui.ComposeViewModel
import com.localwallet.wallet.domain.action.account.AccountsAct
import com.localwallet.wallet.domain.action.settings.BaseCurrencyAct
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject

@Immutable
data class RecapState(
    val loading: Boolean = true,
    val currency: String = "",
    /** Null before the first month is over. */
    val recap: MonthRecap? = null,
    val hasPrevious: Boolean = false,
    val hasNext: Boolean = false,
    val goals: List<GoalProgress> = emptyList(),
)

@Immutable
data class GoalProgress(val name: String, val saved: Double, val target: Double, val currency: String)

sealed interface RecapEvent {
    data object Previous : RecapEvent
    data object Next : RecapEvent
}

@Stable
@HiltViewModel
class RecapViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val accountsAct: AccountsAct,
    private val baseCurrencyAct: BaseCurrencyAct,
    private val spendRowMapper: SpendRowMapper,
    private val savingsGoalDao: SavingsGoalDao,
    private val sharedPrefs: SharedPrefs,
    private val timeProvider: TimeProvider,
) : ComposeViewModel<RecapState, RecapEvent>() {
    private var state by mutableStateOf(RecapState())

    private var rows = emptyList<SpendRow>()
    private var colors = emptyMap<String, Int>()
    private var starts = emptyList<LocalDate>()
    private var shown = -1
    private val months
        get() = FinancialMonth(sharedPrefs.getInt(SharedPrefs.START_DATE_OF_MONTH, 1))

    @Composable
    override fun uiState(): RecapState {
        LaunchedEffect(Unit) { load() }
        return state
    }

    override fun onEvent(event: RecapEvent) = when (event) {
        RecapEvent.Previous -> show(shown - 1)
        RecapEvent.Next -> show(shown + 1)
    }

    private suspend fun load() {
        val currency = baseCurrencyAct(Unit)
        val goals = withContext(Dispatchers.IO) {
            val categories = categoryRepository.findAll()
            colors = categories.associate { it.name.value to it.color.value }
            rows = spendRowMapper.map(
                transactions = transactionRepository.findAll(),
                accounts = accountsAct(Unit),
                categories = categories,
                baseCurrency = currency,
            ).rows
            savingsGoalDao.findAll().filter { it.targetAmount > 0 }.map {
                GoalProgress(it.name, it.savedAmount, it.targetAmount, it.currency ?: currency)
            }
        }
        starts = MonthRecapCalculator.months(rows, timeProvider.localDateNow(), months)
        state = RecapState(loading = false, currency = currency, goals = goals)
        show(starts.lastIndex)
    }

    private fun show(index: Int) {
        val start = starts.getOrNull(index) ?: return
        shown = index
        state = state.copy(
            recap = MonthRecapCalculator.calculate(rows, start, months, colors),
            hasPrevious = index > 0,
            hasNext = index < starts.lastIndex,
        )
    }
}
