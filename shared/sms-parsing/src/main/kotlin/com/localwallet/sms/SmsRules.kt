package com.localwallet.sms

import kotlinx.serialization.Serializable

/**
 * A single pattern for recognising one bank's message format.
 *
 * Rules are data, not code, so a contributor can add support for a bank by
 * editing a JSON file in a pull request - no Kotlin and no build knowledge -
 * and a user whose bank changes its wording can patch it locally without
 * waiting for a release. Bank coverage is permanent maintenance, so it is worth
 * making it the cheapest possible kind.
 */
@Serializable
data class SmsRule(
    val id: String,
    val senderPattern: String? = null,
    /**
     * Regex with named groups. Recognised groups:
     * `amount`, `currency`, `account`, `payee`, `ref`.
     */
    val bodyPattern: String,
    val direction: String,
    val currency: String? = null,
    val confidence: Double = 0.7,
)

@Serializable
data class SmsRuleSet(
    val version: Int,
    val rules: List<SmsRule>,
)

object DefaultRules {

    /**
     * Shipped rule set. Ordered most-specific first; the generic rules at the
     * end are what let an unlisted bank still work.
     */
    val ruleSet: SmsRuleSet = SmsRuleSet(
        version = 1,
        rules = listOf(
            SmsRule(
                id = "in.generic.upi.debit",
                bodyPattern = CURRENCY_INR + AMOUNT +
                    """\s+(?:has been\s+)?debited\s+from\s+""" + ACCOUNT +
                    """.{0,40}?(?:to|towards)\s+(?<payee>[^.\n]{2,40})""",
                direction = "expense",
                currency = "INR",
                confidence = 0.95,
            ),
            SmsRule(
                id = "in.generic.upi.credit",
                bodyPattern = CURRENCY_INR + AMOUNT +
                    """\s+(?:has been\s+)?credited\s+(?:to\s+)?""" + ACCOUNT +
                    """.{0,40}?(?:from|by)\s+(?<payee>[^.\n]{2,40})""",
                direction = "income",
                currency = "INR",
                confidence = 0.95,
            ),
            // Bank of Baroda and others word a UPI payment as a transfer out
            // of the account, and mask the account with dots rather than Xs:
            // "Rs.149.00 transferred from A/c ...1234 to:UPI/533012345678".
            // No shipped rule had a "transferred" shape and none accepted a
            // dot-masked account, so every message of this form was dropped -
            // which from the outside is indistinguishable from the bank not
            // being supported at all.
            SmsRule(
                id = "in.transfer.out",
                bodyPattern = CURRENCY + AMOUNT +
                    """\s+(?:is\s+|has\s+been\s+)?transferred\s+from\s+""" + ACCOUNT,
                direction = "expense",
                confidence = 0.93,
            ),
            SmsRule(
                id = "in.transfer.in",
                bodyPattern = CURRENCY + AMOUNT +
                    """\s+(?:is\s+|has\s+been\s+)?(?:transferred|credited)\s+to\s+""" + ACCOUNT,
                direction = "income",
                confidence = 0.92,
            ),
            // Bank of Baroda abbreviates the direction as "Dr."/"Cr." with the
            // amount first: "Rs.128.00 Dr. from A/C XXXXXX8413 and Cr. to
            // q939279819@ybl". No rule had this amount-first "Dr./Cr." shape, so
            // every BOB UPI debit of this form was dropped. The debit rule keys
            // on "Dr. ... from <account>" so the trailing "Cr. to <payee VPA>"
            // in the same message is not mistaken for a credit.
            SmsRule(
                id = "in.amount.dr.from",
                bodyPattern = CURRENCY + AMOUNT + """\s+Dr\.?\s+from\s+""" + ACCOUNT,
                direction = "expense",
                confidence = 0.9,
            ),
            SmsRule(
                id = "in.amount.cr.to",
                bodyPattern = CURRENCY + AMOUNT + """\s+Cr\.?\s+to\s+""" + ACCOUNT,
                direction = "income",
                confidence = 0.9,
            ),
            // Bank of Baroda's credit alert names no account number and words it
            // "Your account is credited with INR 20800.00". Without this it only
            // reached the low-confidence generic fallback, so a genuine credit
            // looked uncertain on the review screen.
            SmsRule(
                id = "in.account.is.credited.with",
                bodyPattern = """\b(?:a/c|acct|acc|account)\s+(?:is\s+)?credited\s+with\s+""" +
                    OPTIONAL_CURRENCY + AMOUNT,
                direction = "income",
                confidence = 0.88,
            ),
            // Verb-first wordings, where the account comes first and the amount
            // follows the verb: SBI ("A/C X1234 debited by 150.0", no currency
            // token at all) and ICICI ("Acct XX123 is debited with INR 500.00").
            // Between them these two banks cover a large share of the messages
            // this feature exists to read, and nothing matched them before.
            //
            // The connector word (by/with/for) is optional because PNB writes
            // the amount straight after the verb with no connector at all:
            // "A/c X3348 debited INR 11.00 Dt ...". Requiring a connector meant
            // that whole wording was dropped as unrecognised.
            SmsRule(
                id = "in.account.verbfirst.debit",
                bodyPattern = ACCOUNT + """[\s-]*(?:is\s+|has\s+been\s+)?debited""" +
                    """\s+(?:(?:by|with|for)\s+)?""" + OPTIONAL_CURRENCY + AMOUNT +
                    """(?:.{0,40}?(?:trf\s+to|transfer\s+to|to)\s+(?<payee>[^.\n]{2,40}))?""",
                direction = "expense",
                confidence = 0.93,
            ),
            SmsRule(
                id = "in.account.verbfirst.credit",
                bodyPattern = ACCOUNT + """[\s-]*(?:is\s+|has\s+been\s+)?credited""" +
                    """\s+(?:(?:by|with|for)\s+)?""" + OPTIONAL_CURRENCY + AMOUNT +
                    """(?:.{0,40}?(?:transfer\s+from|trf\s+from|from)\s+""" +
                    """(?<payee>[^.\n]{2,40}))?""",
                direction = "income",
                confidence = 0.93,
            ),
            // HDFC's UPI alert: "Sent Rs.49.00 From HDFC Bank A/C x1234 To X".
            SmsRule(
                id = "in.upi.sent",
                bodyPattern = """\bsent\s+""" + CURRENCY + AMOUNT +
                    """\s+from\s+.{0,40}?""" + ACCOUNT +
                    """\s+to\s+(?<payee>[^.\n]{2,40})""",
                direction = "expense",
                currency = "INR",
                confidence = 0.93,
            ),
            SmsRule(
                id = "in.card.spend",
                bodyPattern = CURRENCY_INR + AMOUNT +
                    """\s+spent\s+(?:on|using)\s+.{0,30}?""" + CARD +
                    """.{0,30}?(?:at|on)\s+(?<payee>[^.\n]{2,40})""",
                direction = "expense",
                currency = "INR",
                confidence = 0.92,
            ),
            // Card purchase receipts that name no movement verb:
            // "Credit Card ending 4321 for Rs.1,250.00 at BLUE TOKAI".
            SmsRule(
                id = "in.card.usage",
                bodyPattern = CARD + """\s+(?:for|with)\s+""" + CURRENCY + AMOUNT +
                    """(?:\s+at\s+(?<payee>[^.\n]{2,40}))?""",
                direction = "expense",
                confidence = 0.9,
            ),
            SmsRule(
                id = "in.atm.withdrawal",
                bodyPattern = CURRENCY_INR + AMOUNT +
                    """\s+(?:withdrawn|w/d)\s+from\s+.{0,20}?""" + ACCOUNT,
                direction = "expense",
                currency = "INR",
                confidence = 0.9,
            ),
            // Axis-style header line: "Debit INR 500.00 A/c no. XX1234 ...".
            // `\bdebit\s` cannot swallow "debited", which the rules above own.
            SmsRule(
                id = "in.header.debit",
                bodyPattern = """\bdebit\s+""" + CURRENCY + AMOUNT + """\s+""" + ACCOUNT,
                direction = "expense",
                confidence = 0.9,
            ),
            SmsRule(
                id = "in.header.credit",
                bodyPattern = """\bcredit\s+""" + CURRENCY + AMOUNT + """\s+""" + ACCOUNT,
                direction = "income",
                confidence = 0.9,
            ),
            // "A debit of Rs.2,000.00 has been made from your a/c XX1234".
            SmsRule(
                id = "in.debit.of",
                bodyPattern = """\bdebit\s+of\s+""" + OPTIONAL_CURRENCY + AMOUNT +
                    """.{0,60}?""" + ACCOUNT,
                direction = "expense",
                confidence = 0.88,
            ),
            SmsRule(
                id = "in.credit.of",
                bodyPattern = """\bcredit\s+of\s+""" + OPTIONAL_CURRENCY + AMOUNT +
                    """.{0,60}?""" + ACCOUNT,
                direction = "income",
                confidence = 0.88,
            ),
            SmsRule(
                id = "intl.card.spend",
                bodyPattern = """(?<currency>\$|€|£|usd|eur|gbp)\s?(?<amount>[\d,]+(?:\.\d{1,2})?)\s+(?:was\s+)?(?:spent|charged|debited)\s+.{0,30}?(?:card|account)\s*(?:ending\s*)?(?<account>[x*\d]+)?.{0,30}?(?:at|to)\s+(?<payee>[^.\n]{2,40})""",
                direction = "expense",
                confidence = 0.85,
            ),
            // United States card and account alerts. The dollar sign leads the
            // amount, the payee follows "at", and the masked number is written
            // "card/account ending in 1234" - which MessageFacts reads as the
            // account hint, so these rules do not need to capture it.
            SmsRule(
                id = "us.transaction.of",
                bodyPattern = """\b(?:transaction|purchase|charge)\s+of\s+""" +
                    CURRENCY_USD + AMOUNT +
                    """(?:.{0,40}?\bat\s+(?<payee>[^.\n]{2,40}))?""",
                direction = "expense",
                currency = "USD",
                confidence = 0.9,
            ),
            SmsRule(
                id = "us.amount.transaction",
                bodyPattern = CURRENCY_USD + AMOUNT +
                    """\s+(?:transaction|purchase|charge)\b""" +
                    """(?:.{0,40}?\bat\s+(?<payee>[^.\n]{2,40}))?""",
                direction = "expense",
                currency = "USD",
                confidence = 0.9,
            ),
            SmsRule(
                id = "us.spent.at",
                bodyPattern = """\b(?:spent|paid)\s+""" + CURRENCY_USD + AMOUNT +
                    """(?:.{0,40}?\bat\s+(?<payee>[^.\n]{2,40}))?""",
                direction = "expense",
                currency = "USD",
                confidence = 0.88,
            ),
            SmsRule(
                id = "us.deposit.of",
                bodyPattern = """\b(?:direct\s+deposit|deposit|credit)\s+of\s+""" +
                    CURRENCY_USD + AMOUNT,
                direction = "income",
                currency = "USD",
                confidence = 0.88,
            ),
            SmsRule(
                id = "us.amount.deposited",
                bodyPattern = CURRENCY_USD + AMOUNT +
                    """\s+(?:was\s+)?(?:deposited|credited)\b""",
                direction = "income",
                currency = "USD",
                confidence = 0.85,
            ),
            // Russian bank alerts (Sberbank, Tinkoff/T-Bank, Alfa-Bank, VTB and
            // others). The verb leads, the rouble amount can sit before or
            // after the masked card, and thousands are grouped with a space:
            // "Покупка 1 000,00 ₽ Карта *1234. MAGAZIN. Доступно 5 000,00 ₽".
            // The card is read by MessageFacts, so it is not captured here.
            // `(?u)` turns on Unicode case folding so a capitalised Cyrillic
            // verb ("Покупка") matches its lower-case spelling; plain
            // IGNORE_CASE only folds ASCII. A word boundary (`\b`) is left out
            // on purpose - `\w` is ASCII here, so there is no boundary beside a
            // Cyrillic letter and `\b` would simply never match.
            SmsRule(
                id = "ru.expense",
                bodyPattern = """(?u)(?:покупка|оплата|списание|снятие|расход)""" +
                    """.{0,40}?""" + AMOUNT_RU + """\s?""" + CURRENCY_RUB,
                direction = "expense",
                currency = "RUB",
                confidence = 0.9,
            ),
            SmsRule(
                id = "ru.income",
                bodyPattern = """(?u)(?:зачисление|пополнение|поступление|возврат)""" +
                    """.{0,40}?""" + AMOUNT_RU + """\s?""" + CURRENCY_RUB,
                direction = "income",
                currency = "RUB",
                confidence = 0.9,
            ),
            // Fall backs: no payee, lower confidence, so the review screen asks.
            SmsRule(
                id = "generic.debit",
                bodyPattern = """(?<currency>rs\.?|inr|₹|\$|€|£)\s?(?<amount>[\d,]+(?:\.\d{1,2})?)\s+(?:has been\s+)?(?:debited|spent|withdrawn|paid|deducted)""",
                direction = "expense",
                confidence = 0.6,
            ),
            SmsRule(
                id = "generic.credit",
                bodyPattern = """(?<currency>rs\.?|inr|₹|\$|€|£)\s?(?<amount>[\d,]+(?:\.\d{1,2})?)\s+(?:has been\s+)?(?:credited|received|deposited)""",
                direction = "income",
                confidence = 0.6,
            ),
            // Last resort for a bank that writes the verb first and that none of
            // the shapes above fit. The currency is optional here too, so a
            // message with a bare amount still reaches the review screen rather
            // than vanishing.
            SmsRule(
                id = "generic.verbfirst.debit",
                bodyPattern = """(?:debited|withdrawn|spent|paid|deducted)""" +
                    """\s+(?:by|with|for|of)\s*""" + OPTIONAL_CURRENCY + AMOUNT,
                direction = "expense",
                confidence = 0.55,
            ),
            SmsRule(
                id = "generic.verbfirst.credit",
                bodyPattern = """(?:credited|received|deposited)""" +
                    """\s+(?:by|with|for)\s*""" + OPTIONAL_CURRENCY + AMOUNT,
                direction = "income",
                confidence = 0.55,
            ),
        ),
    )

    /**
     * Fragments shared by the rules above.
     *
     * Bank wordings differ in the order of the same handful of parts, so the
     * parts are named once here: a rule then reads as the shape it recognises
     * rather than as a wall of escapes.
     */
    /**
     * A masked account or card number as the banks write it.
     *
     * The mask characters are optional and may be dots: `XX1234`, `x1234`,
     * `...1234`, `1234`. Requiring `[x*\d]` alone, as this used to, silently
     * failed on every bank that masks with dots.
     */
    private const val ACCOUNT_DIGITS = """(?:[x*.]\s?){0,8}\d{2,}"""

    private const val ACCOUNT =
        """\b(?:a/c|acct|acc|account|ac)\.?\s*(?:no\.?\s*)?(?<account>$ACCOUNT_DIGITS)"""

    private const val CARD =
        """card\s*(?:no\.?|number|ending(?:\s*with)?)?\s*(?<account>$ACCOUNT_DIGITS)"""

    private const val CURRENCY = """(?<currency>rs\.?|inr|₹|\$|€|£)\s?"""

    private const val CURRENCY_INR = """(?<currency>rs\.?|inr|₹)\s?"""

    private const val OPTIONAL_CURRENCY = """(?:(?<currency>rs\.?|inr|₹|\$|€|£)\s?)?"""

    private const val AMOUNT = """(?<amount>[\d,]+(?:\.\d{1,2})?)"""

    private const val CURRENCY_USD = """(?<currency>\$|usd)\s?"""

    /**
     * The rouble, which trails the amount. Bare `р` (Cyrillic) is accepted
     * because Sberbank writes "1000р"; the amount pattern in front keeps it
     * from matching a stray letter.
     */
    private const val CURRENCY_RUB = """(?:₽|руб\.?|rub|р)"""

    /**
     * A rouble amount. Space-grouped thousands come first so the longest
     * reading wins (`1 000,50`), then comma-grouped, then a plain number.
     */
    private const val AMOUNT_RU =
        """(?<amount>\d{1,3}(?:[\s\u00A0\u202F]\d{3})+(?:[.,]\d{1,2})?""" +
            """|\d{1,3}(?:,\d{3})+(?:\.\d{1,2})?""" +
            """|\d+(?:[.,]\d{1,2})?)"""
}
