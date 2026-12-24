package com.localwallet.legacy.data.model

import androidx.compose.runtime.Immutable
import com.localwallet.legacy.datamodel.Account

@Immutable
data class AccountBalance(
    val account: Account,
    val balance: Double
)
