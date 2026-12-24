package com.localwallet.wallet.domain.action.global

import com.localwallet.frp.action.FPAction
import com.localwallet.frp.then
import com.localwallet.legacy.LocalWalletCtx
import com.localwallet.base.legacy.SharedPrefs
import javax.inject.Inject

class StartDayOfMonthAct @Inject constructor(
    private val sharedPrefs: SharedPrefs,
    private val localWalletCtx: LocalWalletCtx
) : FPAction<Unit, Int>() {

    override suspend fun Unit.compose(): suspend () -> Int = suspend {
        sharedPrefs.getInt(SharedPrefs.START_DATE_OF_MONTH, 1)
    } then { startDay ->
        localWalletCtx.setStartDayOfMonth(startDay)
        startDay
    }
}
