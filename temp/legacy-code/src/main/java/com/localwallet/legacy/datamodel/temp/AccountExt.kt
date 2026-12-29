package com.localwallet.legacy.datamodel.temp

import com.localwallet.data.db.entity.AccountEntity
import com.localwallet.data.model.CreditCard
import com.localwallet.legacy.datamodel.Account

fun AccountEntity.toLegacyDomain(): Account = Account(
    name = name,
    currency = currency,
    color = color,
    icon = icon,
    orderNum = orderNum,
    includeInBalance = includeInBalance,
    isSynced = isSynced,
    isDeleted = isDeleted,
    id = id,
    card = creditLimit?.takeIf { it > 0.0 }?.let { CreditCard(it, statementDay, dueDay) },
)
