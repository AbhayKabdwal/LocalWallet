package com.localwallet.loans.owed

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
import com.localwallet.data.model.AccountId
import com.localwallet.data.repository.AccountRepository
import com.localwallet.domain.usecase.owed.MoneyOwedUseCase
import com.localwallet.domain.usecase.owed.OwedLedger
import com.localwallet.domain.usecase.owed.OwedMoney
import com.localwallet.domain.usecase.owed.OwedToLoanUseCase
import com.localwallet.navigation.EditTransactionScreen
import com.localwallet.navigation.LoanDetailsScreen
import com.localwallet.navigation.Navigation
import com.localwallet.ui.ComposeViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

@Immutable
data class OwedState(
    val waiting: ImmutableList<OwedItem>,
    val settled: ImmutableList<OwedItem>,
) {
    /** One amount per currency. */
    val totals: List<Pair<String, Double>> = waiting
        .groupBy { it.currency }
        .map { (currency, items) -> currency to items.sumOf { it.remaining } }
}

@Immutable
data class OwedItem(
    val id: UUID,
    val title: String?,
    val note: String?,
    val date: LocalDate,
    val currency: String,
    val amount: Double,
    val remaining: Double,
    /** Accounts it can come back to, the one it left first. */
    val accounts: ImmutableList<OwedAccount>,
    /** A loan is in the currency of its account, so the one it left has to match still. */
    val canBeLoan: Boolean,
)

@Immutable
data class OwedAccount(val id: UUID, val name: String)

sealed interface OwedEvent {
    data class Received(val item: OwedItem, val amount: BigDecimal, val into: UUID) : OwedEvent
    data class CountAsSpent(val item: OwedItem) : OwedEvent
    data class MoveToLoans(val item: OwedItem, val name: String) : OwedEvent
    data class Open(val item: OwedItem) : OwedEvent
}

/** Null until loaded. */
@Stable
@HiltViewModel
class OwedViewModel @Inject constructor(
    private val moneyOwed: MoneyOwedUseCase,
    private val owedToLoan: OwedToLoanUseCase,
    private val accountRepository: AccountRepository,
    private val timeConverter: TimeConverter,
    private val nav: Navigation,
) : ComposeViewModel<OwedState?, OwedEvent>() {
    private var state by mutableStateOf<OwedState?>(null)

    @Composable
    override fun uiState(): OwedState? {
        LaunchedEffect(Unit) { load() }
        return state
    }

    override fun onEvent(event: OwedEvent) {
        when (event) {
            is OwedEvent.Open -> nav.navigateTo(
                EditTransactionScreen(initialTransactionId = event.item.id, type = TransactionType.TRANSFER)
            )

            is OwedEvent.Received -> change(event.item) {
                moneyOwed.receive(it, event.amount, AccountId(event.into))
            }

            is OwedEvent.CountAsSpent -> change(event.item, moneyOwed::countAsSpent)

            is OwedEvent.MoveToLoans -> change(event.item) { owed ->
                owedToLoan.convert(owed, event.name)?.let { loanId ->
                    withContext(Dispatchers.Main) { nav.navigateTo(LoanDetailsScreen(loanId)) }
                }
            }
        }
    }

    private fun change(item: OwedItem, action: suspend (OwedMoney) -> Unit) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                moneyOwed.items().find { it.transfer.id.value == item.id }?.let { action(it) }
            }
            load()
        }
    }

    private suspend fun load() {
        state = withContext(Dispatchers.IO) {
            val accounts = accountRepository.findAll().filter { !OwedLedger.isOwedAccount(it.id) }
            val (settled, waiting) = moneyOwed.items().map { owed ->
                val trn = owed.transfer
                OwedItem(
                    id = trn.id.value,
                    title = trn.title?.value,
                    note = trn.description?.value,
                    date = with(timeConverter) { trn.time.toLocalDate() },
                    currency = owed.asset.code,
                    amount = owed.amount.toDouble(),
                    remaining = owed.remaining.toDouble(),
                    accounts = accounts
                        .filter { it.asset == owed.asset }
                        .sortedByDescending { it.id == trn.fromAccount }
                        .map { OwedAccount(it.id.value, it.name.value) }
                        .toImmutableList(),
                    canBeLoan = accounts.any { it.id == trn.fromAccount && it.asset == owed.asset },
                )
            }.partition { it.remaining <= 0 }
            OwedState(waiting = waiting.toImmutableList(), settled = settled.toImmutableList())
        }
    }
}
