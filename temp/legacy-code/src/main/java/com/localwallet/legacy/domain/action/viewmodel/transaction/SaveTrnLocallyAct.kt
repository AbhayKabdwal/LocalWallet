package com.localwallet.wallet.domain.action.viewmodel.transaction

import com.localwallet.base.legacy.Transaction
import com.localwallet.data.repository.TransactionRepository
import com.localwallet.frp.action.FPAction
import com.localwallet.frp.then
import com.localwallet.legacy.datamodel.toEntity
import javax.inject.Inject

class SaveTrnLocallyAct @Inject constructor(
    private val transactionRepo: TransactionRepository,
) : FPAction<Transaction, Unit>() {
    override suspend fun Transaction.compose(): suspend () -> Unit = {
        this.copy(
            isSynced = false
        ).toEntity()
    } then {
        transactionRepo::save then {}
    }
}
