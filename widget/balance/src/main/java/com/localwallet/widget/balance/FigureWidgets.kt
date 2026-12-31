package com.localwallet.widget.balance

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.unit.ColorProvider
import com.localwallet.ui.R
import com.localwallet.widgets.LocalWidgetColors
import com.localwallet.widgets.WidgetDrawing
import com.localwallet.widgets.WidgetText
import com.localwallet.widgets.background
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

/** Between the card's edges. */
internal val ContentWidth: Dp
    @Composable get() = LocalSize.current.width - 32.dp

/** The balance, how spending grew this month, and what came in and went out. */
class WalletBalanceWidget : MoneyWidget(R.drawable.ic_vue_money_wallet) {
    override fun title(context: Context): String = context.getString(R.string.balance)
    override val canAdd = true

    @Composable
    override fun ColumnScope.Content(data: MoneyData, actions: WidgetActions) {
        val colors = LocalWidgetColors.current
        val height = LocalSize.current.height
        val context = LocalContext.current
        Figure(if (data.hideBalance) HIDDEN else money(data.balance, data.currency))
        if (height >= WITH_LINE && data.growth.last() > 0) {
            Spacer(GlanceModifier.height(8.dp))
            val room = (height - WITH_LINE + LINE).coerceAtMost(TALLEST_LINE)
            Image(
                provider = ImageProvider(WidgetDrawing(context).line(data.growth, ContentWidth, room, stroke = 2.5.dp)),
                contentDescription = null,
                modifier = GlanceModifier.fillMaxWidth().height(room),
                colorFilter = ColorFilter.tint(colors.expense),
            )
        }
        if (height >= WITH_TILES) {
            Spacer(GlanceModifier.height(8.dp))
            Row(GlanceModifier.fillMaxWidth()) {
                Tile(
                    label = context.getString(R.string.income),
                    icon = R.drawable.ic_income,
                    figure = if (data.hideIncome) HIDDEN else tileMoney(data.income, data.currency),
                    color = colors.income,
                )
                Spacer(GlanceModifier.width(8.dp))
                Tile(
                    label = context.getString(R.string.expenses),
                    icon = R.drawable.ic_expense,
                    figure = tileMoney(data.expenses, data.currency),
                    color = colors.expense,
                )
            }
        }
    }

    /** The balance above already names the currency, so a narrow tile keeps its room for the digits. */
    @Composable
    private fun tileMoney(amount: Double, currency: String): String =
        money(amount, currency).let { if (LocalSize.current.width >= WIDE) it else it.removeSuffix(" $currency") }

    @Composable
    private fun RowScope.Tile(label: String, @DrawableRes icon: Int, figure: String, color: ColorProvider) {
        val colors = LocalWidgetColors.current
        Row(
            modifier = GlanceModifier
                .defaultWeight()
                .background(com.localwallet.widget.R.drawable.widget_tile, colors.tile)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (LocalSize.current.width >= WIDE) {
                Image(ImageProvider(icon), null, GlanceModifier.width(22.dp), colorFilter = ColorFilter.tint(color))
                Spacer(GlanceModifier.width(6.dp))
            }
            Column {
                WidgetText(label, size = 11.sp, color = colors.muted)
                WidgetText(figure, size = 14.sp, color = color, weight = FontWeight.Bold)
            }
        }
    }

    private companion object {
        val WIDE = 300.dp
        val WITH_TILES = 170.dp
        val LINE = 36.dp
        val WITH_LINE = WITH_TILES + LINE + 8.dp
        val TALLEST_LINE = 90.dp
    }
}

/** What has been spent this month, how that compares with last month, and the last seven days. */
class SpendingWidget : MoneyWidget(R.drawable.ic_vue_chart_trend_up) {
    override fun title(context: Context): String = context.getString(R.string.spent_this_month)
    override val canAdd = true

    @Composable
    override fun ColumnScope.Content(data: MoneyData, actions: WidgetActions) {
        val context = LocalContext.current
        val colors = LocalWidgetColors.current
        val difference = data.spent - data.spentBefore
        Figure(money(data.spent, data.currency))
        WidgetText(
            text = money(abs(difference), data.currency).let { amount ->
                when {
                    abs(difference) < SAME -> context.getString(R.string.spending_same_as_last_month)
                    difference > 0 -> context.getString(R.string.spending_more_than_last_month, amount)
                    else -> context.getString(R.string.spending_less_than_last_month, amount)
                }
            },
            size = 12.sp,
            color = colors.muted,
        )
        val room = LocalSize.current.height - WITHOUT_BARS
        if (room >= SHORTEST_BARS) {
            Spacer(GlanceModifier.height(10.dp))
            Week(data, minOf(room, TALLEST_BARS))
        } else {
            WidgetText(
                text = context.getString(R.string.spent_today, money(data.spentToday, data.currency)),
                size = 12.sp,
                color = colors.muted,
            )
        }
    }

    @Composable
    private fun Week(data: MoneyData, height: Dp) {
        val colors = LocalWidgetColors.current
        val drawing = WidgetDrawing(LocalContext.current)
        val most = data.week.max().takeIf { it > 0 } ?: 1.0
        Row(GlanceModifier.fillMaxWidth()) {
            data.week.forEachIndexed { i, spent ->
                val day = data.today.minusDays((data.week.lastIndex - i).toLong())
                val isToday = i == data.week.lastIndex
                Column(GlanceModifier.defaultWeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        provider = ImageProvider(drawing.column((spent / most).toFloat(), BAR, height)),
                        contentDescription = money(spent, data.currency),
                        modifier = GlanceModifier.width(BAR).height(height),
                        colorFilter = ColorFilter.tint(if (isToday) colors.accent else colors.line),
                    )
                    Spacer(GlanceModifier.height(4.dp))
                    WidgetText(
                        text = day.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        size = 11.sp,
                        color = if (isToday) colors.ink else colors.muted,
                        weight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }
    }

    private companion object {
        const val SAME = 0.005
        val BAR = 12.dp
        val WITHOUT_BARS = 158.dp
        val SHORTEST_BARS = 28.dp
        val TALLEST_BARS = 110.dp
    }
}

/** How much can still go out today, small enough to sit next to a clock. */
class SafeToSpendWidget : MoneyWidget(R.drawable.ic_vue_security_shield) {
    override fun title(context: Context): String = context.getString(R.string.safe_to_spend_today)

    @Composable
    override fun ColumnScope.Content(data: MoneyData, actions: WidgetActions) {
        val context = LocalContext.current
        val colors = LocalWidgetColors.current
        val safe = data.safe
        when {
            // What is left hints at the balance, so it goes when that is hidden.
            data.hideBalance -> Figure(HIDDEN)
            safe == null -> Message(context.getString(R.string.widget_safe_needs_income))
            else -> {
                Figure(money(safe.today, data.currency))
                Spacer(GlanceModifier.height(8.dp))
                val share = (data.spentToday + safe.today).let { if (it > 0) data.spentToday / it else 1.0 }
                Bar(share, if (safe.today > 0) colors.accent else colors.expense)
                Spacer(GlanceModifier.height(6.dp))
                WidgetText(
                    text = context.getString(R.string.spent_today, money(data.spentToday, data.currency)),
                    size = 12.sp,
                    color = colors.muted,
                )
            }
        }
    }
}

/** A lying bar over the whole width, filled up to [share]. */
@Composable
internal fun Bar(share: Double, color: ColorProvider) {
    val drawing = WidgetDrawing(LocalContext.current)
    val width = ContentWidth
    Box(GlanceModifier.width(width).height(BarHeight)) {
        listOf(1f to LocalWidgetColors.current.tile, share.toFloat() to color).forEach { (filled, tint) ->
            Image(
                provider = ImageProvider(drawing.bar(filled, width, BarHeight)),
                contentDescription = null,
                modifier = GlanceModifier.width(width).height(BarHeight),
                colorFilter = ColorFilter.tint(tint),
            )
        }
    }
}

private val BarHeight = 8.dp

// Placed widgets are remembered by the names of these classes, so they have to stay as they are.

@Keep
class WalletBalanceWidgetReceiver : MoneyWidgetReceiver() {
    override val glanceAppWidget = WalletBalanceWidget()
}

@Keep
class SpendingWidgetReceiver : MoneyWidgetReceiver() {
    override val glanceAppWidget = SpendingWidget()
}

@Keep
class SafeToSpendWidgetReceiver : MoneyWidgetReceiver() {
    override val glanceAppWidget = SafeToSpendWidget()
}
