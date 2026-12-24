package com.localwallet.legacy

import com.localwallet.data.model.IntervalType
import io.kotest.matchers.shouldBe
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class RecurringScheduleTest {

    private fun dates(
        start: LocalDateTime,
        type: IntervalType,
        n: Int = 1,
        zone: ZoneId = ZoneId.of("Asia/Kolkata"),
    ): List<LocalDateTime> = RecurringSchedule(
        start = start.atZone(zone).toInstant(),
        intervalN = n,
        intervalType = type,
        zone = zone,
    ).occurrences().take(4).map { it.atZone(zone).toLocalDateTime() }.toList()

    @Test
    fun `a payment due on the 31st returns to the 31st after February`() {
        dates(LocalDateTime.of(2026, 1, 31, 9, 0), IntervalType.MONTH)
            .map { it.toLocalDate() } shouldBe listOf(
            LocalDate.of(2026, 1, 31),
            LocalDate.of(2026, 2, 28),
            LocalDate.of(2026, 3, 31),
            LocalDate.of(2026, 4, 30),
        )
    }

    @Test
    fun `a 29 February payment returns to the 29th in leap years`() {
        dates(LocalDateTime.of(2024, 2, 29, 9, 0), IntervalType.YEAR, n = 2)
            .map { it.toLocalDate() }.take(3) shouldBe listOf(
            LocalDate.of(2024, 2, 29),
            LocalDate.of(2026, 2, 28),
            LocalDate.of(2028, 2, 29),
        )
    }

    @Test
    fun `the hour survives a clock change`() {
        dates(
            start = LocalDateTime.of(2026, 3, 28, 9, 0),
            type = IntervalType.DAY,
            zone = ZoneId.of("Europe/Berlin"),
        ).map { it.toLocalTime() }.distinct() shouldBe listOf(LocalTime.of(9, 0))
    }

    @Test
    fun `a zero interval does not repeat the same day forever`() {
        dates(LocalDateTime.of(2026, 1, 1, 9, 0), IntervalType.WEEK, n = 0)
            .distinct().size shouldBe 4
    }
}
