package com.localwallet.legacy.money

import java.time.LocalDate

/** Decides when a budget is worth a notification: once at 80%, once at 100%. */
object BudgetAlerts {
    const val NEARLY = 80
    const val ALL = 100
    private const val PERCENT = 100

    /** The level reached, or 0. */
    fun level(progress: BudgetProgress): Int = when {
        progress.used >= 1.0 -> ALL
        // Compared in percent, so that 0.8 of a budget isn't missed by a rounding error.
        progress.used * PERCENT >= NEARLY - ROUNDING -> NEARLY
        else -> 0
    }

    /**
     * What to remember after an alert. A new month or a changed amount makes
     * earlier alerts irrelevant, so both are part of it.
     */
    fun record(progress: BudgetProgress, month: LocalDate): String =
        "${scope(progress, month)}|${level(progress)}"

    /** [last] is the latest [record] for this budget. */
    fun isDue(progress: BudgetProgress, month: LocalDate, last: String?): Boolean {
        val alerted = last
            ?.takeIf { it.substringBeforeLast('|') == scope(progress, month) }
            ?.substringAfterLast('|')?.toIntOrNull()
            ?: 0
        return level(progress) > alerted
    }

    private fun scope(progress: BudgetProgress, month: LocalDate) = "$month|${progress.budget.amount}"

    private const val ROUNDING = 1e-9
}
