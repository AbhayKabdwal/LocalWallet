package com.localwallet.piechart

import androidx.compose.runtime.Immutable
import com.localwallet.base.legacy.Transaction
import com.localwallet.data.model.Category

@Immutable
data class CategoryAmount(
    val category: Category?,
    val amount: Double,
    val associatedTransactions: List<Transaction> = emptyList(),
    val isCategoryUnspecified: Boolean = false
)
