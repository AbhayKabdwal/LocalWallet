package com.localwallet.wallet.domain.action.loan

import com.localwallet.data.db.dao.read.LoanDao
import com.localwallet.frp.action.FPAction
import com.localwallet.frp.action.thenMap
import com.localwallet.frp.then
import com.localwallet.legacy.datamodel.Loan
import com.localwallet.legacy.datamodel.temp.toLegacyDomain
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import javax.inject.Inject

class LoansAct @Inject constructor(
    private val loanDao: LoanDao
) : FPAction<Unit, ImmutableList<Loan>>() {
    override suspend fun Unit.compose(): suspend () -> ImmutableList<Loan> = suspend {
        loanDao.findAll()
    } thenMap { it.toLegacyDomain() } then { it.toImmutableList() }
}
