package com.localwallet.widget.balance

import android.content.Context
import androidx.annotation.Keep
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.unit.ColorProvider
import com.localwallet.base.model.TransactionType
import com.localwallet.domain.StartScreen
import com.localwallet.ui.R
import com.localwallet.wallet.ui.theme.components.getCustomIconId
import com.localwallet.wallet.ui.theme.findContrastTextColor
import com.localwallet.widgets.LocalWidgetColors
import com.localwallet.widgets.RoundIcon
import com.localwallet.widgets.WidgetText
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** The latest payments, whatever month they are in. */
class RecentWidget : MoneyWidget(R.drawable.ic_vue_edu_note) {
    override fun title(context: Context): String = context.getString(R.string.recent_transactions)
    override val canAdd = true

    @Composable
    override fun ColumnScope.Content(data: MoneyData, actions: WidgetActions) {
        val context = LocalContext.current
        val colors = LocalWidgetColors.current
        if (data.recent.isEmpty()) return Message(context.getString(R.string.no_transactions))
        LazyColumn(GlanceModifier.defaultWeight().fillMaxWidth()) {
            items(data.recent, itemId = { it.id.mostSignificantBits and Long.MAX_VALUE }) { payment ->
                PaymentRow(
                    payment = payment,
                    note = context.day(payment.date, data.today),
                    noteColor = colors.muted,
                    amountColor = when (payment.type) {
                        TransactionType.INCOME -> colors.income
                        TransactionType.EXPENSE -> colors.ink
                        TransactionType.TRANSFER -> colors.accent
                    },
                    onClick = actions.open,
                )
            }
        }
    }
}

/** What has to be paid in the next month, and what should have been paid already. */
class BillsWidget : MoneyWidget(R.drawable.ic_custom_calendar_s) {
    override fun title(context: Context): String = context.getString(R.string.upcoming_bills)
    override fun onClick(actions: WidgetActions): Action = actions.open(StartScreen.BillCalendar)

    @Composable
    override fun ColumnScope.Content(data: MoneyData, actions: WidgetActions) {
        val context = LocalContext.current
        val colors = LocalWidgetColors.current
        if (data.bills.isEmpty()) return Message(context.getString(R.string.widget_no_bills))
        LazyColumn(GlanceModifier.defaultWeight().fillMaxWidth()) {
            items(data.bills, itemId = { it.id.mostSignificantBits and Long.MAX_VALUE }) { bill ->
                val late = bill.date < data.today
                PaymentRow(
                    payment = bill,
                    note = context.day(bill.date, data.today)
                        .let { if (late) context.getString(R.string.bill_overdue, it) else it },
                    noteColor = when {
                        late -> colors.expense
                        ChronoUnit.DAYS.between(data.today, bill.date) <= SOON -> colors.warning
                        else -> colors.muted
                    },
                    amountColor = colors.ink,
                    onClick = actions.open(StartScreen.BillCalendar),
                )
            }
        }
    }

    private companion object {
        const val SOON = 2
    }
}

/** How far each budget is used up, the fullest first. */
class BudgetsWidget : MoneyWidget(R.drawable.ic_budget_s) {
    override fun title(context: Context): String = context.getString(R.string.budgets)
    override fun onClick(actions: WidgetActions): Action = actions.open(StartScreen.Budgets)

    @Composable
    override fun ColumnScope.Content(data: MoneyData, actions: WidgetActions) {
        val context = LocalContext.current
        val colors = LocalWidgetColors.current
        if (data.budgets.isEmpty()) return Message(context.getString(R.string.no_budgets))
        LazyColumn(GlanceModifier.defaultWeight().fillMaxWidth()) {
            items(data.budgets) { budget ->
                val used = if (budget.available > 0) budget.spent / budget.available else 1.0
                val color = when {
                    used > 1 -> colors.expense
                    used >= NEARLY -> colors.warning
                    else -> colors.accent
                }
                Column(
                    GlanceModifier
                        .fillMaxWidth()
                        .clickable(actions.open(StartScreen.Budgets))
                        .padding(vertical = 6.dp)
                ) {
                    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        WidgetText(budget.name, GlanceModifier.defaultWeight(), weight = FontWeight.Medium)
                        Spacer(GlanceModifier.width(8.dp))
                        val left = budget.available - budget.spent
                        WidgetText(
                            text = if (left >= 0) {
                                context.getString(R.string.widget_budget_left, money(left, data.currency))
                            } else {
                                context.getString(R.string.widget_budget_over, money(-left, data.currency))
                            },
                            size = 12.sp,
                            color = if (left >= 0) colors.muted else colors.expense,
                        )
                    }
                    Spacer(GlanceModifier.height(6.dp))
                    Bar(used, color)
                }
            }
        }
    }

    private companion object {
        const val NEARLY = 0.8
    }
}

@Composable
private fun PaymentRow(
    payment: Payment,
    note: String,
    noteColor: ColorProvider,
    amountColor: ColorProvider,
    onClick: Action,
) {
    val context = LocalContext.current
    val colors = LocalWidgetColors.current
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .clickable(onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val color = payment.color?.let(::Color)
        RoundIcon(
            icon = when (payment.type) {
                TransactionType.INCOME -> R.drawable.ic_income
                TransactionType.EXPENSE -> R.drawable.ic_expense
                TransactionType.TRANSFER -> R.drawable.ic_transfer
            }.let { fallback ->
                if (color == null) {
                    fallback
                } else {
                    getCustomIconId(context, payment.icon, "s")?.iconId ?: R.drawable.ic_custom_category_s
                }
            },
            size = 34.dp,
            background = color?.let { ColorProvider(it) } ?: colors.tile,
            tint = color?.let { ColorProvider(findContrastTextColor(it)) } ?: colors.muted,
        )
        Spacer(GlanceModifier.width(10.dp))
        Column(GlanceModifier.defaultWeight()) {
            WidgetText(
                text = payment.title ?: context.getString(
                    when (payment.type) {
                        TransactionType.INCOME -> R.string.income
                        TransactionType.EXPENSE -> R.string.expense
                        TransactionType.TRANSFER -> R.string.transfer
                    }
                ),
                weight = FontWeight.Medium,
            )
            WidgetText(note, size = 12.sp, color = noteColor)
        }
        Spacer(GlanceModifier.width(8.dp))
        WidgetText(
            text = (if (payment.type == TransactionType.INCOME) "+" else "") + money(payment.amount, payment.currency),
            color = amountColor,
            weight = FontWeight.Bold,
        )
    }
}

/** "Today", "Tomorrow" and "Yesterday" where that is what it is, and otherwise the date. */
private fun Context.day(date: LocalDate, today: LocalDate): String = when (date) {
    today -> getString(R.string.today)
    today.plusDays(1) -> getString(R.string.tomorrow)
    today.minusDays(1) -> getString(R.string.yesterday)
    else -> DateTimeFormatter
        .ofPattern(android.text.format.DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEdMMM"))
        .format(date)
}

@Keep
class RecentWidgetReceiver : MoneyWidgetReceiver() {
    override val glanceAppWidget = RecentWidget()
}

@Keep
class BillsWidgetReceiver : MoneyWidgetReceiver() {
    override val glanceAppWidget = BillsWidget()
}

@Keep
class BudgetsWidgetReceiver : MoneyWidgetReceiver() {
    override val glanceAppWidget = BudgetsWidget()
}
