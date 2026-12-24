package com.localwallet.home.tips

import android.os.Build
import com.localwallet.base.legacy.SharedPrefs
import com.localwallet.base.time.TimeProvider
import com.localwallet.data.db.dao.read.PlannedPaymentRuleDao
import com.localwallet.data.repository.TransactionRepository
import com.localwallet.smsimport.notifications.NotificationSourceSettings
import javax.inject.Inject

class TipsRepository @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val plannedPaymentRuleDao: PlannedPaymentRuleDao,
    private val notificationSource: NotificationSourceSettings,
    private val sharedPrefs: SharedPrefs,
    private val timeProvider: TimeProvider,
) {
    suspend fun current(): Tip? = Tip.next(
        facts = TipFacts(
            transactions = transactionRepository.countHappenedTransactions().value,
            plannedPayments = plannedPaymentRuleDao.countPlannedPayments(),
            readsMessages = notificationSource.enabled(),
            hasBackup = sharedPrefs.getBoolean(SharedPrefs.DATA_BACKUP_COMPLETED, false),
            sdk = Build.VERSION.SDK_INT,
        ),
        closed = { sharedPrefs.getBoolean(it.key, false) },
        off = sharedPrefs.getBoolean(SharedPrefs.TIPS_OFF, false),
        closedOneToday = sharedPrefs.getLong(SharedPrefs.LAST_TIP_CLOSED_DAY, -1) == today(),
    )

    fun close(tip: Tip) {
        if (!tip.closable) return
        sharedPrefs.putBoolean(tip.key, true)
        sharedPrefs.putLong(SharedPrefs.LAST_TIP_CLOSED_DAY, today())
    }

    fun turnOff() = sharedPrefs.putBoolean(SharedPrefs.TIPS_OFF, true)

    private fun today(): Long = timeProvider.localDateNow().toEpochDay()

    private val Tip.key: String get() = id + SharedPrefs._CARD_DISMISSED
}
