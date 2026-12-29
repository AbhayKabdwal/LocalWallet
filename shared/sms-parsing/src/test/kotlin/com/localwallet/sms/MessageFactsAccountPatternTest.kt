package com.localwallet.sms

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Guards the account-number pattern in [MessageFacts].
 *
 * The pattern once used the inline flag `(?U)` (UNICODE_CHARACTER_CLASS) to make
 * `\b` Unicode-aware for Cyrillic. The desktop JVM accepts that flag, so every
 * test passed, but Android's regex engine rejects it and threw at class-init -
 * crashing every SMS parse on real devices and silently killing the whole
 * notification-import feature. The boundary is now a `\p{L}` lookbehind, which
 * both engines honour. These cases exercise the ASCII and Cyrillic branches so
 * a regression in that boundary shows up as a wrong account hint.
 */
class MessageFactsAccountPatternTest {

    @Test
    fun `reads the account from a real BOB debit message`() {
        val body = "Rs.11.00 Dr. from A/C XXXXXX8413 and Cr. to kanikanegi2907@okicici. " +
            "Ref:203401520347. AvlBal:Rs19806.96(2026:12:29 08:01:32). " +
            "Not you? Call 18005700/5000-BOB"
        assertEquals("8413", MessageFacts.accountHint(body))
    }

    @Test
    fun `reads the account with a dotted mask`() {
        assertEquals("1234", MessageFacts.accountHint("A/c ...1234 debited"))
    }

    @Test
    fun `reads the account beside a Cyrillic marker`() {
        // Карта (card) ...4321 - the boundary must still hold next to Cyrillic.
        assertEquals("4321", MessageFacts.accountHint("Карта *4321 списание 500 руб"))
    }
}
