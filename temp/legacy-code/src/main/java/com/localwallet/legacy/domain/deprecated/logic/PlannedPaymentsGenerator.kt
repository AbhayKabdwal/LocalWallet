package com.localwallet.wallet.domain.deprecated.logic

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import com.localwallet.base.time.TimeProvider
import com.localwallet.legacy.RecurringSchedule
import kotlinx.coroutines.flow.first
import com.localwallet.base.legacy.Transaction
import com.localwallet.data.repository.TransactionRepository
import com.localwallet.data.repository.mapper.TransactionMapper
import com.localwallet.legacy.datamodel.PlannedPaymentRule
import com.localwallet.legacy.datamodel.temp.toDomain
import java.time.Instant
import javax.inject.Inject

class PlannedPaymentsGenerator @Inject constructor(
    private val transactionMapper: TransactionMapper,
    private val transactionRepository: TransactionRepository,
    private val timeProvider: TimeProvider,
    private val dataStore: DataStore<Preferences>,
) {
    companion object {
        private const val GENERATED_INSTANCES_LIMIT = 72

        // How far ahead recurring instances are pre-generated.
        // Kept to ~1 year so rules don't flood Planned Payments with years of
        // future instances (e.g. a monthly rule used to create 36 of them).
        private const val GENERATION_WINDOW_SECONDS = 31_536_000L // ~365 days
    }

    suspend fun generate(rule: PlannedPaymentRule) {
        // delete all not happened transactions
        transactionRepository.deletedByRecurringRuleIdAndNoDateTime(
            recurringRuleId = rule.id
        )

        if (rule.oneTime) {
            generateOneTime(rule)
        } else {
            generateRecurring(rule)
        }
    }

    private suspend fun generateOneTime(rule: PlannedPaymentRule) {
        val trns = transactionRepository.findAllByRecurringRuleId(recurringRuleId = rule.id)

        if (trns.isEmpty()) {
            generateTransaction(rule, rule.startDate!!)
        }
    }

    private suspend fun generateRecurring(rule: PlannedPaymentRule) {
        val startDate = rule.startDate!!
        val endDate = startDate.plusSeconds(GENERATION_WINDOW_SECONDS)
        val alreadyHappened = transactionRepository
            .findAllByRecurringRuleId(recurringRuleId = rule.id)
            .size

        val dueDates = rule.schedule()
            .takeWhile { it.isBefore(endDate) }
            .drop(alreadyHappened)
            .take(GENERATED_INSTANCES_LIMIT)
            .toList()
        dueDates.forEach { generateTransaction(rule = rule, dueDate = it) }
        saveGeneratedUntil(rule, dueDates.lastOrNull())

        topUp(rule)
    }

    /**
     * Adds the occurrences that have come within reach since the last run.
     *
     * Instances are only pre-generated about a year ahead (or 72 of them, which
     * for a daily payment is ten weeks), and nothing used to add more, so every
     * recurring payment silently stopped once those ran out.
     *
     * Only adds future occurrences later than any generated before. One the
     * user skipped is therefore never brought back.
     */
    suspend fun topUp(rule: PlannedPaymentRule) {
        if (rule.oneTime || rule.startDate == null) return

        val now = timeProvider.utcNow()
        val existing = transactionRepository.findAllByRecurringRuleId(recurringRuleId = rule.id)
        val lastExisting = existing.maxOfOrNull { it.metadata.paidForDateTime ?: it.time }
        val after = listOfNotNull(now, lastExisting, generatedUntil(rule)).max()
        val endDate = now.plusSeconds(GENERATION_WINDOW_SECONDS)
        val room = GENERATED_INSTANCES_LIMIT - existing.count { !it.settled && it.time.isAfter(now) }

        val dueDates = rule.schedule()
            .takeWhile { it.isBefore(endDate) }
            .filter { it.isAfter(after) }
            .take(room.coerceAtLeast(0))
            .toList()
        dueDates.forEach { generateTransaction(rule = rule, dueDate = it) }
        saveGeneratedUntil(rule, dueDates.lastOrNull())
    }

    private fun PlannedPaymentRule.schedule(): Sequence<Instant> = RecurringSchedule(
        start = startDate!!,
        intervalN = intervalN!!,
        intervalType = intervalType!!,
        zone = timeProvider.getZoneId(),
    ).occurrences()

    private fun generatedUntilKey(rule: PlannedPaymentRule) =
        longPreferencesKey("recurring_generated_until_${rule.id}")

    private suspend fun generatedUntil(rule: PlannedPaymentRule): Instant? =
        dataStore.data.first()[generatedUntilKey(rule)]?.let(Instant::ofEpochMilli)

    private suspend fun saveGeneratedUntil(rule: PlannedPaymentRule, dueDate: Instant?) {
        if (dueDate == null) return
        dataStore.edit { it[generatedUntilKey(rule)] = dueDate.toEpochMilli() }
    }

    private suspend fun generateTransaction(rule: PlannedPaymentRule, dueDate: Instant) {
        Transaction(
            type = rule.type,
            accountId = rule.accountId,
            recurringRuleId = rule.id,
            categoryId = rule.categoryId,
            amount = rule.amount.toBigDecimal(),
            title = rule.title,
            description = rule.description,
            dueDate = dueDate,
            dateTime = null,
            toAccountId = null,
            isSynced = false
        ).toDomain(transactionMapper)?.let {
            transactionRepository.save(it)
        }
    }
}
