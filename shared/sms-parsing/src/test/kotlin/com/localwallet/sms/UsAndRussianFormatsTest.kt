package com.localwallet.sms

import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.Test
import java.math.BigDecimal

/**
 * Shipped coverage for the two regions the Indian-first rule set did not reach:
 * the United States (dollar card and account alerts) and Russia (rouble alerts,
 * written in Cyrillic with the verb first and thousands grouped by a space).
 *
 * The wordings here are the common shapes the large banks in each country send;
 * they are pinned so a later change to the shared amount or currency handling
 * cannot quietly drop a whole region again.
 */
class UsAndRussianFormatsTest {

    private val parser = TransactionSmsParser()

    private fun parseMatched(body: String, sender: String): ParsedTransaction {
        val result = parser.parse(
            RawMessage(sourceId = "sms:1", sender = sender, body = body, receivedAtMillis = 0L),
        )
        result.shouldBeInstanceOf<ParseResult.Matched>()
        return result.transaction
    }

    private fun parseRejected(body: String, sender: String): RejectReason {
        val result = parser.parse(
            RawMessage(sourceId = "sms:1", sender = sender, body = body, receivedAtMillis = 0L),
        )
        result.shouldBeInstanceOf<ParseResult.Rejected>()
        return result.reason
    }

    // ---- United States ----

    @Test
    fun `Chase card transaction`() {
        val txn = parseMatched(
            body = "Chase: You made a \$25.00 transaction with your card ending in 1234 " +
                "at AMAZON on Jan 5.",
            sender = "CHASE",
        )
        txn.direction shouldBe TxnDirection.Expense
        txn.amount shouldBe BigDecimal("25.00")
        txn.currency shouldBe "USD"
        txn.accountHint shouldBe "1234"
        txn.merchant shouldBe "AMAZON"
    }

    @Test
    fun `Bank of America you spent`() {
        val txn = parseMatched(
            body = "BofA: You spent \$50.00 at STARBUCKS. Card ending in 4321.",
            sender = "BofA",
        )
        txn.direction shouldBe TxnDirection.Expense
        txn.amount shouldBe BigDecimal("50.00")
        txn.currency shouldBe "USD"
        txn.accountHint shouldBe "4321"
        txn.merchant shouldBe "STARBUCKS"
    }

    @Test
    fun `Wells Fargo purchase of`() {
        val txn = parseMatched(
            body = "Wells Fargo: A purchase of \$12.99 was made on card ending in 1234 " +
                "at NETFLIX.",
            sender = "WELLSFARGO",
        )
        txn.direction shouldBe TxnDirection.Expense
        txn.amount shouldBe BigDecimal("12.99")
        txn.accountHint shouldBe "1234"
        txn.merchant shouldBe "NETFLIX"
    }

    @Test
    fun `Capital One amount-first transaction`() {
        val txn = parseMatched(
            body = "Capital One: A \$45.67 transaction was made at TARGET on card ending in 1234.",
            sender = "CAPITALONE",
        )
        txn.direction shouldBe TxnDirection.Expense
        txn.amount shouldBe BigDecimal("45.67")
        txn.merchant shouldBe "TARGET"
    }

    @Test
    fun `US deposit of`() {
        val txn = parseMatched(
            body = "Wells Fargo: A deposit of \$1,500.00 was made to your account ending in 1234.",
            sender = "WELLSFARGO",
        )
        txn.direction shouldBe TxnDirection.Income
        txn.amount shouldBe BigDecimal("1500.00")
        txn.currency shouldBe "USD"
        txn.accountHint shouldBe "1234"
    }

    @Test
    fun `US amount deposited`() {
        val txn = parseMatched(
            body = "Chase: \$2,000.00 was deposited to your account ending in 5678.",
            sender = "CHASE",
        )
        txn.direction shouldBe TxnDirection.Income
        txn.amount shouldBe BigDecimal("2000.00")
        txn.accountHint shouldBe "5678"
    }

    @Test
    fun `US declined transaction is not money that moved`() {
        parseRejected(
            body = "Chase: We declined a \$157.95 transaction on card ending in 1234.",
            sender = "CHASE",
        ) shouldBe RejectReason.FailedOrReversed
    }

    // ---- Russia ----

    @Test
    fun `Sberbank purchase with bare rouble letter`() {
        val txn = parseMatched(
            body = "Покупка 1000р Карта *1234 MAGNIT Баланс: 5000р",
            sender = "SBERBANK",
        )
        txn.direction shouldBe TxnDirection.Expense
        txn.amount shouldBe BigDecimal("1000")
        txn.currency shouldBe "RUB"
        txn.accountHint shouldBe "1234"
        txn.balance shouldBe BigDecimal("5000")
    }

    @Test
    fun `Sberbank payment with grouped amount and symbol`() {
        val txn = parseMatched(
            body = "Оплата 1 500,50 ₽ Карта *4321 PYATEROCHKA Доступно 10 000,00 ₽",
            sender = "900",
        )
        txn.direction shouldBe TxnDirection.Expense
        txn.amount shouldBe BigDecimal("1500.50")
        txn.currency shouldBe "RUB"
        txn.accountHint shouldBe "4321"
        txn.balance shouldBe BigDecimal("10000.00")
    }

    @Test
    fun `Tinkoff purchase with card before amount`() {
        val txn = parseMatched(
            body = "Покупка. Карта *5678. 1 299 RUB. WILDBERRIES. Доступно 3 500 RUB",
            sender = "Tinkoff",
        )
        txn.direction shouldBe TxnDirection.Expense
        txn.amount shouldBe BigDecimal("1299")
        txn.currency shouldBe "RUB"
        txn.accountHint shouldBe "5678"
    }

    @Test
    fun `Russian credit`() {
        val txn = parseMatched(
            body = "Зачисление 50 000,00 ₽ Карта *1234. Доступно 75 000,00 ₽",
            sender = "SBERBANK",
        )
        txn.direction shouldBe TxnDirection.Income
        txn.amount shouldBe BigDecimal("50000.00")
        txn.currency shouldBe "RUB"
        txn.accountHint shouldBe "1234"
    }

    @Test
    fun `Russian top-up written verb-first`() {
        val txn = parseMatched(
            body = "Пополнение. Счет *9876. 25 000 RUB. Доступно 30 000 RUB",
            sender = "TBANK",
        )
        txn.direction shouldBe TxnDirection.Income
        txn.amount shouldBe BigDecimal("25000")
        txn.accountHint shouldBe "9876"
    }

    @Test
    fun `Russian OTP is never a transaction`() {
        parseRejected(
            body = "Никому не сообщайте код: 12345. Покупка на 1000р",
            sender = "SBERBANK",
        ) shouldBe RejectReason.LooksLikeOtp
    }

    @Test
    fun `Russian declined payment did not move money`() {
        parseRejected(
            body = "Оплата 1000р Карта *1234 отклонена. Недостаточно средств.",
            sender = "SBERBANK",
        ) shouldBe RejectReason.FailedOrReversed
    }
}
