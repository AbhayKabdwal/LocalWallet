package com.localwallet.legacy.datamodel.temp

import com.localwallet.data.db.entity.PlannedPaymentRuleEntity
import com.localwallet.legacy.datamodel.PlannedPaymentRule

fun PlannedPaymentRuleEntity.toLegacyDomain(): PlannedPaymentRule = PlannedPaymentRule(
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
    occurrences = occurrences?.takeIf { it > 0 },
)
