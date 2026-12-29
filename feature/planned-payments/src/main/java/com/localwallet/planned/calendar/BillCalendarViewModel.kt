package com.localwallet.planned.calendar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.localwallet.base.model.TransactionType
import com.localwallet.base.time.TimeConverter
import com.localwallet.base.time.TimeProvider
import com.localwallet.data.model.Transaction
import com.localwallet.data.model.Transfer
import com.localwallet.data.repository.CategoryRepository
import com.localwallet.data.repository.TransactionRepository
import com.localwallet.data.temp.migration.getTransactionType
import com.localwallet.data.temp.migration.getValue
import com.localwallet.navigation.EditTransactionScreen
import com.localwallet.navigation.Navigation
import com.localwallet.ui.ComposeViewModel
import com.localwallet.wallet.domain.action.account.AccountsAct
import com.localwallet.wallet.domain.action.exchange.ExchangeAct
import com.localwallet.wallet.domain.action.settings.BaseCurrencyAct
import com.localwallet.wallet.domain.pure.exchange.ExchangeData
import com.localwallet.wallet.domain.pure.transaction.trnCurrency
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import javax.inject.Inject

@Immutable
data class Bill(
    val id: UUID,
    val title: String?,
    val category: String?,
    val date: LocalDate,
    val amount: Double,
    val currency: String,
    /** Null without an exchange rate; then it is left out of the totals. */
    val inBaseCurrency: Double?,
    val isIncome: Boolean,
    /** Between own accounts, so neither to pay nor to receive. */
    val isTransfer: Boolean = false,
)

@Immutable
data class BillCalendarState(
    val today: LocalDate,
    val month: YearMonth,
    val currency: String = "",
    val bills: List<Bill> = emptyList(),
    /** Null shows the whole month. */
    val selected: LocalDate? = null,
) {
    val shown: List<Bill> get() = if (selected == null) bills else bills.filter { it.date == selected }
    val toPay: Double get() = bills.filterNot { it.isIncome || it.isTransfer }.sumOf { it.inBaseCurrency ?: 0.0 }
    val toReceive: Double get() = bills.filter { it.isIncome }.sumOf { it.inBaseCurrency ?: 0.0 }
    val canGoBack: Boolean get() = month > YearMonth.from(today).minusMonths(REACH)

    /** Recurring payments are planned about a year ahead; beyond that a month would look free of bills. */
    val canGoForward: Boolean get() = month < YearMonth.from(today).plusMonths(REACH)

    private companion object {
        const val REACH = 11L
    }
}

sealed interface BillCalendarEvent {
    data class ShowMonth(val month: YearMonth) : BillCalendarEvent
    data class SelectDay(val date: LocalDate) : BillCalendarEvent
    data class OpenBill(val bill: Bill) : BillCalendarEvent
}

@Stable
@HiltViewModel
class BillCalendarViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val accountsAct: AccountsAct,
    private val baseCurrencyAct: BaseCurrencyAct,
    private val exchangeAct: ExchangeAct,
    private val timeConverter: TimeConverter,
    private val nav: Navigation,
    timeProvider: TimeProvider,
) : ComposeViewModel<BillCalendarState, BillCalendarEvent>() {
    private var state by mutableStateOf(
        timeProvider.localDateNow().let { BillCalendarState(today = it, month = YearMonth.from(it)) }
    )
    private var loading: Job? = null

    @Composable
    override fun uiState(): BillCalendarState {
        // Also after coming back from a bill, which may have been paid meanwhile.
        LaunchedEffect(Unit) { load() }
        return state
    }

    override fun onEvent(event: BillCalendarEvent) {
        when (event) {
            is BillCalendarEvent.ShowMonth -> {
                state = state.copy(month = event.month, selected = null, bills = emptyList())
                load()
            }

            is BillCalendarEvent.SelectDay -> {
                state = state.copy(selected = event.date.takeIf { it != state.selected })
            }

            is BillCalendarEvent.OpenBill -> nav.navigateTo(
                EditTransactionScreen(
                    initialTransactionId = event.bill.id,
                    type = when {
                        event.bill.isTransfer -> TransactionType.TRANSFER
                        event.bill.isIncome -> TransactionType.INCOME
                        else -> TransactionType.EXPENSE
                    },
                )
            )
        }
    }

    private fun load() {
        // Tapping through months quickly must not end on an earlier one's bills.
        loading?.cancel()
        loading = viewModelScope.launch {
            val month = state.month
            val currency = baseCurrencyAct(Unit)
            val bills = withContext(Dispatchers.IO) { bills(month, currency) }
            state = state.copy(currency = currency, bills = bills)
        }
    }

    private suspend fun bills(month: YearMonth, base: String): List<Bill> {
        val accounts = accountsAct(Unit)
        val categories = categoryRepository.findAll().associate { it.id to it.name.value }
        val due = with(timeConverter) {
            transactionRepository.findAllDueToBetween(
                startDate = month.atDay(1).atStartOfDay().toUTC(),
                endDate = month.plusMonths(1).atDay(1).atStartOfDay().toUTC().minusMillis(1),
            )
        }
        return due.filter { !it.settled }.map { trn ->
            val currency = trnCurrency(trn, accounts, base)
            Bill(
                id = trn.id.value,
                title = trn.title?.value ?: (trn as? Transfer)?.let { transfer ->
                    val name = { id: UUID -> accounts.find { it.id == id }?.name.orEmpty() }
                    "${name(transfer.fromAccount.value)} → ${name(transfer.toAccount.value)}"
                },
                category = trn.category?.let(categories::get),
                date = trn.date(),
                amount = trn.getValue().toDouble(),
                currency = currency.orNull() ?: base,
                inBaseCurrency = exchangeAct(
                    ExchangeAct.Input(ExchangeData(baseCurrency = base, fromCurrency = currency), trn.getValue())
                ).orNull()?.toDouble(),
                isIncome = trn.getTransactionType() == TransactionType.INCOME,
                isTransfer = trn is Transfer,
            )
        }.sortedBy { it.date }
    }

    private fun Transaction.date(): LocalDate = with(timeConverter) { time.toLocalDate() }
}
