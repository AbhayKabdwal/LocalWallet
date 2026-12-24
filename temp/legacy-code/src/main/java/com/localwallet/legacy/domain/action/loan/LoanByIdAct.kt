package com.localwallet.wallet.domain.action.loan

import com.localwallet.data.db.dao.read.LoanDao
import com.localwallet.frp.action.FPAction
import com.localwallet.legacy.datamodel.Loan
import com.localwallet.legacy.datamodel.temp.toLegacyDomain
import java.util.UUID
import javax.inject.Inject

class LoanByIdAct @Inject constructor(
    private val loanDao: LoanDao
) : FPAction<UUID, Loan?>() {
    override suspend fun UUID.compose(): suspend () -> Loan? = suspend {
        loanDao.findById(this)?.toLegacyDomain()
    }
}
