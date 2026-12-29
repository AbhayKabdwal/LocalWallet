package com.localwallet.legacy.money

import com.localwallet.base.time.TimeConverter
import com.localwallet.base.time.TimeProvider
import com.localwallet.data.model.Account
import com.localwallet.data.model.CreditCard
import com.localwallet.domain.time.FinancialMonth
import com.localwallet.wallet.domain.pure.data.ClosedTimeRange
import com.localwallet.wallet.domain.action.account.AccTrnsAct
import com.localwallet.legacy.domain.pure.transaction.AccountValueFunctions
import java.time.LocalDate
import javax.inject.Inject

/** What is owed on a credit card. Amounts are never negative. */
data class CreditCardStatus(
    val limit: Double,
    val owed: Double,
    /** What the last statement still asks for; everything owed when the statement day isn't known. */
    val due: Double,
    val dueDate: LocalDate?,
) {
    val available: Double get() = (limit - owed).coerceAtLeast(0.0)

    /** Part of the limit in use, 0 to 1. */
    val used: Float get() = if (limit > 0) (owed / limit).coerceIn(0.0, 1.0).toFloat() else 0f
}

object CreditCardCalculator {
    /** Money that came onto the account, or left it when negative. */
    data class Movement(val date: LocalDate, val amount: Double)

    /**
     * A statement covers its own day, so it exists from the day after. Whatever
     * is paid since then goes towards it, and purchases since then wait for the
     * next one.
     */
    fun calculate(card: CreditCard, movements: List<Movement>, today: LocalDate): CreditCardStatus {
        val owed = owed(movements)
        val statement = card.statementDay?.let { FinancialMonth(it).startOf(today.minusDays(1)) }
        val due = if (statement == null) {
            owed
        } else {
            val (before, since) = movements.partition { it.date <= statement }
            (owed(before) - since.filter { it.amount > 0 }.sumOf { it.amount }).coerceIn(0.0, owed)
        }
        return CreditCardStatus(
            limit = card.limit,
            owed = owed,
            due = due,
            dueDate = card.dueDay?.let { day ->
                // The first due day after the statement; without one, the next due day.
                val months = FinancialMonth(day)
                val after = statement ?: today.minusDays(1)
                months.shift(months.startOf(after), 1)
            },
        )
    }

    private fun owed(movements: List<Movement>) = (-movements.sumOf { it.amount }).coerceAtLeast(0.0)
}

class CreditCardStatusUseCase @Inject constructor(
    private val accTrnsAct: AccTrnsAct,
    private val timeProvider: TimeProvider,
    private val timeConverter: TimeConverter,
) {
    /** Null for an account that isn't a credit card. */
    suspend operator fun invoke(account: Account): CreditCardStatus? {
        val card = account.card ?: return null
        val transactions = accTrnsAct(
            AccTrnsAct.Input(account.id.value, ClosedTimeRange.allTimeWallet(timeProvider))
        )
        return CreditCardCalculator.calculate(
            card = card,
            movements = transactions.map {
                CreditCardCalculator.Movement(
                    date = with(timeConverter) { it.time.toLocalDate() },
                    amount = AccountValueFunctions.balance(it, account.id.value).toDouble(),
                )
            },
            today = timeProvider.localDateNow(),
        )
    }
}
