package com.localwallet.smsimport.domain

import com.localwallet.sms.MessageFacts
import com.localwallet.sms.ParseResult
import com.localwallet.sms.ParsedTransaction
import com.localwallet.sms.RawMessage
import com.localwallet.sms.SenderFilter
import com.localwallet.sms.TransactionSmsParser
import com.localwallet.sms.TxnDirection
import com.localwallet.smsimport.data.SmsBalanceSnapshotEntity
import com.localwallet.smsimport.data.SmsImportDao
import com.localwallet.smsimport.data.SmsPendingEntity
import com.localwallet.smsimport.data.SmsTemplateRepository
import timber.log.Timber
import java.math.BigDecimal
import java.security.MessageDigest
import javax.inject.Inject

/**
 * Turns bank alerts into review-queue entries.
 *
 * Runs entirely on-device: nothing here touches the network, and the text of
 * an alert is only kept until the user decides.
 */
class IngestMessagesUseCase @Inject constructor(
    private val dao: SmsImportDao,
    private val templates: SmsTemplateRepository,
    private val unrecognised: UnrecognisedMessagesUseCase,
) {
    data class Result(val found: Int, val skipped: Int)

    /** Tries the alerts nothing could read again, after a format was added or switched on. */
    suspend fun retryUnread() {
        ingest(dao.unread().map { RawMessage(it.sourceId, it.sender, it.body, it.receivedAtMillis) })
    }

    /** [keepUnread] stores alerts that can't be read, so a format can be taught from them. */
    suspend fun ingest(messages: List<RawMessage>, keepUnread: Boolean = false): Result {
        if (messages.isEmpty()) return Result(found = 0, skipped = 0)

        val alreadyDecided = dao.allDecidedIds().toSet()
        val blocked = dao.blockedSenders().toSet()
        val queued = dao.pendingIds().toSet()
        val parser = TransactionSmsParser(userRules = templates.activeRules())

        val pending = mutableListOf<SmsPendingEntity>()
        var skipped = 0

        for (message in messages) {
            // Hard dedupe: a message already decided on is never re-offered.
            if (message.sourceId in alreadyDecided || message.sourceId in queued) continue
            if (SenderFilter.normalize(message.sender) in blocked) {
                skipped++
                continue
            }

            when (val result = parser.parse(message)) {
                is ParseResult.Matched -> {
                    val fingerprint = fingerprintOf(result.transaction, message)
                    pending += result.transaction.toPending(
                        message = message,
                        fingerprint = fingerprint,
                        // Soft dedupe: surfaced as "possible duplicate" rather
                        // than dropped, because a silent drop looks like a bug.
                        possibleDuplicate = dao.fingerprintSeen(fingerprint),
                    )
                    recordBalance(message, result.transaction.balance)
                    dao.removeUnread(message.sourceId)
                }

                is ParseResult.Rejected -> {
                    skipped++
                    if (SenderFilter.isKnownBank(message.sender)) {
                        recordBalance(message, balance = null)
                    }
                    if (keepUnread) unrecognised.remember(message)
                    Timber.v("Message skipped: %s", result.reason)
                }
            }
        }

        if (pending.isNotEmpty()) dao.addPending(pending)
        return Result(found = pending.size, skipped = skipped)
    }

    /**
     * Keeps the latest balance the bank stated for an account.
     *
     * Only the number is stored, never the message. An older reading never
     * overwrites a newer one.
     */
    @Suppress("ReturnCount")
    private suspend fun recordBalance(message: RawMessage, balance: BigDecimal?) {
        val hint = MessageFacts.accountHint(message.body) ?: return
        val reading = MessageFacts.balance(message.body)
        val amount = balance ?: reading?.amount ?: return

        val existing = dao.balanceSnapshot(hint)
        if (existing != null && existing.observedAtMillis >= message.receivedAtMillis) return

        dao.saveBalanceSnapshot(
            SmsBalanceSnapshotEntity(
                accountHint = hint,
                balance = amount.toPlainString(),
                currency = reading?.currency,
                observedAtMillis = message.receivedAtMillis,
                settledBalance = existing?.settledBalance,
            ),
        )
    }

    private fun ParsedTransaction.toPending(
        message: RawMessage,
        fingerprint: String,
        possibleDuplicate: Boolean,
    ): SmsPendingEntity = SmsPendingEntity(
        sourceId = message.sourceId,
        sender = message.sender,
        body = message.body,
        amount = amount.toPlainString(),
        direction = when (direction) {
            TxnDirection.Expense -> DIRECTION_EXPENSE
            TxnDirection.Income -> DIRECTION_INCOME
        },
        currency = currency,
        accountHint = accountHint,
        merchant = merchant,
        reference = reference,
        confidence = confidence,
        ruleId = ruleId,
        receivedAtMillis = message.receivedAtMillis,
        fingerprint = fingerprint,
        possibleDuplicate = possibleDuplicate,
    )

    /**
     * Identifies the same real-world transaction across sources and re-scans.
     *
     * The bank's own app and its text message about the same payment collapse
     * to one fingerprint: same amount, direction, account, reference and
     * two-minute bucket.
     */
    private fun fingerprintOf(txn: ParsedTransaction, message: RawMessage): String {
        val bucket = message.receivedAtMillis / TWO_MINUTES_MILLIS
        val raw = listOf(
            txn.amount.toPlainString(),
            txn.direction.name,
            txn.accountHint.orEmpty(),
            bucket.toString(),
            txn.reference.orEmpty(),
        ).joinToString("|")

        return MessageDigest.getInstance("SHA-256")
            .digest(raw.toByteArray())
            .joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val DIRECTION_EXPENSE = "expense"
        const val DIRECTION_INCOME = "income"

        /** Items at or above this confidence are safe to pre-fill and bulk accept. */
        const val HIGH_CONFIDENCE = 0.9

        private const val TWO_MINUTES_MILLIS = 120_000L
    }
}
