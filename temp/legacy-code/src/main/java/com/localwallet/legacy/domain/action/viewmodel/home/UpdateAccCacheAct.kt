package com.localwallet.wallet.domain.action.viewmodel.home

import com.localwallet.frp.action.FPAction
import com.localwallet.legacy.LocalWalletCtx
import com.localwallet.legacy.datamodel.Account
import javax.inject.Inject

class UpdateAccCacheAct @Inject constructor(
    private val localWalletCtx: LocalWalletCtx
) : FPAction<List<Account>, List<Account>>() {
    override suspend fun List<Account>.compose(): suspend () -> List<Account> = suspend {
        val accounts = this

        localWalletCtx.accountMap.clear()
        localWalletCtx.accountMap.putAll(accounts.map { it.id to it })

        accounts
    }
}
