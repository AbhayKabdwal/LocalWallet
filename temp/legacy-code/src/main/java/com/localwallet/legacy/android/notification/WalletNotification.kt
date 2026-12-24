package com.localwallet.wallet.android.notification

import android.content.Context
import androidx.core.app.NotificationCompat

class WalletNotification(
    context: Context,
    val walletChannel: WalletNotificationChannel
) : NotificationCompat.Builder(context, walletChannel.channelId)
