package com.localwallet.categories

import com.localwallet.data.model.Category
import com.localwallet.wallet.domain.data.Reorderable

data class CategoryData(
    val category: Category,
    val monthlyBalance: Double,
    val monthlyExpenses: Double,
    val monthlyIncome: Double,
    val isSubcategory: Boolean = false,
    /** 0..1 of everything spent in a category this month. */
    val shareOfSpending: Double = 0.0,
) : Reorderable {
    override fun getItemOrderNum() = category.orderNum

    override fun withNewOrderNum(newOrderNum: Double) = this.copy(
        category = category.copy(
            orderNum = newOrderNum
        )
    )
}

/** A main category already includes its subcategories, so only those make up the total. */
internal fun List<CategoryData>.withShares(): List<CategoryData> {
    val total = filterNot { it.isSubcategory }.sumOf { it.monthlyExpenses }
    return if (total <= 0) this else map { it.copy(shareOfSpending = it.monthlyExpenses / total) }
}
