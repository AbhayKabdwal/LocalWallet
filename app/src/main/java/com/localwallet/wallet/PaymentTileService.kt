package com.localwallet.wallet

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.localwallet.base.model.TransactionType
import com.localwallet.domain.AppStarter
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** Quick Settings tile that opens the new expense screen. */
@AndroidEntryPoint
class PaymentTileService : TileService() {

    @Inject
    lateinit var appStarter: AppStarter

    override fun onStartListening() {
        super.onStartListening()
        // It's a shortcut, not a switch, so it never shows as "on".
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        // On a locked phone, ask for the screen lock first.
        if (isLocked) unlockAndRun(::addExpense) else addExpense()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun addExpense() {
        val intent = appStarter.addTransactionStartIntent(TransactionType.EXPENSE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(
                PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
            )
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
