package com.localwallet.reports.recap

import kotlin.math.floor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.legacy.ui.component.MonthArrow
import com.localwallet.navigation.navigation
import com.localwallet.navigation.screenScopedViewModel
import com.localwallet.reports.analysis.CategoryTrend
import com.localwallet.reports.charts.Muted
import com.localwallet.reports.charts.ReportCard
import com.localwallet.reports.charts.ShareBar
import com.localwallet.reports.charts.money
import com.localwallet.reports.charts.percent
import com.localwallet.ui.R
import com.localwallet.wallet.ui.theme.components.BackButton
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.abs

@Composable
fun RecapScreenImpl() {
    val viewModel: RecapViewModel = screenScopedViewModel()
    val nav = navigation()
    RecapUI(state = viewModel.uiState(), onEvent = viewModel::onEvent, onBack = { nav.back() })
}

@Composable
internal fun RecapUI(state: RecapState, onEvent: (RecapEvent) -> Unit, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UI.colors.pure)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        BackButton(modifier = Modifier.padding(start = 20.dp, top = 16.dp), onClick = onBack)
        val recap = state.recap
        when {
            recap != null -> Recap(state, recap, onEvent)
            !state.loading -> {
                Title(stringResource(R.string.monthly_recap), Modifier.padding(horizontal = 24.dp))
                ReportCard(
                    title = stringResource(R.string.recap_none_title),
                    summary = stringResource(R.string.recap_none),
                ) {}
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun Recap(state: RecapState, recap: MonthRecap, onEvent: (RecapEvent) -> Unit) {
    val currency = state.currency
    Row(
        modifier = Modifier.padding(start = 24.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Title(monthName(recap.start))
            if (recap.start.dayOfMonth != 1) Muted("${day(recap.start)} – ${day(recap.lastDay)}")
        }
        MonthArrow(true, stringResource(R.string.previous_month), state.hasPrevious) {
            onEvent(RecapEvent.Previous)
        }
        MonthArrow(false, stringResource(R.string.next_month), state.hasNext) {
            onEvent(RecapEvent.Next)
        }
    }

    ReportCard(title = stringResource(R.string.recap_you_spent)) {
        Figure(money(recap.spent, currency))
        recap.spentBefore?.let { Muted(comparison(recap.spent, it, currency)) }
    }
    recap.biggestChange?.let { change ->
        ReportCard(title = stringResource(R.string.recap_biggest_change)) {
            Figure(change.name)
            Muted(describe(change, currency))
        }
    }
    recap.topShop?.let { shop ->
        ReportCard(title = stringResource(R.string.recap_top_shop)) {
            Figure(shop.name)
            Muted(
                pluralStringResource(
                    R.plurals.recap_top_shop_detail,
                    shop.payments,
                    money(shop.amount, currency),
                    shop.payments,
                    percent(shop.share),
                )
            )
        }
    }
    recap.largestExpense?.let { expense ->
        ReportCard(title = stringResource(R.string.recap_largest)) {
            Figure(money(expense.amount, currency))
            Muted(listOfNotNull(expense.title ?: expense.categoryName, day(expense.date)).joinToString(", "))
        }
    }
    Savings(state.goals, recap, currency)
}

@Composable
private fun Savings(goals: List<GoalProgress>, recap: MonthRecap, currency: String) {
    if (recap.income <= 0 && goals.isEmpty()) return
    ReportCard(title = stringResource(R.string.recap_savings)) {
        if (recap.income > 0) {
            if (recap.kept >= 0) {
                Figure(money(recap.kept, currency))
                Muted(stringResource(R.string.recap_kept, percent(recap.kept / recap.income)))
            } else {
                Figure(money(-recap.kept, currency))
                Muted(stringResource(R.string.recap_overspent))
            }
        }
        if (goals.isNotEmpty()) {
            if (recap.income > 0) Spacer(Modifier.height(16.dp))
            Muted(stringResource(R.string.recap_goals_now))
            goals.forEach { goal ->
                Spacer(Modifier.height(8.dp))
                ShareBar(
                    name = goal.name,
                    amount = goal.saved,
                    // Rounded down like on Home, so 99.6% never reads as done.
                    share = floor(goal.saved * 100 / goal.target) / 100,
                    currency = goal.currency,
                    color = UI.colors.primary,
                )
            }
        }
    }
}

@Composable
private fun comparison(spent: Double, before: Double, currency: String): String {
    val amount = money(abs(spent - before), currency)
    return when {
        abs(spent - before) < SAME -> stringResource(R.string.recap_same)
        spent > before -> stringResource(R.string.recap_more, amount)
        else -> stringResource(R.string.recap_less, amount)
    }
}

@Composable
private fun describe(change: CategoryTrend, currency: String): String {
    val now = money(change.currentAmount, currency)
    val before = money(change.previousAmount, currency)
    return when {
        change.isNew -> stringResource(R.string.recap_change_new, now)
        change.increased -> stringResource(R.string.recap_change_up, before, now)
        else -> stringResource(R.string.recap_change_down, before, now)
    }
}

@Composable
private fun Title(text: String, modifier: Modifier = Modifier) {
    Text(
        modifier = modifier,
        text = text,
        style = UI.typo.h2.style(color = UI.colors.pureInverse, fontWeight = FontWeight.ExtraBold),
    )
}

@Composable
private fun Figure(text: String) {
    Text(
        text = text,
        style = UI.typo.nB1.style(color = UI.colors.pureInverse, fontWeight = FontWeight.Bold),
    )
}

private fun monthName(start: LocalDate): String =
    DateTimeFormatter.ofPattern("LLLL yyyy", Locale.getDefault()).format(start)

private fun day(date: LocalDate): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(date)

private const val SAME = 0.005
