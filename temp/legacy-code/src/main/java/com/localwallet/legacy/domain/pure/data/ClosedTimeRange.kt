package com.localwallet.wallet.domain.pure.data

import com.localwallet.base.time.TimeProvider
import com.localwallet.legacy.utils.walletMinTime
import java.time.Instant

data class ClosedTimeRange(
    val from: Instant,
    val to: Instant,
) {
    companion object {
        fun allTimeWallet(
            timeProvider: TimeProvider,
        ): ClosedTimeRange = ClosedTimeRange(
            from = walletMinTime(),
            to = timeProvider.utcNow(),
        )

        fun to(to: Instant): ClosedTimeRange = ClosedTimeRange(
            from = walletMinTime(),
            to = to
        )
    }
}
