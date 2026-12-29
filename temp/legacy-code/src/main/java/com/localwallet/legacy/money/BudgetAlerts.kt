package com.localwallet.legacy.money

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
     * What to remember after an alert. A new period or a changed amount makes
     * earlier alerts irrelevant, so both are part of it.
     */
    fun record(progress: BudgetProgress): String =
        "${scope(progress)}|${level(progress)}"

    /** [last] is the latest [record] for this budget. */
    fun isDue(progress: BudgetProgress, last: String?): Boolean {
        val alerted = last
            ?.takeIf { it.substringBeforeLast('|') == scope(progress) }
            ?.substringAfterLast('|')?.toIntOrNull()
            ?: 0
        return level(progress) > alerted
    }

    private fun scope(progress: BudgetProgress) = "${progress.start}|${progress.budget.amount}"

    private const val ROUNDING = 1e-9
}
