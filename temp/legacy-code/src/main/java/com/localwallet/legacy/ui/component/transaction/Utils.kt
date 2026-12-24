package com.localwallet.legacy.ui.component.transaction

import androidx.compose.runtime.Composable
import com.localwallet.data.model.Category
import com.localwallet.legacy.datamodel.Account
import com.localwallet.legacy.localWalletCtx
import java.util.UUID

@Deprecated("Old design system. Use `:wallet-design` and Material3")
@Composable
fun category(
    categoryId: UUID?,
    categories: List<Category>
): Category? {
    val targetId = categoryId ?: return null
    return localWalletCtx().categoryMap[targetId] ?: categories.find { it.id.value == targetId }
}

@Deprecated("Old design system. Use `:wallet-design` and Material3")
@Composable
fun account(
    accountId: UUID?,
    accounts: List<Account>
): Account? {
    val targetId = accountId ?: return null
    return localWalletCtx().accountMap[targetId] ?: accounts.find { it.id == targetId }
}
