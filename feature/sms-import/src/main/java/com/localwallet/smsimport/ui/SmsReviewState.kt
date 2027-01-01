package com.localwallet.smsimport.ui

import androidx.compose.runtime.Immutable
import com.localwallet.smsimport.data.SmsPendingEntity
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import java.util.UUID

@Immutable
data class AccountOption(val id: UUID, val name: String, val currency: String)

@Immutable
data class CategoryOption(val id: UUID, val name: String)

/**
 * An account whose balance in the wallet disagrees with the bank's last word
 * on it.
 *
 * Pre-formatted for display: the screen should not be doing arithmetic on
 * money, and the sign of [difference] has already decided whether the fix is
 * an income or an expense.
 */
@Immutable
data class BalanceDrift(
    val accountHint: String,
    val accountId: UUID,
    val accountName: String,
    val bankBalance: String,
    val appBalance: String,
    val difference: String,
    val walletIsBehind: Boolean,
    val currency: String,
    val observed: String,
)

/** What the app can fill in for one alert, from earlier choices and exchange rates. */
@Immutable
data class AlertSuggestion(
    val sourceId: String,
    val accountId: UUID?,
    val categoryId: UUID?,
    /** The amount in other currencies, by currency code. */
    val converted: ImmutableMap<String, String>,
)

@Immutable
data class SmsReviewState(
    val loading: Boolean,
    /** Whether the user has switched on reading bank alerts from notifications. */
    val notificationSourceOn: Boolean,
    /** Whether Android has actually granted notification access. */
    val notificationAccessGranted: Boolean,
    val current: SmsPendingEntity?,
    val remaining: Int,
    val reviewedThisSession: Int,
    val accounts: ImmutableList<AccountOption>,
    val categories: ImmutableList<CategoryOption>,
    val suggestion: AlertSuggestion?,
    val balanceDrifts: ImmutableList<BalanceDrift>,
    val suggestedAdjustmentCategoryId: UUID?,
    val error: String?,
) {
    val readsAlerts: Boolean get() = notificationSourceOn && notificationAccessGranted
    val total: Int get() = remaining + reviewedThisSession
    val position: Int get() = reviewedThisSession + 1
}

sealed interface SmsReviewEvent {
    data class Add(
        val sourceId: String,
        val accountId: UUID,
        val categoryId: UUID?,
        val amount: String,
        val title: String?,
    ) : SmsReviewEvent

    data class Skip(val sourceId: String) : SmsReviewEvent
    data class NotATransaction(val sourceId: String) : SmsReviewEvent
    data class IgnoreSender(val sourceId: String) : SmsReviewEvent
    data object AddAllHighConfidence : SmsReviewEvent
    data object DismissError : SmsReviewEvent

    /** Turn reading bank alerts from notifications on or off. */
    data class SetNotificationSource(val enabled: Boolean) : SmsReviewEvent

    /** Re-check the system grant after returning from Android settings. */
    data object RefreshNotificationAccess : SmsReviewEvent

    /** Write the gap between the wallet and the bank off as one transaction. */
    data class ApplyBalance(
        val accountHint: String,
        val accountId: UUID,
        val categoryId: UUID?,
    ) : SmsReviewEvent

    data class DismissBalance(val accountHint: String) : SmsReviewEvent
}
