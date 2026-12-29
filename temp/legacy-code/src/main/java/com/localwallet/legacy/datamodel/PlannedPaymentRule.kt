package com.localwallet.legacy.datamodel

import androidx.compose.runtime.Immutable
import com.localwallet.base.model.TransactionType
import com.localwallet.data.db.entity.PlannedPaymentRuleEntity
import com.localwallet.data.model.IntervalType
import java.time.Instant
import java.util.UUID

@Deprecated("Legacy data model. Will be deleted")
@Immutable
data class PlannedPaymentRule(
    val startDate: Instant?,
    val intervalN: Int?,
    val intervalType: IntervalType?,
    val oneTime: Boolean,

    val type: TransactionType,
    val accountId: UUID,
    val amount: Double = 0.0,
    val categoryId: UUID? = null,
    val title: String? = null,
    val description: String? = null,

    val isSynced: Boolean = false,
    val isDeleted: Boolean = false,

    val id: UUID = UUID.randomUUID(),
    /** For transfers only. */
    val toAccountId: UUID? = null,
    /** How many times it is paid in all; null without an end. */
    val occurrences: Int? = null,
) {
    fun toEntity(): PlannedPaymentRuleEntity = PlannedPaymentRuleEntity(
        startDate = startDate,
        intervalN = intervalN,
        intervalType = intervalType,
        oneTime = oneTime,
        type = type,
        accountId = accountId,
        amount = amount,
        categoryId = categoryId,
        title = title,
        description = description,
        isSynced = isSynced,
        isDeleted = isDeleted,
        id = id,
        toAccountId = toAccountId,
        occurrences = occurrences,
    )
}
