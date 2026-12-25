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

    // ---- Real message wordings the user reported as missed ----
    //
    // These are the exact shapes real accounts send, kept verbatim (only the
    // account last-four left as given). They caught three gaps the invented
    // shapes above did not: PNB debits put the amount straight after the verb
    // with no connector word, and Bank of Baroda abbreviates the direction as
    // "Dr."/"Cr." with the amount first and no "debited"/"credited" verb at all.

    @Test
    fun `SBI debit - real UPI wording`() {
        val txn = parseMatched(
            body = "Dear UPI user A/C X8085 debited by 4500.00 on date 25Dec26 trf to " +
                "NEERAJ KABADWAL Refno 276801020609 If not u? call-1800111109 " +
                "for other services-18001234-SBI",
            sender = "JD-SBIUPI-S",
        )
        txn.direction shouldBe TxnDirection.Expense
        txn.amount shouldBe BigDecimal("4500.00")
        txn.accountHint shouldBe "8085"
    }

    @Test
    fun `SBI credit - real UPI wording`() {
        val txn = parseMatched(
            body = "Dear SBI User, your A/c X8085-credited by Rs.1123.00 on 29Sep26 " +
                "transfer from Blinkit Ref No 104124441148 -SBI",
            sender = "JD-SBIINB-S",
        )
        txn.direction shouldBe TxnDirection.Income
        txn.amount shouldBe BigDecimal("1123.00")
        txn.accountHint shouldBe "8085"
    }

    @Test
    fun `BOB debit - real Dr-from wording`() {
        val txn = parseMatched(
            body = "Rs.128.00 Dr. from A/C XXXXXX8413 and Cr. to q939279819@ybl. " +
                "Ref:202201074980. AvlBal:Rs20770.96(2026:12:25 08:45:39). " +
                "Not you? Call 18005700/5000-BOB",
            sender = "VM-BOBSMS-S",
        )
        txn.direction shouldBe TxnDirection.Expense
        txn.amount shouldBe BigDecimal("128.00")
        txn.accountHint shouldBe "8413"
    }

    @Test
    fun `BOB credit - real wording without account number`() {
        val txn = parseMatched(
            body = "Dear BOB UPI User: Your account is credited with INR 20800.00 on " +
                "2026-12-23 04:46:01 PM by UPI Ref No 326957404107; " +
                "AvlBal: Rs21000.96 - BOB",
            sender = "VM-BOBSMS-S",
        )
        txn.direction shouldBe TxnDirection.Income
        txn.amount shouldBe BigDecimal("20800.00")
    }

    @Test
    fun `PNB debit - real wording with no connector word`() {
        val txn = parseMatched(
            body = "A/c X3348 debited INR 11.00 Dt 25-12-26 20:30:28 to abhaykabdwal-1@ " +
                "thru UPI:635963093551.Bal INR 5207.78 Not u?Fwd this SMS to " +
                "9264092640 to block UPI.-PNB",
            sender = "AD-PNBSMS-S",
        )
        txn.direction shouldBe TxnDirection.Expense
        txn.amount shouldBe BigDecimal("11.00")
        txn.accountHint shouldBe "3348"
    }

    @Test
    fun `PNB credit - real wording with 'credited for'`() {
        val txn = parseMatched(
            body = "A/c X3348 credited for INR 11.00 on 25-12-26 19:21:14 by ABHAY KABDWAL " +
                "thru UPI.AvlBal INR 5218.78(UPI:289801062185).-PNB",
            sender = "AD-PNBSMS-S",
        )
        txn.direction shouldBe TxnDirection.Income
        txn.amount shouldBe BigDecimal("11.00")
        txn.accountHint shouldBe "3348"
    }
}
