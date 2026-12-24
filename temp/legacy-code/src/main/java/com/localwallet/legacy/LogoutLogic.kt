package com.localwallet.legacy

import com.localwallet.data.file.ReceiptStore
import com.localwallet.data.db.dao.write.WriteCategoryRuleDao
import com.localwallet.data.db.dao.write.WriteSavingsGoalDao
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.localwallet.base.legacy.SharedPrefs
import com.localwallet.base.storage.UserDataStore
import com.localwallet.data.DataObserver
import com.localwallet.data.DataWriteEvent
import com.localwallet.data.db.dao.read.UserDao
import com.localwallet.data.db.dao.write.WriteBudgetDao
import com.localwallet.data.db.dao.write.WriteLoanDao
import com.localwallet.data.db.dao.write.WriteLoanRecordDao
import com.localwallet.data.db.dao.write.WritePlannedPaymentRuleDao
import com.localwallet.data.db.dao.write.WriteSettingsDao
import com.localwallet.data.repository.AccountRepository
import com.localwallet.data.repository.CategoryRepository
import com.localwallet.data.repository.ExchangeRatesRepository
import com.localwallet.data.repository.TagRepository
import com.localwallet.data.repository.TransactionRepository
import com.localwallet.legacy.utils.ioThread
import com.localwallet.navigation.Navigation
import com.localwallet.navigation.OnboardingScreen
import javax.inject.Inject

@Deprecated("Migrate to an UseCase in the domain layer.")
class LogoutLogic @Inject constructor(
    private val sharedPrefs: SharedPrefs,
    private val navigation: Navigation,
    private val dataObserver: DataObserver,
    private val dataStore: DataStore<Preferences>,
    private val accountRepository: AccountRepository,
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val tagRepository: TagRepository,
    private val userDao: UserDao,
    private val writeSettingsDao: WriteSettingsDao,
    private val writePlannedPaymentRuleDao: WritePlannedPaymentRuleDao,
    private val writeBudgetDao: WriteBudgetDao,
    private val writeLoanDao: WriteLoanDao,
    private val writeLoanRecordDao: WriteLoanRecordDao,
    private val exchangeRatesRepository: ExchangeRatesRepository,
    private val writeSavingsGoalDao: WriteSavingsGoalDao,
    private val writeCategoryRuleDao: WriteCategoryRuleDao,
    private val otherStores: Set<@JvmSuppressWildcards UserDataStore>,
    private val receiptStore: ReceiptStore,
) {
    suspend fun logout() {
        ioThread {
            deleteAllData()
            dataStore.edit {
                it.clear()
            }
            sharedPrefs.removeAll()
        }

        dataObserver.post(DataWriteEvent.AllDataChange)
        navigation.resetBackStack()
        navigation.navigateTo(OnboardingScreen)
    }

    private suspend fun deleteAllData() {
        accountRepository.deleteAll()
        transactionRepository.deleteAll()
        categoryRepository.deleteAll()
        tagRepository.deleteAll()
        writeSettingsDao.deleteAll()
        writePlannedPaymentRuleDao.deleteAll()
        userDao.deleteAll()
        writeBudgetDao.deleteAll()
        writeLoanDao.deleteAll()
        writeLoanRecordDao.deleteAll()
        exchangeRatesRepository.deleteAll()
        writeSavingsGoalDao.deleteAll()
        writeCategoryRuleDao.deleteAll()
        otherStores.forEach { it.deleteAll() }
        receiptStore.deleteAll()
    }
}
