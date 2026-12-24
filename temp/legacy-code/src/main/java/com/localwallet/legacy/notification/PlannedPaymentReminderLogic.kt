package com.localwallet.wallet.domain.deprecated.logic.notification

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.localwallet.base.legacy.SharedPrefs
import com.localwallet.legacy.utils.timeNowLocal
import com.localwallet.legacy.utils.toEpochSeconds
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * Schedules the daily check for planned payments falling due.
 *
 * Runs in the morning rather than in the evening like the "record your
 * transactions" nudge: a bill you are told about at 9am can still be paid
 * that day, which is the entire point of the reminder.
 */
class PlannedPaymentReminderLogic @Inject constructor(
    @ApplicationContext
    private val appContext: Context,
    private val sharedPrefs: SharedPrefs,
) {
    fun scheduleReminder() {
        if (!sharedPrefs.getBoolean(SharedPrefs.SHOW_NOTIFICATIONS, true)) return

        val now = timeNowLocal()
        val todayAtNine = now.withHour(REMINDER_HOUR).withMinute(0).withSecond(0)
        val firstRun = if (todayAtNine.isAfter(now)) todayAtNine else todayAtNine.plusDays(1)
        val initialDelaySeconds = firstRun.toEpochSeconds() - now.toEpochSeconds()

        val work = PeriodicWorkRequestBuilder<PlannedPaymentReminderWorker>(24, TimeUnit.HOURS)
            .apply {
                if (initialDelaySeconds > 0) {
                    setInitialDelay(initialDelaySeconds, TimeUnit.SECONDS)
                }
            }
            .build()

        val workManager = WorkManager.getInstance(appContext)
        workManager.cancelUniqueWork(OLD_WORK_NAME)
        workManager
            .enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                // KEEP, so re-opening the app does not reset the schedule and
                // push the next run another day out.
                ExistingPeriodicWorkPolicy.KEEP,
                work,
            )
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "planned_payment_reminder_work_v2"

        // WorkManager stores the worker's class name with the schedule. v1
        // points at a class that has since moved package, and KEEP would hold
        // on to that dead schedule, so v2 replaces it.
        private const val OLD_WORK_NAME = "planned_payment_reminder_work"
        private const val REMINDER_HOUR = 9
    }
}
