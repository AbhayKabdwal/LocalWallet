package com.localwallet.home.tips

import android.os.Build
import androidx.annotation.StringRes
import com.localwallet.ui.R

/** What the choice of tip depends on. */
data class TipFacts(
    val transactions: Long,
    val plannedPayments: Long,
    val readsMessages: Boolean,
    val hasBackup: Boolean,
    val sdk: Int,
)

/**
 * The tips, in the order they are offered. Each appears once it is useful and
 * goes away for good when closed or followed.
 *
 * [id] is stored on the phone, so it can't change. The first two are older
 * than this list and keep their ids, so nobody sees them twice.
 */
@Suppress("MagicNumber")
enum class Tip(
    val id: String,
    @StringRes val title: Int,
    @StringRes val text: Int,
    @StringRes val action: Int,
    val applies: (TipFacts) -> Boolean,
) {
    /** The app shows nothing true until this is done, so it can't be closed. */
    StartingBalance(
        id = "adjust_balance",
        title = R.string.adjust_initial_balance,
        text = R.string.adjust_initial_balance_description,
        action = R.string.to_accounts,
        applies = { it.transactions == 0L },
    ),
    Messages(
        id = "read_messages",
        title = R.string.tip_messages_title,
        text = R.string.tip_messages_text,
        action = R.string.tip_messages_action,
        applies = { it.transactions >= 1 && !it.readsMessages },
    ),
    PlannedPayment(
        id = "add_planned_payment",
        title = R.string.create_first_planned_payment,
        text = R.string.create_first_planned_payment_description,
        action = R.string.add_planned_payment,
        applies = { it.transactions >= 3 && it.plannedPayments == 0L },
    ),
    QuickTile(
        id = "quick_tile",
        title = R.string.tip_tile_title,
        text = R.string.tip_tile_text,
        action = R.string.tip_tile_action,
        applies = { it.transactions >= 3 && it.sdk >= Build.VERSION_CODES.TIRAMISU },
    ),
    Backup(
        id = "protected_backup",
        title = R.string.tip_backup_title,
        text = R.string.tip_backup_text,
        action = R.string.tip_backup_action,
        applies = { it.transactions >= 10 && !it.hasBackup },
    ),
    SpendingWidget(
        id = "spending_widget",
        title = R.string.tip_widget_title,
        text = R.string.tip_widget_text,
        action = R.string.tip_widget_action,
        applies = { it.transactions >= 10 },
    ),
    Theme(
        id = "choose_theme",
        title = R.string.tip_theme_title,
        text = R.string.tip_theme_text,
        action = R.string.tip_theme_action,
        applies = { it.transactions >= 15 },
    ),
    Reports(
        id = "reports_overview",
        title = R.string.tip_reports_title,
        text = R.string.tip_reports_text,
        action = R.string.tip_reports_action,
        applies = { it.transactions >= 20 },
    ),
    ;

    val closable: Boolean get() = this != StartingBalance

    companion object {
        /** One tip at most, and none on a day another was already closed. */
        fun next(
            facts: TipFacts,
            closed: (Tip) -> Boolean,
            off: Boolean,
            closedOneToday: Boolean,
        ): Tip? = entries.firstOrNull { tip ->
            tip.applies(facts) && (!tip.closable || (!off && !closedOneToday && !closed(tip)))
        }
    }
}
