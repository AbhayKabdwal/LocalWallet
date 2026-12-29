package com.localwallet.legacy

import com.localwallet.base.model.TransactionType
import com.localwallet.data.model.IntervalType
import com.localwallet.legacy.datamodel.PlannedPaymentRule
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID

class InstalmentsTest {
    private val start = Instant.parse("2026-01-31T12:00:00Z")

    private fun rule(occurrences: Int?) = PlannedPaymentRule(
        startDate = start,
        intervalN = 1,
        intervalType = IntervalType.MONTH,
        oneTime = false,
        type = TransactionType.EXPENSE,
        accountId = UUID.randomUUID(),
        occurrences = occurrences,
    )

    @Test
    fun `stops after the agreed number of payments`() {
        rule(3).dueDates(ZoneOffset.UTC).toList() shouldBe listOf(
            start,
            Instant.parse("2026-02-28T12:00:00Z"),
            Instant.parse("2026-03-31T12:00:00Z"),
        )
        rule(3).lastDueDate(ZoneOffset.UTC) shouldBe Instant.parse("2026-03-31T12:00:00Z")
    }

    @Test
    fun `is over only after the last payment was due`() {
        val lastDay = Instant.parse("2026-03-31T12:00:00Z")
        rule(3).isOver(lastDay, ZoneOffset.UTC) shouldBe false
        rule(3).isOver(lastDay.plusSeconds(1), ZoneOffset.UTC) shouldBe true
    }

    @Test
    fun `without a number it never ends`() {
        rule(null).dueDates(ZoneOffset.UTC).take(500).count() shouldBe 500
        rule(null).lastDueDate(ZoneOffset.UTC) shouldBe null
        rule(null).isOver(Instant.parse("2100-01-01T00:00:00Z"), ZoneOffset.UTC) shouldBe false
    }
}
