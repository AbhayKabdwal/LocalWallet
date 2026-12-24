package com.localwallet.wallet.domain.pure.transaction

import com.localwallet.data.model.Transaction

/**
 * Balance-adjustment transactions are the ones the app creates to reconcile an
 * account's balance - either from "Adjust balance" on the account screen
 * ([com.localwallet.wallet.domain.deprecated.logic.WalletAccountLogic.adjustBalance])
 * or from the SMS balance check
 * ([com.localwallet.smsimport.domain.BalanceCheckUseCase]).
 *
 * They are stored as ordinary INCOME/EXPENSE transactions so that they still
 * move the account balance, but they are not real income or spending. Counting
 * them in the income/expense totals is what made the home Expenses card read far
 * higher than the user actually spent. These titles are the only marker the
 * data carries, so matching on them (case-insensitively) is how we tell them
 * apart.
 *
 * Only the income/expense *stats* exclude them - the balance calculation still
 * includes them, which is their whole purpose.
 */
object BalanceAdjustment {
    // Default titles written by the producers. Kept in sync with
    // WalletAccountLogic's `adjustTransactionTitle` default and
    // BalanceCheckUseCase.DEFAULT_TITLE (those modules don't share a module
    // with this one, so the strings are mirrored rather than imported).
    const val ADJUST_BALANCE_TITLE = "Adjust balance"
    const val BALANCE_ADJUSTMENT_TITLE = "Balance adjustment"

    private val TITLES = setOf(
        ADJUST_BALANCE_TITLE.lowercase(),
        BALANCE_ADJUSTMENT_TITLE.lowercase(),
    )

    fun isBalanceAdjustmentTitle(title: String?): Boolean =
        title?.trim()?.lowercase() in TITLES
}

/** True when [this] is a reconciliation transaction, not real income/spending. */
fun Transaction.isBalanceAdjustment(): Boolean =
    BalanceAdjustment.isBalanceAdjustmentTitle(title?.value)

/** Legacy [com.localwallet.base.legacy.Transaction] overload. */
fun com.localwallet.base.legacy.Transaction.isBalanceAdjustment(): Boolean =
    BalanceAdjustment.isBalanceAdjustmentTitle(title)
