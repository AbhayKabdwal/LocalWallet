package com.localwallet.wallet.android.notification

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.content.ContextCompat
import com.localwallet.ui.R

enum class WalletNotificationChannel(
    val channelId: String,
    val channelName: String,
    val description: String,
    val importance: Int = NotificationManager.IMPORTANCE_MAX,
    val bypassDnd: Boolean = true
) {
    TRANSACTION_REMINDER(
        channelId = "transaction_reminder",
        channelName = "Transaction reminder",
        description = "Reminding you to record your transactions on a daily basis.",
        importance = NotificationManager.IMPORTANCE_HIGH,
        bypassDnd = false
    ),
    PLANNED_PAYMENT(
        channelId = "planned_payment",
        channelName = "Planned payments",
        description = "Telling you on the day when a payment you planned is due.",
        importance = NotificationManager.IMPORTANCE_HIGH,
        bypassDnd = false
    ),
    AUTO_BACKUP(
        channelId = "auto_backup",
        channelName = "Automatic backups",
        description = "Telling you when an automatic backup could not be saved.",
        importance = NotificationManager.IMPORTANCE_DEFAULT,
        bypassDnd = false
    ),
    BUDGET(
        channelId = "budget_alert",
        channelName = "Budget alerts",
        description = "Telling you when 80% of a budget is used, and when all of it is.",
        importance = NotificationManager.IMPORTANCE_DEFAULT,
        bypassDnd = false
    ),
    MONTHLY_RECAP(
        channelId = "monthly_recap",
        channelName = "Monthly recap",
        description = "A short summary when a month is over.",
        importance = NotificationManager.IMPORTANCE_DEFAULT,
        bypassDnd = false
    );

    @SuppressLint("WrongConstant")
    fun create(context: Context): NotificationChannel {
        // Create the NotificationChannel, but only on API 26+ because
        // the NotificationChannel class is new and not in the support library
        val colorPurple = ContextCompat.getColor(context, R.color.green)
        val channel = NotificationChannel(
            channelId,
            channelName,
            importance
        )
        channel.description = description
        channel.lightColor = colorPurple
        channel.enableLights(true)
        channel.enableVibration(true)
        channel.setBypassDnd(false)
        return channel
    }
}
