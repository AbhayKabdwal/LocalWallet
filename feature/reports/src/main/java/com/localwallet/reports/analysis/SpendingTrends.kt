package com.localwallet.reports.analysis

import androidx.compose.runtime.Immutable
import kotlin.math.absoluteValue

/**
 * How one category's spending moved between two equal-length windows.
 *
 * Kept as raw amounts rather than only a percentage so the card can show both
 * "+20%" and "120 of 100" - a percentage with no amount behind it reads as
 * alarming or trivial depending on numbers the user cannot see.
 */
@Immutable
data class CategoryTrend(
    val name: String,
    val currentAmount: Double,
    val previousAmount: Double,
) {
    val delta: Double
        get() = currentAmount - previousAmount

    /** True when more was spent here than in the comparison window. */
    val increased: Boolean
        get() = delta > 0

    /**
     * Fractional change against the previous window, or null when there was
     * nothing to compare against (the category is new this window). A null is
     * not 0% - "appeared out of nowhere" and "did not move" are different
     * stories and the card tells them differently.
     */
    val percentChange: Double?
        get() = if (previousAmount > 0.0) delta / previousAmount else null

    val isNew: Boolean
        get() = previousAmount <= 0.0 && currentAmount > 0.0
}

/**
 * Spending this window against the one before it - the "are things getting
 * better or worse" reading that a single period's totals can never give.
 */
@Immutable
data class SpendingTrends(
    val currentTotal: Double,
    val previousTotal: Double,
    /** Categories that moved the most, biggest absolute change first. */
    val movers: List<CategoryTrend>,
    val windowDays: Int,
) {
    val delta: Double
        get() = currentTotal - previousTotal

    val increased: Boolean
        get() = delta > 0

    val percentChange: Double?
        get() = if (previousTotal > 0.0) delta / previousTotal else null

    /**
     * Worth showing only once both windows have something in them: a trend
     * needs two points, and "100% more than nothing" is noise, not insight.
     */
    val hasAnything: Boolean
        get() = currentTotal > 0.0 && previousTotal > 0.0 && movers.isNotEmpty()
}

object SpendingTrendsCalculator {

    const val UNCATEGORISED = "Uncategorised"
    private const val TOP_MOVERS = 4

    /**
     * A category must move by at least this fraction to count as a mover.
     * Below it the change is within the noise of ordinary month-to-month
     * variation and listing it would only dilute the real movements.
     */
    private const val MIN_PERCENT_MOVE = 0.15

    /**
     * ...and must be at least this share of the larger window's spending, so a
     * coffee that doubled from 2 to 4 does not crowd out the rent that rose
     * 15%. Percentage alone over-weights tiny categories.
     */
    private const val MIN_MATERIAL_SHARE = 0.05

    /**
     * [current] and [previous] are two equal-length windows of spending, each
     * already converted to the base currency. Only expenses are considered -
     * income has its own story and mixing the two would make "spending" mean
     * nothing.
     */
    fun calculate(
        current: List<SpendRow>,
        previous: List<SpendRow>,
        windowDays: Int,
    ): SpendingTrends {
        val curExpenses = current.filter { it.isExpense }
        val prevExpenses = previous.filter { it.isExpense }

        val currentTotal = curExpenses.sumOf { it.amount.absoluteValue }
        val previousTotal = prevExpenses.sumOf { it.amount.absoluteValue }

        val curByCategory = sumByCategory(curExpenses)
        val prevByCategory = sumByCategory(prevExpenses)

        val materialFloor = MIN_MATERIAL_SHARE * maxOf(currentTotal, previousTotal)

        val movers = (curByCategory.keys + prevByCategory.keys)
            .map { name ->
                CategoryTrend(
                    name = name,
                    currentAmount = curByCategory[name] ?: 0.0,
                    previousAmount = prevByCategory[name] ?: 0.0,
                )
            }
            .filter { it.isMaterial(materialFloor) }
            .sortedByDescending { it.delta.absoluteValue }
            .take(TOP_MOVERS)

        return SpendingTrends(
            currentTotal = currentTotal,
            previousTotal = previousTotal,
            movers = movers,
            windowDays = windowDays,
        )
    }

    private fun CategoryTrend.isMaterial(materialFloor: Double): Boolean {
        val biggest = maxOf(currentAmount, previousAmount)
        if (biggest < materialFloor) return false
        val pc = percentChange
        // A new category is always worth calling out; an existing one only
        // once it has moved beyond the noise threshold.
        return isNew || (pc != null && pc.absoluteValue >= MIN_PERCENT_MOVE)
    }

    private fun sumByCategory(expenses: List<SpendRow>): Map<String, Double> =
        expenses
            .groupBy { it.categoryName?.takeIf(String::isNotBlank) ?: UNCATEGORISED }
            .mapValues { (_, rows) -> rows.sumOf { it.amount.absoluteValue } }
}
