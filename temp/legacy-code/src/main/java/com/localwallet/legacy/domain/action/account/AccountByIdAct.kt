package com.localwallet.wallet.domain.action.account

import com.localwallet.data.db.dao.read.AccountDao
import com.localwallet.frp.action.FPAction
import com.localwallet.frp.then
import com.localwallet.legacy.datamodel.Account
import com.localwallet.legacy.datamodel.temp.toLegacyDomain
import java.util.UUID
import javax.inject.Inject

class AccountByIdAct @Inject constructor(
    private val accountDao: AccountDao
) : FPAction<UUID, Account?>() {
    @Deprecated("Legacy code. Don't use it, please.")
    override suspend fun UUID.compose(): suspend () -> Account? = suspend {
        this // accountId
    } then accountDao::findById then {
        it?.toLegacyDomain()
    }
}
