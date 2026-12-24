package com.localwallet.wallet.domain.action.transaction

import com.localwallet.base.legacy.Transaction
import com.localwallet.data.model.TransactionId
import com.localwallet.data.repository.TransactionRepository
import com.localwallet.data.repository.mapper.TransactionMapper
import com.localwallet.frp.action.FPAction
import com.localwallet.frp.then
import com.localwallet.legacy.datamodel.temp.toLegacy
import java.util.UUID
import javax.inject.Inject

class TrnByIdAct @Inject constructor(
    private val transactionRepo: TransactionRepository,
    private val mapper: TransactionMapper
) : FPAction<UUID, Transaction?>() {
    override suspend fun UUID.compose(): suspend () -> Transaction? = suspend {
        this // transactionId
    } then {
        transactionRepo.findById(TransactionId(it))
    } then {
        it?.toLegacy(mapper)
    }
}
