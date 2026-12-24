package com.localwallet.legacy.data.model

import androidx.compose.runtime.Immutable
import com.localwallet.base.time.TimeProvider
import com.localwallet.data.model.IntervalType
import com.localwallet.legacy.forDisplay
import com.localwallet.legacy.incrementDate
import java.time.Instant

@Suppress("DataClassFunctions")
@Immutable
data class LastNTimeRange(
    val periodN: Int,
    val periodType: IntervalType,
) {
    fun fromDate(
        timeProvider: TimeProvider
    ): Instant = periodType.incrementDate(
        date = timeProvider.utcNow(),
        intervalN = -periodN.toLong()
    )

    fun forDisplay(): String =
        "$periodN ${periodType.forDisplay(periodN)}"
}
