package com.localwallet.smsimport.domain

import com.localwallet.sms.MessageClassifier
import com.localwallet.sms.ParseResult
import com.localwallet.sms.RawMessage
import com.localwallet.sms.SenderFilter
import com.localwallet.sms.TransactionSmsParser
import com.localwallet.smsimport.data.SmsImportDao
import com.localwallet.smsimport.data.SmsTemplateRepository
import com.localwallet.smsimport.data.SmsUnreadEntity
import java.time.Duration
import javax.inject.Inject

/**
 * Bank alerts that no format could read, so the user can pick one and teach it
 * rather than having to find and copy the text.
 */
class UnrecognisedMessagesUseCase @Inject constructor(
    private val dao: SmsImportDao,
    private val templates: SmsTemplateRepository,
) {
    suspend fun remember(message: RawMessage) {
        if (!looksLikeABankMessage(message)) return
        dao.addUnread(
            SmsUnreadEntity(
                sourceId = message.sourceId,
                sender = message.sender,
                body = message.body,
                receivedAtMillis = message.receivedAtMillis,
            ),
        )
        dao.trimUnread(
            oldest = System.currentTimeMillis() - Duration.ofDays(KEEP_DAYS).toMillis(),
            keep = KEEP_COUNT,
        )
    }

    suspend fun find(): List<RawMessage> {
        val parser = TransactionSmsParser(userRules = templates.activeRules())
        val blocked = dao.blockedSenders().toSet()

        return dao.unread()
            .map { RawMessage(it.sourceId, it.sender, it.body, it.receivedAtMillis) }
            .filter { SenderFilter.normalize(it.sender) !in blocked }
            .filter { parser.parse(it) is ParseResult.Rejected }
            // One message per sender and shape is enough: a month of a busy
            // account is forty near-identical alerts, and a list of forty rows
            // that all need the same template is a wall, not a choice.
            .distinctBy { SenderFilter.normalize(it.sender) to shapeOf(it.body) }
    }

    /**
     * [MessageClassifier.hardReject] keeps one-time passwords out: they would
     * be useless here and the worst possible thing to store.
     */
    @Suppress("ReturnCount")
    private fun looksLikeABankMessage(message: RawMessage): Boolean {
        if (MessageClassifier.hardReject(message.body) != null) return false
        if (SenderFilter.isKnownBank(message.sender)) return true

        val text = message.body.lowercase()
        return amountPattern.containsMatchIn(text) && accountMarkers.any { it in text }
    }

    /**
     * A crude fingerprint of wording: the letters only, so two alerts that
     * differ in amount, date and reference collapse to the same shape.
     */
    private fun shapeOf(body: String): String = body
        .lowercase()
        .filter { it.isLetter() || it.isWhitespace() }
        .replace(Regex("""\s+"""), " ")
        .trim()
        .take(SHAPE_LENGTH)

    companion object {
        private const val KEEP_COUNT = 25
        private const val KEEP_DAYS = 30L
        private const val SHAPE_LENGTH = 60

        private val amountPattern = Regex(
            """(?:rs\.?|inr|₹|\$|€|£)\s?[\d,]+(?:\.\d{1,2})?|\b\d+\.\d{2}\b""",
            RegexOption.IGNORE_CASE,
        )

        private val accountMarkers = listOf(
            "a/c", "acct", "account", "card", "upi", "bank", "balance", "bal",
        )
    }
}
