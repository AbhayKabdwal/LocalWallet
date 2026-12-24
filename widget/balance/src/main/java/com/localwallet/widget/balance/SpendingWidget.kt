package com.localwallet.widget.balance

import com.localwallet.legacy.money.SafeToSpendUseCase
import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.annotation.Keep
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.localwallet.base.legacy.SharedPrefs
import com.localwallet.base.model.TransactionType
import com.localwallet.base.time.TimeConverter
import com.localwallet.base.time.TimeProvider
import com.localwallet.domain.AppStarter
import com.localwallet.domain.time.FinancialMonth
import com.localwallet.legacy.utils.format
import com.localwallet.ui.R
import com.localwallet.wallet.domain.action.account.AccountsAct
import com.localwallet.wallet.domain.action.settings.BaseCurrencyAct
import com.localwallet.wallet.domain.action.wallet.CalcIncomeExpenseAct
import com.localwallet.wallet.domain.pure.data.ClosedTimeRange
import com.localwallet.widgets.WidgetBase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject
import kotlin.math.abs

private object SpendingKeys {
    val Locked = booleanPreferencesKey("locked")
    val Currency = stringPreferencesKey("currency")
    val Month = doublePreferencesKey("month")
    val Previous = doublePreferencesKey("previous")
    val Today = doublePreferencesKey("today")
    val Safe = doublePreferencesKey("safe")
}

/** What has been spent this month and today, and how that compares with last month. */
class SpendingWidget(
    private val getAppStarter: () -> AppStarter,
) : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val currency = prefs[SpendingKeys.Currency]
            Content(
                // Nothing loaded yet looks the same as locked: no figures.
                spending = if (currency == null || prefs[SpendingKeys.Locked] == true) {
                    null
                } else {
                    Spending(
                        currency = currency,
                        month = prefs[SpendingKeys.Month] ?: 0.0,
                        previous = prefs[SpendingKeys.Previous] ?: 0.0,
                        today = prefs[SpendingKeys.Today] ?: 0.0,
                        safeToday = prefs[SpendingKeys.Safe],
                    )
                },
                locked = prefs[SpendingKeys.Locked] == true,
                onOpen = actionStartActivity(getAppStarter().defaultStartIntent()),
                onAdd = actionStartActivity(
                    getAppStarter().addTransactionStartIntent(TransactionType.EXPENSE)
                ),
            )
        }
    }

    private data class Spending(
        val currency: String,
        val month: Double,
        val previous: Double,
        val today: Double,
        /** Null when there is nothing to base it on. */
        val safeToday: Double?,
    )

    @Composable
    private fun Content(spending: Spending?, locked: Boolean, onOpen: Action, onAdd: Action) {
        val context = LocalContext.current
        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ImageProvider(R.drawable.shape_widget_background))
                .clickable(onOpen)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Label(context.getString(R.string.spent_this_month))
                Text(
                    text = when {
                        locked -> context.getString(R.string.app_locked)
                        spending == null -> "…"
                        else -> "${spending.month.format(spending.currency)} ${spending.currency}"
                    },
                    maxLines = 1,
                    style = TextStyle(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = ColorProvider(Color.White),
                    ),
                )
                if (spending != null) {
                    Label(context.compare(spending))
                    Label(context.today(spending))
                }
            }
            Image(
                modifier = GlanceModifier.size(48.dp).clickable(onAdd),
                provider = ImageProvider(R.drawable.ic_widget_expense),
                contentDescription = context.getString(R.string.add_expense),
            )
        }
    }

    private fun Context.today(spending: Spending): String {
        val spent = "${spending.today.format(spending.currency)} ${spending.currency}"
        val safe = spending.safeToday ?: return getString(R.string.spent_today, spent)
        return getString(
            R.string.spent_today_and_safe,
            spent,
            "${safe.format(spending.currency)} ${spending.currency}",
        )
    }

    private fun Context.compare(spending: Spending): String {
        val difference = spending.month - spending.previous
        val amount = "${abs(difference).format(spending.currency)} ${spending.currency}"
        return when {
            abs(difference) < SAME -> getString(R.string.spending_same_as_last_month)
            difference > 0 -> getString(R.string.spending_more_than_last_month, amount)
            else -> getString(R.string.spending_less_than_last_month, amount)
        }
    }

    @Composable
    private fun Label(text: String) {
        Text(
            text = text,
            maxLines = 2,
            style = TextStyle(fontSize = 12.sp, color = ColorProvider(LabelColor)),
        )
    }

    private companion object {
        val LabelColor = Color(0xFFC9C9CE)
        const val SAME = 0.005
    }
}

@Keep
@AndroidEntryPoint
class SpendingWidgetReceiver : GlanceAppWidgetReceiver() {
    companion object {
        fun updateBroadcast(context: Context) {
            WidgetBase.updateBroadcast(context, SpendingWidgetReceiver::class.java)
        }
    }

    override val glanceAppWidget: GlanceAppWidget = SpendingWidget(getAppStarter = { appStarter })

    @Inject
    lateinit var appStarter: AppStarter

    @Inject
    lateinit var baseCurrencyAct: BaseCurrencyAct

    @Inject
    lateinit var accountsAct: AccountsAct

    @Inject
    lateinit var calcIncomeExpenseAct: CalcIncomeExpenseAct

    @Inject
    lateinit var safeToSpend: SafeToSpendUseCase

    @Inject
    lateinit var sharedPrefs: SharedPrefs

    @Inject
    lateinit var timeProvider: TimeProvider

    @Inject
    lateinit var timeConverter: TimeConverter

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        CoroutineScope(Dispatchers.IO).launch { updateData(context) }
    }

    private suspend fun updateData(context: Context) {
        val ids = GlanceAppWidgetManager(context).getGlanceIds(SpendingWidget::class.java)
        if (ids.isEmpty()) return

        val currency = baseCurrencyAct(Unit)
        // Read from storage: after a reboot the widget runs before the app has
        // loaded this setting into memory.
        val startDay = sharedPrefs.getInt(SharedPrefs.START_DATE_OF_MONTH, 1)
        val periods = SpendingPeriods.of(timeProvider.localDateNow(), FinancialMonth(startDay))
        val month = spent(currency, periods.monthStart, periods.today)
        val previous = spent(currency, periods.previousStart, periods.previousEnd)
        val today = spent(currency, periods.today, periods.today)
        val locked = sharedPrefs.getBoolean(SharedPrefs.APP_LOCK_ENABLED, false)

        // What is left hints at the balance, so it goes when that is hidden.
        val safe = if (sharedPrefs.getBoolean(SharedPrefs.HIDE_CURRENT_BALANCE, false)) {
            null
        } else {
            safeToSpend()?.today
        }

        ids.forEach { id ->
            updateAppWidgetState(context, PreferencesGlanceStateDefinition, id) { prefs ->
                prefs.toMutablePreferences().apply {
                    this[SpendingKeys.Locked] = locked
                    this[SpendingKeys.Currency] = currency
                    this[SpendingKeys.Month] = month
                    this[SpendingKeys.Previous] = previous
                    this[SpendingKeys.Today] = today
                    if (safe != null) this[SpendingKeys.Safe] = safe else remove(SpendingKeys.Safe)
                }
            }
            glanceAppWidget.update(context, id)
        }
    }

    private suspend fun spent(currency: String, from: LocalDate, to: LocalDate): Double =
        calcIncomeExpenseAct(
            CalcIncomeExpenseAct.Input(
                baseCurrency = currency,
                accounts = accountsAct(Unit),
                range = with(timeConverter) {
                    ClosedTimeRange(
                        from = from.atStartOfDay().toUTC(),
                        to = to.plusDays(1).atStartOfDay().toUTC().minusMillis(1),
                    )
                },
            )
        ).expense.toDouble()
}
