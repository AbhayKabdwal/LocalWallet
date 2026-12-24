package com.localwallet.wallet.domain.action.transaction

import com.localwallet.data.model.Transaction
import com.localwallet.data.repository.TransactionRepository
import com.localwallet.frp.action.FPAction
import com.localwallet.wallet.domain.pure.data.ClosedTimeRange
import javax.inject.Inject

class HistoryTrnsAct @Inject constructor(
    private val transactionRepository: TransactionRepository
) : FPAction<ClosedTimeRange, List<Transaction>>() {

    override suspend fun ClosedTimeRange.compose(): suspend () -> List<Transaction> = suspend {
        io {
            transactionRepository.findAllBetween(
                startDate = from,
                endDate = to
            )
        }
    }
}
