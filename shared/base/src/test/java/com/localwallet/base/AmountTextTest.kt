package com.localwallet.base

import io.kotest.matchers.shouldBe
import org.junit.Test

class AmountTextTest {
    @Test
    fun `amounts are read whatever the separators`() {
        val cases = mapOf(
            "12.50" to 12.5,
            "12,50" to 12.5,
            "12,5" to 12.5,
            "1,234" to 1234.0,
            "0,125" to 0.125,
            "1,234.50" to 1234.5,
            "1.234,50" to 1234.5,
            "1,23,456.70" to 123456.7,
            "1.234.567" to 1234567.0,
            "1,234,567" to 1234567.0,
            "1 234,50" to 1234.5,
            "1\u00A0234,50" to 1234.5,
            "1\u202F234,50 €" to 1234.5,
            "1'234.50" to 1234.5,
            "Rs. 500" to 500.0,
            "Rs.1,249.00" to 1249.0,
            "$7,400.00" to 7400.0,
            "-12,50" to -12.5,
            "−3.20" to -3.2,
            "(45.10)" to -45.1,
            "Rs.500" to 500.0,
            ".99" to 0.99,
            "1234.567" to 1234.567,
            "0" to 0.0,
        )
        for ((text, amount) in cases) parseAmountText(text) shouldBe amount
    }

    @Test
    fun `text without a number is no amount`() {
        for (text in listOf("", " ", "-", "abc", ".", ",")) parseAmountText(text) shouldBe null
    }
}
