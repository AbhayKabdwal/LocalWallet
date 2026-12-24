package com.localwallet.autobackup

import com.localwallet.domain.work.WorkerCreator
import dagger.assisted.AssistedFactory
import com.localwallet.domain.StartScreen
import android.app.PendingIntent
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.localwallet.base.legacy.SharedPrefs
import com.localwallet.domain.AppStarter
import com.localwallet.ui.R
import com.localwallet.wallet.android.notification.NotificationService
import com.localwallet.wallet.android.notification.WalletNotificationChannel
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class AutoBackupWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val runAutoBackup: RunAutoBackup,
    private val notificationService: NotificationService,
    private val appStarter: AppStarter,
    private val sharedPrefs: SharedPrefs,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val problem = runAutoBackup.run()
        return when {
            problem == null -> {
                notificationService.dismissNotification(NOTIFICATION_ID)
                Result.success()
            }
            // A busy storage app is often fine a little later; the rest needs the user.
            problem == BackupProblem.NotSaved && runAttemptCount < RETRIES -> Result.retry()
            else -> {
                if (sharedPrefs.getBoolean(SharedPrefs.SHOW_NOTIFICATIONS, true)) notify(problem)
                Result.failure()
            }
        }
    }

    private fun notify(problem: BackupProblem) {
        val notification = notificationService
            .defaultWalletNotification(WalletNotificationChannel.AUTO_BACKUP)
            .setContentTitle(applicationContext.getString(R.string.auto_backup_failed))
            .setContentText(applicationContext.getString(problem.text))
            .setContentIntent(
                PendingIntent.getActivity(
                    applicationContext,
                    NOTIFICATION_ID,
                    appStarter.startIntent(StartScreen.AutoBackup),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            )
        notificationService.showNotification(notification, NOTIFICATION_ID)
    }

    private companion object {
        const val RETRIES = 2
        const val NOTIFICATION_ID = 2002
    }

    @AssistedFactory
    interface Creator : WorkerCreator<AutoBackupWorker>
}

class AutoBackupScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: AutoBackupSettings,
) {

    /** The next run is a full period away: turning it on saves the first backup itself. */
    fun schedule(frequency: Frequency) = enqueue(frequency, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE)

    /** Brings the schedule back if Android lost it. Otherwise leaves its timing alone. */
    fun ensureScheduled() {
        settings.current()?.let { enqueue(it.frequency, ExistingPeriodicWorkPolicy.KEEP) }
    }

    private fun enqueue(frequency: Frequency, policy: ExistingPeriodicWorkPolicy) {
        val work = PeriodicWorkRequestBuilder<AutoBackupWorker>(frequency.days, TimeUnit.DAYS)
            .setInitialDelay(frequency.days, TimeUnit.DAYS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            policy,
            work,
        )
    }

    fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    private companion object {
        const val WORK_NAME = "auto_backup"
    }
}
