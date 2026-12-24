package com.localwallet.wallet.domain.action.budget

import com.localwallet.data.db.dao.read.BudgetDao
import com.localwallet.frp.action.FPAction
import com.localwallet.frp.action.thenMap
import com.localwallet.frp.then
import com.localwallet.legacy.datamodel.Budget
import com.localwallet.legacy.datamodel.temp.toLegacyDomain
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import javax.inject.Inject

class BudgetsAct @Inject constructor(
    private val budgetDao: BudgetDao
) : FPAction<Unit, ImmutableList<Budget>>() {
    override suspend fun Unit.compose(): suspend () -> ImmutableList<Budget> = suspend {
        budgetDao.findAll()
    } thenMap { it.toLegacyDomain() } then { it.toImmutableList() }
}
