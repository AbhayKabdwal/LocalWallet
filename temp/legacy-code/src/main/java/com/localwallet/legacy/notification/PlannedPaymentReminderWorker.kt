package com.localwallet.wallet.domain.deprecated.logic.notification

import com.localwallet.data.db.dao.read.AccountDao
import com.localwallet.ui.R
import com.localwallet.legacy.utils.format
import com.localwallet.legacy.money.Ledger
import com.localwallet.domain.work.WorkerCreator
import dagger.assisted.AssistedFactory
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.localwallet.base.legacy.SharedPrefs
import com.localwallet.base.time.TimeConverter
import com.localwallet.base.time.TimeProvider
import com.localwallet.data.db.dao.read.TransactionDao
import com.localwallet.data.db.entity.TransactionEntity
import com.localwallet.domain.AppStarter
import com.localwallet.legacy.utils.atEndOfDay
import com.localwallet.wallet.android.notification.WalletNotificationChannel
import com.localwallet.wallet.android.notification.NotificationService
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.absoluteValue

/**
 * Tells the user, on the day, about a payment they planned.
 *
 * A planned payment that only appears inside the app is a reminder the user
 * has to remember to go and look at, which is the thing they were trying to
 * avoid by planning it. The bill is due whether or not the app was opened
 * that morning.
 */
class PlannedPaymentReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val transactionDao: TransactionDao,
    private val accountDao: AccountDao,
    private val ledger: Ledger,
    private val notificationService: NotificationService,
    private val sharedPrefs: SharedPrefs,
    private val appStarter: AppStarter,
    private val timeProvider: TimeProvider,
    private val timeConverter: TimeConverter,
) : CoroutineWorker(appContext, params) {

    @Suppress("TooGenericExceptionCaught")
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        if (!sharedPrefs.getBoolean(SharedPrefs.SHOW_NOTIFICATIONS, true)) {
            return@withContext Result.success()
        }

        try {
            dueToday().forEach { notify(it) }
            Result.success()
        } catch (e: Exception) {
            Result.failure()
        }
    }

    /**
     * Planned payments whose due date is today and which have not been paid.
     *
     * A paid one carries a `dateTime`; an unpaid one has only a `dueDate`.
     * Without that check the user would be reminded to pay a bill they
     * settled an hour earlier, which is the fastest way to have the whole
     * reminder ignored.
     */
    private suspend fun dueToday(): List<TransactionEntity> = with(timeConverter) {
        val today = timeProvider.localDateNow()
        transactionDao.findAllDueToBetween(
            startDate = today.atStartOfDay().toUTC(),
            endDate = today.atEndOfDay().toUTC(),
        ).filter { it.dateTime == null }
    }

    private suspend fun notify(payment: TransactionEntity) {
        val notification = notificationService
            .defaultWalletNotification(
                channel = WalletNotificationChannel.PLANNED_PAYMENT,
                priority = NotificationCompat.PRIORITY_HIGH,
            )
            .setContentTitle(payment.title ?: applicationContext.getString(R.string.payment_due_today))
            .setContentText(
                applicationContext.getString(R.string.planned_payment_due_today, amount(payment)),
            )
            .setContentIntent(contentIntent())

        // Keyed on the payment, so a second run of the worker replaces the
        // earlier notification for the same bill instead of stacking a
        // duplicate on top of it.
        notificationService.showNotification(notification, payment.id.hashCode())
    }

    private suspend fun amount(payment: TransactionEntity): String {
        if (!sharedPrefs.showAmountsInNotifications) {
            return applicationContext.getString(R.string.planned_payment)
        }
        val currency = accountDao.findById(payment.accountId)?.currency ?: ledger.currency()
        return "${payment.amount.absoluteValue.format(currency)} $currency"
    }

    private fun contentIntent(): PendingIntent = PendingIntent.getActivity(
        applicationContext,
        PLANNED_PAYMENTS_REQUEST_CODE,
        appStarter.defaultStartIntent(),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        private const val PLANNED_PAYMENTS_REQUEST_CODE = 2001
    }

    @AssistedFactory
    interface Creator : WorkerCreator<PlannedPaymentReminderWorker>
}
