package com.localwallet.wallet.domain.deprecated.logic

import com.localwallet.data.db.dao.read.PlannedPaymentRuleDao
import com.localwallet.legacy.datamodel.temp.toLegacyDomain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Keeps every recurring payment generated about a year ahead. Safe to run on each app start. */
class TopUpRecurringPaymentsUseCase @Inject constructor(
    private val plannedPaymentRuleDao: PlannedPaymentRuleDao,
    private val generator: PlannedPaymentsGenerator,
) {
    suspend fun topUp() = withContext(Dispatchers.IO) {
        plannedPaymentRuleDao.findAllByOneTime(oneTime = false)
            .map { it.toLegacyDomain() }
            .forEach { generator.topUp(it) }
    }
}
