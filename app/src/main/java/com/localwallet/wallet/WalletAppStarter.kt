package com.localwallet.wallet

import com.localwallet.domain.StartScreen
import android.content.Context
import android.content.Intent
import com.localwallet.base.model.TransactionType
import com.localwallet.domain.AppStarter
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class WalletAppStarter @Inject constructor(
    @ApplicationContext
    private val context: Context
) : AppStarter {

    override fun getRootIntent(): Intent {
        return Intent(context, RootActivity::class.java)
    }

    override fun defaultStartIntent(): Intent {
        return getRootIntent().apply {
            applyWidgetStartFlags()
        }
    }

    override fun addTransactionStartIntent(type: TransactionType): Intent {
        return getRootIntent().apply {
            // A distinct action per type keeps the widgets' PendingIntents apart,
            // because Intent.filterEquals() ignores extras.
            action = "$ACTION_ADD_TRANSACTION_PREFIX${type.name}"
            putExtra(RootViewModel.EXTRA_ADD_TRANSACTION_TYPE, type)
            applyWidgetStartFlags()
        }
    }

    override fun startIntent(screen: StartScreen): Intent {
        return getRootIntent().apply {
            action = "$ACTION_OPEN_PREFIX${screen.name}"
            putExtra(RootViewModel.EXTRA_START_SCREEN, screen.name)
            applyWidgetStartFlags()
        }
    }

    private fun Intent.applyWidgetStartFlags() {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
    }

    private companion object {
        const val ACTION_OPEN_PREFIX = "com.localwallet.wallet.ACTION_OPEN_"
        const val ACTION_ADD_TRANSACTION_PREFIX = "com.localwallet.wallet.ACTION_ADD_TRANSACTION_"
    }
}
