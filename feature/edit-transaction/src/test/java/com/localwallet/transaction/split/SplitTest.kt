package com.localwallet.transaction.split

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.math.BigDecimal

class SplitTest {
    private fun amounts(vararg values: String) = values.map(::BigDecimal)

    @Test
    fun `the parts and the rest are exactly the total`() {
        // 0.3 - 0.1 isn't 0.2 in floating point.
        Split.remainder(0.3, amounts("0.1")).compareTo(BigDecimal("0.2")) shouldBe 0
        Split.remainder(84.27, amounts("30.10", "4.17")).compareTo(BigDecimal("50")) shouldBe 0
    }

    @Test
    fun `reads both decimal marks and nothing else`() {
        Split.parse("12.50") shouldBe BigDecimal("12.50")
        Split.parse(" 12,50 ") shouldBe BigDecimal("12.50")
        Split.parse("7") shouldBe BigDecimal("7")
        listOf("", "0", "-5", "1.234,50", "1e9", "abc", ".").forEach { Split.parse(it).shouldBeNull() }
    }

    @Test
    fun `something has to be left for the original`() {
        Split.isValid(50.0, amounts("20", "29.99")) shouldBe true
        Split.isValid(50.0, amounts("50")) shouldBe false
        Split.isValid(50.0, amounts("20", "31")) shouldBe false
        Split.isValid(50.0, listOf(BigDecimal("20"), null)) shouldBe false
        Split.isValid(50.0, emptyList()) shouldBe false
    }
}
