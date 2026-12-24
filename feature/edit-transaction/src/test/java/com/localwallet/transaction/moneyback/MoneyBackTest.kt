package com.localwallet.transaction.moneyback

import io.kotest.matchers.shouldBe
import org.junit.Test

class MoneyBackTest {
    @Test
    fun `suggests all of it for a refund and half for a shared bill`() {
        MoneyBack.suggestion(70.1, refund = true) shouldBe "70.10"
        MoneyBack.suggestion(70.1, refund = false) shouldBe "35.05"
        MoneyBack.suggestion(1200.0, refund = true) shouldBe "1200"
        MoneyBack.suggestion(9.99, refund = false) shouldBe "5"
        MoneyBack.suggestion(0.00012345, refund = true) shouldBe "0.00012345"
    }

    @Test
    fun `can't get back more than was paid`() {
        MoneyBack.isValid(70.1, "70.10".toBigDecimal()) shouldBe true
        MoneyBack.isValid(70.1, "70.11".toBigDecimal()) shouldBe false
        MoneyBack.isValid(70.1, null) shouldBe false
    }
}
