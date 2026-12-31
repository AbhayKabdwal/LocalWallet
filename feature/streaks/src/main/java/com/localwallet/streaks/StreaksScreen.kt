package com.localwallet.streaks

import com.localwallet.ui.component.filledTo
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.legacy.ui.component.CardLabel
import com.localwallet.legacy.ui.component.CardNote
import com.localwallet.legacy.ui.component.PlainCard
import com.localwallet.legacy.ui.component.PlainScreen
import com.localwallet.navigation.navigation
import com.localwallet.navigation.screenScopedViewModel
import com.localwallet.ui.R
import com.localwallet.wallet.ui.theme.Brand
import com.localwallet.wallet.ui.theme.components.WalletIcon
import com.localwallet.wallet.ui.theme.findContrastTextColor
import java.time.format.TextStyle
import java.util.Locale

private const val DAYS_IN_WEEK = 7

@Composable
fun StreaksScreenImpl() {
    val viewModel: StreaksViewModel = screenScopedViewModel()
    val nav = navigation()
    StreaksUI(state = viewModel.uiState(), onEvent = viewModel::onEvent, onBack = { nav.back() })
}

@Composable
internal fun StreaksUI(state: StreaksState?, onEvent: (NothingSpentToday) -> Unit, onBack: () -> Unit) {
    PlainScreen(title = stringResource(R.string.streaks), onBack = onBack) {
        if (state != null) {
            StreakCard(state, onEvent)
            NoSpendCard(state)
            MilestonesCard(state)
        }
    }
}

@Composable
private fun StreakCard(state: StreaksState, onEvent: (NothingSpentToday) -> Unit) {
    val streak = state.streak
    PlainCard {
        Text(
            text = pluralStringResource(R.plurals.streak_days, streak.current, streak.current),
            style = UI.typo.nH2.style(
                color = UI.colors.pureInverse,
                fontWeight = FontWeight.ExtraBold,
            ),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(
                when {
                    state.saidNothingSpentToday -> R.string.streak_nothing_spent_today
                    streak.current == 0 -> R.string.streak_start
                    streak.recordedToday -> R.string.streak_done_today
                    streak.endsToday -> R.string.streak_ends_today
                    else -> R.string.streak_going
                }
            ),
            style = UI.typo.nB2.style(
                color = UI.colors.pureInverse,
                fontWeight = FontWeight.Normal,
            ),
        )
        Spacer(Modifier.height(12.dp))
        if (state.saidNothingSpentToday) {
            TextButton(
                contentPadding = PaddingValues(0.dp),
                onClick = { onEvent(NothingSpentToday(false)) },
            ) { Text(stringResource(R.string.undo), color = UI.colors.pureInverse) }
        } else if (!streak.recordedToday) {
            OutlinedButton(onClick = { onEvent(NothingSpentToday(true)) }) {
                Text(stringResource(R.string.nothing_spent_today), color = UI.colors.pureInverse)
            }
        }
        Spacer(Modifier.height(8.dp))
        DaysGrid(state)
        Spacer(Modifier.height(12.dp))
        Legend()
        Spacer(Modifier.height(12.dp))
        CardNote(stringResource(R.string.streak_rule))
        if (streak.longest > streak.current) {
            Spacer(Modifier.height(4.dp))
            CardNote(pluralStringResource(R.plurals.longest_streak, streak.longest, streak.longest))
        }
    }
}

@Composable
private fun DaysGrid(state: StreaksState) {
    val recorded = state.days.count { it.kind == StreakDay.Kind.Spent || it.kind == StreakDay.Kind.NoSpending }
    val summary = pluralStringResource(R.plurals.days_recorded_recently, recorded, recorded)
    Column(
        // One sentence says more than 35 unlabelled dots to a screen reader.
        modifier = Modifier.clearAndSetSemantics { contentDescription = summary },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth()) {
            state.days.take(DAYS_IN_WEEK).forEach { day ->
                Text(
                    modifier = Modifier.weight(1f),
                    text = day.date.dayOfWeek.getDisplayName(
                        TextStyle.NARROW_STANDALONE,
                        Locale.getDefault(),
                    ),
                    style = UI.typo.nC.style(
                        color = UI.colors.gray,
                        fontWeight = FontWeight.Normal,
                        textAlign = TextAlign.Center,
                    ),
                )
            }
        }
        state.days.chunked(DAYS_IN_WEEK).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { DayDot(day) }
                }
            }
        }
    }
}

@Composable
private fun DayDot(day: StreakDay) {
    val ring = if (day.isToday) {
        Modifier.border(2.dp, UI.colors.pureInverse, CircleShape)
    } else {
        Modifier
    }
    Box(Modifier.size(24.dp).dayFill(day.kind).then(ring))
}

@Composable
private fun Modifier.dayFill(kind: StreakDay.Kind): Modifier = when (kind) {
    StreakDay.Kind.Spent -> background(Brand, CircleShape)
    // A ring rather than another colour, so it can be told apart without seeing colour.
    StreakDay.Kind.NoSpending -> background(UI.colors.pure, CircleShape).border(5.dp, Brand, CircleShape)
    StreakDay.Kind.Empty -> background(UI.colors.pure, CircleShape)
    StreakDay.Kind.Future -> this
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legend() {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        LegendItem(StreakDay.Kind.Spent, R.string.day_spent)
        LegendItem(StreakDay.Kind.NoSpending, R.string.day_no_spending)
        LegendItem(StreakDay.Kind.Empty, R.string.day_empty)
    }
}

@Composable
private fun LegendItem(kind: StreakDay.Kind, @StringRes label: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(16.dp).dayFill(kind))
        Spacer(Modifier.width(6.dp))
        CardNote(stringResource(label))
    }
}

@Composable
private fun NoSpendCard(state: StreaksState) {
    PlainCard {
        CardLabel(stringResource(R.string.days_without_spending))
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
            NoSpendCount(state.noSpendThisMonth, R.string.this_month)
            NoSpendCount(state.noSpendLastMonth, R.string.last_month)
        }
        Spacer(Modifier.height(8.dp))
        CardNote(stringResource(R.string.days_without_spending_description))
    }
}

@Composable
private fun NoSpendCount(count: Int, @StringRes label: Int) {
    Column {
        Text(
            text = count.toString(),
            style = UI.typo.nH2.style(color = UI.colors.pureInverse, fontWeight = FontWeight.ExtraBold),
        )
        CardNote(stringResource(label))
    }
}

@Composable
private fun MilestonesCard(state: StreaksState) {
    PlainCard {
        Text(
            text = stringResource(R.string.milestones),
            style = UI.typo.b2.style(
                color = UI.colors.pureInverse,
                fontWeight = FontWeight.ExtraBold,
            ),
        )
        CardNote(
            stringResource(
                R.string.milestones_reached,
                state.milestones.count { it.reached },
                state.milestones.size,
            )
        )
        state.milestones.forEach { milestone ->
            Spacer(Modifier.height(16.dp))
            MilestoneRow(milestone)
        }
    }
}

@Composable
private fun MilestoneRow(milestone: Milestone) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(if (milestone.reached) Brand else UI.colors.pure, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            WalletIcon(
                modifier = Modifier.size(20.dp),
                icon = milestone.kind.icon,
                tint = if (milestone.reached) findContrastTextColor(Brand) else UI.colors.gray,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(milestone.kind.title),
                style = UI.typo.nB2.style(
                    color = UI.colors.pureInverse,
                    fontWeight = FontWeight.Bold,
                ),
            )
            if (milestone.reached) {
                CardNote(stringResource(R.string.milestone_reached))
            } else {
                CardNote(
                    stringResource(
                        R.string.milestone_progress,
                        milestone.done,
                        milestone.kind.target,
                    )
                )
                Spacer(Modifier.height(4.dp))
                ProgressLine(milestone.progress)
            }
        }
    }
}

@Composable
private fun ProgressLine(progress: Float) {
    val shape = RoundedCornerShape(3.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .height(6.dp)
            .background(UI.colors.pure, shape),
    ) {
        Box(
            Modifier
                .fillMaxWidth(filledTo(progress).coerceIn(0f, 1f))
                .height(6.dp)
                .background(Brand, shape),
        )
    }
}
