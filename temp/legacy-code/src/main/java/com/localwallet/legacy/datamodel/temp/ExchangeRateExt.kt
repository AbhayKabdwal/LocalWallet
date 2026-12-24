package com.localwallet.legacy.datamodel.temp

import com.localwallet.data.db.entity.ExchangeRateEntity
import com.localwallet.legacy.datamodel.ExchangeRate

fun ExchangeRateEntity.toLegacyDomain(): ExchangeRate = ExchangeRate(
    baseCurrency = baseCurrency,
    currency = currency,
    rate = rate
)
