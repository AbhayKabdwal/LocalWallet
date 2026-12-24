package com.localwallet.wallet.migrations.impl

import com.localwallet.data.db.dao.read.PlannedPaymentRuleDao
import com.localwallet.legacy.datamodel.temp.toLegacyDomain
import com.localwallet.wallet.domain.deprecated.logic.PlannedPaymentsGenerator
import com.localwallet.wallet.migrations.Migration
import javax.inject.Inject

/**
 * One-time cleanup for recurring planned payments that were previously
 * pre-generated ~3 years into the future (e.g. a monthly rule created 36
 * future instances), flooding the Planned Payments screen.
 *
 * Re-runs the generator for every recurring rule. The generator first deletes
 * all not-yet-happened (unpaid) instances of the rule, then regenerates them
 * within the current, shorter window. Paid transactions and one-time planned
 * payments are left untouched.
 */
class RegenerateRecurringPlannedPaymentsMigration @Inject constructor(
    private val plannedPaymentRuleDao: PlannedPaymentRuleDao,
    private val plannedPaymentsGenerator: PlannedPaymentsGenerator,
) : Migration {
    override val key: String
        get() = "regenerate_recurring_planned_payments_1y_window"

    override suspend fun migrate() {
        plannedPaymentRuleDao.findAllByOneTime(oneTime = false)
            .map { it.toLegacyDomain() }
            .forEach { rule ->
                plannedPaymentsGenerator.generate(rule)
            }
    }
}
