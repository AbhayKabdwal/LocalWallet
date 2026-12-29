package com.localwallet.wallet.android.notification

import androidx.annotation.StringRes
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.content.ContextCompat
import com.localwallet.ui.R

enum class WalletNotificationChannel(
    val channelId: String,
    @StringRes val channelName: Int,
    @StringRes val description: Int,
    val importance: Int = NotificationManager.IMPORTANCE_MAX,
    val bypassDnd: Boolean = true
) {
    TRANSACTION_REMINDER(
        channelId = "transaction_reminder",
        channelName = R.string.channel_transaction_reminder,
        description = R.string.channel_transaction_reminder_description,
        importance = NotificationManager.IMPORTANCE_HIGH,
        bypassDnd = false
    ),
    PLANNED_PAYMENT(
        channelId = "planned_payment",
        channelName = R.string.channel_planned_payment,
        description = R.string.channel_planned_payment_description,
        importance = NotificationManager.IMPORTANCE_HIGH,
        bypassDnd = false
    ),
    AUTO_BACKUP(
        channelId = "auto_backup",
        channelName = R.string.channel_auto_backup,
        description = R.string.channel_auto_backup_description,
        importance = NotificationManager.IMPORTANCE_DEFAULT,
        bypassDnd = false
    ),
    BUDGET(
        channelId = "budget_alert",
        channelName = R.string.channel_budget_alert,
        description = R.string.channel_budget_alert_description,
        importance = NotificationManager.IMPORTANCE_DEFAULT,
        bypassDnd = false
    ),
    MONTHLY_RECAP(
        channelId = "monthly_recap",
        channelName = R.string.channel_monthly_recap,
        description = R.string.channel_monthly_recap_description,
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
            context.getString(channelName),
            importance
        )
        channel.description = context.getString(description)
        channel.lightColor = colorPurple
        channel.enableLights(true)
        channel.enableVibration(true)
        channel.setBypassDnd(false)
        return channel
    }
}
