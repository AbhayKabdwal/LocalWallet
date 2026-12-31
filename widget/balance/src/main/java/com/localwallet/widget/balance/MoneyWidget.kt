package com.localwallet.widget.balance

import androidx.glance.LocalSize
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.height
import androidx.glance.text.FontWeight
import com.localwallet.base.model.TransactionType
import com.localwallet.domain.AppStarter
import com.localwallet.legacy.utils.format
import com.localwallet.legacy.utils.shortenAmount
import com.localwallet.legacy.utils.shouldShortAmount
import com.localwallet.ui.R
import com.localwallet.widgets.LocalWidgetColors
import com.localwallet.widgets.WidgetBase
import com.localwallet.widgets.WidgetCard
import com.localwallet.widgets.WidgetEntryPoint
import com.localwallet.widgets.WidgetText
import com.localwallet.widgets.WidgetTheme
import com.localwallet.widgets.WidgetTitle
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** What tapping on a widget can do. */
class WidgetActions(private val starter: AppStarter) {
    val open: Action = actionStartActivity(starter.defaultStartIntent())
    val addExpense: Action = actionStartActivity(starter.addTransactionStartIntent(TransactionType.EXPENSE))
    fun open(screen: com.localwallet.domain.StartScreen): Action = actionStartActivity(starter.startIntent(screen))
}

/** A widget about the user's money: it follows the theme and says nothing while the app is locked. */
abstract class MoneyWidget(@DrawableRes private val icon: Int) : GlanceAppWidget() {
    final override val sizeMode = SizeMode.Exact

    abstract fun title(context: Context): String

    @Composable
    protected abstract fun ColumnScope.Content(data: MoneyData, actions: WidgetActions)

    protected open fun onClick(actions: WidgetActions): Action = actions.open

    /** Set for widgets with a "+" for a new expense. */
    protected open val canAdd: Boolean = false

    final override suspend fun provideGlance(context: Context, id: GlanceId) {
        val source = MoneyEntryPoint.of(context).source()
        val tools = WidgetEntryPoint.of(context)
        val theme = tools.themes().current()
        val actions = WidgetActions(tools.appStarter())
        source.refresh()
        provideContent {
            val state by source.state.collectAsState()
            WidgetTheme(tools.themes(), theme) {
                WidgetCard(onClick = onClick(actions)) {
                    WidgetTitle(
                        icon = icon,
                        text = title(LocalContext.current),
                        onAdd = actions.addExpense.takeIf { canAdd },
                        addLabel = LocalContext.current.getString(R.string.add_expense),
                    )
                    Spacer(GlanceModifier.height(6.dp))
                    when (val now = state) {
                        MoneyState.Loading -> WidgetText("…")
                        MoneyState.Locked -> Message(LocalContext.current.getString(R.string.app_locked))
                        MoneyState.NoData -> Message(LocalContext.current.getString(R.string.widget_open_app))
                        is MoneyState.Ready -> Content(now.data, actions)
                    }
                }
            }
        }
    }
}

@Composable
internal fun Message(text: String) =
    WidgetText(text, size = 14.sp, color = LocalWidgetColors.current.muted, maxLines = 3)

@Composable
internal fun Figure(text: String) = WidgetText(
    text = text,
    size = if (LocalSize.current.width >= WIDE) 26.sp else 19.sp,
    weight = FontWeight.Bold,
)

private val WIDE = 220.dp

internal const val HIDDEN = "••••"

internal fun money(amount: Double, currency: String): String {
    val figure = if (shouldShortAmount(amount)) shortenAmount(amount) else amount.format(currency)
    return "$figure $currency"
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface MoneyEntryPoint {
    fun source(): MoneyDataSource

    companion object {
        fun of(context: Context): MoneyEntryPoint =
            EntryPointAccessors.fromApplication(context.applicationContext, MoneyEntryPoint::class.java)
    }
}

abstract class MoneyWidgetReceiver : GlanceAppWidgetReceiver() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        // A widget that was drawn a moment ago is still running. It only sees new figures, not the update.
        if (appWidgetIds.isNotEmpty()) {
            CoroutineScope(Dispatchers.IO).launch { MoneyEntryPoint.of(context).source().refresh() }
        }
    }
}

object MoneyWidgets {
    private val all = listOf(
        WalletBalanceWidgetReceiver::class.java,
        SpendingWidgetReceiver::class.java,
        SafeToSpendWidgetReceiver::class.java,
        RecentWidgetReceiver::class.java,
        BillsWidgetReceiver::class.java,
        BudgetsWidgetReceiver::class.java,
    )

    /** Call this after anything the widgets show has changed. */
    fun refresh(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        all.filter { manager.getAppWidgetIds(ComponentName(context, it)).isNotEmpty() }
            .forEach { WidgetBase.updateBroadcast(context, it) }
    }
}
