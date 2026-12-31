package com.localwallet.planned.calendar

import com.localwallet.ui.component.EmptyPictureKind
import com.localwallet.legacy.ui.component.EmptyState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.localwallet.design.l0_system.UI
import com.localwallet.design.l0_system.style
import com.localwallet.legacy.ui.component.MonthArrow
import com.localwallet.legacy.ui.component.MonthGrid
import com.localwallet.legacy.utils.format
import com.localwallet.navigation.navigation
import com.localwallet.navigation.screenScopedViewModel
import com.localwallet.ui.R
import com.localwallet.wallet.ui.theme.components.BackButton
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun BillCalendarScreenImpl() {
    val viewModel: BillCalendarViewModel = screenScopedViewModel()
    val nav = navigation()
    BillCalendarUI(state = viewModel.uiState(), onEvent = viewModel::onEvent, onBack = { nav.back() })
}

@Composable
internal fun BillCalendarUI(
    state: BillCalendarState,
    onEvent: (BillCalendarEvent) -> Unit,
    onBack: () -> Unit,
) {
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
        Text(
            modifier = Modifier.padding(horizontal = 24.dp),
            text = stringResource(R.string.bill_calendar),
            style = UI.typo.h2.style(color = UI.colors.pureInverse, fontWeight = FontWeight.ExtraBold),
        )
        MonthCard(state, onEvent)
        TotalsCard(state)
        BillsCard(state, onEvent)
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun MonthCard(state: BillCalendarState, onEvent: (BillCalendarEvent) -> Unit) {
    val byDate = state.bills.groupBy { it.date }
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label(
                modifier = Modifier.weight(1f),
                text = DateTimeFormatter.ofPattern("LLLL yyyy", Locale.getDefault()).format(state.month),
            )
            MonthArrow(true, stringResource(R.string.previous_month), state.canGoBack) {
                onEvent(BillCalendarEvent.ShowMonth(state.month.minusMonths(1)))
            }
            MonthArrow(false, stringResource(R.string.next_month), state.canGoForward) {
                onEvent(BillCalendarEvent.ShowMonth(state.month.plusMonths(1)))
            }
        }
        Spacer(Modifier.height(8.dp))
        MonthGrid(state.month) { date ->
            Day(
                modifier = Modifier.weight(1f),
                date = date,
                bills = byDate[date].orEmpty(),
                today = state.today,
                isSelected = date == state.selected,
                onClick = { onEvent(BillCalendarEvent.SelectDay(date)) },
            )
        }
    }
}

@Composable
private fun Day(
    date: LocalDate,
    bills: List<Bill>,
    today: LocalDate,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(8.dp)
    val description = "${date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))}, " +
        pluralStringResource(R.plurals.bills_count, bills.size, bills.size)
    Column(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .background(if (bills.isEmpty()) Color.Transparent else UI.colors.pure)
            .then(if (isSelected) Modifier.border(2.dp, UI.colors.pureInverse, shape) else Modifier)
            .clickable(enabled = bills.isNotEmpty(), onClick = onClick)
            .semantics {
                contentDescription = description
                selected = isSelected
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = UI.typo.nC.style(
                color = when {
                    date == today -> UI.colors.primary
                    bills.isEmpty() -> UI.colors.gray
                    else -> UI.colors.pureInverse
                },
                fontWeight = if (date == today || bills.isNotEmpty()) FontWeight.Bold else FontWeight.Normal,
            ),
        )
        if (bills.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                bills.take(MAX_DOTS).forEach { bill ->
                    Box(
                        Modifier
                            .size(6.dp)
                            .background(bill.color(today), CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun TotalsCard(state: BillCalendarState) {
    Card {
        Row {
            Total(Modifier.weight(1f), stringResource(R.string.bills_to_pay), state.toPay, state.currency)
            if (state.toReceive > 0) {
                Total(Modifier.weight(1f), stringResource(R.string.bills_to_receive), state.toReceive, state.currency)
            }
        }
    }
}

@Composable
private fun Total(modifier: Modifier, label: String, amount: Double, currency: String) {
    Column(modifier) {
        Muted(label)
        Text(
            text = "${amount.format(currency)} $currency",
            style = UI.typo.nB1.style(color = UI.colors.pureInverse, fontWeight = FontWeight.Bold),
        )
    }
}

@Composable
private fun BillsCard(state: BillCalendarState, onEvent: (BillCalendarEvent) -> Unit) {
    if (state.bills.isEmpty()) {
        EmptyState(
            kind = EmptyPictureKind.Calendar,
            title = stringResource(R.string.bills_none),
            text = stringResource(R.string.bills_none_description),
        )
        return
    }
    Card {
        state.shown.forEach { bill ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onEvent(BillCalendarEvent.OpenBill(bill)) }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Label(bill.title ?: bill.category ?: stringResource(R.string.planned_payment))
                    val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(bill.date)
                    Muted(if (bill.date < state.today) stringResource(R.string.bill_overdue, date) else date)
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "${bill.amount.format(bill.currency)} ${bill.currency}",
                    style = UI.typo.nB2.style(color = bill.color(state.today), fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
private fun Bill.color(today: LocalDate): Color = when {
    date < today -> UI.colors.red
    isIncome -> UI.colors.green
    else -> UI.colors.pureInverse
}

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(UI.shapes.r4)
            .background(UI.colors.medium)
            .padding(16.dp),
        content = content,
    )
}

@Composable
private fun Label(text: String, modifier: Modifier = Modifier) {
    Text(
        modifier = modifier,
        text = text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = UI.typo.b2.style(color = UI.colors.pureInverse, fontWeight = FontWeight.Bold),
    )
}

@Composable
private fun Muted(text: String) {
    Text(
        text = text,
        style = UI.typo.nC.style(color = UI.colors.gray, fontWeight = FontWeight.Normal),
    )
}

private const val MAX_DOTS = 3
