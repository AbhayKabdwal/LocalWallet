package com.localwallet.sms

import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.Test
import java.math.BigDecimal

/**
 * Both directions for the banks people ask about most - SBI, Bank of Baroda
 * and PNB - pinned against the wording each actually sends.
 *
 * Coverage is by shared wording rules, not a template per bank, so a change to
 * one rule can quietly drop a direction for a bank it was not written against.
 * These lock that down: every bank here must still read both a debit and a
 * credit, with the right amount and the last four digits of the account.
 */
class MajorIndianBanksTest {

    private val parser = TransactionSmsParser()

    private fun parseMatched(body: String, sender: String): ParsedTransaction {
        val result = parser.parse(
            RawMessage(sourceId = "sms:1", sender = sender, body = body, receivedAtMillis = 0L),
        )
        result.shouldBeInstanceOf<ParseResult.Matched>()
        return result.transaction
    }

    // ---- State Bank of India ----

    @Test
    fun `SBI debit`() {
        val txn = parseMatched(
            body = "Dear UPI user A/C X1234 debited by 150.0 on date 21Nov25 trf to " +
                "SWIGGY Refno 533012345678 -SBI",
            sender = "JD-SBIUPI-S",
        )
        txn.direction shouldBe TxnDirection.Expense
        txn.amount shouldBe BigDecimal("150.0")
        txn.accountHint shouldBe "1234"
    }

    @Test
    fun `SBI credit`() {
        val txn = parseMatched(
            body = "Dear Customer, Your A/c XX1234-credited by Rs.5000 on 21Nov25 " +
                "transfer from JOHN DOE Ref No 123456 -SBI",
            sender = "JD-SBIINB-S",
        )
        txn.direction shouldBe TxnDirection.Income
        txn.amount shouldBe BigDecimal("5000")
        txn.accountHint shouldBe "1234"
    }

    // ---- Bank of Baroda ----

    @Test
    fun `BOB debit`() {
        val txn = parseMatched(
            body = "Rs.149.00 transferred from A/c ...1234 to:UPI/533012345678 " +
                "Avlbl Bal:Rs.4500.00. -Bank of Baroda",
            sender = "VD-BOBTXN-S",
        )
        txn.direction shouldBe TxnDirection.Expense
        txn.amount shouldBe BigDecimal("149.00")
        txn.accountHint shouldBe "1234"
    }

    @Test
    fun `BOB credit`() {
        val txn = parseMatched(
            body = "Rs.5000.00 Credited to A/c ...1234 thru UPI/CR/533012/JOHN. " +
                "Avlbl Bal:Rs.9500.00 -Bank of Baroda",
            sender = "VD-BOBTXN-S",
        )
        txn.direction shouldBe TxnDirection.Income
        txn.amount shouldBe BigDecimal("5000.00")
        txn.accountHint shouldBe "1234"
    }

    // ---- Punjab National Bank ----

    @Test
    fun `PNB debit`() {
        val txn = parseMatched(
            body = "Ac X1234 Debited for Rs.1234.00 and Ac XXXXX5678 credited " +
                "(IMPS Ref no 533012345678) -PNB",
            sender = "AD-PNBSMS-S",
        )
        txn.direction shouldBe TxnDirection.Expense
        txn.amount shouldBe BigDecimal("1234.00")
        txn.accountHint shouldBe "1234"
    }

    @Test
    fun `PNB credit`() {
        val txn = parseMatched(
            body = "Rs.1,000.00 credited to A/c XX1234 on 21-11-25. " +
                "Avbl Bal Rs.3,000.00 -PNB",
            sender = "AD-PNBSMS-S",
        )
        txn.direction shouldBe TxnDirection.Income
        txn.amount shouldBe BigDecimal("1000.00")
        txn.accountHint shouldBe "1234"
    }
}
