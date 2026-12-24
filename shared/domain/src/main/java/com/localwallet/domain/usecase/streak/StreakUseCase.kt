package com.localwallet.domain.usecase.streak

import com.localwallet.base.legacy.SharedPrefs
import com.localwallet.base.time.TimeConverter
import com.localwallet.base.time.TimeProvider
import com.localwallet.data.model.Expense
import com.localwallet.data.repository.TransactionRepository
import java.time.LocalDate
import javax.inject.Inject

data class RecordedDays(
    /** One for every transaction. */
    val transactions: List<LocalDate>,
    val spending: Set<LocalDate>,
    /** Days the user said they spent nothing on. */
    val confirmedNoSpend: Set<LocalDate>,
) {
    val all: Set<LocalDate> get() = transactions.toSet() + confirmedNoSpend
}

class StreakUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val sharedPrefs: SharedPrefs,
    private val timeProvider: TimeProvider,
    private val timeConverter: TimeConverter,
) {
    suspend fun days(): RecordedDays {
        val settled = transactionRepository.findAll()
            .filter { it.settled }
            .map { it to with(timeConverter) { it.time.toLocalDate() } }
        return RecordedDays(
            transactions = settled.map { (_, date) -> date },
            spending = settled.filter { (trn, _) -> trn is Expense }.map { it.second }.toSet(),
            confirmedNoSpend = noSpendDays(),
        )
    }

    suspend fun current(): Int =
        StreakCalculator.streak(days().all, timeProvider.localDateNow()).current

    fun setNoSpend(day: LocalDate, noSpend: Boolean) {
        val days = if (noSpend) noSpendDays() + day else noSpendDays() - day
        sharedPrefs.putString(
            SharedPrefs.NO_SPEND_DAYS,
            days.sorted().joinToString(",") { it.toEpochDay().toString() },
        )
    }

    private fun noSpendDays(): Set<LocalDate> =
        sharedPrefs.getString(SharedPrefs.NO_SPEND_DAYS, null).orEmpty()
            .split(',')
            .mapNotNull { it.toLongOrNull()?.let(LocalDate::ofEpochDay) }
            .toSet()
}
