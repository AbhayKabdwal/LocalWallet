package com.localwallet.smsimport.domain

import arrow.core.Either
import com.localwallet.smsimport.data.SmsImportDao
import com.localwallet.smsimport.data.SmsPendingEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

/**
 * Settles one alert at a time, and only the one that was on screen.
 *
 * A second tap used to hit whatever came first by then: the same payment
 * again, or the next alert with the previous one's amount and account.
 */
class DecideAlertUseCase @Inject constructor(private val dao: SmsImportDao) {
    private val mutex = Mutex()

    /** Null when the alert was already settled. */
    suspend fun decide(
        sourceId: String,
        settle: suspend (SmsPendingEntity) -> Either<String, Unit>,
    ): Either<String, Unit>? = mutex.withLock {
        dao.pending().first().firstOrNull { it.sourceId == sourceId }?.let { settle(it) }
    }
}
