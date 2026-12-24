package com.localwallet.wallet.domain.action.transaction

import com.localwallet.base.legacy.Transaction
import com.localwallet.base.legacy.TransactionHistoryItem
import com.localwallet.base.time.TimeConverter
import com.localwallet.data.db.dao.read.AccountDao
import com.localwallet.data.repository.AccountRepository
import com.localwallet.data.repository.TagRepository
import com.localwallet.frp.action.FPAction
import com.localwallet.frp.then
import com.localwallet.legacy.datamodel.temp.toLegacyDomain
import com.localwallet.legacy.domain.pure.transaction.LegacyTrnDateDividers
import com.localwallet.legacy.domain.pure.transaction.transactionsWithDateDividers
import com.localwallet.wallet.domain.action.exchange.ExchangeAct
import com.localwallet.wallet.domain.action.exchange.actInput
import javax.inject.Inject

class TrnsWithDateDivsAct @Inject constructor(
    private val accountDao: AccountDao,
    private val exchangeAct: ExchangeAct,
    private val tagRepository: TagRepository,
    private val accountRepository: AccountRepository,
) : FPAction<TrnsWithDateDivsAct.Input, List<TransactionHistoryItem>>() {

    override suspend fun Input.compose(): suspend () -> List<TransactionHistoryItem> = suspend {
        transactionsWithDateDividers(
            transactions = transactions,
            baseCurrencyCode = baseCurrency,
            getTags = { tagIds -> tagRepository.findByIds(tagIds) },
            getAccount = accountDao::findById then { it?.toLegacyDomain() },
            accountRepository = accountRepository,
            exchange = ::actInput then exchangeAct
        )
    }

    data class Input(
        val baseCurrency: String,
        val transactions: List<com.localwallet.data.model.Transaction>
    )
}

@Deprecated("Uses legacy Transaction")
class LegacyTrnsWithDateDivsAct @Inject constructor(
    private val accountDao: AccountDao,
    private val exchangeAct: ExchangeAct,
    private val timeConverter: TimeConverter,
) : FPAction<LegacyTrnsWithDateDivsAct.Input, List<TransactionHistoryItem>>() {

    override suspend fun Input.compose(): suspend () -> List<TransactionHistoryItem> = suspend {
        LegacyTrnDateDividers.transactionsWithDateDividers(
            transactions = transactions,
            baseCurrencyCode = baseCurrency,

            getAccount = accountDao::findById then { it?.toLegacyDomain() },
            exchange = ::actInput then exchangeAct,
            timeConverter = timeConverter,
        )
    }

    data class Input(
        val baseCurrency: String,
        val transactions: List<Transaction>
    )
}