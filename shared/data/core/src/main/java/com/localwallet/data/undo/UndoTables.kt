package com.localwallet.data.undo

import com.localwallet.data.db.dao.read.AccountDao
import com.localwallet.data.db.dao.read.BudgetDao
import com.localwallet.data.db.dao.read.CategoryDao
import com.localwallet.data.db.dao.read.CategoryRuleDao
import com.localwallet.data.db.dao.read.ExchangeRatesDao
import com.localwallet.data.db.dao.read.LoanDao
import com.localwallet.data.db.dao.read.LoanRecordDao
import com.localwallet.data.db.dao.read.PlannedPaymentRuleDao
import com.localwallet.data.db.dao.read.SavingsGoalDao
import com.localwallet.data.db.dao.read.TagAssociationDao
import com.localwallet.data.db.dao.read.TagDao
import com.localwallet.data.db.dao.read.TransactionDao
import com.localwallet.data.db.dao.write.WriteAccountDao
import com.localwallet.data.db.dao.write.WriteBudgetDao
import com.localwallet.data.db.dao.write.WriteCategoryDao
import com.localwallet.data.db.dao.write.WriteCategoryRuleDao
import com.localwallet.data.db.dao.write.WriteExchangeRatesDao
import com.localwallet.data.db.dao.write.WriteLoanDao
import com.localwallet.data.db.dao.write.WriteLoanRecordDao
import com.localwallet.data.db.dao.write.WritePlannedPaymentRuleDao
import com.localwallet.data.db.dao.write.WriteSavingsGoalDao
import com.localwallet.data.db.dao.write.WriteTagAssociationDao
import com.localwallet.data.db.dao.write.WriteTagDao
import com.localwallet.data.db.dao.write.WriteTransactionDao
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Everything a delete in the app can touch. */
@Suppress("LongParameterList")
class UndoTables @Inject constructor(
    accounts: AccountDao,
    writeAccounts: WriteAccountDao,
    categories: CategoryDao,
    writeCategories: WriteCategoryDao,
    transactions: TransactionDao,
    writeTransactions: WriteTransactionDao,
    plannedPayments: PlannedPaymentRuleDao,
    writePlannedPayments: WritePlannedPaymentRuleDao,
    budgets: BudgetDao,
    writeBudgets: WriteBudgetDao,
    loans: LoanDao,
    writeLoans: WriteLoanDao,
    loanRecords: LoanRecordDao,
    writeLoanRecords: WriteLoanRecordDao,
    savingsGoals: SavingsGoalDao,
    writeSavingsGoals: WriteSavingsGoalDao,
    categoryRules: CategoryRuleDao,
    writeCategoryRules: WriteCategoryRuleDao,
    exchangeRates: ExchangeRatesDao,
    writeExchangeRates: WriteExchangeRatesDao,
    tags: TagDao,
    writeTags: WriteTagDao,
    tagAssociations: TagAssociationDao,
    writeTagAssociations: WriteTagAssociationDao,
) {
    private class Table<T>(val read: suspend () -> List<T>, val write: suspend (List<T>) -> Unit) {
        suspend fun missingFrom(before: List<*>): (suspend () -> Unit)? {
            val now = read().toHashSet()

            @Suppress("UNCHECKED_CAST")
            val missing = (before as List<T>).filterNot(now::contains)
            return if (missing.isEmpty()) null else ({ write(missing) })
        }
    }

    private val all: List<Table<*>> = listOf(
        Table({ accounts.findAll() }, writeAccounts::saveMany),
        Table({ categories.findAll() }, writeCategories::saveMany),
        Table(transactions::findAll, writeTransactions::saveMany),
        Table(plannedPayments::findAll, writePlannedPayments::saveMany),
        Table(budgets::findAll, writeBudgets::saveMany),
        Table(loans::findAll, writeLoans::saveMany),
        Table(loanRecords::findAll, writeLoanRecords::saveMany),
        Table(savingsGoals::findAll, writeSavingsGoals::saveMany),
        Table(categoryRules::findAll, writeCategoryRules::saveMany),
        Table({ exchangeRates.findAll().first() }, writeExchangeRates::saveMany),
        Table(tags::findAll) { rows -> rows.forEach { writeTags.save(it) } },
        Table(tagAssociations::findAll) { rows -> rows.forEach { writeTagAssociations.save(it) } },
    )

    suspend fun read(): List<List<*>> = all.map { it.read() }

    /** Writes back the rows of [before] that are gone or changed; null when there are none. */
    suspend fun missingSince(before: List<List<*>>): (suspend () -> Unit)? {
        val writes = all.zip(before).mapNotNull { (table, rows) -> table.missingFrom(rows) }
        return if (writes.isEmpty()) null else ({ writes.forEach { it() } })
    }
}
