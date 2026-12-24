package com.localwallet.streaks

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.localwallet.domain.usecase.streak.Streak
import com.localwallet.ui.R
import kotlinx.collections.immutable.ImmutableList
import java.time.LocalDate

@Immutable
data class StreaksState(
    val streak: Streak,
    val saidNothingSpentToday: Boolean,
    /** Whole weeks ending with the current one, oldest first. */
    val days: ImmutableList<StreakDay>,
    val noSpendThisMonth: Int,
    val noSpendLastMonth: Int,
    val milestones: ImmutableList<Milestone>,
)

@Immutable
data class StreakDay(val date: LocalDate, val kind: Kind, val isToday: Boolean) {
    enum class Kind { Spent, NoSpending, Empty, Future }
}

/** The user says whether they spent nothing today. */
data class NothingSpentToday(val yes: Boolean)

@Immutable
data class Milestone(val kind: MilestoneKind, val done: Int) {
    val reached: Boolean get() = done >= kind.target
    val progress: Float get() = (done.toFloat() / kind.target).coerceIn(0f, 1f)
}

/** What a milestone counts. */
enum class Measure { Transactions, Streak, NoSpendDays, GoalsReached }

@Suppress("MagicNumber")
enum class MilestoneKind(
    val measure: Measure,
    val target: Int,
    @StringRes val title: Int,
    @DrawableRes val icon: Int,
) {
    FirstEntry(Measure.Transactions, 1, R.string.milestone_first_entry, R.drawable.ic_vue_edu_award),
    WeekStreak(Measure.Streak, 7, R.string.milestone_week_streak, R.drawable.ic_vue_main_calendar),
    HundredEntries(Measure.Transactions, 100, R.string.milestone_100_entries, R.drawable.ic_vue_edu_award),
    NoSpendDays(Measure.NoSpendDays, 10, R.string.milestone_no_spend_days, R.drawable.ic_vue_support_star),
    MonthStreak(Measure.Streak, 30, R.string.milestone_month_streak, R.drawable.ic_vue_main_calendar),
    GoalReached(Measure.GoalsReached, 1, R.string.milestone_goal_reached, R.drawable.ic_vue_main_cup),
    HundredDayStreak(Measure.Streak, 100, R.string.milestone_100_day_streak, R.drawable.ic_vue_main_calendar),
    ThousandEntries(Measure.Transactions, 1000, R.string.milestone_1000_entries, R.drawable.ic_vue_edu_award),
}
