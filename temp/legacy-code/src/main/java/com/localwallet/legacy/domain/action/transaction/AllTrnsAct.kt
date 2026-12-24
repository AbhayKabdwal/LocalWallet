package com.localwallet.wallet.domain.action.transaction

import com.localwallet.data.model.Transaction
import com.localwallet.data.repository.TransactionRepository
import com.localwallet.frp.action.FPAction
import javax.inject.Inject

class AllTrnsAct @Inject constructor(
    private val transactionRepository: TransactionRepository
) : FPAction<Unit, List<Transaction>>() {
    override suspend fun Unit.compose(): suspend () -> List<Transaction> = suspend {
        transactionRepository.findAll()
    }
}
