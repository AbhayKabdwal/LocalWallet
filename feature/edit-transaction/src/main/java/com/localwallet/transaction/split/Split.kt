package com.localwallet.transaction.split

import com.localwallet.data.model.Category
import java.math.BigDecimal

/** A part moved out of a transaction into one of its own. */
data class SplitPart(val category: Category?, val amount: BigDecimal)

/**
 * The transaction being split always keeps whatever its parts don't take, so
 * the parts can't fail to add up to the total.
 */
object Split {
    private val Amount = Regex("\\d+([.,]\\d*)?|[.,]\\d+")

    /** Null unless it is an amount above zero. Both decimal marks work, whatever the phone's language. */
    fun parse(text: String): BigDecimal? = text.trim()
        .takeIf(Amount::matches)
        ?.replace(',', '.')
        ?.toBigDecimalOrNull()
        ?.takeIf { it.signum() > 0 }

    fun remainder(total: Double, amounts: List<BigDecimal>): BigDecimal =
        amounts.fold(BigDecimal.valueOf(total), BigDecimal::subtract)

    fun isValid(total: Double, amounts: List<BigDecimal?>): Boolean {
        val entered = amounts.filterNotNull()
        return entered.isNotEmpty() && entered.size == amounts.size &&
            remainder(total, entered).signum() > 0
    }
}
