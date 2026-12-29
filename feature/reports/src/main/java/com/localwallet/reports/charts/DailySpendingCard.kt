package com.localwallet.reports.charts

import com.localwallet.ui.R
import androidx.compose.ui.res.stringResource
import com.localwallet.legacy.ui.component.MonthGrid
import com.localwallet.legacy.ui.component.MonthArrow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.design.system.colors.onColorFor
import com.localwallet.reports.analysis.DailySpending
import com.localwallet.wallet.ui.theme.Brand
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** A month as a calendar, each day shaded by what was spent on it. */
@Composable
internal fun DailySpendingCard(daily: DailySpending, currency: String) {
    var month by remember(daily) { mutableStateOf(YearMonth.from(daily.today)) }
    var selected by remember(daily) { mutableStateOf(daily.today) }
    fun show(target: YearMonth) {
        month = target
        selected = minOf(target.atEndOfMonth(), daily.today)
    }

    ReportCard(title = stringResource(R.string.day_by_day)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Strong(DateTimeFormatter.ofPattern("LLLL yyyy", Locale.getDefault()).format(month))
                Muted(
                    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(selected) +
                        ": " + money(daily.byDate[selected] ?: 0.0, currency),
                )
            }
            MonthArrow(
                pointsLeft = true,
                label = stringResource(R.string.previous_month),
                enabled = month > YearMonth.from(daily.firstDate),
            ) { show(month.minusMonths(1)) }
            MonthArrow(
                pointsLeft = false,
                label = stringResource(R.string.next_month),
                enabled = month < YearMonth.from(daily.today),
            ) { show(month.plusMonths(1)) }
        }
        Spacer(Modifier.height(8.dp))
        MonthGrid(month) { date ->
            DayCell(
                modifier = Modifier.weight(1f),
                date = date,
                level = daily.level(date),
                future = date > daily.today,
                isSelected = date == selected,
                amount = money(daily.byDate[date] ?: 0.0, currency),
                onClick = { selected = date },
            )
        }
        Spacer(Modifier.height(12.dp))
        ShadeLegend()
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    level: Int,
    future: Boolean,
    isSelected: Boolean,
    amount: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(8.dp)
    val fill = if (future) Color.Transparent else shade(level)
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(shape)
            .background(fill)
            .then(if (isSelected) Modifier.border(2.dp, UI.colors.pureInverse, shape) else Modifier)
            .clickable(enabled = !future, onClick = onClick)
            .semantics { contentDescription = "$date, $amount" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = UI.typo.nC.style(
                color = if (future || level == 0) UI.colors.gray else onColorFor(fill),
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            ),
        )
    }
}

@Composable
private fun ShadeLegend() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Muted(stringResource(R.string.days_nothing_spent))
        Spacer(Modifier.width(8.dp))
        (0..DailySpending.LEVELS).forEach { level ->
            Box(
                Modifier
                    .size(14.dp)
                    .background(shade(level), RoundedCornerShape(4.dp)),
            )
            Spacer(Modifier.width(2.dp))
        }
        Spacer(Modifier.width(6.dp))
        Muted(stringResource(R.string.days_most_expensive))
    }
}

/** One hue, from the page colour up to the theme's own accent. */
@Composable
private fun shade(level: Int): Color =
    if (level == 0) UI.colors.pure else lerp(UI.colors.medium, Brand, SHADES[level - 1])

private val SHADES = listOf(0.25f, 0.5f, 0.75f, 1f)
