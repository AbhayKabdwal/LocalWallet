package com.localwallet.legacy.data

import androidx.compose.runtime.Immutable
import com.localwallet.data.model.Category
import com.localwallet.legacy.datamodel.Account
import kotlinx.collections.immutable.ImmutableList

@Immutable
data class AppBaseData(
    val baseCurrency: String,
    val accounts: ImmutableList<Account>,
    val categories: ImmutableList<Category>
)
