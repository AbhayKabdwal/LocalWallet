package com.localwallet.reports.analysis

import androidx.compose.runtime.Immutable
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/** Titles that only differ in case, punctuation or a reference number are the same place. */
internal fun merchantKey(title: String?): String? {
    if (title.isNullOrBlank()) return null
    val words = title.lowercase()
        .split(Regex("[^\\p{L}\\p{N}]+"))
        .filter { it.isNotEmpty() }
    return words.filterNot { it.length >= REFERENCE_LENGTH && it.any(Char::isDigit) }
        .ifEmpty { words }
        .joinToString(" ")
        .takeIf { it.isNotEmpty() }
}

private const val REFERENCE_LENGTH = 4

/** The spelling used most often, so the list shows titles the user recognises. */
internal fun displayName(rows: List<SpendRow>): String =
    rows.groupingBy { it.title.orEmpty().trim() }.eachCount().maxBy { it.value }.key

enum class Cadence(val days: IntRange, val timesPerMonth: Double) {
    Weekly(6..8, 365.25 / 12 / 7),
    EveryTwoWeeks(13..15, 365.25 / 12 / 14),
    Monthly(26..35, 1.0),
    Quarterly(84..98, 1.0 / 3),
    Yearly(350..380, 1.0 / 12),
    ;

    fun next(last: LocalDate): LocalDate = when (this) {
        Weekly -> last.plusWeeks(1)
        EveryTwoWeeks -> last.plusWeeks(2)
        Monthly -> last.plusMonths(1)
        Quarterly -> last.plusMonths(3)
        Yearly -> last.plusYears(1)
    }
}

@Immutable
data class RecurringPayment(
    val name: String,
    val cadence: Cadence,
    val amount: Double,
    /** What it cost the time before, when that was different. */
    val previousAmount: Double?,
    val nextExpected: LocalDate,
    internal val key: String,
) {
    val monthlyCost: Double get() = amount * cadence.timesPerMonth
}

/** Finds payments that repeat on a schedule, from history alone. */
object RecurringPaymentsCalculator {
    private const val MIN_PAYMENTS = 3
    private const val MIN_YEARLY_PAYMENTS = 2

    /** How many of the gaps, and of the amounts, have to fit the pattern. */
    private const val REGULAR_SHARE = 0.75
    private const val AMOUNT_TOLERANCE = 0.25
    private const val PRICE_CHANGE = 0.01

    fun calculate(rows: List<SpendRow>, today: LocalDate): List<RecurringPayment> =
        rows.filter { it.isExpense && it.date <= today }
            .groupBy { merchantKey(it.title) }
            .mapNotNull { (key, payments) -> key?.let { detect(it, payments, today) } }
            .sortedByDescending { it.monthlyCost }

    private fun detect(key: String, rows: List<SpendRow>, today: LocalDate): RecurringPayment? {
        // Two charges on one day count as one payment.
        val payments = rows.groupBy { it.date }
            .map { (date, sameDay) -> date to sameDay.sumOf { it.amount } }
            .sortedBy { it.first }
        if (payments.size < MIN_YEARLY_PAYMENTS) return null

        val gaps = payments.zipWithNext { a, b -> ChronoUnit.DAYS.between(a.first, b.first).toInt() }
        val cadence = Cadence.entries.firstOrNull { median(gaps.map { g -> g.toDouble() }).toInt() in it.days }
            ?: return null
        if (payments.size < MIN_PAYMENTS && cadence != Cadence.Yearly) return null

        val typical = median(payments.map { it.second })
        val regular = gaps.count { it in cadence.days } >= gaps.size * REGULAR_SHARE
        val steady = payments.count { abs(it.second - typical) <= typical * AMOUNT_TOLERANCE } >=
            payments.size * REGULAR_SHARE
        if (!regular || !steady) return null

        // Overdue by more than half a cycle: it has most likely been cancelled.
        val (lastDate, lastAmount) = payments.last()
        val cycle = cadence.days.last
        if (ChronoUnit.DAYS.between(lastDate, today) > cycle + cycle / 2) return null

        val before = payments[payments.lastIndex - 1].second
        return RecurringPayment(
            name = displayName(rows),
            cadence = cadence,
            amount = lastAmount,
            previousAmount = before.takeIf { abs(lastAmount - it) > it * PRICE_CHANGE },
            nextExpected = cadence.next(lastDate),
            key = key,
        )
    }

    private fun median(values: List<Double>): Double {
        val sorted = values.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[middle] else (sorted[middle - 1] + sorted[middle]) / 2
    }
}

@Immutable
data class MerchantSpend(
    val name: String,
    val amount: Double,
    val payments: Int,
    /** 0..1 of all spending in the window. */
    val share: Double,
)

object TopMerchantsCalculator {
    private const val TOP = 5

    fun calculate(rows: List<SpendRow>): List<MerchantSpend> {
        val expenses = rows.filter { it.isExpense }
        val total = expenses.sumOf { it.amount }
        if (total <= 0.0) return emptyList()
        return expenses.groupBy { merchantKey(it.title) }
            .filterKeys { it != null }
            .map { (_, payments) ->
                val amount = payments.sumOf { it.amount }
                MerchantSpend(displayName(payments), amount, payments.size, amount / total)
            }
            .sortedByDescending { it.amount }
            .take(TOP)
    }
}
