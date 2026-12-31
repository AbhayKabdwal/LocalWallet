package com.localwallet.home

import com.localwallet.base.legacy.TransactionHistoryItem
import com.localwallet.base.storage.UserDataStore
import com.localwallet.legacy.money.SafeToSpend
import com.localwallet.home.tips.Tip
import com.localwallet.legacy.data.AppBaseData
import com.localwallet.legacy.data.BufferInfo
import com.localwallet.legacy.data.LegacyDueSection
import com.localwallet.legacy.data.model.TimePeriod
import com.localwallet.wallet.domain.pure.data.IncomeExpensePair
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import kotlinx.collections.immutable.ImmutableList
import java.math.BigDecimal
import javax.inject.Inject
import javax.inject.Singleton

/**
 * What Home showed when it was left.
 *
 * Home is built anew each time the user comes back to it. Starting from an empty page would
 * lose the place in the list, because a list can't be scrolled further than it is long, so it
 * starts from this and then loads what changed.
 */
@Singleton
class HomeMemory @Inject constructor() : UserDataStore {
    private var shown: ShownHome? = null

    fun remember(home: ShownHome) {
        shown = home
    }

    /** Null when there is nothing for [period], such as after a different month was picked. */
    fun recall(period: TimePeriod): ShownHome? = shown?.takeIf { it.period == period }

    override suspend fun deleteAll() {
        shown = null
    }
}

data class ShownHome(
    val period: TimePeriod,
    val name: String,
    val baseData: AppBaseData,
    val history: ImmutableList<TransactionHistoryItem>,
    val stats: IncomeExpensePair,
    val balance: BigDecimal,
    val buffer: BufferInfo,
    val upcoming: LegacyDueSection,
    val overdue: LegacyDueSection,
    val safeToSpend: SafeToSpend?,
    val tip: Tip?,
    val streak: Int,
    val owedToMe: String?,
    val expanded: Boolean,
)

@Module
@InstallIn(SingletonComponent::class)
interface HomeModule {
    @Binds
    @IntoSet
    fun userDataStore(memory: HomeMemory): UserDataStore
}
