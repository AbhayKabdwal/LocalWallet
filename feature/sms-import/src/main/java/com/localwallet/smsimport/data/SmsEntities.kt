package com.localwallet.smsimport.data

import androidx.annotation.Keep
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A message the parser has already decided on.
 *
 * Deliberately stores **no message text** - only the id, a fingerprint and the
 * outcome. The import log must not become a shadow copy of the user's inbox.
 */
@Keep
@Entity(tableName = "sms_import_log")
data class SmsImportLogEntity(
    @PrimaryKey val sourceId: String,
    val fingerprint: String,
    val status: String,
    val decidedAtMillis: Long,
) {
    companion object {
        const val STATUS_IMPORTED = "imported"
        const val STATUS_SKIPPED = "skipped"
        const val STATUS_IGNORED = "ignored"
        const val STATUS_NOT_A_TRANSACTION = "not_a_transaction"
    }
}

/**
 * A parsed transaction awaiting the user's decision.
 *
 * Persisted rather than held in the ViewModel so backgrounding the app mid-review
 * does not lose the queue or re-show decided items. Rows are deleted as soon as
 * the user decides, which is also when the message body stops being stored.
 */
@Keep
@Entity(tableName = "sms_pending")
data class SmsPendingEntity(
    @PrimaryKey val sourceId: String,
    val sender: String,
    val body: String,
    val amount: String,
    val direction: String,
    val currency: String?,
    val accountHint: String?,
    val merchant: String?,
    val reference: String?,
    val confidence: Double,
    val ruleId: String,
    val receivedAtMillis: Long,
    val fingerprint: String,
    val possibleDuplicate: Boolean = false,
)

/**
 * Remembers which Brand account an account hint (`XX1234`) belongs to, so the
 * user only answers that question once per card.
 */
@Keep
@Entity(tableName = "sms_account_map")
data class SmsAccountMapEntity(
    @PrimaryKey val accountHint: String,
    val accountId: String,
)

/** Only read once: these now live in the wallet as rules the user can see and edit. */
@Keep
@Entity(tableName = "sms_category_rule")
data class SmsCategoryRuleEntity(
    @PrimaryKey val merchantKey: String,
    val categoryId: String,
    val hits: Int = 1,
)

/**
 * An alert that looks like it came from a bank but that no format could read.
 *
 * Kept so the user can teach the app from the real wording. The oldest are
 * dropped once there are too many or they are too old, and one is dropped as
 * soon as it can be read. Chats are never kept.
 */
@Keep
@Entity(tableName = "sms_unread")
data class SmsUnreadEntity(
    @PrimaryKey val sourceId: String,
    val sender: String,
    val body: String,
    val receivedAtMillis: Long,
)

/** Senders the user never wants to see again. */
@Keep
@Entity(tableName = "sms_blocked_sender")
data class SmsBlockedSenderEntity(
    @PrimaryKey val sender: String,
)

/**
 * A message format the user taught the app.
 *
 * Stored as the marked-up text rather than as a compiled regex so it stays
 * editable: when the bank rewords its alerts next quarter, the user adjusts
 * the message they can read instead of a pattern they cannot.
 */
@Keep
@Entity(tableName = "sms_template")
data class SmsTemplateEntity(
    @PrimaryKey val id: String,
    val label: String,
    val senderFragment: String?,
    val template: String,
    val direction: String,
    val currency: String?,
    val enabled: Boolean,
    val createdAtMillis: Long,
)

/**
 * The last balance a bank stated for an account, and the figure the user has
 * already dealt with.
 *
 * Only the number is kept - no message text - because this exists for one
 * question: has the wallet drifted from the real account? [settledBalance]
 * records the answer the user gave, so agreeing once, or saying "not now",
 * does not turn into a prompt on every open.
 */
@Keep
@Entity(tableName = "sms_balance_snapshot")
data class SmsBalanceSnapshotEntity(
    @PrimaryKey val accountHint: String,
    val balance: String,
    val currency: String?,
    val observedAtMillis: Long,
    val settledBalance: String?,
)
