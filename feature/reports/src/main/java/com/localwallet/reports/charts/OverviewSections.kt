package com.localwallet.reports.charts

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.reports.analysis.Cadence
import com.localwallet.reports.analysis.MerchantSpend
import com.localwallet.reports.analysis.RecurringPayment
import com.localwallet.reports.analysis.SpendingPace
import com.localwallet.reports.analysis.SpendingTrendsCard
import com.localwallet.reports.analysis.WeekdayPattern
import com.localwallet.ui.R
import com.localwallet.wallet.ui.theme.Brand
import com.localwallet.wallet.ui.theme.Green
import com.localwallet.wallet.ui.theme.Red
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableSet
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.abs

/** The part of Reports that always describes "now", whatever the filter says. */
@Composable
fun OverviewSections(alreadyNoted: Set<String>, modifier: Modifier = Modifier) {
    val viewModel: OverviewViewModel = viewModel()
    val state = viewModel.uiState()
    OverviewContent(
        // The totals above may have said the same thing already.
        state = state.copy(missingRates = (state.missingRates - alreadyNoted).toImmutableSet()),
        onEvent = viewModel::onEvent,
        modifier = modifier,
    )
}

@Composable
fun OverviewContent(
    state: OverviewState,
    onEvent: (OverviewEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (state.missingRates.isNotEmpty()) MissingRatesNote(state.missingRates)
        state.pace?.takeIf { it.hasAnything }?.let { PaceCard(it, state.currency) }
        state.daily?.let { DailySpendingCard(it, state.currency) }
        state.weekdays?.let { WeekdayCard(it, state.currency) }
        if (state.merchants.isNotEmpty()) MerchantsCard(state.merchants, state.currency)
        if (state.recurring.isNotEmpty()) RecurringCard(state.recurring, state.currency)
        state.trends?.let { SpendingTrendsCard(it, state.currency) }
        if (state.months.any { it.income != 0.0 || it.expense != 0.0 || it.balance != 0.0 }) {
            MonthsSection(state, onEvent)
        }
    }
}

/* ----- Pace ------------------------------------------------------------- */

@Composable
private fun PaceCard(pace: SpendingPace, currency: String) {
    var selected by rememberSaveable(pace.today) { mutableStateOf(pace.today - 1) }
    val days = maxOf(pace.daysInMonth, pace.previous.size)
    val brand = Brand
    val gray = UI.colors.gray
    val ring = UI.colors.medium

    val summary = pace.summary(currency)
    ReportCard(title = stringResource(R.string.spending_pace), summary = summary) {
        val current = pace.current.getOrNull(selected)
        val previous = pace.previous.getOrNull(selected)
        Muted(
            listOfNotNull(
                stringResource(R.string.pace_day, selected + 1),
                current?.let { stringResource(R.string.pace_this_month_amount, money(it, currency)) },
                previous?.let { stringResource(R.string.pace_last_month_amount, money(it, currency)) },
            ).joinToString(", "),
        )
        Spacer(Modifier.height(8.dp))
        ChartCanvas(
            scale = ChartScale.of(
                low = 0.0,
                high = maxOf(pace.spentSoFar, pace.previousTotal, pace.projected ?: 0.0),
            ),
            labels = List(days) { if (it == selected || it % WEEK == 0) "${it + 1}" else "" },
            selected = selected,
            onSelect = { selected = it },
            description = summary,
        ) { plot ->
            drawSeries(plot, pace.previous, gray)
            pace.projected?.takeIf { pace.today < pace.daysInMonth }?.let { projected ->
                val steps = pace.daysInMonth - pace.today
                drawSeries(
                    plot = plot,
                    values = List(steps + 1) { pace.spentSoFar + (projected - pace.spentSoFar) * it / steps },
                    color = brand,
                    from = pace.today - 1,
                    projection = true,
                )
            }
            drawSeries(plot, pace.current, brand)
            previous?.let { drawMarker(Offset(plot.x(selected), plot.y(it)), gray, ring) }
            current?.let { drawMarker(Offset(plot.x(selected), plot.y(it)), brand, ring) }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendKey(brand, stringResource(R.string.pace_this_month))
            LegendKey(gray, stringResource(R.string.pace_last_month))
            if (pace.projected != null) Muted(stringResource(R.string.pace_forecast))
        }
    }
}

@Composable
private fun SpendingPace.summary(currency: String): String {
    val difference = spentSoFar - previousByNow
    val comparison = when {
        previousTotal <= 0.0 -> stringResource(R.string.pace_so_far, money(spentSoFar, currency))
        abs(difference) < 0.005 -> stringResource(R.string.pace_same)
        difference > 0 ->
            stringResource(R.string.pace_more, money(difference, currency))
        else -> stringResource(R.string.pace_less, money(-difference, currency))
    }
    val forecast = projected?.takeIf { today < daysInMonth }
        ?.let { stringResource(R.string.pace_month_end, money(it, currency)) }
    return listOfNotNull(comparison, forecast).joinToString(" ")
}

/* ----- Weekdays --------------------------------------------------------- */

@Composable
private fun WeekdayCard(pattern: WeekdayPattern, currency: String) {
    val locale = Locale.getDefault()
    val days = remember(locale) {
        List(WEEK) { WeekFields.of(locale).firstDayOfWeek.plus(it.toLong()) }
    }
    var selected by rememberSaveable { mutableStateOf(days.indexOf(pattern.mostExpensive)) }
    val top = pattern.mostExpensive
    val brand = Brand
    val summary = stringResource(
        R.string.is_your_most_expensive_day_at,
        top.getDisplayName(TextStyle.FULL, locale),
        money(pattern.averages.getValue(top), currency),
    )

    ReportCard(title = stringResource(R.string.your_week), summary = summary) {
        val day = days[selected]
        Muted(
            if (day == top) {
                stringResource(R.string.week_tap)
            } else {
                stringResource(
                    R.string.week_day_average,
                    day.getDisplayName(TextStyle.FULL, locale),
                    money(pattern.averages.getValue(day), currency),
                )
            },
        )
        Spacer(Modifier.height(8.dp))
        ChartCanvas(
            scale = ChartScale.of(0.0, pattern.averages.values.max()),
            labels = days.map { it.getDisplayName(TextStyle.SHORT, locale) },
            selected = selected,
            onSelect = { selected = it },
            description = days.joinToString { "$it ${money(pattern.averages.getValue(it), currency)}" },
            height = 140.dp,
        ) { plot ->
            days.forEachIndexed { slot, weekday ->
                val color = if (slot == selected) brand else brand.copy(alpha = RESTING_ALPHA)
                drawBar(plot, slot, pattern.averages.getValue(weekday), color)
            }
        }
        Spacer(Modifier.height(8.dp))
        Muted(pluralStringResource(R.plurals.week_basis, pattern.weeks, pattern.weeks))
    }
}

/* ----- Merchants and recurring ------------------------------------------ */

@Composable
private fun MerchantsCard(merchants: ImmutableList<MerchantSpend>, currency: String) {
    val top = merchants.first()
    ReportCard(
        title = stringResource(R.string.where_most_of_it_goes),
        summary = stringResource(
            R.string.took_of_your_spending_in_the,
            top.name,
            percent(top.share),
            OverviewViewModel.MERCHANT_DAYS,
        ),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            merchants.forEach { merchant ->
                ShareBar(
                    name = merchant.name,
                    amount = merchant.amount,
                    share = merchant.share,
                    currency = currency,
                    color = Brand,
                    detail = pluralStringResource(R.plurals.payments_count, merchant.payments, merchant.payments),
                )
            }
        }
    }
}

@Composable
private fun RecurringCard(recurring: ImmutableList<RecurringPayment>, currency: String) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val shown = if (expanded) recurring else recurring.take(COLLAPSED_ROWS)

    ReportCard(
        title = stringResource(R.string.recurring_payments),
        summary = stringResource(
            R.string.recurring_summary,
            money(recurring.sumOf { it.monthlyCost }, currency),
        ),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            shown.forEach { RecurringRow(it, currency) }
        }
        if (recurring.size > COLLAPSED_ROWS) {
            Strong(
                modifier = Modifier
                    .clip(UI.shapes.rFull)
                    .clickable { expanded = !expanded }
                    .padding(vertical = 14.dp),
                text = if (expanded) {
                    stringResource(R.string.show_fewer)
                } else {
                    stringResource(R.string.show_all, recurring.size)
                },
            )
        }
    }
}

@Composable
private fun RecurringRow(payment: RecurringPayment, currency: String) {
    val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(payment.nextExpected)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Strong(payment.name)
            Muted(stringResource(R.string.recurring_next, payment.cadence.label(), date))
        }
        Spacer(Modifier.width(12.dp))
        Column(horizontalAlignment = Alignment.End) {
            Strong(money(payment.amount, currency))
            payment.previousAmount?.let { before ->
                Muted(
                    stringResource(
                        if (payment.amount > before) R.string.recurring_up_from else R.string.recurring_down_from,
                        money(before, currency),
                    ),
                )
            }
        }
    }
}

@Composable
private fun Cadence.label(): String = when (this) {
    Cadence.Weekly -> stringResource(R.string.cadence_weekly)
    Cadence.EveryTwoWeeks -> stringResource(R.string.cadence_two_weeks)
    Cadence.Monthly -> stringResource(R.string.cadence_monthly)
    Cadence.Quarterly -> stringResource(R.string.cadence_quarterly)
    Cadence.Yearly -> stringResource(R.string.cadence_yearly)
}

/* ----- Months ----------------------------------------------------------- */

@Composable
private fun MonthsSection(state: OverviewState, onEvent: (OverviewEvent) -> Unit) {
    val points = state.months.takeLast(state.monthsShown)
    var selected by rememberSaveable(points.size) { mutableStateOf(points.lastIndex) }

    MonthChips(state.monthsShown) { onEvent(OverviewEvent.ShowMonths(it)) }
    BalanceCard(points, state.currency, selected) { selected = it }
    CashFlowCard(points, state.currency, selected) { selected = it }
}

@Composable
private fun MonthChips(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier.padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(HALF_YEAR, FULL_YEAR).forEach { months ->
            val isSelected = months == selected
            Text(
                modifier = Modifier
                    .clip(UI.shapes.rFull)
                    .background(if (isSelected) UI.colors.pureInverse else UI.colors.medium)
                    .clickable { onSelect(months) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                text = stringResource(R.string.last_x_months, months),
                style = UI.typo.nC.style(
                    color = if (isSelected) UI.colors.pure else UI.colors.pureInverse,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }
    }
}

@Composable
private fun BalanceCard(
    points: List<MonthPoint>,
    currency: String,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    val brand = Brand
    val ring = UI.colors.medium
    val point = points[selected]
    ReportCard(title = stringResource(R.string.balance_trend)) {
        Muted("${point.label}: ${money(point.balance, currency)}")
        Spacer(Modifier.height(8.dp))
        ChartCanvas(
            scale = ChartScale.of(points.minOf { it.balance }, points.maxOf { it.balance }),
            labels = points.map { it.label },
            selected = selected,
            onSelect = onSelect,
            description = points.joinToString { "${it.label} ${money(it.balance, currency)}" },
        ) { plot ->
            drawSeries(plot, points.map { it.balance }, brand)
            drawMarker(Offset(plot.x(selected), plot.y(point.balance)), brand, ring)
        }
        Spacer(Modifier.height(8.dp))
        Muted(stringResource(R.string.balance_month_ends))
    }
}

/**
 * Income rises above the line and expenses hang below it, so the two can be
 * told apart without seeing the difference between red and green.
 */
@Composable
private fun CashFlowCard(
    points: List<MonthPoint>,
    currency: String,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    val point = points[selected]
    val income = Green
    val expense = Red
    ReportCard(title = stringResource(R.string.cash_flow)) {
        Muted(
            "${point.label}: ${money(point.income, currency)} in, " +
                "${money(point.expense, currency)} out",
        )
        Spacer(Modifier.height(8.dp))
        ChartCanvas(
            scale = ChartScale.of(-points.maxOf { it.expense }, points.maxOf { it.income }),
            labels = points.map { it.label },
            selected = selected,
            onSelect = onSelect,
            description = points.joinToString {
                "${it.label} income ${money(it.income, currency)} expenses ${money(it.expense, currency)}"
            },
        ) { plot ->
            points.forEachIndexed { slot, month ->
                drawBar(plot, slot, month.income, income)
                drawBar(plot, slot, -month.expense, expense)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendKey(income, stringResource(R.string.income))
            LegendKey(expense, stringResource(R.string.expenses))
        }
    }
}

private const val WEEK = 7
private const val COLLAPSED_ROWS = 5
private const val HALF_YEAR = 6
private const val FULL_YEAR = 12
private const val RESTING_ALPHA = 0.35f
