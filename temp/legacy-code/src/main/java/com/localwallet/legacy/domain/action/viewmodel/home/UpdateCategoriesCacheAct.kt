package com.localwallet.wallet.domain.action.viewmodel.home

import com.localwallet.data.model.Category
import com.localwallet.frp.action.FPAction
import com.localwallet.legacy.LocalWalletCtx
import javax.inject.Inject

class UpdateCategoriesCacheAct @Inject constructor(
    private val localWalletCtx: LocalWalletCtx
) : FPAction<List<Category>, List<Category>>() {
    override suspend fun List<Category>.compose(): suspend () -> List<Category> = suspend {
        val categories = this

        localWalletCtx.categoryMap.clear()
        localWalletCtx.categoryMap.putAll(categories.map { it.id.value to it })

        categories
    }
}
