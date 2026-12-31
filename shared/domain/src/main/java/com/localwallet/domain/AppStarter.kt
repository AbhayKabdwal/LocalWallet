package com.localwallet.domain

import android.content.Intent
import com.localwallet.base.model.TransactionType

/**
 * A component used to start the **RootActivity** without knowing about it.
 */
interface AppStarter {
    fun getRootIntent(): Intent
    fun defaultStartIntent(): Intent
    fun addTransactionStartIntent(type: TransactionType): Intent

    /** Opens [screen] with the main screen behind it. */
    fun startIntent(screen: StartScreen): Intent
}

/** Screens a notification or a widget can open. */
enum class StartScreen { AutoBackup, Budgets, Recap, BillCalendar }
