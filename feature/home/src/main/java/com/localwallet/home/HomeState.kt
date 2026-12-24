package com.localwallet.home

import com.localwallet.legacy.money.SafeToSpend
import androidx.compose.runtime.Immutable
import com.localwallet.base.legacy.Theme
import com.localwallet.base.legacy.TransactionHistoryItem
import com.localwallet.home.tips.Tip
import com.localwallet.home.savings.SavingsGoalUi
import com.localwallet.legacy.data.AppBaseData
import com.localwallet.legacy.data.BufferInfo
import com.localwallet.legacy.data.LegacyDueSection
import com.localwallet.legacy.data.model.TimePeriod
import com.localwallet.wallet.domain.pure.data.IncomeExpensePair
import kotlinx.collections.immutable.ImmutableList
import java.math.BigDecimal

@Immutable
data class HomeState(
    val theme: Theme,
    val name: String,

    val period: TimePeriod,
    val baseData: AppBaseData,

    val history: ImmutableList<TransactionHistoryItem>,
    val stats: IncomeExpensePair,

    val balance: BigDecimal,

    val buffer: BufferInfo,
    val savingsGoals: ImmutableList<SavingsGoalUi>,

    val upcoming: LegacyDueSection,
    val overdue: LegacyDueSection,

    val safeToSpend: SafeToSpend?,
    val tip: Tip?,
    /** Days in the current streak. */
    val streak: Int,
    /** What is owed to the user, ready to show; null for nothing. */
    val owedToMe: String?,
    val hideBalance: Boolean,
    val hideIncome: Boolean,
    val expanded: Boolean,
    val shouldShowAccountSpecificColorInTransactions: Boolean
)
