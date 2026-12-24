package com.localwallet.wallet.domain.data

import androidx.compose.runtime.Immutable
import com.localwallet.base.legacy.TransactionHistoryItem
import java.time.LocalDate

@Immutable
data class TransactionHistoryDateDivider(
    val date: LocalDate,
    val income: Double,
    val expenses: Double
) : TransactionHistoryItem
