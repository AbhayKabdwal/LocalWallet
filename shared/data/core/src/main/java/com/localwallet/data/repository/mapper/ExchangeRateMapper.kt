package com.localwallet.data.repository.mapper

import arrow.core.Either
import arrow.core.raise.either
import com.localwallet.data.db.entity.ExchangeRateEntity
import com.localwallet.data.model.ExchangeRate
import com.localwallet.data.model.primitive.AssetCode
import com.localwallet.data.model.primitive.PositiveDouble
import javax.inject.Inject

class ExchangeRateMapper @Inject constructor() {
    fun ExchangeRateEntity.toDomain(): Either<String, ExchangeRate> = either {
        ExchangeRate(
            baseCurrency = AssetCode.from(baseCurrency).bind(),
            currency = AssetCode.from(currency).bind(),
            rate = PositiveDouble.from(rate).bind(),
            manualOverride = manualOverride,
        )
    }

    fun ExchangeRate.toEntity(): ExchangeRateEntity {
        return ExchangeRateEntity(
            baseCurrency = baseCurrency.code,
            currency = currency.code,
            rate = rate.value,
            manualOverride = manualOverride,
        )
    }
}
