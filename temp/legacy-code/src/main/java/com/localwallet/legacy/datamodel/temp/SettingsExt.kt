package com.localwallet.legacy.datamodel.temp

import com.localwallet.data.db.entity.SettingsEntity
import com.localwallet.legacy.datamodel.Settings

fun SettingsEntity.toLegacyDomain(): Settings = Settings(
    theme = theme,
    baseCurrency = currency,
    bufferAmount = bufferAmount.toBigDecimal(),
    name = name,
    id = id
)
