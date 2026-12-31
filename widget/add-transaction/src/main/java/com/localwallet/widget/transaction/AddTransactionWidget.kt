package com.localwallet.widget.transaction

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.unit.ColorProvider
import com.localwallet.base.model.TransactionType
import com.localwallet.ui.R
import com.localwallet.widgets.LocalWidgetColors
import com.localwallet.widgets.RoundIcon
import com.localwallet.widgets.WidgetBase
import com.localwallet.widgets.WidgetCard
import com.localwallet.widgets.WidgetEntryPoint
import com.localwallet.widgets.WidgetText
import com.localwallet.widgets.WidgetTheme
import com.localwallet.widgets.background

/** Three buttons that open the app right where an expense, income or transfer is entered. */
class QuickAddWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val tools = WidgetEntryPoint.of(context)
        val theme = tools.themes().current()
        val starter = tools.appStarter()
        provideContent {
            WidgetTheme(tools.themes(), theme) {
                // Opens the app directly: since Android 15, a broadcast that then starts
                // an activity may be blocked as a background launch.
                fun add(type: TransactionType) = actionStartActivity(starter.addTransactionStartIntent(type))
                val colors = LocalWidgetColors.current
                WidgetCard(onClick = actionStartActivity(starter.defaultStartIntent()), padding = 10.dp) {
                    Row(GlanceModifier.fillMaxSize()) {
                        Button(R.string.expense, R.drawable.ic_expense, colors.expense, add(TransactionType.EXPENSE))
                        Spacer(GlanceModifier.width(8.dp))
                        Button(R.string.income, R.drawable.ic_income, colors.income, add(TransactionType.INCOME))
                        Spacer(GlanceModifier.width(8.dp))
                        Button(R.string.transfer, R.drawable.ic_transfer, colors.accent, add(TransactionType.TRANSFER))
                    }
                }
            }
        }
    }

    @Composable
    private fun RowScope.Button(
        @StringRes text: Int,
        @DrawableRes icon: Int,
        color: ColorProvider,
        onClick: Action,
    ) {
        val colors = LocalWidgetColors.current
        val label = LocalContext.current.getString(text)
        val withText = LocalSize.current.run { width >= WIDE && height >= TALL }
        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .fillMaxHeight()
                .background(com.localwallet.widget.R.drawable.widget_tile, colors.tile)
                .clickable(onClick),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            RoundIcon(
                icon = icon,
                size = if (LocalSize.current.height >= TALL) 44.dp else 36.dp,
                background = colors.card,
                tint = color,
                label = label.takeUnless { withText },
            )
            if (withText) {
                Spacer(GlanceModifier.height(4.dp))
                WidgetText(label, size = 12.sp, weight = FontWeight.Medium)
            }
        }
    }

    private companion object {
        val WIDE = 200.dp
        val TALL = 84.dp
    }
}

// Placed widgets are remembered by these class names, so they have to stay as they are.

@Keep
class AddTransactionWidget : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickAddWidget()

    companion object {
        fun updateBroadcast(context: Context) =
            WidgetBase.updateBroadcast(context, AddTransactionWidget::class.java)
    }
}

/** The same widget; it only starts out smaller. */
@Keep
class AddTransactionWidgetCompact : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickAddWidget()

    companion object {
        fun updateBroadcast(context: Context) =
            WidgetBase.updateBroadcast(context, AddTransactionWidgetCompact::class.java)
    }
}
