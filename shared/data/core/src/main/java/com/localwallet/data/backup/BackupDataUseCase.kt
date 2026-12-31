package com.localwallet.data.backup

import com.localwallet.data.repository.TagRepository
import com.localwallet.data.repository.CategoryRepository
import android.net.Uri
import arrow.core.Either
import com.localwallet.base.legacy.SharedPrefs
import com.localwallet.base.threading.DispatchersProvider
import com.localwallet.data.DataObserver
import com.localwallet.data.DataWriteEvent
import com.localwallet.data.db.dao.read.AccountDao
import com.localwallet.data.db.dao.read.BudgetDao
import com.localwallet.data.db.dao.read.CategoryDao
import com.localwallet.data.db.dao.read.CategoryRuleDao
import com.localwallet.data.db.dao.read.LoanDao
import com.localwallet.data.db.dao.read.LoanRecordDao
import com.localwallet.data.db.dao.read.PlannedPaymentRuleDao
import com.localwallet.data.db.dao.read.SavingsGoalDao
import com.localwallet.data.db.dao.read.SettingsDao
import com.localwallet.data.db.dao.read.TagAssociationDao
import com.localwallet.data.db.dao.read.TagDao
import com.localwallet.data.db.dao.read.TransactionDao
import com.localwallet.data.db.dao.write.WriteBudgetDao
import com.localwallet.data.db.dao.write.WriteCategoryDao
import com.localwallet.data.db.dao.write.WriteCategoryRuleDao
import com.localwallet.data.db.dao.write.WriteLoanDao
import com.localwallet.data.db.dao.write.WriteLoanRecordDao
import com.localwallet.data.db.dao.write.WritePlannedPaymentRuleDao
import com.localwallet.data.db.dao.write.WriteSavingsGoalDao
import com.localwallet.data.db.dao.write.WriteSettingsDao
import com.localwallet.data.db.dao.write.WriteTagAssociationDao
import com.localwallet.data.db.dao.write.WriteTagDao
import com.localwallet.data.db.dao.write.WriteTransactionDao
import com.localwallet.data.file.FileSystem
import com.localwallet.data.file.ReceiptStore
import com.localwallet.data.repository.AccountRepository
import com.localwallet.data.repository.mapper.AccountMapper
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import timber.log.Timber
import java.io.BufferedInputStream
import java.io.File
import java.io.OutputStream
import java.util.UUID
import javax.inject.Inject

// TODO: Legacy code, needs improvements
class BackupDataUseCase @Inject constructor(
    private val accountDao: AccountDao,
    private val budgetDao: BudgetDao,
    private val categoryDao: CategoryDao,
    private val loanRecordDao: LoanRecordDao,
    private val loanDao: LoanDao,
    private val plannedPaymentRuleDao: PlannedPaymentRuleDao,
    private val settingsDao: SettingsDao,
    private val transactionDao: TransactionDao,
    private val transactionWriter: WriteTransactionDao,
    private val sharedPrefs: SharedPrefs,
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
    private val tagRepository: TagRepository,
    private val accountMapper: AccountMapper,
    private val categoryWriter: WriteCategoryDao,
    private val settingsWriter: WriteSettingsDao,
    private val budgetWriter: WriteBudgetDao,
    private val loanWriter: WriteLoanDao,
    private val loanRecordWriter: WriteLoanRecordDao,
    private val plannedPaymentRuleWriter: WritePlannedPaymentRuleDao,
    private val json: Json,
    private val dispatchersProvider: DispatchersProvider,
    private val fileSystem: FileSystem,
    private val dataObserver: DataObserver,
    private val tagsReader: TagDao,
    private val tagAssociationReader: TagAssociationDao,
    private val tagsWriter: WriteTagDao,
    private val tagAssociationWriter: WriteTagAssociationDao,
    private val savingsGoalDao: SavingsGoalDao,
    private val savingsGoalWriter: WriteSavingsGoalDao,
    private val categoryRuleDao: CategoryRuleDao,
    private val categoryRuleWriter: WriteCategoryRuleDao,
    private val receiptStore: ReceiptStore,
    private val sections: Set<@JvmSuppressWildcards BackupSection>,
) {
    /** Saves a full backup, encrypted when a [password] is given. */
    suspend fun exportToFile(
        zipFileUri: Uri,
        password: String? = null,
    ): Either<FileSystem.Failure, Unit> = withContext(dispatchersProvider.io) {
        val json = generateJsonBackup()
        val receipts = receipts()
        fileSystem.write(zipFileUri) { write(it, json, receipts, password) }
    }

    /** Writes a full backup to [out] and closes it. */
    suspend fun export(out: OutputStream, password: String) = withContext(dispatchersProvider.io) {
        out.use { write(it, generateJsonBackup(), receipts(), password) }
    }

    private fun write(out: OutputStream, json: String, receipts: List<File>, password: String?) {
        BackupZip.write(
            out = if (password != null) PasswordProtectedFile.encrypting(out, password) else out,
            json = json,
            receipts = receipts,
        )
    }

    private suspend fun receipts(): List<File> = transactionDao.findAll()
        .mapNotNull { it.attachmentUrl?.let(receiptStore::find) }
        .distinct()

    /** False when there is nothing a backup would save, as right after installing. */
    suspend fun hasData(): Boolean = withContext(dispatchersProvider.io) {
        transactionDao.findAll().isNotEmpty()
    }

    suspend fun generateJsonBackup(): String {
        return withContext(dispatchersProvider.io) {
            val accounts = async { accountDao.findAll() }
            val budgets = async { budgetDao.findAll() }
            val categories = async { categoryDao.findAll() }
            val loanRecords = async { loanRecordDao.findAll() }
            val loans = async { loanDao.findAll() }
            val plannedPaymentRules =
                async { plannedPaymentRuleDao.findAll() }
            val settings = async { settingsDao.findAll() }
            val transactions = async { transactionDao.findAll() }
            val sharedPrefs = async { getSharedPrefsData() }
            val tags = async { tagsReader.findAll() }
            val tagAssociations = async { tagAssociationReader.findAll() }
            val savingsGoals = async { savingsGoalDao.findAllIncludingArchived() }
            val categoryRules = async { categoryRuleDao.findAll() }

            val completeData = LocalWalletCompleteData(
                accounts = accounts.await(),
                budgets = budgets.await(),
                categories = categories.await(),
                loanRecords = loanRecords.await(),
                loans = loans.await(),
                plannedPaymentRules = plannedPaymentRules.await(),
                settings = settings.await(),
                transactions = transactions.await(),
                sharedPrefs = sharedPrefs.await(),
                tags = tags.await(),
                tagAssociations = tagAssociations.await(),
                savingsGoals = savingsGoals.await(),
                categoryRules = categoryRules.await(),
                sections = exportSections(),
            )

            json.encodeToString(completeData)
        }
    }

    private suspend fun exportSections(): Map<String, JsonElement> = sections
        .sortedBy { it.key }
        .mapNotNull { section -> section.export()?.let { section.key to it } }
        .toMap()

    /** Comes last and on its own: a section that can't be read must not cost the user their transactions. */
    @Suppress("TooGenericExceptionCaught")
    private suspend fun restoreSections(data: Map<String, JsonElement>) {
        sections.forEach { section ->
            try {
                data[section.key]?.let { section.restore(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.e(e, "Could not restore the ${section.key} section")
            }
        }
    }

    private fun getSharedPrefsData(): HashMap<String, String> {
        val hashmap = HashMap<String, String>()
        hashmap[SharedPrefs.SHOW_NOTIFICATIONS] =
            sharedPrefs.getBoolean(SharedPrefs.SHOW_NOTIFICATIONS, true).toString()

        hashmap[SharedPrefs.APP_LOCK_ENABLED] =
            sharedPrefs.getBoolean(SharedPrefs.APP_LOCK_ENABLED, false).toString()

        hashmap[SharedPrefs.HIDE_CURRENT_BALANCE] =
            sharedPrefs.getBoolean(SharedPrefs.HIDE_CURRENT_BALANCE, false).toString()

        hashmap[SharedPrefs.TRANSFERS_AS_INCOME_EXPENSE] =
            sharedPrefs.getBoolean(SharedPrefs.TRANSFERS_AS_INCOME_EXPENSE, false).toString()

        sharedPrefs.getString(SharedPrefs.NO_SPEND_DAYS, null)?.let {
            hashmap[SharedPrefs.NO_SPEND_DAYS] = it
        }

        return hashmap
    }

    suspend fun importBackupFile(
        backupFileUri: Uri,
        onProgress: suspend (progressPercent: Double) -> Unit
    ): ImportResult = withContext(dispatchersProvider.io) {
        val content = fileSystem.open(backupFileUri).getOrNull()
            ?: byteArrayOf().inputStream().buffered()
        content.use { importBackup(content = it, onProgress = onProgress) }
    }

    /** Whether decrypted [content] is a backup, rather than a CSV export. */
    fun isBackup(content: BufferedInputStream): Boolean = BackupZip.isZip(content)

    /** Restores an already decrypted backup: a ZIP, or the bare JSON inside one. */
    suspend fun importBackup(
        content: BufferedInputStream,
        onProgress: suspend (progressPercent: Double) -> Unit
    ): ImportResult = withContext(dispatchersProvider.io) {
        try {
            val backup = if (BackupZip.isZip(content)) {
                BackupZip.read(content, receiptStore)
            } else {
                BackupZip.Content(
                    json = content.readBytes().toString(Charsets.UTF_16),
                    receipts = emptyList(),
                )
            }
            onProgress(0.1)

            importJson(backup.json, onProgress, backup.receipts)
        } catch (e: Exception) {
            Timber.e("Import error: $e")
            ImportResult(
                rowsFound = 0,
                transactionsImported = 0,
                accountsImported = 0,
                categoriesImported = 0,
                failedRows = persistentListOf()
            )
        } finally {
            // The rows were written past these repositories, which keep a copy.
            accountRepository.forget()
            categoryRepository.forget()
            tagRepository.forget()
            dataObserver.post(DataWriteEvent.AllDataChange)
        }
    }

    suspend fun importJson(
        jsonString: String,
        onProgress: suspend (Double) -> Unit = {},
        receipts: List<String> = emptyList(),
    ): ImportResult {
        val modifiedJsonString = accommodateExistingAccountsAndCategories(jsonString)
        val localWalletCompleteData = modifiedJsonString?.let {
            json.decodeFromString<LocalWalletCompleteData>(it)
        }?.withReceipts(receipts) ?: error("Failed to parse backup JSON.")

        onProgress(0.4)
        insertDataToDb(completeData = localWalletCompleteData, onProgress = onProgress)
        onProgress(1.0)

        return ImportResult(
            rowsFound = localWalletCompleteData.transactions.size,
            transactionsImported = localWalletCompleteData.transactions.size,
            accountsImported = localWalletCompleteData.accounts.size,
            categoriesImported = localWalletCompleteData.categories.size,
            failedRows = persistentListOf()
        )
    }

    /** The paths in a backup are those of the phone it was made on. */
    private fun LocalWalletCompleteData.withReceipts(receipts: List<String>) = copy(
        transactions = transactions.map { trn ->
            val name = trn.attachmentUrl?.substringAfterLast('/')
            if (name in receipts) {
                trn.copy(attachmentUrl = name?.let(receiptStore::file)?.absolutePath)
            } else {
                trn
            }
        }
    )

    private suspend fun accommodateExistingAccountsAndCategories(jsonString: String?): String? {
        if (jsonString == null) return null

        val localWalletCompleteData = json.decodeFromString<LocalWalletCompleteData>(jsonString)
        val replacementPairs = getReplacementPairs(localWalletCompleteData)

        var modifiedString = jsonString
        replacementPairs.forEach {
            modifiedString = modifiedString!!.replace(it.first.toString(), it.second.toString())
        }

        return modifiedString
    }

    private suspend fun insertDataToDb(
        completeData: LocalWalletCompleteData,
        onProgress: suspend (progressPercent: Double) -> Unit = {}
    ) {
        withContext(dispatchersProvider.io) {
            transactionWriter.saveMany(completeData.transactions)
            onProgress(0.6)

            val accounts = async {
                val domainAccounts = with(accountMapper) {
                    completeData.accounts.mapNotNull { entity ->
                        entity.toDomain().getOrNull()
                    }
                }
                accountRepository.saveMany(domainAccounts)
            }
            val budgets = async { budgetWriter.saveMany(completeData.budgets) }
            val categories =
                async { categoryWriter.saveMany(completeData.categories) }
            accounts.await()
            budgets.await()
            categories.await()

            onProgress(0.7)

            val loans = async { loanWriter.saveMany(completeData.loans) }
            val loanRecords =
                async { loanRecordWriter.saveMany(completeData.loanRecords) }

            loans.await()
            loanRecords.await()

            onProgress(0.8)

            val tags = async { tagsWriter.save(completeData.tags) }
            val tagAssociations = async { tagAssociationWriter.save(completeData.tagAssociations) }

            val savingsGoals = async { savingsGoalWriter.saveMany(completeData.savingsGoals) }
            val categoryRules = async { categoryRuleWriter.saveMany(completeData.categoryRules) }

            val plannedPayments =
                async { plannedPaymentRuleWriter.saveMany(completeData.plannedPaymentRules) }
            val settings = async {
                settingsWriter.deleteAll()
                settingsWriter.saveMany(completeData.settings)
            }

            sharedPrefs.putBoolean(
                SharedPrefs.SHOW_NOTIFICATIONS,
                (completeData.sharedPrefs[SharedPrefs.SHOW_NOTIFICATIONS] ?: "true").toBoolean()
            )

            sharedPrefs.putBoolean(
                SharedPrefs.APP_LOCK_ENABLED,
                (completeData.sharedPrefs[SharedPrefs.APP_LOCK_ENABLED] ?: "false").toBoolean()
            )

            sharedPrefs.putBoolean(
                SharedPrefs.HIDE_CURRENT_BALANCE,
                (completeData.sharedPrefs[SharedPrefs.HIDE_CURRENT_BALANCE] ?: "false").toBoolean()
            )

            sharedPrefs.putBoolean(
                SharedPrefs.TRANSFERS_AS_INCOME_EXPENSE,
                (
                        completeData.sharedPrefs[SharedPrefs.TRANSFERS_AS_INCOME_EXPENSE]
                            ?: "false"
                        ).toBoolean()
            )

            completeData.sharedPrefs[SharedPrefs.NO_SPEND_DAYS]?.let {
                sharedPrefs.putString(SharedPrefs.NO_SPEND_DAYS, it)
            }

            plannedPayments.await()
            settings.await()
            tags.await()
            tagAssociations.await()
            savingsGoals.await()
            categoryRules.await()
            restoreSections(completeData.sections)

            onProgress(0.9)
        }
    }

    /** This is used to replace account & category Ids in backup data with existing Ids
     *  This removes the problem of duplicate Accounts & Categories
     *
     *  returns a Pair<A,B> of IDs where A is the UUID that needs to be replaced with B
     */
    private suspend fun getReplacementPairs(
        completeData: LocalWalletCompleteData
    ): List<Pair<UUID, UUID>> {
        return withContext(dispatchersProvider.io) {
            val existingAccountsList = accountDao.findAll()
            val existingCategoryList = categoryDao.findAll()

            val backupAccountsList = completeData.accounts
            val backupCategoryList = completeData.categories

            if (existingAccountsList.isEmpty() && existingCategoryList.isEmpty()) {
                return@withContext emptyList()
            }

            val sumAccountList = existingAccountsList + backupAccountsList
            val sumCategoriesList = existingCategoryList + backupCategoryList

            val accountsReplace = async {
                sumAccountList.groupBy { it.name }.filter { it.value.size == 2 }.map {
                    val accountsZero = it.value[0]
                    val accountsFirst = it.value[1]

                    if (backupAccountsList.contains(accountsZero)) {
                        Pair(accountsZero.id, accountsFirst.id)
                    } else {
                        Pair(accountsFirst.id, accountsZero.id)
                    }
                }
            }

            val categoriesReplace = async {
                sumCategoriesList.groupBy { it.name }.filter { it.value.size == 2 }.map {
                    val categoryZero = it.value[0]
                    val categoryFirst = it.value[1]

                    if (completeData.categories.contains(categoryZero)) {
                        Pair(categoryZero.id, categoryFirst.id)
                    } else {
                        Pair(categoryFirst.id, categoryZero.id)
                    }
                }
            }

            accountsReplace.await() + categoriesReplace.await()
        }
    }
}
