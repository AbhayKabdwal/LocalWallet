package com.localwallet.domain.model

import com.localwallet.data.model.primitive.AssetCode
import com.localwallet.data.model.primitive.NonNegativeInt
import com.localwallet.data.model.primitive.PositiveDouble

data class StatSummary(
    val trnCount: NonNegativeInt,
    val values: Map<AssetCode, PositiveDouble>,
) {
    companion object {
        val Zero = StatSummary(
            values = emptyMap(),
            trnCount = NonNegativeInt.Zero
        )
    }
}