package com.localwallet.wallet.domain.deprecated.logic.notification

import com.localwallet.legacy.money.CreditCardStatusUseCase
import com.localwallet.data.repository.AccountRepository
import java.time.format.FormatStyle
import com.localwallet.domain.work.WorkerCreator
import dagger.assisted.AssistedFactory
import android.app.PendingIntent
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.localwallet.base.legacy.SharedPrefs
import com.localwallet.base.time.TimeProvider
import com.localwallet.domain.AppStarter
import com.localwallet.domain.StartScreen
import com.localwallet.legacy.money.BudgetAlerts
import com.localwallet.legacy.money.BudgetProgress
import com.localwallet.legacy.money.BudgetProgressUseCase
import com.localwallet.legacy.money.Ledger
import com.localwallet.legacy.utils.format
import com.localwallet.ui.R
import com.localwallet.wallet.android.notification.NotificationService
import com.localwallet.wallet.android.notification.WalletNotificationChannel
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlin.math.abs

/** Budget alerts and the monthly recap. */
class MoneyNotifications @Inject constructor(
    @ApplicationContext private val context: Context,
    private val budgetProgress: BudgetProgressUseCase,
    private val ledger: Ledger,
    private val accountRepository: AccountRepository,
    private val creditCardStatus: CreditCardStatusUseCase,
    private val notificationService: NotificationService,
    private val appStarter: AppStarter,
    private val sharedPrefs: SharedPrefs,
) {
    private val enabled: Boolean get() = sharedPrefs.getBoolean(SharedPrefs.SHOW_NOTIFICATIONS, true)

    @Suppress("TooGenericExceptionCaught")
    suspend fun check() = withContext(Dispatchers.IO) {
        if (!enabled) return@withContext
        try {
            // Leaving the app and the daily check may come together.
            lock.withLock {
                checkBudgets()
                checkCards()
                checkRecap()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Money notifications failed")
        }
    }

    private suspend fun checkBudgets() {
        budgetProgress().forEach { progress ->
            val key = "budget_alert_${progress.budget.id}"
            if (BudgetAlerts.isDue(progress, sharedPrefs.getString(key, null))) {
                notifyBudget(progress, ledger.currency())
                sharedPrefs.putString(key, BudgetAlerts.record(progress))
            }
        }
    }

    private fun notifyBudget(progress: BudgetProgress, currency: String) {
        val left = progress.available - progress.spent
        val amount = "${abs(left).format(currency)} $currency"
        show(
            channel = WalletNotificationChannel.BUDGET,
            id = progress.budget.id.hashCode(),
            screen = StartScreen.Budgets,
            title = context.getString(
                if (left > 0) R.string.budget_nearly_used else R.string.budget_all_used,
                progress.budget.name,
            ),
            text = when {
                !sharedPrefs.showAmountsInNotifications -> context.getString(R.string.tap_for_details)
                left > 0 && !progress.isMonthly -> context.getString(
                    R.string.budget_left_until,
                    amount,
                    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(progress.end.minusDays(1)),
                )

                left > 0 -> context.getString(R.string.budget_left_until_month_end, amount)
                left < 0 -> context.getString(R.string.budget_over_by, amount)
                !progress.isMonthly -> context.getString(R.string.budget_nothing_left_period)
                else -> context.getString(R.string.budget_nothing_left)
            },
        )
    }

    /** Once per statement, a few days before it has to be paid. */
    private suspend fun checkCards() {
        val today = ledger.today
        accountRepository.findAll().filter { it.card != null }.forEach { account ->
            val status = creditCardStatus(account) ?: return@forEach
            val dueDate = status.dueDate ?: return@forEach
            val key = "card_due_${account.id.value}"
            if (status.due <= 0 || today !in dueDate.minusDays(CARD_DUE_DAYS_BEFORE)..dueDate ||
                sharedPrefs.getString(key, null) == dueDate.toString()
            ) {
                return@forEach
            }
            val currency = account.asset.code
            show(
                channel = WalletNotificationChannel.PLANNED_PAYMENT,
                id = account.id.value.hashCode(),
                screen = null,
                title = context.getString(
                    R.string.credit_card_due_soon,
                    account.name.value,
                    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(dueDate),
                ),
                text = if (sharedPrefs.showAmountsInNotifications) {
                    context.getString(R.string.credit_card_due_amount, "${status.due.format(currency)} $currency")
                } else {
                    context.getString(R.string.tap_for_details)
                },
            )
            sharedPrefs.putString(key, dueDate.toString())
        }
    }

    private suspend fun checkRecap() {
        val months = ledger.months
        val current = months.startOf(ledger.today)
        val last = sharedPrefs.getLong(LAST_RECAP, 0)
        if (last == current.toEpochDay()) return
        sharedPrefs.putLong(LAST_RECAP, current.toEpochDay())
        // The first time, the month change may be weeks ago.
        if (last == 0L) return

        val month = months.shift(current, -1)
        val spent = spentBetween(month, current)
        if (spent <= 0.0) return
        val currency = ledger.currency()
        show(
            channel = WalletNotificationChannel.MONTHLY_RECAP,
            id = RECAP_ID,
            screen = StartScreen.Recap,
            title = context.getString(
                R.string.recap_ready,
                DateTimeFormatter.ofPattern("LLLL", Locale.getDefault()).format(month),
            ),
            text = if (sharedPrefs.showAmountsInNotifications) {
                context.getString(R.string.recap_spent, "${spent.format(currency)} $currency")
            } else {
                context.getString(R.string.tap_for_details)
            },
        )
    }

    private suspend fun spentBetween(from: LocalDate, until: LocalDate): Double =
        ledger.settled(from, until).filter { it.isExpense }.sumOf { it.amount }

    private fun show(
        channel: WalletNotificationChannel,
        id: Int,
        /** Null opens the app where it starts. */
        screen: StartScreen?,
        title: String,
        text: String,
    ) {
        val notification = notificationService.defaultWalletNotification(channel)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(
                PendingIntent.getActivity(
                    context,
                    screen?.ordinal ?: START_REQUEST_CODE,
                    screen?.let(appStarter::startIntent) ?: appStarter.defaultStartIntent(),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            )
        notificationService.showNotification(notification, id)
    }

    private companion object {
        const val LAST_RECAP = "last_recap_month"
        const val CARD_DUE_DAYS_BEFORE = 3L
        const val START_REQUEST_CODE = 2004
        const val RECAP_ID = 2003
        val lock = Mutex()
    }
}

class MoneyNotificationsWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val notifications: MoneyNotifications,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        notifications.check()
        return Result.success()
    }

    @AssistedFactory
    interface Creator : WorkerCreator<MoneyNotificationsWorker>
}

/** Every morning, for months that end and transactions that arrive without the app being opened. */
class MoneyNotificationsScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val timeProvider: TimeProvider,
) {
    fun schedule() {
        val now = timeProvider.localNow()
        val today = now.toLocalDate().atTime(LocalTime.of(HOUR, MINUTE))
        val first = if (today > now) today else today.plusDays(1)
        val work = PeriodicWorkRequestBuilder<MoneyNotificationsWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(Duration.between(now, first).toMinutes(), TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork("money_notifications", ExistingPeriodicWorkPolicy.KEEP, work)
    }

    private companion object {
        const val HOUR = 9
        const val MINUTE = 5
    }
}

/** Whoever locks the app or hides the balance doesn't want sums on the lock screen. */
internal val SharedPrefs.showAmountsInNotifications: Boolean
    get() = !getBoolean(SharedPrefs.APP_LOCK_ENABLED, false) &&
        !getBoolean(SharedPrefs.HIDE_CURRENT_BALANCE, false)
